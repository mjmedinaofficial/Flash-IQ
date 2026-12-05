package com.example.prelimproject.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import com.example.prelimproject.ui.components.CardImage
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.prelimproject.models.Flashcard
import com.example.prelimproject.models.FlashcardViewModel
import com.example.prelimproject.models.StudyProgressViewModel
import com.example.prelimproject.models.SubjectViewModel
import com.example.prelimproject.models.UserViewModel
import com.example.prelimproject.ui.components.IosEmptyState
import com.example.prelimproject.ui.components.IosIconButton
import com.example.prelimproject.ui.components.IosNavBar
import com.example.prelimproject.ui.components.IosPill
import com.example.prelimproject.ui.components.IosPrimaryButton
import com.example.prelimproject.ui.components.IosProgressBar
import com.example.prelimproject.ui.components.IosProgressRing
import com.example.prelimproject.ui.components.IosTextButton
import com.example.prelimproject.ui.components.IosTintedButton
import com.example.prelimproject.ui.components.pressScale
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosType
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min

/**
 * A Quizlet-style session: flip the card, then sort it.
 * Swipe right (or tap âœ“) for "Know", swipe left (or tap âœ•) for "Still learning".
 */
@Composable
fun StudyScreen(
    subjectId: String,
    mode: String,
    userViewModel: UserViewModel,
    subjectViewModel: SubjectViewModel,
    flashcardViewModel: FlashcardViewModel,
    progress: StudyProgressViewModel,
    onClose: () -> Unit
) {
    val c = Ios.colors
    val user = userViewModel.currentUser
    val uid = user?.id ?: ""
    val subjects by subjectViewModel.subjects.collectAsState()
    val flashcards by flashcardViewModel.flashcards.collectAsState()
    val deckCards = cardsFor(user, flashcards).filter { it.subjectId == subjectId }
    val deckTitle = subjects.firstOrNull { it.id == subjectId }?.title ?: "Study"

    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val screenWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) {
        LocalConfiguration.current.screenWidthDp.dp.toPx()
    }

    // The session's queue is fixed when it starts, so live Firestore updates don't reshuffle it.
    var queue by remember { mutableStateOf<List<Flashcard>?>(null) }
    var index by remember { mutableIntStateOf(0) }
    val knownRound = remember { mutableStateListOf<String>() }
    val learningRound = remember { mutableStateListOf<String>() }
    var showAnswer by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }
    var animating by remember { mutableStateOf(false) }
    val dragX = remember { Animatable(0f) }

    fun startSession(cards: List<Flashcard>) {
        queue = cards
        index = 0
        knownRound.clear()
        learningRound.clear()
        showAnswer = false
        showHint = false
    }

    LaunchedEffect(deckCards.isNotEmpty()) {
        if (queue == null && deckCards.isNotEmpty()) {
            val p = progress.progress(uid)
            val base = when (mode) {
                StudyMode.LEARNING -> deckCards.filter { it.id !in p.known }.ifEmpty { deckCards }
                StudyMode.DUE -> deckCards.filter { p.isDue(it.id) }.ifEmpty { deckCards }
                StudyMode.STARRED -> deckCards.filter { it.id in p.starred }.ifEmpty { deckCards }
                else -> deckCards
            }
            startSession(if (mode == StudyMode.SHUFFLE) base.shuffled() else base)
        }
    }

    val cards = queue
    val finished = cards != null && index >= cards.size
    val current = cards?.getOrNull(index)

    val flip by animateFloatAsState(
        targetValue = if (showAnswer) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "flip"
    )

    fun answer(known: Boolean) {
        val card = current ?: return
        if (animating) return
        animating = true
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        progress.answer(uid, card.id, subjectId, known)
        if (known) knownRound.add(card.id) else learningRound.add(card.id)
        scope.launch {
            dragX.animateTo(if (known) screenWidthPx * 1.3f else -screenWidthPx * 1.3f, tween(240))
            showAnswer = false
            showHint = false
            index++
            dragX.snapTo(0f)
            animating = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.groupedBackground)
    ) {
        IosNavBar(
            title = if (cards != null && !finished) "${index + 1} / ${cards.size}" else deckTitle,
            leading = { IosIconButton(Icons.Filled.Close, "Close", onClose, tint = c.label) },
            trailing = {
                if (current != null && !finished) {
                    val starred = current.id in progress.progress(uid).starred
                    IosIconButton(
                        icon = if (starred) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = if (starred) "Unstar card" else "Star card",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            progress.toggleStar(uid, current.id)
                        },
                        tint = if (starred) c.yellow else c.secondaryLabel
                    )
                } else {
                    Text(
                        deckTitle,
                        style = IosType.footnote,
                        color = c.secondaryLabel,
                        maxLines = 1,
                        modifier = Modifier.padding(end = 12.dp).width(110.dp),
                        textAlign = TextAlign.End
                    )
                }
            }
        )

        when {
            deckCards.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                IosEmptyState(Icons.Outlined.Style, "Nothing to Study", "This deck doesnâ€™t have any cards for you yet.")
            }

            finished && cards != null && cards.isNotEmpty() -> SummaryView(
                total = cards.size,
                known = knownRound.size,
                learning = learningRound.size,
                onReviewLearning = {
                    val ids = learningRound.toSet()
                    startSession(cards.filter { it.id in ids })
                },
                onRestart = { startSession(deckCards) },
                onDone = onClose,
                modifier = Modifier.weight(1f)
            )

            current != null && cards != null && cards.isNotEmpty() -> {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    IosProgressBar(index.toFloat() / cards.size, c.accent, height = 4.dp)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IosPill("${learningRound.size} still learning", c.orange)
                        Spacer(Modifier.weight(1f))
                        IosPill("${knownRound.size} know", c.green)
                    }
                }

                // Card stack
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    // The next card peeks from behind and grows as the top card leaves.
                    if (index + 1 < cards.size) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val t = min(1f, abs(dragX.value) / (screenWidthPx * 0.5f))
                                    val s = 0.93f + 0.07f * t
                                    scaleX = s
                                    scaleY = s
                                    translationY = (1f - t) * 18.dp.toPx()
                                }
                                .clip(RoundedCornerShape(28.dp))
                                .background(c.cell)
                        )
                    }

                    StudyCard(
                        card = current,
                        flip = flip,
                        dragX = dragX,
                        onTap = {
                            if (!animating) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showAnswer = !showAnswer
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(index) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        val distance = dragX.value
                                        if (abs(distance) > size.width * 0.28f) {
                                            answer(known = distance > 0)
                                        } else {
                                            scope.launch { dragX.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 400f)) }
                                        }
                                    },
                                    onDragCancel = { scope.launch { dragX.animateTo(0f) } },
                                    onHorizontalDrag = { change, amount ->
                                        if (!animating) {
                                            change.consume()
                                            val threshold = size.width * 0.28f
                                            val before = abs(dragX.value) > threshold
                                            val next = dragX.value + amount
                                            if (before != abs(next) > threshold) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            scope.launch { dragX.snapTo(next) }
                                        }
                                    }
                                )
                            }
                    )
                }

                if (current.hint.isNotBlank()) {
                    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp)) {
                        IosTextButton(
                            if (showHint) "Hide Hint" else "Show Hint",
                            { showHint = !showHint },
                            style = IosType.subheadline
                        )
                        AnimatedVisibility(
                            visible = showHint,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.yellow.copy(alpha = 0.16f))
                                    .padding(12.dp)
                            ) {
                                Icon(Icons.Outlined.Lightbulb, null, tint = c.orange, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(current.hint, style = IosType.subheadline, color = c.label)
                            }
                        }
                    }
                }

                // Answer controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(top = 8.dp, bottom = 20.dp)
                ) {
                    RoundAnswerButton(Icons.Filled.Close, c.orange, "Still learning") { answer(false) }
                    IosTintedButton(
                        text = "Flip",
                        icon = Icons.Outlined.Sync,
                        onClick = {
                            if (!animating) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showAnswer = !showAnswer
                            }
                        },
                        tint = c.accent
                    )
                    RoundAnswerButton(Icons.Filled.Check, c.green, "Know") { answer(true) }
                }
            }

            else -> Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun StudyCard(
    card: Flashcard,
    flip: Float,
    dragX: Animatable<Float, *>,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = Ios.colors
    val green = c.green
    val orange = c.orange
    Box(
        modifier
            // Every animated value below is read inside a draw/layer lambda, so
            // dragging and flipping never recompose â€” they only redraw each frame.
            .graphicsLayer {
                translationX = dragX.value
                rotationZ = dragX.value / 45f
            }
            .graphicsLayer {
                rotationY = flip
                cameraDistance = 16f * density
            }
            .shadow(
                elevation = if (c.isDark) 0.dp else 10.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = Color.Black.copy(alpha = 0.10f),
                spotColor = Color.Black.copy(alpha = 0.10f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(c.cell)
            .drawWithContent {
                drawContent()
                val t = min(1f, abs(dragX.value) / (size.width * 0.35f))
                if (t > 0f) {
                    val tint = if (dragX.value > 0) green else orange
                    drawRect(tint.copy(alpha = 0.10f * t))
                    drawRoundRect(
                        tint.copy(alpha = t),
                        cornerRadius = CornerRadius(28.dp.toPx()),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onTap)
    ) {
        val front = flip <= 90f
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { if (!front) rotationY = 180f }
                .verticalScroll(rememberScrollState())
                .padding(28.dp)
        ) {
            Text(
                if (front) "TERM" else "DEFINITION",
                style = IosType.caption2.copy(fontWeight = FontWeight.Bold),
                color = c.secondaryLabel
            )
            Spacer(Modifier.height(16.dp))
            if (front && card.imageData.isNotBlank()) {
                CardImage(card.imageData, Modifier.padding(bottom = 16.dp))
            }
            Text(
                if (front) card.question else card.answer,
                style = if (front) IosType.title1 else IosType.title3.copy(fontWeight = FontWeight.Medium),
                color = c.label,
                textAlign = TextAlign.Center
            )
        }

        // Swipe labels fade in as the card is dragged.
        Text(
            "KNOW",
            style = IosType.headline.copy(fontWeight = FontWeight.Bold),
            color = green,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(20.dp)
                .graphicsLayer { alpha = (dragX.value / 200f).coerceIn(0f, 1f) }
        )
        Text(
            "STILL LEARNING",
            style = IosType.headline.copy(fontWeight = FontWeight.Bold),
            color = orange,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(20.dp)
                .graphicsLayer { alpha = (-dragX.value / 200f).coerceIn(0f, 1f) }
        )
        Text(
            "Tap to flip Â· Swipe to sort",
            style = IosType.footnote,
            color = c.tertiaryLabel,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
                .graphicsLayer { alpha = if (flip < 10f) 1f else 0f }
        )
    }
}

@Composable
private fun RoundAnswerButton(icon: ImageVector, color: Color, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(64.dp)
            .pressScale(onClick = onClick)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = color, modifier = Modifier.size(30.dp))
    }
}

@Composable
private fun SummaryView(
    total: Int,
    known: Int,
    learning: Int,
    onReviewLearning: () -> Unit,
    onRestart: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = Ios.colors
    val ratio = if (total == 0) 0f else known.toFloat() / total
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp)
    ) {
        IosProgressRing(ratio, c.green, size = 150.dp, stroke = 14.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${(ratio * 100).toInt()}%", style = IosType.largeTitle, color = c.label)
                Text("known", style = IosType.footnote, color = c.secondaryLabel)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            when {
                ratio >= 1f -> "Perfect round!"
                ratio >= 0.7f -> "Great work!"
                else -> "Keep going!"
            },
            style = IosType.title1,
            color = c.label
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "You know $known of $total cards this round.",
            style = IosType.body,
            color = c.secondaryLabel,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IosPill("$known know", c.green)
            IosPill("$learning still learning", c.orange)
        }
        Spacer(Modifier.height(36.dp))
        if (learning > 0) {
            IosPrimaryButton("Review $learning Still Learning", onReviewLearning)
            Spacer(Modifier.height(12.dp))
        }
        IosTintedButton("Restart Deck", onRestart, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(4.dp))
        IosTextButton("Done", onDone, bold = true)
    }
}
