package com.qawmierp.apk.ui.p2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.qawmierp.apk.R
import com.qawmierp.apk.ui.components.QawmiCard
import com.qawmierp.apk.ui.components.QawmiTopBar
import com.qawmierp.apk.ui.theme.QawmiDimens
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

/** Colored banner (success / notice / error) from theme container tokens. */
@Composable
private fun P2Banner(text: String, containerColor: Color, contentColor: Color) {
    Box(
        Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(containerColor)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        )
    }
}

/**
 * Shared P2 frame. Error honesty: the server message is shown as-is with a
 * retry; an empty list is rendered by the caller as empty, never as error.
 * [notice] is a non-fatal server message (e.g. list came from the portal
 * fallback because the generic route denied this role).
 */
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { QawmiTopBar(title = title, onBack = onBack) }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(QawmiDimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(QawmiDimens.ItemSpacing)
        ) {
            if (isLoading) item {
                LinearProgressIndicator(
                    Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer
                )
            }
            message?.let { msg ->
                item {
                    P2Banner(
                        msg,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            notice?.let { msg ->
                item {
                    P2Banner(
                        msg,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            error?.let { err ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        P2Banner(
                            err,
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                        if (onRetry != null) {
                            OutlinedButton(
                                onClick = onRetry,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.heightIn(min = QawmiDimens.MinTouchTarget)
                            ) { Text(stringResource(R.string.p2_retry)) }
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
    QawmiCard(modifier = Modifier.fillMaxWidth(), content = content)
}

fun LazyListScope.p2Empty(msg: String) {
    item {
        Box(
            Modifier.fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                msg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun P2SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
fun P2Pill(text: String, fg: Color = Color.Unspecified) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = if (fg == Color.Unspecified) MaterialTheme.colorScheme.primary else fg,
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = 10.dp, vertical = 4.dp)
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
            label = { Text(label) },
            placeholder = {
                Text(if (options.isEmpty()) stringResource(R.string.p2_no_options) else stringResource(R.string.p2_select))
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = MaterialTheme.shapes.small,
            textStyle = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text, style = MaterialTheme.typography.bodyMedium) },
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
    OutlinedButton(
        onClick = { picking = true },
        shape = MaterialTheme.shapes.small,
        modifier = modifier.heightIn(min = QawmiDimens.MinTouchTarget)
    ) {
        Text(if (value.isBlank()) label else "$label: ${bnDigits(value)}")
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
        label = { Text(label) },
        shape = MaterialTheme.shapes.small,
        textStyle = MaterialTheme.typography.bodyLarge,
        singleLine = singleLine,
        modifier = modifier
    )
}

@Composable
fun P2SaveButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}
