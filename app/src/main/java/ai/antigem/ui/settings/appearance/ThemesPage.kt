package ai.antigem.ui.settings.appearance

import ai.antigem.i18n.L
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.ThemeGallery
import ai.antigem.ui.settings.components.*
import ai.antigem.ui.settings.search.SearchableSetting
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
internal fun ThemesPage(mode: String, select: (String) -> Unit) {
    SettingsList(spacing = SettingsGap) {
        item("mode", contentType = "choice") {
            SettingsCardRow {
                SearchableSetting(SettingsSection.THEMES, L.settings.dialog.colorTheme,
                    keywords = "dark light night mode system", jarvis = "theme_mode") {
                    SettingsChoice(L.settings.dialog.colorTheme, mode.uppercase(), listOf(
                        "SYSTEM" to L.settings.dialog.autoSystem,
                        "LIGHT" to L.settings.dialog.light,
                        "DARK" to L.settings.dialog.dark
                    ), select)
                }
            }
        }
        item("palette", contentType = "palette") {
            ThemeGallery(MaterialTheme.colorScheme.surfaceContainer)
        }
    }
}
