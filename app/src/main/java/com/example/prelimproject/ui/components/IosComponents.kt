package com.example.prelimproject.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosType
import kotlinx.coroutines.launch

/** Corner radius of inset-grouped sections (iOS 26 uses noticeably rounder cells). */
val SectionShape = RoundedCornerShape(18.dp)

// ---------------------------------------------------------------------------
// Touch feedback
// ---------------------------------------------------------------------------

/** iOS buttons dim while pressed instead of showing a ripple. */
fun Modifier.iosPressFade(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val fade by animateFloatAsState(if (pressed) 0.35f else 1f, label = "pressFade")
    this
        .graphicsLayer { alpha = fade }
        .clickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

// ---------------------------------------------------------------------------
// Separators
// ---------------------------------------------------------------------------

@Composable
fun IosHairline(modifier: Modifier = Modifier, startIndent: Dp = 0.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = startIndent)
            .height(0.5.dp)
            .background(Ios.colors.separator)
    )
}

// ---------------------------------------------------------------------------
// Navigation bar
// ---------------------------------------------------------------------------

@Composable
fun IosNavBar(
    title: String,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
    showDivider: Boolean = false,
    background: Color = Ios.colors.groupedBackground,
    leading: @Composable RowScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(background)
            .statusBarsPadding()
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 8.dp)
        ) {
            Row(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalAlignment = Alignment.CenterVertically,
                content = leading
            )
            val titleAlpha by animateFloatAsState(if (showTitle) 1f else 0f, label = "navTitle")
            Text(
                text = title,
                style = IosType.headline,
                color = Ios.colors.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 220.dp)
                    .graphicsLayer { alpha = titleAlpha }
            )
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                content = trailing
            )
        }
        val dividerAlpha by animateFloatAsState(if (showDivider) 1f else 0f, label = "navDivider")
        IosHairline(Modifier.graphicsLayer { alpha = dividerAlpha })
    }
}

/** "‹ Back" button in the accent color. */
@Composable
fun IosBackButton(label: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = 44.dp)
            .iosPressFade(onClick = onClick)
            .padding(end = 8.dp)
    ) {
        Icon(
            Icons.Filled.ChevronLeft,
            contentDescription = "Back",
            tint = Ios.colors.accent,
            modifier = Modifier.size(32.dp)
        )
        Text(label, style = IosType.body, color = Ios.colors.accent, maxLines = 1)
    }
}

@Composable
fun IosTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Ios.colors.accent,
    style: TextStyle = IosType.body,
    bold: Boolean = false,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .iosPressFade(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = if (bold) style.copy(fontWeight = FontWeight.SemiBold) else style,
            color = if (enabled) color else Ios.colors.tertiaryLabel
        )
    }
}

@Composable
fun IosIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Ios.colors.accent,
    enabled: Boolean = true,
    size: Dp = 26.dp
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .iosPressFade(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else Ios.colors.tertiaryLabel,
            modifier = Modifier.size(size)
        )
    }
}

// ---------------------------------------------------------------------------
// Large-title page (Notes / Settings style)
// ---------------------------------------------------------------------------

/**
 * A scrolling page with an iOS large title that collapses into the nav bar
 * once it scrolls away.
 */
@Composable
fun IosLargeTitlePage(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    listState: LazyListState = rememberLazyListState(),
    bottomContentPadding: Dp = 24.dp,
    leading: @Composable RowScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit
) {
    val collapsed by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 70 }
    }
    Column(
        modifier
            .fillMaxSize()
            .background(Ios.colors.groupedBackground)
    ) {
        IosNavBar(
            title = title,
            showTitle = collapsed,
            showDivider = collapsed,
            background = if (collapsed) Ios.colors.chrome else Ios.colors.groupedBackground,
            leading = leading,
            trailing = trailing
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                // Tablets: keep a readable column instead of stretching edge to edge.
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
        ) {
            item(key = "__large_title") {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)) {
                    Text(title, style = IosType.largeTitle, color = Ios.colors.label)
                    if (subtitle != null) {
                        Text(subtitle, style = IosType.subheadline, color = Ios.colors.secondaryLabel)
                    }
                }
            }
            content()
            item(key = "__bottom_space") {
                Spacer(
                    Modifier
                        .navigationBarsPadding()
                        .height(bottomContentPadding)
                )
            }
        }
        bottomBar()
    }
}

// ---------------------------------------------------------------------------
// Inset grouped sections & rows
// ---------------------------------------------------------------------------

@Composable
fun IosSection(
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    largeHeader: Boolean = false,
    headerTrailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = Ios.colors
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 28.dp)
    ) {
        if (header != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (largeHeader) 4.dp else 16.dp,
                        end = 4.dp,
                        bottom = if (largeHeader) 8.dp else 6.dp
                    )
            ) {
                if (largeHeader) {
                    Text(
                        header,
                        style = IosType.title3.copy(fontWeight = FontWeight.Bold),
                        color = c.label,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Text(
                        header.uppercase(),
                        style = IosType.footnote,
                        color = c.secondaryLabel,
                        modifier = Modifier.weight(1f)
                    )
                }
                headerTrailing?.invoke()
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(SectionShape)
                .background(c.cell),
            content = content
        )
        if (footer != null) {
            Text(
                footer,
                style = IosType.footnote,
                color = c.secondaryLabel,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp)
            )
        }
    }
}

/** A section built from a list, with inset separators between rows. */
@Composable
fun <T> IosSectionList(
    items: List<T>,
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    largeHeader: Boolean = false,
    dividerIndent: Dp = 16.dp,
    headerTrailing: (@Composable () -> Unit)? = null,
    row: @Composable (T) -> Unit
) {
    IosSection(modifier, header, footer, largeHeader, headerTrailing) {
        items.forEachIndexed { index, item ->
            if (index > 0) IosHairline(startIndent = dividerIndent)
            row(item)
        }
    }
}

/** Colored rounded-square icon, like the ones in iOS Settings. */
@Composable
fun IosIconBadge(icon: ImageVector, background: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
    }
}

@Composable
fun IosRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = Ios.colors.accent,
    iconBadge: Color? = null,
    leading: (@Composable () -> Unit)? = null,
    value: String? = null,
    titleColor: Color = Ios.colors.label,
    titleStyle: TextStyle = IosType.body,
    checked: Boolean = false,
    showChevron: Boolean = false,
    centered: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val c = Ios.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val bg = animateColorAsState(if (pressed) c.cellPressed else c.cell, label = "rowPress")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            // Read in the draw phase so a press only redraws, never recomposes.
            .drawBehind { drawRect(bg.value) }
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = source, indication = null, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = if (subtitle != null) 9.dp else 11.dp)
    ) {
        when {
            leading != null -> {
                leading()
                Spacer(Modifier.width(14.dp))
            }
            icon != null && iconBadge != null -> {
                IosIconBadge(icon, iconBadge)
                Spacer(Modifier.width(14.dp))
            }
            icon != null -> {
                Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(14.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = titleStyle,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
            if (subtitle != null && subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = IosType.subheadline,
                    color = c.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (value != null) {
            Spacer(Modifier.width(8.dp))
            Text(value, style = IosType.body, color = c.secondaryLabel, maxLines = 1)
        }
        trailing?.invoke()
        if (checked) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = c.accent, modifier = Modifier.size(22.dp))
        }
        if (showChevron) {
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = c.tertiaryLabel,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Inputs
// ---------------------------------------------------------------------------

@Composable
fun IosTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    textStyle: TextStyle = IosType.body,
    textColor: Color = Ios.colors.label,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 13.dp)
) {
    val c = Ios.colors
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        textStyle = textStyle.copy(color = textColor),
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        cursorBrush = SolidColor(c.accent),
        decorationBox = { inner ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(contentPadding)
            ) {
                if (label != null) {
                    Text(label, style = IosType.body, color = c.label, modifier = Modifier.width(104.dp))
                }
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(placeholder, style = textStyle, color = c.tertiaryLabel)
                    }
                    inner()
                }
            }
        }
    )
}

@Composable
fun IosSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search"
) {
    val c = Ios.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(40.dp)
            .clip(CircleShape)
            .background(c.fill)
            .padding(horizontal = 10.dp)
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = c.secondaryLabel, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = IosType.body.copy(color = c.label),
            cursorBrush = SolidColor(c.accent),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box {
                    if (query.isEmpty()) Text(placeholder, style = IosType.body, color = c.secondaryLabel)
                    inner()
                }
            }
        )
        if (query.isNotEmpty()) {
            Icon(
                Icons.Filled.Cancel,
                contentDescription = "Clear",
                tint = c.tertiaryLabel,
                modifier = Modifier
                    .size(20.dp)
                    .iosPressFade { onQueryChange("") }
            )
        }
    }
}

/** UISegmentedControl look-alike with a sliding thumb. */
@Composable
fun IosSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = Ios.colors
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(c.fill)
            .padding(2.dp)
    ) {
        val segment = maxWidth / options.size
        val thumbOffset by animateDpAsState(
            segment * selectedIndex,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
            label = "segmentThumb"
        )
        Box(
            Modifier
                .offset(x = thumbOffset)
                .width(segment)
                .fillMaxHeight()
                .shadow(2.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(c.segmentSelected)
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { index, option ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        option,
                        style = IosType.footnote.copy(
                            fontWeight = if (index == selectedIndex) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = c.label
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Buttons
// ---------------------------------------------------------------------------

@Composable
fun IosPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val c = Ios.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(if (enabled) c.accent else c.fill)
            .iosPressFade(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = c.onAccent,
                strokeWidth = 2.dp
            )
        } else {
            Text(text, style = IosType.headline, color = if (enabled) c.onAccent else c.tertiaryLabel)
        }
    }
}

/** Round floating button that sits beside the tab bar (iOS 26 style). */
@Composable
fun IosFloatingCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = Ios.colors
    Box(
        modifier
            .size(62.dp)
            .shadow(14.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
            .clip(CircleShape)
            .background(c.chrome)
            .border(0.5.dp, c.separator.copy(alpha = 0.6f), CircleShape)
            .iosPressFade(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = c.accent, modifier = Modifier.size(28.dp))
    }
}

// ---------------------------------------------------------------------------
// Bars
// ---------------------------------------------------------------------------

data class IosTab(val label: String, val icon: ImageVector)

/** Floating capsule tab bar, in the spirit of iOS 26. */
@Composable
fun IosFloatingTabBar(
    tabs: List<IosTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accessory: (@Composable () -> Unit)? = null
) {
    val c = Ios.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            Modifier
                .weight(1f)
                .height(62.dp)
                .shadow(14.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
                .clip(CircleShape)
                .background(c.chrome)
                .border(0.5.dp, c.separator.copy(alpha = 0.6f), CircleShape)
                .padding(4.dp)
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val tint by animateColorAsState(if (selected) c.accent else c.label, label = "tabTint")
                val pill by animateColorAsState(if (selected) c.fill else Color.Transparent, label = "tabPill")
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(pill)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) }
                ) {
                    Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(1.dp))
                    Text(
                        tab.label,
                        style = IosType.caption2.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
        accessory?.invoke()
    }
}

/** The bottom toolbar from Notes: a centered status line with actions at either end. */
@Composable
fun IosBottomToolbar(
    modifier: Modifier = Modifier,
    centerText: String? = null,
    center: (@Composable () -> Unit)? = null,
    leading: @Composable RowScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val c = Ios.colors
    Column(
        modifier
            .fillMaxWidth()
            .background(c.chrome)
    ) {
        IosHairline()
        Box(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(52.dp)
                .padding(horizontal = 8.dp)
        ) {
            Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically, content = leading)
            Box(Modifier.align(Alignment.Center)) {
                if (center != null) {
                    center()
                } else if (centerText != null) {
                    Text(centerText, style = IosType.caption2, color = c.label)
                }
            }
            Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically, content = trailing)
        }
    }
}

// ---------------------------------------------------------------------------
// Avatars & empty states
// ---------------------------------------------------------------------------

/** Contacts-style monogram avatar. */
@Composable
fun IosAvatar(name: String, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    val initials = name.trim()
        .split(" ", "_", ".")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFA5ABB8), Color(0xFF858994)))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initials,
            color = Color.White,
            style = IosType.headline.copy(fontSize = (size.value * 0.4f).sp, fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
fun IosEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    val c = Ios.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 56.dp)
    ) {
        Icon(icon, contentDescription = null, tint = c.tertiaryLabel, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, style = IosType.title3.copy(fontWeight = FontWeight.Bold), color = c.label, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, style = IosType.subheadline, color = c.secondaryLabel, textAlign = TextAlign.Center)
    }
}

// ---------------------------------------------------------------------------
// Alerts & sheets
// ---------------------------------------------------------------------------

/** UIAlertController-style alert. Confirming runs [onConfirm] and then [onDismiss]. */
@Composable
fun IosAlert(
    title: String,
    message: String?,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String? = "Cancel",
    destructive: Boolean = false
) {
    val c = Ios.colors
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .width(290.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(c.alertBackground)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp)
            ) {
                Text(title, style = IosType.headline, color = c.label, textAlign = TextAlign.Center)
                if (message != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(message, style = IosType.footnote, color = c.label, textAlign = TextAlign.Center)
                }
            }
            IosHairline()
            Row(Modifier.fillMaxWidth().height(50.dp)) {
                if (dismissText != null) {
                    AlertButton(dismissText, c.accent, bold = false, onClick = onDismiss, modifier = Modifier.weight(1f))
                    Box(Modifier.fillMaxHeight().width(0.5.dp).background(c.separator))
                }
                AlertButton(
                    confirmText,
                    if (destructive) c.red else c.accent,
                    bold = !destructive,
                    onClick = {
                        onConfirm()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AlertButton(text: String, color: Color, bold: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier
            .fillMaxHeight()
            .iosPressFade(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = if (bold) IosType.headline else IosType.body,
            color = color
        )
    }
}

/**
 * A page sheet with the iOS "Cancel — Title — Done" header.
 * [onConfirm] returns true when the sheet should close.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IosSheet(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String? = null,
    confirmEnabled: Boolean = true,
    onConfirm: () -> Boolean = { true },
    dismissText: String = "Cancel",
    content: @Composable ColumnScope.() -> Unit
) {
    val c = Ios.colors
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun close() {
        scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = c.groupedBackground,
        contentColor = c.label,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 8.dp)
                    .size(width = 36.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(c.tertiaryLabel)
            )
        }
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 8.dp)
        ) {
            IosTextButton(dismissText, { close() }, Modifier.align(Alignment.CenterStart))
            Text(title, style = IosType.headline, color = c.label, modifier = Modifier.align(Alignment.Center))
            if (confirmText != null) {
                IosTextButton(
                    confirmText,
                    { if (onConfirm()) close() },
                    Modifier.align(Alignment.CenterEnd),
                    bold = true,
                    enabled = confirmEnabled
                )
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(top = 12.dp, bottom = 16.dp),
            content = content
        )
    }
}
