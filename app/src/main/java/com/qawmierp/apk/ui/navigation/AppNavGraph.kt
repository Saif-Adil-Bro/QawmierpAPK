package com.qawmierp.apk.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.qawmierp.apk.R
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
import com.qawmierp.apk.ui.portal.TeacherLeaveScreen
import com.qawmierp.apk.ui.portal.TeacherRoutineScreen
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

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

@Composable
fun AppNavGraph(sessionExpired: Boolean, userRole: String? = null) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var activeRole by remember(userRole) { mutableStateOf(userRole) }

    LaunchedEffect(sessionExpired) {
        if (sessionExpired) {
            navController.navigate(Routes.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    val showBottomBar = currentRoute != null &&
        currentRoute !in setOf(Routes.SPLASH, Routes.LOGIN, Routes.REGISTER)

    val bottomTabs = remember(activeRole, currentRoute) {
        val role = activeRole?.lowercase()
        when {
            role in setOf("teacher", "ustad") || currentRoute == Routes.TEACHER_PORTAL -> listOf(
                BottomNavTab(Routes.TEACHER_PORTAL, R.string.dash_portal, Icons.Default.Home),
                BottomNavTab(Routes.ATTENDANCE, R.string.dash_attendance, Icons.Default.FactCheck),
                BottomNavTab(Routes.HIFZ_KITAB, R.string.dash_sabak, Icons.Default.MenuBook),
                BottomNavTab(Routes.SETTINGS, R.string.dash_settings, Icons.Default.Settings)
            )
            role in setOf("student", "parent", "guardian") || currentRoute == Routes.STUDENT_PORTAL -> listOf(
                BottomNavTab(Routes.STUDENT_PORTAL, R.string.dash_portal, Icons.Default.Home),
                BottomNavTab(Routes.FEES, R.string.dash_fees, Icons.Default.Payments),
                BottomNavTab(Routes.STUDENT_EXAMS, R.string.dash_exams, Icons.Default.Assignment),
                BottomNavTab(Routes.SETTINGS, R.string.dash_settings, Icons.Default.Settings)
            )
            else -> listOf(
                BottomNavTab(Routes.ADMIN_DASHBOARD, R.string.dash_home, Icons.Default.Home),
                BottomNavTab(Routes.STUDENTS, R.string.dash_students_short, Icons.Default.People),
                BottomNavTab(Routes.ATTENDANCE, R.string.dash_attendance, Icons.Default.FactCheck),
                BottomNavTab(Routes.FINANCE, R.string.dash_accounts, Icons.Default.AccountBalance),
                BottomNavTab(Routes.SETTINGS, R.string.dash_settings, Icons.Default.Settings)
            )
        }
    }

    AppVersionGate()

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                if (currentRoute != tab.route) {
                                    navController.navigate(tab.route) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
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
                val authViewModel: AuthViewModel = hiltViewModel()
                val state by authViewModel.uiState.collectAsState()

                LaunchedEffect(Unit) {
                    authViewModel.checkExistingSession()
                }
                LaunchedEffect(state.targetRoute) {
                    state.targetRoute?.let { route ->
                        activeRole = state.currentUser?.role
                        navController.navigate(route) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                }
                BrandedSplashScreen()
            }

            composable(Routes.LOGIN) {
                LoginScreen(
                    onNavigateToRoute = { route ->
                        activeRole = when (route) {
                            Routes.TEACHER_PORTAL -> "teacher"
                            Routes.STUDENT_PORTAL -> "student"
                            else -> "super_admin"
                        }
                        navController.navigate(route) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    },
                    onNavigateToRegister = { navController.navigate(Routes.REGISTER) }
                )
            }

            composable(Routes.REGISTER) {
                RegisterScreen(
                    onNavigateToRoute = { route ->
                        activeRole = "super_admin"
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
                TeacherPortalScreen(onNavigate = { navController.navigate(it) })
            }
            composable(Routes.STUDENT_PORTAL) {
                StudentPortalScreen(onNavigate = { navController.navigate(it) })
            }
            composable(Routes.STUDENT_ATTENDANCE) {
                StudentAttendanceScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.STUDENT_ACADEMIC) {
                StudentAcademicScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.STUDENT_EXAMS) {
                StudentExamsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.STUDENTS) {
                StudentsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.ATTENDANCE) {
                AttendanceScreen(onBack = { navController.popBackStack() })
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
                NotificationsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.TEACHER_LEAVE) {
                TeacherLeaveScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.TEACHER_ROUTINE) {
                TeacherRoutineScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.STUDENT_ROUTINE) {
                StudentRoutineScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.STUDENT_ASSIGNMENTS) {
                StudentAssignmentsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.STUDENT_HOLIDAYS) {
                StudentHolidaysScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.TEACHER_ASSIGNMENTS) {
                TeacherAssignmentsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.TEACHER_SYLLABUS) {
                TeacherSyllabusScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.TEACHER_MARKS) {
                TeacherMarksScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.NOORANI_PROGRESS) {
                NooraniProgressScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.TEACHER_GATE_DUTY) {
                GateDutyScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.MESSAGES) {
                MessagingScreen(onBack = { navController.popBackStack() })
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
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
