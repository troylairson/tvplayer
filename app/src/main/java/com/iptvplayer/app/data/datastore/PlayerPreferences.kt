package com.iptvplayer.app.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.playerDataStore: DataStore<Preferences> by preferencesDataStore("player_preferences")

enum class StreamFormat(val extension: String, val label: String) {
    HLS("m3u8", "HLS (.m3u8)"),
    MPEG_TS("ts", "MPEG-TS (.ts)"),
}

enum class StartScreen(val label: String) {
    GUIDE("Channel guide"),
    LAST_CHANNEL("Last channel watched"),
}

enum class CaptionSize(val label: String, val scale: Float) {
    SMALL("Small", 0.8f),
    MEDIUM("Medium", 1f),
    LARGE("Large", 1.3f),
    EXTRA_LARGE("Extra large", 1.6f),
}

enum class CaptionBackground(val label: String) {
    OUTLINE("Outlined text"),
    BOX("Black box"),
}

data class PlayerPreferences(
    val streamFormat: StreamFormat = StreamFormat.HLS,
    val startScreen: StartScreen = StartScreen.GUIDE,
    /** Toggled from the player's hold-OK menu and remembered between channels and launches. */
    val captionsOn: Boolean = false,
    val captionSize: CaptionSize = CaptionSize.MEDIUM,
    val captionBackground: CaptionBackground = CaptionBackground.BOX,
)

private val KEY_STREAM_FORMAT      = stringPreferencesKey("stream_format")
private val KEY_START_SCREEN       = stringPreferencesKey("start_screen")
private val KEY_CAPTIONS_ON        = booleanPreferencesKey("captions_on")
private val KEY_CAPTION_SIZE       = stringPreferencesKey("caption_size")
private val KEY_CAPTION_BACKGROUND = stringPreferencesKey("caption_background")

@Singleton
class PlayerPreferencesStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val store = context.playerDataStore

    val preferences: Flow<PlayerPreferences> = store.data.map { it.toPlayerPreferences() }

    suspend fun update(transform: (PlayerPreferences) -> PlayerPreferences) {
        store.edit { prefs ->
            val next = transform(prefs.toPlayerPreferences())
            prefs[KEY_STREAM_FORMAT] = next.streamFormat.name
            prefs[KEY_START_SCREEN] = next.startScreen.name
            prefs[KEY_CAPTIONS_ON] = next.captionsOn
            prefs[KEY_CAPTION_SIZE] = next.captionSize.name
            prefs[KEY_CAPTION_BACKGROUND] = next.captionBackground.name
        }
    }
}

private fun Preferences.toPlayerPreferences(): PlayerPreferences {
    val defaults = PlayerPreferences()
    return PlayerPreferences(
        streamFormat = this[KEY_STREAM_FORMAT].toEnum(defaults.streamFormat),
        startScreen = this[KEY_START_SCREEN].toEnum(defaults.startScreen),
        captionsOn = this[KEY_CAPTIONS_ON] ?: defaults.captionsOn,
        captionSize = this[KEY_CAPTION_SIZE].toEnum(defaults.captionSize),
        captionBackground = this[KEY_CAPTION_BACKGROUND].toEnum(defaults.captionBackground),
    )
}

/** Unknown or missing names (e.g. after an enum is renamed) fall back to the default. */
private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
    this?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

/** The next value in declaration order, wrapping around — for settings rows that cycle on OK. */
inline fun <reified E : Enum<E>> E.next(): E {
    val values = enumValues<E>()
    return values[(ordinal + 1) % values.size]
}
