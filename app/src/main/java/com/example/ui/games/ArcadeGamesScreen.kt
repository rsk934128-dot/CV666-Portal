package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserProfile
import com.example.ui.ArcadeGameType
import kotlinx.coroutines.launch
import kotlin.random.Random

private val WHEEL_PRIZES = listOf(10L, 25L, 50L, 15L, 100L, 20L, 75L, 30L)
private val TREASURE_POOL = listOf(15L, 30L, 60L, 100L, 20L, 45L)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArcadeGamesScreen(
    activeGame: ArcadeGameType,
    userProfile: UserProfile?,
    onSelectGame: (ArcadeGameType) -> Unit,
    onRewardEarned: (coins: Long, score: Long) -> Unit,
    onBackToLobby: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBackToLobby()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("arcade_games_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBackToLobby,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("arcade_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                    Text(
                        text = stringResource(R.string.arcade_section_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${userProfile?.walletBalance ?: 0L} Coins",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "${userProfile?.totalScore ?: 0L} Pts",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArcadeGameType.entries.forEach { game ->
                    val labelRes = when (game) {
                        ArcadeGameType.LUCKY_WHEEL -> R.string.game_lucky_wheel_title
                        ArcadeGameType.DICE_CLASH -> R.string.game_dice_clash_title
                        ArcadeGameType.TREASURE_PICK -> R.string.game_treasure_pick_title
                    }
                    FilterChip(
                        selected = activeGame == game,
                        onClick = { onSelectGame(game) },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.testTag("arcade_tab_${game.name.lowercase()}")
                    )
                }
            }
        }

        item {
            when (activeGame) {
                ArcadeGameType.LUCKY_WHEEL -> LuckyWheelPanel(onRewardEarned = onRewardEarned)
                ArcadeGameType.DICE_CLASH -> DiceClashPanel(onRewardEarned = onRewardEarned)
                ArcadeGameType.TREASURE_PICK -> TreasurePickPanel(onRewardEarned = onRewardEarned)
            }
        }
    }
}

@Composable
private fun LuckyWheelPanel(
    onRewardEarned: (coins: Long, score: Long) -> Unit
) {
    val rotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var lastWin by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lucky_wheel_card"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, outlineColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.game_lucky_wheel_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.game_lucky_wheel_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Box(
                modifier = Modifier.size(236.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val diameter = size.minDimension - 16.dp.toPx()
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val sweep = 360f / WHEEL_PRIZES.size
                    val sliceColors = listOf(
                        primaryColor.copy(alpha = 0.85f),
                        surfaceHigh,
                        secondaryColor.copy(alpha = 0.85f),
                        surfaceHigh,
                        tertiaryColor.copy(alpha = 0.85f),
                        surfaceHigh,
                        primaryColor.copy(alpha = 0.65f),
                        secondaryColor.copy(alpha = 0.65f)
                    )

                    rotate(degrees = rotation.value, pivot = center) {
                        WHEEL_PRIZES.forEachIndexed { index, _ ->
                            drawArc(
                                color = sliceColors[index % sliceColors.size],
                                startAngle = -90f + index * sweep,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = topLeft,
                                size = Size(diameter, diameter)
                            )
                            drawArc(
                                color = outlineColor,
                                startAngle = -90f + index * sweep,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = topLeft,
                                size = Size(diameter, diameter),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }

                    // Pointer triangle at top center
                    val pointer = Path().apply {
                        moveTo(center.x, 20.dp.toPx())
                        lineTo(center.x - 10.dp.toPx(), 2.dp.toPx())
                        lineTo(center.x + 10.dp.toPx(), 2.dp.toPx())
                        close()
                    }
                    drawPath(path = pointer, color = Color.White)
                }

                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(2.dp, primaryColor),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = lastWin?.let { "+$it" } ?: "CV666",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        )
                    }
                }
            }

            lastWin?.let { reward ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.arcade_win_banner, reward, reward + 15L),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Button(
                onClick = {
                    if (isSpinning) return@Button
                    isSpinning = true
                    scope.launch {
                        val winningIndex = Random.nextInt(WHEEL_PRIZES.size)
                        val sweep = 360f / WHEEL_PRIZES.size
                        val extraTurns = 360f * 5
                        val targetSliceCenter = -(winningIndex * sweep + sweep / 2f)
                        val currentMod = rotation.value % 360f
                        val targetAngle = rotation.value - currentMod + extraTurns + targetSliceCenter
                        rotation.animateTo(
                            targetValue = targetAngle,
                            animationSpec = tween(durationMillis = 2200, easing = FastOutSlowInEasing)
                        )
                        val coins = WHEEL_PRIZES[winningIndex]
                        lastWin = coins
                        onRewardEarned(coins, coins + 15L)
                        isSpinning = false
                    }
                },
                enabled = !isSpinning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("spin_wheel_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stars,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(
                        if (isSpinning) R.string.arcade_spinning else R.string.arcade_spin_button
                    )
                )
            }
        }
    }
}

private enum class DicePick {
    LOW,
    SEVEN,
    HIGH
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiceClashPanel(
    onRewardEarned: (coins: Long, score: Long) -> Unit
) {
    var selectedPick by remember { mutableStateOf(DicePick.HIGH) }
    var dieA by remember { mutableIntStateOf(4) }
    var dieB by remember { mutableIntStateOf(5) }
    var resultBanner by remember { mutableStateOf<String?>(null) }
    var lastWon by remember { mutableStateOf(false) }
    val bounce = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val winTemplate = stringResource(R.string.arcade_win_banner, 45L, 60L)
    val luckyWinTemplate = stringResource(R.string.arcade_win_banner, 90L, 120L)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dice_clash_card"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.game_dice_clash_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.game_dice_clash_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.scale(bounce.value)
            ) {
                DiceFaceBox(value = dieA)
                DiceFaceBox(value = dieB)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DicePick.entries.forEach { pick ->
                    val labelRes = when (pick) {
                        DicePick.LOW -> R.string.arcade_dice_low
                        DicePick.SEVEN -> R.string.arcade_dice_seven
                        DicePick.HIGH -> R.string.arcade_dice_high
                    }
                    FilterChip(
                        selected = selectedPick == pick,
                        onClick = { selectedPick = pick },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.testTag("dice_pick_${pick.name.lowercase()}")
                    )
                }
            }

            resultBanner?.let { text ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (lastWon) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (lastWon) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val rollA = Random.nextInt(1, 7)
                    val rollB = Random.nextInt(1, 7)
                    val sum = rollA + rollB
                    dieA = rollA
                    dieB = rollB

                    val won = when (selectedPick) {
                        DicePick.LOW -> sum in 2..6
                        DicePick.SEVEN -> sum == 7
                        DicePick.HIGH -> sum in 8..12
                    }
                    lastWon = won
                    if (won) {
                        val coins = if (selectedPick == DicePick.SEVEN) 90L else 45L
                        val score = if (selectedPick == DicePick.SEVEN) 120L else 60L
                        resultBanner = if (selectedPick == DicePick.SEVEN) luckyWinTemplate else winTemplate
                        onRewardEarned(coins, score)
                    } else {
                        resultBanner = context.getString(R.string.arcade_try_again_banner, sum, 5L)
                        onRewardEarned(0L, 5L)
                    }

                    scope.launch {
                        bounce.snapTo(1.16f)
                        bounce.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("roll_dice_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = Icons.Rounded.Casino,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.arcade_roll_dice_button))
            }
        }
    }
}

@Composable
private fun DiceFaceBox(value: Int) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
        modifier = Modifier.size(72.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun TreasurePickPanel(
    onRewardEarned: (coins: Long, score: Long) -> Unit
) {
    var shuffledPrizes by remember { mutableStateOf(TREASURE_POOL.shuffled()) }
    var pickedIndex by remember { mutableStateOf<Int?>(null) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("treasure_pick_card"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.game_treasure_pick_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.arcade_pick_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (row in 0 until 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (col in 0 until 3) {
                            val index = row * 3 + col
                            val revealed = pickedIndex != null
                            val isChosen = pickedIndex == index
                            val prize = shuffledPrizes[index]
                            Card(
                                onClick = {
                                    if (pickedIndex == null) {
                                        pickedIndex = index
                                        onRewardEarned(prize, prize + 20L)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(84.dp)
                                    .testTag("treasure_card_$index"),
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = when {
                                        isChosen -> MaterialTheme.colorScheme.primaryContainer
                                        revealed -> MaterialTheme.colorScheme.surfaceContainerLow
                                        else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                    }
                                ),
                                border = BorderStroke(
                                    width = if (isChosen) 2.dp else 1.dp,
                                    color = if (isChosen) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (revealed) {
                                        Text(
                                            text = "+$prize",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = if (isChosen) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Style,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            pickedIndex?.let { index ->
                val prize = shuffledPrizes[index]
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.arcade_win_banner, prize, prize + 20L),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    shuffledPrizes = TREASURE_POOL.shuffled()
                    pickedIndex = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("shuffle_treasure_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.arcade_new_round_button))
            }
        }
    }
}
