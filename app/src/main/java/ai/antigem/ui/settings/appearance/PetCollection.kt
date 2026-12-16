package ai.antigem.ui.settings.appearance

import ai.antigem.i18n.L
import ai.antigem.ui.components.LocalTalkBackOn
import ai.antigem.ui.components.PetPreview
import ai.antigem.ui.components.a11yMinTouchTarget
import ai.antigem.ui.components.pet.PetKind
import ai.antigem.ui.components.pet.PetLook
import ai.antigem.ui.components.pet.PetSettings
import ai.antigem.ui.components.pet.pack.PetPacks
import ai.antigem.ui.settings.*
import ai.antigem.ui.settings.components.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun PetCollection(s: PetSettings, update: PetUpdate, edit: (String) -> Unit, open: (SettingsSection) -> Unit) {
    val packs = PetPacks.packs.homeValue()
    val c = MaterialTheme.colorScheme
    val groups = remember(packs) { packs.chunked(2) }
    SettingsList(spacing = 10.dp) {
        item("add") {
            SettingsRowGroup(listOf(
                SettingsRowItem(Icons.Outlined.Add, c.primary, SettingsSection.PET_ADD.title) { open(SettingsSection.PET_ADD) },
                SettingsRowItem(Icons.Outlined.Store, c.primary, SettingsSection.PET_STORE.title) { open(SettingsSection.PET_STORE) }
            ), c.surfaceContainer)
        }
        item("built-ins") { Text(L.pets.settings.chooseSub, style = MaterialTheme.typography.bodySmall) }
        itemsIndexed(PetKind.drawn.chunked(2), key = { _, pair -> "pets:" + pair.first().id }) { _, pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { k ->
                    PetCard(k, s.look(k), s.kind == k, c.surfaceContainer,
                        { update { it.copy(kind = k) } }, { edit(k.id) }, Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item("pictures") { SettingsGroupLabel(L.pets.packs.title) }
        if (packs.isEmpty()) item("empty") { Text(L.pets.settings.noPacks) }
        itemsIndexed(groups, key = { _, pair -> "packs:" + pair.first().id }) { _, pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { info ->
                    PackCard(info, s.packLook(info.id).nickname.trim().ifEmpty { info.name },
                        s.usesPack && s.packId == info.id, c.surfaceContainer,
                        { update { it.withPack(info.id) } }, { edit("pack:" + info.id) }, Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** One pet in the gallery: live preview, name, what it is, Use / In use, and a gear for its own page. */
@Composable
private fun PetCard(
    kind: PetKind,
    look: PetLook,
    selected: Boolean,
    cardColor: Color,
    onUse: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(SettingsCorner)
    // only the cards on screen move: one scrolled out of view holds its pose and costs nothing
    var visible by remember { mutableStateOf(false) }
    Column(
        modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.1f) else cardColor)
            .border(if (selected) BorderStroke(1.5.dp, accent) else BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)), shape)
            .onGloballyPositioned { c ->
                val b = c.boundsInWindow()
                val v = b.height > 1f && b.width > 1f
                if (v != visible) visible = v
            }
            .padding(bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth().height(110.dp)) {
            PetPreview(kind, look, zoom = 1.05f, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 0.dp), live = visible && LocalSettingsReady.current)
            IconButton(onClick = onEdit, modifier = Modifier.a11yMinTouchTarget(LocalTalkBackOn.current).align(Alignment.TopEnd).size(48.dp)) {
                Icon(Icons.Outlined.Settings, contentDescription = L.pets.settings.customizeName(look.name(kind)), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
            }
            if (selected) {
                Icon(
                    Icons.Filled.CheckCircle, contentDescription = L.pets.settings.inUse, tint = accent,
                    modifier = Modifier.align(Alignment.TopStart).padding(9.dp).size(18.dp)
                )
            }
        }
        Text(look.name(kind), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(kind.tag, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        if (selected) {
            Text(
                L.pets.settings.inUse, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = accent,
                modifier = Modifier.heightIn(min = 48.dp).padding(top = 7.dp)
            )
        } else {
            OutlinedButton(onClick = onUse, modifier = Modifier.a11yMinTouchTarget(LocalTalkBackOn.current).heightIn(min = 48.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp)) {
                Text(L.pets.settings.use, fontSize = 12.5.sp)
            }
        }
    }
}

/** A pack's thumbnail (its first idle picture), decoded off the main thread. */
@Composable
internal fun PackThumb(info: ai.antigem.ui.components.pet.pack.PackInfo, modifier: Modifier) {
    var visible by remember(info.id) { mutableStateOf(false) }
    Box(modifier.onGloballyPositioned { visible = !it.boundsInWindow().isEmpty }, contentAlignment = Alignment.Center) {
        if (visible && LocalSettingsPresented.current) {
            val img by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, info.thumb, info.importedAt) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    info.thumb?.let { file -> runCatching { android.graphics.BitmapFactory.decodeFile(file.path)?.asImageBitmap() }.getOrNull() }
                }
            }
            val bmp = img
            if (bmp != null) androidx.compose.foundation.Image(bmp, null, Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                filterQuality = if (info.pixelArt) androidx.compose.ui.graphics.FilterQuality.None else androidx.compose.ui.graphics.FilterQuality.Low)
            else Text("🐾", fontSize = 34.sp)
        }
    }
}

@Composable
private fun PackCard(
    info: ai.antigem.ui.components.pet.pack.PackInfo,
    name: String,
    selected: Boolean,
    cardColor: Color,
    onUse: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(SettingsCorner)
    Column(
        modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.1f) else cardColor)
            .border(if (selected) BorderStroke(1.5.dp, accent) else BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)), shape)
            .clickable(onClick = onEdit)
            .padding(bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth().height(110.dp)) {
            PackThumb(info, Modifier.align(Alignment.Center).size(84.dp))
            IconButton(onClick = onEdit, modifier = Modifier.a11yMinTouchTarget(LocalTalkBackOn.current).align(Alignment.TopEnd).size(48.dp)) {
                Icon(Icons.Outlined.Settings, contentDescription = L.pets.settings.customizeName(name), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
            }
            if (selected) {
                Icon(
                    Icons.Filled.CheckCircle, contentDescription = L.pets.settings.inUse, tint = accent,
                    modifier = Modifier.align(Alignment.TopStart).padding(9.dp).size(18.dp)
                )
            }
        }
        Text(name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 8.dp))
        Text(
            info.author.takeIf { it.isNotBlank() }?.let { L.pets.packs.by(it) } ?: L.pets.packs.kindTag,
            fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Spacer(Modifier.height(8.dp))
        if (selected) {
            Text(
                L.pets.settings.inUse, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = accent,
                modifier = Modifier.heightIn(min = 48.dp).padding(top = 7.dp)
            )
        } else {
            OutlinedButton(onClick = onUse, modifier = Modifier.a11yMinTouchTarget(LocalTalkBackOn.current).heightIn(min = 48.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp)) {
                Text(L.pets.settings.use, fontSize = 12.5.sp)
            }
        }
    }
}
