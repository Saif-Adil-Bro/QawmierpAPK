package com.qawmierp.apk.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.translateRoleToBangla
import com.qawmierp.apk.ui.navigation.Routes
import com.qawmierp.apk.ui.theme.QawmiBrand
import com.qawmierp.apk.ui.theme.QawmiDimens

/**
 * Web-parity Admin Panel Header matching `app/dashboard/DashboardShell.tsx`.
 * Surface 64dp bar with bordered Hamburger menu, Madrasa title,
 * Refresh, 3-dot More menu, Notification Bell, and HeaderUserProfile pill.
 * All colors/sizes come from the theme tokens; every tap target is 48dp.
 */
@Composable
fun AdminPanelHeader(
    madrasaName: String,
    madrasaLogoUrl: String? = null,
    userFullName: String,
    userRole: String,
    onRefresh: () -> Unit,
    onNavigate: (String) -> Unit
) {
    var navMenuExpanded by remember { mutableStateOf(false) }
    var moreMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(QawmiDimens.TopBarHeight)
                .padding(horizontal = 12.dp)
        ) {
            val showProfileDetails = maxWidth >= 400.dp

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Bordered Hamburger Menu + Madrasa Title
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box {
                        Surface(
                            onClick = { navMenuExpanded = true },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.qawmiMinTouchTarget()
                        ) {
                            Box(
                                modifier = Modifier.size(QawmiDimens.MinTouchTarget),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = stringResource(R.string.portal_menu),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = navMenuExpanded,
                            onDismissRequest = { navMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.portal_student_management)) },
                                leadingIcon = { Icon(Icons.Default.People, contentDescription = null) },
                                onClick = { navMenuExpanded = false; onNavigate(Routes.STUDENTS) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.portal_daily_attendance)) },
                                leadingIcon = { Icon(Icons.Default.FactCheck, contentDescription = null) },
                                onClick = { navMenuExpanded = false; onNavigate(Routes.ATTENDANCE) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.portal_hifz_and_kitab)) },
                                leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                                onClick = { navMenuExpanded = false; onNavigate(Routes.HIFZ_KITAB) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.portal_exams_and_results)) },
                                leadingIcon = { Icon(Icons.Default.Assignment, contentDescription = null) },
                                onClick = { navMenuExpanded = false; onNavigate(Routes.EXAMS) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.portal_finance_and_zakat)) },
                                leadingIcon = { Icon(Icons.Default.AccountBalance, contentDescription = null) },
                                onClick = { navMenuExpanded = false; onNavigate(Routes.FINANCE) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.portal_fee_and_receipts)) },
                                leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null) },
                                onClick = { navMenuExpanded = false; onNavigate(Routes.FEES) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.portal_teachers_and_staff)) },
                                leadingIcon = { Icon(Icons.Default.People, contentDescription = null) },
                                onClick = { navMenuExpanded = false; onNavigate(Routes.ADMIN_STAFF) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.portal_academic_year_session)) },
                                leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                                onClick = { navMenuExpanded = false; onNavigate(Routes.ADMIN_SESSIONS) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.portal_fee_structure)) },
                                leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null) },
                                onClick = { navMenuExpanded = false; onNavigate(Routes.ADMIN_FEE_STRUCTURES) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.portal_fee_waivers)) },
                                leadingIcon = { Icon(Icons.Default.Percent, contentDescription = null) },
                                onClick = { navMenuExpanded = false; onNavigate(Routes.ADMIN_FEE_WAIVERS) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.portal_operations_and_boarding)) },
                                leadingIcon = { Icon(Icons.Default.Apartment, contentDescription = null) },
                                onClick = { navMenuExpanded = false; onNavigate(Routes.OPERATIONS) }
                            )
                        }
                    }

                    MadrasaLogoImage(name = madrasaName, logoUrl = madrasaLogoUrl, size = 38.dp)
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = madrasaName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.portal_admin_panel),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }

                // Right: 3-Dot More Menu + Notification Bell + HeaderUserProfile Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // 3-Dot More Menu (HeaderMoreMenuDropdown)
                    Box {
                        IconButton(
                            onClick = { moreMenuExpanded = true },
                            modifier = Modifier.qawmiMinTouchTarget()
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.portal_more_options),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = moreMenuExpanded,
                            onDismissRequest = { moreMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.portal_refresh_data)) },
                                leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                                onClick = { moreMenuExpanded = false; onRefresh() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.portal_settings_and_server)) },
                                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                onClick = { moreMenuExpanded = false; onNavigate(Routes.SETTINGS) }
                            )
                        }
                    }

                    // GlobalNotificationBell
                    Box(
                        modifier = Modifier
                            .qawmiMinTouchTarget()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onNavigate(Routes.NOTIFICATIONS) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = stringResource(R.string.portal_notifications),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 10.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }

                    // HeaderUserProfile Pill
                    Surface(
                        onClick = { onNavigate(Routes.SETTINGS) },
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.heightIn(min = QawmiDimens.MinTouchTarget)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = userFullName.trim().firstOrNull()?.toString() ?: "A",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (showProfileDetails) {
                                Column(modifier = Modifier.widthIn(max = 110.dp)) {
                                    Text(
                                        text = userFullName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VerifiedUser,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = translateRoleToBangla(userRole),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** 48dp tap area on the dark portal top bar; the visible chip stays smaller. */
@Composable
private fun DarkTopBarAction(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .qawmiMinTouchTarget()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** Circular emerald avatar (photo or initial) with a 48dp tap area. */
@Composable
private fun DarkTopBarAvatar(
    userFullName: String,
    photoUrl: String?,
    fallbackInitial: String,
    onClick: () -> Unit
) {
    DarkTopBarAction(onClick = onClick) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            if (!photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = userFullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = userFullName.trim().firstOrNull()?.toString() ?: fallbackInitial,
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Shared dark portal top bar (teacher / guardian): menu trigger with
 * dropdown, emerald badge + portal title, and trailing actions.
 * Colors come from [QawmiBrand] so the bar stays dark in both themes.
 */
@Composable
private fun DarkPortalHeader(
    title: String,
    badgeIcon: ImageVector,
    madrasaName: String? = null,
    madrasaLogoUrl: String? = null,
    menuContent: @Composable (closeMenu: () -> Unit) -> Unit,
    actions: @Composable RowScope.() -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(QawmiBrand.TopBarContainer)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // On narrow phones the badge yields so the portal title never clips
        // behind the three 48dp action targets.
        val showBadge = maxWidth >= 380.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = QawmiDimens.TopBarHeight)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box {
                    DarkTopBarAction(onClick = { menuExpanded = true }) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(QawmiBrand.TopBarContainerVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = stringResource(R.string.portal_open_menu),
                                tint = QawmiBrand.OnTopBarVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
menuContent { menuExpanded = false }
                    }
                }

                if (showBadge) {
                    if (!madrasaLogoUrl.isNullOrBlank()) {
                        MadrasaLogoImage(
                            name = madrasaName ?: title,
                            logoUrl = madrasaLogoUrl,
                            size = 38.dp
                        )
                    } else Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = title,
                    color = QawmiBrand.OnTopBar,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
        }
        HorizontalDivider(color = QawmiBrand.TopBarContainerVariant)
    }
}

/**
 * Web-parity Parent / Student Portal Mobile Header matching `app/portal/PortalShell.tsx`.
 * Dark topbar with Menu drawer trigger, emerald BookOpen badge, "প্যারেন্ট পোর্টাল",
 * KeyRound quick action, Refresh, and circular Emerald user avatar.
 */
@Composable
fun StudentPortalHeader(
    userFullName: String,
    photoUrl: String?,
    madrasaName: String? = null,
    madrasaLogoUrl: String? = null,
    onRefresh: () -> Unit,
    onNavigate: (String) -> Unit
) {
    DarkPortalHeader(
        title = stringResource(R.string.portal_parent_portal),
        badgeIcon = Icons.Default.MenuBook,
        madrasaName = madrasaName,
        madrasaLogoUrl = madrasaLogoUrl,
        menuContent = { closeMenu ->
            DropdownMenuItem(
                text = { Text(stringResource(R.string.portal_attendance_details)) },
                leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                onClick = { closeMenu(); onNavigate(Routes.STUDENT_ATTENDANCE) }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.portal_hifz_and_sabak)) },
                leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                onClick = { closeMenu(); onNavigate(Routes.STUDENT_ACADEMIC) }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.portal_exams_and_results)) },
                leadingIcon = { Icon(Icons.Default.EmojiEvents, contentDescription = null) },
                onClick = { closeMenu(); onNavigate(Routes.STUDENT_EXAMS) }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.portal_fee_and_receipts)) },
                leadingIcon = { Icon(Icons.Default.CreditCard, contentDescription = null) },
                onClick = { closeMenu(); onNavigate(Routes.FEES) }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.portal_notice_board)) },
                leadingIcon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                onClick = { closeMenu(); onNavigate(Routes.NOTIFICATIONS) }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.portal_settings)) },
                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                onClick = { closeMenu(); onNavigate(Routes.SETTINGS) }
            )
        },
        actions = {
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.qawmiMinTouchTarget()
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.portal_refresh),
                    tint = QawmiBrand.OnTopBarVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            DarkTopBarAction(onClick = { onNavigate(Routes.SETTINGS) }) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(QawmiBrand.TopBarAccentContainer)
                        .border(1.dp, QawmiBrand.TopBarAccentOutline, MaterialTheme.shapes.small),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = stringResource(R.string.portal_password_and_settings),
                        tint = QawmiBrand.OnTopBarAccentContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            DarkTopBarAvatar(
                userFullName = userFullName,
                photoUrl = photoUrl,
                fallbackInitial = stringResource(R.string.portal_parent_initial),
                onClick = { onNavigate(Routes.SETTINGS) }
            )
        }
    )
}

/**
 * Web-parity Teacher Portal Mobile Header matching `app/teacher-portal/TeacherShell.tsx`.
 * Dark topbar with Menu drawer trigger, emerald GraduationCap badge, "শিক্ষক পোর্টাল",
 * Notification Bell, Refresh, and circular Emerald user avatar.
 */
@Composable
fun TeacherPortalHeader(
    teacherName: String,
    photoUrl: String? = null,
    madrasaName: String? = null,
    madrasaLogoUrl: String? = null,
    onRefresh: () -> Unit,
    onNavigate: (String) -> Unit
) {
    DarkPortalHeader(
        title = stringResource(R.string.portal_teacher_portal),
        badgeIcon = Icons.Default.School,
        madrasaName = madrasaName,
        madrasaLogoUrl = madrasaLogoUrl,
        menuContent = { closeMenu ->
            DropdownMenuItem(
                text = { Text(stringResource(R.string.portal_attendance_taking)) },
                leadingIcon = { Icon(Icons.Default.FactCheck, contentDescription = null) },
                onClick = { closeMenu(); onNavigate(Routes.ATTENDANCE) }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.portal_sabak_and_kitab)) },
                leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                onClick = { closeMenu(); onNavigate(Routes.HIFZ_KITAB) }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.portal_exams_and_marks_entry)) },
                leadingIcon = { Icon(Icons.Default.Assignment, contentDescription = null) },
                onClick = { closeMenu(); onNavigate(Routes.TEACHER_MARKS) }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.portal_notice_board)) },
                leadingIcon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                onClick = { closeMenu(); onNavigate(Routes.NOTIFICATIONS) }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.portal_settings)) },
                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                onClick = { closeMenu(); onNavigate(Routes.SETTINGS) }
            )
        },
        actions = {
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.qawmiMinTouchTarget()
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.portal_refresh),
                    tint = QawmiBrand.OnTopBarVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .qawmiMinTouchTarget()
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onNavigate(Routes.NOTIFICATIONS) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = stringResource(R.string.portal_notifications),
                    tint = QawmiBrand.OnTopBarVariant,
                    modifier = Modifier.size(21.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 10.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                )
            }

            DarkTopBarAvatar(
                userFullName = teacherName,
                photoUrl = photoUrl,
                fallbackInitial = stringResource(R.string.portal_teacher_initial),
                onClick = { onNavigate(Routes.SETTINGS) }
            )
        }
    )
}
