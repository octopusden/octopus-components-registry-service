import jetbrains.buildServer.configs.kotlin.*
import jetbrains.buildServer.configs.kotlin.buildFeatures.XmlReport
import jetbrains.buildServer.configs.kotlin.buildFeatures.dockerSupport
import jetbrains.buildServer.configs.kotlin.buildFeatures.swabra
import jetbrains.buildServer.configs.kotlin.buildFeatures.xmlReport
import jetbrains.buildServer.configs.kotlin.buildSteps.ScriptBuildStep
import jetbrains.buildServer.configs.kotlin.buildSteps.gradle
import jetbrains.buildServer.configs.kotlin.buildSteps.kotlinFile
import jetbrains.buildServer.configs.kotlin.buildSteps.script
import jetbrains.buildServer.configs.kotlin.triggers.ScheduleTrigger
import jetbrains.buildServer.configs.kotlin.triggers.finishBuildTrigger
import jetbrains.buildServer.configs.kotlin.triggers.schedule
import jetbrains.buildServer.configs.kotlin.vcs.GitVcsRoot

version = "2025.03"

project {
    description = "https://github.com/octopusden/octopus-components-registry-service"

    vcsRoot(ComponentsRegistry)

    params {
        param("JDK_VERSION", "11")
        // Mutable release state: the actual value lives on the parent `Octopus`
        // project (UI-managed, REST-writable) — this project is read-only under
        // versioned settings, so post-processing cannot write a param here.
        param("LAST_RELEASE_VERSION", "%LAST_RELEASE_VERSION_COMPONENTS_REGISTRY_SERVICE%")
        param("PROJECT_VERSION", "")
        param("COMPONENTS_REGISTRY_BRANCH", "master")
        param("OCTOPUS_MODULE_NAME", "octopus-components-registry-service")
        param("RELENG_SKIP", "true")
        param("OKD_IMAGE_NAME", "components-registry-service")
        param("env.JAVA_HOME", "%env.JDK_21_0_x64%")
        param("COMPONENTS_REGISTRY_CHECKOUT_DIR", "Components-Registry")
        param("COMPONENT_NAME", "components-registry-service")
        // Bitbucket repo URLs are CRS-specific (only used by this project's
        // VCS roots), so they live in the DSL. The bitbucket hostname itself
        // is shared across many TC projects and stays on the TC server as
        // %GIT_SERVER_HOSTNAME%; substitution at runtime keeps the host
        // out of the open-source repo while letting the slugs be readable.
        param("COMPONENTS_REGISTRY_REPO_URL", "ssh://git@%GIT_SERVER_HOSTNAME%/CREG/components-registry.git")
    }

    buildType(id10CompileUtAuto)
    buildType(id12IntegrationDbTestsAuto)
    buildType(id11MutationTestingAuto)
    buildType(id20ValidateComponentsRegistryProductionDataAuto)
    buildType(id30DeployToOkdQaDevAuto)
    buildType(id30Step2AggregateAuto)
    buildType(id40ReleaseManual)
    buildType(id50ReleasePostProcessingAuto)
    buildType(id60DeployToOkdQaGhAuto)
    buildType(id70DeployToOkdProdManual_2)
    buildType(id80RecreateQaDbFromProdManual)
    buildType(WL_Validation_id)

    // Display order mirrors the numbering: [1.0] first, then [1.1] (off-chain, scheduled), then the
    // AUTO fan-out that all triggers in parallel off [1.0] ([2.0]–[2.4]), then the release chain ([4.0]+).
    buildTypesOrder = arrayListOf(
        id10CompileUtAuto,
        id11MutationTestingAuto,
        id20ValidateComponentsRegistryProductionDataAuto,
        id12IntegrationDbTestsAuto,
        id30DeployToOkdQaDevAuto,
        id30Step2AggregateAuto,
        id40ReleaseManual,
        id50ReleasePostProcessingAuto,
        id60DeployToOkdQaGhAuto,
        id70DeployToOkdProdManual_2,
        id80RecreateQaDbFromProdManual,
        WL_Validation_id
    )
}

// VCS root used by id20ValidateComponentsRegistryProductionDataAuto to check
// out the downstream Components-Registry config under
// %COMPONENTS_REGISTRY_CHECKOUT_DIR%. URL is held in %COMPONENTS_REGISTRY_REPO_URL%
// (TC server / parent-project param) — the actual bitbucket SSH URL is
// kept off-repo because it carries internal identifiers.
object ComponentsRegistry : GitVcsRoot({
    name = "Components_Registry"
    url = "%COMPONENTS_REGISTRY_REPO_URL%"
    branch = "%COMPONENTS_REGISTRY_BRANCH%"
    branchSpec = "+:%COMPONENTS_REGISTRY_BRANCH%"
    checkoutSubmodules = GitVcsRoot.CheckoutSubmodules.IGNORE
    authMethod = defaultPrivateKey {
        userName = "git"
    }
})

object id10CompileUtAuto : BuildType({
    templates(AbsoluteId("Octopus_OctopusGradleBuild"))
    id("10CompileUtAuto")
    name = "[1.0] Compile & UT [AUTO]"

    artifactRules = """
        **/*.log => logs.zip
        %ARTIFACT_PATH%
        **/reports
        **/test-results
        components-registry-service-server/build/openapi/v4.json => openapi
    """.trimIndent()

    params {
        param("ARTIFACT_PATH", """      **/build/reports/** => reports
      **/build/test-results/**/*.xml => test-results
      build/**/logs/** => logs
      build/**/diagnostics/** => diagnostics""")
        // [1.0] compiles, runs unit + H2/MOCK smoke + static quality and pushes the image — one
        // step, so the image carries [1.0]'s OWN version (no cross-config propagation). It
        // publishes no Maven artifacts: the active downstream configs take the docker image.
        // (Add `publishAllPublicationsToArtifactoryRepository` to upload them for [2.0].)
        // `build` also runs the fat-jar FT (dockerPushImage depends on it, so it gates the push)
        // and :…-automation:test (starts the CRS fat jar against a Testcontainers Postgres; no cluster).
        // Only the heavy @Tag("integration") DB suite is split out, to [2.1]
        // (excluded from build/check by the gradle tag filter).
        param("GRADLE_TASK", "clean build dockerPushImage")
        param("COMPONENTS_REGISTRY_BRANCH", "master")
    }

    steps {
        gradle {
            name = "Gradle Build & UT"
            id = "RUNNER_1768"
            tasks = "%GRADLE_TASK%"
            workingDir = "%WORK_DIR%"
            gradleParams = """
                --info
                %GRADLE_STANDARD_PARAMETERS%
            """.trimIndent()
            enableStacktrace = true
            jdkHome = "%env.JAVA_HOME%"
            jvmArgs = "%JDK_CMDLINE_PARAMETERS%"
            dockerRunParameters = "--userns=keep-id -e JAVA_HOME=/opt/java/openjdk -v %env.BUILD_ENV%:/opt/BUILD_ENV -v %teamcity.build.checkoutDir%:/home/tcagent/work -v %teamcity.agent.jvm.user.home%:/home/tcagent -w /home/tcagent/work -e TZ=Europe/Brussels"
            param("org.jfrog.artifactory.selectedDeployableServer.defaultModuleVersionConfiguration", "GLOBAL")
        }
        stepsOrder = arrayListOf("RUNNER_1720", "RUNNER_1768")
    }

    failureConditions {
        executionTimeoutMin = 35
    }

    features {
        xmlReport {
            id = "BUILD_EXT_1736"
            reportType = XmlReport.XmlReportType.PMD
            rules = "+:**/build/reports/pmd/*.xml"
        }
        xmlReport {
            id = "BUILD_EXT_1793"
            reportType = XmlReport.XmlReportType.FINDBUGS
            rules = "**/findbugsXml.xml"
        }
        xmlReport {
            id = "BUILD_EXT_1804"
            reportType = XmlReport.XmlReportType.PMD_CPD
            rules = "**/cpd.xml"
        }
        xmlReport {
            id = "BUILD_EXT_1814"
            reportType = XmlReport.XmlReportType.FINDBUGS
            rules = "+:**/build/reports/spotbugs/*.xml"
        }
        xmlReport {
            id = "BUILD_EXT_1815"
            reportType = XmlReport.XmlReportType.JUNIT
            rules = """
                +:**/build/test-results/integrationTest/*.xml
                +:**/build/test-results/test/*.xml
            """.trimIndent()
        }
        xmlReport {
            id = "BUILD_EXT_1817"
            reportType = XmlReport.XmlReportType.CHECKSTYLE
            rules = "+:**/build/reports/checkstyle/*.xml"
        }
    }

    requirements {
        doesNotContain("env.OS_TYPE", "WIN", "RQ_2875")
    }

    triggers {
        // Weekly heartbeat, MAIN ONLY. The inherited Schedule trigger (TRIGGER_1006,
        // Sundays 10:00 UTC) fired on EVERY active branch, rebuilding the whole
        // [2.x] fan-out on weekends. It is disabled below and replaced by this
        // schedule scoped to the default branch; downstream AUTO configs reach main
        // through their finishBuildTrigger off [1.0]. (TRIGGER_1003, the per-commit
        // VCS trigger, stays — normal per-branch CI on check-in.)
        schedule {
            schedulingPolicy = weekly {
                timezone = "UTC"
                dayOfWeek = ScheduleTrigger.DAY.Sunday
                hour = 10
            }
            branchFilter = "+:<default>"
            triggerBuild = always()
        }
    }

    disableSettings("TRIGGER_1006")
})

// [2.1] Integration & DB Tests — runs the heavy @Tag("integration") DB suite (Postgres
// Testcontainers / full Spring context, across server/client/light-client), triggered off
// id10 alongside the validate fan-out. This is the ONLY thing split out of [1.0]
// (tagged out of `build`/`check`); it is a release gate via id40's snapshot below.
// automation:test runs in [1.0] (via `build`), NOT here.
object id12IntegrationDbTestsAuto : BuildType({
    templates(AbsoluteId("Octopus_OctopusGradleBuild"))
    id("12IntegrationDbTestsAuto")
    name = "[2.1] Integration & DB Tests [AUTO]"

    buildNumberPattern = "%BUILD_NUMBER%"

    artifactRules = """
        **/*.log => logs.zip
        %ARTIFACT_PATH%
        **/reports
        **/test-results
    """.trimIndent()

    params {
        param("ARTIFACT_PATH", """      **/build/reports/** => reports
      **/build/test-results/**/*.xml => test-results
      build/**/logs/** => logs
      build/**/diagnostics/** => diagnostics""")
        // Pure DB/Spring heavy suite only. automation:test is intentionally NOT here: `build` in
        // [1.0] already runs it. dbTest itself pulls no docker/publish task.
        param("GRADLE_TASK", ":components-registry-service-server:dbTest :components-registry-service-client:dbTest :components-registry-service-light-client:dbTest")
        param("COMPONENTS_REGISTRY_BRANCH", "master")
        param("BUILD_NUMBER", "${id10CompileUtAuto.depParamRefs.buildNumber}")
    }

    steps {
        // Separate step: its Gradle and Kotlin daemons exit before dbTest, which needs the agent memory.
        gradle {
            name = "Compile tests"
            id = "COMPILE_TESTS"
            tasks = "clean :components-registry-service-server:testClasses :components-registry-service-client:testClasses :components-registry-service-light-client:testClasses"
            workingDir = "%WORK_DIR%"
            gradleParams = """
                --info
                %GRADLE_STANDARD_PARAMETERS%
            """.trimIndent()
            enableStacktrace = true
            jdkHome = "%env.JAVA_HOME%"
            jvmArgs = "%JDK_CMDLINE_PARAMETERS%"
            dockerRunParameters = "--userns=keep-id -e JAVA_HOME=/opt/java/openjdk -v %env.BUILD_ENV%:/opt/BUILD_ENV -v %teamcity.build.checkoutDir%:/home/tcagent/work -v %teamcity.agent.jvm.user.home%:/home/tcagent -w /home/tcagent/work -e TZ=Europe/Brussels"
            param("org.jfrog.artifactory.selectedDeployableServer.defaultModuleVersionConfiguration", "GLOBAL")
        }
        gradle {
            name = "Gradle Integration & DB Tests"
            id = "RUNNER_1768"
            tasks = "%GRADLE_TASK%"
            workingDir = "%WORK_DIR%"
            gradleParams = """
                --info
                %GRADLE_STANDARD_PARAMETERS%
            """.trimIndent()
            enableStacktrace = true
            jdkHome = "%env.JAVA_HOME%"
            jvmArgs = "%JDK_CMDLINE_PARAMETERS%"
            dockerRunParameters = "--userns=keep-id -e JAVA_HOME=/opt/java/openjdk -v %env.BUILD_ENV%:/opt/BUILD_ENV -v %teamcity.build.checkoutDir%:/home/tcagent/work -v %teamcity.agent.jvm.user.home%:/home/tcagent -w /home/tcagent/work -e TZ=Europe/Brussels"
            param("org.jfrog.artifactory.selectedDeployableServer.defaultModuleVersionConfiguration", "GLOBAL")
        }
        // Re-pin the build number to the upstream [1.0] chain number as the LAST
        // step (point 6). The template's "Calculate build parameters" meta-runner
        // (RUNNER_1720) emits `##teamcity[buildNumber '<ver>-%build.counter%']` at
        // runtime, which OVERRIDES this config's `buildNumberPattern = "%BUILD_NUMBER%"`
        // and made [2.1] show its OWN counter (e.g. 3.0.4-451) instead of the chain
        // number every sibling shows (3.0.4-4287). We keep RUNNER_1720 enabled (it also
        // computes PROJECT_VERSION / CURRENT_COMMIT that the gradle step may rely on)
        // and simply emit a LATER buildNumber service message — TeamCity honours the
        // last one — so [2.1] ends up tagged with %BUILD_NUMBER% (= [1.0]'s build.number).
        script {
            name = "Pin chain build number"
            id = "PIN_BUILD_NUMBER"
            scriptContent = "echo \"##teamcity[buildNumber '%BUILD_NUMBER%']\""
        }
        stepsOrder = arrayListOf("RUNNER_1720", "COMPILE_TESTS", "RUNNER_1768", "PIN_BUILD_NUMBER")
    }

    failureConditions {
        executionTimeoutMin = 45
    }

    features {
        xmlReport {
            id = "BUILD_EXT_1815"
            reportType = XmlReport.XmlReportType.JUNIT
            rules = "+:**/build/test-results/dbTest/*.xml"
        }
    }

    requirements {
        doesNotContain("env.OS_TYPE", "WIN", "RQ_2875")
    }

    triggers {
        finishBuildTrigger {
            buildType = "${id10CompileUtAuto.id}"
            successfulOnly = true
            branchFilter = "+:*"
        }
    }

    dependencies {
        snapshot(id10CompileUtAuto) {
            onDependencyFailure = FailureAction.FAIL_TO_START
            // Reuse a suitable successful [1.0] instead of forcing a fresh one
            // ("Do not run new build if there is a suitable one").
            reuseBuilds = ReuseBuilds.SUCCESSFUL
        }
    }

    // Disable the inherited triggers from Octopus_OctopusGradleBuild:
    //   TRIGGER_1003 — VCS Trigger (fires on every commit on every branch)
    //   TRIGGER_1006 — Schedule Trigger (weekly, Sundays 10:00 UTC, all branches)
    // [2.1] is driven by the finishBuildTrigger off [1.0] above; a VCS-check-in
    // trigger here only double-runs the heavy DB suite (once off the commit,
    // once off [1.0] finishing). The Schedule trigger is dropped too — the weekend
    // run is now MAIN-ONLY via [1.0]'s schedule → this config's finishBuildTrigger.
    // (The build-number override is handled by the PIN_BUILD_NUMBER step above,
    // not by disabling RUNNER_1720.)
    disableSettings("TRIGGER_1003", "TRIGGER_1006")
})

// [1.1] Mutation Testing — PIT over the server's pure-logic packages (`..server.util..`,
// `..server.mapper..`; scope and thresholds in components-registry-service-server/build.gradle).
//
// DELIBERATELY OUTSIDE THE CHAIN. No snapshot dependency in either direction, no finishBuildTrigger:
// nothing waits for it and it waits for nothing, so it cannot delay or block [2.4] deploy or [4.0]
// release. That is the point — the mutation score says how well the tests would notice a regression,
// which is a review concern, not a "is this build shippable" concern.
//
// Limit of that guarantee, stated because it is easy to assume otherwise: this config uses the shared
// template, and TeamCity does not allow a build type to drop an inherited setting — snapshot
// dependencies in particular cannot be overridden. An empty `dependencies {}` block would generate
// nothing and neutralise nothing, so none is written here. What holds instead: the template declares no
// dependencies (verified via REST), and were it ever to gain one, EVERY config using it inherits it —
// [1.0] and the whole [2.x] fan-out included — which makes that a project-wide, visible change rather
// than a silent capture of this one build. A hard local invariant would mean not using the template,
// paying for it by re-implementing %WORK_DIR%, %GRADLE_STANDARD_PARAMETERS%, %JDK_CMDLINE_PARAMETERS%,
// the docker wiring and the RUNNER_1720 meta-runner; not worth it for that trade.
//
// Division of labour with GitHub, which also runs this analysis (.github/workflows/mutation.yml):
//   - GitHub, every PR touching the targeted paths — the per-change SIGNAL: fast feedback on the diff.
//     Not a gate today: the job is absent from `gate-merge.needs`, so a red run is visible but does not
//     block a merge. Adding it there is what would make the threshold blocking.
//   - here, weekly on the default branch — the ANALYTICS: a browsable HTML report in the artifact tree
//     (a GitHub Actions artifact is a zip you must download and unpack) and, via the stats step below,
//     a mutation-score chart across builds, which GitHub Actions has no equivalent for.
//     It also covers a blind spot of the GitHub trigger: that workflow only fires on changes to the
//     server module and the build files, so a change ELSEWHERE that weakens a mutant's fate (e.g. in
//     component-resolver-core, which the mappers call) does not run it. This weekly build catches that
//     drift on main.
object id11MutationTestingAuto : BuildType({
    templates(AbsoluteId("Octopus_OctopusGradleBuild"))
    id("11MutationTestingAuto")
    name = "[1.1] Mutation Testing [AUTO]"

    // Scoped to the PIT output only: this config produces no test-results, logs or diagnostics worth
    // keeping, and publishing `**/build/reports/**` wholesale would drag in every other module's
    // unrelated reports. The HTML report is published as a directory so it is browsable in place.
    //
    // The LEADING wildcard is deliberate. TeamCity drops the static part of the path before the first
    // wildcard, so `components-registry-service-server/build/reports/pitest/** => reports/pitest` would
    // flatten to `reports/pitest/index.html` — while `qualityReportsIndex` links reports by their
    // REPO-RELATIVE path (`../pitest/components-registry-service-server/build/reports/pitest/index.html`),
    // leaving a dead link. Starting the pattern with `**` preserves the whole relative structure, which is
    // also why [1.0] publishes `**/build/reports/** => reports` rather than a static prefix.
    artifactRules = """
        **/build/reports/pitest/** => reports/pitest
        build/reports/quality/** => reports/quality
    """.trimIndent()

    params {
        param("GRADLE_TASK", ":components-registry-service-server:pitest")
        param("COMPONENTS_REGISTRY_BRANCH", "master")
    }

    steps {
        gradle {
            name = "Gradle Mutation Testing"
            id = "RUNNER_1768"
            tasks = "%GRADLE_TASK%"
            workingDir = "%WORK_DIR%"
            gradleParams = """
                --info
                %GRADLE_STANDARD_PARAMETERS%
            """.trimIndent()
            enableStacktrace = true
            jdkHome = "%env.JAVA_HOME%"
            jvmArgs = "%JDK_CMDLINE_PARAMETERS%"
            dockerRunParameters = "--userns=keep-id -e JAVA_HOME=/opt/java/openjdk -v %env.BUILD_ENV%:/opt/BUILD_ENV -v %teamcity.build.checkoutDir%:/home/tcagent/work -v %teamcity.agent.jvm.user.home%:/home/tcagent -w /home/tcagent/work -e TZ=Europe/Brussels"
            param("org.jfrog.artifactory.selectedDeployableServer.defaultModuleVersionConfiguration", "GLOBAL")
        }
        // Regenerates build/reports/quality/index.html so the published report set has its documented
        // single entry point (AGENTS.md §Reports). A separate step rather than an extra task on the line
        // above: Gradle gives no ordering guarantee between two independent requested tasks, and the index
        // must be written AFTER the PIT report exists or its section is silently omitted.
        //
        // ALWAYS, for the same reason as the stats step below: a threshold failure is exactly when someone
        // wants to open the report.
        gradle {
            name = "Quality reports index"
            id = "RUNNER_QUALITY_INDEX"
            executionMode = BuildStep.ExecutionMode.ALWAYS
            tasks = "qualityReportsIndex"
            workingDir = "%WORK_DIR%"
            gradleParams = """
                --info
                %GRADLE_STANDARD_PARAMETERS%
            """.trimIndent()
            enableStacktrace = true
            jdkHome = "%env.JAVA_HOME%"
            jvmArgs = "%JDK_CMDLINE_PARAMETERS%"
            dockerRunParameters = "--userns=keep-id -e JAVA_HOME=/opt/java/openjdk -v %env.BUILD_ENV%:/opt/BUILD_ENV -v %teamcity.build.checkoutDir%:/home/tcagent/work -v %teamcity.agent.jvm.user.home%:/home/tcagent -w /home/tcagent/work -e TZ=Europe/Brussels"
        }
        // Turns the score into a tracked TeamCity statistic (charted per build) and puts the headline on
        // the build overview. Reporting only — the pass/fail verdict stays with the `pitest` task, which
        // owns mutationThreshold/coverageThreshold.
        //
        // ALWAYS is load-bearing, not defensive: `pitest` FAILS the build when the score drops below
        // mutationThreshold, and with the default execution mode TeamCity would skip this step precisely
        // then — so the one score that most needs to land on the chart and in the build status would be
        // the one that never does. The script tolerates a missing report and never fails the build.
        script {
            name = "Report mutation statistics"
            id = "REPORT_MUTATION_STATS"
            executionMode = BuildStep.ExecutionMode.ALWAYS
            scriptContent = "scripts/teamcity/report-mutation-stats.sh"
        }
        stepsOrder = arrayListOf("RUNNER_1720", "RUNNER_1768", "RUNNER_QUALITY_INDEX", "REPORT_MUTATION_STATS")
    }

    failureConditions {
        // A cold run (no PIT history) took ~8 min on a GitHub runner; 60 min is a generous ceiling that
        // still fails a hung analysis rather than occupying an agent indefinitely.
        executionTimeoutMin = 60
    }

    requirements {
        doesNotContain("env.OS_TYPE", "WIN", "RQ_2875")
    }

    triggers {
        // Weekly, DEFAULT BRANCH ONLY — same shape as [1.0]'s heartbeat, one hour later so the two never
        // contend for an agent ([1.0]'s Sunday run fans out into the whole [2.x] chain). Per-branch runs
        // are deliberately absent: per-PR feedback is GitHub's job. Run this config manually to inspect a
        // specific branch.
        //
        // This schedule is why the name carries [AUTO] rather than [MANUAL] despite the config sitting
        // outside the chain: [AUTO] in this project means "fires by itself" (like [1.0]'s VCS+schedule and
        // the [2.x] finishBuildTriggers). Dropping this trigger would leave the score chart empty unless
        // somebody remembered to press the button, which is the one thing this config exists to avoid.
        schedule {
            schedulingPolicy = weekly {
                timezone = "UTC"
                dayOfWeek = ScheduleTrigger.DAY.Sunday
                hour = 11
            }
            branchFilter = "+:<default>"
            triggerBuild = always()
        }
    }

    // Disable the inherited triggers from Octopus_OctopusGradleBuild:
    //   TRIGGER_1003 — VCS Trigger (would run the analysis on every commit on every branch)
    //   TRIGGER_1006 — Schedule Trigger (weekly on ALL branches; replaced by the main-only one above)
    disableSettings("TRIGGER_1003", "TRIGGER_1006")
})

object id20ValidateComponentsRegistryProductionDataAuto : BuildType({
    id("20ValidateComponentsRegistryProductionDataAuto")
    name = "[2.0] Validate Git-based Components Registry [AUTO]"

    // Resolves the [1.0] candidate (components-registry-service.version=%BUILD_NUMBER%) from the
    // dev repository; this project's [1.0] does not upload it (see its GRADLE_TASK).
    paused = true

    artifactRules = "%COMPONENTS_REGISTRY_CHECKOUT_DIR% => %COMPONENTS_REGISTRY_CHECKOUT_DIR%"
    buildNumberPattern = "%BUILD_NUMBER%"

    params {
        param("BUILD_NUMBER", "${id10CompileUtAuto.depParamRefs.buildNumber}")
    }

    vcs {
        root(AbsoluteId("Octopus_OctopusComponents_OctopusGithubVcsRoot"))
        root(ComponentsRegistry, "+:. => %COMPONENTS_REGISTRY_CHECKOUT_DIR%")
    }

    steps {
        gradle {
            tasks = "validateConfig"
            buildFile = "build.gradle"
            workingDir = "%COMPONENTS_REGISTRY_CHECKOUT_DIR%"
            gradleParams = """
                --info
                -PtargetPath=%teamcity.build.workingDir%/src/main/resources
                -Pcomponents-registry-service.version=%BUILD_NUMBER%
                -Puse_dev_repository=all
                -Pemployee-service.url=%EMPLOYEE_SERVICE_URL%
                -Pemployee-service.username=%EMPLOYEE_SERVICE_USERNAME%
                -Pemployee-service.password=%EMPLOYEE_SERVICE_PASSWORD%
            """.trimIndent()
            enableStacktrace = true
            jdkHome = "%env.JAVA_HOME%"
            jvmArgs = "-Duser.home=%teamcity.agent.jvm.user.home%"
            param("org.jfrog.artifactory.selectedDeployableServer.defaultModuleVersionConfiguration", "GLOBAL")
        }
    }

    triggers {
        finishBuildTrigger {
            buildType = "${id10CompileUtAuto.id}"
            successfulOnly = true
            branchFilter = "+:*"
        }
    }

    features {
        swabra {
        }
    }

    dependencies {
        snapshot(id10CompileUtAuto) {
            onDependencyFailure = FailureAction.FAIL_TO_START
            // Reuse a suitable successful [1.0] rather than forcing a fresh one.
            reuseBuilds = ReuseBuilds.SUCCESSFUL
        }
        artifacts(AbsoluteId("bt774")) {
            buildRule = lastSuccessful()
            artifactRules = ".teamcity/settings/digest.txt"
        }
    }
})

object id30DeployToOkdQaDevAuto : BuildType({
    templates(AbsoluteId("RnDProcessesAutomation_IdpComponentOkdDeploy"))
    id("30DeployToOkdQaDevAuto")
    name = "[2.4] Deploy to OKD QA DEV [AUTO]"

    params {
        param("OKD_SERVER_URL", "%OKD_SERVER_DEV_URL%")
        param("BUILD_NUMBER", "${id10CompileUtAuto.depParamRefs.buildNumber}")
        param("TEAMS_NOTIFICATION_CHANNEL", "")
        param("OKD_SA_TOKEN", "%OKD_SA_QA_TOKEN%")
    }

    triggers {
        // Fire the QA-DEV deploy DIRECTLY off [1.0] Compile&UT, in parallel with
        // the [2.0]–[2.1] test/validate fan-out — QA availability no longer
        // waits on Validate or the heavy DB suite. None of them gate the
        // deploy; they gate the RELEASE instead (see id40's snapshot set). The
        // deployed image is [1.0]'s (dockerPushImage).
        finishBuildTrigger {
            id = "TRIGGER_1015"
            buildType = "${id10CompileUtAuto.id}"
            successfulOnly = true
        }
    }

    dependencies {
        snapshot(id10CompileUtAuto) {
            onDependencyFailure = FailureAction.FAIL_TO_START
            // Reuse a suitable successful [1.0] rather than forcing a fresh one.
            reuseBuilds = ReuseBuilds.SUCCESSFUL
        }
    }
})

object id30Step2AggregateAuto : BuildType({
    templates(AbsoluteId("RDDepartment_PostGithubStatus"))
    id("29Step2AggregateAuto")
    name = "[3.0] Step 2 Aggregate [AUTO]"

    // Surface [1.0]'s build number so the whole chain (id10 = id12 = … = id29)
    // shows the same version tag in the TC chain view.
    buildNumberPattern = "%BUILD_NUMBER%"

    params {
        param("BUILD_NUMBER", "${id10CompileUtAuto.depParamRefs.buildNumber}")
    }

    triggers {
        finishBuildTrigger {
            buildType = "${id10CompileUtAuto.id}"
            successfulOnly = true
            branchFilter = "+:*"
        }
    }

    dependencies {
        // [1.0] Compile & UT included so the single "Build Validation" status also
        // covers compile + unit tests, not just the [2.x] fan-out.
        snapshot(id10CompileUtAuto) {
            reuseBuilds = ReuseBuilds.SUCCESSFUL
            onDependencyFailure = FailureAction.ADD_PROBLEM
        }
        snapshot(id12IntegrationDbTestsAuto) {
            reuseBuilds = ReuseBuilds.SUCCESSFUL
            onDependencyFailure = FailureAction.ADD_PROBLEM
        }
    }

    failureConditions {
        executionTimeoutMin = 10
    }
})

object id40ReleaseManual : BuildType({
    templates(AbsoluteId("Octopus_OctopusComponents_OctopusRelease"))
    id("40ReleaseManual")
    name = "[4.0] Release [MANUAL]"

    params {
        param("CURRENT_COMMIT", "${id10CompileUtAuto.depParamRefs["CURRENT_COMMIT"]}")
        param("BUILD_NUMBER", "${id10CompileUtAuto.depParamRefs.buildNumber}")
        param("PROJECT_VERSION", "${id10CompileUtAuto.depParamRefs["PROJECT_VERSION"]}")
        param("env.OCTOPUS_GITHUB_TOKEN", "%OCTOPUS_GITHUB_TOKEN%")
    }

    vcs {
        excludeDefaultBranchChanges = true
    }

    steps {
        kotlinFile {
            name = "Call GitHub Release (Kotlin)"
            id = "RUNNER_155"
            path = "octopus-base/teamcity/scripts/CallGitHubRelease.main.kts"
            compiler = "%teamcity.tool.kotlin.compiler.1.5.32%"
            arguments = "%OCTOPUS_MODULE_NAME% %OCTOPUS_GITHUB_TOKEN% %CURRENT_COMMIT% %PROJECT_VERSION% %OCTOPUS_RELEASE_TIMEOUT% %OCTOPUS_RELEASE_EVENT_TYPE%"
            jdkHome = "%env.JDK_18%"
        }
    }

    // A release can only cut when the full quality fan-out passed for the SAME
    // source revision. [2.4] deploy and [2.1] integration both snapshot the same
    // [1.0], so TeamCity pins every one of them — and this release — to a single
    // [1.0] build. Release params still come from [1.0] (reachable via any of these
    // deps); the extra gates only block, they are not a source of release parameters.
    // reuseBuilds = SUCCESSFUL so a release reuses the green fan-out builds already
    // produced for that [1.0] instead of re-running the heavy DB suite.
    dependencies {
        snapshot(id30DeployToOkdQaDevAuto) {
            reuseBuilds = ReuseBuilds.SUCCESSFUL
            onDependencyFailure = FailureAction.FAIL_TO_START
        }
        snapshot(id12IntegrationDbTestsAuto) {
            reuseBuilds = ReuseBuilds.SUCCESSFUL
            onDependencyFailure = FailureAction.FAIL_TO_START
        }
    }
})

object id50ReleasePostProcessingAuto : BuildType({
    templates(AbsoluteId("Octopus_OctopusComponents_HOctopusTest_OctopusReleasePostProcessing"))
    id("50ReleasePostProcessingAuto")
    name = "[5.0] Release Post Processing [AUTO]"

    params {
        param("env.JAVA_HOME", "%env.JDK_ZULU_17_x64%")
        // Redirect the template's "Update latest release version" step to the
        // parent `Octopus` project: this project is read-only (versioned
        // settings), so a REST PUT against it gets 500 ReadOnlyEntityException.
        param("TEAMCITY_UPDATE_PROJECT_IDS", "Octopus")
        param("TEAMCITY_UPDATE_PARAMETER_NAME", "LAST_RELEASE_VERSION_COMPONENTS_REGISTRY_SERVICE")
    }
})

object id60DeployToOkdQaGhAuto : BuildType({
    templates(AbsoluteId("RnDProcessesAutomation_IdpComponentOkdDeploy"))
    id("60DeployToOkdQaGhAuto")
    name = "[6.0] Deploy to OKD QA GH [AUTO]"

    params {
        param("OKD_SERVER_URL", "%OKD_SERVER_DEV_URL%")
        param("BUILD_NUMBER", "${id50ReleasePostProcessingAuto.depParamRefs.buildNumber}")
        param("TEAMS_NOTIFICATION_CHANNEL", "")
        param("OKD_SA_TOKEN", "%OKD_SA_QA_TOKEN%")
    }

    triggers {
        finishBuildTrigger {
            id = "TRIGGER_18"
            buildType = "${id50ReleasePostProcessingAuto.id}"
            successfulOnly = true
        }
    }

    dependencies {
        snapshot(id50ReleasePostProcessingAuto) {
            onDependencyFailure = FailureAction.FAIL_TO_START
            reuseBuilds = ReuseBuilds.SUCCESSFUL
        }
    }
})

object id70DeployToOkdProdManual_2 : BuildType({
    templates(AbsoluteId("RnDProcessesAutomation_IdpComponentOkdDeploy"))
    id("70DeployToOkdProdManual_2")
    name = "[7.0] Deploy to OKD PROD [MANUAL]"

    params {
        param("TEAMCITY_UPDATE_PROJECT_IDS", "%RELEASE_DOWNSTREAM_TC_PROJECT_IDS%")
        param("TEAMCITY_UPDATE_BUILD_CONFIGURATION_IDS", "")
        param("OKD_SERVER_URL", "%OKD_SERVER_PROD_URL%")
        param("BUILD_VERSION", "%BUILD_NUMBER%")
        param("ESCROW_AUTOMATION_TOOL_LINK", "%ESCROW_AUTOMATION_TOOL_URL%")
        param("TEAMCITY_UPDATE_PARAMETER_NAME", "COMPONENTS_REGISTRY_SERVICE_VERSION")
        param("WIKI_USER", "%WIKI_RELENG_USER%")
        param("WIKI_PAGE_HEADER", "%COMPONENTS_REGISTRY_WIKI_PAGE_HEADER%")
        param("WIKI_SPACE_KEY", "%COMPONENTS_REGISTRY_WIKI_SPACE_KEY%")
        param("WIKI_PAGE_ID", "%COMPONENTS_REGISTRY_WIKI_PAGE_ID%")
        param("DEPLOYMENT_ENVIRONMENT", "production")
        param("COMPONENTS_REGISTRY_VALIDATION_LINK", "%COMPONENTS_REGISTRY_VALIDATION_URL%")
        param("TEAMCITY_UPDATE_PARAMETER_VALUE", "%BUILD_NUMBER%")
        param("OKD_SA_TOKEN", "%OKD_SA_PROD_TOKEN%")
        param("COMPONENTS_REGISTRY_LINK", "%COMPONENTS_REGISTRY_BROWSE_URL%")
        param("BUILD_NUMBER", "${id60DeployToOkdQaGhAuto.depParamRefs["BUILD_NUMBER"]}")
        param("RELEASE_MANAGEMENT_AUTOMATION_LINK", "%RELEASE_MANAGEMENT_AUTOMATION_URL%")
        param("GLOSSARY_COMPONENT_LINK", "%GLOSSARY_COMPONENT_URL%")
        param("SERVICE_DESK_LINK", "%SERVICE_DESK_URL%/secure/Dashboard.jspa")
        password("WIKI_PASSWORD", "%WIKI_RELENG_PASSWORD%")
    }

    steps {
        step {
            name = "Update TeamCity project and (or) build type parameter"
            id = "RUNNER_49"
            type = "UpdateTeamCityProjectsAndBuildConfigurationsParameter"
            executionMode = BuildStep.ExecutionMode.DEFAULT
            param("TEAMCITY_UPDATE_BUILD_CONFIGURATION_IDS", "%TEAMCITY_UPDATE_BUILD_CONFIGURATION_IDS%")
            param("TEAMCITY_UPDATE_PROJECT_IDS", "%TEAMCITY_UPDATE_PROJECT_IDS%")
            param("TEAMCITY_UPDATE_PARAMETER_NAME", "%TEAMCITY_UPDATE_PARAMETER_NAME%")
            param("TEAMCITY_UPDATE_PARAMETER_VALUE", "%TEAMCITY_UPDATE_PARAMETER_VALUE%")
            param("UPDATE_TEAMCITY_PARAMETERS_GRADLE_PARAMETERS", "--info --teamcityUrl=%TEAMCITY_URL% --teamcityUser=%TEAMCITY_REST_USER% --teamcityPassword=%TEAMCITY_REST_API_USER_PASSWORD% --parameterName=%TEAMCITY_UPDATE_PARAMETER_NAME% --parameterValue=%TEAMCITY_UPDATE_PARAMETER_VALUE%")
        }
        step {
            name = "Clone Component Sources"
            id = "RUNNER_862"
            type = "CloneGitRepository"
            executionMode = BuildStep.ExecutionMode.DEFAULT
            param("BRANCH", "v%BUILD_VERSION%")
            param("REUSE", "false")
            param("teamcity.step.phase", "")
            param("DIRECTORY", "octopus-%COMPONENT_NAME%")
            param("REPOSITORY_URL", "https://github.com/octopusden/octopus-%COMPONENT_NAME%.git")
        }
        gradle {
            name = "Publish documentation on wiki"
            id = "RUNNER_869"
            tasks = "adocPublishToWiki"
            workingDir = "octopus-%COMPONENT_NAME%"
            gradleParams = """-Pdocker.registry=%DOCKER_REGISTRY% -Pwiki.url=%WIKI_URL% -Pwiki.username=%WIKI_USER% -Pwiki.password=%WIKI_PASSWORD% -Pwiki.space-key=%WIKI_SPACE_KEY% -Pwiki.page-id=%WIKI_PAGE_ID% -Padoc.glossary-component-link=%GLOSSARY_COMPONENT_LINK% -Padoc.components-registry-portal-link=%COMPONENTS_REGISTRY_PORTAL_LINK% -Padoc.components-registry-swagger-link=%COMPONENTS_REGISTRY_SWAGGER_LINK% -Padoc.release-management-automation-link=%RELEASE_MANAGEMENT_AUTOMATION_LINK% -Padoc.escrow-automation-tool-link=%ESCROW_AUTOMATION_TOOL_LINK% -Padoc.components-registry-validation-link=%COMPONENTS_REGISTRY_VALIDATION_LINK% -Padoc.service-desk-link=%SERVICE_DESK_LINK% "-Padoc.header=%WIKI_PAGE_HEADER%""""
            enableStacktrace = true
            jdkHome = "%env.JAVA_HOME%"
            jvmArgs = "-Duser.home=%teamcity.agent.jvm.user.home%"
            param("org.jfrog.artifactory.selectedDeployableServer.defaultModuleVersionConfiguration", "GLOBAL")
        }
        stepsOrder = arrayListOf("RUNNER_3344", "RUNNER_3529", "RUNNER_3370", "RUNNER_3371", "RUNNER_3373", "RUNNER_3530", "RUNNER_3544", "RUNNER_49", "RUNNER_2659", "RUNNER_3059", "RUNNER_862", "RUNNER_869")
    }

    dependencies {
        snapshot(id60DeployToOkdQaGhAuto) {
            onDependencyFailure = FailureAction.FAIL_TO_START
            reuseBuilds = ReuseBuilds.SUCCESSFUL
        }
    }
})

// Replaces the QA database's CRS schema with a copy of production. Production is only read: see the
// header of scripts/teamcity/recreate-qa-db-from-prod.sh for the guards. The QA application is not
// restarted and no migrations run; whoever presses the button redeploys the QA version they need.
// Runbook: docs/registry/deployment/qa-db-refresh.md.
//
// Hosts are UI parameters on the parent project (CRS_PROD_DB_HOST, CRS_QA_DB_HOST); credentials come
// from Vault through the inherited HashiCorp Vault connection. The env.* params are read-only, so a
// custom run cannot edit them; the parent-project parameters they reference can still be overridden by
// a custom run, which the script's cluster-identity check and the SELECT-only production role contain
// (see the runbook).
object id80RecreateQaDbFromProdManual : BuildType({
    id("80RecreateQaDbFromProdManual")
    name = "[8.0] Recreate QA DB from PROD [MANUAL]"
    description = "Copies the production CRS schema over QA; the previous QA schema is kept as an artifact"

    // One run at a time: two concurrent copies would race on the same QA schema.
    maxRunningBuilds = 1

    artifactRules = "qa-backup/qa-before-recreate.sql.gz"

    params {
        // Vault references cannot be composed from other parameters, so the mount is spelled out in each
        // one. The config-server mount is KV v2 (octopus-config-server: kv-version 2), hence "/data/".
        // The part after "!/" is a JsonPath: a key containing dots needs the bracket form, or it is read
        // as a nested path and does not resolve.
        text("env.SRC_HOST", "%CRS_PROD_DB_HOST%", readOnly = true, allowEmpty = false)
        text("env.SRC_PORT", "5432", readOnly = true, allowEmpty = false)
        text("env.SRC_DB", "components-registry", readOnly = true, allowEmpty = false)
        // A role holding only pg_read_all_data.
        text("env.SRC_USER", "%vault:f1-config-server/data/teamcity-crs-qa-refresh!/prod_readonly_username%", readOnly = true, allowEmpty = false)
        password("env.SRC_PASSWORD", "%vault:f1-config-server/data/teamcity-crs-qa-refresh!/prod_readonly_password%", readOnly = true)

        text("env.DST_HOST", "%CRS_QA_DB_HOST%", readOnly = true, allowEmpty = false)
        text("env.DST_PORT", "5432", readOnly = true, allowEmpty = false)
        text("env.DST_DB", "components-registry", readOnly = true, allowEmpty = false)
        // The QA application's own datasource credentials (the profile-less secret; production overrides
        // them from -cloud-prod), so a password rotation needs no change here.
        text("env.DST_USER", "%vault:f1-config-server/data/components-registry-service!/['spring.datasource.username']%", readOnly = true, allowEmpty = false)
        password("env.DST_PASSWORD", "%vault:f1-config-server/data/components-registry-service!/['spring.datasource.password']%", readOnly = true)

        text("env.DB_SCHEMA", "components-registry", readOnly = true, allowEmpty = false)
        text("env.QA_BACKUP_FILE", "qa-backup/qa-before-recreate.sql.gz", readOnly = true, allowEmpty = false)
    }

    vcs {
        root(DslContext.settingsRoot)
        // The step runs the script from the checkout with the production credential in its environment,
        // so it must only ever run the reviewed script on the default branch.
        branchFilter = "+:<default>"
    }

    steps {
        script {
            name = "Copy the production schema over QA"
            id = "COPY_PROD_TO_QA"
            scriptContent = "bash scripts/teamcity/recreate-qa-db-from-prod.sh"
            // Client major version >= both servers (production 16, QA 17). Pulled through the corporate
            // mirror to avoid the Docker Hub rate limit.
            dockerImage = "%DOCKER_REGISTRY%/postgres:17"
            dockerImagePlatform = ScriptBuildStep.ImagePlatform.Linux
        }
    }

    failureConditions {
        // The copy is a few MB and takes seconds.
        executionTimeoutMin = 15
    }

    features {
        // The postgres image comes through the corporate registry, which needs a login.
        dockerSupport {
            id = "DockerSupport"
            loginToRegistry = on {
                dockerRegistryId = "PROJECT_EXT_177,PROJECT_EXT_350,PROJECT_EXT_351"
            }
        }
    }
})

object WL_Validation_id : BuildType({
    templates(AbsoluteId("OctopusWlValidator"))
    name = "WL Validation"

    params {
        param("OCTOPUS_MODULE_NAME", "octopus-components-registry-service")
    }
})
