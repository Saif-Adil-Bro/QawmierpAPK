package com.qawmierp.apk.ui.auth

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.qawmierp.apk.R
import com.qawmierp.apk.core.auth.LoginKind
import com.qawmierp.apk.core.auth.MadrasaLookupDto
import com.qawmierp.apk.core.auth.SelectedMadrasa
import kotlinx.coroutines.delay

/**
 * Login redesign (ছবক-style): first pick the madrasa, then sign in to it.
 *
 * - শিক্ষক tab (admins too): type the subdomain slug (demo.qawmierp.shop),
 *   verified against the server lookup, then email/password.
 * - অভিভাবক tab: search the madrasa by name, pick from the list, then
 *   student ID/password. A prefixed student ID can also sign in directly,
 *   with no lookup at all (works even if the lookup API is down).
 * - The picked madrasa is persisted (also across logout): next visit opens
 *   straight on its login form, with a "change madrasa" option.
 *
 * The slug is display only — it never changes the API base URL and is never
 * sent with login; the server resolves the tenant from the identifier.
 */
@Composable
fun LoginScreen(
    onNavigateToRoute: (String) -> Unit,
    onNavigateToRegister: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lookupState by viewModel.lookupState.collectAsStateWithLifecycle()
    val selected by viewModel.selectedMadrasa.collectAsStateWithLifecycle()

    var identifier by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }

    var tab by rememberSaveable {
        mutableIntStateOf(if (selected?.loginKind == LoginKind.GUARDIAN) 1 else 0)
    }
    // Persisted pick -> straight to its login form.
    var showCredentials by rememberSaveable { mutableStateOf(selected != null) }
    var directKindName by rememberSaveable { mutableStateOf<String?>(null) }
    val directKind = directKindName?.let { LoginKind.fromStorage(it) }
    val credentialsKind = selected?.loginKind ?: directKind ?: LoginKind.TEACHER

    LaunchedEffect(state.targetRoute) {
        state.targetRoute?.let { onNavigateToRoute(it) }
    }
    // A successful pick (slug verified / search result tapped) moves to login.
    LaunchedEffect(selected) {
        if (selected != null) {
            showCredentials = true
            directKindName = null
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = { showServerDialog = true }) {
                    Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.server_settings))
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Brand header
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.School,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(38.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    if (showCredentials) R.string.login_title
                    else R.string.login_pick_madrasa_subtitle
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(24.dp))

            if (!showCredentials) {
                MadrasaPickCard(
                    tab = tab,
                    onTabChange = { newTab ->
                        tab = newTab
                        viewModel.clearLookup()
                    },
                    lookupState = lookupState,
                    onLookupSlug = { slug -> viewModel.lookupMadrasaBySlug(slug, LoginKind.TEACHER) },
                    onSearch = { query -> viewModel.searchMadrasas(query) },
                    onClearLookup = { viewModel.clearLookup() },
                    onSelect = { dto -> viewModel.selectMadrasa(dto, LoginKind.GUARDIAN) },
                    onDirectLogin = { kind ->
                        directKindName = kind.storageValue
                        showCredentials = true
                    }
                )
            } else {
                CredentialsForm(
                    selected = selected,
                    kind = credentialsKind,
                    identifier = identifier,
                    onIdentifierChange = { identifier = it },
                    password = password,
                    onPasswordChange = { password = it },
                    passwordVisible = passwordVisible,
                    onTogglePassword = { passwordVisible = !passwordVisible },
                    isLoading = state.isLoading,
                    error = state.error,
                    onLogin = { viewModel.login(identifier, password) },
                    onChangeMadrasa = {
                        viewModel.clearSelectedMadrasa()
                        directKindName = null
                        showCredentials = false
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = onNavigateToRegister, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.register_link))
            }
        }
    }

    if (showServerDialog) {
        var baseUrl by remember { mutableStateOf(viewModel.getServerUrl()) }
        var apiKey by remember { mutableStateOf(viewModel.getApiKey()) }
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            title = { Text(stringResource(R.string.core_developer_options_prefix) + stringResource(R.string.server_settings)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Base URL (https://.../api/mobile/)") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small
                    )
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("x-api-key") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        visualTransformation = PasswordVisualTransformation()
                    )
                }
            },
            confirmButton = {
                TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = {
                    viewModel.saveServerConfig(baseUrl, apiKey)
                    showServerDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showServerDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
            }
        )
    }

    if (state.showDefaultPasswordWarning) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissDefaultPasswordWarning() },
            title = { Text(stringResource(R.string.core_default_password_warning_title)) },
            text = { Text(stringResource(R.string.core_default_password_warning)) },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissDefaultPasswordWarning() }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.core_ok)) }
            }
        )
    }
}

/** Step 1: শিক্ষক / অভিভাবক tabs for picking the madrasa. */
@Composable
private fun MadrasaPickCard(
    tab: Int,
    onTabChange: (Int) -> Unit,
    lookupState: MadrasaLookupUiState,
    onLookupSlug: (String) -> Unit,
    onSearch: (String) -> Unit,
    onClearLookup: () -> Unit,
    onSelect: (MadrasaLookupDto) -> Unit,
    onDirectLogin: (LoginKind) -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        TabRow(
            selectedTabIndex = tab,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            LoginTab(
                selected = tab == 0,
                icon = Icons.Default.School,
                labelRes = R.string.login_tab_teacher,
                onClick = { onTabChange(0) }
            )
            LoginTab(
                selected = tab == 1,
                icon = Icons.Default.FamilyRestroom,
                labelRes = R.string.login_tab_guardian,
                onClick = { onTabChange(1) }
            )
        }

        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (tab == 0) {
                TeacherSlugStep(
                    lookupState = lookupState,
                    onLookupSlug = onLookupSlug,
                    onDirectLogin = { onDirectLogin(LoginKind.TEACHER) }
                )
            } else {
                GuardianSearchStep(
                    lookupState = lookupState,
                    onSearch = onSearch,
                    onClearLookup = onClearLookup,
                    onSelect = onSelect,
                    onDirectLogin = { onDirectLogin(LoginKind.GUARDIAN) }
                )
            }
        }
    }
}

@Composable
private fun LoginTab(selected: Boolean, icon: ImageVector, labelRes: Int, onClick: () -> Unit) {
    Tab(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.heightIn(min = 56.dp),
        icon = { Icon(icon, contentDescription = null) },
        text = {
            Text(
                stringResource(labelRes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        },
        selectedContentColor = MaterialTheme.colorScheme.primary,
        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** শিক্ষক tab: subdomain slug + ".qawmierp.shop", verified by server lookup. */
@Composable
private fun TeacherSlugStep(
    lookupState: MadrasaLookupUiState,
    onLookupSlug: (String) -> Unit,
    onDirectLogin: () -> Unit
) {
    var slug by rememberSaveable { mutableStateOf("") }

    Text(
        text = stringResource(R.string.login_teacher_slug_help),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    OutlinedTextField(
        value = slug,
        onValueChange = { slug = it },
        label = { Text(stringResource(R.string.login_teacher_slug_label)) },
        placeholder = { Text("demo") },
        suffix = {
            Text(
                stringResource(R.string.login_domain_suffix),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        isError = lookupState.error != null,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Go
        ),
        keyboardActions = KeyboardActions(onGo = { onLookupSlug(slug) }),
        modifier = Modifier.fillMaxWidth()
    )

    lookupState.error?.let { err -> LoginErrorText(err) }

    Button(
        onClick = { onLookupSlug(slug) },
        enabled = !lookupState.isLoading,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    ) {
        if (lookupState.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text(stringResource(R.string.login_continue))
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }

    // Fallback so a lookup outage never locks teachers/admins out.
    TextButton(
        onClick = onDirectLogin,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) {
        Text(stringResource(R.string.login_direct_teacher))
    }
}

/** অভিভাবক tab: search by madrasa name, pick from name+logo+domain list. */
@Composable
private fun GuardianSearchStep(
    lookupState: MadrasaLookupUiState,
    onSearch: (String) -> Unit,
    onClearLookup: () -> Unit,
    onSelect: (MadrasaLookupDto) -> Unit,
    onDirectLogin: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }

    // Debounced search as they type.
    LaunchedEffect(query) {
        delay(400)
        if (query.trim().length >= 2) onSearch(query) else onClearLookup()
    }

    Text(
        text = stringResource(R.string.login_guardian_search_help),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        label = { Text(stringResource(R.string.login_guardian_search_label)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (lookupState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
        modifier = Modifier.fillMaxWidth()
    )

    lookupState.error?.let { err -> LoginErrorText(err) }

    if (lookupState.hasSearched && !lookupState.isLoading &&
        lookupState.error == null && lookupState.results.isEmpty()
    ) {
        Text(
            text = stringResource(R.string.login_no_madrasa_found),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    lookupState.results.forEach { madrasa ->
        MadrasaResultRow(madrasa = madrasa, onClick = { onSelect(madrasa) })
    }

    // Prefixed student ID signs in directly — no lookup needed at all.
    TextButton(
        onClick = onDirectLogin,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) {
        Text(stringResource(R.string.login_direct_guardian))
    }
}

@Composable
private fun MadrasaResultRow(madrasa: MadrasaLookupDto, onClick: () -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MadrasaLogo(name = madrasa.name, logoUrl = madrasa.logo, size = 48.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = madrasa.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (madrasa.slug.isNotBlank()) {
                    Text(
                        text = madrasa.displayDomain,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                Icons.Default.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Step 2: the picked madrasa's login form (or direct login without a pick). */
@Composable
private fun CredentialsForm(
    selected: SelectedMadrasa?,
    kind: LoginKind,
    identifier: String,
    onIdentifierChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePassword: () -> Unit,
    isLoading: Boolean,
    error: String?,
    onLogin: () -> Unit,
    onChangeMadrasa: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (selected != null) {
            // Picked madrasa header: logo + name + domain, with change option.
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MadrasaLogo(name = selected.name, logoUrl = selected.logoUrl, size = 56.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selected.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        selected.displayDomain?.let { domain ->
                            Text(
                                text = domain,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = stringResource(
                                if (kind == LoginKind.GUARDIAN) R.string.login_guardian_welcome
                                else R.string.login_teacher_welcome
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = identifier,
            onValueChange = onIdentifierChange,
            label = {
                Text(
                    stringResource(
                        if (kind == LoginKind.GUARDIAN) R.string.login_student_id_hint
                        else R.string.login_email_hint
                    )
                )
            },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (kind == LoginKind.GUARDIAN) KeyboardType.Text else KeyboardType.Email,
                capitalization = if (kind == LoginKind.GUARDIAN) {
                    KeyboardCapitalization.Characters
                } else {
                    KeyboardCapitalization.None
                },
                autoCorrectEnabled = false,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text(stringResource(R.string.password_hint)) },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                IconButton(onClick = onTogglePassword) {
                    Icon(
                        if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onLogin() }),
            modifier = Modifier.fillMaxWidth()
        )

        error?.let { err -> LoginErrorText(err) }

        Button(
            onClick = onLogin,
            enabled = !isLoading,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(stringResource(R.string.login_button))
            }
        }

        TextButton(
            onClick = onChangeMadrasa,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                stringResource(
                    if (selected != null) R.string.login_change_madrasa
                    else R.string.login_back_to_pick
                )
            )
        }
    }
}

/** Circular madrasa logo; falls back to the name's first letter. */
@Composable
private fun MadrasaLogo(name: String, logoUrl: String?, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.trim().firstOrNull()?.toString() ?: "م",
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (!logoUrl.isNullOrBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun LoginErrorText(message: String) {
    Text(
        text = message,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium
    )
}
