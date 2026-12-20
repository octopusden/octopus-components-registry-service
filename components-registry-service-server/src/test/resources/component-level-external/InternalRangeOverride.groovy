import static org.octopusden.octopus.escrow.BuildSystem.MAVEN
import static org.octopusden.octopus.escrow.RepositoryType.GIT

// SYS-120 fixture, the opposite case: a component whose component-level distribution is internal, and whose first
// version range overrides external to true. The component-level flag, carried by the open-ended range, decides.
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

intComponent {
    componentOwner = "user1"
    vcsUrl = "ssh://git@example/int"
    groupId = "org.octopusden.octopus.int"
    distribution {
        explicit = false
        external = false
        GAV = "org.octopusden.octopus.int:int-component:jar"
    }
    jira { projectKey = "INT" }
    "[1.0,2.0)" {
        distribution {
            explicit = false
            external = true
            GAV = "org.octopusden.octopus.int:int-component-legacy:jar"
        }
    }
    "[2.0,)" {}
}
