package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Dark Theme Palette
val DarkBackground = Color(0xFF0B0E14)
val DarkCard = Color(0xFF151B26)
val DarkPrimaryAccent = Color(0xFF2563EB)
val DarkSecondaryAccent = Color(0xFF38BDF8)
val DarkPrimaryText = Color(0xFFF8FAFC)
val DarkMutedText = Color(0xFF94A3B8)
val DarkBorder = Color(0xFF1E293B)

// White Theme Palette
val LightBackground = Color(0xFFF8FAFC)
val LightCard = Color(0xFFFFFFFF)
val LightPrimaryAccent = Color(0xFF2563EB)
val LightSecondaryAccent = Color(0xFF0284C7)
val LightPrimaryText = Color(0xFF0F172A)
val LightMutedText = Color(0xFF64748B)
val LightBorder = Color(0xFFE2E8F0)

// Semantic status colors
val InkoraDanger = Color(0xFFEF4444)
val InkoraSuccess = Color(0xFF10B981)
val InkoraWarning = Color(0xFFF59E0B)

// Note Tint Options (key -> Pair(LightTint, DarkTint))
enum class NoteColorOption(
  val key: String,
  val label: String,
  val lightColor: Color,
  val darkColor: Color,
) {
  DEFAULT("DEFAULT", "Default", Color(0xFFFFFFFF), Color(0xFF151B26)),
  COBALT("COBALT", "Cobalt", Color(0xFFEFF6FF), Color(0xFF13203B)),
  SKY("SKY", "Sky", Color(0xFFF0F9FF), Color(0xFF10263A)),
  MINT("MINT", "Mint", Color(0xFFECFDF5), Color(0xFF102824)),
  AMBER("AMBER", "Amber", Color(0xFFFFFBEB), Color(0xFF292114)),
  ROSE("ROSE", "Rose", Color(0xFFFFF1F2), Color(0xFF2B1720)),
  SLATE("SLATE", "Slate", Color(0xFFF1F5F9), Color(0xFF1A2230));

  fun resolve(isDark: Boolean): Color = if (isDark) darkColor else lightColor

  companion object {
    fun fromKey(key: String?): NoteColorOption =
      entries.firstOrNull { it.key == key } ?: DEFAULT
  }
}

object DetectiveColorPresets {
  val threadPresets =
    listOf(
      "#2563EB" to "Electric Blue",
      "#38BDF8" to "Cyan",
      "#FFFFFF" to "White",
      "#0284C7" to "Deep Sky",
      "#10B981" to "Emerald",
      "#F59E0B" to "Amber",
      "#EF4444" to "Crimson",
      "#A855F7" to "Violet",
      "#94A3B8" to "Slate",
    )

  val pinPresets =
    listOf(
      "#2563EB" to "Blue",
      "#38BDF8" to "Cyan",
      "#F8FAFC" to "White",
      "#F59E0B" to "Amber",
      "#EF4444" to "Red",
      "#10B981" to "Green",
    )

  fun parseHex(hex: String, fallback: Color = DarkPrimaryAccent): Color {
    return try {
      val cleaned = hex.trim().removePrefix("#")
      val value = cleaned.toLong(16)
      when (cleaned.length) {
        6 -> Color(0xFF000000L or value)
        8 -> Color(value)
        else -> fallback
      }
    } catch (_: Exception) {
      fallback
    }
  }
}
