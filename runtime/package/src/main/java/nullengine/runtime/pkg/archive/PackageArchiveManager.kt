package nullengine.runtime.pkg.archive

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import nullengine.core.model.data.DataRecord
import nullengine.core.model.data.RelationRecord
import nullengine.core.model.id.EntityId
import nullengine.core.model.pkg.PackageDefinition
import nullengine.runtime.data.DataStore

@Serializable
enum class ExportMode {
    STRUCTURE_ONLY,
    STRUCTURE_AND_DATA
}

@Serializable
data class PackageArchive(
    val formatVersion: String = "1.0",
    val packageDefinition: PackageDefinition,
    val records: List<DataRecord> = emptyList(),
    val relations: List<RelationRecord> = emptyList(),
    val exportedAt: Long = System.currentTimeMillis()
)

class PackageArchiveManager(
    private val dataStore: DataStore
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportPackage(
        pkg: PackageDefinition,
        mode: ExportMode = ExportMode.STRUCTURE_ONLY
    ): String {
        val records = mutableListOf<DataRecord>()
        val relations = mutableListOf<RelationRecord>()

        if (mode == ExportMode.STRUCTURE_AND_DATA) {
            for (schema in pkg.schemas) {
                val query = nullengine.core.model.data.DataQuery(
                    namespace = schema.namespace,
                    entityName = schema.entityName
                )
                val fetched = dataStore.queryRecords(query)
                records.addAll(fetched)
                for (rec in fetched) {
                    val rels = dataStore.queryRelations(rec.namespace, rec.entityName, rec.id)
                    relations.addAll(rels)
                }
            }
        }

        val archive = PackageArchive(
            packageDefinition = pkg,
            records = records,
            relations = relations
        )
        return json.encodeToString(archive)
    }

    suspend fun importPackageArchive(archiveJson: String): PackageDefinition {
        val archive = parseArchive(archiveJson)
        // Restore data records & relations if present
        for (record in archive.records) {
            try {
                dataStore.insertRecord(record)
            } catch (_: Exception) {
                dataStore.updateRecord(record)
            }
        }
        for (rel in archive.relations) {
            dataStore.createRelation(rel)
        }
        return archive.packageDefinition
    }

    fun parseArchive(archiveJson: String): PackageArchive {
        return json.decodeFromString<PackageArchive>(archiveJson)
    }
}
