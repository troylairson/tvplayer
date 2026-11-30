package com.iptvplayer.app.ui.screen.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.iptvplayer.app.ui.components.SectionLabel
import com.iptvplayer.app.ui.theme.*

data class PlayerMenuItem(
    val icon: ImageVector,
    val label: String,
    /** Current state in LED type under the label, e.g. "ON". */
    val state: String? = null,
    val onClick: () -> Unit,
)

private val TileShape = RoundedCornerShape(10.dp)

/**
 * The hold-OK menu: a row of cable-box buttons along the bottom of the picture.
 * Left/Right moves between them, OK activates, Back closes (handled by the screen).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PlayerMenu(
    channelLabel: String,
    items: List<PlayerMenuItem>,
    firstItemFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Cabinet.copy(alpha = 0.96f))))
            .padding(start = 48.dp, end = 48.dp, top = 48.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionLabel(channelLabel, color = Amber)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items.forEachIndexed { index, item ->
                Surface(
                    onClick = item.onClick,
                    modifier = Modifier
                        .size(width = 168.dp, height = 112.dp)
                        .then(if (index == 0) Modifier.focusRequester(firstItemFocus) else Modifier),
                    shape = ClickableSurfaceDefaults.shape(shape = TileShape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = Panel,
                        contentColor = Cream,
                        focusedContainerColor = Amber,
                        focusedContentColor = Cabinet,
                        pressedContainerColor = Amber,
                        pressedContentColor = Cabinet,
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(BorderStroke(1.dp, WoodTrim), shape = TileShape),
                    ),
                    glow = ClickableSurfaceDefaults.glow(
                        focusedGlow = Glow(elevationColor = Amber.copy(alpha = 0.45f), elevation = 12.dp),
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(imageVector = item.icon, contentDescription = null, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                        item.state?.let {
                            Text(text = it, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
