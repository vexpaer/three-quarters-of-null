package nullengine.feature.extensions.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import nullengine.core.model.pkg.ExtensionCategory
import nullengine.core.model.pkg.PackageDefinition
import nullengine.runtime.pkg.PackageManager
import nullengine.runtime.ui.theme.DesignTokens

@Composable
fun ExtensionsScreen(
    packageManager: PackageManager,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var packages by remember { mutableStateOf(packageManager.listInstalledPackages()) }
    var selectedCategory by remember { mutableStateOf<ExtensionCategory?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignTokens.Colors.Background)
            .padding(DesignTokens.Spacing.md)
    ) {
        Text(
            text = "Extensions",
            color = DesignTokens.Colors.TextPrimary,
            fontSize = DesignTokens.Typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = DesignTokens.Spacing.sm)
        )

        // Category filter chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = DesignTokens.Spacing.md)
        ) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DesignTokens.Colors.Primary,
                        selectedLabelColor = DesignTokens.Colors.TextPrimary
                    )
                )
            }
            items(ExtensionCategory.entries.toTypedArray()) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text(cat.name.replace("_", " ")) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DesignTokens.Colors.Primary,
                        selectedLabelColor = DesignTokens.Colors.TextPrimary
                    )
                )
            }
        }

        val filteredPackages = if (selectedCategory != null) {
            packages.filter { it.manifest.category == selectedCategory }
        } else {
            packages
        }

        if (filteredPackages.isEmpty()) {
            Text(
                text = "No packages installed in this category.",
                color = DesignTokens.Colors.TextMuted,
                fontSize = DesignTokens.Typography.bodyMedium,
                modifier = Modifier.padding(top = DesignTokens.Spacing.md)
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(filteredPackages) { pkg ->
                    PackageCard(
                        pkg = pkg,
                        onToggle = { enabled ->
                            scope.launch {
                                packageManager.setPackageEnabled(pkg.manifest.id, enabled)
                                packages = packageManager.listInstalledPackages()
                            }
                        },
                        onUninstall = {
                            scope.launch {
                                packageManager.uninstallPackage(pkg.manifest.id, purgeData = false)
                                packages = packageManager.listInstalledPackages()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PackageCard(
    pkg: PackageDefinition,
    onToggle: (Boolean) -> Unit,
    onUninstall: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(DesignTokens.CornerRadius.md),
        colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.Surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(DesignTokens.Spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pkg.manifest.name,
                        color = DesignTokens.Colors.TextPrimary,
                        fontSize = DesignTokens.Typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "v${pkg.manifest.version} • ${pkg.manifest.category.name}",
                        color = DesignTokens.Colors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = pkg.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = DesignTokens.Colors.Primary,
                        checkedTrackColor = DesignTokens.Colors.PrimaryVariant
                    )
                )
            }

            if (pkg.manifest.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.xs))
                Text(
                    text = pkg.manifest.description,
                    color = DesignTokens.Colors.TextMuted,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.sm))

            Button(
                onClick = onUninstall,
                colors = ButtonDefaults.buttonColors(containerColor = DesignTokens.Colors.Error.copy(alpha = 0.2f)),
                modifier = Modifier.height(32.dp)
            ) {
                Text("Uninstall", color = DesignTokens.Colors.Error, fontSize = 11.sp)
            }
        }
    }
}
