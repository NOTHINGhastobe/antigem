package ai.antigem.ui.settings.appearance

import ai.antigem.i18n.L
import ai.antigem.ui.components.PetPreview
import ai.antigem.ui.components.PetPreviewController
import ai.antigem.ui.components.pet.PetKind
import ai.antigem.ui.components.pet.PetSettings
import ai.antigem.ui.components.pet.pack.PackInfo
import ai.antigem.ui.components.pet.pack.PackLook
import ai.antigem.ui.components.pet.pack.PetPacks
import ai.antigem.ui.components.rememberFilePickerLauncher
import ai.antigem.ui.settings.*
import ai.antigem.ui.settings.components.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** All reactions share a single simulation. A fresh action supersedes a previous work or mood demo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PetStage(s: PetSettings, kind: PetKind, name: String, info: PackInfo? = null, use: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val look = s.look(kind)
    val selected = s.kind == kind && (info == null || s.packId == info.id)
    var demo by remember { mutableStateOf<(PetPreviewController.() -> Unit)?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var thinking by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    val stage = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    val active = LocalSettingsReady.current
    val inset = LocalSearchInset.current
    var stageHeight by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxWidth().height(222.dp).clip(RoundedCornerShape(22.dp))
        .bringIntoViewRequester(stage).onGloballyPositioned {
            visible = !it.boundsInWindow().isEmpty
            stageHeight = it.size.height
        }
        .background(Brush.verticalGradient(listOf(accent.copy(alpha = .16f), accent.copy(alpha = .03f)))),
        contentAlignment = Alignment.BottomCenter) {
        SettingsPetSample(kind, look, zoom = 1.95f, packId = info?.id,
            packLook = info?.let { s.packLook(it.id) } ?: PackLook(), workAnim = s.workAnim,
            haptics = s.haptics, live = visible && active, attempt = attempt) { controller ->
            demo?.let { play ->
                stage.bringIntoView(androidx.compose.ui.geometry.Rect(0f, -inset(), 1f, stageHeight.toFloat()))
                play(controller)
                demo = null
            }
        }
    }
    if (selected) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CheckCircle, null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(L.pets.settings.isYourPet(name), color = accent)
        }
    } else Button(use, Modifier.fillMaxWidth()) { Text(L.pets.settings.useName(name)) }

    @Composable
    fun action(emoji: String, label: String, play: PetPreviewController.() -> Unit) {
        TryChip(emoji, label) {
            thinking = false
            demo = play
            attempt++
        }
    }
    SettingsGroupLabel(L.pets.settings.tryIt)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        action("👋", L.pets.settings.tryHi) { wave() }
        action("💬", L.common.name) { sayName() }
        if (info == null) {
            action("👆", L.pets.settings.tryTap) { tap() }
            action(kind.specialEmoji, kind.specialLabel(look)) { special() }
            action("🌀", L.pets.settings.trySpin) { spin() }
        } else {
            action("👈", L.pets.packs.tapLeft) { tapSide(-1) }
            action("👉", L.pets.packs.tapRight) { tapSide(1) }
            action("🤭", L.pets.packs.tickle) { spin() }
            action("✨", info.specialName.ifEmpty { L.pets.packs.special }) { special() }
        }
        action(info?.treat ?: kind.treatEmoji, L.pets.common.treat) { treat() }
        TryChip("🤔", if (thinking) L.pets.settings.tryStopThinking else L.pets.settings.tryThink, thinking) {
            thinking = !thinking
            demo = { if (thinking) toggleThinking() else celebrate() }
            attempt++
        }
        action("🎉", L.common.done) { celebrate() }
        action("💃", L.components.floatingMascot.dance) { dance() }
        action("😴", L.components.floatingMascot.nap) { nap() }
        action("💫", L.pets.settings.tryDizzy) { dizzy() }
        action("😤", L.pets.settings.tryAngry) { angry() }
    }
    if (info != null) {
        SettingsGroupLabel(L.pets.packs.tryStates)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ai.antigem.ui.components.pet.pack.PackStates.ALL.forEach { st ->
                action(if (st in info.states) "" else "↩", stateName(st)) { play(st, 6000L) }
            }
        }
    }
}

@Composable
private fun PetName(nick: String, default: String, change: (String) -> Unit) {
    OutlinedTextField(nick, { change(it.take(24)) }, Modifier.fillMaxWidth().padding(top = 12.dp),
        label = { Text(L.common.name) }, singleLine = true, placeholder = { Text(default) },
        supportingText = { Text(L.pets.settings.nicknameHint(default)) })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PetEditScreen(kind: PetKind, s: PetSettings, update: PetUpdate) {
    val look = s.look(kind)
    val accent = MaterialTheme.colorScheme.primary
    val cardColor = MaterialTheme.colorScheme.surfaceContainer
    var nick by rememberSaveable(kind) { mutableStateOf(look.nickname) }
    Column(Modifier.fillMaxSize().settingsScroll(rememberScrollState()).padding(12.dp)) {
        PetStage(s, kind, look.name(kind)) { update { it.copy(kind = kind) } }
        Text(kind.about, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodyMedium)
        PetName(nick, kind.displayName) { value ->
            nick = value
            update { it.withLook(kind, it.look(kind).copy(nickname = value)) }
        }
        // ----- colors -----
        SectionTitle(L.pets.settings.colors)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kind.lookNames.forEachIndexed { i, label ->
                val sel = look.palette == i
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) accent.copy(alpha = 0.12f) else cardColor)
                        .border(if (sel) BorderStroke(1.5.dp, accent) else BorderStroke(1.dp, Color.Transparent), RoundedCornerShape(14.dp))
                        .selectable(sel, role = Role.RadioButton) { update { it.withLook(kind, it.look(kind).copy(palette = i)) } }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PetPreview(kind, look.copy(palette = i), zoom = 0.62f, interactive = false, showBubble = false, haptics = false, live = false)
                    Text(label, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }

        // ----- its extra option -----
        val optionLabel = kind.optionLabel
        if (optionLabel != null) {
            SectionTitle(optionLabel)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                kind.optionValues.forEachIndexed { i, v ->
                    FilterChip(
                        selected = look.option(kind) == i,
                        onClick = { update { it.withLook(kind, it.look(kind).copy(option = i)) } },
                        label = { Text(v) }
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        TextButton(
            onClick = {
                nick = ""
                update { it.copy(looks = it.looks - kind) }
            },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) { Text(L.pets.settings.resetLook) }
        Spacer(Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PackEditScreen(packId: String, s: PetSettings, update: PetUpdate, onGone: () -> Unit, store: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val packs by PetPacks.packs.collectAsState()
    val info = packs.firstOrNull { it.id == packId }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = MaterialTheme.colorScheme.surfaceContainer
    val accent = MaterialTheme.colorScheme.primary
    if (info == null) {
        SettingsList { item { Text(L.pets.packs.missing, color = muted) } }
        return
    }
    val look = s.packLook(packId)
    val name = look.nickname.trim().ifEmpty { info.name }
    var confirmDelete by remember { mutableStateOf(false) }
    var exported by remember { mutableStateOf<String?>(null) }
    val setLook: ((PackLook) -> PackLook) -> Unit = { change ->
        update { it.withPackLook(packId, change(it.packLook(packId))) }
    }
    val saver = rememberFilePickerLauncher(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberFilePickerLauncher
        scope.launch {
            exported = runCatching {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val out = context.contentResolver.openOutputStream(uri) ?: error(L.pets.packs.exportFailed)
                    out.use { PetPacks.exportZip(packId, it) }
                }
                L.pets.packs.exportDone
            }.getOrElse { L.pets.packs.exportFailed }
        }
    }

    var nick by rememberSaveable(packId) { mutableStateOf(look.nickname) }
    Column(Modifier.fillMaxSize().settingsScroll(rememberScrollState()).padding(12.dp)) {
        PetStage(s, PetKind.PACK, name, info) { update { it.withPack(packId) } }
        PetName(nick, info.name) { value ->
            nick = value
            setLook { it.copy(nickname = value) }
        }
        // ----- what it is -----
        Spacer(Modifier.height(16.dp))
        Surface(shape = RoundedCornerShape(SettingsCorner), color = cardColor, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text(info.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                val who = listOfNotNull(info.author.takeIf { it.isNotBlank() }?.let { L.pets.packs.by(it) }, info.license.takeIf { it.isNotBlank() }).joinToString(" · ")
                if (who.isNotEmpty()) Text(who, fontSize = 12.5.sp, color = muted)
                if (info.about.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(info.about, fontSize = 13.sp, lineHeight = 18.sp)
                }
                Spacer(Modifier.height(6.dp))
                Text(L.pets.packs.statsLine(info.animations, info.frames, "%.1f".format(info.bakedBytes / 1048576.0)), fontSize = 12.5.sp, color = muted)
                Text(L.pets.packs.statsLine2(info.cells, if (info.pixelArt) L.pets.packs.pixelArt else L.pets.packs.smoothArt), fontSize = 12.5.sp, color = muted)
                if (info.storeSource.isNotBlank()) Text(info.storeSource, style = MaterialTheme.typography.bodySmall)
                if (info.source.startsWith("https://")) {
                    TextButton(onClick = {
                        runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(info.source)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text(L.pets.packs.source, fontSize = 12.5.sp) }
                }
                if (info.warnings.isNotEmpty()) {
                    var open by rememberSaveable { mutableStateOf(false) }
                    TextButton(onClick = { open = !open }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                        Text(L.pets.packs.notesCount(info.warnings.size), fontSize = 12.5.sp)
                    }
                    if (open) info.warnings.forEach { Text("• $it", fontSize = 12.sp, lineHeight = 16.sp, color = muted) }
                }
            }
        }
        // ----- colours -----
        SectionTitle(L.pets.settings.colors)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = look.look == 0, onClick = { setLook { it.copy(look = 0) } }, label = { Text(L.pets.packs.original) })
            info.looks.forEachIndexed { i, n -> FilterChip(selected = look.look == i + 1, onClick = { setLook { it.copy(look = i + 1) } }, label = { Text(n) }) }
        }
        Surface(shape = RoundedCornerShape(SettingsCorner), color = cardColor, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                SliderRow(L.pets.packs.hue, look.hue, -180f..180f, 23, { "${it.roundToInt()}°" }) { v -> setLook { it.copy(hue = (v / 15f).roundToInt() * 15f) } }
                SliderRow(L.pets.packs.saturation, look.sat, 0f..2f, 19, { percent(it) }) { v -> setLook { it.copy(sat = (v * 10f).roundToInt() / 10f) } }
                SliderRow(L.pets.packs.brightness, look.bright, -0.5f..0.5f, 9, { "${(it * 100).roundToInt()}" }) { v -> setLook { it.copy(bright = (v * 10f).roundToInt() / 10f) } }
                if (look.customColor) {
                    TextButton(onClick = { setLook { it.copy(hue = 0f, sat = 1f, bright = 0f) } }) { Text(L.pets.packs.resetColor) }
                }
            }
        }

        // ----- motion -----
        SectionTitle(L.pets.packs.motion)
        Surface(shape = RoundedCornerShape(SettingsCorner), color = cardColor, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 4.dp)) {
                Box(Modifier.padding(horizontal = 14.dp)) {
                    SliderRow(L.pets.packs.speed, look.speed, 0.25f..3f, 10, { L.pets.settings.multiplier("%.2f".format(it)) }) { v -> setLook { it.copy(speed = (v * 4f).roundToInt() / 4f) } }
                }
                Box(Modifier.padding(horizontal = 14.dp)) {
                    SliderRow(L.pets.settings.size, look.size, 0.5f..2f, 14, { L.pets.settings.multiplier("%.1f".format(it)) }) { v -> setLook { it.copy(size = (v * 10f).roundToInt() / 10f) } }
                }
                SettingsSwitch(L.pets.packs.mirror, look.mirror, { v -> setLook { it.copy(mirror = v) } })
            }
        }
        TextButton(onClick = {
            nick = ""
            update { it.copy(packLooks = it.packLooks - packId) }
        }) { Text(L.pets.settings.resetLook) }
        SettingsCardRow { WorkAnimation(s, update) }
        // ----- what each state shows -----
        SectionTitle(L.pets.packs.statesTitle, L.pets.packs.statesSub)
        Surface(shape = RoundedCornerShape(SettingsCorner), color = cardColor, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                ai.antigem.ui.components.pet.pack.PackStates.ALL.forEach { st ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stateName(st), fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text(
                            if (st in info.states) L.pets.packs.own else L.pets.packs.borrowed,
                            fontSize = 12.sp, color = if (st in info.states) accent else muted
                        )
                    }
                }
            }
        }

        // ----- share / remove -----
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { saver.launch("$packId.zip") }, modifier = Modifier.weight(1f)) { Text(L.pets.packs.export) }
            OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.weight(1f)) { Text(L.pets.packs.delete, color = ai.antigem.theme.AppColors.danger) }
        }
        exported?.let { Text(it, fontSize = 12.sp, color = muted, modifier = Modifier.padding(top = 6.dp)) }
        TextButton(onClick = store) { Text(L.pets.store.title) }
    }
    if (confirmDelete) SettingsRemoval(L.pets.packs.deleteConfirm(name), L.pets.packs.deleteSub,
        cancel = { confirmDelete = false }) {
        confirmDelete = false
        scope.launch {
            if (deletePetPack(context, packId)) onGone()
            else exported = L.pets.packs.deleteFailed
        }
    }
}

private fun stateName(st: String): String = when (st) {
    "idle" -> L.pets.packs.stIdle
    "thinking" -> L.pets.packs.stThinking
    "working" -> L.pets.packs.stWorking
    "juggling" -> L.pets.packs.stJuggling
    "sweeping" -> L.pets.packs.stSweeping
    "notification" -> L.pets.packs.stNotification
    "attention" -> L.pets.packs.stAttention
    "error" -> L.pets.packs.stError
    "carrying" -> L.pets.packs.stCarrying
    "sleeping" -> L.pets.packs.stSleeping
    "waking" -> L.pets.packs.stWaking
    else -> st
}

@Composable
private fun SectionTitle(title: String, sub: String? = null) {
    Spacer(Modifier.height(20.dp))
    Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    if (sub != null) Text(sub, fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
}

/** A slider that shows its value while dragging and saves once, when let go. */
@Composable
internal fun SliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    label: (Float) -> String,
    onDone: (Float) -> Unit
) {
    var draft by remember(value) { mutableFloatStateOf(value) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(label(draft), fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
        Slider(modifier = Modifier.semantics { contentDescription = title; stateDescription = label(draft) }, value = draft, onValueChange = { draft = it }, onValueChangeFinished = { onDone(draft) }, valueRange = range, steps = steps)
    }
}

@Composable
private fun TryChip(emoji: String, label: String, selected: Boolean = false, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text("$emoji  $label", fontSize = 12.5.sp) }
    )
}
