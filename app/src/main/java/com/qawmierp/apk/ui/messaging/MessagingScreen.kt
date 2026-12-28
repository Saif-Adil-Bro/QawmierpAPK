package com.qawmierp.apk.ui.messaging

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.dto.ConversationDto
import com.qawmierp.apk.ui.p2.bnDigits
import com.qawmierp.apk.ui.components.ListSkeleton
import com.qawmierp.apk.ui.portal.WebColors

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
        containerColor = WebColors.Slate50,
        topBar = {
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = WebColors.Slate800)
                    }
                    Text(
                        stringResource(R.string.misc_messages), fontWeight = FontWeight.Bold, fontSize = 15.sp,
                        color = WebColors.Slate900, modifier = Modifier.weight(1f)
                    )
                    if (state.totalUnread > 0) {
                        Badge { Text(bnDigits(state.totalUnread.toString())) }
                        Spacer(Modifier.width(12.dp))
                    }
                }
            }
        },
        floatingActionButton = {
            if (!state.isTeacher && state.selectedStudentId != null) {
                FloatingActionButton(
                    onClick = { showPicker = true; viewModel.loadTeachers() },
                    containerColor = WebColors.Emerald600, contentColor = Color.White
                ) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.misc_new_conversation)) }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!state.isTeacher && state.children.size > 1) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.children.forEach { child ->
                            val selected = child.id == state.selectedStudentId
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) WebColors.Emerald600 else Color.White,
                                modifier = Modifier.clickable {
                                    viewModel.selectChild(child.id)
                                }
                            ) {
                                Text(
                                    child.full_name,
                                    color = if (selected) Color.White else WebColors.Slate800,
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (state.isLoading && state.conversations.isEmpty()) {
                item { ListSkeleton() }
            } else if (state.isLoading) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = WebColors.Emerald600) }
            }
            state.error?.let { err ->
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFFFF1F2)) {
                        Text(
                            err, color = Color(0xFFBE123C), fontSize = 13.sp,
                            modifier = Modifier.padding(12.dp)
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
                        Text(stringResource(R.string.misc_no_conversations_yet), fontWeight = FontWeight.Bold, color = WebColors.Slate800)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (state.isTeacher) stringResource(R.string.misc_guardian_message_hint)
                            else stringResource(R.string.misc_start_message_hint),
                            fontSize = 13.sp, color = WebColors.Slate500
                        )
                    }
                }
            }
            items(state.conversations, key = { it.id }) { conv ->
                ConversationRow(conv, state.myUserId) { viewModel.openThread(conv) }
            }
        }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(stringResource(R.string.misc_new_conversation)) },
            text = {
                Column {
                    if (state.teachersLoading) {
                        CircularProgressIndicator(color = WebColors.Emerald600)
                    } else if (state.teachers.isEmpty()) {
                        Text(
                            stringResource(R.string.misc_no_teacher_list_hint),
                            fontSize = 13.sp, color = WebColors.Slate500
                        )
                    }
                    state.teachers.forEach { teacher ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !state.creating) {
                                    showPicker = false
                                    viewModel.createConversation(teacher.user_id)
                                }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Person, null, tint = WebColors.Emerald700)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(teacher.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(teacher.role_label, fontSize = 12.sp, color = WebColors.Slate500)
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !state.creating) {
                                showPicker = false
                                viewModel.createConversation(null)
                            }
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Business, null, tint = WebColors.Emerald700)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(stringResource(R.string.misc_madrasa_office), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(stringResource(R.string.misc_message_office), fontSize = 12.sp, color = WebColors.Slate500)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.misc_close)) }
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
        shape = RoundedCornerShape(14.dp), color = Color.White,
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(WebColors.Emerald50),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    name.take(1), color = WebColors.Emerald700,
                    fontWeight = FontWeight.Bold, fontSize = 17.sp
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name, fontWeight = if (conv.unread_count > 0) FontWeight.Bold
                        else FontWeight.SemiBold,
                        fontSize = 14.sp, color = WebColors.Slate900,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(shortTime(conv.last_message_at), fontSize = 11.sp, color = WebColors.Slate400)
                }
                Text(
                    "${conv.student_name} • ${conv.class_name}",
                    fontSize = 11.sp, color = WebColors.Emerald700, maxLines = 1
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        conv.last_message_preview ?: stringResource(R.string.misc_start_conversation),
                        fontSize = 13.sp,
                        color = if (conv.unread_count > 0) WebColors.Slate800 else WebColors.Slate500,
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
        containerColor = WebColors.Slate50,
        topBar = {
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = WebColors.Slate800)
                    }
                    Column {
                        Text(
                            conversation.counterpartName(myUserId),
                            fontWeight = FontWeight.Bold, fontSize = 15.sp, color = WebColors.Slate900
                        )
                        Text(
                            "${conversation.student_name} • ${conversation.class_name}",
                            fontSize = 11.sp, color = WebColors.Slate500
                        )
                    }
                }
            }
        },
        bottomBar = {
            // Input stays above the app bottom nav (Scaffold padding) and
            // above the keyboard via imePadding — never under either.
            Surface(color = Color.White, shadowElevation = 4.dp) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    error?.let {
                        Text(it, color = Color(0xFFBE123C), fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            placeholder = { Text(stringResource(R.string.misc_write_message)) },
                            maxLines = 4,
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
                                    Modifier.size(22.dp), color = WebColors.Emerald600
                                )
                            } else {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(R.string.misc_send),
                                    tint = if (input.isNotBlank()) WebColors.Emerald600
                                    else WebColors.Slate400
                                )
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
                    Modifier.align(Alignment.Center), color = WebColors.Emerald600
                )
            } else if (messages.isEmpty()) {
                Text(
                    stringResource(R.string.misc_no_messages_yet),
                    color = WebColors.Slate500, fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val mine = msg.sender_id == myUserId
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                        ) {
                            Column(
                                Modifier.widthIn(max = 300.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 16.dp, topEnd = 16.dp,
                                            bottomStart = if (mine) 16.dp else 4.dp,
                                            bottomEnd = if (mine) 4.dp else 16.dp
                                        )
                                    )
                                    .background(if (mine) WebColors.Emerald600 else Color.White)
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                if (!mine && msg.sender_name.isNotBlank()) {
                                    Text(
                                        msg.sender_name, fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = WebColors.Emerald700
                                    )
                                }
                                Text(
                                    msg.deleted_at?.let { AppStrings.get(R.string.misc_message_deleted) } ?: msg.body,
                                    fontSize = 14.sp,
                                    color = if (mine) Color.White else WebColors.Slate800
                                )
                                Text(
                                    shortTime(msg.created_at), fontSize = 10.sp,
                                    color = if (mine) WebColors.Emerald300 else WebColors.Slate400,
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
