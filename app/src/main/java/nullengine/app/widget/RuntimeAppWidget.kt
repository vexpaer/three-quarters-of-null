package nullengine.app.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.runBlocking
import nullengine.app.NullApplication
import nullengine.core.model.ui.ActionContract

class QuickLogActionCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? NullApplication ?: return
        val action = ActionContract(
            type = "data.insert",
            target = "demo_water.water_log",
            payload = mapOf("amount_ml" to "250", "drink_type" to "water")
        )
        app.actionDispatcher.dispatch(action)
    }
}

class RuntimeAppWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? NullApplication
        val activeSchemasCount = app?.kernel?.stateStore?.getSnapshot()?.activeSchemas?.size ?: 0
        val activeWorkflowsCount = app?.kernel?.stateStore?.getSnapshot()?.activeWorkflows?.size ?: 0

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(0xFF1A1D27)))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "3/4 of null",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF6C70EB)),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "Schemas: $activeSchemasCount | Automations: $activeWorkflowsCount",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFA0A6B8)),
                        fontSize = 11.sp
                    )
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = "[+250ml Quick Log]",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF00D2BA)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = GlanceModifier.clickable(actionRunCallback<QuickLogActionCallback>())
                )
            }
        }
    }
}

class RuntimeAppWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RuntimeAppWidget()
}
