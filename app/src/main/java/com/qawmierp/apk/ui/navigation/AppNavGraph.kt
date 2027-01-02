package com.qawmierp.apk.ui.navigation

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.qawmierp.apk.R
import com.qawmierp.apk.core.auth.RoleRouter
import com.qawmierp.apk.core.storage.SessionManager
import com.qawmierp.apk.core.push.PushDeepLink
import com.qawmierp.apk.core.push.PushManager
import com.qawmierp.apk.ui.academic.AttendanceScreen
import com.qawmierp.apk.ui.academic.HifzKitabScreen
import com.qawmierp.apk.ui.academic.StudentsScreen
import com.qawmierp.apk.ui.auth.AppVersionGate
import com.qawmierp.apk.ui.auth.AuthViewModel
import com.qawmierp.apk.ui.auth.BrandedSplashScreen
import com.qawmierp.apk.ui.auth.LoginScreen
import com.qawmierp.apk.ui.auth.RegisterScreen
import com.qawmierp.apk.ui.dashboard.AdminDashboardScreen
import com.qawmierp.apk.ui.exams.ExamsScreen
import com.qawmierp.apk.ui.finance.FinanceScreen
import com.qawmierp.apk.ui.operations.OperationsScreen
import com.qawmierp.apk.ui.portal.StudentPortalScreen
import com.qawmierp.apk.ui.portal.TeacherPortalScreen
import com.qawmierp.apk.ui.portal.StudentAttendanceScreen
import com.qawmierp.apk.ui.portal.StudentAcademicScreen
import com.qawmierp.apk.ui.portal.StudentAssignmentsScreen
import com.qawmierp.apk.ui.portal.StudentExamsScreen
import com.qawmierp.apk.ui.portal.StudentHolidaysScreen
import com.qawmierp.apk.ui.portal.StudentRoutineScreen
import com.qawmierp.apk.ui.portal.TeacherExamRoutineScreen
import com.qawmierp.apk.ui.portal.TeacherFaceEnrollScreen
import com.qawmierp.apk.ui.portal.TeacherLeaveScreen
import com.qawmierp.apk.ui.portal.TeacherMarksSummaryScreen
import com.qawmierp.apk.ui.portal.TeacherNoticesScreen
import com.qawmierp.apk.ui.portal.TeacherRoutineScreen
import com.qawmierp.apk.ui.portal.TeacherScanAttendanceScreen
import com.qawmierp.apk.ui.utility.FeesScreen
import com.qawmierp.apk.ui.utility.NotificationsScreen
import com.qawmierp.apk.ui.utility.SettingsScreen
import com.qawmierp.apk.ui.p2.AdminFeeStructuresScreen
import com.qawmierp.apk.ui.p2.AdminFeeWaiversScreen
import com.qawmierp.apk.ui.p2.AdminSessionsScreen
import com.qawmierp.apk.ui.p2.AdminStaffScreen
import com.qawmierp.apk.ui.p2.GuardianDocumentsScreen
import com.qawmierp.apk.ui.p2.GuardianFeedbackScreen
import com.qawmierp.apk.ui.p2.NooraniProgressScreen
import com.qawmierp.apk.ui.p2.TeacherAssignmentsScreen
import com.qawmierp.apk.ui.p2.TeacherMarksScreen
import com.qawmierp.apk.ui.p2.TeacherSyllabusScreen
import com.qawmierp.apk.ui.gate.GateDutyScreen
import com.qawmierp.apk.ui.messaging.MessagingScreen
import com.qawmierp.apk.ui.portal.PortalViewModel

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val badge: Int = 0
)

/**
 * Bottom tabs for a role — pure and unit-tested. The tab SET comes only
 * from [RoleRouter] (never from the current route, never an admin
 * default): a `guardian_student` keeps student tabs on every route.
 */
fun bottomTabsFor(role: String?, currentRoute: String? = null): List<String> =
    RoleRouter.bottomTabRoutes(role, currentRoute)

private fun bottomNavTab(
    route: String,
    unreadCount: Int,
    messagingUnread: Int,
    pendingAttendanceCount: Int
): BottomNavTab = when (route) {
    Routes.TEACHER_PORTAL, Routes.STUDENT_PORTAL ->
        BottomNavTab(route, R.string.dash_portal, Icons.Default.Home, unreadCount)
    Routes.ADMIN_DASHBOARD ->
        BottomNavTab(route, R.string.dash_home, Icons.Default.Home, unreadCount)
    Routes.STUDENTS ->
        BottomNavTab(route, R.string.dash_students_short, Icons.Default.People)
    Routes.ATTENDANCE ->
        BottomNavTab(route, R.string.dash_attendance, Icons.Default.FactCheck, pendingAttendanceCount)
    Routes.HIFZ_KITAB ->
        BottomNavTab(route, R.string.dash_sabak, Icons.Default.MenuBook)
    Routes.FEES ->
        BottomNavTab(route, R.string.dash_fees, Icons.Default.Payments)
    Routes.STUDENT_EXAMS ->
        BottomNavTab(route, R.string.dash_exams, Icons.Default.Assignment)
    Routes.FINANCE ->
        BottomNavTab(route, R.string.dash_accounts, Icons.Default.AccountBalance)
    Routes.MESSAGES ->
        BottomNavTab(route, R.string.portal_messages, Icons.Default.Chat, messagingUnread)
    else ->
        BottomNavTab(route, R.string.dash_settings, Icons.Default.Settings)
}

@Composable
fun AppNavGraph(
    sessionExpired: Boolean,
    pushManager: PushManager,
    sessionManager: SessionManager
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Role is DERIVED from the persisted session (login, getMe refresh,
    // logout and expiry all update it) — never a remembered synthetic
    // role that process death could reset into the admin tabs.
    val sessionUser by sessionManager.userFlow.collectAsStateWithLifecycle()
    val activeRole = sessionUser?.role

    // Batch 27 A/B: activity-scoped so the outer nav badges read the same
    // PortalViewModel the portal screens load (no extra API calls), and the
    // splash session verification survives leaving the splash destination.
    val portalViewModel: PortalViewModel = hiltViewModel()
    val authViewModel: AuthViewModel = hiltViewModel()
    val unreadCount by portalViewModel.unreadCount.collectAsStateWithLifecycle()
    val messagingUnread by portalViewModel.messagingUnread.collectAsStateWithLifecycle()
    val pendingAttendanceCount by portalViewModel.pendingAttendanceCount.collectAsStateWithLifecycle()

    // Messaging thread open -> outer nav hidden (composer is the bottom bar).
    var messagingThreadOpen by remember { mutableStateOf(false) }
    LaunchedEffect(currentRoute) {
        if (currentRoute != Routes.MESSAGES) messagingThreadOpen = false
    }

    // Batch B (FCM push): ask for notification permission once the user is
    // inside the app (Android 13+), not on the login screen.
    val context = LocalContext.current
    var permissionAsked by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or not, push registration proceeds either way */ }
    LaunchedEffect(currentRoute) {
        val insideApp = currentRoute != null &&
            currentRoute !in setOf(Routes.SPLASH, Routes.LOGIN, Routes.REGISTER)
        if (insideApp && !permissionAsked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permissionAsked = true
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Batch B (FCM push): a tapped notification leaves a pending deep link;
    // honour it once past splash/login so it also works from a cold start.
    val pendingDeepLink by pushManager.pendingDeepLink.collectAsStateWithLifecycle()
    LaunchedEffect(pendingDeepLink, currentRoute, activeRole) {
        val pending = pendingDeepLink ?: return@LaunchedEffect
        val route = currentRoute ?: return@LaunchedEffect
        if (route in setOf(Routes.SPLASH, Routes.LOGIN, Routes.REGISTER)) return@LaunchedEffect
        // Wait for the real session role; never guess one from the route.
        val role = activeRole ?: return@LaunchedEffect
        val home = RoleRouter.homeRoute(role)
        val target = PushDeepLink.resolve(pending.first, pending.second, role, home)
        pushManager.clearPendingDeepLink()
        if (target != route) {
            navController.navigate(target) { launchSingleTop = true }
        }
    }

    LaunchedEffect(sessionExpired) {
        if (sessionExpired) {
            portalViewModel.reset()
            navController.navigate(Routes.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    // Route guard: a portal role that somehow lands on an admin/teacher
    // route (stale back stack, push, old tab set) goes to its own home
    // instead of firing admin APIs and collecting 403s.
    LaunchedEffect(activeRole, currentRoute) {
        val route = currentRoute ?: return@LaunchedEffect
        if (activeRole == null) return@LaunchedEffect
        val redirect = RoleRouter.guardRedirect(activeRole, route)
        if (redirect != null && redirect != route) {
            navController.navigate(redirect) {
                launchSingleTop = true
                popUpTo(route) { inclusive = true }
            }
        }
    }

    val showBottomBar = shouldShowBottomNav(currentRoute, messagingThreadOpen)

    val bottomTabs = bottomTabsFor(activeRole, currentRoute).map { route ->
        bottomNavTab(route, unreadCount, messagingUnread, pendingAttendanceCount)
    }
    AppVersionGate()

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                // Template bottom nav: header surface, hairline top border,
                // emerald-500/18 pill behind the active icon, 10.5sp label.
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 0.dp
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (currentRoute != tab.route) {
                                        navController.navigate(tab.route) {
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = com.qawmierp.apk.ui.theme.QawmiPalette
                                        .Brand500.copy(alpha = 0.18f),
                                    unselectedIconColor =
                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor =
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                icon = {
                                    BadgedBox(badge = {
                                        if (tab.badge > 0) {
                                            Badge {
                                                Text(
                                                    if (tab.badge > 99) "99+"
                                                    else tab.badge.toString()
                                                )
                                            }
                                        }
                                    }) {
                                        Icon(
                                            tab.icon,
                                            contentDescription = stringResource(tab.labelRes),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        stringResource(tab.labelRes),
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = if (selected) {
                                            androidx.compose.ui.text.font.FontWeight.Bold
                                        } else {
                                            androidx.compose.ui.text.font.FontWeight.Medium
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.SPLASH) {
                val state by authViewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(Unit) {
                    authViewModel.checkExistingSession()
                }
                LaunchedEffect(state.targetRoute) {
                    state.targetRoute?.let { route ->
                        authViewModel.clearTargetRoute()
                        navController.navigate(route) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                }
                BrandedSplashScreen()
            }

            composable(Routes.LOGIN) {
                LoginScreen(
                    viewModel = authViewModel,
                    onNavigateToRoute = { route ->
                        authViewModel.clearTargetRoute()
                        portalViewModel.reset()
                        navController.navigate(route) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    },
                    onNavigateToRegister = { navController.navigate(Routes.REGISTER) }
                )
            }

            composable(Routes.REGISTER) {
                RegisterScreen(
                    viewModel = authViewModel,
                    onNavigateToRoute = { route ->
                        authViewModel.clearTargetRoute()
                        portalViewModel.reset()
                        navController.navigate(route) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.ADMIN_DASHBOARD) {
                AdminDashboardScreen(onNavigate = { navController.navigate(it) })
            }
            composable(Routes.TEACHER_PORTAL) {
                TeacherPortalScreen(onNavigate = { navController.navigate(it) }, viewModel = portalViewModel)
            }
            composable(Routes.STUDENT_PORTAL) {
                StudentPortalScreen(onNavigate = { navController.navigate(it) }, viewModel = portalViewModel)
            }
            composable(Routes.STUDENT_ATTENDANCE) {
                StudentAttendanceScreen(onBack = { navController.popBackStack() }, viewModel = portalViewModel)
            }
            composable(Routes.STUDENT_ACADEMIC) {
                StudentAcademicScreen(onBack = { navController.popBackStack() }, viewModel = portalViewModel)
            }
            composable(Routes.STUDENT_EXAMS) {
                StudentExamsScreen(onBack = { navController.popBackStack() }, viewModel = portalViewModel)
            }
            composable(Routes.STUDENTS) {
                StudentsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ATTENDANCE) {
                AttendanceScreen(
                    onBack = { navController.popBackStack() },
                    onScanHajira = if (RoleRouter.isTeacher(activeRole)) {
                        { navController.navigate(Routes.TEACHER_SCAN_ATTENDANCE) }
                    } else null,
                    onAttendanceChanged = { portalViewModel.invalidateTeacherCache() }
                )
            }
            composable(Routes.TEACHER_SCAN_ATTENDANCE) {
                TeacherScanAttendanceScreen(
                    onBack = { navController.popBackStack() },
                    onAttendanceMarked = { portalViewModel.invalidateTeacherCache() },
                    onOpenFaceEnroll = { navController.navigate(Routes.TEACHER_FACE_ENROLL) }
                )
            }
            composable(Routes.TEACHER_FACE_ENROLL) {
                TeacherFaceEnrollScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.TEACHER_MARKS_SUMMARY) {
                TeacherMarksSummaryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenMarksEntry = { navController.navigate(Routes.TEACHER_MARKS) },
                    viewModel = portalViewModel
                )
            }
            composable(Routes.TEACHER_EXAM_ROUTINE) {
                TeacherExamRoutineScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.TEACHER_NOTICES) {
                TeacherNoticesScreen(
                    onBack = { navController.popBackStack() },
                    viewModel = portalViewModel
                )
            }
            composable(Routes.HIFZ_KITAB) {
                HifzKitabScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.FEES) {
                FeesScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.EXAMS) {
                ExamsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.FINANCE) {
                FinanceScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.OPERATIONS) {
                OperationsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(
                    onBack = { navController.popBackStack() },
                    onUnreadChanged = { portalViewModel.refreshUnreadCount() }
                )
            }
            composable(Routes.TEACHER_LEAVE) {
                TeacherLeaveScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.TEACHER_ROUTINE) {
                TeacherRoutineScreen(onBack = { navController.popBackStack() }, viewModel = portalViewModel)
            }
            composable(Routes.STUDENT_ROUTINE) {
                StudentRoutineScreen(onBack = { navController.popBackStack() }, viewModel = portalViewModel)
            }
            composable(Routes.STUDENT_ASSIGNMENTS) {
                StudentAssignmentsScreen(onBack = { navController.popBackStack() }, viewModel = portalViewModel)
            }
            composable(Routes.STUDENT_HOLIDAYS) {
                StudentHolidaysScreen(onBack = { navController.popBackStack() }, viewModel = portalViewModel)
            }
            composable(Routes.TEACHER_ASSIGNMENTS) {
                TeacherAssignmentsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.TEACHER_SYLLABUS) {
                TeacherSyllabusScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.TEACHER_MARKS) {
                TeacherMarksScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSummary = { navController.navigate(Routes.TEACHER_MARKS_SUMMARY) },
                    onOpenExamRoutine = { navController.navigate(Routes.TEACHER_EXAM_ROUTINE) },
                    onMarksChanged = { portalViewModel.invalidateTeacherCache() }
                )
            }
            composable(Routes.NOORANI_PROGRESS) {
                NooraniProgressScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.TEACHER_GATE_DUTY) {
                GateDutyScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.MESSAGES) {
                MessagingScreen(
                    onBack = { navController.popBackStack() },
                    onThreadOpenChanged = { messagingThreadOpen = it }
                )
            }
            composable(Routes.GUARDIAN_FEEDBACK) {
                GuardianFeedbackScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.GUARDIAN_DOCUMENTS) {
                GuardianDocumentsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ADMIN_STAFF) {
                AdminStaffScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ADMIN_SESSIONS) {
                AdminSessionsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ADMIN_FEE_STRUCTURES) {
                AdminFeeStructuresScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ADMIN_FEE_WAIVERS) {
                AdminFeeWaiversScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onLoggedOut = {
                        portalViewModel.reset()
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
