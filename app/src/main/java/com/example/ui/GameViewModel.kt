package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundManager
import com.example.data.AppDatabase
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class Choice {
    STONE, PAPER, SCISSORS;

    fun beats(other: Choice): Boolean = when (this) {
        STONE -> other == SCISSORS
        PAPER -> other == STONE
        SCISSORS -> other == PAPER
    }
}

enum class PlayState {
    IDLE, COUNTDOWN, REVEAL, RESULT, ENTERING_HIGH_SCORE
}

enum class MatchOutcome {
    WIN, LOSE, DRAW
}

data class GameUiState(
    val playState: PlayState = PlayState.IDLE,
    val countdownText: String = "",
    val playerChoice: Choice? = null,
    val computerChoice: Choice? = null,
    val outcome: MatchOutcome? = null,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0,
    val totalWins: Int = 0,
    val totalLosses: Int = 0,
    val totalDraws: Int = 0,
    val playerName: String = "",
    val hasUnsavedHighScore: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application, viewModelScope)
    private val repository = LeaderboardRepository(database.leaderboardDao())

    val topScores: StateFlow<List<LeaderboardEntry>> = repository.topScores
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null
    
    // Simple offline psychology predictive AI tracker:
    // SPS pattern-seeking analysis:
    // 1. If player won, player is more likely to repeat their winning move.
    // 2. If player lost, player is more likely to play the move that beats what computer just played.
    private var lastPlayerChoice: Choice? = null
    private var lastComputerChoice: Choice? = null
    private var lastOutcome: MatchOutcome? = null

    fun selectMoveAndPlay(choice: Choice) {
        if (_uiState.value.playState != PlayState.IDLE) return
        
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    playState = PlayState.COUNTDOWN,
                    playerChoice = choice,
                    computerChoice = null,
                    outcome = null
                )
            }

            // Play countdown sound & text synchronization
            val countdownSteps = listOf("STONE", "PAPER", "SCISSORS", "SHOOT!")
            for (step in countdownSteps) {
                _uiState.update { it.copy(countdownText = step) }
                SoundManager.playTick()
                delay(350)
            }

            // Decide computer's choice using adaptive game-theory logic
            val compChoice = makeComputerDecision()

            val playerChoiceValue = _uiState.value.playerChoice ?: choice
            val gameOutcome = when {
                playerChoiceValue == compChoice -> MatchOutcome.DRAW
                playerChoiceValue.beats(compChoice) -> MatchOutcome.WIN
                else -> MatchOutcome.LOSE
            }

            // Reveal phase
            _uiState.update {
                it.copy(
                    playState = PlayState.REVEAL,
                    computerChoice = compChoice,
                    outcome = gameOutcome
                )
            }
            delay(1000)

            // Result and score recording
            _uiState.update { state ->
                val nextWins = if (gameOutcome == MatchOutcome.WIN) state.totalWins + 1 else state.totalWins
                val nextLosses = if (gameOutcome == MatchOutcome.LOSE) state.totalLosses + 1 else state.totalLosses
                val nextDraws = if (gameOutcome == MatchOutcome.DRAW) state.totalDraws + 1 else state.totalDraws
                
                val nextStreak = if (gameOutcome == MatchOutcome.WIN) {
                    state.currentStreak + 1
                } else if (gameOutcome == MatchOutcome.DRAW) {
                    state.currentStreak // draw preserves streak
                } else {
                    0 // lose breaks streak
                }

                val nextMaxStreak = maxOf(state.maxStreak, nextStreak)
                val checkHighScore = gameOutcome == MatchOutcome.LOSE && state.currentStreak > 0

                state.copy(
                    playState = if (checkHighScore) PlayState.ENTERING_HIGH_SCORE else PlayState.RESULT,
                    currentStreak = nextStreak,
                    maxStreak = nextMaxStreak,
                    totalWins = nextWins,
                    totalLosses = nextLosses,
                    totalDraws = nextDraws,
                    hasUnsavedHighScore = checkHighScore
                )
            }

            // Update AI history tracker
            lastPlayerChoice = playerChoiceValue
            lastComputerChoice = compChoice
            lastOutcome = gameOutcome

            // Trigger corresponding dynamic synth sound effects
            when (gameOutcome) {
                MatchOutcome.WIN -> SoundManager.playWin()
                MatchOutcome.LOSE -> {
                    if (_uiState.value.playState != PlayState.ENTERING_HIGH_SCORE) {
                        SoundManager.playLose()
                    }
                }
                MatchOutcome.DRAW -> SoundManager.playDraw()
            }
        }
    }

    private fun makeComputerDecision(): Choice {
        val player = lastPlayerChoice
        val comp = lastComputerChoice
        val outcome = lastOutcome

        // 35% chance to play smart, 65% standard randomness to make it fun and unpredictable
        if (player != null && comp != null && outcome != null && Random.nextInt(100) < 45) {
            return when (outcome) {
                MatchOutcome.WIN -> {
                    // Player won: they are likely to repeat their last move.
                    // To beat it, computer chooses the move that beats player's last move.
                    when (player) {
                        Choice.STONE -> Choice.PAPER
                        Choice.PAPER -> Choice.SCISSORS
                        Choice.SCISSORS -> Choice.STONE
                    }
                }
                MatchOutcome.LOSE -> {
                    // Player lost: they are likely to switch to the move that beats computer's last move.
                    // For example: if comp played Paper and player played Rock, player lost.
                    // Player is likely to switch to Scissors (which beats Paper).
                    // Computer should play Rock to beat that predicted Scissors move.
                    val predictedPlayerMove = when (comp) {
                        Choice.STONE -> Choice.PAPER
                        Choice.PAPER -> Choice.SCISSORS
                        Choice.SCISSORS -> Choice.STONE
                    }
                    when (predictedPlayerMove) {
                        Choice.STONE -> Choice.PAPER
                        Choice.PAPER -> Choice.SCISSORS
                        Choice.SCISSORS -> Choice.STONE
                    }
                }
                MatchOutcome.DRAW -> {
                    // Draw: players often change to beat what they just tied with.
                    // Choose randomly to avoid patterns.
                    Choice.entries.random()
                }
            }
        }
        return Choice.entries.random()
    }

    fun submitHighScore(playerNameInput: String) {
        val nameToSave = playerNameInput.trim().ifEmpty { "Anonymous Player" }
        val scoreToSave = _uiState.value.currentStreak.coerceAtLeast(_uiState.value.maxStreak)
        
        viewModelScope.launch {
            repository.insert(
                LeaderboardEntry(
                    playerName = nameToSave,
                    score = scoreToSave,
                    wins = _uiState.value.totalWins,
                    losses = _uiState.value.totalLosses,
                    draws = _uiState.value.totalDraws
                )
            )
            _uiState.update {
                it.copy(
                    playState = PlayState.RESULT,
                    playerName = nameToSave,
                    hasUnsavedHighScore = false
                )
            }
            SoundManager.playWin() // Celebratory tone
        }
    }

    fun skipHighScore() {
        _uiState.update {
            it.copy(
                playState = PlayState.RESULT,
                hasUnsavedHighScore = false
            )
        }
        SoundManager.playLose() // Trigger final lose sound after skipping
    }

    fun resetMatch() {
        SoundManager.playClick()
        _uiState.update {
            it.copy(
                playState = PlayState.IDLE,
                playerChoice = null,
                computerChoice = null,
                outcome = null
            )
        }
    }

    fun updatePlayerNameInput(name: String) {
        _uiState.update { it.copy(playerName = name) }
    }

    fun clearScores() {
        SoundManager.playClick()
        viewModelScope.launch {
            repository.clear()
        }
    }
}
