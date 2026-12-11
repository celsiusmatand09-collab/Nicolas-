package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.AppAuthState
import com.example.ui.ChoirViewModel
import com.example.ui.components.PdfViewerDialog
import com.example.ui.components.PersistentAudioPlayerBar
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthGateScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiturgicalScreen
import com.example.ui.screens.PartitionsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SuspendedAccountScreen
import com.example.ui.theme.ChoraleSaintNicolasTheme

object ChoirRoutes {
    const val HOME = "home"
    const val PARTITIONS = "partitions"
    const val LITURGY = "liturgy"
    const val ADMIN = "admin"
    const val PROFILE = "profile"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChoraleSaintNicolasTheme {
                ChoirApplicationRoot()
            }
        }
    }
}

@Composable
fun ChoirApplicationRoot(viewModel: ChoirViewModel = viewModel()) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val pdfPreview by viewModel.pdfPreview.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedback) {
        val msg = feedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val state = authState) {
            is AppAuthState.Splash -> SplashScreen()

            is AppAuthState.Unauthenticated -> {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        AuthGateScreen(
                            mode = viewModel.dataSourceMode,
                            isBusy = isBusy,
                            onSignIn = viewModel::signIn,
                            onRegisterInvited = viewModel::registerWithInvitation,
                            onResetPassword = viewModel::sendPasswordReset
                        )
                    }
                }
            }

            is AppAuthState.Suspended -> {
                SuspendedAccountScreen(
                    profile = state.profile,
                    onSignOut = viewModel::signOut
                )
            }

            is AppAuthState.Authenticated -> {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                val tabs = buildList {
                    add(NavTab(ChoirRoutes.HOME, "Accueil", Icons.Filled.Home, Icons.Outlined.Home))
                    add(NavTab(ChoirRoutes.PARTITIONS, "Partitions", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic))
                    add(NavTab(ChoirRoutes.LITURGY, "Liturgie", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook))
                    if (state.profile.role.canAccessAdminDashboard) {
                        add(NavTab(ChoirRoutes.ADMIN, "Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings))
                    }
                    add(NavTab(ChoirRoutes.PROFILE, "Profil", Icons.Filled.Person, Icons.Outlined.Person))
                }

                fun navigateTo(route: String) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 680.dp

                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (!useRail) {
                                Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                                    PersistentAudioPlayerBar(
                                        state = audioState,
                                        onTogglePlayPause = viewModel::toggleAudioPlayPause,
                                        onSeek = viewModel::seekAudioTo,
                                        onCycleSpeed = viewModel::cycleAudioSpeed,
                                        onClose = viewModel::stopAudio
                                    )
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    ) {
                                        tabs.forEach { tab ->
                                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { navigateTo(tab.route) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label, maxLines = 1) },
                                                modifier = Modifier.testTag("nav_${tab.route}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateTo(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag("rail_${tab.route}")
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                NavHost(
                                    navController = navController,
                                    startDestination = ChoirRoutes.HOME,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    composable(ChoirRoutes.HOME) {
                                        HomeScreen(
                                            profile = state.profile,
                                            dataset = state.dataset,
                                            mode = viewModel.dataSourceMode,
                                            resolveImageUrl = viewModel::resolveAnnouncementImageUrl,
                                            onRefresh = viewModel::refreshData,
                                            onNavigateToPartitions = { navigateTo(ChoirRoutes.PARTITIONS) },
                                            onNavigateToLiturgy = { navigateTo(ChoirRoutes.LITURGY) }
                                        )
                                    }
                                    composable(ChoirRoutes.PARTITIONS) {
                                        PartitionsScreen(
                                            dataset = state.dataset,
                                            activeTrackId = audioState.currentTrack?.id,
                                            onOpenPdf = viewModel::openPartitionPdf,
                                            onDownloadPdf = viewModel::downloadPartitionPdfDirectly,
                                            onPlayAudio = viewModel::playAudioTrack
                                        )
                                    }
                                    composable(ChoirRoutes.LITURGY) {
                                        LiturgicalScreen(
                                            dataset = state.dataset,
                                            onOpenReadingPdf = viewModel::openReadingPdf
                                        )
                                    }
                                    composable(ChoirRoutes.ADMIN) {
                                        if (state.profile.role.canAccessAdminDashboard) {
                                            AdminScreen(
                                                currentProfile = state.profile,
                                                dataset = state.dataset,
                                                isBusy = isBusy,
                                                onInviteMember = viewModel::inviteMember,
                                                onUpdateRole = viewModel::updateMemberRole,
                                                onSetSuspended = viewModel::setMemberSuspended,
                                                onAddPartition = viewModel::addPartition,
                                                onAddAudio = viewModel::addAudioToPartition,
                                                onPublishReading = viewModel::publishReading,
                                                onScheduleEvent = viewModel::scheduleEvent,
                                                onSaveAnnouncement = viewModel::saveAnnouncement,
                                                onDeleteAnnouncement = viewModel::deleteAnnouncement,
                                                onShowMessage = viewModel::showFeedback
                                            )
                                        }
                                    }
                                    composable(ChoirRoutes.PROFILE) {
                                        ProfileScreen(
                                            profile = state.profile,
                                            mode = viewModel.dataSourceMode,
                                            onRefresh = viewModel::refreshData,
                                            onSignOut = viewModel::signOut
                                        )
                                    }
                                }

                                if (useRail) {
                                    PersistentAudioPlayerBar(
                                        state = audioState,
                                        onTogglePlayPause = viewModel::toggleAudioPlayPause,
                                        onSeek = viewModel::seekAudioTo,
                                        onCycleSpeed = viewModel::cycleAudioSpeed,
                                        onClose = viewModel::stopAudio,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .windowInsetsPadding(WindowInsets.navigationBars)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val activePdf = pdfPreview
        if (activePdf != null) {
            PdfViewerDialog(
                preview = activePdf,
                onDownload = viewModel::downloadCurrentPdf,
                onShare = viewModel::shareCurrentPdf,
                onDismiss = viewModel::closePdfPreview
            )
        }
    }
}
