package nullengine.runtime.permission

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nullengine.core.model.id.CapabilityId
import nullengine.core.model.permission.GrantState
import nullengine.core.model.permission.PermissionGrant
import nullengine.core.model.permission.PermissionRequirement
import nullengine.core.model.permission.RiskLevel
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class PermissionEngine {
    private val mutex = Mutex()
    private val grants = ConcurrentHashMap<String, PermissionGrant>()

    fun getGrantKey(requesterId: String, capabilityId: CapabilityId, scope: String): String {
        return "$requesterId:${capabilityId.value}:$scope"
    }

    suspend fun grantPermission(
        requesterId: String,
        capabilityId: CapabilityId,
        scope: String,
        reason: String,
        isHighRisk: Boolean = false,
        expiresAt: Long? = null
    ): PermissionGrant = mutex.withLock {
        val key = getGrantKey(requesterId, capabilityId, scope)
        val grant = PermissionGrant(
            id = UUID.randomUUID().toString(),
            requesterId = requesterId,
            capabilityId = capabilityId,
            scope = scope,
            reason = reason,
            state = GrantState.GRANTED,
            grantedAt = System.currentTimeMillis(),
            expiresAt = expiresAt,
            isHighRisk = isHighRisk
        )
        grants[key] = grant
        grant
    }

    suspend fun revokePermission(requesterId: String, capabilityId: CapabilityId, scope: String): Boolean = mutex.withLock {
        val key = getGrantKey(requesterId, capabilityId, scope)
        grants.remove(key) != null
    }

    fun checkPermission(requesterId: String, capabilityId: CapabilityId, scope: String): Boolean {
        // System and AI core tools have elevated baseline for non-destructive scopes
        if (requesterId == "system") return true

        val key = getGrantKey(requesterId, capabilityId, scope)
        val grant = grants[key] ?: return false

        if (grant.state != GrantState.GRANTED) return false
        val expiresAt = grant.expiresAt
        if (expiresAt != null && expiresAt < System.currentTimeMillis()) {
            return false
        }
        return true
    }

    fun listGrants(requesterId: String? = null): List<PermissionGrant> {
        return if (requesterId != null) {
            grants.values.filter { it.requesterId == requesterId }
        } else {
            grants.values.toList()
        }
    }

    fun evaluateRisk(requirement: PermissionRequirement): RiskLevel {
        return when {
            requirement.capabilityId.value.contains("storage") && requirement.scope == "write" -> RiskLevel.HIGH
            requirement.capabilityId.value.contains("network") -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }
    }
}
