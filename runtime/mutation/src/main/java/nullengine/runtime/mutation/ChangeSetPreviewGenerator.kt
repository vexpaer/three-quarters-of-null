package nullengine.runtime.mutation

import kotlinx.serialization.Serializable
import nullengine.core.model.mutation.ChangeSet
import nullengine.core.model.mutation.MutationOp
import nullengine.core.model.permission.RiskLevel

@Serializable
data class ChangeSetPreview(
    val changeSetId: String,
    val description: String,
    val riskLevel: RiskLevel,
    val requiresExplicitApproval: Boolean,
    val summaries: List<String>
)

class ChangeSetPreviewGenerator {
    fun generatePreview(changeSet: ChangeSet): ChangeSetPreview {
        val summaries = changeSet.operations.map { op ->
            when (op) {
                is MutationOp.UpsertUiPage -> "+ Add/Update UI Page '${op.pageKey}'"
                is MutationOp.UpdateUiNode -> "~ Modify UI Node '${op.targetNodeId.value}' on page '${op.pageKey}'"
                is MutationOp.RemoveUiNode -> "- Remove UI Node '${op.targetNodeId.value}' from page '${op.pageKey}'"
                is MutationOp.RemoveUiPage -> "- Delete UI Page '${op.pageKey}'"
                is MutationOp.CreateDataSchema -> "+ Create Data Schema '${op.schema.qualifiedName}'"
                is MutationOp.DropDataSchema -> "- Drop Data Schema '${op.namespace}.${op.entityName}' (Destructive)"
                is MutationOp.InsertDataRecord -> "+ Insert Record into '${op.record.namespace}.${op.record.entityName}'"
                is MutationOp.UpdateDataRecord -> "~ Update Record in '${op.record.namespace}.${op.record.entityName}'"
                is MutationOp.DeleteDataRecord -> "- Delete Record '${op.id.value}' from '${op.namespace}.${op.entityName}'"
                is MutationOp.UpsertWorkflow -> "+ Add/Update Workflow '${op.workflow.name}'"
                is MutationOp.DeleteWorkflow -> "- Delete Workflow '${op.workflowId.value}'"
                is MutationOp.InstallPackage -> "+ Install Package '${op.pkg.manifest.name}' [${op.pkg.manifest.id.value}]"
                is MutationOp.SetPackageEnabled -> "~ Set Package '${op.packageId.value}' enabled = ${op.enabled}"
                is MutationOp.UninstallPackage -> "- Uninstall Package '${op.packageId.value}' (purgeData=${op.purgeData})"
                is MutationOp.RequestPermission -> "! Request Permission '${op.requirement.capabilityId.value}:${op.requirement.scope}' for '${op.requesterId}'"
            }
        }

        val hasDestructive = changeSet.operations.any {
            it is MutationOp.DropDataSchema || (it is MutationOp.UninstallPackage && it.purgeData)
        }
        val computedRisk = if (hasDestructive) RiskLevel.HIGH else changeSet.riskLevel

        return ChangeSetPreview(
            changeSetId = changeSet.id.value,
            description = changeSet.description,
            riskLevel = computedRisk,
            requiresExplicitApproval = (computedRisk == RiskLevel.HIGH),
            summaries = summaries
        )
    }
}
