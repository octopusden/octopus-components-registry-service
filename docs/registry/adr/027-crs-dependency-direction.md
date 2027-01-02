# ADR-027: CRS does not depend on its consumers

**Status:** Proposed. Policy ownership is decided. The RMS exception is temporary and awaits the consent of the RMS owner. The provider question and the [open facts](#facts-still-to-be-verified) remain.
**Issue:** [#622](https://github.com/octopusden/octopus-components-registry-service/issues/622)

## Context

CRS owns component metadata that other services read. If CRS calls a consumer, each new consumer needs a CRS change and the two services form a cycle. An asynchronous call has the same problem.

## Decision

Adding a consumer must not require a consumer-specific change in CRS.

| Kind | Meaning | Allowed in CRS |
|---|---|---|
| Provider | Remote service that CRS needs for its own operations | Yes, from approved locations |
| Library | Shared code that runs in-process | Yes, when listed |
| Internal | Code built in this repository, or access to a resource on the CRS classpath. No remote call | Yes, when listed |
| Consumer | Service that uses registry data | No. It calls CRS or reads a consumer-neutral event |
| Exception | Deviation from these rules | Only with a recorded decision |

[`architecture-policy.json`](../../../components-registry-service-server/architecture-policy.json) lists every approved dependency with its owner, rationale and outage behaviour. It is edited by hand only. The CRS maintainers own every entry. The CRS technical lead approves exceptions with the consent of the owner of the remote service. [Section 5.3](../non-functional-spec.md#53-architecture-fitness-functions-archunit) describes the checks that read it.

### Package names that differ from artifacts

| Package | Artifact |
|---|---|
| `org.octopusden.employee` | `org.octopusden.octopus.employee:client`, `:common` |
| `org.octopusden.cloud.commons.security` | `org.octopusden.octopus-cloud-commons:octopus-security-common` |
| `org.octopusden.octopus.infrastructure.{teamcity,jira,client.commons}` | `org.octopusden.octopus.octopus-external-systems-clients:{teamcity-client,jira-client,client-commons}` |
| `org.octopusden.releng.versions` | `org.octopusden.octopus.releng:versions-api` (checked against the JAR by `DependencyPolicyLintTest`) |
| `org.octopusden.octopus.releng` | `org.octopusden.octopus.releng:releng-lib` (checked against the JAR by `DependencyPolicyArchTest`) |

`org.octopusden.octopus.infrastructure` is also the Maven group of CRS itself, so neither check exempts it as a whole.

The `org.octopusden.octopus.escrow` and `org.octopusden.octopus.validation` packages do not carry the registry name, but the policy approves them as code built in this repository. `DependencyPolicyArchTest` fails if a type that the server uses from them, or from the registry `api` and `core` packages, does not come from a project listed in the policy.

### Temporary exception and technical debt: RMS

CRS and the release management service (RMS) call each other:

- **CRS to RMS:** `DefaultRMSClient.getBuilds` reads registered Java and Maven versions through a handwritten client. When the integration is enabled, `RMSOverrideGate.check` rejects changes to these versions that RMS cannot confirm.
- **RMS to CRS:** the owner confirmed calls in the RMS classes `ComponentRegistryServiceImpl` and `UtilityServiceImpl`.

The owner accepted the existing dependency of CRS on RMS as a temporary exception for CRS. The required consent of the RMS owner is pending. The two-way dependency is technical debt. See [the removal issue](https://github.com/octopusden/octopus-components-registry-service/issues/633).

The exception must not be extended with new operations, endpoints, client types or locations. The ArchUnit rule enforces the listed client types and locations. A new operation or endpoint inside an approved file is visible only in review.

### Proposals for owner review

Only the service owners can answer the question about providers. The CRS code does not show which services call CRS.

- **Providers:** auth server, Employee, VCS facade, Jira and TeamCity. Question to each owner: does the service also call CRS?
- **Framework channels:** Spring Cloud Config, the Eureka client and JGit also open outbound connections. The policy records them as `config-server`, `eureka` and `git-remote`, but no rule restricts them. Of the three JGit classes reviewed, `GitVcsServiceImpl` and `GitHistoryImportServiceImpl` clone from the configured remote, and `GitTagResolver` reads only the local clone.

### Failure behaviour

"Not found" means that the remote service answered and reported the object as missing. Each row describes only the class it names.

| Entry | Class and method | Not found | Other error | No client or blank URL |
|---|---|---|---|---|
| `vcs-facade` | `RepositoryChecker.check` | `UNKNOWN`, `SYSTEM_UNAVAILABLE`: absence is not confirmed | `UNKNOWN`, `SYSTEM_UNAVAILABLE`; `REGISTRY_DATA` when the message says that no VCS service is configured for the URL | `UNKNOWN`, `NOT_CONFIGURED` |
| `vcs-facade` | `LivenessProbe.probeVcs` | Live | Not live; live when the message says that no VCS service is configured for the URL | Not live |
| `jira-issue-search` | `JiraIssuesChecker.checkPair`, `searchOpenIssues` | Not distinguished from other errors | `UNKNOWN`, `SYSTEM_UNAVAILABLE`; pages already read are discarded | `UNKNOWN`, `NOT_CONFIGURED` |
| `jira-issue-search` | `LivenessProbe.probeJiraIssues` | Not distinguished from other errors | Not live; `probe` reuses the result for project reads | Not live |
| `jira` | `JiraProjectChecker.checkProject` | Not distinguished from other errors | `UNKNOWN`, `SYSTEM_UNAVAILABLE` | `UNKNOWN`, `NOT_CONFIGURED`; the same, before any call, when no retired categories are configured |
| `teamcity` | `TcDescendantLookup.findDescendantsAndSelf` | `ProjectAbsent` when the root lookup gives a 404 or an empty result | `SystemUnavailable`, including a 404 from the descendant query | `SystemUnavailable` |
| `teamcity` | `CachingEnrichedTcProjectFetcher.fetch` | `null` for an empty result, which is cached; a 404 is thrown | The exception reaches the caller and is not cached. A result still in the cache is returned without a call | Not checked in this class |
| `teamcity` | `LivenessProbe.probeTeamcity` | Not distinguished from other errors | Not live | Not live, decided in `probe` |
| `teamcity` | `ExternalTcProjectFetcher.findByComponentNames` | Not distinguished from other errors | Logged and rethrown | `TeamcitySyncService.resync` throws before the call |
| `teamcity` | `TeamcityValidationService.validate` | The project counts as failed and keeps its previous findings | The same; the run continues | Not checked in this class |
| `teamcity` | `TeamcityValidationService.rootsFinding` | The component is skipped | The component is skipped | Not checked in this class |
| `auth-server` | `AuthServerClient` constructor | Not distinguished from other errors | `OAuth2AuthenticationException`; CRS does not start | CRS does not start |
| `auth-server` | `UserInfoGrantedAuthoritiesConverter.convert`, through `AuthServerClient.getUserInfo` | Not distinguished from other errors | Not caught: no authorities are granted and the request is not authenticated | CRS does not start |
| `employee-service` | `EmployeeDirectoryService.isActive` | `UNKNOWN`, which blocks the write | `UNAVAILABLE`, which does not block | `DISABLED`, which does not block |
| `employee-service` | `EmployeeDirectoryService.getManager` | `null`, cached: no manager grant | `null`, not cached: no manager grant | `null`: no manager grant |
| `release-management-service` | `RMSOverrideGate.check` | Not distinguished from other errors | `RMSUnavailableException`; the write is rejected | The write is allowed without a check |
| `release-management-service` | `RMSBuildParametersService.refresh` | Not distinguished from other errors | Previous data is kept; a component without any is listed as unavailable | No sweep |
| `git-remote` | `GitVcsServiceImpl.cloneComponentsRegistry` | Not distinguished from other errors | Reaches the caller; the previous clone is already deleted | Not checked in this class |
| `git-remote` | `GitHistoryImportServiceImpl.importHistory` | Not distinguished from other errors | The import is `FAILED` and the error is rethrown; a new run needs `reset=true` | Not checked in this class |

How the archive readiness result combines these outcomes was not reviewed here.

The config server matters at startup. `bootstrap.yml` sets `spring.cloud.config.fail-fast: true` with up to 5000 attempts at intervals that grow from 1 s to 60 s. With these settings CRS keeps retrying and does not start without the server. `bootstrap.yml` and `application.yml` contain no `eureka` key.

### Timeouts in effect

| Entry | Evidence | Connect and read timeouts |
|---|---|---|
| `vcs-facade` | `ClassicVcsFacadeClient.Companion.createClient` | 30 s and 30 s, fixed in the library |
| `jira-issue-search` | `JiraClientConfig.jiraIssueSearchClient` | Both, from `connectTimeout` and `readTimeout` in `ArchiveReadinessProperties.jira` |
| `jira` | `JiraClassicClient.Companion.createClient` sets none | 10 s and 60 s, from the `feign.Request.Options` constructor |
| `teamcity`, all four construction sites | `TeamcityClassicClient.Companion.createClient` sets none | 10 s and 60 s, from the `feign.Request.Options` constructor |
| `auth-server` | `AuthServerClient` constructor, `SimpleClientHttpRequestFactory.prepareConnection` | None, so only JVM defaults apply |
| `employee-service` | `EmployeeServiceConfig.employeeServiceClient` | Both passed from `EmployeeServiceProperties`, 5 s and 10 s by default |
| `release-management-service` | `RMSClientConfig.rmsClient` | Both, from `RMSProperties`; `writeGateTimeout` also limits `RMSOverrideGate` |
| `git-remote` | Clone commands in `GitVcsServiceImpl` and `GitHistoryImportServiceImpl` | None, so the JGit default applies |

`feign.httpclient.ApacheHttpClient.toHttpUriRequest` applies the Feign values to each request, so they limit one attempt and not the whole call. The VCS facade client retries through `VcsFacadeRetryer`; the Jira project and TeamCity clients keep `feign.Retryer.Default`. CRS cannot change these timeouts through `VcsFacadeClientParametersProvider` or `ClientParametersProvider`, because neither has such a parameter.

The library facts here and in the previous section come from the bytecode of the pinned versions: `octopus-security-common` 2.0.15, `vcsfacade:client` 3.0.37, `jira-client`, `teamcity-client` and `client-commons` 2.0.98, `feign-core` and `feign-httpclient` 13.2.1, `spring-web` 6.1.5. Repeat the check when one of them changes.

### Facts still to be verified

The `outage` text of each policy entry separates what was checked from what is not verified. These points stay open because their source was not available for this review. The owners decide whether they block acceptance:

| Entry | Not verified | Missing source |
|---|---|---|
| `auth-server` | HTTP status for the caller when user information cannot be read | `BearerTokenAuthenticationFilter` in `spring-security-oauth2-resource-server` |
| `auth-server` | Timeouts of the signing key download, and JVM-wide HTTP timeouts, if any | `NimbusJwtDecoder` in `spring-security-oauth2-jose`; JVM options of the deployment |
| `vcs-facade` | Which errors are retried, and the total wait | The `strategies` map of `VcsFacadeRetryer` and `VcsFacadeRetryer$continueOrPropagate$1` in `vcsfacade:client` |
| `jira`, `teamcity` | Number of attempts and the total wait | `feign.Retryer$Default` in `feign-core` |
| `config-server` | Overrides of the settings above, and the effect of an outage after startup | Deployment configuration |
| `eureka` | Whether CRS starts and serves requests without the registry | Deployment configuration; `EurekaClientConfigBean` in `spring-cloud-netflix-eureka-client` |
| `git-remote` | Reaction to a failed clone, and the default clone timeout | Callers of `VcsService.cloneComponentsRegistry`; `TransportCommand` in `org.eclipse.jgit` |
| `release-management-service` | Consent of the RMS owner to the exception | A recorded answer from the RMS owner |

### Reviewing a policy change or a new endpoint

A new URL in an approved adapter needs the same review. The PR answers:

1. Which service owns the operation? If a consumer owns it, the consumer calls CRS instead.
2. Does the remote service call CRS, directly or through another service?
3. What does CRS do when the service is slow or unavailable, and which timeouts apply?
4. Who owns the remote service, and can the policy entry be narrower?

The CRS maintainers review the change as owners of the policy. The CRS technical lead approves an exception with the consent of the owner of the remote service. Every exception is recorded in this ADR.

## Consequences

- An unknown Octopus dependency fails the build, even if the service did not exist when the rule was written.
- Moving or adding an outbound client requires a visible policy change.
- The policy is compared with server bytecode in both directions: an unapproved package fails the build, and so does an approved package or client file that is no longer used.
- Review still has to cover what static checks cannot see; section 5.3 lists these limits.
