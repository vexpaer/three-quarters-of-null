package nullengine.runtime.mutation

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nullengine.core.kernel.event.EventBus
import nullengine.core.kernel.state.StateTreeStore
import nullengine.core.model.event.RuntimeEvent
import nullengine.core.model.id.ChangeSetId
import nullengine.core.model.mutation.ChangeSet
import nullengine.core.model.mutation.ChangeSetStatus
import nullengine.core.model.mutation.MutationOp
import nullengine.runtime.data.DataStore
import nullengine.runtime.permission.PermissionEngine
import nullengine.runtime.pkg.PackageManager
import nullengine.runtime.workflow.WorkflowEngine
import java.util.concurrent.ConcurrentHashMap

data class MutationApplyResult(
    val success: Boolean,
    val appliedChangeSet: ChangeSet? = null,
    val preview: ChangeSetPreview? = null,
    val errorMessage: String? = null
)

class MutationEngine(
    private val stateStore: StateTreeStore,
    private val dataStore: DataStore,
    private val workflowEngine: WorkflowEngine,
    private val permissionEngine: PermissionEngine,
    private val packageManager: PackageManager,
    private val eventBus: EventBus? = null
) {
    private val mutex = Mutex()
    private val validator = ChangeSetValidator()
    private val previewGenerator = ChangeSetPreviewGenerator()
    private val history = ConcurrentHashMap<ChangeSetId, ChangeSet>()
    private val inverseJournal = ConcurrentHashMap<ChangeSetId, List<MutationOp>>()

    fun preview(changeSet: ChangeSet): ChangeSetPreview {
        return previewGenerator.generatePreview(changeSet)
    }

    suspend fun proposeAndApply(changeSet: ChangeSet, bypassApproval: Boolean = false): MutationApplyResult = mutex.withLock {
        // 1. Validate
        val validation = validator.validate(changeSet)
        if (validation is ValidationResult.Invalid) {
            return MutationApplyResult(
                success = false,
                errorMessage = "Validation failed: ${validation.errors.joinToString("; ")}"
            )
        }

        // 2. Generate preview & check risk
        val preview = previewGenerator.generatePreview(changeSet)
        if (preview.requiresExplicitApproval && !bypassApproval) {
            return MutationApplyResult(
                success = false,
                preview = preview,
                errorMessage = "Approval required for high-risk ChangeSet"
            )
        }

        // 3. Compute inverse operations and apply transactionally
        val executedInverses = mutableListOf<MutationOp>()
        var applySuccess = true
        var failureError: String? = null

        try {
            for (op in changeSet.operations) {
                val inverseOp = computeInverseOp(op)
                applyOperation(op)
                if (inverseOp != null) {
                    executedInverses.add(inverseOp)
                }
            }
        } catch (e: Exception) {
            applySuccess = false
            failureError = e.message
            // Rollback executed operations using computed inverses in reverse
            for (inverse in executedInverses.reversed()) {
                try {
                    applyOperation(inverse)
                } catch (_: Exception) {
                    // Best effort emergency rollback
                }
            }
        }

        if (!applySuccess) {
            return MutationApplyResult(
                success = false,
                preview = preview,
                errorMessage = "Mutation transaction failed and was rolled back: $failureError"
            )
        }

        val appliedChangeSet = changeSet.copy(status = ChangeSetStatus.APPLIED)
        history[changeSet.id] = appliedChangeSet
        inverseJournal[changeSet.id] = executedInverses

        // Update state tree mutation history
        stateStore.updateState { state ->
            state.copy(mutationHistory = state.mutationHistory + appliedChangeSet)
        }

        eventBus?.publish(RuntimeEvent.StateTreeChanged("Applied ChangeSet ${changeSet.id.value}: ${changeSet.description}"))

        return MutationApplyResult(
            success = true,
            appliedChangeSet = appliedChangeSet,
            preview = preview
        )
    }

    private suspend fun computeInverseOp(op: MutationOp): MutationOp? {
        val currentState = stateStore.getSnapshot()
        return when (op) {
            is MutationOp.UpsertUiPage -> {
                val oldPage = currentState.activePages[op.pageKey]
                if (oldPage != null) MutationOp.UpsertUiPage(op.pageKey, oldPage)
                else MutationOp.RemoveUiPage(op.pageKey)
            }
            is MutationOp.UpdateUiNode -> {
                val oldPage = currentState.activePages[op.pageKey]
                val oldNode = oldPage?.findNodeById(op.targetNodeId)
                if (oldNode != null) MutationOp.UpdateUiNode(op.pageKey, op.targetNodeId, oldNode)
                else if (oldPage != null) MutationOp.UpsertUiPage(op.pageKey, oldPage)
                else null
            }
            is MutationOp.RemoveUiNode -> {
                val oldPage = currentState.activePages[op.pageKey]
                if (oldPage != null) MutationOp.UpsertUiPage(op.pageKey, oldPage)
                else null
            }
            is MutationOp.RemoveUiPage -> {
                val oldPage = currentState.activePages[op.pageKey]
                if (oldPage != null) MutationOp.UpsertUiPage(op.pageKey, oldPage)
                else null
            }
            is MutationOp.CreateDataSchema -> {
                val oldSchema = dataStore.getSchema(op.schema.namespace, op.schema.entityName)
                if (oldSchema != null) MutationOp.CreateDataSchema(oldSchema)
                else MutationOp.DropDataSchema(op.schema.namespace, op.schema.entityName)
            }
            is MutationOp.DropDataSchema -> {
                val oldSchema = dataStore.getSchema(op.namespace, op.entityName)
                if (oldSchema != null) MutationOp.CreateDataSchema(oldSchema)
                else null
            }
            is MutationOp.InsertDataRecord -> {
                val oldRecord = dataStore.getRecord(op.record.namespace, op.record.entityName, op.record.id)
                if (oldRecord != null) MutationOp.InsertDataRecord(oldRecord)
                else MutationOp.DeleteDataRecord(op.record.namespace, op.record.entityName, op.record.id)
            }
            is MutationOp.UpdateDataRecord -> {
                val oldRecord = dataStore.getRecord(op.record.namespace, op.record.entityName, op.record.id)
                if (oldRecord != null) MutationOp.UpdateDataRecord(oldRecord)
                else MutationOp.DeleteDataRecord(op.record.namespace, op.record.entityName, op.record.id)
            }
            is MutationOp.DeleteDataRecord -> {
                val oldRecord = dataStore.getRecord(op.namespace, op.entityName, op.id)
                if (oldRecord != null) MutationOp.InsertDataRecord(oldRecord)
                else null
            }
            is MutationOp.UpsertWorkflow -> {
                val oldWf = workflowEngine.getWorkflow(op.workflow.id)
                if (oldWf != null) MutationOp.UpsertWorkflow(oldWf)
                else MutationOp.DeleteWorkflow(op.workflow.id)
            }
            is MutationOp.DeleteWorkflow -> {
                val oldWf = workflowEngine.getWorkflow(op.workflowId)
                if (oldWf != null) MutationOp.UpsertWorkflow(oldWf)
                else null
            }
            is MutationOp.InstallPackage -> {
                val oldPkg = packageManager.getPackage(op.pkg.manifest.id)
                if (oldPkg != null) MutationOp.InstallPackage(oldPkg)
                else MutationOp.UninstallPackage(op.pkg.manifest.id, purgeData = true)
            }
            is MutationOp.SetPackageEnabled -> {
                val oldPkg = packageManager.getPackage(op.packageId)
                if (oldPkg != null) MutationOp.SetPackageEnabled(op.packageId, oldPkg.isEnabled)
                else null
            }
            is MutationOp.UninstallPackage -> {
                val oldPkg = packageManager.getPackage(op.packageId)
                if (oldPkg != null) MutationOp.InstallPackage(oldPkg)
                else null
            }
            is MutationOp.RequestPermission -> null
        }
    }

    private suspend fun applyOperation(op: MutationOp) {
        when (op) {
            is MutationOp.UpsertUiPage -> {
                stateStore.updateState { state ->
                    state.copy(activePages = state.activePages + (op.pageKey to op.rootNode))
                }
            }
            is MutationOp.UpdateUiNode -> {
                stateStore.updateState { state ->
                    val page = state.activePages[op.pageKey] ?: return@updateState state
                    val updatedPage = page.replaceNode(op.targetNodeId, op.node)
                    state.copy(activePages = state.activePages + (op.pageKey to updatedPage))
                }
            }
            is MutationOp.RemoveUiNode -> {
                stateStore.updateState { state ->
                    val page = state.activePages[op.pageKey] ?: return@updateState state
                    val updatedPage = page.removeNode(op.targetNodeId)
                    state.copy(activePages = state.activePages + (op.pageKey to updatedPage))
                }
            }
            is MutationOp.RemoveUiPage -> {
                stateStore.updateState { state ->
                    state.copy(activePages = state.activePages - op.pageKey)
                }
            }
            is MutationOp.CreateDataSchema -> dataStore.createSchema(op.schema)
            is MutationOp.DropDataSchema -> dataStore.dropSchema(op.namespace, op.entityName)
            is MutationOp.InsertDataRecord -> dataStore.insertRecord(op.record)
            is MutationOp.UpdateDataRecord -> dataStore.updateRecord(op.record)
            is MutationOp.DeleteDataRecord -> dataStore.deleteRecord(op.namespace, op.entityName, op.id)
            is MutationOp.UpsertWorkflow -> workflowEngine.registerWorkflow(op.workflow)
            is MutationOp.DeleteWorkflow -> workflowEngine.unregisterWorkflow(op.workflowId)
            is MutationOp.InstallPackage -> packageManager.installPackage(op.pkg)
            is MutationOp.SetPackageEnabled -> packageManager.setPackageEnabled(op.packageId, op.enabled)
            is MutationOp.UninstallPackage -> packageManager.uninstallPackage(op.packageId, op.purgeData)
            is MutationOp.RequestPermission -> permissionEngine.grantPermission(
                requesterId = op.requesterId,
                capabilityId = op.requirement.capabilityId,
                scope = op.requirement.scope,
                reason = op.requirement.reason
            )
        }
    }

    suspend fun undo(changeSetId: ChangeSetId): Boolean = mutex.withLock {
        val changeSet = history[changeSetId] ?: return false
        if (changeSet.status != ChangeSetStatus.APPLIED) return false

        val inverses = inverseJournal[changeSetId] ?: emptyList()
        for (inverseOp in inverses.reversed()) {
            try {
                applyOperation(inverseOp)
            } catch (_: Exception) {
                // Best effort execution
            }
        }

        val rolledBack = changeSet.copy(status = ChangeSetStatus.ROLLED_BACK)
        history[changeSetId] = rolledBack

        stateStore.updateState { state ->
            val updated = state.mutationHistory.map {
                if (it.id == changeSetId) rolledBack else it
            }
            state.copy(mutationHistory = updated)
        }

        eventBus?.publish(RuntimeEvent.StateTreeChanged("Undid ChangeSet ${changeSetId.value}"))
        true
    }
}
