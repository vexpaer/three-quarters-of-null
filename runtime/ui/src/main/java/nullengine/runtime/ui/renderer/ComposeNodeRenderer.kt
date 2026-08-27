package nullengine.runtime.ui.renderer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nullengine.core.model.ui.ActionContract
import nullengine.core.model.ui.NodeType
import nullengine.core.model.ui.UiNode
import nullengine.core.model.ui.UiStyle
import nullengine.core.model.ui.UiSurface
import nullengine.runtime.ui.theme.DesignTokens

typealias OnActionDispatch = (ActionContract) -> Unit

@Composable
fun RenderUiNode(
    node: UiNode,
    surface: UiSurface = UiSurface.PAGE,
    onAction: OnActionDispatch = {}
) {
    if (!node.supportedSurfaces.contains(surface)) {
        return
    }

    when (node.type) {
        NodeType.PAGE -> RenderPage(node, surface, onAction)
        NodeType.COLUMN -> RenderColumn(node, surface, onAction)
        NodeType.ROW -> RenderRow(node, surface, onAction)
        NodeType.STACK -> RenderStack(node, surface, onAction)
        NodeType.TEXT -> RenderText(node, onAction)
        NodeType.BUTTON -> RenderButton(node, onAction)
        NodeType.CARD -> RenderCard(node, surface, onAction)
        NodeType.IMAGE -> RenderImage(node)
        NodeType.LIST -> RenderList(node, surface, onAction)
        NodeType.GRID -> RenderGrid(node, surface, onAction)
        NodeType.SPACER -> RenderSpacer(node)
        NodeType.DIVIDER -> RenderDivider(node)
        NodeType.TEXT_INPUT -> RenderTextInput(node, onAction)
        NodeType.TOGGLE -> RenderToggle(node, onAction)
        NodeType.PROGRESS -> RenderProgress(node)
        NodeType.CHART -> RenderChart(node)
        NodeType.NAVIGATION_CONTAINER -> RenderNavigationContainer(node, surface, onAction)
    }
}

@Composable
private fun RenderPage(node: UiNode, surface: UiSurface, onAction: OnActionDispatch) {
    val modifier = Modifier
        .fillMaxSize()
        .background(DesignTokens.parseColor(node.style.backgroundColor, DesignTokens.Colors.Background))
        .padding(node.style.paddingDp?.dp ?: DesignTokens.Spacing.md)

    Column(modifier = modifier) {
        node.children.forEach { child ->
            RenderUiNode(child, surface, onAction)
        }
    }
}

@Composable
private fun RenderColumn(node: UiNode, surface: UiSurface, onAction: OnActionDispatch) {
    var modifier = Modifier.fillMaxWidth()
    val paddingDp = node.style.paddingDp
    if (paddingDp != null) modifier = modifier.padding(paddingDp.dp)
    val bgColor = node.style.backgroundColor
    if (bgColor != null) {
        modifier = modifier.background(
            DesignTokens.parseColor(bgColor, Color.Transparent),
            RoundedCornerShape(node.style.cornerRadiusDp?.dp ?: 0.dp)
        )
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(node.style.marginDp?.dp ?: DesignTokens.Spacing.sm)
    ) {
        node.children.forEach { child ->
            RenderUiNode(child, surface, onAction)
        }
    }
}

@Composable
private fun RenderRow(node: UiNode, surface: UiSurface, onAction: OnActionDispatch) {
    var modifier = Modifier.fillMaxWidth()
    val paddingDp = node.style.paddingDp
    if (paddingDp != null) modifier = modifier.padding(paddingDp.dp)
    val bgColor = node.style.backgroundColor
    if (bgColor != null) {
        modifier = modifier.background(
            DesignTokens.parseColor(bgColor, Color.Transparent),
            RoundedCornerShape(node.style.cornerRadiusDp?.dp ?: 0.dp)
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(node.style.marginDp?.dp ?: DesignTokens.Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        node.children.forEach { child ->
            RenderUiNode(child, surface, onAction)
        }
    }
}

@Composable
private fun RenderStack(node: UiNode, surface: UiSurface, onAction: OnActionDispatch) {
    Box(modifier = Modifier.fillMaxWidth()) {
        node.children.forEach { child ->
            RenderUiNode(child, surface, onAction)
        }
    }
}

@Composable
private fun RenderText(node: UiNode, onAction: OnActionDispatch) {
    val text = node.props["text"] ?: ""
    val color = DesignTokens.parseColor(node.style.textColor, DesignTokens.Colors.TextPrimary)
    val fontSize = node.style.fontSizeSp?.sp ?: DesignTokens.Typography.bodyLarge
    val fontWeight = when (node.style.fontWeight?.lowercase()) {
        "bold" -> FontWeight.Bold
        "medium" -> FontWeight.Medium
        else -> FontWeight.Normal
    }

    var modifier = Modifier.padding(node.style.paddingDp?.dp ?: 0.dp)
    val clickAction = node.actions["onClick"]
    if (clickAction != null) {
        modifier = modifier.clickable { onAction(clickAction) }
    }

    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        modifier = modifier
    )
}

@Composable
private fun RenderButton(node: UiNode, onAction: OnActionDispatch) {
    val label = node.props["label"] ?: "Button"
    val clickAction = node.actions["onClick"]
    val bgColor = DesignTokens.parseColor(node.style.backgroundColor, DesignTokens.Colors.Primary)
    val textColor = DesignTokens.parseColor(node.style.textColor, DesignTokens.Colors.TextPrimary)
    val widthFraction = node.style.widthFraction

    Button(
        onClick = { clickAction?.let { onAction(it) } },
        shape = RoundedCornerShape(node.style.cornerRadiusDp?.dp ?: DesignTokens.CornerRadius.md),
        colors = ButtonDefaults.buttonColors(
            containerColor = bgColor,
            contentColor = textColor
        ),
        modifier = Modifier
            .then(if (widthFraction != null) Modifier.fillMaxWidth(widthFraction) else Modifier)
            .padding(node.style.marginDp?.dp ?: 0.dp)
    ) {
        Text(text = label, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun RenderCard(node: UiNode, surface: UiSurface, onAction: OnActionDispatch) {
    val bgColor = DesignTokens.parseColor(node.style.backgroundColor, DesignTokens.Colors.Surface)
    val cornerRadius = node.style.cornerRadiusDp?.dp ?: DesignTokens.CornerRadius.lg
    val elevation = node.style.elevationDp?.dp ?: 2.dp

    val clickAction = node.actions["onClick"]
    var modifier = Modifier
        .fillMaxWidth()
        .padding(node.style.marginDp?.dp ?: DesignTokens.Spacing.xs)

    if (clickAction != null) {
        modifier = modifier.clickable { onAction(clickAction) }
    }

    Card(
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(node.style.paddingDp?.dp ?: DesignTokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm)
        ) {
            node.children.forEach { child ->
                RenderUiNode(child, surface, onAction)
            }
        }
    }
}

@Composable
private fun RenderImage(node: UiNode) {
    val altText = node.props["alt"] ?: "Image"
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(node.style.heightDp?.dp ?: 160.dp)
            .clip(RoundedCornerShape(node.style.cornerRadiusDp?.dp ?: DesignTokens.CornerRadius.md))
            .background(DesignTokens.Colors.SurfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Text(text = altText, color = DesignTokens.Colors.TextMuted, fontSize = 12.sp)
    }
}

@Composable
private fun RenderList(node: UiNode, surface: UiSurface, onAction: OnActionDispatch) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(node.style.paddingDp?.dp ?: 0.dp),
        verticalArrangement = Arrangement.spacedBy(node.style.marginDp?.dp ?: DesignTokens.Spacing.sm)
    ) {
        items(node.children) { child ->
            RenderUiNode(child, surface, onAction)
        }
    }
}

@Composable
private fun RenderGrid(node: UiNode, surface: UiSurface, onAction: OnActionDispatch) {
    val columns = node.props["columns"]?.toIntOrNull() ?: 2
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier
            .fillMaxWidth()
            .height(node.style.heightDp?.dp ?: 300.dp)
            .padding(node.style.paddingDp?.dp ?: 0.dp),
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm)
    ) {
        items(node.children) { child ->
            RenderUiNode(child, surface, onAction)
        }
    }
}

@Composable
private fun RenderSpacer(node: UiNode) {
    val height = node.style.heightDp?.dp ?: DesignTokens.Spacing.md
    Spacer(modifier = Modifier.height(height))
}

@Composable
private fun RenderDivider(node: UiNode) {
    val color = DesignTokens.parseColor(node.style.textColor, DesignTokens.Colors.Border)
    HorizontalDivider(
        color = color,
        modifier = Modifier.padding(vertical = node.style.marginDp?.dp ?: DesignTokens.Spacing.sm)
    )
}

@Composable
private fun RenderTextInput(node: UiNode, onAction: OnActionDispatch) {
    val placeholder = node.props["placeholder"] ?: ""
    val initialValue = node.props["value"] ?: ""
    var textValue by remember { mutableStateOf(initialValue) }

    OutlinedTextField(
        value = textValue,
        onValueChange = {
            textValue = it
            val onChange = node.actions["onChange"]
            if (onChange != null) {
                onAction(onChange.copy(payload = onChange.payload + ("value" to it)))
            }
        },
        placeholder = { Text(placeholder, color = DesignTokens.Colors.TextMuted) },
        shape = RoundedCornerShape(node.style.cornerRadiusDp?.dp ?: DesignTokens.CornerRadius.md),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = DesignTokens.Colors.TextPrimary,
            unfocusedTextColor = DesignTokens.Colors.TextPrimary,
            focusedContainerColor = DesignTokens.Colors.Surface,
            unfocusedContainerColor = DesignTokens.Colors.Surface,
            focusedBorderColor = DesignTokens.Colors.Primary,
            unfocusedBorderColor = DesignTokens.Colors.Border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(node.style.marginDp?.dp ?: 0.dp)
    )
}

@Composable
private fun RenderToggle(node: UiNode, onAction: OnActionDispatch) {
    val label = node.props["label"] ?: ""
    val initialChecked = node.props["checked"]?.toBooleanStrictOrNull() ?: false
    var checked by remember { mutableStateOf(initialChecked) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(DesignTokens.Spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (label.isNotBlank()) {
            Text(label, color = DesignTokens.Colors.TextPrimary)
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                checked = it
                val onToggle = node.actions["onToggle"]
                if (onToggle != null) {
                    onAction(onToggle.copy(payload = onToggle.payload + ("checked" to it.toString())))
                }
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = DesignTokens.Colors.Primary,
                checkedTrackColor = DesignTokens.Colors.PrimaryVariant
            )
        )
    }
}

@Composable
private fun RenderProgress(node: UiNode) {
    val progress = node.props["progress"]?.toFloatOrNull() ?: 0f
    val trackColor = DesignTokens.Colors.SurfaceVariant
    val color = DesignTokens.parseColor(node.style.textColor, DesignTokens.Colors.Primary)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(node.style.marginDp?.dp ?: DesignTokens.Spacing.xs)
    ) {
        val label = node.props["label"]
        if (!label.isNullOrBlank()) {
            Text(label, color = DesignTokens.Colors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = color,
            trackColor = trackColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(node.style.heightDp?.dp ?: 8.dp)
                .clip(RoundedCornerShape(DesignTokens.CornerRadius.pill))
        )
    }
}

@Composable
private fun RenderChart(node: UiNode) {
    val title = node.props["title"] ?: "Chart"
    val dataStr = node.props["data"] ?: ""
    val values = dataStr.split(",").mapNotNull { it.trim().toFloatOrNull() }

    Card(
        shape = RoundedCornerShape(DesignTokens.CornerRadius.md),
        colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.Surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(DesignTokens.Spacing.sm)
    ) {
        Column(modifier = Modifier.padding(DesignTokens.Spacing.md)) {
            Text(title, color = DesignTokens.Colors.TextPrimary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.sm))
            // Simplified bar visualization
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
                if (values.isEmpty()) {
                    Text("No data points", color = DesignTokens.Colors.TextMuted, fontSize = 12.sp)
                } else {
                    values.forEach { v ->
                        val barHeight = (v / maxVal * 70).coerceAtLeast(4f)
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .height(barHeight.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(DesignTokens.Colors.Primary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderNavigationContainer(node: UiNode, surface: UiSurface, onAction: OnActionDispatch) {
    Column(modifier = Modifier.fillMaxSize()) {
        node.children.forEach { child ->
            RenderUiNode(child, surface, onAction)
        }
    }
}
