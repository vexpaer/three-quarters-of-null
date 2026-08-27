package nullengine.runtime.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object DesignTokens {
    object Colors {
        val Background = Color(0xFF0F1117)
        val Surface = Color(0xFF1A1D27)
        val SurfaceVariant = Color(0xFF242838)
        val Primary = Color(0xFF6C70EB)
        val PrimaryVariant = Color(0xFF8F94FB)
        val Secondary = Color(0xFF00D2BA)
        val TextPrimary = Color(0xFFF0F2F8)
        val TextSecondary = Color(0xFFA0A6B8)
        val TextMuted = Color(0xFF687088)
        val Border = Color(0xFF2E3348)
        val Error = Color(0xFFFF5252)
        val Success = Color(0xFF4CAF50)
        val Warning = Color(0xFFFFB300)
    }

    object Spacing {
        val xxs: Dp = 2.dp
        val xs: Dp = 4.dp
        val sm: Dp = 8.dp
        val md: Dp = 16.dp
        val lg: Dp = 24.dp
        val xl: Dp = 32.dp
        val xxl: Dp = 48.dp
    }

    object CornerRadius {
        val sm: Dp = 8.dp
        val md: Dp = 12.dp
        val lg: Dp = 16.dp
        val xl: Dp = 24.dp
        val pill: Dp = 100.dp
    }

    object Typography {
        val titleLarge: TextUnit = 24.sp
        val titleMedium: TextUnit = 20.sp
        val titleSmall: TextUnit = 16.sp
        val bodyLarge: TextUnit = 16.sp
        val bodyMedium: TextUnit = 14.sp
        val bodySmall: TextUnit = 12.sp
        val caption: TextUnit = 10.sp
    }

    fun parseColor(hex: String?, defaultColor: Color): Color {
        if (hex.isNullOrBlank()) return defaultColor
        return try {
            val cleanHex = hex.removePrefix("#")
            when (cleanHex.length) {
                6 -> Color(android.graphics.Color.parseColor("#$cleanHex"))
                8 -> Color(android.graphics.Color.parseColor("#$cleanHex"))
                else -> defaultColor
            }
        } catch (_: Exception) {
            defaultColor
        }
    }
}
