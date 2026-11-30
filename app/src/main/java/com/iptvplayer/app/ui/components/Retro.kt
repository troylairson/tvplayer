package com.iptvplayer.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.iptvplayer.app.ui.theme.Amber
import com.iptvplayer.app.ui.theme.Bezel
import com.iptvplayer.app.ui.theme.Cabinet
import com.iptvplayer.app.ui.theme.Cream
import com.iptvplayer.app.ui.theme.Muted
import com.iptvplayer.app.ui.theme.Panel
import com.iptvplayer.app.ui.theme.PanelHigh
import com.iptvplayer.app.ui.theme.Phosphor
import com.iptvplayer.app.ui.theme.WoodTrim
import com.iptvplayer.app.ui.theme.ledStyle
import com.iptvplayer.app.util.minuteTicker
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Faint horizontal CRT scanlines drawn over the content. */
fun Modifier.scanlines(alpha: Float = 0.08f, spacing: Dp = 3.dp): Modifier = drawWithContent {
    drawContent()
    val step = spacing.toPx()
    val line = Color.Black.copy(alpha = alpha)
    var y = 0f
    while (y < size.height) {
        drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
}

/**
 * A CRT screen: dark bezel, rounded glass corners, scanlines and a vignette.
 * Used for the guide's live preview and the login screen's picture.
 */
@Composable
fun CrtFrame(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Bezel)
            .padding(7.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black)
                .scanlines(alpha = 0.10f)
                .drawWithContent {
                    drawContent()
                    // Darken the corners like curved glass
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)),
                            center = center,
                            radius = size.maxDimension * 0.72f,
                        )
                    )
                },
            content = content,
        )
    }
}

private val clockFormat = DateTimeFormatter.ofPattern("h:mm a").withZone(ZoneId.systemDefault())

/** Amber LED clock for screen headers. */
@Composable
fun LedClock(modifier: Modifier = Modifier, size: Float = 30f) {
    val now by produceState(initialValue = java.time.Instant.now()) {
        minuteTicker().collect { value = it }
    }
    Text(text = clockFormat.format(now), style = ledStyle(size), modifier = modifier)
}

/** Small uppercase label above a group, e.g. "NOW PLAYING". */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = Muted) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = modifier,
    )
}

private val ButtonShape = RoundedCornerShape(8.dp)

/** Cable-box style button: walnut panel, lights up amber when focused. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun RetroButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        shape = ClickableSurfaceDefaults.shape(shape = ButtonShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Panel,
            contentColor = Cream,
            focusedContainerColor = Amber,
            focusedContentColor = Cabinet,
            pressedContainerColor = Amber,
            pressedContentColor = Cabinet,
            disabledContainerColor = Panel.copy(alpha = 0.5f),
            disabledContentColor = Muted,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, WoodTrim), shape = ButtonShape),
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow(elevationColor = Amber.copy(alpha = 0.5f), elevation = 10.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp).align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * A row of tabs that switch on focus (TV convention). The selected tab reads amber with an
 * LED underline; the focused one gets a raised panel.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun <T> RetroTabs(
    tabs: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    tabModifier: (T) -> Modifier = { Modifier },
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tabs.forEach { tab ->
            val isSelected = tab == selected
            Surface(
                onClick = { onSelect(tab) },
                modifier = tabModifier(tab)
                    .height(40.dp)
                    .onFocusChanged { if (it.isFocused) onSelect(tab) },
                shape = ClickableSurfaceDefaults.shape(shape = ButtonShape),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color.Transparent,
                    contentColor = if (isSelected) Amber else Muted,
                    focusedContainerColor = PanelHigh,
                    focusedContentColor = Amber,
                ),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            ) {
                Box(Modifier.padding(horizontal = 16.dp).align(Alignment.Center)) {
                    Text(text = label(tab), style = ledStyle(24f, if (isSelected) Amber else Muted).copy(shadow = null))
                    if (isSelected) {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(top = 30.dp)
                                .size(width = 24.dp, height = 2.dp)
                                .background(Amber)
                        )
                    }
                }
            }
        }
    }
}

/** A one-line confirmation ("Added 3 to favorites") in LED type on a dark pill. */
@Composable
fun LedMessage(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Cabinet.copy(alpha = 0.92f))
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Text(text = text, style = ledStyle(24f, Phosphor))
    }
}

/** Focus treatment for list rows: transparent at rest, raised panel + phosphor ring when focused. */
@OptIn(ExperimentalTvMaterial3Api::class)
object RetroRowDefaults {
    private val shape = RoundedCornerShape(8.dp)

    @Composable
    fun shape() = ClickableSurfaceDefaults.shape(shape = shape)

    @Composable
    fun colors(selected: Boolean = false) = ClickableSurfaceDefaults.colors(
        containerColor = if (selected) PanelHigh.copy(alpha = 0.6f) else Color.Transparent,
        contentColor = Cream,
        focusedContainerColor = PanelHigh,
        focusedContentColor = Cream,
        pressedContainerColor = PanelHigh,
        pressedContentColor = Cream,
    )

    @Composable
    fun border() = ClickableSurfaceDefaults.border(
        focusedBorder = Border(BorderStroke(2.dp, Phosphor.copy(alpha = 0.8f)), shape = shape),
    )

    @Composable
    fun glow() = ClickableSurfaceDefaults.glow(
        focusedGlow = Glow(elevationColor = Phosphor.copy(alpha = 0.35f), elevation = 8.dp),
    )

    @Composable
    fun scale() = ClickableSurfaceDefaults.scale(focusedScale = 1.015f)
}

/** Placeholder used where nothing else would show: muted centered text. */
@Composable
fun EmptyMessage(text: String, modifier: Modifier = Modifier) {
    Text(text = text, fontSize = 17.sp, color = Muted, modifier = modifier)
}
