package nullengine.core.model.event

import kotlinx.serialization.Serializable
import nullengine.core.model.id.EntityId
import nullengine.core.model.id.PackageId
import nullengine.core.model.id.WorkflowId

@Serializable
sealed interface RuntimeEvent {
    val timestamp: Long

    @Serializable
    data class DataChanged(
        val namespace: String,
        val entityName: String,
        val operation: String, // "INSERT", "UPDATE", "DELETE"
        val recordId: EntityId,
        override val timestamp: Long = System.currentTimeMillis()
    ) : RuntimeEvent

    @Serializable
    data class PackageInstalled(
        val packageId: PackageId,
        override val timestamp: Long = System.currentTimeMillis()
    ) : RuntimeEvent

    @Serializable
    data class PackageUninstalled(
        val packageId: PackageId,
        override val timestamp: Long = System.currentTimeMillis()
    ) : RuntimeEvent

    @Serializable
    data class WorkflowCompleted(
        val workflowId: WorkflowId,
        val success: Boolean,
        val message: String? = null,
        override val timestamp: Long = System.currentTimeMillis()
    ) : RuntimeEvent

    @Serializable
    data class UiPageUpdated(
        val pageKey: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : RuntimeEvent

    @Serializable
    data class StateTreeChanged(
        val summary: String,
        override val timestamp: Long = System.currentTimeMillis()
    ) : RuntimeEvent
}
