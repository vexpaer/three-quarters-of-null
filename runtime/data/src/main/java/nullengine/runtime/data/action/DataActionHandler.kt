package nullengine.runtime.data.action

import nullengine.core.model.action.ActionHandler
import nullengine.core.model.action.ActionResult
import nullengine.core.model.data.DataRecord
import nullengine.core.model.id.EntityId
import nullengine.core.model.ui.ActionContract
import nullengine.runtime.data.DataStore
import java.util.UUID

class DataActionHandler(
    private val dataStore: DataStore
) : ActionHandler {

    override suspend fun canHandle(action: ActionContract): Boolean {
        return action.type.startsWith("data.")
    }

    override suspend fun execute(action: ActionContract): ActionResult {
        return try {
            when (action.type) {
                "data.insert" -> {
                    val target = action.target ?: error("Target schema required for data.insert (e.g. 'namespace.entity')")
                    val parts = target.split(".")
                    val namespace = parts[0]
                    val entityName = parts.getOrNull(1) ?: error("Invalid target schema format: $target")
                    val recordId = EntityId(action.payload["id"] ?: UUID.randomUUID().toString())

                    val record = DataRecord(
                        id = recordId,
                        namespace = namespace,
                        entityName = entityName,
                        values = action.payload.filterKeys { it != "id" }
                    )
                    dataStore.insertRecord(record)
                    ActionResult(success = true, data = mapOf("recordId" to recordId.value))
                }
                "data.delete" -> {
                    val target = action.target ?: error("Target schema required for data.delete")
                    val parts = target.split(".")
                    val namespace = parts[0]
                    val entityName = parts[1]
                    val id = EntityId(action.payload["id"] ?: error("Record ID required for data.delete"))
                    val deleted = dataStore.deleteRecord(namespace, entityName, id)
                    ActionResult(success = deleted)
                }
                else -> ActionResult(success = false, errorMessage = "Unsupported data action: ${action.type}")
            }
        } catch (e: Exception) {
            ActionResult(success = false, errorMessage = e.message)
        }
    }
}
