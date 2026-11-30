package com.iptvplayer.app.screenshots

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import com.iptvplayer.app.data.datastore.PlayerPreferences
import com.iptvplayer.app.domain.model.Channel
import com.iptvplayer.app.domain.model.EpgEvent
import com.iptvplayer.app.ui.components.CrtFrame
import com.iptvplayer.app.ui.components.LedClock
import com.iptvplayer.app.ui.components.LedMessage
import com.iptvplayer.app.ui.components.RetroTabs
import com.iptvplayer.app.ui.components.SectionLabel
import com.iptvplayer.app.ui.screen.guide.ChannelDetails
import com.iptvplayer.app.ui.screen.guide.ChannelRow
import com.iptvplayer.app.ui.screen.guide.GuideHeader
import com.iptvplayer.app.ui.screen.guide.GuideRow
import com.iptvplayer.app.ui.screen.guide.GuideTab
import com.iptvplayer.app.ui.screen.guide.SelectHeader
import com.iptvplayer.app.ui.screen.player.OsdBanner
import com.iptvplayer.app.ui.screen.player.PlayerMenu
import com.iptvplayer.app.ui.screen.player.PlayerMenuItem
import com.iptvplayer.app.ui.screen.settings.CaptionPreview
import com.iptvplayer.app.ui.screen.settings.Hint
import com.iptvplayer.app.ui.screen.settings.OptionRow
import com.iptvplayer.app.ui.screen.settings.RailItem
import com.iptvplayer.app.ui.theme.*
import org.junit.Rule
import org.junit.Test
import java.time.Instant

/**
 * Renders the IPTV Player's main screens with sample data at 1080p TV size (960×540 dp),
 * for reviewing the retro theme without a device: `./gradlew :app:recordPaparazziDebug`
 * writes PNGs to app/src/test/snapshots/images/.
 */
class ThemeScreenshots {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 1920,
            screenHeight = 1080,
            xdpi = 320,
            ydpi = 320,
            density = Density.XHIGH,
            orientation = ScreenOrientation.LANDSCAPE,
        ),
        theme = "android:Theme.Material.NoActionBar",
        showSystemUi = false,
    )

    @Test
    fun guide() = paparazzi.snapshot {
        Screen { GuideMock(selecting = false) }
    }

    @Test
    fun guideSelectMode() = paparazzi.snapshot {
        Screen { GuideMock(selecting = true) }
    }

    @Test
    fun playerWithMenu() = paparazzi.snapshot {
        Screen { PlayerMock() }
    }

    @Test
    fun settingsCaptions() = paparazzi.snapshot {
        Screen { SettingsMock() }
    }
}

// ---- Sample data ----

private val now: Instant = Instant.now()

private fun event(title: String, startedMinAgo: Long, lengthMin: Long, description: String = "") = EpgEvent(
    channelId = "",
    title = title,
    description = description,
    start = now.minusSeconds(startedMinAgo * 60),
    end = now.minusSeconds(startedMinAgo * 60).plusSeconds(lengthMin * 60),
)

private fun channel(num: Int, name: String, category: String, favorite: Boolean = false) = Channel(
    id = num, num = num, name = name, logoUrl = "", categoryId = category, categoryName = category,
    countryCode = "", epgChannelId = "", streamUrl = "", isFavorite = favorite,
)

private val rows = listOf(
    GuideRow(channel(101, "ESPN", "US | Sports", favorite = true), event("NBA: Lakers vs Celtics", 40, 150), isLiveGame = true),
    GuideRow(
        channel(102, "CNN International", "US | News"),
        event("Newsroom", 20, 60, "The day's top stories from around the world, with live reports from CNN correspondents."),
        isLiveGame = false,
    ),
    GuideRow(channel(105, "TCM Classic Movies", "US | Movies", favorite = true), event("Casablanca", 55, 102), isLiveGame = false),
    GuideRow(channel(110, "Cartoon Network", "US | Kids"), event("Looney Tunes", 5, 30), isLiveGame = false),
    GuideRow(channel(112, "BBC One", "UK | General"), event("Doctor Who", 12, 50), isLiveGame = false),
    GuideRow(channel(118, "Nat Geo Wild", "US | Documentary"), event("Wild Alaska", 30, 60), isLiveGame = false),
    GuideRow(channel(204, "Sky Sports Main Event", "UK | Sports"), event("Premier League: Arsenal v Chelsea", 25, 120), isLiveGame = true),
)

// ---- Mock screens (same building blocks as the real ones, fed sample data) ----

@Composable
private fun Screen(content: @Composable () -> Unit) {
    IptvTheme {
        Box(Modifier.fillMaxSize().background(Cabinet)) { content() }
    }
}

/** Gives [requester] focus after the first frame, so the shot shows the focus treatment. */
@Composable
private fun FocusOnStart(requester: FocusRequester) {
    LaunchedEffect(Unit) { runCatching { requester.requestFocus() } }
}

/** Stands in for live video: a painted sunset over water. */
@Composable
private fun FakePicture(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF233457), Color(0xFFB85A4A), Color(0xFFF2A65A))))
        drawCircle(Color(0xFFFFD08A), radius = size.height * 0.16f, center = Offset(size.width * 0.62f, size.height * 0.62f))
        drawRect(
            Brush.verticalGradient(listOf(Color(0xFF1E5A5C), Color(0xFF0E2A33))),
            topLeft = Offset(0f, size.height * 0.64f),
        )
    }
}

@Composable
private fun GuideMock(selecting: Boolean) {
    val focus = remember { FocusRequester() }
    FocusOnStart(focus)
    Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 24.dp)) {
        if (selecting) SelectHeader(count = 3, onAction = {}, onDone = {})
        else GuideHeader(query = null, onSelect = {}, onOpenSettings = {})
        Spacer(Modifier.height(14.dp))
        RetroTabs(tabs = GuideTab.entries, selected = GuideTab.ALL, label = { it.label }, onSelect = {})
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            Column(Modifier.weight(1f).padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rows.forEachIndexed { index, row ->
                    ChannelRow(
                        row = row,
                        checked = if (selecting) index in setOf(0, 2, 5) else null,
                        onClick = {},
                        onLongClick = null,
                        onFocused = {},
                        onVisible = {},
                        modifier = if (index == 1) Modifier.focusRequester(focus) else Modifier,
                    )
                }
            }
            Column(Modifier.width(340.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ChannelDetails(rows[1], Modifier.weight(1f))
                CrtFrame(Modifier.fillMaxWidth(0.85f).aspectRatio(16f / 9f)) { FakePicture(Modifier.fillMaxSize()) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "CH 105", style = ledStyle(24f))
                    Spacer(Modifier.width(10.dp))
                    Text(text = "TCM Classic Movies", color = Muted)
                }
            }
        }
    }
    if (selecting) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
            LedMessage("Added 3 channels to favorites", Modifier.padding(start = 48.dp, bottom = 24.dp))
        }
    }
}

@Composable
private fun PlayerMock() {
    val focus = remember { FocusRequester() }
    FocusOnStart(focus)
    Box(Modifier.fillMaxSize()) {
        FakePicture(Modifier.fillMaxSize())
        OsdBanner(
            channel = rows[2].channel,
            epgNow = rows[2].nowPlaying,
            epgUpcoming = listOf(event("Citizen Kane", -47, 119), event("Rear Window", -166, 112)),
            isFavorite = true,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        PlayerMenu(
            channelLabel = "CH 105 · TCM Classic Movies",
            firstItemFocus = focus,
            items = listOf(
                PlayerMenuItem(Icons.Outlined.StarBorder, "Remove favorite") {},
                PlayerMenuItem(Icons.Outlined.ClosedCaption, "Captions", state = "ON") {},
                PlayerMenuItem(Icons.Outlined.VisibilityOff, "Hide channel") {},
                PlayerMenuItem(Icons.Outlined.LiveTv, "Channel guide") {},
                PlayerMenuItem(Icons.Outlined.Settings, "Settings") {},
            ),
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun SettingsMock() {
    val focus = remember { FocusRequester() }
    FocusOnStart(focus)
    Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 28.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "Settings", style = MaterialTheme.typography.headlineLarge, color = Amber)
            Spacer(Modifier.weight(1f))
            LedClock()
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            Column(Modifier.width(260.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Account", "Playback", "Captions", "Hidden channels", "Categories").forEach { label ->
                    RailItem(
                        label = label,
                        selected = label == "Captions",
                        onFocused = {},
                        modifier = if (label == "Captions") Modifier.focusRequester(focus) else Modifier,
                    )
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Panel)
                    .padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val prefs = PlayerPreferences(captionsOn = true)
                SectionLabel("Press OK to change")
                OptionRow("Captions", "On") {}
                Hint("Also in the player: hold OK, then Captions.")
                OptionRow("Text size", prefs.captionSize.label) {}
                OptionRow("Background", prefs.captionBackground.label) {}
                Spacer(Modifier.height(12.dp))
                SectionLabel("Preview")
                CaptionPreview(prefs)
            }
        }
    }
}
