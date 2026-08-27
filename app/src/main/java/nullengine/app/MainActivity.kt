package nullengine.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import nullengine.core.model.ui.UiNode
import nullengine.core.model.ui.UiSurface
import nullengine.feature.ai.ui.AiScreen
import nullengine.feature.automations.ui.AutomationsScreen
import nullengine.feature.control.ui.ControlCenterScreen
import nullengine.feature.extensions.ui.ExtensionsScreen
import nullengine.runtime.ui.recovery.ImmutableRecoveryScreen
import nullengine.runtime.ui.renderer.RenderUiNode
import nullengine.runtime.ui.theme.DesignTokens

enum class SystemArea(val title: String, val icon: ImageVector) {
    AI("AI", Icons.Default.AutoAwesome),
    AUTOMATIONS("Automations", Icons.Default.PlayArrow),
    EXTENSIONS("Extensions", Icons.Default.Extension),
    CONTROL("Control", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as NullApplication

        setContent {
            MainAppShell(app)
        }
    }
}

@Composable
fun MainAppShell(app: NullApplication) {
    var currentArea by remember { mutableStateOf(SystemArea.AI) }
    var selectedPackagePageKey by remember { mutableStateOf<String?>(null) }
    var showRecoveryModal by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val state by app.kernel.stateStore.state.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = DesignTokens.Colors.Surface
                ) {
                    SystemArea.entries.forEach { area ->
                        NavigationBarItem(
                            selected = (selectedPackagePageKey == null && currentArea == area),
                            onClick = {
                                selectedPackagePageKey = null
                                currentArea = area
                            },
                            icon = { Icon(area.icon, contentDescription = area.title) },
                            label = { Text(area.title) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DesignTokens.Colors.Primary,
                                selectedTextColor = DesignTokens.Colors.Primary,
                                unselectedIconColor = DesignTokens.Colors.TextMuted,
                                unselectedTextColor = DesignTokens.Colors.TextMuted,
                                indicatorColor = DesignTokens.Colors.SurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(DesignTokens.Colors.Background)
            ) {
                // If viewing a dynamic package page:
                val activePage = selectedPackagePageKey?.let { state.activePages[it] }
                if (activePage != null && selectedPackagePageKey != null) {
                    DynamicPageHost(
                        pageKey = selectedPackagePageKey!!,
                        rootNode = activePage,
                        onBack = { selectedPackagePageKey = null },
                        onAction = { action ->
                            scope.launch {
                                app.actionDispatcher.dispatch(action)
                            }
                        }
                    )
                } else {
                    when (currentArea) {
                        SystemArea.AI -> AiScreen(app.aiOrchestrator)
                        SystemArea.AUTOMATIONS -> AutomationsScreen(app.workflowEngine)
                        SystemArea.EXTENSIONS -> Column(modifier = Modifier.fillMaxSize()) {
                            // Render active installed package page links
                            if (state.activePages.isNotEmpty()) {
                                Card(
                                    shape = RoundedCornerShape(DesignTokens.CornerRadius.md),
                                    colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.SurfaceVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(DesignTokens.Spacing.md)
                                ) {
                                    Column(modifier = Modifier.padding(DesignTokens.Spacing.sm)) {
                                        Text(
                                            text = "Active Dynamic Pages",
                                            color = DesignTokens.Colors.TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Spacer(modifier = Modifier.height(DesignTokens.Spacing.xs))
                                        state.activePages.keys.forEach { pageKey ->
                                            Text(
                                                text = "▶ Open Page: $pageKey",
                                                color = DesignTokens.Colors.Primary,
                                                fontSize = 12.sp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { selectedPackagePageKey = pageKey }
                                                    .padding(vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            ExtensionsScreen(app.packageManager)
                        }
                        SystemArea.CONTROL -> ControlCenterScreen(
                            kernel = app.kernel,
                            permissionEngine = app.permissionEngine,
                            mutationEngine = app.mutationEngine,
                            onOpenRecovery = { showRecoveryModal = true }
                        )
                    }
                }
            }
        }

        // Immutable Recovery UI Modal outside the main shell
        if (showRecoveryModal) {
            ImmutableRecoveryScreen(
                isSafeMode = state.isSafeMode,
                onToggleSafeMode = {
                    scope.launch {
                        if (state.isSafeMode) app.kernel.recovery.exitSafeMode()
                        else app.kernel.recovery.enterSafeMode()
                    }
                },
                onResetShell = {
                    scope.launch {
                        app.kernel.recovery.resetShellToDefaults()
                        selectedPackagePageKey = null
                        showRecoveryModal = false
                    }
                },
                onUndoLastMutation = {
                    scope.launch {
                        val last = state.mutationHistory.lastOrNull { it.status == nullengine.core.model.mutation.ChangeSetStatus.APPLIED }
                        if (last != null) {
                            app.mutationEngine.undo(last.id)
                        }
                    }
                },
                onDismiss = { showRecoveryModal = false }
            )
        }
    }
}

@Composable
fun DynamicPageHost(
    pageKey: String,
    rootNode: UiNode,
    onBack: () -> Unit,
    onAction: (nullengine.core.model.ui.ActionContract) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DesignTokens.Colors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DesignTokens.Colors.Surface)
                .padding(DesignTokens.Spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = DesignTokens.Colors.TextPrimary
                )
            }
            Text(
                text = pageKey,
                color = DesignTokens.Colors.TextPrimary,
                fontSize = DesignTokens.Typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            RenderUiNode(
                node = rootNode,
                surface = UiSurface.PAGE,
                onAction = onAction
            )
        }
    }
}
