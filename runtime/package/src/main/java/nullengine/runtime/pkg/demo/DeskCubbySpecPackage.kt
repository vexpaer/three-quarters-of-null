package nullengine.runtime.pkg.demo

import nullengine.core.model.data.DataSchema
import nullengine.core.model.data.FieldType
import nullengine.core.model.data.RelationType
import nullengine.core.model.data.SchemaField
import nullengine.core.model.data.SchemaRelation
import nullengine.core.model.id.CapabilityId
import nullengine.core.model.id.NodeId
import nullengine.core.model.id.PackageId
import nullengine.core.model.id.SchemaVersion
import nullengine.core.model.id.WorkflowId
import nullengine.core.model.permission.PermissionRequirement
import nullengine.core.model.pkg.ExtensionCategory
import nullengine.core.model.pkg.PackageDefinition
import nullengine.core.model.pkg.PackageManifest
import nullengine.core.model.ui.ActionContract
import nullengine.core.model.ui.NodeType
import nullengine.core.model.ui.UiNode
import nullengine.core.model.ui.UiStyle
import nullengine.core.model.workflow.StepType
import nullengine.core.model.workflow.TriggerType
import nullengine.core.model.workflow.WorkflowDefinition
import nullengine.core.model.workflow.WorkflowStep
import nullengine.core.model.workflow.WorkflowTrigger

object DeskCubbySpecPackage {

    val ID = PackageId("demo.deskcubby")

    fun createDefinition(): PackageDefinition {
        val manifest = PackageManifest(
            id = ID,
            name = "DeskCubby Personal Space",
            version = SchemaVersion(1, 0, 0),
            author = "Null Community",
            description = "DeskCubby stress test specification: Diary, rich media, mood/habit logs, timeline, and correlation analytics.",
            category = ExtensionCategory.PACK,
            permissions = listOf(
                PermissionRequirement(
                    capabilityId = CapabilityId("system.storage"),
                    scope = "write",
                    reason = "Store attached journal media and backup archives"
                )
            )
        )

        // 1. Schemas
        val diarySchema = DataSchema(
            namespace = "deskcubby",
            entityName = "diary_entry",
            version = SchemaVersion(1, 0, 0),
            fields = listOf(
                SchemaField("title", FieldType.STRING, required = true),
                SchemaField("content", FieldType.STRING, required = true),
                SchemaField("mood_score", FieldType.INTEGER, defaultValue = "5"),
                SchemaField("weather", FieldType.STRING),
                SchemaField("media_ref", FieldType.STRING)
            ),
            relations = listOf(
                SchemaRelation(
                    name = "habits_completed",
                    targetNamespace = "deskcubby",
                    targetEntity = "habit_log",
                    relationType = RelationType.ONE_TO_MANY,
                    foreignKey = "diary_entry_id"
                )
            ),
            description = "Personal diary and journal entries"
        )

        val habitSchema = DataSchema(
            namespace = "deskcubby",
            entityName = "habit_log",
            version = SchemaVersion(1, 0, 0),
            fields = listOf(
                SchemaField("habit_name", FieldType.STRING, required = true),
                SchemaField("completed", FieldType.BOOLEAN, defaultValue = "true"),
                SchemaField("diary_entry_id", FieldType.REFERENCE)
            ),
            description = "Habit check-ins associated with daily entries"
        )

        // 2. UI Pages (Timeline, Entry Editor, Analytics Dashboard)
        val timelinePage = UiNode(
            id = NodeId("deskcubby_timeline"),
            type = NodeType.PAGE,
            children = listOf(
                UiNode(
                    id = NodeId("timeline_title"),
                    type = NodeType.TEXT,
                    props = mapOf("text" to "DeskCubby • Life Timeline"),
                    style = UiStyle(fontSizeSp = 22, fontWeight = "bold")
                ),
                UiNode(
                    id = NodeId("btn_new_entry"),
                    type = NodeType.BUTTON,
                    props = mapOf("label" to "+ Write New Entry"),
                    actions = mapOf(
                        "onClick" to ActionContract(type = "navigate", target = "deskcubby:editor")
                    )
                ),
                UiNode(
                    id = NodeId("entries_list"),
                    type = NodeType.LIST,
                    children = listOf(
                        UiNode(
                            id = NodeId("entry_card_sample"),
                            type = NodeType.CARD,
                            children = listOf(
                                UiNode(
                                    id = NodeId("entry_card_header"),
                                    type = NodeType.TEXT,
                                    props = mapOf("text" to "Today's Reflections"),
                                    style = UiStyle(fontWeight = "bold", fontSizeSp = 16)
                                ),
                                UiNode(
                                    id = NodeId("entry_card_body"),
                                    type = NodeType.TEXT,
                                    props = mapOf("text" to "Spent the morning building AI-native personal software runtimes...")
                                )
                            )
                        )
                    )
                ),
                UiNode(
                    id = NodeId("mood_trend_chart"),
                    type = NodeType.CHART,
                    props = mapOf("title" to "30-Day Mood Analytics", "data" to "4,5,6,5,7,8,7,6,8,9,7")
                )
            )
        )

        // 3. Workflows (Weekly Backup & Export)
        val exportWorkflow = WorkflowDefinition(
            id = WorkflowId("deskcubby_weekly_backup"),
            name = "Weekly Journal Auto-Archive",
            description = "Exports journal entries and archives them to sandboxed storage",
            packageId = ID.value,
            trigger = WorkflowTrigger(type = TriggerType.SCHEDULE, scheduleCronOrInterval = "0 0 * * 0"),
            steps = listOf(
                WorkflowStep(
                    id = "step_archive",
                    name = "Write Archive to Storage",
                    type = StepType.ACTION,
                    action = ActionContract(
                        type = "capability.call",
                        target = "system.storage",
                        payload = mapOf("method" to "write", "path" to "backups/deskcubby_weekly.json", "content" to "{}")
                    )
                )
            )
        )

        return PackageDefinition(
            manifest = manifest,
            uiTrees = mapOf("timeline" to timelinePage),
            schemas = listOf(diarySchema, habitSchema),
            workflows = listOf(exportWorkflow)
        )
    }
}
