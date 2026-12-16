package ai.antigem.ui.settings

import ai.antigem.i18n.L
import ai.antigem.theme.ClaudeTerracotta
import ai.antigem.theme.chatPartBackground
import ai.antigem.ui.components.LocalTalkBackOn
import ai.antigem.ui.components.talkBackFocusMark
import ai.antigem.ui.settings.navigation.SettingsNavigation
import ai.antigem.ui.settings.navigation.SettingsRoute
import ai.antigem.ui.settings.search.SettingsSearchNav
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun ServerLeaveDialog(nav: SettingsNavigation) {
    AlertDialog(
        onDismissRequest = nav::keepEditing,
        icon = { Icon(Icons.Outlined.Info, null, tint = ClaudeTerracotta, modifier = Modifier.size(28.dp)) },
        title = { Text(L.settings.serversSettings.unsavedServerSettings, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Text(
                L.settings.serversSettings.youHaveUnsavedChangesInThe,
                fontSize = 13.5.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
            )
        },
        confirmButton = {
            Button(
                onClick = nav::keepEditing,
                colors = ButtonDefaults.buttonColors(containerColor = ClaudeTerracotta),
                shape = RoundedCornerShape(8.dp)
            ) { Text(L.settings.serversSettings.keepEditing, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            // leaving drops the page and its edits: the next visit shows the saved settings
            TextButton(onClick = nav::discard) { Text(L.settings.serversSettings.discardChanges, color = MaterialTheme.colorScheme.error) }
        },
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surface
    )
}

// Keep the existing bar and controls until the shared scaffold lands in 8.1.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsTopBar(route: SettingsRoute, nav: SettingsNavigation) {
    val owner = nav.visit.id
    TopAppBar(
        title = {
            Column {
                Text(
                    text = route.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // TalkBack only: a page opened from search puts TalkBack here
                    modifier = if (LocalTalkBackOn.current) {
                        Modifier.talkBackFocusMark(SettingsSearchNav.PAGE_TITLE_MARK)
                    } else Modifier
                )
                if (route.section != SettingsSection.MAIN) {
                    Text(
                        text = route.subtitle,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = { if (owner == nav.visit.id) nav.back() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = L.common.back,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        actions = {
            // the main page has the search field itself
            if (route.section != SettingsSection.MAIN) {
                IconButton(onClick = nav::openSearch) {
                    Icon(Icons.Outlined.Search, L.settings.search.searchSettings, tint = MaterialTheme.colorScheme.onSurface)
                }
            }
            TextButton(onClick = nav::done) {
                Text(
                    text = L.common.done,
                    color = ClaudeTerracotta,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = chatPartBackground()
        )
    )

    HorizontalDivider(
        thickness = 0.8.dp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    )
}
