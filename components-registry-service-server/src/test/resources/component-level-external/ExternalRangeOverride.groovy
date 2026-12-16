import static org.octopusden.octopus.escrow.BuildSystem.MAVEN
import static org.octopusden.octopus.escrow.RepositoryType.GIT

// SYS-120 fixture: a component whose component-level distribution is external, and whose first version range
// overrides external to false. The component-level flag is the one SYS-120 states decides.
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

extComponent {
    componentOwner = "user1"
    vcsUrl = "ssh://git@example/ext"
    groupId = "org.octopusden.octopus.ext"
    distribution {
        explicit = false
        external = true
        GAV = "org.octopusden.octopus.ext:ext-component:jar"
    }
    jira { projectKey = "EXT" }
    "[1.0,2.0)" {
        distribution {
            explicit = false
            external = false
            GAV = "org.octopusden.octopus.ext:ext-component-legacy:jar"
        }
    }
    "[2.0,)" {}
}
