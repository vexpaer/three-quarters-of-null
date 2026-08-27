package nullengine.core.model.mutation

import kotlinx.serialization.Serializable
import nullengine.core.model.data.DataRecord
import nullengine.core.model.data.DataSchema
import nullengine.core.model.id.ChangeSetId
import nullengine.core.model.id.EntityId
import nullengine.core.model.id.NodeId
import nullengine.core.model.id.PackageId
import nullengine.core.model.id.WorkflowId
import nullengine.core.model.permission.PermissionRequirement
import nullengine.core.model.permission.RiskLevel
import nullengine.core.model.pkg.PackageDefinition
import nullengine.core.model.ui.UiNode
import nullengine.core.model.workflow.WorkflowDefinition

@Serializable
enum class ChangeSetStatus {
    PROPOSED,
    VALIDATED,
    APPLIED,
    ROLLED_BACK
}

@Serializable
sealed interface MutationOp {
    // UI Operations
    @Serializable
    data class UpsertUiPage(val pageKey: String, val rootNode: UiNode) : MutationOp

    @Serializable
    data class UpdateUiNode(val pageKey: String, val targetNodeId: NodeId, val node: UiNode) : MutationOp

    @Serializable
    data class RemoveUiNode(val pageKey: String, val targetNodeId: NodeId) : MutationOp

    @Serializable
    data class RemoveUiPage(val pageKey: String) : MutationOp

    // Data Operations
    @Serializable
    data class CreateDataSchema(val schema: DataSchema) : MutationOp

    @Serializable
    data class DropDataSchema(val namespace: String, val entityName: String) : MutationOp

    @Serializable
    data class InsertDataRecord(val record: DataRecord) : MutationOp

    @Serializable
    data class UpdateDataRecord(val record: DataRecord) : MutationOp

    @Serializable
    data class DeleteDataRecord(val namespace: String, val entityName: String, val id: EntityId) : MutationOp

    // Workflow Operations
    @Serializable
    data class UpsertWorkflow(val workflow: WorkflowDefinition) : MutationOp

    @Serializable
    data class DeleteWorkflow(val workflowId: WorkflowId) : MutationOp

    // Package Operations
    @Serializable
    data class InstallPackage(val pkg: PackageDefinition) : MutationOp

    @Serializable
    data class SetPackageEnabled(val packageId: PackageId, val enabled: Boolean) : MutationOp

    @Serializable
    data class UninstallPackage(val packageId: PackageId, val purgeData: Boolean = false) : MutationOp

    // Permission Operations
    @Serializable
    data class RequestPermission(val requirement: PermissionRequirement, val requesterId: String) : MutationOp
}

@Serializable
data class ChangeSet(
    val id: ChangeSetId,
    val description: String,
    val requesterId: String,
    val operations: List<MutationOp>,
    val riskLevel: RiskLevel = RiskLevel.LOW,
    val status: ChangeSetStatus = ChangeSetStatus.PROPOSED,
    val timestamp: Long = System.currentTimeMillis()
)
