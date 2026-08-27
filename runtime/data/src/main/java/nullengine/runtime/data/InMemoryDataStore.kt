package nullengine.runtime.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import nullengine.core.kernel.event.EventBus
import nullengine.core.model.data.DataQuery
import nullengine.core.model.data.DataRecord
import nullengine.core.model.data.DataSchema
import nullengine.core.model.data.FieldType
import nullengine.core.model.data.RelationRecord
import nullengine.core.model.event.RuntimeEvent
import nullengine.core.model.id.EntityId
import java.io.File
import java.util.concurrent.ConcurrentHashMap

@Serializable
data class PersistedDatabaseState(
    val schemas: Map<String, DataSchema> = emptyMap(),
    val records: Map<String, Map<String, DataRecord>> = emptyMap(),
    val relations: Map<String, RelationRecord> = emptyMap()
)

class InMemoryDataStore(
    private val eventBus: EventBus? = null,
    private val persistenceFile: File? = null
) : DataStore {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val mutex = Mutex()
    private val schemas = ConcurrentHashMap<String, DataSchema>()
    private val records = ConcurrentHashMap<String, MutableMap<String, DataRecord>>()
    private val relations = ConcurrentHashMap<String, RelationRecord>()

    init {
        loadPersistedData()
    }

    private fun loadPersistedData() {
        if (persistenceFile != null && persistenceFile.exists() && persistenceFile.length() > 0) {
            try {
                val state = json.decodeFromString<PersistedDatabaseState>(persistenceFile.readText())
                schemas.putAll(state.schemas)
                state.records.forEach { (k, v) ->
                    records[k] = ConcurrentHashMap(v)
                }
                relations.putAll(state.relations)
            } catch (_: Exception) {
                // Best effort recovery
            }
        }
    }

    private fun savePersistedData() {
        if (persistenceFile != null) {
            try {
                val parent = persistenceFile.parentFile
                if (parent != null && !parent.exists()) parent.mkdirs()

                val state = PersistedDatabaseState(
                    schemas = schemas.toMap(),
                    records = records.mapValues { it.value.toMap() },
                    relations = relations.toMap()
                )
                val tempFile = File(persistenceFile.parentFile, "${persistenceFile.name}.tmp")
                tempFile.writeText(json.encodeToString(state))
                tempFile.renameTo(persistenceFile)
            } catch (_: Exception) {
                // Best effort write
            }
        }
    }

    override suspend fun createSchema(schema: DataSchema) = mutex.withLock {
        val key = schema.qualifiedName
        schemas[key] = schema
        records.putIfAbsent(key, ConcurrentHashMap())
        savePersistedData()
    }

    override suspend fun getSchema(namespace: String, entityName: String): DataSchema? {
        return schemas["$namespace.$entityName"]
    }

    override suspend fun listSchemas(namespace: String?): List<DataSchema> {
        return if (namespace != null) {
            schemas.values.filter { it.namespace == namespace }
        } else {
            schemas.values.toList()
        }
    }

    override suspend fun dropSchema(namespace: String, entityName: String) = mutex.withLock {
        val key = "$namespace.$entityName"
        schemas.remove(key)
        records.remove(key)
        savePersistedData()
    }

    override suspend fun insertRecord(record: DataRecord): EntityId = mutex.withLock {
        val key = "${record.namespace}.${record.entityName}"
        val schema = schemas[key] ?: error("Schema $key does not exist")

        // Validate required fields
        for (field in schema.fields) {
            if (field.required && !record.values.containsKey(field.name)) {
                error("Field ${field.name} is required for $key")
            }
        }

        val entityMap = records.getOrPut(key) { ConcurrentHashMap() }
        entityMap[record.id.value] = record
        savePersistedData()

        eventBus?.publish(
            RuntimeEvent.DataChanged(
                namespace = record.namespace,
                entityName = record.entityName,
                operation = "INSERT",
                recordId = record.id
            )
        )

        record.id
    }

    override suspend fun updateRecord(record: DataRecord): Boolean = mutex.withLock {
        val key = "${record.namespace}.${record.entityName}"
        val entityMap = records[key] ?: return false
        if (!entityMap.containsKey(record.id.value)) return false

        entityMap[record.id.value] = record.copy(updatedAt = System.currentTimeMillis())
        savePersistedData()

        eventBus?.publish(
            RuntimeEvent.DataChanged(
                namespace = record.namespace,
                entityName = record.entityName,
                operation = "UPDATE",
                recordId = record.id
            )
        )

        true
    }

    override suspend fun deleteRecord(namespace: String, entityName: String, id: EntityId): Boolean = mutex.withLock {
        val key = "$namespace.$entityName"
        val entityMap = records[key] ?: return false
        val removed = entityMap.remove(id.value) != null

        if (removed) {
            savePersistedData()
            eventBus?.publish(
                RuntimeEvent.DataChanged(
                    namespace = namespace,
                    entityName = entityName,
                    operation = "DELETE",
                    recordId = id
                )
            )
        }

        removed
    }

    override suspend fun getRecord(namespace: String, entityName: String, id: EntityId): DataRecord? {
        val key = "$namespace.$entityName"
        return records[key]?.get(id.value)
    }

    override suspend fun queryRecords(query: DataQuery): List<DataRecord> {
        val key = "${query.namespace}.${query.entityName}"
        val schema = schemas[key]
        val allRecords = records[key]?.values?.toList() ?: emptyList()

        var filtered = allRecords
        for (filter in query.filters) {
            val fieldDef = schema?.fields?.find { it.name == filter.field }
            val isNumeric = fieldDef?.type == FieldType.INTEGER || fieldDef?.type == FieldType.REAL

            filtered = filtered.filter { record ->
                val fieldValue = record.values[filter.field] ?: return@filter false
                if (isNumeric) {
                    val fieldNum = fieldValue.toDoubleOrNull() ?: return@filter false
                    val filterNum = filter.value.toDoubleOrNull() ?: return@filter false
                    when (filter.operator) {
                        "=" -> fieldNum == filterNum
                        "!=" -> fieldNum != filterNum
                        ">" -> fieldNum > filterNum
                        "<" -> fieldNum < filterNum
                        ">=" -> fieldNum >= filterNum
                        "<=" -> fieldNum <= filterNum
                        "IN" -> filter.value.split(",").mapNotNull { it.trim().toDoubleOrNull() }.contains(fieldNum)
                        else -> true
                    }
                } else {
                    when (filter.operator) {
                        "=" -> fieldValue.equals(filter.value, ignoreCase = true)
                        "!=" -> !fieldValue.equals(filter.value, ignoreCase = true)
                        "LIKE" -> fieldValue.contains(filter.value, ignoreCase = true)
                        "IN" -> filter.value.split(",").map { it.trim() }.contains(fieldValue)
                        else -> fieldValue.compareTo(filter.value) >= 0
                    }
                }
            }
        }

        // Multi-field sort with type awareness
        if (query.sort.isNotEmpty()) {
            var comparator: Comparator<DataRecord>? = null
            for (sortOpt in query.sort) {
                val fieldDef = schema?.fields?.find { it.name == sortOpt.field }
                val isNumeric = fieldDef?.type == FieldType.INTEGER || fieldDef?.type == FieldType.REAL

                val currentComp = Comparator<DataRecord> { r1, r2 ->
                    val v1 = r1.values[sortOpt.field]
                    val v2 = r2.values[sortOpt.field]
                    val res = if (isNumeric) {
                        val n1 = v1?.toDoubleOrNull() ?: Double.MIN_VALUE
                        val n2 = v2?.toDoubleOrNull() ?: Double.MIN_VALUE
                        n1.compareTo(n2)
                    } else {
                        (v1 ?: "").compareTo(v2 ?: "")
                    }
                    if (sortOpt.ascending) res else -res
                }
                comparator = if (comparator == null) currentComp else comparator.then(currentComp)
            }
            if (comparator != null) {
                filtered = filtered.sortedWith(comparator)
            }
        }

        // Offset & Limit
        val offset = query.offset ?: 0
        val limit = query.limit ?: filtered.size
        return filtered.drop(offset).take(limit)
    }

    override suspend fun createRelation(relation: RelationRecord) = mutex.withLock {
        relations[relation.id] = relation
        savePersistedData()
    }

    override suspend fun queryRelations(
        sourceNamespace: String,
        sourceEntity: String,
        sourceId: EntityId
    ): List<RelationRecord> {
        return relations.values.filter {
            it.sourceNamespace == sourceNamespace &&
                it.sourceEntity == sourceEntity &&
                it.sourceId == sourceId
        }
    }

    override suspend fun deleteRelation(id: String): Boolean = mutex.withLock {
        val removed = relations.remove(id) != null
        if (removed) savePersistedData()
        removed
    }
}
