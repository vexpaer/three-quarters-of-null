package nullengine.runtime.pkg.demo

import nullengine.core.model.data.DataSchema
import nullengine.core.model.data.FieldType
import nullengine.core.model.data.SchemaField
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
import nullengine.core.model.ui.UiSurface
import nullengine.core.model.workflow.StepType
import nullengine.core.model.workflow.TriggerType
import nullengine.core.model.workflow.WorkflowDefinition
import nullengine.core.model.workflow.WorkflowStep
import nullengine.core.model.workflow.WorkflowTrigger

object WaterDemoPackage {

    val ID = PackageId("demo.water")

    fun createDefinition(): PackageDefinition {
        val manifest = PackageManifest(
            id = ID,
            name = "Water Tracker Demo",
            version = SchemaVersion(1, 0, 0),
            author = "Null Community",
            description = "A lightweight hydration tracking package built entirely on 3/4 of null generic primitives.",
            category = ExtensionCategory.PACK,
            permissions = listOf(
                PermissionRequirement(
                    capabilityId = CapabilityId("system.notification"),
                    scope = "notify",
                    reason = "Send scheduled reminders when water intake is low."
                )
            )
        )

        val waterSchema = DataSchema(
            namespace = "demo_water",
            entityName = "water_log",
            version = SchemaVersion(1, 0, 0),
            fields = listOf(
                SchemaField("amount_ml", FieldType.INTEGER, required = true),
                SchemaField("drink_type", FieldType.STRING, defaultValue = "water"),
                SchemaField("note", FieldType.STRING)
            ),
            description = "Hydration log records"
        )

        val waterUiPage = UiNode(
            id = NodeId("water_page_root"),
            type = NodeType.PAGE,
            children = listOf(
                UiNode(
                    id = NodeId("water_header"),
                    type = NodeType.TEXT,
                    props = mapOf("text" to "Hydration Tracker"),
                    style = UiStyle(fontSizeSp = 22, fontWeight = "bold")
                ),
                UiNode(
                    id = NodeId("water_progress_bar"),
                    type = NodeType.PROGRESS,
                    props = mapOf("label" to "Daily Hydration Goal (2000ml)", "progress" to "0.65"),
                    style = UiStyle(textColor = "#00D2BA", heightDp = 12)
                ),
                UiNode(
                    id = NodeId("water_actions_row"),
                    type = NodeType.ROW,
                    children = listOf(
                        UiNode(
                            id = NodeId("btn_add_250"),
                            type = NodeType.BUTTON,
                            props = mapOf("label" to "+250 ml"),
                            actions = mapOf(
                                "onClick" to ActionContract(
                                    type = "data.insert",
                                    target = "demo_water.water_log",
                                    payload = mapOf("amount_ml" to "250", "drink_type" to "water")
                                )
                            ),
                            supportedSurfaces = setOf(UiSurface.PAGE, UiSurface.WIDGET)
                        ),
                        UiNode(
                            id = NodeId("btn_add_500"),
                            type = NodeType.BUTTON,
                            props = mapOf("label" to "+500 ml"),
                            actions = mapOf(
                                "onClick" to ActionContract(
                                    type = "data.insert",
                                    target = "demo_water.water_log",
                                    payload = mapOf("amount_ml" to "500", "drink_type" to "water")
                                )
                            ),
                            supportedSurfaces = setOf(UiSurface.PAGE, UiSurface.WIDGET)
                        )
                    )
                ),
                UiNode(
                    id = NodeId("water_weekly_chart"),
                    type = NodeType.CHART,
                    props = mapOf("title" to "Weekly Intake (ml)", "data" to "1750, 2000, 1500, 2250, 1900, 2100, 1800")
                )
            )
        )

        val reminderWorkflow = WorkflowDefinition(
            id = WorkflowId("water_hourly_reminder"),
            name = "Hydration Reminder",
            description = "Sends an hourly reminder if hydration is below daily threshold",
            packageId = ID.value,
            trigger = WorkflowTrigger(
                type = TriggerType.SCHEDULE,
                scheduleCronOrInterval = "0 * * * *"
            ),
            steps = listOf(
                WorkflowStep(
                    id = "step_notify",
                    name = "Post Notification",
                    type = StepType.ACTION,
                    action = ActionContract(
                        type = "capability.call",
                        target = "system.notification",
                        payload = mapOf("method" to "post", "title" to "Hydration Check", "body" to "Time to drink a glass of water!")
                    )
                )
            )
        )

        return PackageDefinition(
            manifest = manifest,
            uiTrees = mapOf("tracker" to waterUiPage),
            schemas = listOf(waterSchema),
            workflows = listOf(reminderWorkflow)
        )
    }
}
