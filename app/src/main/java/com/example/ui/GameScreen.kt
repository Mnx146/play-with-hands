package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundManager
import com.example.data.LeaderboardEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

// Theme Palette
val CyanNeon = Color(0xFF60A5FA) // BlueAccent
val PinkNeon = Color(0xFFF43F5E) // RoseAccent
val AmberNeon = Color(0xFFF59E0B) // AmberAccent
val DarkPurpleBg = Color(0xFF0D0D12) // Slate Black Background
val DarkPurpleSurface = Color(0xFF161622) // Premium Dark Card Surface
val LightPurpleAccent = Color(0x1EFFFFFF) // Subtle border

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val topScores by viewModel.topScores.collectAsState()
    var isLeaderboardExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            DarkPurpleBg,
                            Color(0xFF06060A)
                        )
                    )
                )
                // Ambient Radial Glow from the Immersive UI design mockup
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF6366F1).copy(alpha = 0.08f), Color.Transparent)
                    ),
                    radius = size.width * 0.7f,
                    center = Offset(size.width * 0.5f, size.height * 0.5f)
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Confetti overlay on Win
        if (uiState.playState == PlayState.RESULT && uiState.outcome == MatchOutcome.WIN) {
            ConfettiEffect()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Title
            HeaderSection()

            // Main Score Board Card
            ScoreBoardCard(uiState = uiState)

            // Dynamic Action Board based on Play State
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when (uiState.playState) {
                    PlayState.IDLE -> {
                        MoveSelectionLayout(
                            onChoiceSelected = { choice ->
                                SoundManager.playClick()
                                viewModel.selectMoveAndPlay(choice)
                            }
                        )
                    }
                    PlayState.COUNTDOWN -> {
                        CountdownLayout(text = uiState.countdownText)
                    }
                    PlayState.REVEAL, PlayState.RESULT -> {
                        RevealOutcomeLayout(
                            uiState = uiState,
                            onPlayAgainClicked = { viewModel.resetMatch() }
                        )
                    }
                    PlayState.ENTERING_HIGH_SCORE -> {
                        HighScoreEntryLayout(
                            uiState = uiState,
                            onNameChanged = { viewModel.updatePlayerNameInput(it) },
                            onSubmit = { viewModel.submitHighScore(uiState.playerName) },
                            onSkip = { viewModel.skipHighScore() }
                        )
                    }
                }
            }

            // Bottom Leaderboard Row Toggle Button
            LeaderboardToggleButton(
                isExpanded = isLeaderboardExpanded,
                onClick = {
                    SoundManager.playClick()
                    isLeaderboardExpanded = !isLeaderboardExpanded
                }
            )

            // Animated Leaderboard Bottom Panel
            AnimatedVisibility(
                visible = isLeaderboardExpanded,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut() + scaleOut(targetScale = 0.92f)
            ) {
                LeaderboardPanel(
                    scores = topScores,
                    onClearClicked = { viewModel.clearScores() }
                )
            }
        }
    }
}

@Composable
fun HeaderSection() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Esports gamepad container with subtle indigo glow
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF6366F1).copy(alpha = 0.15f))
                    .border(1.dp, Color(0xFF6366F1).copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SportsEsports,
                    contentDescription = "Roshambo",
                    tint = Color(0xFF818CF8),
                    modifier = Modifier.size(24.dp)
                )
            }

            Column {
                Text(
                    text = "Roshambo AI",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    color = Color.White
                )
                Text(
                    text = "OFFLINE MODE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    ),
                    color = Color(0xFF818CF8).copy(alpha = 0.8f)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable { SoundManager.playClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Settings",
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun ScoreBoardCard(uiState: GameUiState) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF6366F1).copy(alpha = 0.08f)),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScoreItem(label = "YOU", value = "${uiState.totalWins}", color = Color.White)

                Box(
                    modifier = Modifier
                        .background(Color(0xFF6366F1), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "VS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = Color.White
                    )
                }

                ScoreItem(label = "COMPUTER", value = "${uiState.totalLosses}", color = Color.White)
            }

            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.05f))
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "CURRENT STREAK: ",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "${uiState.currentStreak}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                        color = CyanNeon
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "BEST STREAK: ",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "${uiState.maxStreak}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                        color = AmberNeon
                    )
                }
            }
        }
    }
}

@Composable
fun ScoreItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            ),
            color = Color.White.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif
            ),
            color = color
        )
    }
}

@Composable
fun DividerVertical() {
    Box(
        modifier = Modifier
            .height(36.dp)
            .width(1.dp)
            .background(LightPurpleAccent)
    )
}

@Composable
fun WaitingComputerPlaceholder() {
    val infiniteTransition = rememberInfiniteTransition(label = "PulseTransition")

    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseAlpha"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(bottom = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(Color(0xFF1E293B).copy(alpha = 0.4f))
                .border(1.5.dp, Color.White.copy(alpha = 0.08f * pulseAlpha), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "🤖",
                fontSize = 38.sp,
                modifier = Modifier.graphicsLayer(alpha = pulseAlpha)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Waiting for you...",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = Color.White.copy(alpha = 0.5f)
        )
    }
}

@Composable
fun MoveSelectionLayout(onChoiceSelected: (Choice) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(16.dp)
    ) {
        // Computer is waiting indicator
        WaitingComputerPlaceholder()

        Spacer(modifier = Modifier.height(24.dp))

        // Visual divider from the mockup
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color(0xFF6366F1).copy(alpha = 0.3f), Color.Transparent)
                        )
                    )
            )
            Text(
                text = "CHOOSE WEAPON",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                ),
                color = Color(0xFF818CF8),
                modifier = Modifier
                    .background(DarkPurpleBg)
                    .padding(horizontal = 12.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ChoiceButton(
                emoji = "✊",
                label = "ROCK",
                color = AmberNeon,
                testTag = "stone_button",
                onClick = { onChoiceSelected(Choice.STONE) },
                modifier = Modifier.weight(1f)
            )
            ChoiceButton(
                emoji = "✋",
                label = "PAPER",
                color = CyanNeon,
                testTag = "paper_button",
                onClick = { onChoiceSelected(Choice.PAPER) },
                modifier = Modifier.weight(1f)
            )
            ChoiceButton(
                emoji = "✌️",
                label = "SCISSORS",
                color = PinkNeon,
                testTag = "scissors_button",
                onClick = { onChoiceSelected(Choice.SCISSORS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ChoiceButton(
    emoji: String,
    label: String,
    color: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .aspectRatio(1f)
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(24.dp))
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1E293B),
                            Color(0xFF0F172A)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(4.dp)
            ) {
                Text(
                    text = emoji,
                    fontSize = 32.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = color
                )
            }
        }
    }
}

@Composable
fun CountdownLayout(text: String) {
    val infiniteTransition = rememberInfiniteTransition(label = "ShakeTransition")

    // Playful 120ms shake effect of battle hands
    val shakeRotation by infiniteTransition.animateFloat(
        initialValue = -12f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(110, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "HandShake"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Player shake fist
            Text(
                text = "✊",
                fontSize = 72.sp,
                modifier = Modifier
                    .scale(scaleX = -1f, scaleY = 1f)
                    .graphicsLayer(rotationZ = shakeRotation)
            )
            Text(
                text = "VS",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black
                ),
                color = Color(0xFF6366F1)
            )
            // Computer shake fist
            Text(
                text = "✊",
                fontSize = 72.sp,
                modifier = Modifier.graphicsLayer(rotationZ = -shakeRotation)
            )
        }

        Spacer(modifier = Modifier.height(36.dp))

        // Pulse scale of the countdown word
        val pulseScale by animateFloatAsState(
            targetValue = 1.3f,
            animationSpec = repeatable(
                iterations = 4,
                animation = tween(350, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "TextPulse"
        )

        Text(
            text = text,
            style = MaterialTheme.typography.displayMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black
            ),
            color = AmberNeon,
            modifier = Modifier.scale(pulseScale)
        )
    }
}

@Composable
fun RevealOutcomeLayout(
    uiState: GameUiState,
    onPlayAgainClicked: () -> Unit
) {
    val playerEmoji = when (uiState.playerChoice) {
        Choice.STONE -> "✊"
        Choice.PAPER -> "✋"
        Choice.SCISSORS -> "✌️"
        null -> ""
    }
    val computerEmoji = when (uiState.computerChoice) {
        Choice.STONE -> "✊"
        Choice.PAPER -> "✋"
        Choice.SCISSORS -> "✌️"
        null -> ""
    }

    val outcomeText = when (uiState.outcome) {
        MatchOutcome.WIN -> "YOU WIN! 🎉"
        MatchOutcome.LOSE -> "YOU LOSE! 💀"
        MatchOutcome.DRAW -> "IT'S A DRAW! 🤝"
        null -> ""
    }

    val outcomeColor = when (uiState.outcome) {
        MatchOutcome.WIN -> Color(0xFF818CF8) // Warm indigo win
        MatchOutcome.LOSE -> PinkNeon
        MatchOutcome.DRAW -> AmberNeon
        null -> Color.White
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Player Choice Card
            RevealedCard(title = "YOU", emoji = playerEmoji, color = CyanNeon)

            Text(
                text = "VS",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black
                ),
                color = Color.White.copy(alpha = 0.2f)
            )

            // Computer Choice Card
            RevealedCard(title = "CPU", emoji = computerEmoji, color = PinkNeon)
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Animated outcome text reveal
        if (uiState.playState == PlayState.RESULT) {
            Text(
                text = outcomeText,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                ),
                color = outcomeColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onPlayAgainClicked,
                colors = ButtonDefaults.buttonColors(containerColor = outcomeColor),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .testTag("play_again_button")
                    .height(48.dp)
                    .widthIn(min = 180.dp)
            ) {
                Text(
                    text = "PLAY AGAIN",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun RevealedCard(title: String, emoji: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            ),
            color = color
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(DarkPurpleSurface)
                .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emoji,
                fontSize = 52.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun HighScoreEntryLayout(
    uiState: GameUiState,
    onNameChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onSkip: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(containerColor = DarkPurpleSurface),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "👑 NEW HIGH SCORE! 👑",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                ),
                color = AmberNeon,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "You achieved a streak of ${uiState.currentStreak}! Submit your name to record it on the local global leaderboard.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = uiState.playerName,
                onValueChange = onNameChanged,
                label = { Text("Your Name", color = Color.White.copy(alpha = 0.4f)) },
                textStyle = LocalTextStyle.current.copy(color = Color.White, fontWeight = FontWeight.Bold),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF6366F1),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                    focusedLabelColor = Color(0xFF818CF8)
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                    onSubmit()
                }),
                modifier = Modifier.fillMaxWidth().testTag("name_input_field")
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.testTag("skip_score_button")
                ) {
                    Text(
                        text = "SKIP",
                        color = Color.White.copy(alpha = 0.5f),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Button(
                    onClick = {
                        focusManager.clearFocus()
                        onSubmit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .testTag("submit_score_button")
                        .height(44.dp)
                ) {
                    Text(
                        text = "SAVE SCORE",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black)
                    )
                }
            }
        }
    }
}

@Composable
fun LeaderboardToggleButton(isExpanded: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.03f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isExpanded) Icons.Filled.KeyboardArrowDown else Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = AmberNeon,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isExpanded) "CLOSE LEADERBOARD" else "SHOW GLOBAL LEADERBOARD",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = Color.White
            )
        }
    }
}

@Composable
fun LeaderboardPanel(
    scores: List<LeaderboardEntry>,
    onClearClicked: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .padding(top = 8.dp)
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(containerColor = DarkPurpleSurface),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🏆 GLOBAL LEADERBOARD",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = AmberNeon
                )

                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = PinkNeon,
                    modifier = Modifier
                        .clickable(onClick = onClearClicked)
                        .padding(4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (scores.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No scores registered yet!\nPlay and achieve high streaks to rank.",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(scores) { index, entry ->
                        LeaderboardRow(rank = index + 1, entry = entry)
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardRow(rank: Int, entry: LeaderboardEntry) {
    val rankColor = when (rank) {
        1 -> AmberNeon
        2 -> Color(0xFFC0C0C0) // Silver
        3 -> Color(0xFFCD7F32) // Bronze
        else -> Color.White.copy(alpha = 0.5f)
    }

    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val dateStr = dateFormat.format(Date(entry.timestamp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (rank % 2 == 0) Color.White.copy(alpha = 0.02f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (rank <= 3) rankColor.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f)
                    )
                    .border(
                        1.dp,
                        if (rank <= 3) rankColor.copy(alpha = 0.3f) else Color.Transparent,
                        RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$rank",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = rankColor
                )
            }

            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(
                    text = entry.playerName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$dateStr | W:${entry.wins} L:${entry.losses}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.4f)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Streak: ",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.4f)
            )
            Text(
                text = "${entry.score}",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                ),
                color = CyanNeon
            )
        }
    }
}


@Composable
fun ConfettiEffect() {
    val infiniteTransition = rememberInfiniteTransition(label = "ConfettiTransition")
    val t by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ConfettiProgress"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val colors = listOf(CyanNeon, PinkNeon, AmberNeon, Color.Green, Color.Red, Color.White)
        
        val count = 40
        for (i in 0 until count) {
            val xSeed = (i * 12345.67) % 1.0
            val ySeed = (i * 98765.43) % 1.0
            
            val startX = (xSeed * width).toFloat()
            val speedY = ((0.25f + ySeed * 0.75f) * height).toFloat()
            val currentY = ((t * speedY) % height).toFloat()
            
            val radius = (4 + (i % 5)) * 1.5f
            val color = colors[i % colors.size]
            
            val posX = (startX + sin(t * 2.0 * Math.PI + i) * 45.0).toFloat()

            drawCircle(
                color = color,
                radius = radius,
                center = Offset(posX, currentY),
                alpha = 0.8f
            )
        }
    }
}
