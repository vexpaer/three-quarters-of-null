package nullengine.core.model.data

import kotlinx.serialization.Serializable
import nullengine.core.model.id.EntityId
import nullengine.core.model.id.SchemaVersion

@Serializable
enum class FieldType {
    STRING,
    INTEGER,
    REAL,
    BOOLEAN,
    DATETIME,
    JSON,
    REFERENCE,
    LIST
}

@Serializable
enum class RelationType {
    ONE_TO_ONE,
    ONE_TO_MANY,
    MANY_TO_MANY
}

@Serializable
enum class DataClass {
    PERSONAL_DATA,
    AI_MEMORY,
    AI_CONTEXT
}

@Serializable
data class SchemaField(
    val name: String,
    val type: FieldType,
    val required: Boolean = false,
    val defaultValue: String? = null,
    val description: String? = null
)

@Serializable
data class SchemaRelation(
    val name: String,
    val targetNamespace: String,
    val targetEntity: String,
    val relationType: RelationType,
    val foreignKey: String
)

@Serializable
data class DataSchema(
    val namespace: String,
    val entityName: String,
    val version: SchemaVersion = SchemaVersion.INITIAL,
    val dataClass: DataClass = DataClass.PERSONAL_DATA,
    val fields: List<SchemaField> = emptyList(),
    val relations: List<SchemaRelation> = emptyList(),
    val description: String? = null
) {
    val qualifiedName: String get() = "$namespace.$entityName"
}

@Serializable
data class DataRecord(
    val id: EntityId,
    val namespace: String,
    val entityName: String,
    val values: Map<String, String>,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class QueryFilter(
    val field: String,
    val operator: String, // "=", "!=", ">", "<", ">=", "<=", "LIKE", "IN"
    val value: String
)

@Serializable
data class SortOption(
    val field: String,
    val ascending: Boolean = true
)

@Serializable
data class DataQuery(
    val namespace: String,
    val entityName: String,
    val filters: List<QueryFilter> = emptyList(),
    val sort: List<SortOption> = emptyList(),
    val limit: Int? = null,
    val offset: Int? = null
)

@Serializable
data class RelationRecord(
    val id: String,
    val sourceNamespace: String,
    val sourceEntity: String,
    val sourceId: EntityId,
    val relationName: String,
    val targetNamespace: String,
    val targetEntity: String,
    val targetId: EntityId,
    val createdAt: Long = System.currentTimeMillis()
)
