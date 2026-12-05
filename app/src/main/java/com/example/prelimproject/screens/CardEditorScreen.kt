package com.example.prelimproject.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.ui.platform.LocalContext
import com.example.prelimproject.ui.components.CardImage
import com.example.prelimproject.ui.components.CardImages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.prelimproject.models.FlashcardFactory
import com.example.prelimproject.models.FlashcardViewModel
import com.example.prelimproject.models.Roles
import com.example.prelimproject.models.SubjectViewModel
import com.example.prelimproject.models.User
import com.example.prelimproject.models.UserViewModel
import com.example.prelimproject.models.firebaseErrorMessage
import com.example.prelimproject.models.newId
import com.example.prelimproject.ui.components.DeckIcon
import com.example.prelimproject.ui.components.IosAlert
import com.example.prelimproject.ui.components.IosAvatar
import com.example.prelimproject.ui.components.IosHairline
import com.example.prelimproject.ui.components.IosNavBar
import com.example.prelimproject.ui.components.IosRow
import com.example.prelimproject.ui.components.IosSearchBar
import com.example.prelimproject.ui.components.IosSection
import com.example.prelimproject.ui.components.IosSheet
import com.example.prelimproject.ui.components.IosTextButton
import com.example.prelimproject.ui.components.IosTextField
import com.example.prelimproject.ui.components.IosTintedButton
import com.example.prelimproject.ui.components.deckColor
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Modal card form. New cards default to the deck's students, and
 * "Save & Add Another" keeps the deck and students so admins can type a whole deck quickly.
 */
@Composable
fun CardEditorScreen(
    cardId: String,
    initialSubjectId: String,
    userViewModel: UserViewModel,
    subjectViewModel: SubjectViewModel,
    flashcardViewModel: FlashcardViewModel,
    onClose: () -> Unit
) {
    val c = Ios.colors
    val users by userViewModel.users.collectAsState()
    val subjects by subjectViewModel.subjects.collectAsState()
    val flashcards by flashcardViewModel.flashcards.collectAsState()
    val scope = rememberCoroutineScope()
    val frontFocus = remember { FocusRequester() }

    val isEditing = cardId != ""
    val editingCard = flashcards.firstOrNull { it.id == cardId }
    val students = users.filter { it.role != Roles.ADMIN }
    val studentIds = students.map { it.id }.toSet()

    var front by rememberSaveable { mutableStateOf("") }
    var back by rememberSaveable { mutableStateOf("") }
    var hint by rememberSaveable { mutableStateOf("") }
    var imageData by remember { mutableStateOf("") }
    var imageLoading by remember { mutableStateOf(false) }
    var dirty by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }
    val context = LocalContext.current
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            imageLoading = true
            scope.launch {
                val encoded = withContext(Dispatchers.Default) { CardImages.encode(context, uri) }
                imageLoading = false
                if (encoded != null) {
                    imageData = encoded
                    dirty = true
                } else {
                    errorText = "That image couldn’t be loaded."
                }
            }
        }
    }
    var subjectId by rememberSaveable { mutableStateOf(initialSubjectId) }
    val assignedIds = remember { mutableStateListOf<String>() }
    var assignTouched by remember { mutableStateOf(false) }
    var loaded by rememberSaveable { mutableStateOf(!isEditing) }
    var addedCount by remember { mutableIntStateOf(0) }
    var showSaved by remember { mutableStateOf(false) }

    var showDeckMenu by remember { mutableStateOf(false) }
    var showAssign by remember { mutableStateOf(false) }
    var showDiscard by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    val effectiveSubjectId = subjectId.ifBlank { subjects.firstOrNull()?.id ?: "" }
    val deck = subjects.firstOrNull { it.id == effectiveSubjectId }

    LaunchedEffect(editingCard) {
        val card = editingCard
        if (card != null && !loaded) {
            front = card.question
            back = card.answer
            hint = card.hint
            imageData = card.imageData
            subjectId = card.subjectId
            assignedIds.clear()
            assignedIds.addAll(card.assignedUserIds)
            loaded = true
        }
    }

    // New cards start with the students who already have the whole deck.
    LaunchedEffect(effectiveSubjectId, flashcards.size) {
        if (!isEditing && !assignTouched) {
            assignedIds.clear()
            assignedIds.addAll(deckStudentIds(flashcards.filter { it.subjectId == effectiveSubjectId }))
        }
    }

    LaunchedEffect(Unit) {
        if (!isEditing) frontFocus.requestFocus()
    }

    val canSave = front.isNotBlank() && back.isNotBlank() && effectiveSubjectId != "" && !saving
    val assignedCount = assignedIds.count { it in studentIds }

    fun close() {
        if (dirty) showDiscard = true else onClose()
    }

    /** New cards go to the end of the deck. */
    fun nextOrder(): Long =
        (flashcards.filter { it.subjectId == effectiveSubjectId }.maxOfOrNull { it.order } ?: System.currentTimeMillis()) + 1

    fun duplicate() {
        val source = editingCard ?: return
        val copy = source.copy(
            id = newId(),
            question = front.trim(),
            answer = back.trim(),
            hint = hint.trim(),
            subjectId = effectiveSubjectId,
            imageData = imageData,
            assignedUserIds = assignedIds.toList(),
            createdAt = System.currentTimeMillis(),
            order = source.order + 1
        )
        scope.launch {
            flashcardViewModel.save(copy)
                .onSuccess {
                    dirty = false
                    showSaved = true
                    launch {
                        delay(1600)
                        showSaved = false
                    }
                }
                .onFailure { errorText = firebaseErrorMessage(it) }
        }
    }

    fun save(addAnother: Boolean) {
        if (!canSave) return
        saving = true
        val card = FlashcardFactory.create(
            subjectId = effectiveSubjectId,
            question = front.trim(),
            answer = back.trim(),
            assignedUserIds = assignedIds.toList(),
            hint = hint.trim(),
            id = if (isEditing) cardId else newId(),
            createdAt = editingCard?.createdAt ?: System.currentTimeMillis(),
            imageData = imageData,
            order = editingCard?.order ?: nextOrder()
        )
        scope.launch {
            flashcardViewModel.save(card)
                .onSuccess {
                    if (addAnother) {
                        front = ""
                        back = ""
                        hint = ""
                        imageData = ""
                        dirty = false
                        addedCount++
                        showSaved = true
                        frontFocus.requestFocus()
                        launch {
                            delay(1600)
                            showSaved = false
                        }
                    } else {
                        onClose()
                    }
                }
                .onFailure { errorText = firebaseErrorMessage(it) }
            saving = false
        }
    }

    BackHandler(enabled = dirty) { showDiscard = true }

    if (userViewModel.currentUser?.role != Roles.ADMIN) {
        AccessDenied(onClose)
        return
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(c.groupedBackground)
            .imePadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            IosNavBar(
                title = if (isEditing) "Edit Card" else if (addedCount > 0) "New Card (${addedCount + 1})" else "New Card",
                leading = { IosTextButton(if (addedCount > 0 && !dirty) "Done" else "Cancel", ::close) },
                trailing = { IosTextButton("Save", { save(addAnother = false) }, bold = true, enabled = canSave) }
            )

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp)
            ) {
                IosSection(header = "Deck") {
                    Box {
                        IosRow(
                            title = deck?.title ?: "Choose a Deck",
                            leading = { DeckIcon(deck?.deckColor(c) ?: c.gray, size = 30.dp) },
                            trailing = {
                                Icon(Icons.Filled.UnfoldMore, null, tint = c.secondaryLabel, modifier = Modifier.size(20.dp))
                            },
                            onClick = { showDeckMenu = true }
                        )
                        DropdownMenu(
                            expanded = showDeckMenu,
                            onDismissRequest = { showDeckMenu = false },
                            containerColor = c.alertBackground
                        ) {
                            if (subjects.isEmpty()) {
                                DropdownMenuItem(text = { Text("Create a deck first") }, onClick = { showDeckMenu = false })
                            }
                            subjects.forEach { subject ->
                                DropdownMenuItem(
                                    text = { Text(subject.title, style = IosType.body) },
                                    leadingIcon = {
                                        if (subject.id == effectiveSubjectId) Icon(Icons.Filled.Check, null, tint = c.accent)
                                        else Spacer(Modifier.size(24.dp))
                                    },
                                    onClick = {
                                        subjectId = subject.id
                                        dirty = true
                                        showDeckMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                IosSection(header = "Front") {
                    IosTextField(
                        front, { front = it; dirty = true },
                        placeholder = "Term or question",
                        singleLine = false,
                        minLines = 2,
                        textStyle = IosType.headline,
                        modifier = Modifier.focusRequester(frontFocus)
                    )
                }
                IosSection(header = "Back") {
                    IosTextField(back, { back = it; dirty = true }, placeholder = "Definition or answer", singleLine = false, minLines = 3)
                }
                IosSection(header = "Image", footer = "Optional. Shown on the front of the card.") {
                    if (imageData.isNotBlank()) {
                        CardImage(imageData, Modifier.padding(12.dp))
                        IosHairline(startIndent = 16.dp)
                        Row {
                            IosRow(
                                title = "Replace",
                                titleColor = c.accent,
                                modifier = Modifier.weight(1f),
                                onClick = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            )
                            IosRow(
                                title = "Remove",
                                titleColor = c.red,
                                modifier = Modifier.weight(1f),
                                onClick = { imageData = ""; dirty = true }
                            )
                        }
                    } else {
                        IosRow(
                            title = if (imageLoading) "Adding Photo…" else "Add Photo",
                            icon = Icons.Outlined.AddPhotoAlternate,
                            iconBadge = c.purple,
                            titleColor = c.accent,
                            onClick = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        )
                    }
                }
                IosSection(header = "Hint", footer = "Optional. Students can reveal it before flipping the card.") {
                    IosTextField(hint, { hint = it; dirty = true }, placeholder = "A clue that helps recall", singleLine = false)
                }
                IosSection(
                    header = "Visible To",
                    footer = if (!isEditing) "New cards start with the students who already have this deck." else null
                ) {
                    IosRow(
                        title = "Students",
                        value = when {
                            students.isEmpty() -> "None yet"
                            assignedCount == students.size -> "All ${students.size}"
                            else -> "$assignedCount of ${students.size}"
                        },
                        showChevron = true,
                        onClick = { showAssign = true }
                    )
                }

                if (isEditing) {
                    IosSection(footer = "Change the deck above to move this card.") {
                        IosRow(
                            title = "Duplicate Card",
                            icon = Icons.Outlined.ContentCopy,
                            iconBadge = c.blue,
                            onClick = ::duplicate,
                        )
                    }
                    IosSection {
                        IosRow(title = "Delete Card", titleColor = c.red, onClick = { showDelete = true })
                    }
                }
            }

            if (!isEditing) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(c.chrome)
                ) {
                    IosHairline()
                    IosTintedButton(
                        text = "Save & Add Another",
                        onClick = { save(addAnother = true) },
                        enabled = canSave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // "Saved" toast, like the iOS HUD.
        AnimatedVisibility(
            visible = showSaved,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 100.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .shadow(12.dp, CircleShape, ambientColor = Color.Black.copy(0.2f), spotColor = Color.Black.copy(0.2f))
                    .clip(CircleShape)
                    .background(c.elevated)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Filled.CheckCircle, null, tint = c.green, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Card saved · $addedCount added",
                    style = IosType.subheadline.copy(fontWeight = FontWeight.SemiBold),
                    color = c.label
                )
            }
        }
    }

    if (showAssign) {
        AssignCardSheet(
            students = students,
            initiallySelected = assignedIds.toSet(),
            onDismiss = { showAssign = false },
            onDone = { selected ->
                assignedIds.clear()
                assignedIds.addAll(selected)
                assignTouched = true
                dirty = true
            }
        )
    }

    if (showDiscard) {
        IosAlert(
            title = "Discard Changes?",
            message = "This card hasn’t been saved.",
            confirmText = "Discard",
            dismissText = "Keep Editing",
            destructive = true,
            onConfirm = onClose,
            onDismiss = { showDiscard = false }
        )
    }

    if (showDelete) {
        IosAlert(
            title = "Delete Card?",
            message = "Students will no longer see it.",
            confirmText = "Delete",
            destructive = true,
            onConfirm = {
                scope.launch {
                    flashcardViewModel.delete(cardId)
                        .onSuccess { onClose() }
                        .onFailure { errorText = firebaseErrorMessage(it) }
                }
            },
            onDismiss = { showDelete = false }
        )
    }

    if (errorText != "") {
        IosAlert("Couldn’t Save", errorText, "OK", onConfirm = {}, onDismiss = { errorText = "" }, dismissText = null)
    }
}

@Composable
private fun AssignCardSheet(
    students: List<User>,
    initiallySelected: Set<String>,
    onDismiss: () -> Unit,
    onDone: (List<String>) -> Unit
) {
    val c = Ios.colors
    val selected = remember { mutableStateListOf<String>().apply { addAll(initiallySelected) } }
    var query by remember { mutableStateOf("") }
    val filtered = students
        .filter { query.isBlank() || it.username.contains(query, true) || it.email.contains(query, true) }
        .sortedBy { it.username.lowercase() }
    val allSelected = students.isNotEmpty() && students.all { it.id in selected }

    IosSheet(
        title = "Visible To",
        onDismiss = onDismiss,
        confirmText = "Done",
        onConfirm = { onDone(selected.toList()); true }
    ) {
        if (students.isEmpty()) {
            IosSection(footer = "Students appear here once they sign up or you add them.") {
                IosRow(title = "No students yet", titleColor = c.secondaryLabel)
            }
        } else {
            IosSearchBar(query, { query = it }, Modifier.padding(bottom = 16.dp), placeholder = "Search students")
            IosSection {
                IosRow(
                    title = if (allSelected) "Deselect All" else "Select All",
                    titleColor = c.accent,
                    onClick = {
                        if (allSelected) selected.clear()
                        else students.forEach { if (it.id !in selected) selected.add(it.id) }
                    }
                )
            }
            IosSection(header = "${selected.size} selected") {
                filtered.forEachIndexed { index, student ->
                    if (index > 0) IosHairline(startIndent = 66.dp)
                    IosRow(
                        title = student.username,
                        subtitle = student.email,
                        leading = { IosAvatar(student.username) },
                        checked = student.id in selected,
                        onClick = { if (student.id in selected) selected.remove(student.id) else selected.add(student.id) }
                    )
                }
            }
        }
    }
}

