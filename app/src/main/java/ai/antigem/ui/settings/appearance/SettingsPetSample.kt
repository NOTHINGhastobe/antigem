package ai.antigem.ui.settings.appearance

import ai.antigem.i18n.L
import ai.antigem.ui.components.PetPreview
import ai.antigem.ui.components.PetPreviewController
import ai.antigem.ui.components.rememberPetPreviewController
import ai.antigem.ui.components.pet.PetKind
import ai.antigem.ui.components.pet.PetLook
import ai.antigem.ui.components.pet.pack.PackLook
import ai.antigem.ui.components.pet.pack.PetPacks
import ai.antigem.ui.settings.LocalSettingsReady
import ai.antigem.ui.settings.homeValue
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Warm the existing pack cache off the UI thread. Never display a fallback pet as the selected pack. */
@Composable
internal fun SettingsPetSample(
    kind: PetKind, look: PetLook, modifier: Modifier = Modifier, zoom: Float,
    interactive: Boolean = true, haptics: Boolean = true,
    packId: String?, packLook: PackLook, workAnim: Int, live: Boolean,
    attempt: Int = 0, onReady: (suspend (PetPreviewController) -> Unit)? = null
) {
    if (kind == PetKind.PACK) {
        val version = PetPacks.version.homeValue()
        val ready = LocalSettingsReady.current
        var loaded by remember(packId, version) { mutableStateOf<Boolean?>(null) }
        if (ready && loaded == null) LaunchedEffect(packId, version) {
            loaded = withContext(Dispatchers.IO) { packId != null && PetPacks.load(packId) != null }
        }
        if (loaded != true) {
            Text(if (loaded == false) L.pets.packs.missing else L.common.loading)
            return
        }
    }
    key(attempt) {
        val controller = rememberPetPreviewController()
        PetPreview(kind, look, modifier, zoom, controller, interactive = interactive, haptics = haptics,
            packId = packId, packLook = packLook, workAnim = workAnim, live = live)
        if (onReady != null) LaunchedEffect(controller) { onReady(controller) }
    }
}
