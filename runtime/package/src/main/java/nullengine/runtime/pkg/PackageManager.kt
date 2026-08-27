package nullengine.runtime.pkg

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nullengine.core.kernel.event.EventBus
import nullengine.core.kernel.state.StateTreeStore
import nullengine.core.model.event.RuntimeEvent
import nullengine.core.model.id.PackageId
import nullengine.core.model.permission.GrantState
import nullengine.core.model.permission.RiskLevel
import nullengine.core.model.pkg.PackageDefinition
import nullengine.runtime.data.DataStore
import nullengine.runtime.permission.PermissionEngine
import nullengine.runtime.workflow.WorkflowEngine
import java.util.concurrent.ConcurrentHashMap

class PackageManager(
    private val stateStore: StateTreeStore,
    private val dataStore: DataStore,
    private val workflowEngine: WorkflowEngine,
    private val permissionEngine: PermissionEngine,
    private val eventBus: EventBus? = null
) {
    private val mutex = Mutex()
    private val installedPackages = ConcurrentHashMap<PackageId, PackageDefinition>()

    suspend fun installPackage(pkg: PackageDefinition): Boolean = mutex.withLock {
        val manifest = pkg.manifest
        val packageId = manifest.id

        // 1. Verify dependencies
        for (dep in manifest.dependencies) {
            val installedDep = installedPackages[dep.packageId]
            if (installedDep == null || installedDep.manifest.version < dep.minVersion) {
                error("Missing dependency: ${dep.packageId.value} >= ${dep.minVersion}")
            }
        }

        // 2. Register data schemas
        for (schema in pkg.schemas) {
            dataStore.createSchema(schema)
        }

        // 3. Register workflows
        for (wf in pkg.workflows) {
            workflowEngine.registerWorkflow(wf)
        }

        // 4. Grant permissions based on risk level
        for (perm in manifest.permissions) {
            val isHighRisk = (perm.riskLevel == RiskLevel.HIGH)
            val initialState = if (isHighRisk) GrantState.PROMPTED else GrantState.GRANTED
            permissionEngine.grantPermission(
                requesterId = packageId.value,
                capabilityId = perm.capabilityId,
                scope = perm.scope,
                reason = perm.reason,
                isHighRisk = isHighRisk
            )
        }

        // 5. Update state tree with pages
        stateStore.updateState { state ->
            val updatedPages = state.activePages.toMutableMap()
            pkg.uiTrees.forEach { (pageKey, rootNode) ->
                updatedPages["${packageId.value}:$pageKey"] = rootNode
            }
            val updatedPkgs = state.installedPackages + (packageId to pkg)
            val updatedSchemas = state.activeSchemas.toMutableMap()
            pkg.schemas.forEach { schema ->
                updatedSchemas[schema.qualifiedName] = schema
            }
            val updatedWfs = state.activeWorkflows.toMutableMap()
            pkg.workflows.forEach { wf ->
                updatedWfs[wf.id] = wf
            }

            state.copy(
                activePages = updatedPages,
                installedPackages = updatedPkgs,
                activeSchemas = updatedSchemas,
                activeWorkflows = updatedWfs
            )
        }

        installedPackages[packageId] = pkg
        eventBus?.publish(RuntimeEvent.PackageInstalled(packageId))
        true
    }

    suspend fun setPackageEnabled(packageId: PackageId, enabled: Boolean): Boolean = mutex.withLock {
        val current = installedPackages[packageId] ?: return false
        val updated = current.copy(isEnabled = enabled)
        installedPackages[packageId] = updated

        // Enable/disable workflows
        for (wf in current.workflows) {
            workflowEngine.setWorkflowEnabled(wf.id, enabled)
        }

        stateStore.updateState { state ->
            val updatedPkgs = state.installedPackages.toMutableMap()
            updatedPkgs[packageId] = updated
            state.copy(installedPackages = updatedPkgs)
        }
        true
    }

    suspend fun uninstallPackage(packageId: PackageId, purgeData: Boolean = false): Boolean = mutex.withLock {
        val pkg = installedPackages.remove(packageId) ?: return false

        // Unregister workflows
        for (wf in pkg.workflows) {
            workflowEngine.unregisterWorkflow(wf.id)
        }

        // Drop schemas if purgeData requested
        if (purgeData) {
            for (schema in pkg.schemas) {
                dataStore.dropSchema(schema.namespace, schema.entityName)
            }
        }

        // Update state tree
        stateStore.updateState { state ->
            val updatedPages = state.activePages.filterKeys { !it.startsWith("${packageId.value}:") }
            val updatedPkgs = state.installedPackages - packageId
            val updatedSchemas = state.activeSchemas.filterKeys { key ->
                pkg.schemas.none { it.qualifiedName == key }
            }
            val updatedWfs = state.activeWorkflows.filterKeys { wfId ->
                pkg.workflows.none { it.id == wfId }
            }

            state.copy(
                activePages = updatedPages,
                installedPackages = updatedPkgs,
                activeSchemas = updatedSchemas,
                activeWorkflows = updatedWfs
            )
        }

        eventBus?.publish(RuntimeEvent.PackageUninstalled(packageId))
        true
    }

    fun getPackage(packageId: PackageId): PackageDefinition? = installedPackages[packageId]

    fun listInstalledPackages(): List<PackageDefinition> = installedPackages.values.toList()
}
