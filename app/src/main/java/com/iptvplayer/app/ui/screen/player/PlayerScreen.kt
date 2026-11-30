package com.iptvplayer.app.ui.screen.player

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.ClosedCaptionDisabled
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import androidx.tv.material3.Text
import com.iptvplayer.app.data.datastore.CaptionBackground
import com.iptvplayer.app.data.datastore.PlayerPreferences
import com.iptvplayer.app.player.PlayerState
import com.iptvplayer.app.ui.components.LedMessage
import com.iptvplayer.app.ui.theme.LedRed
import com.iptvplayer.app.ui.theme.ledStyle

@Composable
fun PlayerScreen(
    initialStreamId: Int,
    onOpenGuide: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val rootFocus = remember { FocusRequester() }
    val menuFocus = remember { FocusRequester() }

    val playerState    by viewModel.playerManager.state.collectAsStateWithLifecycle()
    val firstFrame     by viewModel.playerManager.firstFrameRendered.collectAsStateWithLifecycle()
    val currentChannel by viewModel.currentChannel.collectAsStateWithLifecycle()
    val epgNow         by viewModel.epgNow.collectAsStateWithLifecycle()
    val epgUpcoming    by viewModel.epgUpcoming.collectAsStateWithLifecycle()
    val isBannerVisible by viewModel.isBannerVisible.collectAsStateWithLifecycle()
    val isMenuVisible  by viewModel.isMenuVisible.collectAsStateWithLifecycle()
    val isFavorite     by viewModel.isFavorite.collectAsStateWithLifecycle()
    val preferences    by viewModel.preferences.collectAsStateWithLifecycle()
    val message        by viewModel.message.collectAsStateWithLifecycle()

    // OK pressed and not yet released (decides tap vs hold)
    var centerDown by remember { mutableStateOf(false) }
    // The hold opened the menu: swallow the rest of that press so it doesn't also click a menu item
    var swallowCenter by remember { mutableStateOf(false) }

    LaunchedEffect(initialStreamId) { viewModel.init(initialStreamId) }

    // Focus follows the menu: its first button while open, the picture otherwise
    LaunchedEffect(isMenuVisible) {
        withFrameNanos { }
        runCatching { if (isMenuVisible) menuFocus.requestFocus() else rootFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (swallowCenter && event.key.isSelect()) {
                    if (event.type == KeyEventType.KeyUp) swallowCenter = false
                    true
                } else false
            }
            .focusRequester(rootFocus)
            .focusable()
            .onKeyEvent { event ->
                val down = event.type == KeyEventType.KeyDown
                // While the menu is open it owns the keys; Back closes it, and anything it
                // didn't use (e.g. Up at its edge) must not change the channel
                if (isMenuVisible) {
                    if (down && event.key == Key.Back) viewModel.closeMenu()
                    return@onKeyEvent true
                }
                when {
                    event.key.isSelect() -> {
                        val native = event.nativeKeyEvent
                        if (down && native.repeatCount == 0) {
                            centerDown = true
                        } else if (down && centerDown && (native.isLongPress || native.repeatCount > 0)) {
                            centerDown = false
                            swallowCenter = true
                            viewModel.openMenu()
                        } else if (!down && centerDown) {
                            centerDown = false
                            if (isBannerVisible) viewModel.dismissBanner() else viewModel.showBanner()
                        }
                        true
                    }
                    !down -> false
                    event.key == Key.Menu -> { viewModel.openMenu(); true }
                    event.key == Key.DirectionUp || event.key == Key.ChannelUp -> { viewModel.channelUp(); true }
                    event.key == Key.DirectionDown || event.key == Key.ChannelDown -> { viewModel.channelDown(); true }
                    event.key == Key.Back || event.key == Key.Guide -> { onOpenGuide(); true }
                    else -> { viewModel.showBanner(); false }
                }
            },
    ) {
        // Video surface
        AndroidView(
            factory = {
                PlayerView(context).apply {
                    player = viewModel.playerManager.player
                    useController = false
                }
            },
            update = { view -> view.applyCaptionStyle(preferences) },
            modifier = Modifier.fillMaxSize(),
            // Detach so the guide preview can take over the singleton player's surface
            onRelease = { it.player = null },
        )

        // Tuning overlay — visible until first frame is rendered
        if (!firstFrame && playerState is PlayerState.Buffering) {
            TuningOverlay(modifier = Modifier.fillMaxSize())
        }

        // OSD banner — slides in from top
        currentChannel?.let { channel ->
            AnimatedVisibility(
                visible = isBannerVisible,
                enter = slideInVertically { -it },
                exit = slideOutVertically { -it },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                OsdBanner(channel = channel, epgNow = epgNow, epgUpcoming = epgUpcoming, isFavorite = isFavorite)
            }
        }

        // Hold-OK menu — slides up from the bottom
        AnimatedVisibility(
            visible = isMenuVisible,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            val channel = currentChannel
            PlayerMenu(
                channelLabel = channel?.let { "CH ${it.num} · ${it.name}" } ?: "Menu",
                firstItemFocus = menuFocus,
                items = listOf(
                    PlayerMenuItem(
                        icon = if (isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                        label = if (isFavorite) "Remove favorite" else "Add to favorites",
                        onClick = viewModel::toggleFavorite,
                    ),
                    PlayerMenuItem(
                        icon = if (preferences.captionsOn) Icons.Outlined.ClosedCaption else Icons.Outlined.ClosedCaptionDisabled,
                        label = "Captions",
                        state = if (preferences.captionsOn) "ON" else "OFF",
                        onClick = viewModel::toggleCaptions,
                    ),
                    PlayerMenuItem(
                        icon = Icons.Outlined.VisibilityOff,
                        label = "Hide channel",
                        onClick = viewModel::hideCurrentChannel,
                    ),
                    PlayerMenuItem(
                        icon = Icons.Outlined.LiveTv,
                        label = "Channel guide",
                        onClick = { viewModel.closeMenu(); onOpenGuide() },
                    ),
                    PlayerMenuItem(
                        icon = Icons.Outlined.Settings,
                        label = "Settings",
                        onClick = { viewModel.closeMenu(); onOpenSettings() },
                    ),
                ),
            )
        }

        // Confirmation after a menu action
        message?.let {
            LedMessage(text = it, modifier = Modifier.align(Alignment.TopEnd).padding(top = 32.dp, end = 48.dp))
        }

        // Error state
        (playerState as? PlayerState.Error)?.let { error ->
            Text(
                text = "NO SIGNAL · ${error.message}",
                style = ledStyle(28f, LedRed),
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

private fun Key.isSelect() = this == Key.DirectionCenter || this == Key.Enter || this == Key.NumPadEnter

/** Caption size and background from Settings → Captions; ignores the stream's own styling. */
@OptIn(UnstableApi::class)
private fun PlayerView.applyCaptionStyle(prefs: PlayerPreferences) {
    val subtitles = subtitleView ?: return
    val box = prefs.captionBackground == CaptionBackground.BOX
    subtitles.setApplyEmbeddedStyles(false)
    subtitles.setApplyEmbeddedFontSizes(false)
    subtitles.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * prefs.captionSize.scale)
    subtitles.setStyle(
        CaptionStyleCompat(
            /* foregroundColor = */ android.graphics.Color.WHITE,
            /* backgroundColor = */ if (box) 0xD9000000.toInt() else android.graphics.Color.TRANSPARENT,
            /* windowColor     = */ android.graphics.Color.TRANSPARENT,
            /* edgeType        = */ if (box) CaptionStyleCompat.EDGE_TYPE_NONE else CaptionStyleCompat.EDGE_TYPE_OUTLINE,
            /* edgeColor       = */ android.graphics.Color.BLACK,
            /* typeface        = */ null,
        )
    )
}
