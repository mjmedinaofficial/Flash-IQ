package com.example.prelimproject.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.prelimproject.models.FlashcardViewModel
import com.example.prelimproject.models.StudyProgressViewModel
import com.example.prelimproject.models.SubjectViewModel
import com.example.prelimproject.models.UserViewModel
import com.example.prelimproject.ui.components.IosAlert
import com.example.prelimproject.ui.components.IosBackButton
import com.example.prelimproject.ui.components.IosCard
import com.example.prelimproject.ui.components.IosEmptyState
import com.example.prelimproject.ui.components.IosHairline
import com.example.prelimproject.ui.components.IosIconButton
import com.example.prelimproject.ui.components.IosLargeTitlePage
import com.example.prelimproject.ui.components.IosPill
import com.example.prelimproject.ui.components.IosPrimaryButton
import com.example.prelimproject.ui.components.IosProgressRing
import com.example.prelimproject.ui.components.IosRow
import com.example.prelimproject.ui.components.IosSection
import com.example.prelimproject.ui.components.SubjectIcon
import com.example.prelimproject.ui.components.dueLabel
import com.example.prelimproject.ui.components.iosPressFade
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosType

/** A student's view of one deck: mastery, study modes and the full term list. */
@Composable
fun DeckScreen(
    subjectId: String,
    userViewModel: UserViewModel,
    subjectViewModel: SubjectViewModel,
    flashcardViewModel: FlashcardViewModel,
    progress: StudyProgressViewModel,
    onBack: () -> Unit,
    onStudy: (mode: String) -> Unit,
    onQuiz: () -> Unit
) {
    val c = Ios.colors
    val user = userViewModel.currentUser
    val subjects by subjectViewModel.subjects.collectAsState()
    val flashcards by flashcardViewModel.flashcards.collectAsState()
    var confirmReset by remember { mutableStateOf(false) }

    val deck = subjects.firstOrNull { it.id == subjectId }
    val uid = user?.id ?: ""
    val p = progress.progress(uid)
    val cards = cardsFor(user, flashcards).filter { it.subjectId == subjectId }
    val stats = deckStats(cards, p)
    val pinned = subjectId in p.pinnedDecks
    val deadline = deck?.let { dueLabel(it.dueDate) }

    IosLargeTitlePage(
        title = deck?.title ?: "Deck",
        subtitle = deck?.description?.takeIf { it.isNotBlank() },
        leading = { IosBackButton("Study", onBack) },
        trailing = {
            IosIconButton(
                icon = if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (pinned) "Unpin deck" else "Pin deck",
                onClick = { progress.togglePin(uid, subjectId) },
                size = 22.dp
            )
        }
    ) {
        if (cards.isEmpty()) {
            item {
                IosEmptyState(Icons.Outlined.Style, "No Cards Yet", "Your teacher hasn’t assigned any cards in this deck.")
            }
            return@IosLargeTitlePage
        }

        item(key = "mastery") {
            IosCard(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IosProgressRing(stats.progress, c.green, size = 76.dp, stroke = 8.dp) {
                        Text("${(stats.progress * 100).toInt()}%", style = IosType.headline, color = c.label)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Mastery", style = IosType.headline, color = c.label)
                        Text("${stats.known} known · ${stats.learning} learning", style = IosType.subheadline, color = c.secondaryLabel)
                        if (deadline != null) {
                            Spacer(Modifier.height(6.dp))
                            IosPill(deadline.first, if (deadline.second) c.red else c.orange)
                        }
                    }
                    SubjectIcon(deck, size = 44.dp)
                }
            }
        }

        item(key = "study-button") {
            val primaryMode = if (stats.due > 0) StudyMode.DUE else StudyMode.ALL
            IosPrimaryButton(
                text = if (stats.due > 0) "Review ${stats.due} Due Card${if (stats.due == 1) "" else "s"}" else "Study Flashcards",
                onClick = { onStudy(primaryMode) },
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 28.dp)
            )
        }

        item(key = "modes") {
            IosSection(header = "Study Modes") {
                ModeRow("Flashcards", "All ${stats.total} cards in order", Icons.Outlined.Style, c.blue) { onStudy(StudyMode.ALL) }
                IosHairline(startIndent = 60.dp)
                ModeRow(
                    "Quiz",
                    if (cards.size >= 2) "Multiple choice, scored at the end" else "Needs at least 2 cards",
                    Icons.Outlined.Quiz, if (cards.size >= 2) c.indigo else c.gray,
                    enabled = cards.size >= 2, onClick = onQuiz
                )
                IosHairline(startIndent = 60.dp)
                ModeRow(
                    "Still Learning",
                    if (stats.learning > 0) "The ${stats.learning} cards you haven’t mastered" else "You’ve mastered every card",
                    Icons.Outlined.School, if (stats.learning > 0) c.orange else c.gray,
                    enabled = stats.learning > 0
                ) { onStudy(StudyMode.LEARNING) }
                IosHairline(startIndent = 60.dp)
                ModeRow(
                    "Starred",
                    if (stats.starred > 0) "${stats.starred} starred card${if (stats.starred == 1) "" else "s"}" else "Star hard cards to practice them here",
                    Icons.Outlined.Star, if (stats.starred > 0) c.yellow else c.gray,
                    enabled = stats.starred > 0
                ) { onStudy(StudyMode.STARRED) }
                IosHairline(startIndent = 60.dp)
                ModeRow("Shuffle", "All cards in random order", Icons.Outlined.Shuffle, c.purple) { onStudy(StudyMode.SHUFFLE) }
            }
        }

        item(key = "terms") {
            IosSection(header = "Terms (${cards.size})", footer = "Spaced repetition brings each card back right before you’d forget it.") {
                cards.forEachIndexed { index, card ->
                    if (index > 0) IosHairline(startIndent = 16.dp)
                    val starred = card.id in p.starred
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (card.imageData.isNotBlank()) {
                                    Icon(Icons.Outlined.Image, null, tint = c.secondaryLabel, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(card.question, style = IosType.headline, color = c.label)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(card.answer, style = IosType.subheadline, color = c.secondaryLabel, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        if (card.id in p.known) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Known", tint = c.green, modifier = Modifier.size(20.dp))
                        } else if (p.isDue(card.id)) {
                            Icon(Icons.Outlined.Schedule, contentDescription = "Due", tint = c.accent, modifier = Modifier.size(20.dp))
                        } else {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(c.orange))
                        }
                        Box(
                            Modifier.size(44.dp).iosPressFade { progress.toggleStar(uid, card.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (starred) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = if (starred) "Unstar" else "Star",
                                tint = if (starred) c.yellow else c.tertiaryLabel,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        if (stats.known > 0 || stats.due < stats.total) {
            item(key = "reset") {
                IosSection(footer = "Progress syncs to your account.") {
                    IosRow(title = "Reset Progress", icon = Icons.Outlined.Replay, iconBadge = c.red, titleColor = c.red, onClick = { confirmReset = true })
                }
            }
        }
    }

    if (confirmReset) {
        IosAlert(
            title = "Reset Progress?",
            message = "All cards in this deck go back to the start of your review schedule.",
            confirmText = "Reset",
            destructive = true,
            onConfirm = { progress.resetDeck(uid, cards.map { it.id }) },
            onDismiss = { confirmReset = false }
        )
    }
}

@Composable
private fun ModeRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badge: androidx.compose.ui.graphics.Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    IosRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        iconBadge = badge,
        titleColor = if (enabled) Ios.colors.label else Ios.colors.secondaryLabel,
        showChevron = enabled,
        onClick = if (enabled) onClick else null
    )
}
