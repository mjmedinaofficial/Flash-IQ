package com.example.prelimproject.screens

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.prelimproject.ui.components.IosPrimaryButton
import com.example.prelimproject.ui.components.IosTextButton
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosType
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/** Remembers whether the welcome tour has been shown on this device. */
object Onboarding {
    private const val PREFS = "flashiq_settings"
    private const val KEY = "onboarding_done"

    fun isDone(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)
    fun markDone(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, true).apply()
}

private data class Feature(val icon: ImageVector, val title: String, val text: String)

private data class IntroPage(
    val hero: ImageVector?,
    val color: @Composable () -> Color,
    val title: String,
    val body: String,
    val features: List<Feature> = emptyList()
)

private val Pages = listOf(
    IntroPage(
        hero = null,
        color = { Ios.colors.indigo },
        title = "Welcome to\nFlash IQ",
        body = "Flashcards for your classroom. Your teacher builds the decks, and you master them."
    ),
    IntroPage(
        hero = Icons.Outlined.Swipe,
        color = { Ios.colors.blue },
        title = "Flip, Swipe, Learn",
        body = "Tap a card to flip it, then sort it.",
        features = listOf(
            Feature(Icons.Outlined.CheckCircle, "Swipe right", "when you know it"),
            Feature(Icons.Outlined.Style, "Swipe left", "to keep practicing"),
            Feature(Icons.Outlined.Quiz, "Take a quiz", "to test yourself, multiple choice")
        )
    ),
    IntroPage(
        hero = Icons.Outlined.Schedule,
        color = { Ios.colors.purple },
        title = "Remember for Good",
        body = "Spaced repetition brings each card back right before you’d forget it, so a few minutes a day goes a long way.",
        features = listOf(
            Feature(Icons.Outlined.Schedule, "Due Today", "shows exactly what to review"),
            Feature(Icons.Outlined.AutoAwesome, "Gaps grow", "from 1 day to a month as you learn")
        )
    ),
    IntroPage(
        hero = Icons.Outlined.LocalFireDepartment,
        color = { Ios.colors.orange },
        title = "Build a Habit",
        body = "Set a daily goal, keep your streak alive, and get a gentle reminder when it’s time to study.",
        features = listOf(
            Feature(Icons.Outlined.LocalFireDepartment, "Streaks", "for every day you study"),
            Feature(Icons.Outlined.NotificationsActive, "Reminders", "at the time that suits you")
        )
    ),
    IntroPage(
        hero = Icons.Outlined.Groups,
        color = { Ios.colors.teal },
        title = "Made for Teachers",
        body = "Create decks in seconds and share them with your whole class.",
        features = listOf(
            Feature(Icons.Outlined.UploadFile, "Import", "straight from a spreadsheet"),
            Feature(Icons.Outlined.Groups, "Class groups", "assign a deck in one tap"),
            Feature(Icons.Outlined.CheckCircle, "Deadlines", "so nobody falls behind")
        )
    )
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val c = Ios.colors
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState { Pages.size }
    val last = pager.currentPage == Pages.lastIndex

    Column(
        Modifier
            .fillMaxSize()
            .background(c.groupedBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp)) {
            if (!last) {
                IosTextButton("Skip", onFinish, Modifier.align(Alignment.CenterEnd))
            }
        }

        HorizontalPager(
            state = pager,
            modifier = Modifier.weight(1f)
        ) { index ->
            val page = Pages[index]
            // Parallax: content drifts and fades with the swipe (read in the layer, not in composition).
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val offset = (pager.currentPage - index) + pager.currentPageOffsetFraction
                        alpha = 1f - (offset.absoluteValue * 0.6f).coerceIn(0f, 1f)
                        translationX = offset * size.width * 0.25f
                    }
                    .padding(horizontal = 32.dp)
            ) {
                if (page.hero == null) AppIconHero() else HeroIllustration(page.hero, page.color())
                Spacer(Modifier.height(36.dp))
                Text(
                    page.title,
                    style = IosType.largeTitle,
                    color = c.label,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    page.body,
                    style = IosType.body,
                    color = c.secondaryLabel,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 420.dp)
                )
                if (page.features.isNotEmpty()) {
                    Spacer(Modifier.height(28.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
                    ) {
                        page.features.forEach { FeatureRow(it, page.color()) }
                    }
                }
            }
        }

        // Page dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
        ) {
            Pages.indices.forEach { i ->
                val selected = i == pager.currentPage
                val width by animateDpAsState(if (selected) 22.dp else 8.dp, label = "dot")
                Box(
                    Modifier
                        .height(8.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(if (selected) c.accent else c.tertiaryLabel)
                )
            }
        }

        IosPrimaryButton(
            text = if (last) "Get Started" else "Continue",
            onClick = {
                if (last) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            },
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp)
                .widthIn(max = 480.dp)
                .align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun FeatureRow(feature: Feature, color: Color) {
    val c = Ios.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(feature.icon, null, tint = color, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(feature.title, style = IosType.headline, color = c.label)
            Text(feature.text, style = IosType.subheadline, color = c.secondaryLabel)
        }
    }
}

/** Gently floating gradient orb with satellites behind the page icon. */
@Composable
private fun HeroIllustration(icon: ImageVector, color: Color) {
    val float = rememberInfiniteTransition(label = "float")
    val t by float.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floatT"
    )
    Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
        Satellite(color.copy(alpha = 0.25f), 34.dp, Modifier.align(Alignment.TopEnd).offset(x = (-10).dp, y = 18.dp)) { t * 6f }
        Satellite(color.copy(alpha = 0.18f), 22.dp, Modifier.align(Alignment.BottomStart).offset(x = 14.dp, y = (-22).dp)) { -t * 8f }
        Satellite(color.copy(alpha = 0.3f), 14.dp, Modifier.align(Alignment.TopStart).offset(x = 26.dp, y = 30.dp)) { t * 4f }
        Box(
            Modifier
                .size(140.dp)
                .graphicsLayer { translationY = t * 6.dp.toPx() }
                .shadow(24.dp, CircleShape, ambientColor = color.copy(alpha = 0.5f), spotColor = color.copy(alpha = 0.5f))
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(lerp(color, Color.White, 0.25f), lerp(color, Color.Black, 0.2f)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(64.dp))
        }
    }
}

@Composable
private fun Satellite(color: Color, size: Dp, modifier: Modifier, drift: () -> Float) {
    Box(
        modifier
            .size(size)
            .graphicsLayer { translationY = drift() * density }
            .clip(CircleShape)
            .background(color)
    )
}

/** The real app icon, large, for the welcome page. */
@Composable
private fun AppIconHero() {
    val float = rememberInfiniteTransition(label = "iconFloat")
    val t by float.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "iconT"
    )
    Box(Modifier.graphicsLayer { translationY = t * 5.dp.toPx(); rotationZ = t * 1.5f }) {
        AppIconMark(size = 132)
    }
}

