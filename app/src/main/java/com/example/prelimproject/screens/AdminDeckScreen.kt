package com.example.prelimproject.screens

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.prelimproject.models.Flashcard
import com.example.prelimproject.models.FlashcardFactory
import com.example.prelimproject.models.FlashcardViewModel
import com.example.prelimproject.models.GroupViewModel
import com.example.prelimproject.models.Roles
import com.example.prelimproject.models.StudentGroup
import com.example.prelimproject.models.SubjectViewModel
import com.example.prelimproject.models.User
import com.example.prelimproject.models.UserViewModel
import com.example.prelimproject.models.firebaseErrorMessage
import com.example.prelimproject.ui.components.IosActionButton
import com.example.prelimproject.ui.components.IosAlert
import com.example.prelimproject.ui.components.IosAvatar
import com.example.prelimproject.ui.components.IosBackButton
import com.example.prelimproject.ui.components.IosCheckCircle
import com.example.prelimproject.ui.components.IosEmptyState
import com.example.prelimproject.ui.components.IosHairline
import com.example.prelimproject.ui.components.IosIconButton
import com.example.prelimproject.ui.components.IosLargeTitlePage
import com.example.prelimproject.ui.components.IosPill
import com.example.prelimproject.ui.components.IosPrimaryButton
import com.example.prelimproject.ui.components.IosRow
import com.example.prelimproject.ui.components.IosSearchBar
import com.example.prelimproject.ui.components.IosSection
import com.example.prelimproject.ui.components.IosSheet
import com.example.prelimproject.ui.components.IosTextButton
import com.example.prelimproject.ui.components.IosTextField
import com.example.prelimproject.ui.components.SubjectIcon
import com.example.prelimproject.ui.components.SwipeToDeleteRow
import com.example.prelimproject.ui.components.deckColor
import com.example.prelimproject.ui.components.dueLabel
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosType
import kotlinx.coroutines.launch

/** Admin view of one deck: quick actions, then every card in the deck. */
@Composable
fun AdminDeckScreen(
    subjectId: String,
    userViewModel: UserViewModel,
    subjectViewModel: SubjectViewModel,
    flashcardViewModel: FlashcardViewModel,
    groupViewModel: GroupViewModel,
    onBack: () -> Unit,
    onEditCard: (cardId: String) -> Unit,
    onNewCard: () -> Unit,
    onPreview: () -> Unit
) {
    val c = Ios.colors
    val context = LocalContext.current
    val users by userViewModel.users.collectAsState()
    val subjects by subjectViewModel.subjects.collectAsState()
    val flashcards by flashcardViewModel.flashcards.collectAsState()
    val groups by groupViewModel.groups.collectAsState()
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var reordering by rememberSaveable { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showAssign by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pendingCardDelete by remember { mutableStateOf<Flashcard?>(null) }
    var errorText by remember { mutableStateOf("") }
    val onError: (Throwable) -> Unit = { errorText = firebaseErrorMessage(it) }

    val deck = subjects.firstOrNull { it.id == subjectId }
    val students = users.filter { it.role != Roles.ADMIN }
    val studentIds = students.map { it.id }.toSet()
    val cards = flashcards.filter { it.subjectId == subjectId }.sortedBy { it.order }
    val visible = if (reordering) cards else cards.filter { query.isBlank() || it.question.contains(query, true) || it.answer.contains(query, true) }
    val fullStudents = deckStudentIds(cards).count { it in studentIds }
    val color = deck?.deckColor(c) ?: c.accent
    val deadline = deck?.let { dueLabel(it.dueDate) }

    if (userViewModel.currentUser?.role != Roles.ADMIN) {
        AccessDenied(onBack)
        return
    }

    /** Saves a new card order, reusing the deck's existing order values so other cards keep their positions. */
    fun commitOrder(newOrder: List<Flashcard>) {
        var slots = cards.map { it.order }.sorted()
        if (slots.toSet().size < slots.size) slots = slots.indices.map { slots.first() + it }
        val changed = newOrder.mapIndexedNotNull { i, card -> if (card.order != slots[i]) card.copy(order = slots[i]) else null }
        if (changed.isNotEmpty()) scope.launch { flashcardViewModel.saveAll(changed).onFailure(onError) }
    }

    fun exportCsv() {
        val csv = buildString {
            appendLine("term,definition,hint")
            cards.forEach { appendLine(listOf(it.question, it.answer, it.hint).joinToString(",") { field -> csvQuote(field) }) }
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${deck?.title ?: "Deck"}.csv")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(send, "Export Deck"))
    }

    IosLargeTitlePage(
        title = deck?.title ?: "Deck",
        subtitle = deck?.description?.takeIf { it.isNotBlank() },
        leading = { IosBackButton("Decks", onBack) },
        trailing = {
            if (reordering) IosTextButton("Done", { reordering = false }, bold = true)
            else if (deck != null) IosTextButton("Edit", { showEdit = true })
        }
    ) {
        item(key = "summary") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp)
            ) {
                SubjectIcon(deck, size = 34.dp)
                Spacer(Modifier.width(2.dp))
                IosPill("${cards.size} cards", color)
                IosPill("$fullStudents student${if (fullStudents == 1) "" else "s"}", c.green)
                if (deadline != null) IosPill(deadline.first, if (deadline.second) c.red else c.orange)
            }
        }

        item(key = "actions") {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 28.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IosActionButton(Icons.AutoMirrored.Outlined.PlaylistAdd, "Add Card", onNewCard, Modifier.weight(1f))
                    IosActionButton(Icons.Outlined.Group, "Assign", { showAssign = true }, Modifier.weight(1f), enabled = cards.isNotEmpty())
                    IosActionButton(Icons.Outlined.PlayArrow, "Preview", onPreview, Modifier.weight(1f), enabled = cards.isNotEmpty())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IosActionButton(Icons.Outlined.FileDownload, "Import", { showImport = true }, Modifier.weight(1f))
                    IosActionButton(Icons.Outlined.FileUpload, "Export", ::exportCsv, Modifier.weight(1f), enabled = cards.isNotEmpty())
                    IosActionButton(
                        Icons.Outlined.SwapVert, if (reordering) "Done" else "Reorder",
                        { reordering = !reordering }, Modifier.weight(1f), enabled = cards.size > 1
                    )
                }
            }
        }

        if (cards.isEmpty()) {
            item {
                IosEmptyState(Icons.Outlined.Style, "No Cards Yet", "Add cards one by one, or import a whole list from a spreadsheet.")
                IosPrimaryButton("Add First Card", onNewCard, Modifier.padding(horizontal = 40.dp))
            }
            return@IosLargeTitlePage
        }

        if (cards.size > 6 && !reordering) {
            item { IosSearchBar(query, { query = it }, Modifier.padding(bottom = 20.dp), placeholder = "Search cards") }
        }

        item(key = "cards") {
            IosSection(
                header = if (reordering) "Reorder Cards" else "Cards (${visible.size})",
                footer = if (reordering) "Drag the ≡ handle to move a card. Students study cards in this order." else "Swipe a card left to delete it."
            ) {
                if (reordering) {
                    ReorderableCardList(cards, onCommit = ::commitOrder)
                } else visible.forEachIndexed { index, card ->
                    if (index > 0) IosHairline(startIndent = 16.dp)
                    val assigned = card.assignedUserIds.count { it in studentIds }
                    run {
                        SwipeToDeleteRow(onDelete = { pendingCardDelete = card }) {
                            TermRow(
                                term = card.question,
                                definition = card.answer,
                                hasImage = card.imageData.isNotBlank(),
                                meta = if (assigned == 0) "Unassigned" else "$assigned",
                                warn = assigned == 0,
                                onClick = { onEditCard(card.id) }
                            )
                        }
                    }
                }
                if (visible.isEmpty()) IosRow(title = "No matching cards", titleColor = c.secondaryLabel)
            }
        }
    }

    if (showEdit && deck != null) {
        DeckSheet(
            title = "Edit Deck",
            confirmText = "Save",
            initial = deck,
            onDismiss = { showEdit = false },
            onSave = { title, description, hex, icon, due ->
                scope.launch {
                    subjectViewModel.save(deck.copy(title = title, description = description, color = hex, icon = icon, dueDate = due))
                        .onFailure(onError)
                }
            },
            onDelete = { confirmDelete = true }
        )
    }

    if (showAssign) {
        AssignDeckSheet(
            students = students,
            groups = groups,
            cardsCount = cards.size,
            countFor = { id -> cards.count { id in it.assignedUserIds } },
            onDismiss = { showAssign = false },
            onDone = { selected ->
                // Selected students get every card; unselected students are removed from the deck.
                val changed = cards.mapNotNull { card ->
                    val updated = (card.assignedUserIds.filter { it !in studentIds } + selected).distinct()
                    if (updated.toSet() != card.assignedUserIds.toSet()) card.copy(assignedUserIds = updated) else null
                }
                scope.launch { flashcardViewModel.saveAll(changed).onFailure(onError) }
            }
        )
    }

    if (showImport) {
        ImportSheet(
            onDismiss = { showImport = false },
            onImport = { rows ->
                val assignees = deckStudentIds(cards).toList()
                val start = (cards.maxOfOrNull { it.order } ?: System.currentTimeMillis()) + 1
                val now = System.currentTimeMillis()
                val newCards = rows.mapIndexed { i, (term, definition, hint) ->
                    FlashcardFactory.create(
                        subjectId = subjectId,
                        question = term,
                        answer = definition,
                        hint = hint,
                        assignedUserIds = assignees,
                        id = "${now}_$i",
                        createdAt = now,
                        order = start + i
                    )
                }
                scope.launch { flashcardViewModel.saveAll(newCards).onFailure(onError) }
            }
        )
    }

    pendingCardDelete?.let { card ->
        IosAlert(
            title = "Delete Card?",
            message = "“${card.question.take(60)}” will be removed for everyone.",
            confirmText = "Delete",
            destructive = true,
            onConfirm = { scope.launch { flashcardViewModel.delete(card.id).onFailure(onError) } },
            onDismiss = { pendingCardDelete = null }
        )
    }

    if (confirmDelete && deck != null) {
        IosAlert(
            title = "Delete “${deck.title}”?",
            message = if (cards.isNotEmpty()) "This also deletes its ${cards.size} card${if (cards.size == 1) "" else "s"}. This can’t be undone." else "This can’t be undone.",
            confirmText = "Delete",
            destructive = true,
            onConfirm = {
                showEdit = false
                scope.launch {
                    subjectViewModel.remove(deck.id).onSuccess { onBack() }.onFailure(onError)
                }
            },
            onDismiss = { confirmDelete = false }
        )
    }

    if (errorText != "") {
        IosAlert("Something Went Wrong", errorText, "OK", onConfirm = {}, onDismiss = { errorText = "" }, dismissText = null)
    }
}

/**
 * iOS-style edit-mode list: drag a row by its handle; the other rows make room as it passes.
 * The new order is saved once the finger lifts.
 */
@Composable
private fun ReorderableCardList(cards: List<Flashcard>, onCommit: (List<Flashcard>) -> Unit) {
    val c = Ios.colors
    val haptics = LocalHapticFeedback.current
    val items = remember { mutableStateListOf<Flashcard>() }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val rowHeight = 56.dp
    val rowPx = with(LocalDensity.current) { rowHeight.toPx() }

    // Follow live Firestore updates, except mid-drag.
    LaunchedEffect(cards) {
        if (draggingId == null) {
            items.clear()
            items.addAll(cards)
        }
    }

    fun swap(i: Int, j: Int) {
        val t = items[i]
        items[i] = items[j]
        items[j] = t
    }

    fun endDrag() {
        draggingId = null
        dragOffset = 0f
        onCommit(items.toList())
    }

    Column {
        items.forEachIndexed { index, card ->
            key(card.id) {
                val dragging = card.id == draggingId
                val lift by animateDpAsState(if (dragging) 12.dp else 0.dp, label = "lift")
                val scale by animateFloatAsState(if (dragging) 1.03f else 1f, label = "liftScale")
                val separator = c.separator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (dragging) dragOffset else 0f
                            scaleX = scale
                            scaleY = scale
                        }
                        .shadow(lift, RoundedCornerShape(12.dp))
                        .background(if (dragging) c.elevated else c.cell)
                        .drawBehind {
                            if (index > 0 && !dragging) {
                                drawRect(separator, topLeft = androidx.compose.ui.geometry.Offset(16.dp.toPx(), 0f),
                                    size = androidx.compose.ui.geometry.Size(size.width, 0.5.dp.toPx()))
                            }
                        }
                        .fillMaxWidth()
                        .height(rowHeight)
                        .padding(start = 16.dp)
                ) {
                    Text("${index + 1}", style = IosType.subheadline, color = c.secondaryLabel, modifier = Modifier.width(30.dp))
                    Text(card.question, style = IosType.body, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(rowHeight)
                            .pointerInput(card.id) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggingId = card.id
                                        dragOffset = 0f
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDragEnd = ::endDrag,
                                    onDragCancel = ::endDrag,
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount.y
                                        val i = items.indexOfFirst { it.id == card.id }
                                        if (dragOffset > rowPx / 2 && i < items.lastIndex) {
                                            swap(i, i + 1)
                                            dragOffset -= rowPx
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        } else if (dragOffset < -rowPx / 2 && i > 0) {
                                            swap(i, i - 1)
                                            dragOffset += rowPx
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                )
                            }
                    ) {
                        Icon(Icons.Filled.DragHandle, contentDescription = "Drag to reorder", tint = if (dragging) c.accent else c.tertiaryLabel)
                    }
                }
            }
        }
    }
}

private fun csvQuote(field: String): String =
    if (field.any { it == ',' || it == '"' || it == '\n' }) "\"" + field.replace("\"", "\"\"") + "\"" else field

/** Parses pasted rows: tab-separated (from a spreadsheet) or CSV with quotes. */
fun parseCardRows(text: String): List<Triple<String, String, String>> {
    fun splitCsv(line: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && quoted && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                ch == '"' -> quoted = !quoted
                ch == ',' && !quoted -> { out.add(sb.toString()); sb.clear() }
                else -> sb.append(ch)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }
    return text.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { line -> if ('\t' in line) line.split('\t') else splitCsv(line) }
        .map { cols -> cols.map { it.trim() } }
        .filter { it.size >= 2 && it[0].isNotEmpty() && it[1].isNotEmpty() }
        .filterNot { it[0].equals("term", true) && it[1].equals("definition", true) }
        .map { Triple(it[0], it[1], it.getOrElse(2) { "" }) }
}

@Composable
private fun ImportSheet(onDismiss: () -> Unit, onImport: (List<Triple<String, String, String>>) -> Unit) {
    val c = Ios.colors
    var text by remember { mutableStateOf("") }
    val rows = parseCardRows(text)
    IosSheet(
        title = "Import Cards",
        onDismiss = onDismiss,
        confirmText = if (rows.isEmpty()) "Import" else "Import ${rows.size}",
        confirmEnabled = rows.isNotEmpty(),
        onConfirm = { onImport(rows); true }
    ) {
        IosSection(
            header = "Paste Rows",
            footer = "One card per line: term, definition, optional hint. Separate with a comma or a tab — copying cells from Google Sheets or Excel works."
        ) {
            IosTextField(
                text, { text = it },
                placeholder = "Photosynthesis, How plants turn light into energy\nMitochondria, The powerhouse of the cell",
                singleLine = false,
                minLines = 6,
                textStyle = IosType.subheadline,
                keyboardOptions = KeyboardOptions.Default
            )
        }
        if (rows.isNotEmpty()) {
            IosSection(header = "Preview (${rows.size})") {
                rows.take(5).forEachIndexed { index, (term, definition, _) ->
                    if (index > 0) IosHairline(startIndent = 16.dp)
                    IosRow(title = term, subtitle = definition)
                }
                if (rows.size > 5) {
                    IosHairline(startIndent = 16.dp)
                    IosRow(title = "and ${rows.size - 5} more…", titleColor = c.secondaryLabel)
                }
            }
        }
    }
}

@Composable
private fun TermRow(term: String, definition: String, hasImage: Boolean, meta: String, warn: Boolean, onClick: () -> Unit) {
    val c = Ios.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val bg = animateColorAsState(if (pressed) c.cellPressed else c.cell, label = "termPress")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { drawRect(bg.value) }
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hasImage) {
                    Icon(Icons.Outlined.Image, null, tint = c.secondaryLabel, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(term, style = IosType.headline, color = c.label, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(2.dp))
            Text(definition, style = IosType.subheadline, color = c.secondaryLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!warn) Icon(Icons.Outlined.Group, null, tint = c.secondaryLabel, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(3.dp))
            Text(meta, style = IosType.footnote, color = if (warn) c.orange else c.secondaryLabel)
            Icon(Icons.Filled.ChevronRight, null, tint = c.tertiaryLabel, modifier = Modifier.size(22.dp))
        }
    }
}

/** Assign the whole deck: checked students get every card in it. Groups select many at once. */
@Composable
private fun AssignDeckSheet(
    students: List<User>,
    groups: List<StudentGroup>,
    cardsCount: Int,
    countFor: (String) -> Int,
    onDismiss: () -> Unit,
    onDone: (List<String>) -> Unit
) {
    val c = Ios.colors
    val selected = remember {
        mutableStateListOf<String>().apply { addAll(students.filter { countFor(it.id) == cardsCount }.map { it.id }) }
    }
    var query by remember { mutableStateOf("") }
    val studentIds = students.map { it.id }.toSet()
    val filtered = students
        .filter { query.isBlank() || it.username.contains(query, true) || it.email.contains(query, true) }
        .sortedBy { it.username.lowercase() }
    val allSelected = students.isNotEmpty() && students.all { it.id in selected }

    IosSheet(
        title = "Assign Deck",
        onDismiss = onDismiss,
        confirmText = "Done",
        onConfirm = { onDone(selected.toList()); true }
    ) {
        if (students.isEmpty()) {
            IosSection(footer = "Students appear here once they sign up or you add them in the Students tab.") {
                IosRow(title = "No students yet", titleColor = c.secondaryLabel)
            }
        } else {
            if (groups.isNotEmpty()) {
                IosSection(header = "Groups", footer = "Tap a group to add or remove all of its members.") {
                    groups.forEachIndexed { index, group ->
                        if (index > 0) IosHairline(startIndent = 60.dp)
                        val members = group.memberIds.filter { it in studentIds }
                        val all = members.isNotEmpty() && members.all { it in selected }
                        IosRow(
                            title = group.name,
                            subtitle = "${members.size} students",
                            icon = Icons.Outlined.Groups,
                            iconBadge = c.teal,
                            checked = all,
                            onClick = {
                                if (all) selected.removeAll(members.toSet())
                                else members.forEach { if (it !in selected) selected.add(it) }
                            }
                        )
                    }
                }
            }
            IosSearchBar(query, { query = it }, Modifier.padding(bottom = 16.dp), placeholder = "Search students")
            IosSection {
                IosRow(
                    title = if (allSelected) "Deselect All" else "Select All Students",
                    titleColor = c.accent,
                    onClick = {
                        if (allSelected) selected.clear()
                        else students.forEach { if (it.id !in selected) selected.add(it.id) }
                    }
                )
            }
            IosSection(
                header = "${selected.size} of ${students.size} selected",
                footer = "Checked students get all $cardsCount cards. Unchecking removes the deck from them."
            ) {
                filtered.forEachIndexed { index, student ->
                    if (index > 0) IosHairline(startIndent = 104.dp)
                    val partial = countFor(student.id)
                    IosRow(
                        title = student.username,
                        subtitle = when (partial) {
                            0 -> student.email
                            cardsCount -> "Has the whole deck"
                            else -> "Has $partial of $cardsCount cards"
                        },
                        leading = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IosCheckCircle(student.id in selected)
                                Spacer(Modifier.width(12.dp))
                                IosAvatar(student.username)
                            }
                        },
                        onClick = { if (student.id in selected) selected.remove(student.id) else selected.add(student.id) }
                    )
                }
            }
        }
    }
}
