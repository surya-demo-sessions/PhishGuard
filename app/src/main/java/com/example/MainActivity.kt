package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CloudScanRepository
import com.example.model.ScanSourceType
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AwarenessScreen
import com.example.ui.screens.BashScriptScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.IncidentReportScreen
import com.example.ui.screens.LiveQrCameraScreen
import com.example.ui.screens.MessageAnalyzerScreen
import com.example.ui.screens.NetworkInspectorScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.screens.ScanResultScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.CyberNavyBg
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueDark
import com.example.ui.theme.PhishGuardTheme
import com.example.viewmodel.MainTab
import com.example.viewmodel.PhishGuardViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      PhishGuardTheme {
        AppNavigation()
      }
    }
  }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

@Composable
private fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
  val currentUser by
    remember(auth) { auth.authStateFlow() }.collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = {})
  } else {
    key(user.uid) {
      val context = LocalContext.current
      val scope = rememberCoroutineScope()
      val credentialManager = remember(context) { CredentialManager.create(context) }
      val viewModel: PhishGuardViewModel =
        viewModel(
          key = user.uid,
          factory =
            viewModelFactory {
              initializer {
                val app =
                  checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                  }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PhishGuardViewModel(
                  appContext = app.applicationContext,
                  currentUserId = user.uid,
                  cloudRepository = CloudScanRepository(db = db, auth = auth),
                )
              }
            },
        )
      PhishGuardApp(
        viewModel = viewModel,
        userDisplayName = user.displayName,
        userEmail = user.email,
        onSignOut = { signOutUser(credentialManager = credentialManager, scope = scope) },
      )
    }
  }
}

private data class NavDestination(
  val tab: MainTab,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val NAV_DESTINATIONS =
  listOf(
    NavDestination(
      tab = MainTab.SCAN,
      labelRes = R.string.nav_scan,
      selectedIcon = Icons.Filled.Shield,
      unselectedIcon = Icons.Outlined.Shield,
      testTag = "nav_scan",
    ),
    NavDestination(
      tab = MainTab.MESSAGES,
      labelRes = R.string.nav_messages,
      selectedIcon = Icons.Filled.MarkEmailRead,
      unselectedIcon = Icons.Outlined.MarkEmailRead,
      testTag = "nav_messages",
    ),
    NavDestination(
      tab = MainTab.QR,
      labelRes = R.string.nav_qr,
      selectedIcon = Icons.Filled.QrCodeScanner,
      unselectedIcon = Icons.Outlined.QrCodeScanner,
      testTag = "nav_qr",
    ),
    NavDestination(
      tab = MainTab.HISTORY,
      labelRes = R.string.nav_history,
      selectedIcon = Icons.Filled.History,
      unselectedIcon = Icons.Outlined.History,
      testTag = "nav_history",
    ),
    NavDestination(
      tab = MainTab.LEARN,
      labelRes = R.string.nav_learn,
      selectedIcon = Icons.Filled.School,
      unselectedIcon = Icons.Outlined.School,
      testTag = "nav_learn",
    ),
  )

@Composable
fun PhishGuardApp(
  viewModel: PhishGuardViewModel,
  userDisplayName: String?,
  userEmail: String?,
  onSignOut: () -> Unit,
) {
  val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
  val urlInput by viewModel.urlInput.collectAsStateWithLifecycle()
  val activeUrlResult by viewModel.activeUrlResult.collectAsStateWithLifecycle()
  val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
  val showLiveCamera by viewModel.showLiveCamera.collectAsStateWithLifecycle()
  val showIncidentReport by viewModel.showIncidentReport.collectAsStateWithLifecycle()
  val showNetworkInspector by viewModel.showNetworkInspector.collectAsStateWithLifecycle()
  val showBashStudio by viewModel.showBashStudio.collectAsStateWithLifecycle()
  val bashPrefillUrl by viewModel.bashPrefillUrl.collectAsStateWithLifecycle()
  val networkUrlInput by viewModel.networkUrlInput.collectAsStateWithLifecycle()
  val networkResult by viewModel.networkResult.collectAsStateWithLifecycle()
  val curlResult by viewModel.curlResult.collectAsStateWithLifecycle()
  val isAnalyzingNetwork by viewModel.isAnalyzingNetwork.collectAsStateWithLifecycle()
  val isFetchingSource by viewModel.isFetchingSource.collectAsStateWithLifecycle()
  val networkError by viewModel.networkError.collectAsStateWithLifecycle()
  val incidentPrefillUrl by viewModel.incidentPrefillUrl.collectAsStateWithLifecycle()
  val incidentPrefillMessage by viewModel.incidentPrefillMessage.collectAsStateWithLifecycle()
  val incidentReport by viewModel.incidentReport.collectAsStateWithLifecycle()
  val messageInput by viewModel.messageInput.collectAsStateWithLifecycle()
  val messageResult by viewModel.messageResult.collectAsStateWithLifecycle()
  val qrState by viewModel.qrState.collectAsStateWithLifecycle()
  val allScans by viewModel.allScans.collectAsStateWithLifecycle()
  val filteredScans by viewModel.filteredScans.collectAsStateWithLifecycle()
  val analytics by viewModel.analytics.collectAsStateWithLifecycle()
  val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(statusMessage) {
    val msg = statusMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearStatusMessage()
  }

  if (showLiveCamera) {
    LiveQrCameraScreen(
      onQrDecoded = { payload -> viewModel.onLiveQrDecoded(payload) },
      onClose = { viewModel.closeLiveCamera() },
    )
    return
  }

  val showBottomOrRailNav =
    activeUrlResult == null &&
      !showSettings &&
      !showIncidentReport &&
      !showNetworkInspector &&
      !showBashStudio

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(CyberNavyBg)) {
    val useNavRail = maxWidth >= 600.dp

    if (useNavRail) {
      Row(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        if (showBottomOrRailNav) {
          NavigationRail(
            containerColor = CyberSurface,
            modifier = Modifier.fillMaxHeight(),
          ) {
            NAV_DESTINATIONS.forEach { dest ->
              val selected = currentTab == dest.tab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(dest.tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(dest.labelRes),
                  )
                },
                label = { Text(stringResource(dest.labelRes)) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = ElectricBlue,
                    selectedTextColor = ElectricBlue,
                    indicatorColor = ElectricBlueDark,
                    unselectedIconColor = CyberTextSecondary,
                    unselectedTextColor = CyberTextSecondary,
                  ),
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }
        Scaffold(
          containerColor = Color.Transparent,
          snackbarHost = { SnackbarHost(snackbarHostState) },
          modifier = Modifier.weight(1f).fillMaxHeight(),
        ) { innerPadding ->
          Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
          ) {
            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
              PhishGuardContent(
                currentTab = currentTab,
                showSettings = showSettings,
                showIncidentReport = showIncidentReport,
                showNetworkInspector = showNetworkInspector,
                showBashStudio = showBashStudio,
                bashPrefillUrl = bashPrefillUrl,
                networkUrlInput = networkUrlInput,
                networkResult = networkResult,
                curlResult = curlResult,
                isAnalyzingNetwork = isAnalyzingNetwork,
                isFetchingSource = isFetchingSource,
                networkError = networkError,
                incidentPrefillUrl = incidentPrefillUrl,
                incidentPrefillMessage = incidentPrefillMessage,
                incidentReport = incidentReport,
                activeUrlResult = activeUrlResult,
                urlInput = urlInput,
                messageInput = messageInput,
                messageResult = messageResult,
                qrState = qrState,
                allScans = allScans,
                filteredScans = filteredScans,
                analytics = analytics,
                historyFilter = historyFilter,
                settings = settings,
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                onSignOut = onSignOut,
                viewModel = viewModel,
              )
            }
          }
        }
      }
    } else {
      Scaffold(
        containerColor = CyberNavyBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
          if (showBottomOrRailNav) {
            NavigationBar(
              containerColor = CyberSurface,
              contentColor = CyberTextPrimary,
              modifier = Modifier.navigationBarsPadding(),
            ) {
              NAV_DESTINATIONS.forEach { dest ->
                val selected = currentTab == dest.tab
                NavigationBarItem(
                  selected = selected,
                  onClick = { viewModel.selectTab(dest.tab) },
                  icon = {
                    Icon(
                      imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = stringResource(dest.labelRes),
                    )
                  },
                  label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                  colors =
                    NavigationBarItemDefaults.colors(
                      selectedIconColor = ElectricBlue,
                      selectedTextColor = ElectricBlue,
                      indicatorColor = ElectricBlueDark,
                      unselectedIconColor = CyberTextSecondary,
                      unselectedTextColor = CyberTextSecondary,
                    ),
                  modifier = Modifier.testTag(dest.testTag),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          PhishGuardContent(
            currentTab = currentTab,
            showSettings = showSettings,
            showIncidentReport = showIncidentReport,
            showNetworkInspector = showNetworkInspector,
            showBashStudio = showBashStudio,
            bashPrefillUrl = bashPrefillUrl,
            networkUrlInput = networkUrlInput,
            networkResult = networkResult,
            curlResult = curlResult,
            isAnalyzingNetwork = isAnalyzingNetwork,
            isFetchingSource = isFetchingSource,
            networkError = networkError,
            incidentPrefillUrl = incidentPrefillUrl,
            incidentPrefillMessage = incidentPrefillMessage,
            incidentReport = incidentReport,
            activeUrlResult = activeUrlResult,
            urlInput = urlInput,
            messageInput = messageInput,
            messageResult = messageResult,
            qrState = qrState,
            allScans = allScans,
            filteredScans = filteredScans,
            analytics = analytics,
            historyFilter = historyFilter,
            settings = settings,
            userDisplayName = userDisplayName,
            userEmail = userEmail,
            onSignOut = onSignOut,
            viewModel = viewModel,
          )
        }
      }
    }
  }
}

@Composable
private fun PhishGuardContent(
  currentTab: MainTab,
  showSettings: Boolean,
  showIncidentReport: Boolean,
  showNetworkInspector: Boolean,
  showBashStudio: Boolean,
  bashPrefillUrl: String,
  networkUrlInput: String,
  networkResult: com.example.model.NetworkAnalysisResult?,
  curlResult: com.example.model.CurlFetchResult?,
  isAnalyzingNetwork: Boolean,
  isFetchingSource: Boolean,
  networkError: String?,
  incidentPrefillUrl: String,
  incidentPrefillMessage: String,
  incidentReport: com.example.model.IncidentReportData?,
  activeUrlResult: com.example.model.UrlScanResult?,
  urlInput: String,
  messageInput: String,
  messageResult: com.example.model.MessageAnalysisResult?,
  qrState: com.example.viewmodel.QrUiState,
  allScans: List<com.example.data.ScanRecordEntity>,
  filteredScans: List<com.example.data.ScanRecordEntity>,
  analytics: com.example.model.AnalyticsSummary,
  historyFilter: com.example.viewmodel.HistoryFilterState,
  settings: com.example.data.PhishGuardSettings,
  userDisplayName: String?,
  userEmail: String?,
  onSignOut: () -> Unit,
  viewModel: PhishGuardViewModel,
) {
  val routeKey =
    when {
      showSettings -> "settings"
      showBashStudio -> "bash_studio"
      showNetworkInspector -> "network_inspector"
      showIncidentReport -> "incident_${incidentReport?.referenceId ?: "form"}"
      activeUrlResult != null -> "result_${activeUrlResult.scannedAtMillis}"
      else -> currentTab.name
    }

  AnimatedContent(
    targetState = routeKey,
    transitionSpec = { fadeIn() togetherWith fadeOut() },
    label = "screen_transition",
  ) { key ->
    when {
      key == "settings" ->
        SettingsScreen(
          settings = settings,
          userDisplayName = userDisplayName,
          userEmail = userEmail,
          onSignOut = onSignOut,
          onBack = { viewModel.closeSettings() },
          onToggleExternalConsent = { viewModel.setExternalLookupConsent(it) },
          onToggleMlComparison = { viewModel.setShowMlComparison(it) },
          onToggleBeginnerTips = { viewModel.setShowBeginnerTips(it) },
          onToggleHighRiskBanner = { viewModel.setShowHighRiskBanner(it) },
        )
      key == "bash_studio" ->
        BashScriptScreen(
          initialUrl = bashPrefillUrl,
          onBack = { viewModel.closeBashStudio() },
          onNotify = { viewModel.emitMessage(it) },
        )
      key == "network_inspector" ->
        NetworkInspectorScreen(
          urlInput = networkUrlInput,
          networkResult = networkResult,
          curlResult = curlResult,
          isAnalyzingNetwork = isAnalyzingNetwork,
          isFetchingSource = isFetchingSource,
          errorMessage = networkError,
          onUrlChange = { viewModel.updateNetworkUrlInput(it) },
          onRunNetworkAnalysis = { viewModel.runNetworkAnalysis(it) },
          onRunCurlFetch = { viewModel.runCurlFetch(it) },
          onBack = { viewModel.closeNetworkInspector() },
          onNotify = { viewModel.emitMessage(it) },
        )
      key.startsWith("incident_") ->
        IncidentReportScreen(
          prefillUrl = incidentPrefillUrl,
          prefillMessage = incidentPrefillMessage,
          generatedReport = incidentReport,
          onGenerateReport = { viewModel.generateIncidentReport(it) },
          onEditReport = { viewModel.editIncidentReport() },
          onBack = { viewModel.closeIncidentReport() },
          onNotify = { viewModel.emitMessage(it) },
        )
      key.startsWith("result_") && activeUrlResult != null ->
        ScanResultScreen(
          result = activeUrlResult,
          showMlComparison = settings.showMlComparison,
          showHighRiskBanner = settings.showHighRiskBanner,
          onBack = { viewModel.closeResultDetail() },
          onReportIncident = { url -> viewModel.openIncidentReport(prefillUrl = url) },
          onInspectNetwork = { url -> viewModel.openNetworkInspector(prefillUrl = url) },
          onNotify = { viewModel.emitMessage(it) },
        )
      currentTab == MainTab.SCAN ->
        ScanScreen(
          urlInput = urlInput,
          analytics = analytics,
          showBeginnerTips = settings.showBeginnerTips,
          onUrlChange = { viewModel.updateUrlInput(it) },
          onScanClick = { viewModel.scanUrl(it, ScanSourceType.URL) },
          onOpenMessages = { viewModel.selectTab(MainTab.MESSAGES) },
          onOpenQr = { viewModel.selectTab(MainTab.QR) },
          onOpenIncidentReport = { viewModel.openIncidentReport(prefillUrl = urlInput) },
          onOpenNetworkInspector = { viewModel.openNetworkInspector(prefillUrl = urlInput) },
          onOpenBashStudio = { viewModel.openBashStudio(prefillUrl = urlInput) },
          onOpenSettings = { viewModel.openSettings() },
        )
      currentTab == MainTab.MESSAGES ->
        MessageAnalyzerScreen(
          messageInput = messageInput,
          result = messageResult,
          onMessageChange = { viewModel.updateMessageInput(it) },
          onAnalyze = { viewModel.analyzeMessage(it) },
          onClear = { viewModel.clearMessage() },
          onInspectUrl = { viewModel.scanUrl(it, ScanSourceType.MESSAGE) },
        )
      currentTab == MainTab.QR ->
        QrScannerScreen(
          qrState = qrState,
          onOpenLiveCamera = { viewModel.openLiveCamera() },
          onPickImage = { viewModel.decodeQrImage(it) },
          onInspectDemoQr = { viewModel.inspectDemoQr(it) },
          onScanExtractedUrl = { viewModel.scanUrl(it, ScanSourceType.QR) },
          onReset = { viewModel.resetQrState() },
        )
      currentTab == MainTab.HISTORY ->
        HistoryScreen(
          allScans = allScans,
          filteredScans = filteredScans,
          analytics = analytics,
          filter = historyFilter,
          onQueryChange = { viewModel.updateHistoryQuery(it) },
          onLevelFilterChange = { viewModel.updateHistoryLevel(it) },
          onOpenRecord = { viewModel.openHistoryRecord(it) },
          onDeleteRecord = { viewModel.deleteScan(it) },
          onClearAll = { viewModel.clearAllHistory() },
        )
      else ->
        AwarenessScreen(
          onOpenSettings = { viewModel.openSettings() },
        )
    }
  }
}
