package nullengine.core.model.pkg

import kotlinx.serialization.Serializable
import nullengine.core.model.data.DataSchema
import nullengine.core.model.id.PackageId
import nullengine.core.model.id.SchemaVersion
import nullengine.core.model.permission.PermissionRequirement
import nullengine.core.model.ui.UiNode
import nullengine.core.model.workflow.WorkflowDefinition

@Serializable
enum class ExtensionCategory {
    PACK,
    CAPABILITY,
    CONNECTOR,
    UI_COMPONENT,
    PERSONAL_MODULE
}

@Serializable
data class PackageDependency(
    val packageId: PackageId,
    val minVersion: SchemaVersion
)

@Serializable
data class PackageManifest(
    val id: PackageId,
    val name: String,
    val version: SchemaVersion = SchemaVersion.INITIAL,
    val author: String = "anonymous",
    val description: String = "",
    val category: ExtensionCategory = ExtensionCategory.PACK,
    val permissions: List<PermissionRequirement> = emptyList(),
    val dependencies: List<PackageDependency> = emptyList(),
    val minRuntimeVersion: SchemaVersion = SchemaVersion.INITIAL,
    val hash: String = "",
    val signature: String = ""
)

@Serializable
data class PackageDefinition(
    val manifest: PackageManifest,
    val uiTrees: Map<String, UiNode> = emptyMap(), // pageKey -> rootNode
    val schemas: List<DataSchema> = emptyList(),
    val workflows: List<WorkflowDefinition> = emptyList(),
    val themeTokens: Map<String, String> = emptyMap(),
    val isEnabled: Boolean = true
)
