package nullengine.feature.ai.tools

import kotlinx.serialization.json.Json
import nullengine.core.kernel.RuntimeKernel
import nullengine.core.model.data.DataQuery
import nullengine.core.model.data.DataRecord
import nullengine.core.model.data.DataSchema
import nullengine.core.model.id.ChangeSetId
import nullengine.core.model.id.EntityId
import nullengine.core.model.id.NodeId
import nullengine.core.model.id.PackageId
import nullengine.core.model.id.WorkflowId
import nullengine.core.model.mutation.ChangeSet
import nullengine.core.model.mutation.MutationOp
import nullengine.core.model.pkg.PackageDefinition
import nullengine.core.model.ui.NodeType
import nullengine.core.model.ui.UiNode
import nullengine.core.model.workflow.WorkflowDefinition
import nullengine.runtime.capability.CapabilityRegistry
import nullengine.runtime.data.DataStore
import nullengine.runtime.mutation.MutationEngine
import nullengine.runtime.pkg.PackageManager
import nullengine.runtime.workflow.WorkflowEngine
import java.util.UUID

class AiToolRegistry(
    private val kernel: RuntimeKernel,
    private val dataStore: DataStore,
    private val workflowEngine: WorkflowEngine,
    private val capabilityRegistry: CapabilityRegistry,
    private val packageManager: PackageManager,
    private val mutationEngine: MutationEngine
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun executeTool(name: String, argsJson: String): String {
        return try {
            when (name) {
                "system.describe" -> kernel.inspector.describeJson()

                "ui.inspect" -> {
                    val pageKey = json.decodeFromString<Map<String, String>>(argsJson)["pageKey"]
                    if (pageKey != null) {
                        val node = kernel.stateStore.getSnapshot().activePages[pageKey]
                        node?.let { json.encodeToString(UiNode.serializer(), it) } ?: "Page not found: $pageKey"
                    } else {
                        json.encodeToString(kernel.stateStore.getSnapshot().activePages.keys.toList())
                    }
                }

                "ui.create" -> {
                    val rootNode = json.decodeFromString<UiNode>(argsJson)
                    val pageKey = rootNode.id.value
                    val cs = ChangeSet(
                        id = ChangeSetId("ai_ui_${UUID.randomUUID()}"),
                        description = "Create UI page $pageKey",
                        requesterId = "ai",
                        operations = listOf(MutationOp.UpsertUiPage(pageKey, rootNode))
                    )
                    val res = mutationEngine.proposeAndApply(cs)
                    "UI page created: ${res.success}"
                }

                "ui.modify" -> {
                    val rootNode = json.decodeFromString<UiNode>(argsJson)
                    val pageKey = rootNode.id.value
                    val cs = ChangeSet(
                        id = ChangeSetId("ai_ui_mod_${UUID.randomUUID()}"),
                        description = "Modify UI page $pageKey",
                        requesterId = "ai",
                        operations = listOf(MutationOp.UpsertUiPage(pageKey, rootNode))
                    )
                    val res = mutationEngine.proposeAndApply(cs)
                    "UI page modified: ${res.success}"
                }

                "data.inspect" -> {
                    val schemas = dataStore.listSchemas()
                    json.encodeToString(schemas)
                }

                "data.createSchema" -> {
                    val schema = json.decodeFromString<DataSchema>(argsJson)
                    val cs = ChangeSet(
                        id = ChangeSetId("ai_schema_${UUID.randomUUID()}"),
                        description = "Create schema ${schema.qualifiedName}",
                        requesterId = "ai",
                        operations = listOf(MutationOp.CreateDataSchema(schema))
                    )
                    val res = mutationEngine.proposeAndApply(cs)
                    "Schema created: ${res.success}"
                }

                "data.insert" -> {
                    val record = json.decodeFromString<DataRecord>(argsJson)
                    val cs = ChangeSet(
                        id = ChangeSetId("ai_insert_${UUID.randomUUID()}"),
                        description = "Insert record into ${record.namespace}.${record.entityName}",
                        requesterId = "ai",
                        operations = listOf(MutationOp.InsertDataRecord(record))
                    )
                    val res = mutationEngine.proposeAndApply(cs)
                    "Record inserted: ${res.success}"
                }

                "data.query" -> {
                    val query = json.decodeFromString<DataQuery>(argsJson)
                    val records = dataStore.queryRecords(query)
                    json.encodeToString(records)
                }

                "data.update" -> {
                    val record = json.decodeFromString<DataRecord>(argsJson)
                    val cs = ChangeSet(
                        id = ChangeSetId("ai_update_${UUID.randomUUID()}"),
                        description = "Update record in ${record.namespace}.${record.entityName}",
                        requesterId = "ai",
                        operations = listOf(MutationOp.UpdateDataRecord(record))
                    )
                    val res = mutationEngine.proposeAndApply(cs)
                    "Record updated: ${res.success}"
                }

                "workflow.inspect" -> {
                    val list = workflowEngine.listWorkflows()
                    json.encodeToString(list)
                }

                "workflow.create" -> {
                    val workflow = json.decodeFromString<WorkflowDefinition>(argsJson)
                    val cs = ChangeSet(
                        id = ChangeSetId("ai_wf_${UUID.randomUUID()}"),
                        description = "Create workflow ${workflow.name}",
                        requesterId = "ai",
                        operations = listOf(MutationOp.UpsertWorkflow(workflow))
                    )
                    val res = mutationEngine.proposeAndApply(cs)
                    "Workflow created: ${res.success}"
                }

                "workflow.update" -> {
                    val workflow = json.decodeFromString<WorkflowDefinition>(argsJson)
                    val cs = ChangeSet(
                        id = ChangeSetId("ai_wf_mod_${UUID.randomUUID()}"),
                        description = "Update workflow ${workflow.name}",
                        requesterId = "ai",
                        operations = listOf(MutationOp.UpsertWorkflow(workflow))
                    )
                    val res = mutationEngine.proposeAndApply(cs)
                    "Workflow updated: ${res.success}"
                }

                "extension.inspect" -> {
                    val list = packageManager.listInstalledPackages().map { it.manifest }
                    json.encodeToString(list)
                }

                "extension.installLocal" -> {
                    val pkg = json.decodeFromString<PackageDefinition>(argsJson)
                    val cs = ChangeSet(
                        id = ChangeSetId("ai_pkg_${UUID.randomUUID()}"),
                        description = "Install package ${pkg.manifest.name}",
                        requesterId = "ai",
                        operations = listOf(MutationOp.InstallPackage(pkg))
                    )
                    val res = mutationEngine.proposeAndApply(cs)
                    "Package installed: ${res.success}"
                }

                "capability.inspect" -> {
                    val list = capabilityRegistry.listDeclarations()
                    json.encodeToString(list)
                }

                else -> "Unknown tool: $name"
            }
        } catch (e: Exception) {
            "Tool execution error ($name): ${e.message}"
        }
    }
}
