package com.example.prelimproject.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.prelimproject.models.Roles
import com.example.prelimproject.models.StudyProgressViewModel
import com.example.prelimproject.models.UserViewModel
import com.example.prelimproject.platform.Reminders
import com.example.prelimproject.platform.StudyCache
import com.example.prelimproject.ui.components.IosAlert
import com.example.prelimproject.ui.components.IosAvatar
import com.example.prelimproject.ui.components.IosBackButton
import com.example.prelimproject.ui.components.IosHairline
import com.example.prelimproject.ui.components.IosLargeTitlePage
import com.example.prelimproject.ui.components.IosRow
import com.example.prelimproject.ui.components.IosSection
import com.example.prelimproject.ui.components.IosSegmentedControl
import com.example.prelimproject.ui.components.IosToggle
import com.example.prelimproject.ui.components.iosPressFade
import com.example.prelimproject.ui.theme.AccentOptions
import com.example.prelimproject.ui.theme.DarkIosColors
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosType
import com.example.prelimproject.ui.theme.LightIosColors
import com.example.prelimproject.ui.theme.LocalThemeSettings
import com.example.prelimproject.ui.theme.ThemeMode

private val TextScales = listOf(0.9f, 1f, 1.12f, 1.25f)
private val GoalOptions = listOf(10, 20, 30, 50)
private val ReminderHours = listOf(8 to "Morning", 16 to "Afternoon", 19 to "Evening", 21 to "Night")

/** Shared by students (pushed from Study) and admins (the Settings tab). */
@Composable
fun SettingsScreen(
    userViewModel: UserViewModel,
    onBack: (() -> Unit)?,
    onLogout: () -> Unit,
    bottomContentPadding: Dp = 24.dp,
    stats: List<Pair<String, Int>> = emptyList(),
    progress: StudyProgressViewModel? = null
) {
    val c = Ios.colors
    val context = LocalContext.current
    val user = userViewModel.currentUser
    val settings = LocalThemeSettings.current
    var confirmSignOut by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }
    val isStudent = user?.role != Roles.ADMIN

    fun enableReminder(hour: Int) {
        settings.updateReminder(true, hour)
        Reminders.schedule(context, hour)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) enableReminder(settings.reminderHour) else permissionDenied = true
    }

    IosLargeTitlePage(
        title = "Settings",
        bottomContentPadding = bottomContentPadding,
        leading = { if (onBack != null) IosBackButton("Study", onBack) }
    ) {
        item(key = "profile") {
            IosSection {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                    IosAvatar(user?.username ?: "?", size = 62.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(user?.username ?: "", style = IosType.title3, color = c.label)
                        if (!user?.email.isNullOrBlank()) {
                            Text(user?.email ?: "", style = IosType.subheadline, color = c.secondaryLabel)
                        }
                        Text(if (isStudent) "Student" else "Administrator", style = IosType.footnote, color = c.secondaryLabel)
                    }
                }
            }
        }

        if (stats.isNotEmpty()) {
            item(key = "overview") {
                IosSection(header = "Overview") {
                    stats.forEachIndexed { index, (label, count) ->
                        if (index > 0) IosHairline(startIndent = 16.dp)
                        IosRow(title = label, value = count.toString())
                    }
                }
            }
        }

        if (isStudent && progress != null && user != null) {
            item(key = "goal") {
                val goal = progress.progress(user.id).dailyGoal
                IosSection(header = "Daily Goal", footer = "Cards to answer each day. Your streak grows on days you study.") {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Outlined.Flag, null, tint = c.orange, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        IosSegmentedControl(
                            options = GoalOptions.map { "$it" },
                            selectedIndex = GoalOptions.indexOf(goal).coerceAtLeast(0),
                            onSelect = { progress.setGoal(user.id, GoalOptions[it]) }
                        )
                    }
                }
            }

            item(key = "reminders") {
                IosSection(
                    header = "Reminders",
                    footer = if (permissionDenied) "Notifications are turned off for Flash IQ in system settings."
                    else "A daily nudge with how many cards are due."
                ) {
                    IosRow(
                        title = "Daily Reminder",
                        icon = Icons.Outlined.NotificationsActive,
                        iconBadge = c.red,
                        trailing = {
                            IosToggle(
                                checked = settings.reminderEnabled,
                                onCheckedChange = { on ->
                                    if (!on) {
                                        settings.updateReminder(false)
                                        Reminders.cancel(context)
                                    } else if (Build.VERSION.SDK_INT >= 33 && !Reminders.hasPermission(context)) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        enableReminder(settings.reminderHour)
                                    }
                                }
                            )
                        }
                    )
                    if (settings.reminderEnabled) {
                        IosHairline(startIndent = 60.dp)
                        Box(Modifier.padding(16.dp)) {
                            IosSegmentedControl(
                                options = ReminderHours.map { it.second },
                                selectedIndex = ReminderHours.indexOfFirst { it.first == settings.reminderHour }.coerceAtLeast(0),
                                onSelect = { enableReminder(ReminderHours[it].first) }
                            )
                        }
                    }
                }
            }

            item(key = "widget") {
                IosSection(footer = "Long-press your home screen, tap Widgets, and add Flash IQ to review a card at a glance.") {
                    IosRow(title = "Home Screen Widget", icon = Icons.Outlined.Widgets, iconBadge = c.indigo)
                }
            }
        }

        item(key = "appearance") {
            IosSection(header = "Appearance") {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        AppearanceOption(mode, settings.mode == mode) { settings.update(mode) }
                    }
                }
                IosHairline(startIndent = 16.dp)
                Column(Modifier.padding(16.dp)) {
                    Text("Accent Color", style = IosType.body, color = c.label)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        AccentOptions.forEachIndexed { index, (_, light, dark) ->
                            val color = if (c.isDark) dark else light
                            val selected = settings.accentIndex == index
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .then(if (selected) Modifier.border(3.dp, c.cell, CircleShape) else Modifier)
                                    .iosPressFade { settings.updateAccent(index) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                IosHairline(startIndent = 16.dp)
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Text Size", style = IosType.body, color = c.label, modifier = Modifier.weight(1f))
                        Text("A", fontSize = 13.sp, color = c.secondaryLabel)
                        Spacer(Modifier.width(6.dp))
                        Text("A", fontSize = 20.sp, color = c.secondaryLabel)
                    }
                    Spacer(Modifier.height(12.dp))
                    IosSegmentedControl(
                        options = listOf("Small", "Default", "Large", "Larger"),
                        selectedIndex = TextScales.indexOfFirst { kotlin.math.abs(it - settings.textScale) < 0.01f }.coerceAtLeast(1),
                        onSelect = { settings.updateTextScale(TextScales[it]) }
                    )
                }
            }
        }

        item(key = "signout") {
            IosSection {
                IosRow(
                    title = "Sign Out",
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    iconBadge = c.red,
                    titleColor = c.red,
                    onClick = { confirmSignOut = true }
                )
            }
        }

        item(key = "version") {
            Text(
                "Flash IQ · Version 2.0",
                style = IosType.footnote,
                color = c.tertiaryLabel,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (confirmSignOut) {
        IosAlert(
            title = "Sign Out?",
            message = "You’ll need your email and password to sign back in.",
            confirmText = "Sign Out",
            destructive = true,
            onConfirm = {
                StudyCache.clear(context)
                Reminders.cancel(context)
                settings.updateReminder(false)
                onLogout()
            },
            onDismiss = { confirmSignOut = false }
        )
    }
}

/** Phone thumbnail + radio check, like Display & Brightness. */
@Composable
private fun AppearanceOption(mode: ThemeMode, selected: Boolean, onClick: () -> Unit) {
    val c = Ios.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    ) {
        Box(
            Modifier
                .size(width = 64.dp, height = 112.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(
                    width = if (selected) 2.5.dp else 0.5.dp,
                    color = if (selected) c.accent else c.separator,
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            when (mode) {
                ThemeMode.LIGHT -> PhonePreview(LightIosColors.groupedBackground, LightIosColors.cell, c.accent, Modifier.fillMaxWidth())
                ThemeMode.DARK -> PhonePreview(DarkIosColors.groupedBackground, DarkIosColors.cell, c.accent, Modifier.fillMaxWidth())
                ThemeMode.SYSTEM -> Row {
                    PhonePreview(LightIosColors.groupedBackground, LightIosColors.cell, c.accent, Modifier.weight(1f))
                    PhonePreview(DarkIosColors.groupedBackground, DarkIosColors.cell, c.accent, Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(mode.label, style = IosType.subheadline.copy(fontWeight = FontWeight.Medium), color = c.label)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selected) c.accent else Color.Transparent)
                .border(1.5.dp, if (selected) c.accent else c.tertiaryLabel, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun PhonePreview(background: Color, cell: Color, accent: Color, modifier: Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .height(112.dp)
            .background(background)
            .padding(horizontal = 6.dp, vertical = 14.dp)
    ) {
        Box(Modifier.width(26.dp).height(6.dp).clip(CircleShape).background(Color(0xFF8E8E93)))
        repeat(3) {
            Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(4.dp)).background(cell))
        }
        Box(Modifier.width(18.dp).height(6.dp).clip(CircleShape).background(accent))
    }
}
