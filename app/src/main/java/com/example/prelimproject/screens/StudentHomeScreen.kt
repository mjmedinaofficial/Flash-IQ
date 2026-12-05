package com.example.prelimproject.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.prelimproject.models.Flashcard
import com.example.prelimproject.models.FlashcardViewModel
import com.example.prelimproject.models.Roles
import com.example.prelimproject.models.StudyProgressViewModel
import com.example.prelimproject.models.Subject
import com.example.prelimproject.models.SubjectViewModel
import com.example.prelimproject.models.User
import com.example.prelimproject.models.UserProgress
import com.example.prelimproject.models.UserViewModel
import com.example.prelimproject.platform.StudyCache
import com.example.prelimproject.ui.components.DeckTile
import com.example.prelimproject.ui.components.IosAvatar
import com.example.prelimproject.ui.components.IosEmptyState
import com.example.prelimproject.ui.components.IosLargeTitlePage
import com.example.prelimproject.ui.components.IosProgressRing
import com.example.prelimproject.ui.components.IosSearchBar
import com.example.prelimproject.ui.components.StatTile
import com.example.prelimproject.ui.components.deckColor
import com.example.prelimproject.ui.components.deckIconFor
import com.example.prelimproject.ui.components.dueLabel
import com.example.prelimproject.ui.components.iosPressFade
import com.example.prelimproject.ui.components.pressScale
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosType
import java.util.Calendar

/** Study modes a session can start in. */
object StudyMode {
    const val ALL = "all"
    const val LEARNING = "learning"
    const val SHUFFLE = "shuffle"
    const val DUE = "due"
    const val STARRED = "starred"
}

data class DeckStats(val total: Int, val known: Int, val due: Int = 0, val starred: Int = 0) {
    val learning: Int get() = total - known
    val progress: Float get() = if (total == 0) 0f else known.toFloat() / total
}

/** Cards a user may study: admins see everything, students only what is assigned to them. */
fun cardsFor(user: User?, flashcards: List<Flashcard>): List<Flashcard> = when {
    user == null -> emptyList()
    user.role == Roles.ADMIN -> flashcards
    else -> flashcards.filter { user.id in it.assignedUserIds }
}.sortedBy { it.order }

fun deckStats(cards: List<Flashcard>, p: UserProgress) = DeckStats(
    total = cards.size,
    known = cards.count { it.id in p.known },
    due = cards.count { p.isDue(it.id) },
    starred = cards.count { it.id in p.starred }
)

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}

@Composable
fun StudentHomeScreen(
    userViewModel: UserViewModel,
    subjectViewModel: SubjectViewModel,
    flashcardViewModel: FlashcardViewModel,
    progress: StudyProgressViewModel,
    onOpenDeck: (String) -> Unit,
    onStudy: (deckId: String, mode: String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val c = Ios.colors
    val context = LocalContext.current
    val user = userViewModel.currentUser
    val subjects by subjectViewModel.subjects.collectAsState()
    val flashcards by flashcardViewModel.flashcards.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }

    val uid = user?.id ?: ""
    val p = progress.progress(uid)
    val myCards = cardsFor(user, flashcards)
    val statsByDeck = subjects.associate { subject ->
        subject.id to deckStats(myCards.filter { it.subjectId == subject.id }, p)
    }
    // Only decks with cards for this student; pinned first, then the nearest deadline.
    val myDecks = subjects
        .filter { (statsByDeck[it.id]?.total ?: 0) > 0 }
        .sortedWith(
            compareByDescending<Subject> { it.id in p.pinnedDecks }
                .thenBy { if (it.dueDate > 0) it.dueDate else Long.MAX_VALUE }
        )
    val visibleDecks = myDecks.filter { query.isBlank() || it.title.contains(query, true) }

    val totalKnown = statsByDeck.values.sumOf { it.known }
    val totalDue = statsByDeck.values.sumOf { it.due }
    val answeredToday = p.answeredToday()
    val streak = progress.streak(uid)
    val columns = if (LocalConfiguration.current.screenWidthDp >= 600) 3 else 2

    // Keep the widget and the reminder notification up to date.
    LaunchedEffect(myCards, p, subjects) {
        if (user == null) return@LaunchedEffect
        val titles = subjects.associate { it.id to it.title }
        val reviewable = myCards.filter { p.isDue(it.id) }.ifEmpty { myCards }
        val soon = myDecks.firstOrNull { d -> dueLabel(d.dueDate)?.second == true }
        StudyCache.write(
            context,
            dueCount = totalDue,
            cards = reviewable.map { StudyCache.CachedCard(titles[it.subjectId] ?: "", it.question, it.answer) },
            dueSoonDeck = soon?.title
        )
    }

    val dueDeck = myDecks.firstOrNull { (statsByDeck[it.id]?.due ?: 0) > 0 }
    val lastDeck = myDecks.firstOrNull { it.id == p.lastDeck } ?: myDecks.firstOrNull()

    IosLargeTitlePage(
        title = "Study",
        subtitle = user?.let { "${greeting()}, ${it.username}" },
        trailing = {
            IosAvatar(
                user?.username ?: "?",
                size = 34.dp,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .iosPressFade(onClick = onOpenSettings)
            )
        }
    ) {
        if (myDecks.isEmpty()) {
            item {
                IosEmptyState(
                    icon = Icons.Outlined.Style,
                    title = "No Decks Yet",
                    message = "When your teacher assigns flashcards to you, their decks show up here."
                )
            }
            return@IosLargeTitlePage
        }

        item(key = "hero") {
            if (dueDeck != null) {
                HeroCard(
                    eyebrow = "DUE TODAY",
                    title = "$totalDue card${if (totalDue == 1) "" else "s"} to review",
                    detail = "Start with ${dueDeck.title}",
                    action = "Review Now",
                    color = c.accent,
                    onAction = { onStudy(dueDeck.id, StudyMode.DUE) },
                    onOpen = { onOpenDeck(dueDeck.id) }
                )
            } else if (lastDeck != null) {
                val stats = statsByDeck[lastDeck.id] ?: DeckStats(0, 0)
                HeroCard(
                    eyebrow = "ALL CAUGHT UP",
                    title = lastDeck.title,
                    detail = "Nothing due. Practice ahead or try a quiz.",
                    action = "Practice",
                    color = lastDeck.deckColor(c),
                    onAction = { onStudy(lastDeck.id, if (stats.learning > 0) StudyMode.LEARNING else StudyMode.SHUFFLE) },
                    onOpen = { onOpenDeck(lastDeck.id) }
                )
            }
        }

        item(key = "stats") {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 28.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
                ) {
                    GoalTile(answeredToday, p.dailyGoal, Modifier.weight(1f).fillMaxHeight())
                    StatTile(
                        Icons.Outlined.LocalFireDepartment,
                        c.orange,
                        "$streak",
                        "Day Streak",
                        Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
                ) {
                    StatTile(Icons.Outlined.Schedule, c.accent, "$totalDue", "Due", Modifier.weight(1f).fillMaxHeight())
                    StatTile(Icons.Outlined.CheckCircle, c.green, "$totalKnown", "Known", Modifier.weight(1f).fillMaxHeight())
                }
            }
        }

        item(key = "decks-header") {
            Text(
                "Your Decks",
                style = IosType.title3.copy(fontWeight = FontWeight.Bold),
                color = c.label,
                modifier = Modifier.padding(start = 20.dp, bottom = 10.dp)
            )
            if (myDecks.size > 4) {
                IosSearchBar(query, { query = it }, Modifier.padding(bottom = 14.dp), placeholder = "Search decks")
            }
        }

        visibleDecks.chunked(columns).forEach { row ->
            item(key = "row-" + row.joinToString { it.id }) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 12.dp)
                ) {
                    row.forEach { deck ->
                        val stats = statsByDeck[deck.id] ?: DeckStats(0, 0)
                        val deadline = dueLabel(deck.dueDate)
                        DeckTile(
                            title = deck.title,
                            subtitle = "${stats.total} cards · ${(stats.progress * 100).toInt()}%",
                            color = deck.deckColor(c),
                            icon = deckIconFor(deck.icon),
                            progress = stats.progress,
                            badge = deadline?.first ?: if (stats.due > 0) "${stats.due} due" else null,
                            badgeColor = if (deadline?.second == true) c.red else if (deadline != null) c.orange else c.accent,
                            pinned = deck.id in p.pinnedDecks,
                            onClick = { onOpenDeck(deck.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (visibleDecks.isEmpty()) {
            item { IosEmptyState(Icons.Outlined.Style, "No Results", "No decks match “$query”.") }
        }
    }
}

@Composable
private fun GoalTile(done: Int, goal: Int, modifier: Modifier = Modifier) {
    val c = Ios.colors
    StatTile(
        leading = {
            IosProgressRing(
                progress = done.toFloat() / goal.coerceAtLeast(1),
                color = if (done >= goal) c.green else c.pink,
                size = 32.dp,
                stroke = 4.dp
            )
        },
        value = "$done/$goal",
        label = if (done >= goal) "Goal met!" else "Today",
        modifier = modifier
    )
}

@Composable
private fun HeroCard(
    eyebrow: String,
    title: String,
    detail: String,
    action: String,
    color: Color,
    onAction: () -> Unit,
    onOpen: () -> Unit
) {
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
            .fillMaxWidth()
            .pressScale(onClick = onOpen)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(lerp(color, Color.White, 0.12f), lerp(color, Color.Black, 0.3f))))
            .padding(20.dp)
    ) {
        Text(eyebrow, style = IosType.caption2.copy(fontWeight = FontWeight.Bold), color = Color.White.copy(alpha = 0.8f))
        Spacer(Modifier.height(6.dp))
        Text(title, style = IosType.title2, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(detail, style = IosType.subheadline, color = Color.White.copy(alpha = 0.85f))
        Spacer(Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White)
                .iosPressFade(onClick = onAction)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            val ink = lerp(color, Color.Black, 0.35f)
            Text(action, style = IosType.headline, color = ink)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = ink, modifier = Modifier.size(18.dp))
        }
    }
}
