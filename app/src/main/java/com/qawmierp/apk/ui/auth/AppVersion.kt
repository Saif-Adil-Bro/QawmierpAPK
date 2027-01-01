package com.qawmierp.apk.ui.auth

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.qawmierp.apk.R
import androidx.compose.ui.res.stringResource
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qawmierp.apk.BuildConfig
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.AppVersionDto
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.core.storage.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

sealed class AppVersionState {
    data object None : AppVersionState()
    /** Below min_supported: blocking, cannot be dismissed. */
    data class Blocking(val info: AppVersionDto) : AppVersionState()
    /** Below latest only: dismissible notice. */
    data class Notice(val info: AppVersionDto) : AppVersionState()
}

@HiltViewModel
class AppVersionViewModel @Inject constructor(
    private val apiService: QawmiApiService,
    private val sessionManager: SessionManager,
    private val json: Json
) : ViewModel() {

    private val _state = MutableStateFlow<AppVersionState>(AppVersionState.None)
    val state: StateFlow<AppVersionState> = _state.asStateFlow()

    private var checked = false

    fun check() {
        if (checked) return
        checked = true
        viewModelScope.launch {
            when (val res = safeApiCall(json) { apiService.getAppVersion() }) {
                is ApiResult.Success -> {
                    sessionManager.saveAppVersion(
                        res.data.min_supported_version_code,
                        res.data.latest_version_code,
                        res.data.update_url,
                        res.data.message_bn
                    )
                    _state.value = evaluate(res.data)
                }
                is ApiResult.Error -> {
                    // Fail open: network failure never locks the user out.
                    // Only a previously cached minimum can still block.
                    val cached = sessionManager.getCachedAppVersion()
                    _state.value = if (cached != null) {
                        evaluate(
                            AppVersionDto(
                                min_supported_version_code = cached.first,
                                latest_version_code = cached.second,
                                update_url = cached.third.first,
                                message_bn = cached.third.second
                            )
                        )
                    } else {
                        AppVersionState.None
                    }
                }
            }
        }
    }

    private fun evaluate(info: AppVersionDto): AppVersionState = when {
        BuildConfig.VERSION_CODE < info.min_supported_version_code ->
            AppVersionState.Blocking(info)
        BuildConfig.VERSION_CODE < info.latest_version_code ->
            AppVersionState.Notice(info)
        else -> AppVersionState.None
    }

    fun dismissNotice() {
        if (_state.value is AppVersionState.Notice) {
            _state.value = AppVersionState.None
        }
    }
}

/**
 * App-start version gate, shown over every destination including login.
 * Blocking state has no dismiss path; notice is dismissible.
 */
@Composable
fun AppVersionGate(viewModel: AppVersionViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.check() }

    val info = when (val s = state) {
        is AppVersionState.Blocking -> s.info
        is AppVersionState.Notice -> s.info
        AppVersionState.None -> null
    } ?: return
    val blocking = state is AppVersionState.Blocking

    AlertDialog(
        onDismissRequest = { if (!blocking) viewModel.dismissNotice() },
        title = {
            Text(
                if (blocking) stringResource(R.string.core_update_required) else stringResource(R.string.core_new_version_available),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    info.message_bn.ifBlank {
                        if (blocking) {
                            stringResource(R.string.core_version_unsupported)
                        } else {
                            stringResource(R.string.core_new_version_prompt)
                        }
                    }
                )
                info.update_url?.takeIf { it.isNotBlank() }?.let { url ->
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.core_update_now)) }
                }
            }
        },
        confirmButton = {
            if (!blocking) {
                TextButton(onClick = { viewModel.dismissNotice() }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.core_later)) }
            }
        }
    )
}
