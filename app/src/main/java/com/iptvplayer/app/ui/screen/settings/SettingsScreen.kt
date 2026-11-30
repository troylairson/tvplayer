package com.iptvplayer.app.ui.screen.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.iptvplayer.app.data.datastore.CaptionBackground
import com.iptvplayer.app.data.datastore.PlayerPreferences
import com.iptvplayer.app.ui.components.EmptyMessage
import com.iptvplayer.app.ui.components.LedClock
import com.iptvplayer.app.ui.components.LedMessage
import com.iptvplayer.app.ui.components.RetroButton
import com.iptvplayer.app.ui.components.RetroRowDefaults
import com.iptvplayer.app.ui.components.SectionLabel
import com.iptvplayer.app.ui.theme.*

@Composable
fun SettingsScreen(
    onChangeLogin: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val signedOut by viewModel.signedOut.collectAsStateWithLifecycle()
    var section by rememberSaveable { mutableStateOf(SettingsSection.ACCOUNT) }
    val railFocus = remember { FocusRequester() }

    LaunchedEffect(signedOut) { if (signedOut) onSignedOut() }
    LaunchedEffect(Unit) { runCatching { railFocus.requestFocus() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cabinet)
            .padding(horizontal = 48.dp, vertical = 28.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "Settings", style = MaterialTheme.typography.headlineLarge, color = Amber)
            Spacer(Modifier.weight(1f))
            LedClock()
        }
        Spacer(Modifier.height(20.dp))

        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            // Section rail: moving focus switches the pane (Google TV settings convention)
            Column(Modifier.width(260.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SettingsSection.entries.forEach { item ->
                    RailItem(
                        label = item.label,
                        selected = item == section,
                        onFocused = { section = item },
                        modifier = if (item == section) Modifier.focusRequester(railFocus) else Modifier,
                    )
                }
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Panel)
                    .padding(28.dp)
            ) {
                when (section) {
                    SettingsSection.ACCOUNT -> AccountPane(state, message, viewModel, onChangeLogin)
                    SettingsSection.PLAYBACK -> PlaybackPane(state.preferences, viewModel)
                    SettingsSection.CAPTIONS -> CaptionsPane(state.preferences, viewModel)
                    SettingsSection.HIDDEN_CHANNELS -> HiddenChannelsPane(state, viewModel)
                    SettingsSection.CATEGORIES -> CategoriesPane(state, viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun RailItem(label: String, selected: Boolean, onFocused: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onFocused,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .onFocusChanged { if (it.isFocused) onFocused() },
        shape = RetroRowDefaults.shape(),
        colors = RetroRowDefaults.colors(selected),
        border = RetroRowDefaults.border(),
        scale = RetroRowDefaults.scale(),
    ) {
        Text(
            text = label,
            style = ledStyle(26f, if (selected) Amber else Cream).copy(shadow = null),
            modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 18.dp),
        )
    }
}

// ---- Panes ----

@Composable
private fun AccountPane(
    state: SettingsUiState,
    message: String?,
    viewModel: SettingsViewModel,
    onChangeLogin: () -> Unit,
) {
    var confirmSignOut by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionLabel("Xtream Codes provider")
        InfoRow("Server", state.credentials?.serverUrl ?: "—")
        InfoRow("Username", state.credentials?.username ?: "—")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RetroButton(text = "Change login", onClick = onChangeLogin)
            RetroButton(text = "Refresh channel list", onClick = viewModel::refreshChannels)
            RetroButton(
                text = if (confirmSignOut) "Press again to sign out" else "Sign out",
                onClick = { if (confirmSignOut) viewModel.signOut() else confirmSignOut = true },
                modifier = Modifier.onFocusChanged { if (!it.isFocused) confirmSignOut = false },
            )
        }
        message?.let { LedMessage(it) }
        Text(
            text = "Signing out keeps your favorites, recents and hidden channels on this TV.",
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
        )
    }
}

@Composable
private fun PlaybackPane(prefs: PlayerPreferences, viewModel: SettingsViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("Press OK to change")
        OptionRow("Stream format", prefs.streamFormat.label, viewModel::cycleStreamFormat)
        Hint("HLS works for most providers. Try MPEG-TS if channels stutter or won't start.")
        OptionRow("When the app opens", prefs.startScreen.label, viewModel::cycleStartScreen)
    }
}

@Composable
private fun CaptionsPane(prefs: PlayerPreferences, viewModel: SettingsViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("Press OK to change")
        OptionRow("Captions", if (prefs.captionsOn) "On" else "Off", viewModel::toggleCaptions)
        Hint("Also in the player: hold OK, then Captions.")
        OptionRow("Text size", prefs.captionSize.label, viewModel::cycleCaptionSize)
        OptionRow("Background", prefs.captionBackground.label, viewModel::cycleCaptionBackground)
        Spacer(Modifier.height(12.dp))
        SectionLabel("Preview")
        CaptionPreview(prefs)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HiddenChannelsPane(state: SettingsUiState, viewModel: SettingsViewModel) {
    if (state.hiddenChannels.isEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EmptyMessage("No hidden channels")
            Hint("To hide one, hold OK while watching it and choose Hide channel, or use Select in the guide.")
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("OK to unhide")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(state.hiddenChannels, key = { it.id }) { channel ->
                ListRow(onClick = { viewModel.unhideChannel(channel.id) }) {
                    Text(text = "${channel.num}", style = ledStyle(24f), modifier = Modifier.width(64.dp))
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(text = "Unhide", style = MaterialTheme.typography.labelLarge, color = Phosphor)
                }
            }
        }
    }
}

@Composable
private fun CategoriesPane(state: SettingsUiState, viewModel: SettingsViewModel) {
    if (state.categories.isEmpty()) {
        EmptyMessage("Loading categories…")
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("OK to show or hide a category in every tab")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(state.categories, key = { it.id }) { category ->
                ListRow(onClick = { viewModel.toggleCategory(category) }) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (category.isHidden) Muted else Cream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (category.isHidden) "HIDDEN" else "SHOWN",
                        style = ledStyle(22f, if (category.isHidden) LedRed else Phosphor),
                    )
                }
            }
        }
    }
}

// ---- Rows ----

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ListRow(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RetroRowDefaults.shape(),
        colors = RetroRowDefaults.colors(),
        border = RetroRowDefaults.border(),
        scale = RetroRowDefaults.scale(),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** A setting whose value cycles on OK; the value reads in amber LED type. */
@Composable
internal fun OptionRow(label: String, value: String, onClick: () -> Unit) {
    ListRow(onClick = onClick) {
        Text(text = label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text(text = value, style = ledStyle(26f))
    }
}

@Composable
internal fun InfoRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, style = MaterialTheme.typography.titleMedium, color = Muted, modifier = Modifier.width(140.dp))
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = Cream, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = Muted,
        modifier = Modifier.padding(start = 16.dp, bottom = 6.dp),
    )
}

/** Sample caption over a dim "picture", styled like the player will draw it. */
@Composable
internal fun CaptionPreview(prefs: PlayerPreferences) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2E3B3F)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val box = prefs.captionBackground == CaptionBackground.BOX
        Text(
            text = "This is how captions will look.",
            style = TextStyle(
                fontSize = (20 * prefs.captionSize.scale).sp,
                color = Color.White,
                shadow = if (box) null else Shadow(Color.Black, blurRadius = 6f),
            ),
            modifier = Modifier
                .padding(bottom = 14.dp)
                .then(if (box) Modifier.background(Color.Black.copy(alpha = 0.85f)) else Modifier)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
