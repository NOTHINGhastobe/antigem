package ai.antigem.ui.models

import androidx.compose.foundation.text.input.rememberTextFieldState
import ai.antigem.ui.components.ChatPickerSheet
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.domain.model.AgentKind
import ai.antigem.domain.model.AgyQuotaGroups
import ai.antigem.domain.model.AiModel
import ai.antigem.domain.model.ModelFamily
import ai.antigem.domain.model.ModelGroupPrefs
import ai.antigem.domain.model.ModelQuota
import ai.antigem.domain.model.QuotaAgent
import ai.antigem.domain.model.QuotaGroup
import ai.antigem.domain.model.QuotaSummaryResponse
import ai.antigem.theme.QuotaAmber
import ai.antigem.theme.QuotaGreen
import ai.antigem.theme.QuotaRed
import ai.antigem.ui.agents.AgentSheetHeader
import ai.antigem.ui.components.AgyAccent
import ai.antigem.ui.components.LocalTalkBackOn
import ai.antigem.ui.components.a11yMinTouchTarget
import ai.antigem.ui.components.ClaudeAccent
import kotlin.math.roundToInt
import ai.antigem.i18n.L

/**
 * Antigravity's model picker, laid out like Claude Code's and OpenCode's: one section per quota group with its
 * 5h / 7d share left on top. A single thinking control follows the current model. The pencil turns on group
 * editing, where any model can be moved to another group (kept on this device, wins over the automatic match).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSelectorBottomSheet(
    selectedModelId: String,
    availableModels: List<AiModel>,
    @Suppress("UNUSED_PARAMETER") quotas: List<ModelQuota>,
    quotaSummary: QuotaSummaryResponse? = null,
    isRefreshing: Boolean = false,
    isRunning: Boolean = false,
    onRefresh: () -> Unit = {},
    onSelectModel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val confirmChoice = ai.antigem.ui.components.rememberChatConfirmation()
    val context = LocalContext.current
    remember { ModelGroupPrefs.init(context) }
    val overrides by ModelGroupPrefs.overrides(QuotaAgent.AGY).collectAsState()
    val pillWindow by ModelGroupPrefs.pillWindow(QuotaAgent.AGY).collectAsState()
    var editing by remember { mutableStateOf(false) }
    val search = rememberTextFieldState()
    val query = search.text.toString()
    val pick: (String, Boolean) -> Unit = { id, dismiss ->
        if (isRunning) {
            android.widget.Toast.makeText(context, L.models.modelSelectorBottom.waitForReply, android.widget.Toast.LENGTH_SHORT).show()
        } else {
            onSelectModel(id)
            confirmChoice()
            if (dismiss) onDismiss()
        }
    }

    val groups = remember(quotaSummary) { AgyQuotaGroups.groups(quotaSummary) }
    val families = remember(availableModels) { groupModelsByBaseName(availableModels) }
    val current = remember(families, selectedModelId) {
        families.firstOrNull { family -> family.variants.any { it.model.id == selectedModelId } }
    }
    val active = current?.variants?.firstOrNull { it.model.id == selectedModelId }
    val currentLevel = active?.let { it.model.levelKey.ifBlank { it.tierLabel } }.orEmpty()
    val sections = remember(groups, families, overrides) {
        if (groups.isEmpty()) {
            listOf(AgySection(null, families))
        } else {
            val byGroup = families.groupBy { AgyQuotaGroups.groupOf(it.variants.first().model, groups, overrides)?.id }
            groups.mapNotNull { g -> byGroup[g.id]?.let { AgySection(g, it) } } +
                listOfNotNull(byGroup[null]?.let { AgySection(null, it) })
        }
    }
    val shown = remember(sections, query) {
        val term = query.trim()
        if (term.isEmpty()) sections else sections.mapNotNull { section ->
            val matches = if (section.group?.title?.contains(term, true) == true) section.families
                else section.families.filter { it.matchesSearch(term) }
            if (matches.isEmpty()) null else section.copy(families = matches)
        }
    }
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    ChatPickerSheet(
        onDismissRequest = onDismiss,
        // The default top inset grows as the sheet's edge enters the status bar, which makes the sheet taller and so
        // moves its resting point: a fast fling then bounced it up and down without end. Instead the sheet's height
        // never depends on its position: no top inset, and at most the height that ends right below the status bar.
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
      BoxWithConstraints(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth()
                .heightIn(max = (maxHeight - statusBarTop).coerceAtLeast(0.dp))
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding()
        ) {
            AgentSheetHeader(
                AgentKind.AGY,
                title = L.common.selectModel,
                detail = if (availableModels.isNotEmpty()) L.models.quotaGroupUi.countModels(families.size) else L.models.modelSelectorBottom.noModelsLoaded,
                refreshing = isRefreshing,
                onRefresh = onRefresh,
                actions = if (groups.size > 1) ({ EditGroupsAction(editing, AgyAccent) { editing = !editing } }) else null
            )
            if (families.size > 1 || query.isNotEmpty()) {
                ModelSearch(search)
            }
            if (availableModels.isEmpty()) {
                NoModelsCard()
            } else {
                // the list takes the room left under the header, so the sheet only grows to its cap and then scrolls
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f, fill = false),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    // Keep the tools scrollable with the list on short screens and above the IME.
                    if (editing) {
                        item("edit") { EditGroupsBanner(AgyAccent) { editing = false } }
                    } else {
                        if (current != null && current.variants.size > 1) {
                            item("levels") {
                                ThinkingLevels(current.variants, selectedModelId) { pick(it, false) }
                            }
                        }
                        if (groups.any { it.fiveHour != null }) {
                            item("window") {
                                PillWindowRow(pillWindow, AgyAccent) { ModelGroupPrefs.setPillWindow(QuotaAgent.AGY, it) }
                            }
                        }
                    }
                    if (shown.isEmpty()) item("empty") { NoModelMatches() }
                    shown.forEach { section ->
                        val accent = section.group?.let(::agyGroupColor) ?: AgyAccent
                        item(key = "h_${section.group?.id ?: "_none"}") {
                            QuotaGroupHeader(
                                title = section.group?.title ?: L.common.models,
                                accent = accent,
                                count = section.families.size,
                                windows = section.group?.headerWindows.orEmpty(),
                                modifier = Modifier.animateItem()
                            )
                        }
                        items(section.families, key = { "m_${it.baseId}" }) { family ->
                            val key = AgyQuotaGroups.modelKey(family.variants.first().model)
                            AgyModelCard(
                                family = family,
                                selectedModelId = selectedModelId,
                                currentLevel = currentLevel,
                                accent = accent,
                                editing = editing,
                                groupControl = if (editing) {
                                    {
                                        GroupMoveButton(
                                            current = section.group,
                                            automatic = AgyQuotaGroups.autoGroup(family.variants.first().model, groups),
                                            isMoved = overrides[key] != null && groups.any { it.id == overrides[key] },
                                            groups = groups,
                                            accent = accent,
                                            onPick = { ModelGroupPrefs.setGroup(QuotaAgent.AGY, key, it) }
                                        )
                                    }
                                } else null,
                                onSelect = { pick(it, true) },
                                modifier = Modifier.padding(vertical = 1.dp).animateItem()
                            )
                        }
                    }
                }
            }
        }
      }
    }
}

private data class AgySection(val group: QuotaGroup?, val families: List<SubGroupedModel>)

private fun agyGroupColor(g: QuotaGroup): Color = when {
    g.id == "argon" || g.title.contains("argon", ignoreCase = true) -> Color(0xFF9B6BDF)
    g.id == "claude_gpt" || g.title.contains("claude", ignoreCase = true) || g.title.contains("gpt", ignoreCase = true) -> ClaudeAccent
    g.id == "gemini" || g.title.contains("gemini", ignoreCase = true) -> AgyAccent
    else -> Color(0xFF14B8A6)
}

@Composable
private fun NoModelsCard() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ai.antigem.theme.AppColors.card,
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
    ) {
        Column(Modifier.padding(18.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(L.models.modelSelectorBottom.noModelsLoaded2, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(Modifier.height(2.dp))
            Text(
                L.models.modelSelectorBottom.connectYourGoogleAccountInSettings,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun ThinkingLevels(variants: List<ModelVariant>, selectedId: String, onPick: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp).horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(L.common.thinking, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Row(
            Modifier.clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = .055f))
                .padding(3.dp).selectableGroup()
        ) {
            variants.forEach { variant ->
                val chosen = selectedId == variant.model.id
                val color = MaterialTheme.colorScheme.primary
                Box(
                    Modifier.clip(RoundedCornerShape(9.dp))
                        .background(if (chosen) color.copy(alpha = .16f) else Color.Transparent)
                        .selectable(selected = chosen, role = Role.RadioButton) {
                            if (!chosen) onPick(variant.model.id)
                        }
                        .a11yMinTouchTarget(LocalTalkBackOn.current)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        levelName(variant).ifBlank { variant.model.displayName }, fontSize = 12.sp,
                        fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (chosen) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AgyModelCard(
    family: SubGroupedModel,
    selectedModelId: String,
    currentLevel: String,
    accent: Color,
    editing: Boolean,
    groupControl: (@Composable () -> Unit)?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = family.variants.any { it.model.id == selectedModelId }
    val target = family.pickVariant(selectedModelId, currentLevel)
    val fallback = !isActive && family.variants.size > 1 && variantWithLevel(family.variants, currentLevel) == null
    Surface(
        onClick = { onSelect(target.model.id) },
        enabled = !editing,
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) accent.copy(alpha = .11f) else Color.Transparent,
        border = if (isActive) BorderStroke(1.dp, accent.copy(alpha = .32f)) else null,
        // TalkBack: "Selected" / "Not selected"
        modifier = modifier.fillMaxWidth().semantics { this.selected = isActive }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        family.baseName,
                        fontSize = 14.sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (family.description.isNotBlank()) {
                        Text(
                            family.description,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isActive && !editing) {
                    Spacer(Modifier.width(8.dp))
                    ActiveModelBadge(accent)
                }
            }
            if (fallback && !editing) {
                Text(
                    L.chat.agyChatControls.thinkingLevel(levelName(target).ifBlank { target.model.displayName }),
                    fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (groupControl != null) {
                Spacer(Modifier.height(10.dp))
                groupControl()
            }
        }
    }
}

private fun tierRank(label: String): Int = when (label.lowercase()) {
    "minimal", "extra low" -> 0
    "low" -> 1
    "medium", "med" -> 2
    "high" -> 3
    "xhigh", "extra high" -> 4
    "max" -> 5
    else -> 6
}

/** A level's name as shown: the hub's own ("Extra High"), else the translated Low / Medium / High. */
private fun levelName(v: ModelVariant): String = when {
    v.model.levelKey.isNotBlank() -> v.tierLabel.ifBlank { v.model.levelKey }
    tierRank(v.tierLabel) == 1 -> L.models.modelSelectorBottom.low
    tierRank(v.tierLabel) == 2 -> L.models.modelSelectorBottom.medium
    tierRank(v.tierLabel) == 3 -> L.models.modelSelectorBottom.high
    else -> v.tierLabel.ifBlank { v.model.displayName }
}

/** The variant with the chat's current thinking [level] (its id, "high", or its name), if the model has it. */
private fun variantWithLevel(variants: List<ModelVariant>, level: String): ModelVariant? =
    level.takeIf { it.isNotBlank() }?.let { l ->
        variants.firstOrNull { it.model.levelKey.equals(l, ignoreCase = true) } ?: variants.firstOrNull { it.tierLabel.equals(l, ignoreCase = true) }
    }

/** Tapping a card (not a tier) picks the server's default tier, else Medium, else the first. */
private fun defaultVariant(variants: List<ModelVariant>): ModelVariant =
    variants.firstOrNull { it.model.isDefault } ?: variants.firstOrNull { tierRank(it.model.levelKey.ifBlank { it.tierLabel }) == 2 } ?: variants.first()

/** One model's tier (High, Medium, Low) as a selectable variant. */
data class ModelVariant(
    val model: AiModel,
    val tierLabel: String
)

/** A model with all its thinking tiers. */
data class SubGroupedModel(
    val baseId: String,
    val baseName: String,
    val description: String,
    val family: ModelFamily,
    val variants: List<ModelVariant>
)

internal fun SubGroupedModel.matchesSearch(term: String): Boolean =
    baseName.contains(term, true) || variants.any {
        it.model.id.contains(term, true) || it.model.displayName.contains(term, true) || it.model.description.contains(term, true)
    }

internal fun SubGroupedModel.pickVariant(selectedId: String, level: String): ModelVariant =
    variants.firstOrNull { it.model.id == selectedId } ?: variantWithLevel(variants, level) ?: defaultVariant(variants)

internal fun groupModelsByBaseName(models: List<AiModel>): List<SubGroupedModel> {
    val map = LinkedHashMap<String, MutableList<AiModel>>()
    for (model in models) map.getOrPut(AgyQuotaGroups.modelKey(model)) { mutableListOf() }.add(model)

    return map.map { (baseId, modelList) ->
        val first = modelList.first()
        val cleanBaseName = first.baseName.ifBlank {
            first.displayName.replace(Regex("\\s*\\((High|Medium|Low|Med|Thinking)\\)", RegexOption.IGNORE_CASE), "").trim()
        }
        val variants = modelList.map { m ->
            val label = m.tier?.ifBlank { null } ?: m.levelKey.ifBlank { null } ?: when {
                m.key.endsWith("-high", ignoreCase = true) || m.id.endsWith("-high", ignoreCase = true) || m.displayName.contains("High", ignoreCase = true) -> "High"
                m.key.endsWith("-medium", ignoreCase = true) || m.key.endsWith("-med", ignoreCase = true) || m.id.endsWith("-medium", ignoreCase = true) || m.displayName.contains("Medium", ignoreCase = true) -> "Medium"
                m.key.endsWith("-low", ignoreCase = true) || m.id.endsWith("-low", ignoreCase = true) || m.displayName.contains("Low", ignoreCase = true) -> "Low"
                else -> ""
            }
            ModelVariant(m, if (label.equals("Med", ignoreCase = true)) "Medium" else label)
        }
        SubGroupedModel(
            baseId = baseId,
            baseName = cleanBaseName,
            description = first.description,
            family = first.family,
            variants = variants.distinctBy { it.model.id }.sortedBy { tierRank(it.model.levelKey.ifBlank { it.tierLabel }) }
        )
    }
}

/**
 * Helpers to format clean, modern quota lines like "5h · 15% · 2h 4m" and "Weekly · 85% · 3d 21h".
 */
fun formatCleanCountdown(isoString: String?, rawCountdown: String? = null): String {
    if (!isoString.isNullOrBlank()) {
        try {
            val clean = isoString.substringBefore('.').substringBefore('Z')
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            val target = sdf.parse(clean)?.time
            if (target != null) {
                val diffMs = target - System.currentTimeMillis()
                if (diffMs <= 0) return L.common.ready
                val totalMins = diffMs / (1000 * 60)
                val days = totalMins / (60 * 24)
                val hours = (totalMins % (60 * 24)) / 60
                val mins = totalMins % 60
                return when {
                    days > 0 && hours > 0 -> L.models.modelSelectorBottom.daysDHoursH(days, hours)
                    days > 0 -> L.models.modelSelectorBottom.daysD(days)
                    hours > 0 && mins > 0 -> L.models.modelSelectorBottom.hoursHMinsM(hours, mins)
                    hours > 0 -> L.models.modelSelectorBottom.hoursH(hours)
                    else -> L.models.modelSelectorBottom.minsM(mins)
                }
            }
        } catch (_: Exception) {}
    }
    if (!rawCountdown.isNullOrBlank()) {
        return rawCountdown.removePrefix("Resets in ").removePrefix("Reset in ").removePrefix("• ").trim()
    }
    return ""
}

fun buildQuotaSummaryLine(
    windowLabel: String,
    fraction: Float?,
    resetTime: String?,
    rawCountdown: String?
): String? {
    if (fraction == null) return null
    val pct = (fraction * 100f).roundToInt().coerceIn(0, 100)
    val time = formatCleanCountdown(resetTime, rawCountdown)
    return if (time.isNotBlank()) {
        "$windowLabel · $pct% · $time"
    } else {
        "$windowLabel · $pct%"
    }
}

@Composable
fun QuotaBadgeChip(
    text: String,
    fraction: Float?,
    modifier: Modifier = Modifier
) {
    val pct = fraction?.let { (it * 100f).roundToInt().coerceIn(0, 100) } ?: 100
    val dotColor = when {
        pct > 50 -> QuotaGreen
        pct > 20 -> QuotaAmber
        else -> QuotaRed
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.background
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                letterSpacing = 0.1.sp
            )
        }
    }
}
