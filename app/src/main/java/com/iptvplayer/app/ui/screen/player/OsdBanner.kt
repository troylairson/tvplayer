package com.iptvplayer.app.ui.screen.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.iptvplayer.app.domain.model.Channel
import com.iptvplayer.app.domain.model.EpgEvent
import com.iptvplayer.app.ui.components.LedClock
import com.iptvplayer.app.ui.components.SectionLabel
import com.iptvplayer.app.ui.theme.*

@Composable
fun OsdBanner(
    channel: Channel,
    epgNow: EpgEvent?,
    epgUpcoming: List<EpgEvent>,
    isFavorite: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Cabinet.copy(alpha = 0.95f), Cabinet.copy(alpha = 0.0f))
                )
            )
            .padding(start = 48.dp, end = 48.dp, top = 24.dp, bottom = 36.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Cable-box LED display
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Bezel)
                        .border(1.dp, WoodTrim, RoundedCornerShape(6.dp))
                        .padding(horizontal = 14.dp),
                ) {
                    Text(text = "${channel.num}".padStart(3, ' '), style = ledStyle(54f))
                }

                if (channel.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(72.dp, 44.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Panel),
                    )
                }

                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = 26.sp,
                            color = Cream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isFavorite) {
                            Text(text = "  ★", fontSize = 22.sp, color = Amber)
                        }
                        if (channel.countryCode.isNotBlank()) {
                            Text(text = "  " + channel.countryCode.uppercase().countryFlag(), fontSize = 22.sp)
                        }
                    }
                    if (channel.categoryName.isNotBlank()) {
                        Text(text = channel.categoryName, style = MaterialTheme.typography.bodyMedium, color = Muted, maxLines = 1)
                    }
                }

                LedClock(size = 34f)
            }

            // Now playing row
            if (epgNow != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = "NOW", style = ledStyle(22f, Phosphor))
                    Text(
                        text = epgNow.title,
                        fontSize = 19.sp,
                        color = Cream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(text = "${epgNow.minutesRemaining}m left", style = ledStyle(22f, Muted).copy(shadow = null))
                }

                LinearProgressIndicator(
                    progress = { epgNow.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = Phosphor,
                    trackColor = Cream.copy(alpha = 0.15f),
                )
            } else {
                Text(text = "No program info", style = MaterialTheme.typography.bodyMedium, color = Muted)
            }

            // 3-hour EPG timeline
            EpgTimeline(
                currentEvent = epgNow,
                upcomingEvents = epgUpcoming,
                modifier = Modifier.fillMaxWidth(),
            )

            SectionLabel("Hold OK for options", color = Muted.copy(alpha = 0.7f))
        }
    }
}

/** Convert 2-letter ISO country code to flag emoji. */
private fun String.countryFlag(): String {
    if (length < 2) return this
    val code = this.uppercase().take(2)
    return code.map { char ->
        Character.toCodePoint('\uD83C', (char.code - 'A'.code + 0xDDE6).toChar())
    }.joinToString("") { String(Character.toChars(it)) }
}
