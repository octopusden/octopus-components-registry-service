# frozen_string_literal: true

require 'yaml'
require 'open3'
require 'tmpdir'

def workflow(name)
  YAML.safe_load(File.read(".github/workflows/#{name}.yml"), aliases: true)
end

release = workflow('release')
job = release.fetch('jobs').fetch('build')
inputs = job.fetch('with')
abort 'Expected immediate registration for a real hybrid release' unless
  inputs['flow-type'] == 'hybrid' && inputs['register-release-immediately'] == true &&
  inputs.fetch('dry-run', false) == false && job['secrets'] == 'inherit'
smoke = workflow('release-smoke').fetch('jobs').fetch('smoke')
abort 'Smoke must use the same workflow without publishing' unless
  smoke['uses'] == job['uses'] && smoke.dig('with', 'dry-run') == true

# Read the exact version selected by release.yml as data. Never run a release.
path = '.github/workflows/common-java-gradle-release.yml'
ref = job.fetch('uses').match(/\Aoctopusden\/octopus-base\/#{Regexp.escape(path)}@(v\d+\.\d+\.\d+)\z/)
abort 'Expected a versioned Gradle release' unless ref
source, status = Open3.capture2('gh', 'api', "repos/octopusden/octopus-base/contents/#{path}?ref=#{ref[1]}",
                               '-H', 'Accept: application/vnd.github.raw+json')
abort 'Cannot read the shared release workflow' unless status.success?
jobs = YAML.safe_load(source, aliases: true).fetch('jobs')
build = 'prepare-build-publish-release'
tag = jobs.fetch('tag-and-release')
register = jobs.fetch('register-release-in-log')
abort 'Tagging must follow successful publication' unless jobs.key?(build) &&
  Array(tag['needs']) == [build] && tag['if'] == '${{ !inputs.dry-run }}'
abort 'Registration must wait for successful publication and tagging and exclude dry runs' unless
  register.fetch('needs').sort == [build, 'tag-and-release'] &&
  register['if'] == 'inputs.register-release-immediately && !inputs.dry-run' &&
  register['uses'] == './.github/workflows/common-register-release.yml' &&
  register.dig('with', 'release-version') == '${{ needs.prepare-build-publish-release.outputs.build-version }}'

# A successful run started before the migration must still have a registration path.
legacy = workflow('check-and-register')
trigger = (legacy['on'] || legacy.fetch(true)).fetch('workflow_run')
abort 'Expected a completion handler for Gradle Release' unless
  trigger['workflows'] == [release.fetch('name')] && trigger['types'] == ['completed']
route = legacy.fetch('jobs').fetch('route')
fallback = legacy.fetch('jobs').fetch('build')
abort 'Only successful legacy releases may use the fallback' unless
  route.fetch('if').include?("github.event.workflow_run.conclusion == 'success'") &&
  fallback['needs'] == 'route' && fallback['if'] == "needs.route.outputs.legacy == 'true'" &&
  fallback.fetch('uses').include?('/common-check-and-register-release.yml@')

# Exercise the actual decision step with old and current caller configurations.
decision = route.fetch('steps').find { |step| step['id'] == 'registration' }.fetch('run')
Dir.mktmpdir do |dir|
  output = "#{dir}/output"
  env = { 'RUNNER_TEMP' => dir, 'GITHUB_OUTPUT' => output }
  [true, false, nil].each do |flag|
    inputs['register-release-immediately'] = flag
    inputs.delete('register-release-immediately') if flag.nil?
    File.write("#{dir}/caller.yml", YAML.dump(release))
    File.write(output, '')
    system(env, 'ruby', '-e', decision, exception: true)
    abort "Wrong registration route for #{flag.inspect}" unless File.read(output).strip == "legacy=#{!flag}"
  end
end
puts "Release registration checks passed for #{ref[1]}"
