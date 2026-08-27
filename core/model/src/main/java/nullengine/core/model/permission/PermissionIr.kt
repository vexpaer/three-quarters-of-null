package nullengine.core.model.permission

import kotlinx.serialization.Serializable
import nullengine.core.model.id.CapabilityId

@Serializable
enum class GrantState {
    GRANTED,
    DENIED,
    PROMPTED
}

@Serializable
enum class RiskLevel {
    LOW,
    MEDIUM,
    HIGH
}

@Serializable
data class PermissionRequirement(
    val capabilityId: CapabilityId,
    val scope: String,
    val reason: String,
    val riskLevel: RiskLevel = RiskLevel.LOW
)

@Serializable
data class PermissionGrant(
    val id: String,
    val requesterId: String, // packageId or workflowId or "ai"
    val capabilityId: CapabilityId,
    val scope: String,
    val reason: String,
    val state: GrantState = GrantState.GRANTED,
    val grantedAt: Long = System.currentTimeMillis(),
    val expiresAt: Long? = null,
    val isHighRisk: Boolean = false
)
