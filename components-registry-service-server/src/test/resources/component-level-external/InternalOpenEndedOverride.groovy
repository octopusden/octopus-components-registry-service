import static org.octopusden.octopus.escrow.BuildSystem.MAVEN
import static org.octopusden.octopus.escrow.RepositoryType.GIT

// SYS-120 fixture: the component-level distribution is internal, and the open-ended range overrides external to true.
// The component-level flag decides: the component is internal.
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

intOpenComponent {
    componentOwner = "user1"
    vcsUrl = "ssh://git@example/intopen"
    groupId = "org.octopusden.octopus.intopen"
    distribution {
        explicit = false
        external = false
        GAV = "org.octopusden.octopus.intopen:int-open-component:jar"
    }
    jira { projectKey = "INTOPEN" }
    "[1.0,2.0)" {}
    "[2.0,)" {
        distribution {
            explicit = false
            external = true
            GAV = "org.octopusden.octopus.intopen:int-open-component-external:jar"
        }
    }
}
