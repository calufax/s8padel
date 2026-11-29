package com.calufax.s8padel.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.calufax.s8padel.domain.Super8Engine
import com.calufax.s8padel.model.RoundSchedule
import com.calufax.s8padel.model.ScheduledMatch
import com.calufax.s8padel.ui.PlayerNameMap
import com.calufax.s8padel.ui.TournamentUiState
import com.calufax.s8padel.ui.components.AppAuthorFooter
import com.calufax.s8padel.ui.theme.Court1AccentDark
import com.calufax.s8padel.ui.theme.Court1AccentLight
import com.calufax.s8padel.ui.theme.Court1ContainerDark
import com.calufax.s8padel.ui.theme.Court1ContainerLight
import com.calufax.s8padel.ui.theme.Court2AccentDark
import com.calufax.s8padel.ui.theme.Court2AccentLight
import com.calufax.s8padel.ui.theme.Court2ContainerDark
import com.calufax.s8padel.ui.theme.Court2ContainerLight
import kotlinx.coroutines.launch

private val ProgressCardShape = RoundedCornerShape(16.dp)
private val RoundCardShape = RoundedCornerShape(18.dp)
private val MatchCardShape = RoundedCornerShape(14.dp)
private val CourtBadgeShape = RoundedCornerShape(6.dp)
private val ScoreBoxShape = RoundedCornerShape(10.dp)
private val PickerTeamShape = RoundedCornerShape(10.dp)
private val ScoreButtonShape = RoundedCornerShape(12.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchesScreen(
    uiState: TournamentUiState,
    onSelectScore: (matchId: Int, teamAGames: Int, teamBGames: Int) -> Unit,
    onClearScore: (matchId: Int) -> Unit,
    onToggleCourtSwap: (round: Int) -> Unit,
    onGoToStandings: () -> Unit,
    onShowAbout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val roundYOffsets = remember { IntArray(Super8Engine.TOTAL_ROUNDS + 1) }
    var editingMatchId by remember { mutableStateOf<Int?>(null) }

    val onMatchSelect = remember {
        { matchId: Int -> editingMatchId = matchId }
    }

    val onRoundJump = remember(scrollState, coroutineScope) {
        { roundNumber: Int ->
            val targetY = roundYOffsets.getOrElse(roundNumber) { 0 }.coerceAtLeast(0)
            coroutineScope.launch {
                scrollState.animateScrollTo(targetY)
            }
            Unit
        }
    }

    val editingMatch = remember(editingMatchId, uiState.rounds) {
        val targetId = editingMatchId ?: return@remember null
        uiState.rounds.firstNotNullOfOrNull { round ->
            round.matches.firstOrNull { it.id == targetId }
        }
    }

    val isDark = isSystemInDarkTheme()
    val court1Accent = if (isDark) Court1AccentDark else Court1AccentLight
    val court1Container = if (isDark) Court1ContainerDark else Court1ContainerLight
    val court2Accent = if (isDark) Court2AccentDark else Court2AccentLight
    val court2Container = if (isDark) Court2ContainerDark else Court2ContainerLight

    // Al ser exactamente 7 rondas fijas (14 partidos), verticalScroll evita componer/descartar
    // tarjetas pesadas en medio de los frames de scroll: desplazamiento 100% GPU a 60/120 FPS.
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TournamentProgressCard(
            completedMatches = uiState.completedMatchesCount,
            activeRound = uiState.activeRoundNumber,
            isCompleted = uiState.isTournamentCompleted,
            onGoToStandings = onGoToStandings
        )

        RoundJumpRow(
            rounds = uiState.rounds,
            activeRound = uiState.activeRoundNumber,
            onRoundClick = onRoundJump
        )

        uiState.rounds.forEach { roundSchedule ->
            key(roundSchedule.round) {
                RoundCard(
                    roundSchedule = roundSchedule,
                    isActiveRound = !uiState.isTournamentCompleted && roundSchedule.round == uiState.activeRoundNumber,
                    playerNames = uiState.playerNames,
                    court1Accent = court1Accent,
                    court1Container = court1Container,
                    court2Accent = court2Accent,
                    court2Container = court2Container,
                    onMatchClick = onMatchSelect,
                    onSwapCourts = onToggleCourtSwap,
                    modifier = Modifier.onGloballyPositioned { coords ->
                        roundYOffsets[roundSchedule.round] = coords.positionInParent().y.toInt()
                    }
                )
            }
        }

        AppAuthorFooter(onClick = onShowAbout)
    }

    if (editingMatch != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editingMatchId = null },
            sheetState = sheetState
        ) {
            ScorePickerSheetContent(
                match = editingMatch,
                playerNames = uiState.playerNames,
                onPickResult = { aGames, bGames ->
                    onSelectScore(editingMatch.id, aGames, bGames)
                    editingMatchId = null
                },
                onClearResult = {
                    onClearScore(editingMatch.id)
                    editingMatchId = null
                }
            )
        }
    }
}

@Composable
private fun TournamentProgressCard(
    completedMatches: Int,
    activeRound: Int,
    isCompleted: Boolean,
    onGoToStandings: () -> Unit
) {
    val progress = completedMatches.toFloat() / Super8Engine.TOTAL_MATCHES.toFloat()
    val containerColor = if (isCompleted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = containerColor, shape = ProgressCardShape)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isCompleted) {
                        "¡Torneo finalizado!"
                    } else {
                        "Ronda en juego: $activeRound de ${Super8Engine.TOTAL_ROUNDS}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCompleted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$completedMatches de ${Super8Engine.TOTAL_MATCHES} partidos cargados · A 4 games",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isCompleted) {
                Button(
                    onClick = onGoToStandings,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver tabla")
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun RoundJumpRow(
    rounds: List<RoundSchedule>,
    activeRound: Int,
    onRoundClick: (Int) -> Unit
) {
    val rowScrollState = rememberScrollState()
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rowScrollState)
    ) {
        rounds.forEach { round ->
            key(round.round) {
                FilterChip(
                    selected = round.round == activeRound,
                    onClick = { onRoundClick(round.round) },
                    label = { Text("R${round.round}") },
                    leadingIcon = if (round.isCompleted) {
                        {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Ronda completada",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun RoundCard(
    roundSchedule: RoundSchedule,
    isActiveRound: Boolean,
    playerNames: PlayerNameMap,
    court1Accent: Color,
    court1Container: Color,
    court2Accent: Color,
    court2Container: Color,
    onMatchClick: (Int) -> Unit,
    onSwapCourts: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val borderWidth = if (isActiveRound) 1.5.dp else 1.dp
    val borderColor = if (isActiveRound) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color = MaterialTheme.colorScheme.surface, shape = RoundCardShape)
            .border(width = borderWidth, color = borderColor, shape = RoundCardShape)
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Ronda ${roundSchedule.round}",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.width(8.dp))
                val statusText = when {
                    roundSchedule.isCompleted -> "Completada"
                    isActiveRound -> "En juego"
                    else -> "Pendiente"
                }
                val badgeContainer = when {
                    roundSchedule.isCompleted -> MaterialTheme.colorScheme.primaryContainer
                    isActiveRound -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val badgeContent = when {
                    roundSchedule.isCompleted -> MaterialTheme.colorScheme.onPrimaryContainer
                    isActiveRound -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .background(color = badgeContainer, shape = CircleShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = statusText,
                        color = badgeContent,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            TextButton(
                onClick = { onSwapCourts(roundSchedule.round) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "Invertir Cancha 1 y Cancha 2",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Canchas",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        roundSchedule.matches.forEachIndexed { index, match ->
            if (index > 0) {
                Spacer(modifier = Modifier.height(10.dp))
            }
            val courtAccent = if (match.effectiveCourt == 1) court1Accent else court2Accent
            val courtBg = if (match.effectiveCourt == 1) court1Container else court2Container
            MatchCourtItem(
                match = match,
                courtAccent = courtAccent,
                courtBg = courtBg,
                playerNames = playerNames,
                onMatchClick = onMatchClick
            )
        }
    }
}

@Composable
private fun MatchCourtItem(
    match: ScheduledMatch,
    courtAccent: Color,
    courtBg: Color,
    playerNames: PlayerNameMap,
    onMatchClick: (Int) -> Unit
) {
    val result = match.result
    val borderColor = if (result != null) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
    }
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MatchCardShape)
            .background(color = surfaceColor, shape = MatchCardShape)
            .border(width = 1.dp, color = borderColor, shape = MatchCardShape)
            .clickable { onMatchClick(match.id) }
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .background(color = courtBg, shape = CourtBadgeShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "CANCHA ${match.effectiveCourt}",
                    color = courtAccent,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                val statusColor = if (result != null) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                }
                Text(
                    text = if (result != null) "Editar resultado" else "Tocar para cargar",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = statusColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        TeamScoreRow(
            slot1 = match.teamA.first,
            name1 = playerNames[match.teamA.first],
            slot2 = match.teamA.second,
            name2 = playerNames[match.teamA.second],
            games = result?.teamAGames,
            isWinner = result?.isTeamAWinner == true
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
        )

        TeamScoreRow(
            slot1 = match.teamB.first,
            name1 = playerNames[match.teamB.first],
            slot2 = match.teamB.second,
            name2 = playerNames[match.teamB.second],
            games = result?.teamBGames,
            isWinner = result?.isTeamBWinner == true
        )
    }
}

@Composable
private fun TeamScoreRow(
    slot1: Int,
    name1: String,
    slot2: Int,
    name2: String,
    games: Int?,
    isWinner: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            PlayerSlotInline(slot = slot1, name = name1, bold = isWinner)
            Spacer(modifier = Modifier.height(3.dp))
            PlayerSlotInline(slot = slot2, name = name2, bold = isWinner)
        }

        Spacer(modifier = Modifier.width(12.dp))

        val scoreBgColor = if (games != null) {
            if (isWinner) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surface
        }

        val scoreTextColor = if (games != null) {
            if (isWinner) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.outline
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .background(color = scoreBgColor, shape = ScoreBoxShape)
        ) {
            Text(
                text = games?.toString() ?: "—",
                style = if (games != null) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                color = scoreTextColor
            )
        }
    }
}

@Composable
private fun PlayerSlotInline(
    slot: Int,
    name: String,
    bold: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .background(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = CircleShape
                )
                .padding(horizontal = 6.dp, vertical = 1.dp)
        ) {
            Text(
                text = "#$slot",
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                style = MaterialTheme.typography.labelSmall
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ScorePickerSheetContent(
    match: ScheduledMatch,
    playerNames: PlayerNameMap,
    onPickResult: (teamAGames: Int, teamBGames: Int) -> Unit,
    onClearResult: () -> Unit
) {
    val teamALabel = "${playerNames[match.teamA.first]} / ${playerNames[match.teamA.second]}"
    val teamBLabel = "${playerNames[match.teamB.first]} / ${playerNames[match.teamB.second]}"
    val current = match.result

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Text(
            text = "Ronda ${match.round} · Cancha ${match.effectiveCourt}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Seleccioná el resultado final",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Partido a 4 games (en 3-3 se juega el 7° game normal y cierra 4-3).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Columna Ganó Pareja A
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = PickerTeamShape
                        )
                        .padding(8.dp)
                ) {
                    Text(
                        text = "GANA PAREJA 1",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = teamALabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                for (loserGames in 0..3) {
                    val isSelected = current?.teamAGames == 4 && current.teamBGames == loserGames
                    ScoreOptionButton(
                        label = "4  -  $loserGames",
                        selected = isSelected,
                        onClick = { onPickResult(4, loserGames) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Columna Ganó Pareja B
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = PickerTeamShape
                        )
                        .padding(8.dp)
                ) {
                    Text(
                        text = "GANA PAREJA 2",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = teamBLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                for (loserGames in 0..3) {
                    val isSelected = current?.teamAGames == loserGames && current.teamBGames == 4
                    ScoreOptionButton(
                        label = "$loserGames  -  4",
                        selected = isSelected,
                        onClick = { onPickResult(loserGames, 4) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        if (current != null) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onClearResult,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Borrar resultado cargado")
            }
        }
    }
}

@Composable
private fun ScoreOptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    if (selected) {
        Button(
            onClick = onClick,
            shape = ScoreButtonShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium
            )
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            shape = ScoreButtonShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
