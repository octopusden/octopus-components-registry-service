import static org.octopusden.octopus.escrow.BuildSystem.MAVEN
import static org.octopusden.octopus.escrow.RepositoryType.GIT

// Self-contained V1 DSL fixture for VcsSettingsVersionCutTest.
//
// Shape under test: the release format has more parts than the requested version
// ($major.$minor.$service vs "2.2"), while the major and line formats have fewer ($major).
// Non-strict normalization then matches only the major format and cuts "2.2" to "2"; the
// VCS tag must still be built from "2.2", not from "2" padded to "2.0.0".

Defaults {
    system = "NONE"
    releasesInDefaultBranch = true
    solution = false
    buildSystem = MAVEN
    repositoryType = GIT
    artifactId = /[\w-]+/
    tag = '$module-$version'
    jira {
        majorVersionFormat = '$major'
        lineVersionFormat = '$major'
        releaseVersionFormat = '$major.$minor.$service'
        customer {
            versionFormat = '$versionPrefix-$baseVersionFormat'
        }
    }
}

parentComponent {
    componentOwner = "user1"
    vcsUrl = "ssh://git@example/parent"
    groupId = "org.octopusden.octopus.parent"

    jira {
        projectKey = "PARENT"
    }
}

// The same formats with hotfixes enabled (a hotfix branch is set): a version in the hotfix
// format keeps it, other versions take the build format, a cut version is still kept.
hotfixComponent {
    componentOwner = "user1"
    groupId = "org.octopusden.octopus.hotfix"

    jira {
        projectKey = "HOTFIX"
        hotfixVersionFormat = '$major.$minor.$service-$fix'
    }
    vcsSettings {
        vcsUrl = "ssh://git@example/hotfixComponent"
        hotfixBranch = "hotfix"
    }
}

// The major format carries a numeric literal ($major.0). Normalization still matches "2.2" only
// by the major format and gives "2.0": as many parts as the requested version, with its minor
// replaced by the literal. The VCS tag must still be built from "2.2".
literalComponent {
    componentOwner = "user1"
    vcsUrl = "ssh://git@example/literal"
    groupId = "org.octopusden.octopus.literal"

    jira {
        projectKey = "LITERAL"
        majorVersionFormat = '$major.0'
    }
}

// A three-part version that only the line format matches, and the line format rounds the service
// part to tens ($serviceCBranch): "2.2.3" becomes "2.2.00". The format still uses the service
// part, so nothing is cut and the tag keeps the build format as before.
roundingComponent {
    componentOwner = "user1"
    vcsUrl = "ssh://git@example/rounding"
    groupId = "org.octopusden.octopus.rounding"

    jira {
        projectKey = "ROUNDING"
        majorVersionFormat = '$major.$minor.$service.$fix'
        releaseVersionFormat = '$major.$minor.$service.$fix'
        lineVersionFormat = '$major.$minor.$serviceCBranch'
    }
}

// The major format only tests the service part: $minorC adds one to the minor when the service is
// 99. "2.2.99" normalizes to "2.03", which carries no service; the tag keeps "2.2.99".
conditionalComponent {
    componentOwner = "user1"
    vcsUrl = "ssh://git@example/conditional"
    groupId = "org.octopusden.octopus.conditional"

    jira {
        projectKey = "CONDITIONAL"
        majorVersionFormat = '$major.$minorC'
        releaseVersionFormat = '$major.$minor.$service.$fix'
        lineVersionFormat = '$major.$minorC'
    }
}

// The major format skips the minor part ($major.$service): "2.0.3" normalizes to "2.3", which reads
// back as major.minor; the tag keeps "2.0.3". A part close to Int.MAX_VALUE is handled the same way.
skippingComponent {
    componentOwner = "user1"
    vcsUrl = "ssh://git@example/skipping"
    groupId = "org.octopusden.octopus.skipping"

    jira {
        projectKey = "SKIPPING"
        majorVersionFormat = '$major.$service'
        releaseVersionFormat = '$major.$minor.$service.$fix'
        lineVersionFormat = '$major.$service'
    }
}
