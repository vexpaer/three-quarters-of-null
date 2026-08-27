package nullengine.core.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import nullengine.core.model.data.DataSchema
import nullengine.core.model.data.FieldType
import nullengine.core.model.data.SchemaField
import nullengine.core.model.id.NodeId
import nullengine.core.model.id.PackageId
import nullengine.core.model.id.SchemaVersion
import nullengine.core.model.mutation.ChangeSet
import nullengine.core.model.mutation.MutationOp
import nullengine.core.model.pkg.PackageManifest
import nullengine.core.model.ui.ActionContract
import nullengine.core.model.ui.NodeType
import nullengine.core.model.ui.UiNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CoreModelTest {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun testUiIrSerializationAndTreeManipulation() {
        val root = UiNode(
            id = NodeId("root"),
            type = NodeType.PAGE,
            children = listOf(
                UiNode(
                    id = NodeId("header"),
                    type = NodeType.TEXT,
                    props = mapOf("text" to "Hello World")
                ),
                UiNode(
                    id = NodeId("btn"),
                    type = NodeType.BUTTON,
                    props = mapOf("label" to "Click Me"),
                    actions = mapOf("onClick" to ActionContract(type = "navigate", target = "details"))
                )
            )
        )

        val serialized = json.encodeToString(root)
        val deserialized = json.decodeFromString<UiNode>(serialized)

        assertEquals("root", deserialized.id.value)
        assertEquals(2, deserialized.children.size)
        assertNotNull(deserialized.findNodeById(NodeId("btn")))
        assertNull(deserialized.findNodeById(NodeId("non_existent")))

        // Test replace
        val updatedBtn = UiNode(
            id = NodeId("btn"),
            type = NodeType.BUTTON,
            props = mapOf("label" to "Clicked!")
        )
        val modifiedRoot = deserialized.replaceNode(NodeId("btn"), updatedBtn)
        assertEquals("Clicked!", modifiedRoot.findNodeById(NodeId("btn"))?.props?.get("label"))

        // Test remove
        val withoutHeader = modifiedRoot.removeNode(NodeId("header"))
        assertNull(withoutHeader.findNodeById(NodeId("header")))
        assertEquals(1, withoutHeader.children.size)
    }

    @Test
    fun testDataSchemaSerialization() {
        val schema = DataSchema(
            namespace = "demo",
            entityName = "user_note",
            version = SchemaVersion(1, 1, 0),
            fields = listOf(
                SchemaField("title", FieldType.STRING, required = true),
                SchemaField("count", FieldType.INTEGER, defaultValue = "0")
            )
        )

        val serialized = json.encodeToString(schema)
        val deserialized = json.decodeFromString<DataSchema>(serialized)

        assertEquals("demo.user_note", deserialized.qualifiedName)
        assertEquals(2, deserialized.fields.size)
        assertEquals(1, deserialized.version.minor)
    }

    @Test
    fun testChangeSetSerialization() {
        val changeSet = ChangeSet(
            id = nullengine.core.model.id.ChangeSetId("cs-1"),
            description = "Add page and schema",
            requesterId = "ai",
            operations = listOf(
                MutationOp.UpsertUiPage(
                    pageKey = "home",
                    rootNode = UiNode(id = NodeId("page_1"), type = NodeType.PAGE)
                ),
                MutationOp.CreateDataSchema(
                    schema = DataSchema("test", "metric")
                )
            )
        )

        val serialized = json.encodeToString(changeSet)
        val deserialized = json.decodeFromString<ChangeSet>(serialized)

        assertEquals("cs-1", deserialized.id.value)
        assertEquals(2, deserialized.operations.size)
    }
}
