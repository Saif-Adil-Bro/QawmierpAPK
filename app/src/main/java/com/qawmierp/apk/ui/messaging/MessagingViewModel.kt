package com.qawmierp.apk.ui.messaging

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qawmierp.apk.R
import com.qawmierp.apk.core.auth.RoleRouter
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.MessagingApiService
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.ConversationDto
import com.qawmierp.apk.core.network.dto.CreateConversationRequest
import com.qawmierp.apk.core.network.dto.EligibleTeacherDto
import com.qawmierp.apk.core.network.dto.MarkReadRequest
import com.qawmierp.apk.core.network.dto.MessageDto
import com.qawmierp.apk.core.network.dto.SendMessageRequest
import com.qawmierp.apk.core.network.dto.StudentDto
import com.qawmierp.apk.core.network.dto.mergeMessages
import com.qawmierp.apk.core.network.dto.messagesOldestFirst
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.core.storage.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject

data class MessagingUiState(
    val isLoading: Boolean = false,
    val isTeacher: Boolean = false,
    val myUserId: String? = null,
    /** Guardian's linked children (portal snapshot); teacher list stays empty. */
    val children: List<StudentDto> = emptyList(),
    /** Teacher's own-class students for starting GUARDIAN_TEACHER threads. */
    val teacherStudents: List<StudentDto> = emptyList(),
    val teacherStudentsLoading: Boolean = false,
    val selectedStudentId: String? = null,
    val conversations: List<ConversationDto> = emptyList(),
    val totalUnread: Int = 0,
    val openConversation: ConversationDto? = null,
    val messages: List<MessageDto> = emptyList(),
    val threadLoading: Boolean = false,
    val isSending: Boolean = false,
    val teachers: List<EligibleTeacherDto> = emptyList(),
    val teachersLoading: Boolean = false,
    val creating: Boolean = false,
    val error: String? = null,
    val threadError: String? = null
)

/**
 * Batch 25B-2 messaging. Rules baked in:
 * - Guardian sees only the selected linked child's threads (student_id
 *   filter; server re-checks). Teacher sees server-given threads as-is
 *   and may start GUARDIAN_TEACHER threads for own-class students only.
 * - No offline queue, no silent retry: a failed send shows the error and
 *   keeps the typed text for a manual resend with a fresh uuid.
 * - 15s polling only while the screen/thread is open; stopped on leave.
 * - MIGRATION_PENDING / 403 server messages shown verbatim, kindly.
 */
@HiltViewModel
class MessagingViewModel @Inject constructor(
    private val api: MessagingApiService,
    private val portalApi: QawmiApiService,
    private val sessionManager: SessionManager,
    private val json: Json
) : ViewModel() {

    private val _state = MutableStateFlow(MessagingUiState())
    val state: StateFlow<MessagingUiState> = _state.asStateFlow()

    private var pollJob: Job? = null

    fun load() {
        val user = sessionManager.getUser()
        val isTeacher = RoleRouter.isTeacher(user?.role)
        _state.value = _state.value.copy(isTeacher = isTeacher, myUserId = user?.id)
        viewModelScope.launch {
            if (!isTeacher) {
                val portalRes = safeApiCall(json) {
                    portalApi.getStudentPortal(sessionManager.getSelectedStudentId())
                }
                if (portalRes is ApiResult.Success) {
                    val children = portalRes.data.students
                    val selected = portalRes.data.active_student?.id
                        ?: sessionManager.getSelectedStudentId()
                        ?: children.firstOrNull()?.id
                    _state.value = _state.value.copy(
                        children = children, selectedStudentId = selected
                    )
                }
            }
            refreshConversations()
        }
        startPolling()
    }

    fun selectChild(studentId: String) {
        if (_state.value.selectedStudentId == studentId) return
        sessionManager.setSelectedStudentId(studentId)
        _state.value = _state.value.copy(
            selectedStudentId = studentId, conversations = emptyList(), teachers = emptyList()
        )
        viewModelScope.launch { refreshConversations() }
    }

    suspend fun refreshConversations() {
        val s = _state.value
        _state.value = s.copy(isLoading = s.conversations.isEmpty(), error = null)
        val studentId = if (s.isTeacher) null else s.selectedStudentId
        when (val res = safeApiCall(json) { api.getConversations(studentId = studentId) }) {
            is ApiResult.Success -> _state.value = _state.value.copy(
                isLoading = false,
                conversations = res.data,
                totalUnread = res.meta?.totalUnread
                    ?: res.data.sumOf { it.unread_count },
                error = null
            )
            is ApiResult.Error -> _state.value = _state.value.copy(
                isLoading = false, error = friendly(res)
            )
        }
    }

    fun loadTeachers() {
        val studentId = _state.value.selectedStudentId ?: return
        _state.value = _state.value.copy(teachersLoading = true, error = null)
        viewModelScope.launch {
            when (val res = safeApiCall(json) { api.getEligibleTeachers(studentId) }) {
                is ApiResult.Success -> _state.value = _state.value.copy(
                    teachersLoading = false, teachers = res.data
                )
                is ApiResult.Error -> _state.value = _state.value.copy(
                    teachersLoading = false, teachers = emptyList(), error = friendly(res)
                )
            }
        }
    }

    /** Teacher-only: load own-class students from the teacher portal snapshot. */
    fun loadTeacherStudents() {
        if (!_state.value.isTeacher) return
        if (_state.value.teacherStudentsLoading) return
        _state.value = _state.value.copy(teacherStudentsLoading = true, error = null)
        viewModelScope.launch {
            when (val res = safeApiCall(json) { portalApi.getTeacherPortal() }) {
                is ApiResult.Success -> _state.value = _state.value.copy(
                    teacherStudentsLoading = false,
                    teacherStudents = res.data.students
                )
                is ApiResult.Error -> _state.value = _state.value.copy(
                    teacherStudentsLoading = false,
                    error = friendly(res)
                )
            }
        }
    }

    /** teacherUserId null = office thread. Opens the thread on success. */
    fun createConversation(teacherUserId: String?) {
        val studentId = _state.value.selectedStudentId
        if (studentId.isNullOrBlank() || _state.value.creating) return
        _state.value = _state.value.copy(creating = true, error = null)
        viewModelScope.launch {
            val res = safeApiCall(json) {
                api.createConversation(CreateConversationRequest.of(studentId, teacherUserId))
            }
            when (res) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(creating = false)
                    refreshConversations()
                    openThread(res.data)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(
                    creating = false, error = friendly(res)
                )
            }
        }
    }

    /** Teacher starts (or opens existing) GUARDIAN_TEACHER thread for an own-class student. */
    fun createTeacherConversation(studentId: String, subject: String? = null) {
        if (!_state.value.isTeacher || studentId.isBlank() || _state.value.creating) return
        _state.value = _state.value.copy(creating = true, error = null)
        viewModelScope.launch {
            val res = safeApiCall(json) {
                api.createConversation(CreateConversationRequest.forTeacher(studentId, subject))
            }
            when (res) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(creating = false)
                    refreshConversations()
                    openThread(res.data)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(
                    creating = false, error = friendly(res)
                )
            }
        }
    }

    fun openThread(conversation: ConversationDto) {
        _state.value = _state.value.copy(
            openConversation = conversation, messages = emptyList(),
            threadLoading = true, threadError = null
        )
        viewModelScope.launch {
            fetchMessages(conversation.id, initial = true)
            markRead(conversation.id)
        }
    }

    fun closeThread() {
        _state.value = _state.value.copy(
            openConversation = null, messages = emptyList(), threadError = null
        )
        viewModelScope.launch { refreshConversations() }
    }

    private suspend fun fetchMessages(conversationId: String, initial: Boolean = false) {
        when (val res = safeApiCall(json) { api.getMessages(conversationId) }) {
            is ApiResult.Success -> {
                if (_state.value.openConversation?.id != conversationId) return
                _state.value = _state.value.copy(
                    threadLoading = false,
                    messages = if (initial) messagesOldestFirst(res.data)
                    else mergeMessages(_state.value.messages, res.data),
                    threadError = null
                )
            }
            is ApiResult.Error -> {
                if (_state.value.openConversation?.id != conversationId) return
                _state.value = _state.value.copy(
                    threadLoading = false, threadError = friendly(res)
                )
            }
        }
    }

    private suspend fun markRead(conversationId: String) {
        val lastId = _state.value.messages.lastOrNull()?.id
        safeApiCall(json) { api.markRead(conversationId, MarkReadRequest(lastId)) }
        _state.value = _state.value.copy(
            conversations = _state.value.conversations.map {
                if (it.id == conversationId) it.copy(unread_count = 0) else it
            }
        )
        _state.value = _state.value.copy(
            totalUnread = _state.value.conversations.sumOf { it.unread_count }
        )
    }

    /** Returns true when sent (caller clears input); false keeps the text. */
    fun send(body: String, onResult: (Boolean) -> Unit) {
        val conversation = _state.value.openConversation ?: return onResult(false)
        val text = body.trim()
        if (text.isEmpty() || _state.value.isSending) return onResult(false)
        _state.value = _state.value.copy(isSending = true, threadError = null)
        viewModelScope.launch {
            val res = safeApiCall(json) {
                api.sendMessage(
                    conversation.id,
                    SendMessageRequest(text, UUID.randomUUID().toString())
                )
            }
            when (res) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        isSending = false,
                        messages = mergeMessages(_state.value.messages, listOf(res.data))
                    )
                    onResult(true)
                }
                is ApiResult.Error -> {
                    // No queue, no auto-retry — error shown, text kept.
                    _state.value = _state.value.copy(
                        isSending = false, threadError = friendly(res)
                    )
                    onResult(false)
                }
            }
        }
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(15_000)
                val open = _state.value.openConversation
                if (open != null) {
                    fetchMessages(open.id)
                    markRead(open.id)
                } else {
                    refreshConversations()
                }
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    override fun onCleared() {
        stopPolling()
        super.onCleared()
    }

    private fun friendly(res: ApiResult.Error): String = when {
        // Never show the raw type-validation text to guardians.
        res.message.contains("GUARDIAN_TEACHER") ||
            res.message.contains("কথোপকথনের ধরন") ->
            AppStrings.get(R.string.misc_conversation_start_failed)
        res.code == "MIGRATION_PENDING" ->
            AppStrings.get(R.string.misc_messaging_not_available)
        res.code in setOf("FORBIDDEN", "PERMISSION_DENIED", "CLASS_SCOPE_DENIED") ->
            res.message.ifBlank { AppStrings.get(R.string.misc_no_conversation_access) }
        else -> res.message
    }
}
