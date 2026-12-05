package com.example.prelimproject.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.prelimproject.models.Flashcard
import com.example.prelimproject.models.FlashcardViewModel
import com.example.prelimproject.models.GroupViewModel
import com.example.prelimproject.models.Roles
import com.example.prelimproject.models.StudentGroup
import com.example.prelimproject.models.Subject
import com.example.prelimproject.models.SubjectViewModel
import com.example.prelimproject.models.User
import com.example.prelimproject.models.UserViewModel
import com.example.prelimproject.models.firebaseErrorMessage
import com.example.prelimproject.models.newId
import com.example.prelimproject.ui.components.DeckIcon
import com.example.prelimproject.ui.components.DeckIconOptions
import com.example.prelimproject.ui.components.IosAlert
import com.example.prelimproject.ui.components.IosAvatar
import com.example.prelimproject.ui.components.IosEmptyState
import com.example.prelimproject.ui.components.IosFloatingTabBar
import com.example.prelimproject.ui.components.IosHairline
import com.example.prelimproject.ui.components.IosIconButton
import com.example.prelimproject.ui.components.IosLargeTitlePage
import com.example.prelimproject.ui.components.IosPrimaryButton
import com.example.prelimproject.ui.components.IosRow
import com.example.prelimproject.ui.components.IosSearchBar
import com.example.prelimproject.ui.components.IosSection
import com.example.prelimproject.ui.components.IosSectionList
import com.example.prelimproject.ui.components.IosSegmentedControl
import com.example.prelimproject.ui.components.IosSheet
import com.example.prelimproject.ui.components.IosTab
import com.example.prelimproject.ui.components.IosTextButton
import com.example.prelimproject.ui.components.IosTextField
import com.example.prelimproject.ui.components.IosToggle
import com.example.prelimproject.ui.components.StatTile
import com.example.prelimproject.ui.components.SubjectIcon
import com.example.prelimproject.ui.components.deckColor
import com.example.prelimproject.ui.components.deckIconFor
import com.example.prelimproject.ui.components.dueLabel
import com.example.prelimproject.ui.components.iosPressFade
import com.example.prelimproject.ui.components.toHex
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosType
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Space the floating tab bar occupies over each tab's content. */
val TabBarClearance = 96.dp

private val AdminTabs = listOf(
    IosTab("Decks", Icons.Outlined.Style),
    IosTab("Students", Icons.Outlined.Group),
    IosTab("Settings", Icons.Outlined.Settings)
)

@Composable
fun AdminScreen(
    userViewModel: UserViewModel,
    subjectViewModel: SubjectViewModel,
    flashcardViewModel: FlashcardViewModel,
    groupViewModel: GroupViewModel,
    onOpenDeck: (String) -> Unit,
    onLogout: () -> Unit
) {
    val currentUser = userViewModel.currentUser
    val users by userViewModel.users.collectAsState()
    val subjects by subjectViewModel.subjects.collectAsState()
    val flashcards by flashcardViewModel.flashcards.collectAsState()
    val groups by groupViewModel.groups.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var errorText by remember { mutableStateOf("") }
    val reportError: (Throwable) -> Unit = { errorText = firebaseErrorMessage(it) }

    if (currentUser == null) {
        Box(Modifier.fillMaxSize())
        return
    }
    if (currentUser.role != Roles.ADMIN) {
        AccessDenied(onLogout)
        return
    }

    val students = users.filter { it.role != Roles.ADMIN }

    Box(
        Modifier
            .fillMaxSize()
            .background(Ios.colors.groupedBackground)
    ) {
        Crossfade(targetState = selectedTab, label = "adminTab") { tab ->
            when (tab) {
                0 -> DecksTab(subjects, flashcards, students, subjectViewModel, onOpenDeck, { selectedTab = 1 }, reportError)
                1 -> StudentsTab(students, groups, subjects, flashcards, userViewModel, flashcardViewModel, groupViewModel, reportError)
                else -> SettingsScreen(
                    userViewModel = userViewModel,
                    onBack = null,
                    onLogout = onLogout,
                    bottomContentPadding = TabBarClearance,
                    stats = listOf(
                        "Decks" to subjects.size,
                        "Cards" to flashcards.size,
                        "Students" to students.size,
                        "Groups" to groups.size
                    )
                )
            }
        }

        IosFloatingTabBar(
            tabs = AdminTabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (errorText != "") {
        IosAlert("Something Went Wrong", errorText, "OK", onConfirm = {}, onDismiss = { errorText = "" }, dismissText = null)
    }
}

@Composable
fun AccessDenied(onLogout: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Ios.colors.groupedBackground),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IosEmptyState(Icons.Outlined.Lock, "Access Denied", "Administrator privileges are required to open this page.")
            IosPrimaryButton("Go to Sign In", onLogout, Modifier.padding(horizontal = 40.dp))
        }
    }
}

/** Students that are on every card of a deck (i.e. "assigned the deck"). */
fun deckStudentIds(deckCards: List<Flashcard>): Set<String> =
    if (deckCards.isEmpty()) emptySet()
    else deckCards.map { it.assignedUserIds.toSet() }.reduce { acc, ids -> acc intersect ids }

// ---------------------------------------------------------------------------
// Decks tab — dashboard + deck list
// ---------------------------------------------------------------------------

@Composable
private fun DecksTab(
    subjects: List<Subject>,
    flashcards: List<Flashcard>,
    students: List<User>,
    subjectViewModel: SubjectViewModel,
    onOpenDeck: (String) -> Unit,
    onShowStudents: () -> Unit,
    onError: (Throwable) -> Unit
) {
    val c = Ios.colors
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var showNew by remember { mutableStateOf(false) }
    val studentIds = students.map { it.id }.toSet()
    val unassigned = flashcards.count { card -> card.assignedUserIds.none { it in studentIds } }
    val visible = subjects.filter { query.isBlank() || it.title.contains(query, true) }

    IosLargeTitlePage(
        title = "Decks",
        bottomContentPadding = TabBarClearance,
        trailing = { IosIconButton(Icons.Outlined.Add, "New deck", { showNew = true }, size = 28.dp) }
    ) {
        item(key = "stats") {
            Column(
                Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(Icons.Outlined.Style, c.blue, "${subjects.size}", "Decks", Modifier.weight(1f))
                    StatTile(Icons.Outlined.ViewAgenda, c.indigo, "${flashcards.size}", "Cards", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(Icons.Outlined.Group, c.green, "${students.size}", "Students", Modifier.weight(1f), onClick = onShowStudents)
                    StatTile(Icons.Outlined.PersonOff, if (unassigned > 0) c.orange else c.gray, "$unassigned", "Unassigned", Modifier.weight(1f))
                }
            }
        }

        if (subjects.isEmpty()) {
            item {
                IosEmptyState(Icons.Outlined.Style, "No Decks", "A deck is a set of flashcards for one subject. Create one to get started.")
                IosPrimaryButton("Create Deck", { showNew = true }, Modifier.padding(horizontal = 40.dp))
            }
            return@IosLargeTitlePage
        }

        if (subjects.size > 5) {
            item { IosSearchBar(query, { query = it }, Modifier.padding(bottom = 20.dp), placeholder = "Search decks") }
        }

        item(key = "decks") {
            IosSectionList(
                items = visible,
                header = "My Decks",
                largeHeader = true,
                dividerIndent = 66.dp,
                footer = if (unassigned > 0) "$unassigned card${if (unassigned == 1) " isn’t" else "s aren’t"} assigned to any student yet." else null
            ) { deck ->
                val deckCards = flashcards.filter { it.subjectId == deck.id }
                val assignedStudents = deckCards.flatMap { it.assignedUserIds }.toSet().count { it in studentIds }
                val due = dueLabel(deck.dueDate)
                IosRow(
                    title = deck.title,
                    subtitle = listOfNotNull(
                        "${deckCards.size} cards",
                        "$assignedStudents student${if (assignedStudents == 1) "" else "s"}",
                        due?.first
                    ).joinToString(" · "),
                    leading = { SubjectIcon(deck, size = 36.dp) },
                    showChevron = true,
                    onClick = { onOpenDeck(deck.id) }
                )
            }
        }
    }

    if (showNew) {
        DeckSheet(
            title = "New Deck",
            confirmText = "Create",
            initial = null,
            onDismiss = { showNew = false },
            onSave = { title, description, color, icon, dueDate ->
                scope.launch {
                    subjectViewModel.add(title, description, color, icon, dueDate)
                        .onSuccess(onOpenDeck)
                        .onFailure(onError)
                }
            }
        )
    }
}

/** Create or edit a deck: name, description, color, icon and an optional due date. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeckSheet(
    title: String,
    confirmText: String,
    initial: Subject?,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, colorHex: String, icon: String, dueDate: Long) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val c = Ios.colors
    var name by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var color by remember { mutableStateOf(initial?.deckColor(c) ?: c.blue) }
    var icon by remember { mutableStateOf(initial?.icon ?: "cards") }
    var dueDate by remember { mutableLongStateOf(initial?.dueDate ?: 0L) }
    var pickingDate by remember { mutableStateOf(false) }

    IosSheet(
        title = title,
        onDismiss = onDismiss,
        confirmText = confirmText,
        confirmEnabled = name.isNotBlank(),
        onConfirm = {
            onSave(name.trim(), description.trim(), color.toHex(), icon, dueDate)
            true
        }
    ) {
        Box(Modifier.fillMaxWidth().padding(bottom = 24.dp), contentAlignment = Alignment.Center) {
            DeckIcon(color, size = 84.dp, icon = deckIconFor(icon))
        }
        IosSection {
            IosTextField(name, { name = it }, placeholder = "Deck name")
            IosHairline(startIndent = 16.dp)
            IosTextField(description, { description = it }, placeholder = "Description (optional)")
        }
        IosSection(header = "Color") {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                c.deckPalette.forEach { option ->
                    val selected = option == color
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(option)
                            .then(if (selected) Modifier.border(3.dp, c.cell, CircleShape) else Modifier)
                            .iosPressFade { color = option },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        IosSection(header = "Icon") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 8,
                modifier = Modifier.fillMaxWidth().padding(14.dp)
            ) {
                DeckIconOptions.forEach { (key, vector) ->
                    val selected = key == icon
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) color else c.fill)
                            .iosPressFade { icon = key },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(vector, null, tint = if (selected) Color.White else c.secondaryLabel, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
        IosSection(header = "Deadline", footer = "Students see a countdown on the deck and get reminded as it gets close.") {
            IosRow(
                title = "Due Date",
                icon = Icons.Outlined.CalendarMonth,
                iconBadge = c.red,
                trailing = {
                    IosToggle(
                        checked = dueDate > 0,
                        onCheckedChange = { on ->
                            if (on) pickingDate = true else dueDate = 0L
                        }
                    )
                }
            )
            if (dueDate > 0) {
                IosHairline(startIndent = 60.dp)
                IosRow(
                    title = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault()).format(Date(dueDate)),
                    titleColor = c.accent,
                    onClick = { pickingDate = true }
                )
            }
        }
        if (onDelete != null) {
            IosSection {
                IosRow(title = "Delete Deck", titleColor = c.red, onClick = onDelete)
            }
        }
    }

    if (pickingDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = if (dueDate > 0) dueDate else System.currentTimeMillis() + 7 * 86_400_000L
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                IosTextButton("Done", {
                    // The picker returns UTC midnight; noon keeps the same calendar day in every time zone.
                    state.selectedDateMillis?.let { dueDate = it + 12 * 3_600_000L }
                    pickingDate = false
                }, bold = true)
            },
            dismissButton = { IosTextButton("Cancel", { pickingDate = false }) }
        ) {
            DatePicker(state = state)
        }
    }
}

// ---------------------------------------------------------------------------
// Students tab — people and class groups
// ---------------------------------------------------------------------------

@Composable
private fun StudentsTab(
    students: List<User>,
    groups: List<StudentGroup>,
    subjects: List<Subject>,
    flashcards: List<Flashcard>,
    userViewModel: UserViewModel,
    flashcardViewModel: FlashcardViewModel,
    groupViewModel: GroupViewModel,
    onError: (Throwable) -> Unit
) {
    val c = Ios.colors
    val scope = rememberCoroutineScope()
    var segment by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var showNew by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingGroup by remember { mutableStateOf<StudentGroup?>(null) }
    var pendingDelete by remember { mutableStateOf<User?>(null) }

    val filtered = students
        .filter { query.isBlank() || it.username.contains(query, true) || it.email.contains(query, true) }
        .sortedBy { it.username.lowercase() }
    val sections = filtered.groupBy { it.username.firstOrNull()?.uppercaseChar()?.takeIf(Char::isLetter) ?: '#' }.toSortedMap()

    IosLargeTitlePage(
        title = "Students",
        subtitle = "${students.size} students · ${groups.size} groups",
        bottomContentPadding = TabBarClearance,
        trailing = {
            if (segment == 0) IosIconButton(Icons.Outlined.PersonAdd, "New student", { showNew = true })
            else IosIconButton(Icons.Outlined.Add, "New group", { editingGroup = StudentGroup(newId(), "") }, size = 28.dp)
        }
    ) {
        item(key = "segment") {
            IosSegmentedControl(
                options = listOf("Students", "Groups"),
                selectedIndex = segment,
                onSelect = { segment = it },
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)
            )
        }

        if (segment == 1) {
            if (groups.isEmpty()) {
                item {
                    IosEmptyState(Icons.Outlined.Groups, "No Groups", "Groups are class sections. Assign a deck to a whole group in one tap.")
                    IosPrimaryButton("New Group", { editingGroup = StudentGroup(newId(), "") }, Modifier.padding(horizontal = 40.dp))
                }
            } else {
                item(key = "groups") {
                    IosSectionList(groups, dividerIndent = 60.dp, footer = "Use groups when assigning a deck to select everyone at once.") { group ->
                        val members = group.memberIds.count { id -> students.any { it.id == id } }
                        IosRow(
                            title = group.name,
                            subtitle = "$members student${if (members == 1) "" else "s"}",
                            icon = Icons.Outlined.Groups,
                            iconBadge = c.teal,
                            showChevron = true,
                            onClick = { editingGroup = group }
                        )
                    }
                }
            }
            return@IosLargeTitlePage
        }

        item { IosSearchBar(query, { query = it }, Modifier.padding(bottom = 20.dp), placeholder = "Search students") }
        when {
            students.isEmpty() -> item {
                IosEmptyState(Icons.Outlined.Group, "No Students", "Students can sign up from the sign-in screen, or you can add them here.")
                IosPrimaryButton("Add Student", { showNew = true }, Modifier.padding(horizontal = 40.dp))
            }
            filtered.isEmpty() -> item { IosEmptyState(Icons.Outlined.Group, "No Results", "No students match “$query”.") }
            else -> sections.forEach { (letter, group) ->
                item(key = "letter-$letter") {
                    IosSectionList(items = group, header = letter.toString(), dividerIndent = 66.dp) { student ->
                        val decks = subjects.count { deck -> flashcards.any { it.subjectId == deck.id && student.id in it.assignedUserIds } }
                        IosRow(
                            title = student.username,
                            subtitle = student.email,
                            leading = { IosAvatar(student.username) },
                            value = "$decks deck${if (decks == 1) "" else "s"}",
                            showChevron = true,
                            onClick = { editingId = student.id }
                        )
                    }
                }
            }
        }
    }

    if (showNew) {
        NewStudentSheet(
            onDismiss = { showNew = false },
            onCreate = { username, email, password ->
                scope.launch { userViewModel.addStudent(username, email, password).onFailure(onError) }
            }
        )
    }

    editingGroup?.let { group ->
        GroupSheet(
            group = group,
            isNew = groups.none { it.id == group.id },
            students = students,
            onDismiss = { editingGroup = null },
            onSave = { scope.launch { groupViewModel.save(it).onFailure(onError) } },
            onDelete = { scope.launch { groupViewModel.delete(group.id).onFailure(onError) } }
        )
    }

    // Look the student up live so deck toggles reflect saved changes.
    students.firstOrNull { it.id == editingId }?.let { student ->
        var username by remember(student.id) { mutableStateOf(student.username) }
        IosSheet(
            title = "Student",
            onDismiss = { editingId = null },
            confirmText = "Done",
            confirmEnabled = username.isNotBlank(),
            onConfirm = {
                if (username.trim() != student.username) {
                    scope.launch { userViewModel.rename(student.id, username.trim()).onFailure(onError) }
                }
                true
            }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                IosAvatar(username.ifBlank { student.username }, size = 88.dp)
                Spacer(Modifier.height(10.dp))
                Text(username.ifBlank { student.username }, style = IosType.title2, color = c.label)
                Text(student.email, style = IosType.subheadline, color = c.secondaryLabel)
            }
            IosSection(header = "Profile") {
                IosTextField(username, { username = it }, placeholder = "Username", label = "Username")
            }
            val memberOf = groups.filter { student.id in it.memberIds }
            if (memberOf.isNotEmpty()) {
                IosSection(header = "Groups") {
                    IosRow(title = memberOf.joinToString { it.name }, icon = Icons.Outlined.Groups, iconBadge = c.teal)
                }
            }
            val decksWithCards = subjects.filter { deck -> flashcards.any { it.subjectId == deck.id } }
            IosSection(
                header = "Decks",
                footer = if (decksWithCards.isEmpty()) "Create a deck with cards to assign it." else "Turning a deck on gives this student every card in it."
            ) {
                decksWithCards.forEachIndexed { index, deck ->
                    if (index > 0) IosHairline(startIndent = 60.dp)
                    val deckCards = flashcards.filter { it.subjectId == deck.id }
                    val onCount = deckCards.count { student.id in it.assignedUserIds }
                    IosRow(
                        title = deck.title,
                        subtitle = "$onCount of ${deckCards.size} cards",
                        leading = { SubjectIcon(deck, size = 30.dp) },
                        trailing = {
                            IosToggle(
                                checked = onCount == deckCards.size,
                                onCheckedChange = { on ->
                                    val changed = deckCards.mapNotNull { card ->
                                        val has = student.id in card.assignedUserIds
                                        when {
                                            on && !has -> card.copy(assignedUserIds = card.assignedUserIds + student.id)
                                            !on && has -> card.copy(assignedUserIds = card.assignedUserIds - student.id)
                                            else -> null
                                        }
                                    }
                                    scope.launch { flashcardViewModel.saveAll(changed).onFailure(onError) }
                                }
                            )
                        }
                    )
                }
            }
            IosSection(footer = "Removes the account and unassigns it from every card.") {
                IosRow(title = "Delete Student", titleColor = c.red, onClick = { pendingDelete = student })
            }
        }
    }

    pendingDelete?.let { student ->
        IosAlert(
            title = "Delete “${student.username}”?",
            message = "They will lose access to all of their flashcards.",
            confirmText = "Delete",
            destructive = true,
            onConfirm = {
                editingId = null
                scope.launch { userViewModel.remove(student.id).onFailure(onError) }
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun GroupSheet(
    group: StudentGroup,
    isNew: Boolean,
    students: List<User>,
    onDismiss: () -> Unit,
    onSave: (StudentGroup) -> Unit,
    onDelete: () -> Unit
) {
    val c = Ios.colors
    var name by remember { mutableStateOf(group.name) }
    val members = remember { mutableStateListOf<String>().apply { addAll(group.memberIds) } }
    var confirmDelete by remember { mutableStateOf(false) }
    IosSheet(
        title = if (isNew) "New Group" else "Group",
        onDismiss = onDismiss,
        confirmText = if (isNew) "Create" else "Save",
        confirmEnabled = name.isNotBlank(),
        onConfirm = {
            onSave(group.copy(name = name.trim(), memberIds = members.toList()))
            true
        }
    ) {
        IosSection(footer = "For example “BSIT 2A” or “Monday class”.") {
            IosTextField(name, { name = it }, placeholder = "Group name")
        }
        IosSection(header = "Members (${members.size})") {
            if (students.isEmpty()) IosRow(title = "No students yet", titleColor = c.secondaryLabel)
            students.sortedBy { it.username.lowercase() }.forEachIndexed { index, student ->
                if (index > 0) IosHairline(startIndent = 66.dp)
                IosRow(
                    title = student.username,
                    subtitle = student.email,
                    leading = { IosAvatar(student.username) },
                    checked = student.id in members,
                    onClick = { if (student.id in members) members.remove(student.id) else members.add(student.id) }
                )
            }
        }
        if (!isNew) {
            IosSection {
                IosRow(title = "Delete Group", titleColor = c.red, onClick = { confirmDelete = true })
            }
        }
    }
    if (confirmDelete) {
        IosAlert(
            title = "Delete “${group.name}”?",
            message = "Students stay assigned to their decks.",
            confirmText = "Delete",
            destructive = true,
            onConfirm = {
                onDelete()
                onDismiss()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun NewStudentSheet(
    onDismiss: () -> Unit,
    onCreate: (String, String, String) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    IosSheet(
        title = "New Student",
        onDismiss = onDismiss,
        confirmText = "Add",
        confirmEnabled = username.isNotBlank() && email.isNotBlank() && password.isNotBlank(),
        onConfirm = {
            when {
                !email.contains("@") -> { error = "Enter a valid email address."; false }
                password.length < 6 -> { error = "Password must be at least 6 characters."; false }
                else -> { onCreate(username.trim(), email.trim(), password); true }
            }
        }
    ) {
        Box(Modifier.fillMaxWidth().padding(bottom = 24.dp), contentAlignment = Alignment.Center) {
            IosAvatar(username.ifBlank { "?" }, size = 88.dp)
        }
        IosSection(footer = error.ifBlank { "The student signs in with this email and password." }) {
            IosTextField(username, { username = it; error = "" }, placeholder = "Required", label = "Username")
            IosHairline(startIndent = 16.dp)
            IosTextField(
                email, { email = it; error = "" },
                placeholder = "name@school.edu",
                label = "Email",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
            )
            IosHairline(startIndent = 16.dp)
            IosTextField(
                password, { password = it; error = "" },
                placeholder = "6+ characters",
                label = "Password",
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
            )
        }
    }
}
