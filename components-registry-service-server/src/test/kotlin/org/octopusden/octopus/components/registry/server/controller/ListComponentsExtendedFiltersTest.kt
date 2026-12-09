package org.octopusden.octopus.components.registry.server.controller

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.mockito.Mockito.`when`
import org.octopusden.cloud.commons.security.client.AuthServerClient
import org.octopusden.octopus.components.registry.server.ComponentRegistryServiceApplication
import org.octopusden.octopus.components.registry.server.entity.ComponentGroupEntity
import org.octopusden.octopus.components.registry.server.repository.ComponentGroupRepository
import org.octopusden.octopus.components.registry.server.repository.ComponentRepository
import org.octopusden.octopus.components.registry.server.service.rms.ComponentBuildRanges
import org.octopusden.octopus.components.registry.server.service.rms.RMSBuildParametersReport
import org.octopusden.octopus.components.registry.server.service.rms.RMSBuildParametersService
import org.octopusden.octopus.components.registry.server.support.adminJwt
import org.octopusden.octopus.components.registry.server.support.viewerJwt
import org.octopusden.octopus.components.registry.server.util.BuildRangeCollapser
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.http.MediaType
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.nio.file.Paths
import java.util.UUID

/**
 * CRS-PR2 — extended-search list filters: clientCode, solution, jiraProjectKey,
 * jiraTechnical, vcsPath, productionBranch, parentComponentName, groupKey,
 * javaVersion.
 *
 * Focused integration test on the H2 `ft-db` profile (does NOT extend the global
 * Groovy fixtures). Also pins the load-bearing pagination concern for the
 * VCS two-level JOIN: a component with multiple BASE VCS entries must be counted
 * ONCE under a `?vcsPath=` filter (distinct), not once per entry.
 */
@AutoConfigureMockMvc
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    classes = [ComponentRegistryServiceApplication::class],
)
@ActiveProfiles("common", "ft-db")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
@Tag("integration")
class ListComponentsExtendedFiltersTest {
    @MockBean
    @Suppress("UnusedPrivateProperty")
    private lateinit var authServerClient: AuthServerClient

    @Autowired
    private lateinit var mvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    // R1: a ComponentGroup is migration-owned, never assigned via the API, so the
    // `?groupKey=` filter test seeds the group + link directly through the repos.
    @Autowired
    private lateinit var componentRepository: ComponentRepository

    @Autowired
    private lateinit var componentGroupRepository: ComponentGroupRepository

    // RMS integration is disabled by default in this profile — stubbed with an empty report so
    // the effective-Java-version filter behaves exactly like the plain BASE-column filter unless
    // a specific test overrides it with real ranges.
    @MockBean
    private lateinit var rmsBuildParametersService: RMSBuildParametersService

    init {
        val testResourcesPath =
            Paths.get(ListComponentsExtendedFiltersTest::class.java.getResource("/expected-data")!!.toURI()).parent
        System.setProperty("COMPONENTS_REGISTRY_SERVICE_TEST_DATA_DIR", testResourcesPath.toString())
    }

    @BeforeEach
    fun stubEmptyRmsReportByDefault() {
        `when`(rmsBuildParametersService.currentReport())
            .thenReturn(RMSBuildParametersReport(null, null, null, emptyMap(), emptySet()))
    }

    private fun uniqueName(prefix: String) = "${prefix.lowercase().replace('_', '-')}-${UUID.randomUUID().toString().take(8)}"

    /** POST a component from a raw JSON body; returns its id. Expects 201. */
    private fun create(bodyJson: String): String {
        // componentOwner is a required (non-blank) field on every v4 create
        // (approved contract change). Inject a default into any fixture payload
        // that omits it, so these filter fixtures keep creating components.
        val withOwner =
            if (bodyJson.contains("componentOwner")) {
                bodyJson
            } else {
                bodyJson.replaceFirst("{", """{"componentOwner":"owner1",""")
            }
        val body =
            mvc
                .perform(
                    post("/rest/api/4/components")
                        .with(adminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(withOwner),
                ).andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString
        return objectMapper.readTree(body)["id"].asText()
    }

    private fun names(vararg params: Pair<String, String>): Set<String> {
        var request = get("/rest/api/4/components").with(viewerJwt()).param("size", "300")
        for ((k, v) in params) request = request.param(k, v)
        val body = mvc
            .perform(request)
            .andExpect(status().isOk)
            .andReturn()
            .response.contentAsString
        return objectMapper.readTree(body)["content"].map { it["name"].asText() }.toSet()
    }

    private fun page(vararg params: Pair<String, String>): com.fasterxml.jackson.databind.JsonNode {
        // size=1 so the totalElements assertion genuinely exercises the COUNT
        // query (where a missing distinct would inflate the count).
        var request = get("/rest/api/4/components").with(viewerJwt()).param("size", "1")
        for ((k, v) in params) request = request.param(k, v)
        val body = mvc
            .perform(request)
            .andExpect(status().isOk)
            .andReturn()
            .response.contentAsString
        return objectMapper.readTree(body)
    }

    private fun baseBody(
        name: String,
        extraTop: String = "",
        build: String = """"build":{"buildSystem":"MAVEN"}""",
    ): String =
        """{"name":"$name","displayName":"$name"$extraTop,""" +
            """"group":{"groupKey":"org.example.test","isFake":false},""" +
            """"baseConfiguration":{$build}}"""

    @Test
    @DisplayName("SYS-046: ?clientCode= is an exact multi-value (IN) match, not a substring")
    fun `SYS-046 clientCode exact multi-value filter`() {
        val match = uniqueName("ext_cc_match")
        val other = uniqueName("ext_cc_other")
        val third = uniqueName("ext_cc_third")
        create(baseBody(match, ""","clientCode":"ACME_PORTAL""""))
        create(baseBody(other, ""","clientCode":"OTHER_CC""""))
        create(baseBody(third, ""","clientCode":"THIRD_CC""""))
        // Exact match, not substring: a partial value must not match.
        val partial = names("clientCode" to "ACME")
        assertFalse(partial.contains(match), "partial 'ACME' must not match 'ACME_PORTAL' after LIKE→IN; got $partial")
        // Exact single value matches only the exact code.
        val exact = names("clientCode" to "ACME_PORTAL")
        assertTrue(exact.contains(match), "expected $match in $exact")
        assertFalse(exact.contains(other), "did not expect $other in $exact")
        // Multi-value OR: ACME_PORTAL,OTHER_CC returns both, excludes the third.
        val multi = names("clientCode" to "ACME_PORTAL,OTHER_CC")
        assertTrue(multi.contains(match) && multi.contains(other), "expected both in $multi")
        assertFalse(multi.contains(third), "did not expect $third in $multi")
    }

    @Test
    @DisplayName("?solution=true returns only solution components")
    fun solutionFilter() {
        val sol = uniqueName("ext_sol_true")
        val notSol = uniqueName("ext_sol_false")
        create(baseBody(sol, ""","solution":true"""))
        create(baseBody(notSol, ""","solution":false"""))
        val n = names("solution" to "true")
        assert(n.contains(sol)) { "expected $sol in $n" }
        assert(!n.contains(notSol)) { "did not expect $notSol in $n" }
    }

    @Test
    @DisplayName("SYS-045: ?distributionExplicit= matches true/false exactly; =false excludes NULL rows")
    fun `SYS-045 distributionExplicit filter returns only explicit components`() {
        val yes = uniqueName("ext_de_true")
        val no = uniqueName("ext_de_false")
        val unset = uniqueName("ext_de_unset")
        create(baseBody(yes, ""","distributionExplicit":true"""))
        create(baseBody(no, ""","distributionExplicit":false"""))
        create(baseBody(unset)) // distributionExplicit not set → NULL
        val t = names("distributionExplicit" to "true")
        assert(t.contains(yes)) { "expected $yes in $t" }
        assert(!t.contains(no)) { "did not expect $no in $t" }
        assert(!t.contains(unset)) { "did not expect NULL row $unset in $t" }
        // =false matches only rows explicitly set false; the NULL row is excluded (mirrors solution).
        val f = names("distributionExplicit" to "false")
        assert(f.contains(no)) { "expected explicitly-false $no in $f" }
        assert(!f.contains(yes)) { "did not expect true row $yes in $f" }
        assert(!f.contains(unset)) { "NULL row $unset must be excluded by =false; got $f" }
    }

    @Test
    @DisplayName("SYS-045: ?distributionExternal= matches true/false exactly; =false excludes NULL rows")
    fun `SYS-045 distributionExternal filter returns only external components`() {
        val yes = uniqueName("ext_dx_true")
        val no = uniqueName("ext_dx_false")
        val unset = uniqueName("ext_dx_unset")
        create(baseBody(yes, ""","distributionExternal":true"""))
        create(baseBody(no, ""","distributionExternal":false"""))
        create(baseBody(unset)) // distributionExternal not set → NULL
        val t = names("distributionExternal" to "true")
        assert(t.contains(yes)) { "expected $yes in $t" }
        assert(!t.contains(no)) { "did not expect $no in $t" }
        assert(!t.contains(unset)) { "did not expect NULL row $unset in $t" }
        // =false matches only rows explicitly set false; the NULL row is excluded (mirrors solution).
        val f = names("distributionExternal" to "false")
        assert(f.contains(no)) { "expected explicitly-false $no in $f" }
        assert(!f.contains(yes)) { "did not expect true row $yes in $f" }
        assert(!f.contains(unset)) { "NULL row $unset must be excluded by =false; got $f" }
    }

    @Test
    @DisplayName("SYS-046: ?jiraProjectKey= is an exact multi-value (IN) match on the BASE row")
    fun `SYS-046 jiraProjectKey exact multi-value filter`() {
        val match = uniqueName("ext_jpk_match")
        val other = uniqueName("ext_jpk_other")
        val third = uniqueName("ext_jpk_third")
        create(baseBody(match, build = """"build":{"buildSystem":"MAVEN"},"jira":{"projectKey":"ZZJIRA"}"""))
        create(baseBody(other, build = """"build":{"buildSystem":"MAVEN"},"jira":{"projectKey":"AAOTHER"}"""))
        create(baseBody(third, build = """"build":{"buildSystem":"MAVEN"},"jira":{"projectKey":"MMTHIRD"}"""))
        // Exact (case-sensitive): a lowercase value no longer matches.
        assert(!names("jiraProjectKey" to "zzjira").contains(match)) {
            "lowercase jiraProjectKey must not match after LIKE→IN"
        }
        val exact = names("jiraProjectKey" to "ZZJIRA")
        assert(exact.contains(match)) { "expected $match in $exact" }
        assert(!exact.contains(other)) { "did not expect $other in $exact" }
        // Multi-value OR returns both listed, excludes the third.
        val multi = names("jiraProjectKey" to "ZZJIRA,AAOTHER")
        assert(multi.contains(match) && multi.contains(other)) { "expected both in $multi" }
        assert(!multi.contains(third)) { "did not expect $third in $multi" }
    }

    @Test
    @DisplayName("?jiraTechnical=true returns only components whose BASE jira is technical")
    fun jiraTechnicalFilter() {
        val tech = uniqueName("ext_jt_true")
        val notTech = uniqueName("ext_jt_false")
        create(baseBody(tech, build = """"build":{"buildSystem":"MAVEN"},"jira":{"projectKey":"JTT","technical":true}"""))
        create(baseBody(notTech, build = """"build":{"buildSystem":"MAVEN"},"jira":{"projectKey":"JTF","technical":false}"""))
        val n = names("jiraTechnical" to "true")
        assert(n.contains(tech)) { "expected $tech in $n" }
        assert(!n.contains(notTech)) { "did not expect $notTech in $n" }
    }

    @Test
    @DisplayName("SYS-046: ?parentComponentName= returns children of any listed parent (multi-value)")
    fun `SYS-046 parentComponentName multi-value filter`() {
        val parentA = uniqueName("ext_p_parentA")
        val parentB = uniqueName("ext_p_parentB")
        create(baseBody(parentA, ""","canBeParent":true"""))
        create(baseBody(parentB, ""","canBeParent":true"""))
        val childA = uniqueName("ext_p_childA")
        create(baseBody(childA, ""","parentComponentName":"$parentA""""))
        val childB = uniqueName("ext_p_childB")
        create(baseBody(childB, ""","parentComponentName":"$parentB""""))
        val standalone = uniqueName("ext_p_standalone")
        create(baseBody(standalone))
        // Single value (backward compat).
        val single = names("parentComponentName" to parentA)
        assert(single.contains(childA)) { "expected $childA in $single" }
        assert(!single.contains(childB)) { "did not expect $childB in $single" }
        // Multi-value OR: children of A OR B; the standalone is excluded.
        val multi = names("parentComponentName" to "$parentA,$parentB")
        assert(multi.contains(childA) && multi.contains(childB)) { "expected both children in $multi" }
        assert(!multi.contains(standalone)) { "did not expect $standalone in $multi" }
    }

    @Test
    @DisplayName("SYS-046: ?groupKey= is an exact multi-value (IN) match on the owning group key")
    fun `SYS-046 groupKey exact multi-value filter`() {
        val unique = uniqueName("grp")
        val groupKey = "org.example.$unique"
        val inGroup = uniqueName("ext_g_in")
        // Create via the API (valid component, null group), then attach the group
        // directly: groups are migration-owned aggregator membership and the API
        // never assigns one (R1). This still exercises the `?groupKey=` JOIN.
        create(baseBody(inGroup))
        val other = uniqueName("ext_g_other")
        create(baseBody(other))
        val group =
            componentGroupRepository.save(ComponentGroupEntity(groupKey = groupKey, isFake = false))
        val entity = componentRepository.findByComponentKey(inGroup)!!
        entity.componentGroup = group
        componentRepository.save(entity)

        // Exact match, not substring: the bare suffix must not match.
        assert(!names("groupKey" to unique).contains(inGroup)) {
            "partial groupKey '$unique' must not match '$groupKey' after LIKE→IN"
        }
        val n = names("groupKey" to groupKey)
        assert(n.contains(inGroup)) { "expected $inGroup in $n" }
        assert(!n.contains(other)) { "did not expect $other in $n" }
    }

    @Test
    @DisplayName(
        "compat: a FAKE aggregator self-linked to its own fake group is hidden from the list; " +
            "its members, ordinary components, and a REAL self-linked aggregator are not",
    )
    fun fakeAggregatorSelfLinkedGroupExcludedFromList() {
        // Reproduces the compat-fix marker in isolation: the importer gives a FAKE aggregator a
        // ComponentEntity row whose componentGroup is its OWN fake group, i.e.
        // group.isFake == true AND group.groupKey == componentKey. buildSpecification must hide
        // exactly that row from the v4 list — and nothing else. Seeded via the repos (groups are
        // migration-owned; the API never assigns one — R1), so this stays a focused test that
        // does not depend on the global Groovy fixtures.
        val aggKey = uniqueName("fakeagg")
        val memberKey = uniqueName("fakeagg_member")
        val ordinary = uniqueName("fakeagg_ordinary")
        val realAggKey = uniqueName("realagg")
        create(baseBody(aggKey)) // the FAKE aggregator stub: componentKey == its fake group's key
        create(baseBody(memberKey)) // a real member of that fake group
        create(baseBody(ordinary)) // unrelated, group-less control
        create(baseBody(realAggKey)) // a REAL aggregator self-linked to its own (non-fake) group

        // Count BEFORE any group linking: all four are ordinary, listed components.
        val totalBefore = page()["totalElements"].asLong()

        // is_fake=true group keyed by the stub's OWN componentKey → the self-link exclusion marker.
        val fakeGroup = componentGroupRepository.save(ComponentGroupEntity(groupKey = aggKey, isFake = true))
        val stub = componentRepository.findByComponentKey(aggKey)!!
        stub.componentGroup = fakeGroup
        componentRepository.save(stub)
        val member = componentRepository.findByComponentKey(memberKey)!!
        member.componentGroup = fakeGroup
        componentRepository.save(member)

        // A REAL aggregator is ALSO self-linked (group.groupKey == componentKey) but is_fake=false,
        // so it must NOT be excluded — proving the predicate is gated on is_fake, not the self-link.
        val realGroup = componentGroupRepository.save(ComponentGroupEntity(groupKey = realAggKey, isFake = false))
        val realStub = componentRepository.findByComponentKey(realAggKey)!!
        realStub.componentGroup = realGroup
        componentRepository.save(realStub)

        val n = names()
        assert(!n.contains(aggKey)) { "FAKE aggregator stub $aggKey must be excluded from the v4 list; got $n" }
        assert(n.contains(memberKey)) { "member $memberKey (not the group owner) must remain in the list; got $n" }
        assert(n.contains(ordinary)) { "ordinary group-less $ordinary must remain in the list; got $n" }
        assert(n.contains(realAggKey)) { "REAL self-linked aggregator $realAggKey must remain (is_fake=false); got $n" }

        // The COUNT query must also drop exactly the one fake-group owner: the LEFT join must
        // not inflate totalElements, and the exclusion must apply to the count, not just the page.
        val totalAfter = page()["totalElements"].asLong()
        assert(totalAfter == totalBefore - 1) {
            "v4 list count must fall by exactly 1 (only the fake aggregator owner drops out); " +
                "before=$totalBefore after=$totalAfter"
        }
    }

    @Test
    @DisplayName("?vcsPath= matches a BASE VCS entry; a multi-entry component is counted ONCE (distinct)")
    fun vcsPathFilterAndPaginationDistinct() {
        val multi = uniqueName("ext_vcs_multi")
        // Two VCS entries on the BASE row, both matching the filter token.
        create(
            baseBody(
                multi,
                build = """"build":{"buildSystem":"MAVEN"},"vcsEntries":[""" +
                    """{"name":"main","tag":"v1.0","vcsPath":"octo/ext-multi-a"},""" +
                    """{"name":"alt","tag":"v1.0","vcsPath":"octo/ext-multi-b","checkoutDirectory":"alt"}]""",
            ),
        )
        val other = uniqueName("ext_vcs_other")
        create(
            baseBody(
                other,
                build = """"build":{"buildSystem":"MAVEN"},"vcsEntries":[{"name":"main","tag":"v1.0","vcsPath":"octo/unrelated"}]""",
            ),
        )

        val n = names("vcsPath" to "ext-multi")
        assert(n.contains(multi)) { "expected $multi in $n" }
        assert(!n.contains(other)) { "did not expect $other in $n" }

        // Pagination/distinct: the multi-entry component must contribute exactly
        // one row to totalElements (a missing distinct would inflate it to 2).
        val json = page("vcsPath" to "ext-multi")
        assert(json["totalElements"].asLong() == 1L) {
            "expected totalElements=1 for the multi-VCS-entry match; got ${json["totalElements"]}"
        }
        assert(json["content"].count { it["name"].asText() == multi } == 1) {
            "expected exactly one content row for $multi"
        }
    }

    @Test
    @DisplayName("?productionBranch= matches a BASE VCS entry's branch")
    fun productionBranchFilter() {
        val match = uniqueName("ext_br_match")
        create(
            baseBody(
                match,
                build = """"build":{"buildSystem":"MAVEN"},"vcsEntries":[{"name":"main",""" +
                    """"tag":"v1.0","vcsPath":"octo/br","branch":"release/2025"}]""",
            ),
        )
        val other = uniqueName("ext_br_other")
        create(
            baseBody(
                other,
                build = """"build":{"buildSystem":"MAVEN"},"vcsEntries":[{"name":"main",""" +
                    """"tag":"v1.0","vcsPath":"octo/br2","branch":"master"}]""",
            ),
        )
        val n = names("productionBranch" to "release")
        assert(n.contains(match)) { "expected $match in $n" }
        assert(!n.contains(other)) { "did not expect $other in $n" }
    }

    @Test
    @DisplayName("?javaVersion= is an exact multi-value (IN) match over the BASE build javaVersion")
    fun javaVersionExactMultiValueFilter() {
        val j17 = uniqueName("ext_jv_17")
        val j21 = uniqueName("ext_jv_21")
        val j11 = uniqueName("ext_jv_11")
        create(baseBody(j17, build = """"build":{"buildSystem":"MAVEN","javaVersion":"17"}"""))
        create(baseBody(j21, build = """"build":{"buildSystem":"MAVEN","javaVersion":"21"}"""))
        create(baseBody(j11, build = """"build":{"buildSystem":"MAVEN","javaVersion":"11"}"""))
        // Exact single value matches only the component whose BASE javaVersion equals it.
        val only17 = names("javaVersion" to "17")
        assertTrue(only17.contains(j17), "expected $j17 in $only17")
        assertFalse(only17.contains(j21), "did not expect $j21 in $only17")
        assertFalse(only17.contains(j11), "did not expect $j11 in $only17")
        // Exact, not substring: "1" must not match "17"/"11".
        val partial = names("javaVersion" to "1")
        assertFalse(partial.contains(j17) || partial.contains(j11), "javaVersion must be IN not LIKE; got $partial")
        // Multi-value OR: 17,21 returns both, excludes 11.
        val multi = names("javaVersion" to "17,21")
        assertTrue(multi.contains(j17) && multi.contains(j21), "expected both in $multi")
        assertFalse(multi.contains(j11), "did not expect $j11 in $multi")
    }

    @Test
    @DisplayName("javaVersion ANDs with buildSystem (two independent BASE-row joins, not a dropped result)")
    fun javaVersionAndsWithBuildSystem() {
        // Two BASE-row scalar filters combine via separate joins to `configurations`.
        // A unique index guarantees one BASE row per component, so both joins resolve
        // to the same row and the predicates AND correctly (no dropped/duplicated rows).
        val gradle17 = uniqueName("ext_jvbs_g17")
        val maven17 = uniqueName("ext_jvbs_m17")
        val gradle21 = uniqueName("ext_jvbs_g21")
        create(baseBody(gradle17, build = """"build":{"buildSystem":"GRADLE","javaVersion":"17"}"""))
        create(baseBody(maven17, build = """"build":{"buildSystem":"MAVEN","javaVersion":"17"}"""))
        create(baseBody(gradle21, build = """"build":{"buildSystem":"GRADLE","javaVersion":"21"}"""))
        // buildSystem=GRADLE AND javaVersion=17 → only the GRADLE/17 component.
        val both = names("buildSystem" to "GRADLE", "javaVersion" to "17")
        assertTrue(both.contains(gradle17), "expected $gradle17 in $both")
        assertFalse(both.contains(maven17), "did not expect $maven17 (wrong buildSystem) in $both")
        assertFalse(both.contains(gradle21), "did not expect $gradle21 (wrong javaVersion) in $both")
    }

    @Test
    @DisplayName("?javaVersion= matches RMS's registered value, not the configured BASE value, when RMS has data")
    fun javaVersionFilterPrefersRmsActualOverBaseValue() {
        val rmsOverridden = uniqueName("ext_jv_rms")
        val dbOnly = uniqueName("ext_jv_db")
        create(baseBody(rmsOverridden, build = """"build":{"buildSystem":"MAVEN","javaVersion":"8"}"""))
        create(baseBody(dbOnly, build = """"build":{"buildSystem":"MAVEN","javaVersion":"21"}"""))
        `when`(rmsBuildParametersService.currentReport()).thenReturn(
            RMSBuildParametersReport(
                generatedAt = null,
                lastAttemptAt = null,
                refreshError = null,
                components =
                    mapOf(
                        rmsOverridden to
                            ComponentBuildRanges(
                                javaRanges = listOf(BuildRangeCollapser.Run("[1,)", "21")),
                                mavenRanges = emptyList(),
                            ),
                    ),
                unavailableComponents = emptySet(),
            ),
        )

        // Both components are now effectively Java 21: rmsOverridden via RMS's rollup
        // (overriding its configured "8"), dbOnly via its configured value directly (RMS has
        // no data for it).
        val matches = names("javaVersion" to "21")
        assertTrue(matches.contains(rmsOverridden), "expected $rmsOverridden (RMS-actual 21) in $matches")
        assertTrue(matches.contains(dbOnly), "expected $dbOnly (DB-configured 21) in $matches")

        // Its configured "8" is no longer what it matches on.
        val configuredValue = names("javaVersion" to "8")
        assertFalse(
            configuredValue.contains(rmsOverridden),
            "did not expect $rmsOverridden (RMS overrides its configured 8) in $configuredValue",
        )
    }

    @Test
    @DisplayName("?javaVersion= matches across legacy 1.x and plain major-version spellings")
    fun javaVersionFilterMatchesEitherSpelling() {
        val rmsLegacySpelling = uniqueName("ext_jv_legacy")
        val configuredPlain = uniqueName("ext_jv_plain")
        create(baseBody(rmsLegacySpelling, build = """"build":{"buildSystem":"MAVEN"}"""))
        create(baseBody(configuredPlain, build = """"build":{"buildSystem":"MAVEN","javaVersion":"8"}"""))
        `when`(rmsBuildParametersService.currentReport()).thenReturn(
            RMSBuildParametersReport(
                generatedAt = null,
                lastAttemptAt = null,
                refreshError = null,
                components =
                    mapOf(
                        rmsLegacySpelling to
                            ComponentBuildRanges(
                                javaRanges = listOf(BuildRangeCollapser.Run("[1,)", "1.8")),
                                mavenRanges = emptyList(),
                            ),
                    ),
                unavailableComponents = emptySet(),
            ),
        )

        // The two components hold the same Java version in two spellings — RMS recorded "1.8",
        // the other is configured "8". Either query term must return both.
        val byPlain = names("javaVersion" to "8")
        assertTrue(byPlain.contains(rmsLegacySpelling), "expected $rmsLegacySpelling (RMS 1.8) for ?javaVersion=8, got $byPlain")
        assertTrue(byPlain.contains(configuredPlain), "expected $configuredPlain (configured 8) for ?javaVersion=8, got $byPlain")

        val byLegacy = names("javaVersion" to "1.8")
        assertTrue(byLegacy.contains(rmsLegacySpelling), "expected $rmsLegacySpelling for ?javaVersion=1.8, got $byLegacy")
        assertTrue(byLegacy.contains(configuredPlain), "expected $configuredPlain for ?javaVersion=1.8, got $byLegacy")

        // Still IN, not a prefix/substring match: "1" is its own (different) major version.
        val byBareOne = names("javaVersion" to "1")
        assertFalse(
            byBareOne.contains(rmsLegacySpelling) || byBareOne.contains(configuredPlain),
            "javaVersion must compare major versions, not prefixes; got $byBareOne",
        )
    }

    @Test
    @DisplayName("?javaVersion= matches the highest recorded version, not an older still-recorded one")
    fun javaVersionFilterMatchesRollupNotEveryRange() {
        val twoLines = uniqueName("ext_jv_rollup")
        create(baseBody(twoLines, build = """"build":{"buildSystem":"MAVEN"}"""))
        `when`(rmsBuildParametersService.currentReport()).thenReturn(
            RMSBuildParametersReport(
                generatedAt = null,
                lastAttemptAt = null,
                refreshError = null,
                components =
                    mapOf(
                        twoLines to
                            ComponentBuildRanges(
                                javaRanges =
                                    listOf(
                                        BuildRangeCollapser.Run("[1.0,2.0)", "8"),
                                        BuildRangeCollapser.Run("[2.0,)", "21"),
                                    ),
                                mavenRanges = emptyList(),
                            ),
                    ),
                unavailableComponents = emptySet(),
            ),
        )

        // Intended, not a gap: the filter matches the same rollup the list column shows, so it
        // answers "highest ever recorded", never "still builds on". The older line's Java 8 is
        // visible on the detail response's ranges, not here.
        assertTrue(names("javaVersion" to "21").contains(twoLines), "expected $twoLines to match its rollup 21")
        assertFalse(
            names("javaVersion" to "8").contains(twoLines),
            "did not expect $twoLines to match 8 — an older range's value is not the effective value",
        )
    }

    @Test
    @DisplayName("?javaVersion= with a page number past Int.MAX returns an empty page, not a 500")
    fun javaVersionFilterHugePageNumberDoesNotOverflow() {
        val name = uniqueName("ext_jv_page")
        create(baseBody(name, build = """"build":{"buildSystem":"MAVEN","javaVersion":"17"}"""))

        // page * size overflows Int well before Int.MAX itself: 200000000 * 20 (the default page
        // size) already wraps negative, and a negative subList index is an exception, not a page.
        for (pageParam in listOf("200000000", "2147483647")) {
            val body =
                mvc
                    .perform(
                        get("/rest/api/4/components")
                            .with(viewerJwt())
                            .param("javaVersion", "17")
                            .param("page", pageParam),
                    ).andExpect(status().isOk)
                    .andReturn()
                    .response.contentAsString
            val json = objectMapper.readTree(body)
            assertTrue(json["content"].isEmpty, "expected an empty page past the end for ?page=$pageParam, got $body")
            assertTrue(json["totalElements"].asLong() >= 1, "totalElements must still count the matches for ?page=$pageParam")
        }
    }

    @Test
    @DisplayName("blank extended filter value is treated as no filter")
    fun blankIsNoFilter() {
        val seed = uniqueName("ext_blank_seed")
        create(baseBody(seed))
        val without = names()
        val withBlank = names("clientCode" to "")
        assert(without == withBlank) { "blank clientCode should match no-filter; without=$without blank=$withBlank" }
    }
}
