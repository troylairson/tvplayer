package com.iptvplayer.app.ui.screen.guide

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.PlayerView
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.iptvplayer.app.domain.model.Channel
import com.iptvplayer.app.player.PlayerManager
import com.iptvplayer.app.ui.components.CrtFrame
import com.iptvplayer.app.ui.components.EmptyMessage
import com.iptvplayer.app.ui.components.LedClock
import com.iptvplayer.app.ui.components.LedMessage
import com.iptvplayer.app.ui.components.RetroButton
import com.iptvplayer.app.ui.components.RetroRowDefaults
import com.iptvplayer.app.ui.components.RetroTabs
import com.iptvplayer.app.ui.components.SectionLabel
import com.iptvplayer.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a").withZone(ZoneId.systemDefault())

/** Row index to focus; if [awaitRemovalOf] is set, wait until that channel has left the list first. */
private data class FocusTarget(val index: Int, val awaitRemovalOf: Int? = null)

@Composable
fun GuideScreen(
    onChannelSelected: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: GuideViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val autoStart by viewModel.autoStartChannel.collectAsStateWithLifecycle()

    // Runs on every entry, including Back from the Player: the preview cell is muted
    LaunchedEffect(Unit) { viewModel.onShown() }

    // Settings → "When the app opens: Last channel watched"
    LaunchedEffect(autoStart) {
        autoStart?.let { id ->
            viewModel.consumeAutoStart()
            onChannelSelected(id)
        }
    }

    // Back steps out of select mode first, then search
    BackHandler(enabled = selection != null) { viewModel.cancelSelecting() }
    BackHandler(enabled = selection == null && state.query != null) { viewModel.clearQuery() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Cabinet)
            .onPreviewKeyEvent { event ->
                handleGuideKey(event, searching = state.query != null, viewModel, onOpenSettings)
            },
        contentAlignment = Alignment.Center,
    ) {
        when (val load = state.loadState) {
            is LoadState.Loading -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Phosphor)
                Spacer(Modifier.height(16.dp))
                Text(text = "TUNING IN CHANNELS…", style = ledStyle(26f, Phosphor))
            }
            is LoadState.Error   -> LoadError(load.message, onRetry = viewModel::load, onOpenSettings)
            is LoadState.Ready   -> GuideContent(state, selection, viewModel, onChannelSelected, onOpenSettings)
        }

        message?.let {
            LedMessage(text = it, modifier = Modifier.align(Alignment.BottomStart).padding(start = 48.dp, bottom = 24.dp))
        }
    }
}

/** Letter keys start a search; while searching, digits/space append and Del erases. Menu opens Settings. */
private fun handleGuideKey(
    event: KeyEvent,
    searching: Boolean,
    viewModel: GuideViewModel,
    onOpenSettings: () -> Unit,
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    if (event.key == Key.Menu) {
        onOpenSettings()
        return true
    }
    if (searching && event.key == Key.Backspace) {
        viewModel.deleteFromQuery()
        return true
    }
    val char = event.utf16CodePoint.toChar()
    return when {
        char.isLetter() -> { viewModel.appendToQuery(char); true }
        searching && (char.isDigit() || char == ' ') -> { viewModel.appendToQuery(char); true }
        else -> false
    }
}

@Composable
private fun GuideContent(
    state: GuideUiState,
    selection: Set<Int>?,
    viewModel: GuideViewModel,
    onChannelSelected: (Int) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val rows = state.rows
    val listState = rememberLazyListState()
    val rowFocus = remember { FocusRequester() }
    val tabFocus = remember { FocusRequester() }
    var rowFocusIndex by remember { mutableIntStateOf(-1) }   // the row currently carrying rowFocus
    var focusTarget by remember { mutableStateOf<FocusTarget?>(null) }
    var focusedId by remember { mutableStateOf<Int?>(null) }
    var didInitialFocus by remember { mutableStateOf(false) }
    val currentRows by rememberUpdatedState(rows)

    // On entry, focus the channel in the preview cell (i.e. the one just watched)
    LaunchedEffect(rows.isNotEmpty()) {
        if (didInitialFocus || rows.isEmpty()) return@LaunchedEffect
        didInitialFocus = true
        val previewId = state.previewChannel?.id
        focusTarget = FocusTarget(rows.indexOfFirst { it.channel.id == previewId }.coerceAtLeast(0))
    }

    LaunchedEffect(state.tab) { listState.scrollToItem(0) }

    // Typing replaces the list under the focused row, so pull focus to the first match
    LaunchedEffect(state.query) {
        if (state.query != null) focusTarget = FocusTarget(0)
    }

    // Entering select mode from the header: drop focus back into the list
    LaunchedEffect(selection != null) {
        if (selection != null && rows.isNotEmpty()) focusTarget = FocusTarget(listState.firstVisibleItemIndex)
    }

    LaunchedEffect(focusTarget) {
        val target = focusTarget ?: return@LaunchedEffect
        target.awaitRemovalOf?.let { id ->
            withTimeoutOrNull(1_000) {
                snapshotFlow { currentRows }.first { list -> list.none { it.channel.id == id } }
            }
        }
        val list = currentRows
        if (list.isEmpty()) {
            runCatching { tabFocus.requestFocus() }   // nothing left to focus in the list
        } else {
            val index = target.index.coerceIn(0, list.lastIndex)
            rowFocusIndex = index
            listState.scrollToItem(index)
            withFrameNanos { }   // let the row compose and attach rowFocus
            runCatching { rowFocus.requestFocus() }
        }
        focusTarget = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp, vertical = 24.dp),
    ) {
        if (selection != null) {
            SelectHeader(count = selection.size, onAction = viewModel::applyToSelection, onDone = viewModel::cancelSelecting)
        } else {
            GuideHeader(query = state.query, onSelect = viewModel::startSelecting, onOpenSettings = onOpenSettings)
        }

        Spacer(Modifier.height(14.dp))

        RetroTabs(
            tabs = GuideTab.entries,
            selected = state.tab,
            label = { it.label },
            onSelect = viewModel::selectTab,
            tabModifier = { tab -> if (tab == state.tab) Modifier.focusRequester(tabFocus) else Modifier },
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                if (rows.isEmpty()) {
                    EmptyList(state.tab, state.query, Modifier.align(Alignment.Center))
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(rows, key = { _, row -> row.channel.id }) { index, row ->
                            val id = row.channel.id
                            ChannelRow(
                                row = row,
                                checked = selection?.let { id in it },
                                onClick = {
                                    if (selection != null) viewModel.toggleSelected(id) else onChannelSelected(id)
                                },
                                onLongClick = if (selection != null) null else {
                                    {
                                        viewModel.toggleFavorite(id)
                                        // Un-favoriting removes the row from this tab — keep focus in place
                                        if (state.tab == GuideTab.FAVORITES) {
                                            focusTarget = FocusTarget(index, awaitRemovalOf = id)
                                        }
                                    }
                                },
                                onFocused = { focusedId = id },
                                onVisible = { viewModel.requestEpg(id) },
                                modifier = if (index == rowFocusIndex) Modifier.focusRequester(rowFocus) else Modifier,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.width(340.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val focusedRow = rows.firstOrNull { it.channel.id == focusedId }
                if (focusedRow != null) {
                    ChannelDetails(focusedRow, Modifier.weight(1f))
                } else {
                    Spacer(Modifier.weight(1f))
                }
                PreviewCell(state.previewChannel, viewModel.playerManager)
            }
        }
    }
}

@Composable
internal fun GuideHeader(query: String?, onSelect: () -> Unit, onOpenSettings: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = "Channel Guide", style = MaterialTheme.typography.headlineLarge, color = Amber)
        Spacer(Modifier.width(28.dp))
        if (query != null) {
            Text(text = "SEARCH: ${query}_", style = ledStyle(28f, Phosphor))
            Spacer(Modifier.width(14.dp))
            SectionLabel("Back to clear")
        } else {
            SectionLabel("Type to search · Hold OK to favorite")
        }
        Spacer(Modifier.weight(1f))
        RetroButton(text = "Select", icon = Icons.Outlined.Checklist, onClick = onSelect)
        Spacer(Modifier.width(10.dp))
        RetroButton(text = "Settings", icon = Icons.Outlined.Settings, onClick = onOpenSettings)
        Spacer(Modifier.width(24.dp))
        LedClock()
    }
}

/** Replaces the header in select mode: count plus the bulk actions. */
@Composable
internal fun SelectHeader(count: Int, onAction: (BulkAction) -> Unit, onDone: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = "SELECT", style = ledStyle(40f))
        Spacer(Modifier.width(18.dp))
        Text(
            text = if (count == 0) "OK to check channels" else "$count chosen",
            style = ledStyle(28f, Phosphor),
        )
        Spacer(Modifier.weight(1f))
        RetroButton(text = "Add to favorites", icon = Icons.Outlined.Star, enabled = count > 0,
            onClick = { onAction(BulkAction.FAVORITE) })
        Spacer(Modifier.width(10.dp))
        RetroButton(text = "Remove favorites", icon = Icons.Outlined.StarBorder, enabled = count > 0,
            onClick = { onAction(BulkAction.UNFAVORITE) })
        Spacer(Modifier.width(10.dp))
        RetroButton(text = "Hide", icon = Icons.Outlined.VisibilityOff, enabled = count > 0,
            onClick = { onAction(BulkAction.HIDE) })
        Spacer(Modifier.width(10.dp))
        RetroButton(text = "Done", onClick = onDone)
    }
}

/** [checked] is null outside select mode. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ChannelRow(
    row: GuideRow,
    checked: Boolean?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    onFocused: () -> Unit,
    onVisible: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val channel = row.channel

    // Fetch EPG only for rows that stay on screen — fast scrolling cancels this before it fires
    LaunchedEffect(channel.id) {
        delay(300)
        onVisible()
    }

    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .onFocusChanged { if (it.isFocused) onFocused() },
        shape = RetroRowDefaults.shape(),
        colors = RetroRowDefaults.colors(selected = checked == true),
        border = RetroRowDefaults.border(),
        glow = RetroRowDefaults.glow(),
        scale = RetroRowDefaults.scale(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            checked?.let { CheckBox(it) }
            Text(
                text = "${channel.num}",
                style = ledStyle(32f),
                textAlign = TextAlign.End,
                modifier = Modifier.width(64.dp),
            )
            ChannelLogo(channel, Modifier.size(68.dp, 40.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = row.nowPlaying?.title ?: channel.categoryName,
                    fontSize = 14.sp,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (row.isLiveGame) LiveBadge()
            row.nowPlaying?.let {
                Text(text = "${it.minutesRemaining}m", style = ledStyle(22f, Muted).copy(shadow = null))
            }
            if (channel.isFavorite) {
                Text(text = "★", fontSize = 20.sp, color = Amber)
            }
        }
    }
}

@Composable
private fun CheckBox(checked: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (checked) Amber else Bezel)
            .border(1.5.dp, if (checked) Amber else WoodTrim, RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Text(text = "✓", fontSize = 16.sp, color = Cabinet)
    }
}

@Composable
private fun ChannelLogo(channel: Channel, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Panel),
        contentAlignment = Alignment.Center,
    ) {
        if (channel.logoUrl.isNotBlank()) {
            AsyncImage(
                model = channel.logoUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Pulsing red "on air" lamp for a live game on a sports channel. */
@Composable
private fun LiveBadge() {
    val transition = rememberInfiniteTransition(label = "live")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulse",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .size(10.dp)
                .graphicsLayer { alpha = pulse }
                .background(LedRed, CircleShape)
        )
        Text(text = "LIVE", style = ledStyle(22f, LedRed))
    }
}

@Composable
internal fun ChannelDetails(row: GuideRow, modifier: Modifier = Modifier) {
    val channel = row.channel
    val now = row.nowPlaying
    // Most useful first: the panel shares its height with the preview, so the tail gets clipped
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = channel.name,
            style = MaterialTheme.typography.titleLarge,
            color = Cream,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "CH ${channel.num}", style = ledStyle(22f))
            if (channel.isFavorite) Text(text = " ★", fontSize = 15.sp, color = Amber)
            if (channel.categoryName.isNotBlank()) {
                Text(
                    text = "  ·  ${channel.categoryName}",
                    fontSize = 13.sp,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (now != null) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Now", color = Phosphor)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${timeFormatter.format(now.start)} – ${timeFormatter.format(now.end)}",
                    style = ledStyle(20f, Muted).copy(shadow = null),
                )
            }
            Text(
                text = now.title,
                fontSize = 18.sp,
                color = Cream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            LinearProgressIndicator(
                progress = { now.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = Phosphor,
                trackColor = Cream.copy(alpha = 0.15f),
            )
            if (now.description.isNotBlank()) {
                Text(
                    text = now.description,
                    fontSize = 13.sp,
                    color = Cream.copy(alpha = 0.75f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Text(text = "No program info", fontSize = 13.sp, color = Muted)
        }
    }
}

/**
 * The singleton player on a small CRT — the same decoder and buffer as full screen,
 * so opening the guide costs no extra hardware decode session and selecting it doesn't re-tune.
 */
@Composable
private fun PreviewCell(channel: Channel?, playerManager: PlayerManager) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CrtFrame(
            Modifier
                .fillMaxWidth(0.85f)   // leaves the details above room for two lines of description
                .aspectRatio(16f / 9f)
        ) {
            AndroidView(
                factory = { context ->
                    PlayerView(context).apply {
                        useController = false
                        player = playerManager.player
                    }
                },
                onRelease = { it.player = null },
                modifier = Modifier.fillMaxSize(),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = channel?.let { "CH ${it.num}" } ?: "OFF AIR", style = ledStyle(24f))
            Spacer(Modifier.width(10.dp))
            Text(
                text = channel?.name ?: "",
                fontSize = 14.sp,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmptyList(tab: GuideTab, query: String?, modifier: Modifier = Modifier) {
    val message = when {
        !query.isNullOrEmpty()      -> "No channels match \"$query\""
        tab == GuideTab.FAVORITES   -> "No favorites yet — hold OK on a channel, or use Select"
        tab == GuideTab.RECENT      -> "Channels you watch will appear here"
        else                        -> "No channels"
    }
    EmptyMessage(message, modifier)
}

@Composable
private fun LoadError(message: String, onRetry: () -> Unit, onOpenSettings: () -> Unit) {
    val retryFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { retryFocus.requestFocus() } }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "NO SIGNAL", style = ledStyle(56f, LedRed))
        Text(
            text = message,
            color = Muted,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            RetroButton(text = "Retry", onClick = onRetry, modifier = Modifier.focusRequester(retryFocus))
            RetroButton(text = "Settings", onClick = onOpenSettings)
        }
    }
}
