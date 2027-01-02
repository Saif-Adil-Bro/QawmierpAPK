package com.qawmierp.apk.ui.messaging

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.dto.ConversationDto
import com.qawmierp.apk.ui.p2.bnDigits
import com.qawmierp.apk.ui.components.ListSkeleton
import com.qawmierp.apk.ui.components.PersonAvatar
import com.qawmierp.apk.ui.components.QawmiTopBar
import com.qawmierp.apk.ui.theme.QawmiPalette

/** "2026-12-27T04:30:00Z" → "২৭/১২ ১০:৩০" (local-ish, digits in Bangla). */
fun shortTime(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    val date = iso.substringBefore('T')
    val time = iso.substringAfter('T', "").take(5)
    val parts = date.split('-')
    val d = if (parts.size == 3) "${parts[2]}/${parts[1]}" else date
    return bnDigits(if (time.isBlank()) d else "$d $time")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagingScreen(
    onBack: () -> Unit,
    // Batch 27 A2: thread open -> AppNavGraph hides the outer bottom nav.
    onThreadOpenChanged: (Boolean) -> Unit = {},
    viewModel: MessagingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.load() }
    DisposableEffect(Unit) { onDispose { viewModel.stopPolling() } }

    val open = state.openConversation
    LaunchedEffect(open != null) { onThreadOpenChanged(open != null) }
    DisposableEffect(Unit) { onDispose { onThreadOpenChanged(false) } }
    if (open != null) {
        ThreadView(
            conversation = open,
            myUserId = state.myUserId,
            messages = state.messages,
            isLoading = state.threadLoading,
            isSending = state.isSending,
            error = state.threadError,
            onBack = { viewModel.closeThread() },
            onSend = { text, done -> viewModel.send(text, done) }
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            QawmiTopBar(
                title = stringResource(R.string.misc_messages),
                onBack = onBack,
                actions = {
                    if (state.totalUnread > 0) {
                        Badge { Text(bnDigits(state.totalUnread.toString())) }
                        Spacer(Modifier.width(12.dp))
                    }
                }
            )
        },
        floatingActionButton = {
            if (state.isTeacher) {
                FloatingActionButton(
                    onClick = { showPicker = true; viewModel.loadTeacherStudents() },
                    containerColor = QawmiPalette.Brand600,
                    contentColor = androidx.compose.ui.graphics.Color.White
                ) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.misc_new_conversation)) }
            } else if (state.selectedStudentId != null) {
                FloatingActionButton(
                    onClick = { showPicker = true; viewModel.loadTeachers() },
                    containerColor = QawmiPalette.Brand600,
                    contentColor = androidx.compose.ui.graphics.Color.White
                ) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.misc_new_conversation)) }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!state.isTeacher && state.children.size > 1) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.children.forEach { child ->
                            val selected = child.id == state.selectedStudentId
                            Surface(
                                shape = RoundedCornerShape(percent = 50),
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.clickable {
                                    viewModel.selectChild(child.id)
                                }
                            ) {
                                Text(
                                    child.displayName,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (state.isLoading && state.conversations.isEmpty()) {
                item { ListSkeleton() }
            } else if (state.isLoading) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.primaryContainer) }
            }
            state.error?.let { err ->
                item {
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            err, color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            if (!state.isLoading && state.error == null && state.conversations.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stringResource(R.string.misc_no_conversations_yet), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (state.isTeacher) stringResource(R.string.teacher_messaging_start_hint)
                            else stringResource(R.string.misc_start_message_hint),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(state.conversations, key = { it.id }) { conv ->
                ConversationRow(conv, state.myUserId) { viewModel.openThread(conv) }
            }
        }
    }

    if (showPicker && state.isTeacher) {
        var studentQuery by remember { mutableStateOf("") }
        var threadSubject by remember { mutableStateOf("") }
        val filteredStudents = remember(state.teacherStudents, studentQuery) {
            val q = studentQuery.trim()
            if (q.isEmpty()) state.teacherStudents
            else state.teacherStudents.filter { s ->
                s.displayName.contains(q, ignoreCase = true) ||
                    (s.roll_number ?: "").contains(q, ignoreCase = true) ||
                    (s.displayClassName ?: "").contains(q, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(stringResource(R.string.teacher_messaging_pick_student)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = threadSubject,
                        onValueChange = { threadSubject = it },
                        label = { Text(stringResource(R.string.teacher_messaging_subject_optional)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = studentQuery,
                        onValueChange = { studentQuery = it },
                        placeholder = { Text(stringResource(R.string.misc_search_student_name_roll)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    )
                    when {
                        state.teacherStudentsLoading -> {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        filteredStudents.isEmpty() -> {
                            Text(
                                stringResource(R.string.teacher_messaging_no_students),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(filteredStudents, key = { it.id }) { student ->
                                    Row(
                                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                                            .clickable(enabled = !state.creating) {
                                                showPicker = false
                                                viewModel.createTeacherConversation(
                                                    studentId = student.id,
                                                    subject = threadSubject.trim().ifBlank { null }
                                                )
                                            }
                                            .heightIn(min = 48.dp)
                                            .padding(vertical = 10.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                student.displayName,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val meta = listOfNotNull(
                                                student.displayClassName?.takeIf { it.isNotBlank() },
                                                student.roll_number?.takeIf { it.isNotBlank() }
                                                    ?.let { stringResource(R.string.misc_roll_colon, it) }
                                            ).joinToString(" • ")
                                            if (meta.isNotBlank()) {
                                                Text(
                                                    meta,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPicker = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.misc_close))
                }
            }
        )
    }

    if (showPicker && !state.isTeacher) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(stringResource(R.string.misc_new_conversation)) },
            text = {
                Column {
                    if (state.teachersLoading) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    } else if (state.teachers.isEmpty()) {
                        Text(
                            stringResource(R.string.misc_no_teacher_list_hint),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    state.teachers.forEach { teacher ->
                        Row(
                            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                                .clickable(enabled = !state.creating) {
                                    showPicker = false
                                    viewModel.createConversation(teacher.user_id)
                                }
                                .heightIn(min = 48.dp)
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(teacher.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Text(teacher.role_label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                            .clickable(enabled = !state.creating) {
                                showPicker = false
                                viewModel.createConversation(null)
                            }
                            .heightIn(min = 48.dp)
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Business, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(stringResource(R.string.misc_madrasa_office), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.misc_message_office), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPicker = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.misc_close)) }
            }
        )
    }
}

@Composable
private fun ConversationRow(
    conv: ConversationDto,
    myUserId: String?,
    onClick: () -> Unit
) {
    val name = conv.counterpartName(myUserId)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            Modifier.heightIn(min = 48.dp).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PersonAvatar(name = name, photoUrl = null, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name, fontWeight = if (conv.unread_count > 0) FontWeight.Bold
                        else FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        shortTime(conv.last_message_at),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "${conv.student_name} • ${conv.class_name}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary, maxLines = 1
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        conv.last_message_preview ?: stringResource(R.string.misc_start_conversation),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (conv.unread_count > 0) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (conv.unread_count > 0) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (conv.unread_count > 0) {
                        BadgedBox(badge = {
                            Badge { Text(bnDigits(conv.unread_count.toString())) }
                        }) { Spacer(Modifier.size(18.dp)) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThreadView(
    conversation: ConversationDto,
    myUserId: String?,
    messages: List<com.qawmierp.apk.core.network.dto.MessageDto>,
    isLoading: Boolean,
    isSending: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSend: (String, (Boolean) -> Unit) -> Unit
) {
    var input by remember(conversation.id) { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            QawmiTopBar(
                title = conversation.counterpartName(myUserId),
                subtitle = "${conversation.student_name} • ${conversation.class_name}",
                onBack = onBack
            )
        },
        bottomBar = {
            // Input stays above the app bottom nav (Scaffold padding) and
            // above the keyboard via imePadding — never under either.
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            placeholder = { Text(stringResource(R.string.misc_write_message)) },
                            maxLines = 4,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                onSend(input) { sent -> if (sent) input = "" }
                            },
                            enabled = input.isNotBlank() && !isSending
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    Modifier.size(24.dp), color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(R.string.misc_send),
                                    tint = if (input.isNotBlank()) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (isLoading && messages.isEmpty()) {
                CircularProgressIndicator(
                    Modifier.align(Alignment.Center), color = MaterialTheme.colorScheme.primary
                )
            } else if (messages.isEmpty()) {
                Text(
                    stringResource(R.string.misc_no_messages_yet),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val mine = msg.sender_id == myUserId
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                        ) {
                            val bubbleShape = RoundedCornerShape(
                                topStart = 16.dp, topEnd = 16.dp,
                                bottomStart = if (mine) 16.dp else 4.dp,
                                bottomEnd = if (mine) 4.dp else 16.dp
                            )
                            Column(
                                Modifier.widthIn(max = 300.dp)
                                    .clip(bubbleShape)
                                    .background(
                                        if (mine) QawmiPalette.Brand600
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .then(
                                        if (mine) Modifier
                                        else Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant,
                                            bubbleShape
                                        )
                                    )
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                if (!mine && msg.sender_name.isNotBlank()) {
                                    Text(
                                        msg.sender_name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    msg.deleted_at?.let { AppStrings.get(R.string.misc_message_deleted) } ?: msg.body,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (mine) androidx.compose.ui.graphics.Color.White
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    shortTime(msg.created_at),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (mine) {
                                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.75f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.align(Alignment.End)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
