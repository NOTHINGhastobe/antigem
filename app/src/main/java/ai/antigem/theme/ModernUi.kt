package ai.antigem.theme

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Shared by the main chat, floating chat and settings. Persist names so adding options won't change a choice. */
internal object ModernUi {
    enum class Marker { MONO, COLOR, NAME, HIDDEN }

    private lateinit var prefs: SharedPreferences
    var effects by mutableStateOf(false)
        private set
    var marker by mutableStateOf(Marker.HIDDEN)
        private set
    var monochromeFilters by mutableStateOf(false)
        private set
    var compact by mutableStateOf(true)
        private set
    var artwork by mutableStateOf(true)
        private set
    var economical = false
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("anti_gem_sync_prefs", Context.MODE_PRIVATE)
        economical = Build.VERSION.SDK_INT < 29 || context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true
        // The old wallpaper blur is unrelated. Only migrate the chat surface choice once.
        effects = if (prefs.contains("chat_effects")) prefs.getBoolean("chat_effects", false)
        else {
            val initial = !economical && shadersAvailable() && prefs.getString("chat_material", "LIQUID") == "LIQUID"
            prefs.edit().putBoolean("chat_effects", initial).apply()
            initial
        }
        val savedMarker = prefs.getString("chat_agent_marker", null)
        marker = Marker.entries.firstOrNull { it.name == savedMarker } ?: Marker.HIDDEN
        monochromeFilters = prefs.getBoolean("chat_monochrome_filters", false)
        compact = prefs.getBoolean("chat_compact_agents", true)
        artwork = prefs.getBoolean("chat_welcome_art", true)
    }

    fun useEffects(value: Boolean) {
        effects = value
        prefs.edit().putBoolean("chat_effects", value).apply()
    }

    private fun shadersAvailable() = Build.VERSION.SDK_INT >= 33 &&
        top.yukonga.miuix.kmp.material.isRuntimeShaderSupported()

    fun effectsAvailable(view: android.view.View) = !view.isInEditMode && view.isHardwareAccelerated && shadersAvailable()

    fun chooseMarker(value: Marker) {
        marker = value
        prefs.edit().putString("chat_agent_marker", value.name).apply()
    }

    fun useMonochromeFilters(value: Boolean) {
        monochromeFilters = value
        prefs.edit().putBoolean("chat_monochrome_filters", value).apply()
    }

    fun useCompactPicker(value: Boolean) {
        compact = value
        prefs.edit().putBoolean("chat_compact_agents", value).apply()
    }

    fun showArtwork(value: Boolean) {
        artwork = value
        prefs.edit().putBoolean("chat_welcome_art", value).apply()
    }
}
