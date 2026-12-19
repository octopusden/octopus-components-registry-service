import static org.octopusden.octopus.escrow.BuildSystem.MAVEN
import static org.octopusden.octopus.escrow.RepositoryType.GIT

// SYS-120 fixture: the component-level distribution is external, and the open-ended range overrides external to false.
// The component-level flag decides: the component is external.
Defaults {
    system = "NONE"
    buildSystem = MAVEN
    repositoryType = GIT
    artifactId = /[\w-]+/
    tag = '$module-$version'
    jira {
        majorVersionFormat = '$major'
        releaseVersionFormat = '$major.$minor.$service'
        customer { versionFormat = '$versionPrefix-$baseVersionFormat' }
    }
}

extOpenComponent {
    componentOwner = "user1"
    vcsUrl = "ssh://git@example/extopen"
    groupId = "org.octopusden.octopus.extopen"
    distribution {
        explicit = false
        external = true
        GAV = "org.octopusden.octopus.extopen:ext-open-component:jar"
    }
    jira { projectKey = "EXTOPEN" }
    "[1.0,2.0)" {}
    "[2.0,)" {
        distribution {
            explicit = false
            external = false
            GAV = "org.octopusden.octopus.extopen:ext-open-component-internal:jar"
        }
    }
}
