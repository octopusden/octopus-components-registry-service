package org.octopusden.octopus.components.registry.automation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * MIG-043 AC-8: unit-тест маппинга exit-кодов CLI `replace-vcs-root`.
 *
 * Не требует запуска fat-jar или CRS-сервера — проверяет только логику
 * [ComponentsRegistryReplaceVcsRoot.computeExitCode], вынесенную для тестируемости.
 * Приоритет: REJECTED (1) > NO_MATCHES (2) > OK (0).
 */
class ComponentsRegistryReplaceVcsRootExitCodeTest {
    @Test
    @DisplayName("MIG-043: APPLIED ≥1, REJECTED=0 → exit 0 (OK)")
    fun `MIG-043 applied no rejected returns OK`() {
        assertEquals(0, ComponentsRegistryReplaceVcsRoot.computeExitCode(totalAppliedConfigurations = 3, rejectedCount = 0))
    }

    @Test
    @DisplayName("MIG-043: APPLIED=0, REJECTED=0 → exit 2 (NO_MATCHES)")
    fun `MIG-043 no applied no rejected returns NO_MATCHES`() {
        assertEquals(2, ComponentsRegistryReplaceVcsRoot.computeExitCode(totalAppliedConfigurations = 0, rejectedCount = 0))
    }

    @Test
    @DisplayName("MIG-043: APPLIED ≥1, REJECTED ≥1 → exit 1 (HAS_REJECTED)")
    fun `MIG-043 applied and rejected returns HAS_REJECTED`() {
        assertEquals(1, ComponentsRegistryReplaceVcsRoot.computeExitCode(totalAppliedConfigurations = 8, rejectedCount = 2))
    }

    @Test
    @DisplayName("MIG-043: APPLIED=0, REJECTED ≥1 → exit 1 (HAS_REJECTED, not NO_MATCHES)")
    fun `MIG-043 all rejected returns HAS_REJECTED not NO_MATCHES`() {
        // Ключевой кейс из review3 #1: все строки отклонены, но source URL был найден —
        // exit 1 (HAS_REJECTED), а не 2 (NO_MATCHES).
        assertEquals(1, ComponentsRegistryReplaceVcsRoot.computeExitCode(totalAppliedConfigurations = 0, rejectedCount = 5))
    }
}
