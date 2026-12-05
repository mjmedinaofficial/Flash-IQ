package com.example.prelimproject.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.prelimproject.models.Flashcard
import com.example.prelimproject.models.FlashcardViewModel
import com.example.prelimproject.models.StudyProgressViewModel
import com.example.prelimproject.models.SubjectViewModel
import com.example.prelimproject.models.UserViewModel
import com.example.prelimproject.ui.components.CardImage
import com.example.prelimproject.ui.components.IosEmptyState
import com.example.prelimproject.ui.components.IosIconButton
import com.example.prelimproject.ui.components.IosNavBar
import com.example.prelimproject.ui.components.IosPill
import com.example.prelimproject.ui.components.IosPrimaryButton
import com.example.prelimproject.ui.components.IosProgressBar
import com.example.prelimproject.ui.components.IosProgressRing
import com.example.prelimproject.ui.components.IosTextButton
import com.example.prelimproject.ui.components.SectionShape
import com.example.prelimproject.ui.components.pressScale
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosType

private data class Question(val card: Flashcard, val options: List<String>, val correct: Int)

private fun buildQuiz(cards: List<Flashcard>): List<Question> = cards.shuffled().map { card ->
    val distractors = cards.asSequence()
        .filter { it.id != card.id && !it.answer.equals(card.answer, ignoreCase = true) }
        .map { it.answer }
        .distinct()
        .shuffled()
        .take(3)
        .toList()
    val options = (distractors + card.answer).shuffled()
    Question(card, options, options.indexOf(card.answer))
}

/** Multiple-choice quiz built from the deck's own answers. Results feed spaced repetition. */
@Composable
fun QuizScreen(
    subjectId: String,
    userViewModel: UserViewModel,
    subjectViewModel: SubjectViewModel,
    flashcardViewModel: FlashcardViewModel,
    progress: StudyProgressViewModel,
    onClose: () -> Unit
) {
    val c = Ios.colors
    val haptics = LocalHapticFeedback.current
    val user = userViewModel.currentUser
    val uid = user?.id ?: ""
    val subjects by subjectViewModel.subjects.collectAsState()
    val flashcards by flashcardViewModel.flashcards.collectAsState()
    val deckCards = cardsFor(user, flashcards).filter { it.subjectId == subjectId }
    val deckTitle = subjects.firstOrNull { it.id == subjectId }?.title ?: "Quiz"

    var quiz by remember { mutableStateOf<List<Question>?>(null) }
    var index by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }

    LaunchedEffect(deckCards.size >= 2) {
        if (quiz == null && deckCards.size >= 2) quiz = buildQuiz(deckCards)
    }

    fun restart() {
        quiz = buildQuiz(deckCards)
        index = 0
        picked = null
        score = 0
    }

    val questions = quiz

    Column(
        Modifier
            .fillMaxSize()
            .background(c.groupedBackground)
    ) {
        IosNavBar(
            title = if (questions != null && index < questions.size) "Question ${index + 1} of ${questions.size}" else deckTitle,
            leading = { IosIconButton(Icons.Filled.Close, "Close", onClose, tint = c.label) }
        )

        when {
            deckCards.size < 2 -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                IosEmptyState(Icons.Outlined.Quiz, "Not Enough Cards", "A quiz needs at least two cards in the deck.")
            }

            questions == null -> Spacer(Modifier.weight(1f))

            index >= questions.size -> QuizResults(score, questions.size, ::restart, onClose, Modifier.weight(1f))

            else -> {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    IosProgressBar(index.toFloat() / questions.size, c.indigo, height = 4.dp)
                    Spacer(Modifier.height(10.dp))
                    Row {
                        IosPill("$score correct", c.green)
                    }
                }
                AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                    },
                    label = "question",
                    modifier = Modifier.weight(1f)
                ) { i ->
                    val q = questions[i]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .widthIn(max = 640.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(c.cell)
                                .padding(24.dp)
                        ) {
                            Text("TERM", style = IosType.caption2.copy(fontWeight = FontWeight.Bold), color = c.secondaryLabel)
                            Spacer(Modifier.height(12.dp))
                            if (q.card.imageData.isNotBlank()) {
                                CardImage(q.card.imageData, Modifier.padding(bottom = 12.dp), maxHeight = 160)
                            }
                            Text(q.card.question, style = IosType.title2, color = c.label, textAlign = TextAlign.Center)
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            "Choose the matching definition",
                            style = IosType.footnote,
                            color = c.secondaryLabel,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                        ) {
                            q.options.forEachIndexed { optionIndex, option ->
                                OptionButton(
                                    text = option,
                                    state = when {
                                        picked == null -> OptionState.Idle
                                        optionIndex == q.correct -> OptionState.Correct
                                        optionIndex == picked -> OptionState.Wrong
                                        else -> OptionState.Dimmed
                                    },
                                    onClick = {
                                        if (picked == null) {
                                            picked = optionIndex
                                            val right = optionIndex == q.correct
                                            if (right) score++
                                            haptics.performHapticFeedback(
                                                if (right) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
                                            )
                                            progress.answer(uid, q.card.id, subjectId, right)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Box(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    IosPrimaryButton(
                        text = if (index == questions.size - 1) "See Results" else "Next Question",
                        enabled = picked != null,
                        onClick = {
                            index++
                            picked = null
                        }
                    )
                }
            }
        }
    }
}

private enum class OptionState { Idle, Correct, Wrong, Dimmed }

@Composable
private fun OptionButton(text: String, state: OptionState, onClick: () -> Unit) {
    val c = Ios.colors
    val tint = when (state) {
        OptionState.Correct -> c.green
        OptionState.Wrong -> c.red
        else -> Color.Transparent
    }
    val background by animateColorAsState(
        if (tint == Color.Transparent) c.cell else tint.copy(alpha = 0.14f),
        label = "option"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(enabled = state == OptionState.Idle, onClick = onClick)
            .clip(SectionShape)
            .background(background)
            .border(if (tint == Color.Transparent) 0.dp else 2.dp, tint, SectionShape)
            .padding(16.dp)
    ) {
        Text(
            text,
            style = IosType.body,
            color = if (state == OptionState.Dimmed) c.secondaryLabel else c.label,
            modifier = Modifier.weight(1f)
        )
        when (state) {
            OptionState.Correct -> Icon(Icons.Filled.CheckCircle, "Correct", tint = c.green, modifier = Modifier.size(22.dp))
            OptionState.Wrong -> Icon(Icons.Filled.Cancel, "Wrong", tint = c.red, modifier = Modifier.size(22.dp))
            else -> {}
        }
    }
}

@Composable
private fun QuizResults(score: Int, total: Int, onRetry: () -> Unit, onDone: () -> Unit, modifier: Modifier) {
    val c = Ios.colors
    val ratio = if (total == 0) 0f else score.toFloat() / total
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        IosProgressRing(ratio, if (ratio >= 0.7f) c.green else c.orange, size = 150.dp, stroke = 14.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$score/$total", style = IosType.largeTitle, color = c.label)
                Text("correct", style = IosType.footnote, color = c.secondaryLabel)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            when {
                ratio >= 1f -> "Flawless!"
                ratio >= 0.7f -> "Nice work!"
                else -> "Keep practicing"
            },
            style = IosType.title1,
            color = c.label
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Missed cards will come back sooner in your reviews.",
            style = IosType.body,
            color = c.secondaryLabel,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(36.dp))
        IosPrimaryButton("Try Again", onRetry)
        Spacer(Modifier.height(4.dp))
        IosTextButton("Done", onDone, bold = true)
    }
}

