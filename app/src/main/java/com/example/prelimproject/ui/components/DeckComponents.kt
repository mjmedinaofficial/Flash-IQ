package com.example.prelimproject.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.prelimproject.models.Subject
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosColors
import com.example.prelimproject.ui.theme.IosType
import kotlin.math.abs

// ---------------------------------------------------------------------------
// Deck colors
// ---------------------------------------------------------------------------

/** A deck's stored color, or a stable palette color if it can't be parsed. */
fun Subject.deckColor(colors: IosColors): Color =
    runCatching { Color(android.graphics.Color.parseColor(color)) }.getOrNull()
        ?: colors.deckPalette[abs(id.hashCode()) % colors.deckPalette.size]

fun Color.toHex(): String = String.format("#%06X", 0xFFFFFF and toArgb())

/** Icons an admin can pick for a deck, keyed by the value stored in Firestore. */
val DeckIconOptions: List<Pair<String, ImageVector>> = listOf(
    "cards" to Icons.Outlined.Style,
    "science" to Icons.Outlined.Science,
    "biology" to Icons.Outlined.Biotech,
    "math" to Icons.Outlined.Calculate,
    "functions" to Icons.Outlined.Functions,
    "language" to Icons.Outlined.Translate,
    "book" to Icons.AutoMirrored.Outlined.MenuBook,
    "history" to Icons.Outlined.HistoryEdu,
    "globe" to Icons.Outlined.Public,
    "brain" to Icons.Outlined.Psychology,
    "code" to Icons.Outlined.Code,
    "computer" to Icons.Outlined.Computer,
    "business" to Icons.Outlined.BusinessCenter,
    "art" to Icons.Outlined.Palette,
    "music" to Icons.Outlined.MusicNote,
    "sports" to Icons.Outlined.SportsSoccer
)

fun deckIconFor(key: String): ImageVector = DeckIconOptions.firstOrNull { it.first == key }?.second ?: Icons.Outlined.Style

/** The deck's colored icon tile. */
@Composable
fun SubjectIcon(subject: Subject?, size: Dp, modifier: Modifier = Modifier) {
    val c = Ios.colors
    DeckIcon(
        color = subject?.deckColor(c) ?: c.gray,
        modifier = modifier,
        size = size,
        icon = deckIconFor(subject?.icon ?: "cards")
    )
}

/** "Due in 3 days" / "Due tomorrow" / "Overdue" for a deck deadline, or null if none. */
fun dueLabel(dueDate: Long): Pair<String, Boolean>? {
    if (dueDate <= 0L) return null
    val now = System.currentTimeMillis()
    val tz = java.util.TimeZone.getDefault()
    val dayNow = (now + tz.getOffset(now)) / 86_400_000L
    val dayDue = (dueDate + tz.getOffset(dueDate)) / 86_400_000L
    val diff = dayDue - dayNow
    return when {
        diff < 0 -> "Overdue" to true
        diff == 0L -> "Due today" to true
        diff == 1L -> "Due tomorrow" to true
        diff < 7 -> "Due in $diff days" to false
        else -> "Due " + java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault()).format(java.util.Date(dueDate)) to false
    }
}

// ---------------------------------------------------------------------------
// Swipe to delete (iOS trailing swipe action)
// ---------------------------------------------------------------------------

@Composable
fun SwipeToDeleteRow(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val c = Ios.colors
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val density = LocalDensity.current
    val revealPx = with(density) { 88.dp.toPx() }
    Box(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                .background(c.red)
                .clickable { scope.launch { offset.animateTo(0f) }; onDelete() },
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                "Delete",
                style = IosType.headline,
                color = Color.White,
                modifier = Modifier
                    .padding(end = 20.dp)
                    .graphicsLayer { alpha = (-offset.value / revealPx).coerceIn(0f, 1f) }
            )
        }
        Box(
            Modifier
                .graphicsLayer { translationX = offset.value }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offset.value < -size.width * 0.6f -> {
                                        offset.animateTo(-size.width.toFloat(), tween(180))
                                        onDelete()
                                        offset.snapTo(0f)
                                    }
                                    offset.value < -revealPx / 2 -> offset.animateTo(-revealPx, spring(dampingRatio = 0.8f))
                                    else -> offset.animateTo(0f, spring(dampingRatio = 0.8f))
                                }
                            }
                        },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            scope.launch { offset.snapTo((offset.value + amount).coerceIn(-size.width.toFloat(), 0f)) }
                        }
                    )
                }
        ) {
            content()
        }
    }
}

/** Banner shown across the top while the device is offline. */
@Composable
fun OfflineBanner(visible: Boolean, modifier: Modifier = Modifier) {
    val c = Ios.colors
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = androidx.compose.animation.slideInVertically { -it } + androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.slideOutVertically { -it } + androidx.compose.animation.fadeOut(),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 6.dp)
                .clip(CircleShape)
                .background(c.elevated)
                .border(0.5.dp, c.separator, CircleShape)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Outlined.CloudOff, null, tint = c.orange, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Offline · changes will sync later", style = IosType.footnote.copy(fontWeight = FontWeight.SemiBold), color = c.label)
        }
    }
}

// ---------------------------------------------------------------------------
// Press feedback
// ---------------------------------------------------------------------------

/** Tiles and cards shrink slightly under the finger and spring back, like iOS. */
fun Modifier.pressScale(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
}

// ---------------------------------------------------------------------------
// Building blocks
// ---------------------------------------------------------------------------

@Composable
fun DeckIcon(color: Color, modifier: Modifier = Modifier, size: Dp = 44.dp, icon: ImageVector = Icons.Outlined.Style) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(Brush.linearGradient(listOf(lerp(color, Color.White, 0.18f), color))),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.55f))
    }
}

/** A plain rounded container on the grouped background. */
@Composable
fun IosCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .clip(SectionShape)
            .background(Ios.colors.cell)
            .padding(padding),
        content = content
    )
}

@Composable
fun IosProgressBar(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val track = Ios.colors.fill
    val animated = animateFloatAsState(progress.coerceIn(0f, 1f), spring(stiffness = Spring.StiffnessLow), label = "bar")
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                val radius = CornerRadius(size.height / 2, size.height / 2)
                drawRoundRect(track, cornerRadius = radius)
                val w = size.width * animated.value
                if (w > 0f) drawRoundRect(color, size = size.copy(width = w.coerceAtLeast(size.height)), cornerRadius = radius)
            }
    )
}

@Composable
fun IosProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    stroke: Dp = 7.dp,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val track = Ios.colors.fill
    val animated = animateFloatAsState(progress.coerceIn(0f, 1f), spring(stiffness = Spring.StiffnessLow), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val style = Stroke(width = stroke.toPx(), cap = StrokeCap.Round)
            val inset = stroke.toPx() / 2
            val arcSize = this.size.copy(width = this.size.width - stroke.toPx(), height = this.size.height - stroke.toPx())
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = style)
            drawArc(color, -90f, 360f * animated.value, false, topLeft, arcSize, style = style)
        }
        content()
    }
}

/** Reminders-style summary tile: icon top-left, big number top-right, label below. */
@Composable
fun StatTile(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    StatTile(
        leading = {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(tint),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        },
        value = value,
        label = label,
        modifier = modifier,
        onClick = onClick
    )
}

/** Reminders-style summary tile with a custom 32dp leading indicator (e.g. progress ring). */
@Composable
fun StatTile(
    leading: @Composable () -> Unit,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val c = Ios.colors
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .then(if (onClick != null) Modifier.pressScale(onClick = onClick) else Modifier)
            .clip(SectionShape)
            .background(c.cell)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            leading()
            Spacer(Modifier.width(8.dp))
            Spacer(Modifier.weight(1f))
            Text(
                value,
                style = IosType.title1,
                color = c.label,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            style = IosType.subheadline.copy(fontWeight = FontWeight.SemiBold),
            color = c.secondaryLabel,
            minLines = 1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** A deck in the student's grid: icon, name, count and mastery bar. */
@Composable
fun DeckTile(
    title: String,
    subtitle: String,
    color: Color,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Style,
    badge: String? = null,
    badgeColor: Color = Ios.colors.orange,
    pinned: Boolean = false
) {
    val c = Ios.colors
    Column(
        modifier
            .fillMaxHeight()
            .pressScale(onClick = onClick)
            .clip(SectionShape)
            .background(c.cell)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            DeckIcon(color, size = 40.dp, icon = icon)
            Spacer(Modifier.weight(1f))
            if (pinned) {
                Icon(Icons.Filled.PushPin, contentDescription = "Pinned", tint = c.secondaryLabel, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        if (badge != null) {
            IosPill(badge, badgeColor)
        } else {
            IosPill(
                text = " ",
                color = Color.Transparent,
                modifier = Modifier
                    .graphicsLayer { alpha = 0f }
                    .clearAndSetSemantics {}
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            title,
            style = IosType.headline,
            color = c.label,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.weight(1f))
        Text(
            subtitle,
            style = IosType.footnote,
            color = c.secondaryLabel,
            minLines = 1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(12.dp))
        IosProgressBar(progress, c.green, height = 5.dp)
    }
}

/** Contacts-style tinted action button: icon over a short label. */
@Composable
fun IosActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Ios.colors.accent,
    enabled: Boolean = true
) {
    val c = Ios.colors
    val color = if (enabled) tint else c.tertiaryLabel
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(64.dp)
            .pressScale(enabled = enabled, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(c.cell)
            .padding(horizontal = 8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, style = IosType.caption.copy(fontWeight = FontWeight.SemiBold), color = color, maxLines = 1)
    }
}

/** A filled-tint capsule button (iOS "tinted" button style). */
@Composable
fun IosTintedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Ios.colors.accent,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val c = Ios.colors
    val color = if (enabled) tint else c.tertiaryLabel
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(50.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.15f))
            .iosPressFade(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = IosType.headline, color = color)
    }
}

/** UISwitch look-alike. */
@Composable
fun IosToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = Ios.colors
    val position = animateFloatAsState(
        if (checked) 1f else 0f,
        spring(dampingRatio = 0.75f, stiffness = 700f),
        label = "toggle"
    )
    Box(
        modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .drawBehind { drawRect(lerp(c.fill, c.green, position.value)) }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(2.dp)
    ) {
        Box(
            Modifier
                .size(27.dp)
                .graphicsLayer { translationX = position.value * 20.dp.toPx() }
                .clip(CircleShape)
                .background(Color.White)
                .border(0.5.dp, Color.Black.copy(alpha = 0.06f), CircleShape)
        )
    }
}

/** Circular check used for multi-select rows. */
@Composable
fun IosCheckCircle(checked: Boolean, modifier: Modifier = Modifier, color: Color = Ios.colors.accent) {
    val c = Ios.colors
    Box(
        modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (checked) color else Color.Transparent)
            .border(1.5.dp, if (checked) color else c.tertiaryLabel, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (checked) Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

/** Small capsule label, e.g. "12 cards". */
@Composable
fun IosPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text,
            style = IosType.footnote.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            minLines = 1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

