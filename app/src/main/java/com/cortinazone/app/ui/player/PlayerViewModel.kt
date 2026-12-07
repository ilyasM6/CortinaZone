package com.cortinazone.app.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cortinazone.app.AppContainer
import com.cortinazone.app.CortinaApp
import com.cortinazone.app.data.ServerRepository
import com.cortinazone.app.domain.model.Channel
import com.cortinazone.app.domain.model.NowPlaying
import com.cortinazone.app.domain.model.StreamRequest
import com.cortinazone.app.domain.model.playableRef
import com.cortinazone.app.domain.provider.ProviderFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface PlayerUiState {
    data object Loading : PlayerUiState
    data class Ready(val request: StreamRequest) : PlayerUiState
    data class Error(val message: String) : PlayerUiState
}

class PlayerViewModel(
    private val servers: ServerRepository,
    private val providers: ProviderFactory,
    private val container: AppContainer,
) : ViewModel() {

    /** Chaîne / film / épisode en cours de lecture. */
    var nowPlaying: NowPlaying? = container.nowPlaying
        private set

    /** Chaînes du bouquet courant : sert à la liste de zapping du lecteur. */
    val queue: List<Channel> = container.liveQueue

    private val _state = MutableStateFlow<PlayerUiState>(PlayerUiState.Loading)
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    init { load() }

    /** Change de chaîne sans quitter le lecteur (liste de zapping). */
    fun playChannel(channel: Channel) {
        val np = NowPlaying(channel.playableRef(), channel.name)
        container.nowPlaying = np
        nowPlaying = np
        load()
    }

    /** (Re)résout le lien de lecture : utile pour Stalker, dont les liens expirent. */
    fun load() {
        _state.value = PlayerUiState.Loading
        viewModelScope.launch {
            val np = nowPlaying
            if (np == null) {
                _state.value = PlayerUiState.Error("Rien à lire")
                return@launch
            }
            val server = servers.servers.value.firstOrNull { it.id == np.ref.serverId }
            if (server == null) {
                _state.value = PlayerUiState.Error("Serveur introuvable")
                return@launch
            }
            providers.create(server).resolveStream(np.ref).fold(
                onSuccess = { _state.value = PlayerUiState.Ready(it) },
                onFailure = { _state.value = PlayerUiState.Error(it.message ?: "Lecture impossible") },
            )
        }
    }

    fun onPlaybackError(message: String) {
        _state.value = PlayerUiState.Error(message)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CortinaApp
                PlayerViewModel(app.container.servers, app.container.providers, app.container)
            }
        }
    }
}
