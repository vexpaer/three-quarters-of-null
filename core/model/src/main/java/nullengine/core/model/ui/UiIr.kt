package nullengine.core.model.ui

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import nullengine.core.model.id.NodeId

@Serializable
enum class NodeType {
    PAGE,
    COLUMN,
    ROW,
    STACK,
    TEXT,
    BUTTON,
    CARD,
    IMAGE,
    LIST,
    GRID,
    SPACER,
    DIVIDER,
    TEXT_INPUT,
    TOGGLE,
    PROGRESS,
    CHART,
    NAVIGATION_CONTAINER
}

@Serializable
enum class UiSurface {
    PAGE,
    WIDGET,
    NOTIFICATION,
    SHORTCUT,
    OVERLAY
}

@Serializable
data class UiStyle(
    val textColor: String? = null,
    val backgroundColor: String? = null,
    val paddingDp: Int? = null,
    val marginDp: Int? = null,
    val cornerRadiusDp: Int? = null,
    val fontSizeSp: Int? = null,
    val fontWeight: String? = null, // "normal", "bold", "medium"
    val alignment: String? = null, // "start", "center", "end"
    val widthFraction: Float? = null,
    val heightDp: Int? = null,
    val elevationDp: Int? = null
)

@Serializable
data class ActionContract(
    val type: String, // e.g. "navigate", "data.insert", "workflow.trigger", "capability.call"
    val target: String? = null,
    val payload: Map<String, String> = emptyMap(),
    val confirmationRequired: Boolean = false,
    val confirmationPrompt: String? = null
)

@Serializable
data class UiNode(
    val id: NodeId,
    val type: NodeType,
    val props: Map<String, String> = emptyMap(),
    val style: UiStyle = UiStyle(),
    val children: List<UiNode> = emptyList(),
    val actions: Map<String, ActionContract> = emptyMap(),
    val supportedSurfaces: Set<UiSurface> = setOf(UiSurface.PAGE)
) {
    fun findNodeById(targetId: NodeId): UiNode? {
        if (id == targetId) return this
        for (child in children) {
            val found = child.findNodeById(targetId)
            if (found != null) return found
        }
        return null
    }

    fun replaceNode(targetId: NodeId, replacement: UiNode): UiNode {
        if (id == targetId) return replacement
        return copy(children = children.map { it.replaceNode(targetId, replacement) })
    }

    fun removeNode(targetId: NodeId): UiNode {
        return copy(children = children.filter { it.id != targetId }.map { it.removeNode(targetId) })
    }
}
