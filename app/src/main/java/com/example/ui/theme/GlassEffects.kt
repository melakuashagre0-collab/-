package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object GlassEffects {

    // Crisp 3D Card Border with vibrant subtle contrast
    fun borderBrush(
        isDark: Boolean,
        accent: Color = Color(0xFF3B82F6),
        borderAlpha: Float = 0.55f
    ): Brush {
        return if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    accent.copy(alpha = 0.65f),
                    Color(0xFF334155),
                    Color(0xFF1E293B)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFE2E8F0),
                    accent.copy(alpha = 0.40f),
                    Color(0xFFF1F5F9)
                )
            )
        }
    }

    // Solid High-Performance 3D Surface Background (Zero glass transparency lag)
    fun surfaceBrush(
        isDark: Boolean,
        accent: Color = Color(0xFF3B82F6),
        transparency: Float = 1.0f
    ): Brush {
        return if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF1E293B),
                    Color(0xFF0F172A)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFF8FAFC)
                )
            )
        }
    }

    // 3D Elevated Solid Card Container Modifier (Pure 3D depth, no blur/glass overhead)
    fun glassModifier(
        shape: RoundedCornerShape = RoundedCornerShape(18.dp),
        isDark: Boolean,
        accent: Color = Color(0xFF3B82F6),
        elevation: Dp = 4.dp,
        borderWidth: Dp = 1.dp
    ): Modifier {
        return Modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (isDark) accent.copy(alpha = 0.25f) else Color(0xFF0F172A).copy(alpha = 0.12f),
                spotColor = if (isDark) accent.copy(alpha = 0.35f) else accent.copy(alpha = 0.20f)
            )
            .clip(shape)
            .background(surfaceBrush(isDark = isDark, accent = accent))
            .border(borderWidth, borderBrush(isDark = isDark, accent = accent), shape)
    }
}
