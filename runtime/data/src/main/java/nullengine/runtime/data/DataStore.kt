package nullengine.runtime.data

import kotlinx.coroutines.flow.Flow
import nullengine.core.model.data.DataQuery
import nullengine.core.model.data.DataRecord
import nullengine.core.model.data.DataSchema
import nullengine.core.model.data.RelationRecord
import nullengine.core.model.id.EntityId

interface DataStore {
    // Schema operations
    suspend fun createSchema(schema: DataSchema)
    suspend fun getSchema(namespace: String, entityName: String): DataSchema?
    suspend fun listSchemas(namespace: String? = null): List<DataSchema>
    suspend fun dropSchema(namespace: String, entityName: String)

    // Record operations
    suspend fun insertRecord(record: DataRecord): EntityId
    suspend fun updateRecord(record: DataRecord): Boolean
    suspend fun deleteRecord(namespace: String, entityName: String, id: EntityId): Boolean
    suspend fun getRecord(namespace: String, entityName: String, id: EntityId): DataRecord?
    suspend fun queryRecords(query: DataQuery): List<DataRecord>

    // Relation operations (Personal Data Graph)
    suspend fun createRelation(relation: RelationRecord)
    suspend fun queryRelations(sourceNamespace: String, sourceEntity: String, sourceId: EntityId): List<RelationRecord>
    suspend fun deleteRelation(id: String): Boolean
}
