package com.example.balaghat_app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.BottomNavItem
import com.example.balaghat_app.ui.components.OneUiBottomBar
import com.example.balaghat_app.ui.components.OneUiFab
import com.example.balaghat_app.ui.screens.detail.ReportDetailScreen
import com.example.balaghat_app.ui.screens.editor.ReportEditorScreen
import com.example.balaghat_app.ui.screens.home.HomeScreen
import com.example.balaghat_app.ui.screens.lock.AppLockSettingsScreen
import com.example.balaghat_app.ui.screens.reports.ReportsScreen
import com.example.balaghat_app.ui.screens.reports.ReportsViewModel
import com.example.balaghat_app.ui.screens.settings.AboutScreen
import com.example.balaghat_app.ui.screens.settings.BackupRestoreScreen
import com.example.balaghat_app.ui.screens.settings.ClassificationsManagementScreen
import com.example.balaghat_app.ui.screens.settings.DisplayAndEditorSettingsScreen
import com.example.balaghat_app.ui.screens.settings.LanguageSelectionScreen
import com.example.balaghat_app.ui.screens.settings.PermissionsScreen
import com.example.balaghat_app.ui.screens.settings.PrimarySourcesManagementScreen
import com.example.balaghat_app.ui.screens.settings.ShareTemplateSettingsScreen
import com.example.balaghat_app.ui.screens.settings.SettingsScreen
import com.example.balaghat_app.ui.screens.settings.SourcesManagementScreen
import com.example.balaghat_app.ui.screens.settings.ThemeSelectionScreen
import com.example.balaghat_app.ui.screens.settings.TrashScreen
import com.example.balaghat_app.ui.screens.settings.TypesManagementScreen
import com.example.balaghat_app.ui.screens.settings.WeekStartSelectionScreen
import com.example.balaghat_app.ui.theme.BalaghatTheme

@Composable
fun BalaghatAppRoot(
    modifier: Modifier = Modifier,
    reportsViewModel: ReportsViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selectedReportsDate by reportsViewModel.selectedDate.collectAsStateWithLifecycle()
    val isReportsSelectionMode by reportsViewModel.isSelectionMode.collectAsStateWithLifecycle()
    var detailScopedReportIds by rememberSaveable { mutableStateOf(longArrayOf()) }

    val bottomItems = listOf(
        BottomNavItem(
            route = BalaghatRoutes.HOME,
            labelResId = R.string.nav_home,
            icon = Icons.Outlined.Assessment
        ),
        BottomNavItem(
            route = BalaghatRoutes.REPORTS,
            labelResId = R.string.nav_reports,
            icon = Icons.Outlined.Description
        )
    )

    val showBottomBar = currentRoute == BalaghatRoutes.HOME ||
        (currentRoute == BalaghatRoutes.REPORTS && !isReportsSelectionMode)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BalaghatTheme.colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                OneUiBottomBar(
                    items = bottomItems,
                    currentRoute = currentRoute,
                    onSelectItem = { item ->
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = currentRoute == BalaghatRoutes.HOME ||
                    (currentRoute == BalaghatRoutes.REPORTS && !isReportsSelectionMode),
                enter = scaleIn(tween(180)) + fadeIn(tween(180)),
                exit = scaleOut(tween(150)) + fadeOut(tween(150))
            ) {
                OneUiFab(onClick = {
                    val initialDateMillis = if (currentRoute == BalaghatRoutes.REPORTS) {
                        DateTimeUtils.startOfDayMillis(selectedReportsDate)
                    } else {
                        null
                    }
                    navController.navigate(
                        BalaghatRoutes.reportEditorRoute(initialDateMillis = initialDateMillis)
                    )
                })
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = BalaghatRoutes.HOME,
                enterTransition = { fadeIn(animationSpec = tween(220)) },
                exitTransition = { fadeOut(animationSpec = tween(180)) },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None }
            ) {
                composable(BalaghatRoutes.HOME) {
                    HomeScreen(
                        onOpenSettings = { navController.navigate(BalaghatRoutes.SETTINGS) },
                        onOpenReportsWithFilter = { filter ->
                            reportsViewModel.applyExternalFilter(filter)
                            navController.navigate(BalaghatRoutes.REPORTS) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenReportDetail = { reportId ->
                            detailScopedReportIds = longArrayOf(reportId)
                            navController.navigate(BalaghatRoutes.reportDetailRoute(reportId))
                        }
                    )
                }
                composable(BalaghatRoutes.REPORTS) {
                    ReportsScreen(
                        viewModel = reportsViewModel,
                        onOpenSettings = { navController.navigate(BalaghatRoutes.SETTINGS) },
                        onOpenReport = { reportId ->
                            detailScopedReportIds = reportsViewModel.getScopedReportIds(reportId).toLongArray()
                            navController.navigate(BalaghatRoutes.reportDetailRoute(reportId))
                        },
                        onCreateReportForDate = { date ->
                            navController.navigate(
                                BalaghatRoutes.reportEditorRoute(
                                    initialDateMillis = DateTimeUtils.startOfDayMillis(date)
                                )
                            )
                        }
                    )
                }
                composable(BalaghatRoutes.SETTINGS) {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onOpenTypes = { navController.navigate(BalaghatRoutes.SETTINGS_TYPES) },
                        onOpenSources = { navController.navigate(BalaghatRoutes.SETTINGS_SOURCES) },
                        onOpenPrimarySources = {
                            navController.navigate(BalaghatRoutes.SETTINGS_PRIMARY_SOURCES)
                        },
                        onOpenClassifications = {
                            navController.navigate(BalaghatRoutes.SETTINGS_CLASSIFICATIONS)
                        },
                        onOpenWeekStart = { navController.navigate(BalaghatRoutes.SETTINGS_WEEK_START) },
                        onOpenBackup = { navController.navigate(BalaghatRoutes.SETTINGS_BACKUP) },
                        onOpenTrash = { navController.navigate(BalaghatRoutes.SETTINGS_TRASH) },
                        onOpenTheme = { navController.navigate(BalaghatRoutes.SETTINGS_THEME) },
                        onOpenLanguage = { navController.navigate(BalaghatRoutes.SETTINGS_LANGUAGE) },
                        onOpenDisplayEditor = { navController.navigate(BalaghatRoutes.SETTINGS_DISPLAY_EDITOR) },
                        onOpenShareTemplate = { navController.navigate(BalaghatRoutes.SETTINGS_SHARE_TEMPLATE) },
                        onOpenPermissions = { navController.navigate(BalaghatRoutes.SETTINGS_PERMISSIONS) },
                        onOpenAppLock = { navController.navigate(BalaghatRoutes.SETTINGS_APP_LOCK) },
                        onOpenAbout = { navController.navigate(BalaghatRoutes.SETTINGS_ABOUT) }
                    )
                }
                composable(BalaghatRoutes.SETTINGS_TYPES) {
                    TypesManagementScreen(onBack = { navController.popBackStack() })
                }
                composable(BalaghatRoutes.SETTINGS_SOURCES) {
                    SourcesManagementScreen(onBack = { navController.popBackStack() })
                }
                composable(BalaghatRoutes.SETTINGS_PRIMARY_SOURCES) {
                    PrimarySourcesManagementScreen(onBack = { navController.popBackStack() })
                }
                composable(BalaghatRoutes.SETTINGS_CLASSIFICATIONS) {
                    ClassificationsManagementScreen(onBack = { navController.popBackStack() })
                }
                composable(BalaghatRoutes.SETTINGS_WEEK_START) {
                    WeekStartSelectionScreen(onBack = { navController.popBackStack() })
                }
                composable(BalaghatRoutes.SETTINGS_BACKUP) {
                    BackupRestoreScreen(onBack = { navController.popBackStack() })
                }
                composable(BalaghatRoutes.SETTINGS_TRASH) {
                    TrashScreen(onBack = { navController.popBackStack() })
                }
                composable(BalaghatRoutes.SETTINGS_THEME) {
                    ThemeSelectionScreen(onBack = { navController.popBackStack() })
                }
                composable(BalaghatRoutes.SETTINGS_LANGUAGE) {
                    LanguageSelectionScreen(onBack = { navController.popBackStack() })
                }
                composable(BalaghatRoutes.SETTINGS_DISPLAY_EDITOR) {
                    DisplayAndEditorSettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(BalaghatRoutes.SETTINGS_SHARE_TEMPLATE) {
                    ShareTemplateSettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(BalaghatRoutes.SETTINGS_PERMISSIONS) {
                    PermissionsScreen(onBack = { navController.popBackStack() })
                }
                composable(BalaghatRoutes.SETTINGS_APP_LOCK) {
                    AppLockSettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(BalaghatRoutes.SETTINGS_ABOUT) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = "${BalaghatRoutes.REPORT_EDITOR}?${BalaghatRoutes.ARG_REPORT_ID}={${BalaghatRoutes.ARG_REPORT_ID}}&${BalaghatRoutes.ARG_INITIAL_DATE}={${BalaghatRoutes.ARG_INITIAL_DATE}}",
                    arguments = listOf(
                        navArgument(BalaghatRoutes.ARG_REPORT_ID) {
                            type = NavType.LongType
                            defaultValue = -1L
                        },
                        navArgument(BalaghatRoutes.ARG_INITIAL_DATE) {
                            type = NavType.LongType
                            defaultValue = -1L
                        }
                    )
                ) {
                    ReportEditorScreen(
                        onClose = { navController.popBackStack() },
                        onSaved = { _ -> navController.popBackStack() },
                        onDeleted = {
                            navController.popBackStack(BalaghatRoutes.REPORTS, inclusive = false)
                        }
                    )
                }
                composable(
                    route = "${BalaghatRoutes.REPORT_DETAIL}/{${BalaghatRoutes.ARG_REPORT_ID}}",
                    arguments = listOf(
                        navArgument(BalaghatRoutes.ARG_REPORT_ID) {
                            type = NavType.LongType
                        }
                    )
                ) {
                    ReportDetailScreen(
                        scopedReportIds = detailScopedReportIds.toList(),
                        onBack = { navController.popBackStack() },
                        onEdit = { reportId ->
                            navController.navigate(BalaghatRoutes.reportEditorRoute(reportId = reportId))
                        },
                        onDeleted = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
