package com.qawmierp.apk.ui.p2

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qawmierp.apk.R
import com.qawmierp.apk.ui.portal.WebColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun bnDigits(s: String): String =
    s.map { if (it in '0'..'9') ('০' + (it - '0')) else it }.joinToString("")

fun fmtNum(v: Double?): String {
    if (v == null) return "-"
    val s = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
    return bnDigits(s)
}

/**
 * Shared P2 frame. Error honesty: the server message is shown as-is with a
 * retry; an empty list is rendered by the caller as empty, never as error.
 * [notice] is a non-fatal server message (e.g. list came from the portal
 * fallback because the generic route denied this role).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun P2Frame(
    title: String,
    onBack: () -> Unit,
    isLoading: Boolean,
    error: String?,
    message: String? = null,
    notice: String? = null,
    onRetry: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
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
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = WebColors.Slate900)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isLoading) item {
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = WebColors.Emerald600)
            }
            message?.let { msg ->
                item {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFECFDF5)).padding(12.dp)
                    ) {
                        Text(msg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF065F46))
                    }
                }
            }
            notice?.let { msg ->
                item {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFFFBEB)).padding(12.dp)
                    ) {
                        Text(msg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF78350F))
                    }
                }
            }
            error?.let { err ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFF1F2)).padding(12.dp)
                        ) {
                            Text(err, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF9F1239))
                        }
                        if (onRetry != null) {
                            OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.p2_retry)) }
                        }
                    }
                }
            }
            content()
        }
    }
}

@Composable
fun P2Card(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp), color = Color.White,
        border = BorderStroke(1.dp, WebColors.Slate200)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

fun LazyListScope.p2Empty(msg: String) {
    item {
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(Color.White).padding(24.dp),
            contentAlignment = Alignment.Center
        ) { Text(msg, fontSize = 12.sp, color = WebColors.Slate400) }
    }
}

@Composable
fun P2SectionTitle(text: String) {
    Text(text, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WebColors.Slate900)
}

@Composable
fun P2Pill(text: String, fg: Color = WebColors.Emerald700) {
    Text(
        text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = fg,
        modifier = Modifier.clip(RoundedCornerShape(50))
            .background(WebColors.Slate100)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

/** Dropdown over (value, label) pairs; empty options render a hint, not a crash. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun P2Dropdown(
    label: String,
    options: List<Pair<String, String>>,
    selectedValue: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selectedValue }?.second
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (options.isNotEmpty()) expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedLabel ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label, fontSize = 12.sp) },
            placeholder = {
                Text(if (options.isEmpty()) stringResource(R.string.p2_no_options) else stringResource(R.string.p2_select), fontSize = 12.sp)
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text, fontSize = 13.sp) },
                    onClick = { onSelect(value); expanded = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun P2DateField(
    label: String,
    value: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var picking by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { picking = true }, modifier = modifier) {
        Text(if (value.isBlank()) label else "$label: ${bnDigits(value)}", fontSize = 12.sp)
    }
    if (picking) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        fmt.timeZone = TimeZone.getTimeZone("UTC")
                        onPick(fmt.format(Date(millis)))
                    }
                    picking = false
                }) { Text(stringResource(R.string.p2_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(R.string.p2_cancel)) }
            }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
fun P2TextField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        label = { Text(label, fontSize = 12.sp) },
        shape = RoundedCornerShape(12.dp),
        singleLine = singleLine,
        modifier = modifier
    )
}

@Composable
fun P2SaveButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = WebColors.Emerald600),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) { Text(text, fontWeight = FontWeight.Bold) }
}
