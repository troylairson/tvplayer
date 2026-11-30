package com.iptvplayer.app.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iptvplayer.app.data.datastore.CredentialsStore
import com.iptvplayer.app.data.datastore.PlayerPreferences
import com.iptvplayer.app.data.datastore.PlayerPreferencesStore
import com.iptvplayer.app.data.datastore.XtreamCredentials
import com.iptvplayer.app.data.datastore.next
import com.iptvplayer.app.data.repository.ChannelRepository
import com.iptvplayer.app.data.repository.EpgRepository
import com.iptvplayer.app.domain.model.Category
import com.iptvplayer.app.domain.model.Channel
import com.iptvplayer.app.player.PlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SettingsSection(val label: String) {
    ACCOUNT("Account"),
    PLAYBACK("Playback"),
    CAPTIONS("Captions"),
    HIDDEN_CHANNELS("Hidden channels"),
    CATEGORIES("Categories"),
}

data class SettingsUiState(
    val preferences: PlayerPreferences = PlayerPreferences(),
    val credentials: XtreamCredentials? = null,
    val hiddenChannels: List<Channel> = emptyList(),
    val categories: List<Category> = emptyList(),
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesStore: PlayerPreferencesStore,
    private val channelRepository: ChannelRepository,
    private val epgRepository: EpgRepository,
    private val playerManager: PlayerManager,
    credentialsStore: CredentialsStore,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesStore.preferences,
        credentialsStore.credentials,
        channelRepository.hiddenChannels,
        channelRepository.categories,
    ) { prefs, creds, hidden, categories ->
        SettingsUiState(prefs, creds, hidden, categories.sortedBy { it.name.lowercase() })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    /** Transient status line for Account actions ("Channel list updated"). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    private val _signedOut = MutableStateFlow(false)
    val signedOut: StateFlow<Boolean> = _signedOut

    init {
        // Hidden-channel names and the category list come from the channel list
        viewModelScope.launch { channelRepository.ensureLoaded() }
    }

    private fun updatePrefs(transform: (PlayerPreferences) -> PlayerPreferences) {
        viewModelScope.launch { preferencesStore.update(transform) }
    }

    fun cycleStreamFormat() = updatePrefs { it.copy(streamFormat = it.streamFormat.next()) }
    fun cycleStartScreen() = updatePrefs { it.copy(startScreen = it.startScreen.next()) }
    fun toggleCaptions() = updatePrefs { it.copy(captionsOn = !it.captionsOn) }
    fun cycleCaptionSize() = updatePrefs { it.copy(captionSize = it.captionSize.next()) }
    fun cycleCaptionBackground() = updatePrefs { it.copy(captionBackground = it.captionBackground.next()) }

    fun unhideChannel(streamId: Int) {
        viewModelScope.launch { channelRepository.setHidden(listOf(streamId), hidden = false) }
    }

    fun toggleCategory(category: Category) {
        viewModelScope.launch { channelRepository.setCategoryHidden(category.id, hidden = !category.isHidden) }
    }

    fun refreshChannels() {
        viewModelScope.launch {
            _message.value = "Refreshing channel list…"
            epgRepository.clearCache()
            _message.value = channelRepository.fetchChannels().fold(
                onSuccess = { "Channel list updated" },
                onFailure = { "Couldn't refresh: ${it.message ?: "connection failed"}" },
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            playerManager.reset()
            epgRepository.clearCache()
            channelRepository.signOut()
            _signedOut.value = true
        }
    }
}
