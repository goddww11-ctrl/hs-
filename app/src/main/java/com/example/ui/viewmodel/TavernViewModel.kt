package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CustomDeck
import com.example.data.MatchRecord
import com.example.data.PlayerProfile
import com.example.data.TavernDataSource
import com.example.game.engine.BattleState
import com.example.game.engine.MatchMode
import com.example.game.engine.MatchWinner
import com.example.game.model.CardCatalog
import com.example.game.model.CardDefinition
import com.example.game.model.HeroClass
import com.example.game.model.PresetDeck
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class TavernViewModel(
    private val repository: TavernDataSource,
    private val currentUserId: String,
    private val userDisplayName: String?
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val profileState: StateFlow<UiState<PlayerProfile?>> = repository.observeProfile(currentUserId)
        .map<PlayerProfile?, UiState<PlayerProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Не удалось загрузить профиль"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val decksState: StateFlow<UiState<List<CustomDeck>>> = repository.observeDecks(currentUserId)
        .map<List<CustomDeck>, UiState<List<CustomDeck>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing decks", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Не удалось загрузить колоды"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val matchHistoryState: StateFlow<UiState<List<MatchRecord>>> = repository.observeMatchHistory(currentUserId)
        .map<List<MatchRecord>, UiState<List<MatchRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing match history", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Не удалось загрузить историю боёв"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(userDisplayName)
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun selectHeroAndStarterDeck(heroClass: HeroClass) {
        viewModelScope.launch {
            val defaultPreset = CardCatalog.presetDecksFor(heroClass).firstOrNull()?.id
                ?: "starter_${heroClass.name.lowercase()}"
            val result = repository.selectHeroAndDeck(heroClass, defaultPreset)
            result.onFailure {
                _feedbackMessage.value = "Не удалось сменить героя: ${it.localizedMessage}"
            }
        }
    }

    fun selectPresetDeck(preset: PresetDeck) {
        viewModelScope.launch {
            val result = repository.selectHeroAndDeck(preset.heroClass, preset.id)
            result.onSuccess {
                _feedbackMessage.value = "Выбрана колода «${preset.nameRu}»"
            }.onFailure {
                _feedbackMessage.value = "Не удалось выбрать колоду: ${it.localizedMessage}"
            }
        }
    }

    fun selectCustomDeck(deck: CustomDeck) {
        viewModelScope.launch {
            val result = repository.selectHeroAndDeck(deck.hero, deck.id)
            result.onSuccess {
                _feedbackMessage.value = "Выбрана колода «${deck.name}»"
            }.onFailure {
                _feedbackMessage.value = "Ошибка выбора колоды: ${it.localizedMessage}"
            }
        }
    }

    fun saveCustomDeck(deckId: String?, name: String, heroClass: HeroClass, cardIds: List<String>) {
        viewModelScope.launch {
            val result = repository.saveDeck(deckId, name, heroClass, cardIds)
            result.onSuccess { savedId ->
                repository.selectHeroAndDeck(heroClass, savedId)
                _feedbackMessage.value = "Колода «${name.trim()}» сохранена!"
            }.onFailure {
                _feedbackMessage.value = "Ошибка сохранения: ${it.localizedMessage}"
            }
        }
    }

    fun deleteCustomDeck(deck: CustomDeck) {
        viewModelScope.launch {
            val result = repository.deleteDeck(deck.id)
            result.onSuccess {
                val profile = (profileState.value as? UiState.Success)?.data
                if (profile?.selectedDeckId == deck.id) {
                    val fallbackHero = profile.heroClass
                    repository.selectHeroAndDeck(fallbackHero, "starter_${fallbackHero.name.lowercase()}")
                }
                _feedbackMessage.value = "Колода «${deck.name}» удалена"
            }.onFailure {
                _feedbackMessage.value = "Не удалось удалить колоду: ${it.localizedMessage}"
            }
        }
    }

    fun craftCard(card: CardDefinition) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val cost = card.rarity.craftCost.toLong()
        if (card.id in profile.unlockedCardIds) {
            _feedbackMessage.value = "Эта карта уже в вашей коллекции"
            return
        }
        if (profile.gold < cost) {
            _feedbackMessage.value = "Нужно $cost золота (у вас ${profile.gold})"
            return
        }
        viewModelScope.launch {
            val result = repository.craftCard(card.id, cost, profile)
            result.onSuccess {
                _feedbackMessage.value = "Карта «${card.nameRu}» создана!"
            }.onFailure {
                _feedbackMessage.value = "Ошибка создания карты: ${it.localizedMessage}"
            }
        }
    }

    fun recordBattleResult(state: BattleState) {
        val profile = (profileState.value as? UiState.Success)?.data
        val won = state.winner == MatchWinner.PLAYER
        viewModelScope.launch {
            repository.recordMatchOutcome(
                currentProfile = profile,
                heroClass = state.player.heroClass,
                opponentName = state.enemy.nameRu,
                opponentClass = state.enemy.heroClass,
                mode = if (state.mode == MatchMode.CAMPAIGN) "CAMPAIGN" else "DUEL",
                won = won,
                turns = state.turnNumber,
                damageDealt = state.totalDamageDealt,
                goldEarned = state.goldEarned,
                bossId = state.bossId
            )
        }
    }

    fun resolveActiveDeckCards(profile: PlayerProfile?, decks: List<CustomDeck>): Pair<HeroClass, List<String>> {
        val selectedHero = profile?.heroClass ?: HeroClass.WARRIOR
        val selectedDeckId = profile?.selectedDeckId ?: ""
        val customDeck = decks.firstOrNull { it.id == selectedDeckId }
        if (customDeck != null && customDeck.cardIds.isNotEmpty()) {
            return customDeck.hero to customDeck.cardIds
        }
        val presetDeck = CardCatalog.presetDeckById(selectedDeckId)
        if (presetDeck != null && presetDeck.heroClass == selectedHero) {
            return presetDeck.heroClass to presetDeck.cardIds
        }
        val fallbackPreset = CardCatalog.presetDecksFor(selectedHero).firstOrNull()
        return if (fallbackPreset != null) {
            fallbackPreset.heroClass to fallbackPreset.cardIds
        } else {
            selectedHero to CardCatalog.starterDeckFor(selectedHero)
        }
    }

    private companion object {
        const val TAG = "TavernVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
