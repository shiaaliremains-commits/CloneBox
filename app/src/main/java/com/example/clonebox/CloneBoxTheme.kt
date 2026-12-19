package com.example.clonebox

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable

data class BoxColors(
    val bg: Int,
    val bgSecondary: Int,
    val surface: Int,
    val cardSurface: Int,
    val elevatedSurface: Int,
    val primaryAccent: Int,
    val primaryBright: Int,
    val primaryContainer: Int,
    val secondaryAccent: Int,
    val success: Int,
    val warning: Int,
    val error: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val outline: Int,
    val onAccent: Int,
    val isDark: Boolean
)

object CloneBoxTheme {
    fun get(ctx: Context): BoxColors {
        val p = ctx.getSharedPreferences("CloneBoxPrefs", Context.MODE_PRIVATE)
        val mode = p.getString("theme_mode", "dark") ?: "dark"
        val amoled = p.getBoolean("amoled_black", false)

        return if (mode == "light") {
            BoxColors(
                bg = Color.parseColor("#F6F7FC"),
                bgSecondary = Color.parseColor("#EEF0F8"),
                surface = Color.parseColor("#FFFFFF"),
                cardSurface = Color.parseColor("#FFFFFF"),
                elevatedSurface = Color.parseColor("#F0F2FA"),
                primaryAccent = Color.parseColor("#6254D9"),
                primaryBright = Color.parseColor("#7B6EF6"),
                primaryContainer = Color.parseColor("#E6E1FF"),
                secondaryAccent = Color.parseColor("#007D8C"),
                success = Color.parseColor("#16865C"),
                warning = Color.parseColor("#A96500"),
                error = Color.parseColor("#C83950"),
                textPrimary = Color.parseColor("#171A29"),
                textSecondary = Color.parseColor("#50586E"),
                textMuted = Color.parseColor("#8790A5"),
                outline = Color.parseColor("#D5D9E6"),
                onAccent = Color.WHITE,
                isDark = false
            )
        } else {
            BoxColors(
                bg = if (amoled) Color.BLACK else Color.parseColor("#0B0D14"),
                bgSecondary = if (amoled) Color.parseColor("#08090D") else Color.parseColor("#10131D"),
                surface = if (amoled) Color.parseColor("#11131A") else Color.parseColor("#151925"),
                cardSurface = if (amoled) Color.parseColor("#141722") else Color.parseColor("#191E2B"),
                elevatedSurface = if (amoled) Color.parseColor("#191D2B") else Color.parseColor("#1C2130"),
                primaryAccent = Color.parseColor("#8B7CFF"),
                primaryBright = Color.parseColor("#A99EFF"),
                primaryContainer = Color.parseColor("#302A62"),
                secondaryAccent = Color.parseColor("#64D8E8"),
                success = Color.parseColor("#55D6A0"),
                warning = Color.parseColor("#FFBF69"),
                error = Color.parseColor("#FF6B7A"),
                textPrimary = Color.parseColor("#F4F5FF"),
                textSecondary = Color.parseColor("#B1B7CA"),
                textMuted = Color.parseColor("#7F879E"),
                outline = Color.parseColor("#30374B"),
                onAccent = Color.parseColor("#071024"),
                isDark = true
            )
        }
    }

    fun makeCardBg(fill: Int, stroke: Int, radiusDp: Float, ctx: Context): GradientDrawable {
        val d = ctx.resources.displayMetrics.density
        return GradientDrawable().apply {
            setColor(fill)
            setStroke((1f * d).toInt(), stroke)
            cornerRadius = radiusDp * d
        }
    }
}
