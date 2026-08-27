package nullengine.runtime.permission

import kotlinx.coroutines.runBlocking
import nullengine.core.model.id.CapabilityId
import nullengine.core.model.permission.GrantState
import nullengine.core.model.permission.PermissionRequirement
import nullengine.core.model.permission.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionEngineTest {

    @Test
    fun testPermissionGrantAndCheck() = runBlocking {
        val engine = PermissionEngine()
        val capId = CapabilityId("system.storage")

        assertFalse(engine.checkPermission("pkg_demo", capId, "write"))

        engine.grantPermission(
            requesterId = "pkg_demo",
            capabilityId = capId,
            scope = "write",
            reason = "Save user exported notes"
        )

        assertTrue(engine.checkPermission("pkg_demo", capId, "write"))
        assertFalse(engine.checkPermission("pkg_demo", capId, "delete"))

        // Revocation
        engine.revokePermission("pkg_demo", capId, "write")
        assertFalse(engine.checkPermission("pkg_demo", capId, "write"))
    }

    @Test
    fun testRiskEvaluation() {
        val engine = PermissionEngine()
        val highRiskReq = PermissionRequirement(
            capabilityId = CapabilityId("system.storage"),
            scope = "write",
            reason = "File write"
        )
        assertEquals(RiskLevel.HIGH, engine.evaluateRisk(highRiskReq))

        val lowRiskReq = PermissionRequirement(
            capabilityId = CapabilityId("system.info"),
            scope = "read",
            reason = "Read OS"
        )
        assertEquals(RiskLevel.LOW, engine.evaluateRisk(lowRiskReq))
    }
}
