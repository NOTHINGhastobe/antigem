package ai.antigem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.junit.Assert.assertEquals
import org.junit.Test
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

class EtaAppearanceTest {
    @Test fun legacyIdsAndMalformedChoicesUseClassicDefaults() {
        val old = mapOf("light_id" to "missing", "dark_id" to "custom_1", "eta_palette" to "unknown",
            "eta_accent" to 42, "chat_wallpaper_blur" to true)
        assertEquals(EtaAppearance(), EtaAppearance.read(old))
    }

    @Test fun hiddenChoicesSurviveRestore() {
        val saved = mapOf("eta_version" to 1, "eta_monet" to false, "eta_palette" to "fruit_salad",
            "eta_accent" to "teal", "eta_black" to true)
        val expected = EtaAppearance(false, Palette.FRUIT_SALAD, Accent.TEAL, true)
        repeat(2) { assertEquals(expected, EtaAppearance.read(saved)) }
    }

    @Test fun classicChatDoesNotChangeTheBaseScheme() {
        val classic = EtaAppearance(pureBlack = true)
        val base = darkColorScheme()
        val night = base.homeChat(classic, true)
        assertEquals(Color.Black, base.surface)
        assertEquals(Color(0xFF141414), night.surface)
        assertEquals(night.surface, night.background)
        assertEquals(Color(0xFF1C1C1C), night.surfaceVariant)
        assertEquals(Color(0xFF242424), night.surfaceContainer)
        assertEquals(Color(0xFF292929), night.surfaceContainerHigh)
        assertEquals(Color(0xFFF2F2F2).copy(alpha = .65f), night.onSurfaceVariantSummary)
        val day = lightColorScheme().homeChat(classic, false)
        assertEquals(Color(0xFFF7F7F7), day.surface)
        assertEquals(Color.White, day.background)
        assertEquals(Color(0xFFF3F3F3), day.surfaceVariant)
        assertEquals(0xFFF0F0F0L, day.asAppTheme(false, "Eta").colors["user_bubble"])
    }

    @Test fun monetInterpolatesOnlyTheDarkPane() {
        val monet = EtaAppearance(monet = true)
        val dark = darkColorScheme(surface = Color(0xFF181920))
        val normal = dark.homeChat(monet, true)
        assertEquals(dark.surface, normal.surface)
        assertEquals(lerp(dark.surface, dark.surfaceContainer, .5f), normal.surfaceVariant)
        val black = monet.copy(pureBlack = true)
        val oled = dark.homeChat(black, true)
        assertEquals(Color.Black, oled.surface)
        assertEquals(Color.Black, oled.background)
        assertEquals(lerp(Color.Black, dark.surfaceContainer, .75f), oled.surfaceVariant)
        val day = lightColorScheme().homeChat(black, false)
        assertEquals(day.surfaceContainer, day.surfaceVariant)
        assertEquals(Color.White, day.background)
    }
}
