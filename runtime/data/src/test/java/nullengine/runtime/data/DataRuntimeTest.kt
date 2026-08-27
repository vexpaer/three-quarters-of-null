package nullengine.runtime.data

import kotlinx.coroutines.runBlocking
import nullengine.core.model.data.DataQuery
import nullengine.core.model.data.DataRecord
import nullengine.core.model.data.DataSchema
import nullengine.core.model.data.FieldType
import nullengine.core.model.data.QueryFilter
import nullengine.core.model.data.RelationRecord
import nullengine.core.model.data.SchemaField
import nullengine.core.model.data.SortOption
import nullengine.core.model.id.CapabilityId
import nullengine.core.model.id.EntityId
import nullengine.core.model.ui.ActionContract
import nullengine.core.model.action.ActionDispatcher
import nullengine.runtime.data.action.DataActionHandler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataRuntimeTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun testSchemaAndRecordCrudWithPersistence() = runBlocking {
        val dbFile = tempFolder.newFile("test_db.json")
        val dataStore1 = InMemoryDataStore(persistenceFile = dbFile)

        val schema = DataSchema(
            namespace = "water",
            entityName = "log",
            fields = listOf(
                SchemaField("amount_ml", FieldType.INTEGER, required = true),
                SchemaField("drink_type", FieldType.STRING, defaultValue = "water")
            )
        )

        dataStore1.createSchema(schema)
        val recordId = EntityId("entry_1")
        val record = DataRecord(
            id = recordId,
            namespace = "water",
            entityName = "log",
            values = mapOf("amount_ml" to "250", "drink_type" to "tea")
        )
        dataStore1.insertRecord(record)

        // Reload into a new store to verify disk persistence
        val dataStore2 = InMemoryDataStore(persistenceFile = dbFile)
        val retrieved = dataStore2.getRecord("water", "log", recordId)
        assertNotNull(retrieved)
        assertEquals("250", retrieved?.values?.get("amount_ml"))

        // Type-aware numeric query
        val query = DataQuery(
            namespace = "water",
            entityName = "log",
            filters = listOf(QueryFilter("amount_ml", ">=", "200")),
            sort = listOf(SortOption("amount_ml", ascending = false))
        )
        val queryResult = dataStore2.queryRecords(query)
        assertEquals(1, queryResult.size)
    }

    @Test
    fun testPersonalDataGraphRelations() = runBlocking {
        val dataStore = InMemoryDataStore()

        val relation = RelationRecord(
            id = "rel_1",
            sourceNamespace = "diary",
            sourceEntity = "entry",
            sourceId = EntityId("diary_101"),
            relationName = "tagged_person",
            targetNamespace = "contacts",
            targetEntity = "person",
            targetId = EntityId("person_202")
        )

        dataStore.createRelation(relation)
        val relations = dataStore.queryRelations("diary", "entry", EntityId("diary_101"))
        assertEquals(1, relations.size)
        assertEquals("tagged_person", relations.first().relationName)
        assertEquals("person_202", relations.first().targetId.value)
    }

    @Test
    fun testDataActionHandler() = runBlocking {
        val dataStore = InMemoryDataStore()
        val dataHandler = DataActionHandler(dataStore)
        val dispatcher = ActionDispatcher(listOf(dataHandler))

        dataStore.createSchema(
            DataSchema(
                namespace = "water",
                entityName = "water_log",
                fields = listOf(SchemaField("amount_ml", FieldType.INTEGER))
            )
        )
        val dataAction = ActionContract(
            type = "data.insert",
            target = "water.water_log",
            payload = mapOf("id" to "water_auto_1", "amount_ml" to "300")
        )
        val dataResult = dispatcher.dispatch(dataAction)
        assertTrue(dataResult.success)
        assertEquals("water_auto_1", dataResult.data["recordId"])
    }
}
