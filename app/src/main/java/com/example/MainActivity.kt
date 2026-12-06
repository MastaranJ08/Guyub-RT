package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.AdminViewMode
import com.example.data.repository.AdminOperationsRepository
import com.example.data.repository.CommunityRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.screens.VerificationAndProfileScreen
import com.example.ui.theme.GuyubRt10Theme
import com.example.ui.viewmodel.MainPortalViewModel
import com.example.ui.viewmodel.PortalSnapshot
import com.example.ui.viewmodel.UiState
import com.example.util.BroadcastNotificationHelper
import com.example.util.ThemeMode
import com.example.util.ThemePreferenceManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    lifecycleScope.launch(Dispatchers.IO) {
      runCatching {
        val databaseId = getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(databaseId)
      }
    }
    setContent {
      val context = LocalContext.current
      val view = LocalView.current
      val scope = rememberCoroutineScope()
      val themeMode by remember(context) {
        ThemePreferenceManager.observeThemeMode(context)
      }.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
      val systemDark = isSystemInDarkTheme()
      val isDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
      }

      if (!view.isInEditMode) {
        SideEffect {
          val insetsController = WindowCompat.getInsetsController(window, view)
          insetsController.isAppearanceLightStatusBars = !isDarkTheme
          insetsController.isAppearanceLightNavigationBars = !isDarkTheme
        }
      }

      GuyubRt10Theme(darkTheme = isDarkTheme) {
        AppContent(
          themeMode = themeMode,
          isDarkTheme = isDarkTheme,
          onSelectThemeMode = { mode ->
            scope.launch { ThemePreferenceManager.setThemeMode(context, mode) }
          },
          onToggleLightDark = {
            val next = if (isDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK
            scope.launch { ThemePreferenceManager.setThemeMode(context, next) }
          },
        )
      }
    }
  }
}

@Composable
fun AppContent(
  themeMode: ThemeMode,
  isDarkTheme: Boolean,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onToggleLightDark: () -> Unit,
) {
  val context = LocalContext.current
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose {
      Firebase.auth.removeAuthStateListener(listener)
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      onAuthSuccess = { currentUser = Firebase.auth.currentUser },
      credentialManager = credentialManager,
    )
  } else {
    val uid = user.uid
    key(uid) {
      MainPortalHost(
        currentUserId = uid,
        credentialManager = credentialManager,
        themeMode = themeMode,
        isDarkTheme = isDarkTheme,
        onSelectThemeMode = onSelectThemeMode,
        onToggleLightDark = onToggleLightDark,
      )
    }
  }
}

private data class NavDestination(
  val index: Int,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String,
)

@Composable
private fun MainPortalHost(
  currentUserId: String,
  credentialManager: CredentialManager,
  themeMode: ThemeMode,
  isDarkTheme: Boolean,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onToggleLightDark: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  val viewModel: MainPortalViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        MainPortalViewModel(
          repository = CommunityRepository(db),
          adminRepository = AdminOperationsRepository(db),
          currentUserId = currentUserId,
        )
      }
    },
  )

  val portalState by viewModel.portalState.collectAsStateWithLifecycle()
  val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
  val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(feedbackMessage) {
    val msg = feedbackMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearFeedback()
  }

  val seenBroadcastIds = remember { mutableStateListOf<String>() }
  var broadcastsInitialized by remember { mutableStateOf(false) }
  val broadcasts = (portalState as? UiState.Success)?.data?.broadcasts
  LaunchedEffect(broadcasts) {
    val list = broadcasts ?: return@LaunchedEffect
    if (!broadcastsInitialized) {
      seenBroadcastIds.addAll(list.map { it.id })
      broadcastsInitialized = true
    } else {
      val newlyAdded = list.filter { it.id !in seenBroadcastIds }
      newlyAdded.forEach { bc ->
        seenBroadcastIds.add(bc.id)
        BroadcastNotificationHelper.showBroadcastNotification(
          context = context,
          broadcastId = bc.id,
          title = "[${bc.priorityEnum.label}] ${bc.title}",
          message = bc.message,
        )
      }
    }
  }

  var selectedTab by remember { mutableIntStateOf(0) }
  var servicesSubTab by remember { mutableIntStateOf(0) }

  when (val state = portalState) {
    is UiState.Loading -> {
      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
      ) { padding ->
        Box(
          modifier = Modifier.fillMaxSize().padding(padding),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(38.dp))
            Text("Memuat portal Guyub RT 10...", style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    }

    is UiState.Error -> {
      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
      ) { padding ->
        Box(
          modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Tidak dapat memuat data RT 10",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = state.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.height(4.dp))
            Button(
              onClick = { signOut(credentialManager, scope) },
            ) {
              Text("Keluar & Masuk Ulang")
            }
          }
        }
      }
    }

    is UiState.Success -> {
      val snapshot = state.data
      BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
      }
      PortalNavigationScaffold(
        snapshot = snapshot,
        selectedTab = selectedTab,
        onSelectTab = { selectedTab = it },
        servicesSubTab = servicesSubTab,
        onSelectServicesSubTab = { servicesSubTab = it },
        isSubmitting = isSubmitting,
        themeMode = themeMode,
        isDarkTheme = isDarkTheme,
        onSelectThemeMode = onSelectThemeMode,
        onToggleLightDark = onToggleLightDark,
        onSignOut = { signOut(credentialManager, scope) },
        viewModel = viewModel,
        snackbarHostState = snackbarHostState,
      )
    }
  }
}

@Composable
private fun PortalNavigationScaffold(
  snapshot: PortalSnapshot,
  selectedTab: Int,
  onSelectTab: (Int) -> Unit,
  servicesSubTab: Int,
  onSelectServicesSubTab: (Int) -> Unit,
  isSubmitting: Boolean,
  themeMode: ThemeMode,
  isDarkTheme: Boolean,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onToggleLightDark: () -> Unit,
  onSignOut: () -> Unit,
  viewModel: MainPortalViewModel,
  snackbarHostState: SnackbarHostState,
) {
  val destinations = buildList {
    add(
      NavDestination(
        0,
        stringResource(R.string.nav_home),
        Icons.Rounded.Home,
        Icons.Outlined.Home,
        "nav_tab_home",
      )
    )
    add(
      NavDestination(
        1,
        stringResource(R.string.nav_calendar),
        Icons.Rounded.CalendarMonth,
        Icons.Outlined.CalendarMonth,
        "nav_tab_calendar",
      )
    )
    add(
      NavDestination(
        2,
        if (snapshot.isPemudaMode) stringResource(R.string.nav_pemuda) else stringResource(R.string.nav_services),
        if (snapshot.isPemudaMode) Icons.Rounded.Groups else Icons.Rounded.Description,
        if (snapshot.isPemudaMode) Icons.Outlined.Groups else Icons.Outlined.Description,
        "nav_tab_services",
      )
    )
    add(
      NavDestination(
        3,
        stringResource(R.string.nav_profile),
        Icons.Rounded.Person,
        Icons.Outlined.Person,
        "nav_tab_profile",
      )
    )
    if (snapshot.isAdmin) {
      add(
        NavDestination(
          4,
          stringResource(R.string.nav_admin),
          Icons.Rounded.AdminPanelSettings,
          Icons.Outlined.AdminPanelSettings,
          "nav_tab_admin",
        )
      )
    }
  }

  val safeSelectedTab = if (selectedTab == 4 && !snapshot.isAdmin) 0 else selectedTab

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 640.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            destinations.forEach { dest ->
              val selected = safeSelectedTab == dest.index
              NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(dest.index) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label, maxLines = 1) },
                modifier = Modifier.testTag(dest.tag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            destinations.forEach { dest ->
              val selected = safeSelectedTab == dest.index
              NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(dest.index) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag(dest.tag),
              )
            }
          }
        }

        Column(modifier = Modifier.weight(1f).fillMaxSize()) {
          if (snapshot.isAdmin && snapshot.adminViewMode != AdminViewMode.ADMIN_UTAMA && safeSelectedTab != 4) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(52.dp)
                  .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Pratinjau Admin: ${snapshot.adminViewMode.label}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.weight(1f),
                )
                TextButton(
                  onClick = {
                    viewModel.setAdminViewMode(AdminViewMode.ADMIN_UTAMA)
                    onSelectTab(4)
                  },
                  modifier = Modifier.testTag("exit_admin_preview_button"),
                ) {
                  Text("Kembali ke Admin")
                }
              }
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            when (safeSelectedTab) {
              0 -> HomeScreen(
                snapshot = snapshot,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleLightDark,
                onOpenProfile = { onSelectTab(3) },
                onNavigateToCalendar = { onSelectTab(1) },
                onNavigateToServices = { subTab ->
                  onSelectServicesSubTab(subTab)
                  onSelectTab(2)
                },
                onToggleRsvp = viewModel::toggleRsvp,
              )

              1 -> CalendarScreen(
                snapshot = snapshot,
                onToggleRsvp = viewModel::toggleRsvp,
              )

              2 -> ServicesScreen(
                snapshot = snapshot,
                selectedSubTab = servicesSubTab,
                onSelectSubTab = onSelectServicesSubTab,
                onOpenVerification = { onSelectTab(3) },
                onSubmitLetter = viewModel::submitLetterRequest,
                onSubmitReport = viewModel::submitCitizenReport,
                onCheckInPatrol = viewModel::checkInPatrol,
                onCreateYouthTask = viewModel::createYouthTask,
                onUpdateYouthTaskProgress = viewModel::updateYouthTaskProgress,
                onDeleteYouthTask = viewModel::deleteYouthTask,
                onAddYouthGalleryItem = viewModel::addYouthGalleryItem,
                onDeleteYouthGalleryItem = viewModel::deleteYouthGalleryItem,
                onCreateYouthInventoryItem = viewModel::createYouthInventoryItem,
                onToggleBorrowInventory = viewModel::toggleBorrowInventory,
                onCreateYouthPoll = viewModel::createYouthPoll,
                onCastPollVote = viewModel::castPollVote,
                onTogglePollActive = viewModel::togglePollActive,
              )

              3 -> VerificationAndProfileScreen(
                profile = snapshot.myProfile,
                isAdmin = snapshot.isAdmin,
                isSubmitting = isSubmitting,
                themeMode = themeMode,
                onSelectThemeMode = onSelectThemeMode,
                onSubmitVerification = viewModel::submitVerification,
                onUpdateVerifiedProfile = viewModel::updateVerifiedProfile,
                onSignOut = onSignOut,
                onBack = null,
              )

              else -> AdminDashboardScreen(
                snapshot = snapshot,
                onSelectViewMode = viewModel::setAdminViewMode,
                onPreviewHome = { onSelectTab(0) },
                onReviewResident = viewModel::reviewVerification,
                onAssignLeadershipRole = viewModel::assignLeadershipOrAdminRole,
                onRevokeAdminAccess = viewModel::revokeAdminAccess,
                onReviewLetter = viewModel::reviewLetterRequest,
                onCreateEvent = viewModel::createEvent,
                onUpdateEvent = viewModel::updateEvent,
                onDeleteEvent = viewModel::deleteEvent,
                onCreateMeeting = viewModel::createMeetingMinute,
                onUpdateMeeting = viewModel::updateMeetingMinute,
                onDeleteMeeting = viewModel::deleteMeetingMinute,
                onSendBroadcast = viewModel::sendBroadcast,
                onUpdateBroadcast = viewModel::updateBroadcast,
                onDeleteBroadcast = viewModel::deleteBroadcast,
                onUpdateReport = viewModel::updateReportStatus,
                onCreatePatrol = viewModel::createPatrolSchedule,
                onUpdatePatrol = viewModel::updatePatrolSchedule,
                onDeletePatrol = viewModel::deletePatrolSchedule,
                onDeleteYouthTask = viewModel::deleteYouthTask,
                onDeleteYouthGalleryItem = viewModel::deleteYouthGalleryItem,
                onDeleteYouthInventoryItem = viewModel::deleteYouthInventoryItem,
                onTogglePollActive = viewModel::togglePollActive,
                onDeleteYouthPoll = viewModel::deleteYouthPoll,
                onSaveGlobalSettings = viewModel::saveCommunityGlobalSettings,
                onSeedStarterData = viewModel::seedStarterData,
              )
            }
          }
        }
      }
    }
  }
}
