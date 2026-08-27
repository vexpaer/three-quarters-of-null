package nullengine.runtime.ui

import androidx.compose.ui.graphics.Color
import nullengine.core.model.id.NodeId
import nullengine.core.model.ui.ActionContract
import nullengine.core.model.ui.NodeType
import nullengine.core.model.ui.UiNode
import nullengine.core.model.ui.UiStyle
import nullengine.core.model.ui.UiSurface
import nullengine.runtime.ui.theme.DesignTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiRuntimeTest {

    @Test
    fun testColorParsing() {
        val color1 = DesignTokens.parseColor("#FF5252", Color.Black)
        val defaultColor = DesignTokens.parseColor("invalid", Color.White)

        assertEquals(Color.White, defaultColor)
    }

    @Test
    fun testMultiSurfaceContractFiltering() {
        val pageOnlyNode = UiNode(
            id = NodeId("page_text"),
            type = NodeType.TEXT,
            props = mapOf("text" to "Only for Page"),
            supportedSurfaces = setOf(UiSurface.PAGE)
        )

        val widgetSupportedNode = UiNode(
            id = NodeId("widget_btn"),
            type = NodeType.BUTTON,
            props = mapOf("label" to "Quick Add"),
            supportedSurfaces = setOf(UiSurface.PAGE, UiSurface.WIDGET)
        )

        assertTrue(pageOnlyNode.supportedSurfaces.contains(UiSurface.PAGE))
        assertFalse(pageOnlyNode.supportedSurfaces.contains(UiSurface.WIDGET))

        assertTrue(widgetSupportedNode.supportedSurfaces.contains(UiSurface.PAGE))
        assertTrue(widgetSupportedNode.supportedSurfaces.contains(UiSurface.WIDGET))
    }

    @Test
    fun testActionContractBinding() {
        val action = ActionContract(
            type = "data.insert",
            target = "water.water_log",
            payload = mapOf("amount_ml" to "250"),
            confirmationRequired = false
        )

        val buttonNode = UiNode(
            id = NodeId("quick_add_btn"),
            type = NodeType.BUTTON,
            props = mapOf("label" to "+250ml"),
            actions = mapOf("onClick" to action)
        )

        assertEquals("data.insert", buttonNode.actions["onClick"]?.type)
        assertEquals("250", buttonNode.actions["onClick"]?.payload?.get("amount_ml"))
    }
}
