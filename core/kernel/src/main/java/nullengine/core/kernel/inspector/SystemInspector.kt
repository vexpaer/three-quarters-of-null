package nullengine.core.kernel.inspector

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import nullengine.core.kernel.state.StateTreeStore

@Serializable
data class SystemDescription(
    val runtimeVersion: String,
    val isSafeMode: Boolean,
    val pagesCount: Int,
    val pageKeys: List<String>,
    val schemasCount: Int,
    val schemaNames: List<String>,
    val workflowsCount: Int,
    val workflowSummary: List<WorkflowSummaryInfo>,
    val packagesCount: Int,
    val packageSummary: List<PackageSummaryInfo>,
    val capabilitiesCount: Int,
    val capabilityIds: List<String>,
    val activePermissionsCount: Int
)

@Serializable
data class WorkflowSummaryInfo(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val triggerType: String
)

@Serializable
data class PackageSummaryInfo(
    val id: String,
    val name: String,
    val version: String,
    val category: String,
    val enabled: Boolean
)

class SystemInspector(
    private val stateTreeStore: StateTreeStore
) {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun describe(): SystemDescription {
        val state = stateTreeStore.getSnapshot()
        return SystemDescription(
            runtimeVersion = state.runtimeVersion,
            isSafeMode = state.isSafeMode,
            pagesCount = state.activePages.size,
            pageKeys = state.activePages.keys.toList(),
            schemasCount = state.activeSchemas.size,
            schemaNames = state.activeSchemas.keys.toList(),
            workflowsCount = state.activeWorkflows.size,
            workflowSummary = state.activeWorkflows.values.map {
                WorkflowSummaryInfo(
                    id = it.id.value,
                    name = it.name,
                    enabled = it.enabled,
                    triggerType = it.trigger.type.name
                )
            },
            packagesCount = state.installedPackages.size,
            packageSummary = state.installedPackages.values.map {
                PackageSummaryInfo(
                    id = it.manifest.id.value,
                    name = it.manifest.name,
                    version = it.manifest.version.toString(),
                    category = it.manifest.category.name,
                    enabled = it.isEnabled
                )
            },
            capabilitiesCount = state.activeCapabilities.size,
            capabilityIds = state.activeCapabilities.keys.map { it.value },
            activePermissionsCount = state.permissionGrants.size
        )
    }

    fun describeJson(): String {
        return json.encodeToString(describe())
    }
}
