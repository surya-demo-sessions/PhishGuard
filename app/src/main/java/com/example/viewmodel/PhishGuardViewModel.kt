package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CloudScanRepository
import com.example.data.PhishGuardSettings
import com.example.data.ScanRecordEntity
import com.example.data.SettingsStore
import com.example.data.toSourceType
import com.example.engine.IncidentReportBuilder
import com.example.engine.MessageAnalyzer
import com.example.engine.NetworkAndCurlEngine
import com.example.engine.PhishingDetector
import com.example.engine.QrCodeHelper
import com.example.engine.QrDecodeResult
import com.example.model.AnalyticsSummary
import com.example.model.CurlFetchResult
import com.example.model.IncidentReportData
import com.example.model.IncidentReportInput
import com.example.model.MessageAnalysisResult
import com.example.model.NetworkAnalysisResult
import com.example.model.RiskLevel
import com.example.model.ScanSourceType
import com.example.model.UrlScanResult
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab {
  SCAN,
  MESSAGES,
  QR,
  HISTORY,
  LEARN,
}

sealed interface QrUiState {
  data object Idle : QrUiState

  data object Decoding : QrUiState

  data class Decoded(val payload: String, val previewBitmap: Bitmap?) : QrUiState

  data class Error(val message: String) : QrUiState
}

data class HistoryFilterState(val query: String = "", val level: RiskLevel? = null)

class PhishGuardViewModel(
  private val appContext: Context,
  private val currentUserId: String,
  private val cloudRepository: CloudScanRepository,
) : ViewModel() {
  private val settingsStore = SettingsStore(appContext)
  private val docIdMap = MutableStateFlow<Map<Long, String>>(emptyMap())

  val settings: StateFlow<PhishGuardSettings> = settingsStore.settings

  private val _currentTab = MutableStateFlow(MainTab.SCAN)
  val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

  private val _urlInput = MutableStateFlow("")
  val urlInput: StateFlow<String> = _urlInput.asStateFlow()

  private val _activeUrlResult = MutableStateFlow<UrlScanResult?>(null)
  val activeUrlResult: StateFlow<UrlScanResult?> = _activeUrlResult.asStateFlow()

  private val _showSettings = MutableStateFlow(false)
  val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

  private val _showLiveCamera = MutableStateFlow(false)
  val showLiveCamera: StateFlow<Boolean> = _showLiveCamera.asStateFlow()

  private val _showIncidentReport = MutableStateFlow(false)
  val showIncidentReport: StateFlow<Boolean> = _showIncidentReport.asStateFlow()

  private val _showNetworkInspector = MutableStateFlow(false)
  val showNetworkInspector: StateFlow<Boolean> = _showNetworkInspector.asStateFlow()

  private val _showBashStudio = MutableStateFlow(false)
  val showBashStudio: StateFlow<Boolean> = _showBashStudio.asStateFlow()

  private val _bashPrefillUrl = MutableStateFlow("")
  val bashPrefillUrl: StateFlow<String> = _bashPrefillUrl.asStateFlow()

  private val _networkUrlInput = MutableStateFlow("")
  val networkUrlInput: StateFlow<String> = _networkUrlInput.asStateFlow()

  private val _networkResult = MutableStateFlow<NetworkAnalysisResult?>(null)
  val networkResult: StateFlow<NetworkAnalysisResult?> = _networkResult.asStateFlow()

  private val _curlResult = MutableStateFlow<CurlFetchResult?>(null)
  val curlResult: StateFlow<CurlFetchResult?> = _curlResult.asStateFlow()

  private val _isAnalyzingNetwork = MutableStateFlow(false)
  val isAnalyzingNetwork: StateFlow<Boolean> = _isAnalyzingNetwork.asStateFlow()

  private val _isFetchingSource = MutableStateFlow(false)
  val isFetchingSource: StateFlow<Boolean> = _isFetchingSource.asStateFlow()

  private val _networkError = MutableStateFlow<String?>(null)
  val networkError: StateFlow<String?> = _networkError.asStateFlow()

  private val _incidentPrefillUrl = MutableStateFlow("")
  val incidentPrefillUrl: StateFlow<String> = _incidentPrefillUrl.asStateFlow()

  private val _incidentPrefillMessage = MutableStateFlow("")
  val incidentPrefillMessage: StateFlow<String> = _incidentPrefillMessage.asStateFlow()

  private val _incidentReport = MutableStateFlow<IncidentReportData?>(null)
  val incidentReport: StateFlow<IncidentReportData?> = _incidentReport.asStateFlow()

  private val _messageInput = MutableStateFlow("")
  val messageInput: StateFlow<String> = _messageInput.asStateFlow()

  private val _messageResult = MutableStateFlow<MessageAnalysisResult?>(null)
  val messageResult: StateFlow<MessageAnalysisResult?> = _messageResult.asStateFlow()

  private val _qrState = MutableStateFlow<QrUiState>(QrUiState.Idle)
  val qrState: StateFlow<QrUiState> = _qrState.asStateFlow()

  private val _historyFilter = MutableStateFlow(HistoryFilterState())
  val historyFilter: StateFlow<HistoryFilterState> = _historyFilter.asStateFlow()

  private val _statusMessage = MutableStateFlow<String?>(null)
  val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

  val allScans: StateFlow<List<ScanRecordEntity>> =
    cloudRepository
      .observeScans(currentUserId)
      .map { records ->
        val entities = records.map { record -> record.toEntity() }
        docIdMap.value =
          records.mapIndexed { index, record -> entities[index].id to record.id }.toMap()
        entities
      }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing scan history", rootError)
        _statusMessage.value = rootError.message ?: "Unable to sync scan history."
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val analytics: StateFlow<AnalyticsSummary> =
    allScans
      .map { list ->
        if (list.isEmpty()) {
          AnalyticsSummary()
        } else {
          AnalyticsSummary(
            totalScans = list.size,
            lowCount = list.count { it.riskLevel == RiskLevel.LOW.name },
            mediumCount = list.count { it.riskLevel == RiskLevel.MEDIUM.name },
            highCount = list.count { it.riskLevel == RiskLevel.HIGH.name },
            avgRiskScore = list.map { it.riskScore }.average().toInt(),
          )
        }
      }
      .stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        AnalyticsSummary(),
      )

  val filteredScans: StateFlow<List<ScanRecordEntity>> =
    combine(allScans, _historyFilter) { scans, filter ->
        val q = filter.query.trim().lowercase()
        scans.filter { record ->
          val levelOk = filter.level == null || record.riskLevel == filter.level.name
          val queryOk =
            q.isEmpty() ||
              record.normalizedUrl.lowercase().contains(q) ||
              record.host.lowercase().contains(q) ||
              record.summaryLine.lowercase().contains(q)
          levelOk && queryOk
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  fun selectTab(tab: MainTab) {
    _showSettings.value = false
    _showLiveCamera.value = false
    _showIncidentReport.value = false
    _showNetworkInspector.value = false
    _showBashStudio.value = false
    _currentTab.value = tab
  }

  fun openSettings() {
    _showLiveCamera.value = false
    _showIncidentReport.value = false
    _showNetworkInspector.value = false
    _showBashStudio.value = false
    _showSettings.value = true
  }

  fun closeSettings() {
    _showSettings.value = false
  }

  fun openBashStudio(prefillUrl: String = "") {
    _showLiveCamera.value = false
    _showSettings.value = false
    _showIncidentReport.value = false
    _showNetworkInspector.value = false
    _bashPrefillUrl.value =
      prefillUrl.trim().ifBlank { _networkUrlInput.value.trim().ifBlank { _urlInput.value.trim() } }
    _showBashStudio.value = true
  }

  fun closeBashStudio() {
    _showBashStudio.value = false
  }

  fun openNetworkInspector(prefillUrl: String = "") {
    _showLiveCamera.value = false
    _showSettings.value = false
    _showIncidentReport.value = false
    _showBashStudio.value = false
    if (prefillUrl.isNotBlank()) {
      _networkUrlInput.value = prefillUrl.trim()
    } else if (_networkUrlInput.value.isBlank() && _urlInput.value.isNotBlank()) {
      _networkUrlInput.value = _urlInput.value.trim()
    }
    _networkError.value = null
    _showNetworkInspector.value = true
  }

  fun closeNetworkInspector() {
    _showNetworkInspector.value = false
  }

  fun updateNetworkUrlInput(value: String) {
    _networkUrlInput.value = value
  }

  fun runNetworkAnalysis(rawUrl: String = _networkUrlInput.value) {
    val cleaned = rawUrl.trim()
    _networkUrlInput.value = cleaned
    _networkError.value = null
    _isAnalyzingNetwork.value = true
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) { NetworkAndCurlEngine.analyzeNetwork(appContext, cleaned) }
      _isAnalyzingNetwork.value = false
      result
        .onSuccess { _networkResult.value = it }
        .onFailure { _networkError.value = it.localizedMessage ?: "Network analysis failed." }
    }
  }

  fun runCurlFetch(rawUrl: String = _networkUrlInput.value) {
    val cleaned = rawUrl.trim()
    _networkUrlInput.value = cleaned
    _networkError.value = null
    _isFetchingSource.value = true
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) { NetworkAndCurlEngine.fetchSourceWithCurl(cleaned) }
      _isFetchingSource.value = false
      result
        .onSuccess { _curlResult.value = it }
        .onFailure { _networkError.value = it.localizedMessage ?: "Source download failed." }
    }
  }

  fun openIncidentReport(prefillUrl: String = "", prefillMessage: String = "") {
    _showLiveCamera.value = false
    _showSettings.value = false
    _showNetworkInspector.value = false
    _showBashStudio.value = false
    _incidentPrefillUrl.value = prefillUrl
    _incidentPrefillMessage.value = prefillMessage
    _incidentReport.value = null
    _showIncidentReport.value = true
  }

  fun closeIncidentReport() {
    _showIncidentReport.value = false
  }

  fun generateIncidentReport(input: IncidentReportInput) {
    _incidentReport.value =
      IncidentReportBuilder.build(input, settings.value.externalLookupConsent)
  }

  fun editIncidentReport() {
    _incidentReport.value = null
  }

  fun openLiveCamera() {
    _showLiveCamera.value = true
  }

  fun closeLiveCamera() {
    _showLiveCamera.value = false
  }

  fun onLiveQrDecoded(payload: String) {
    _showLiveCamera.value = false
    _currentTab.value = MainTab.QR
    viewModelScope.launch {
      val bitmap = withContext(Dispatchers.Default) { QrCodeHelper.generateDemoQrBitmap(payload, 360) }
      _qrState.value = QrUiState.Decoded(payload = payload, previewBitmap = bitmap)
    }
    _statusMessage.value = "QR code detected — review before opening."
  }

  fun updateUrlInput(value: String) {
    _urlInput.value = value
  }

  fun scanUrl(
    rawUrl: String = _urlInput.value,
    sourceType: ScanSourceType = ScanSourceType.URL,
    switchToScan: Boolean = true,
  ) {
    val cleaned = rawUrl.trim()
    _urlInput.value = cleaned
    val consent = settings.value.externalLookupConsent
    val result = PhishingDetector.analyzeUrl(cleaned, sourceType, consent)
    _activeUrlResult.value = result
    if (switchToScan) {
      _showSettings.value = false
      _currentTab.value = MainTab.SCAN
    }
    if (cleaned.isNotEmpty()) {
      viewModelScope.launch {
        cloudRepository
          .saveUrlScan(currentUserId, result)
          .onSuccess { docId ->
            val stableId = (docId.hashCode().toLong() and 0x7FFFFFFFL).let { if (it == 0L) 1L else it }
            docIdMap.update { it + (stableId to docId) }
            _activeUrlResult.update { current ->
              if (current?.scannedAtMillis == result.scannedAtMillis) current.copy(id = stableId)
              else current
            }
          }
          .onFailure { error ->
            _statusMessage.value = error.localizedMessage ?: "Scan analyzed locally, cloud save failed."
          }
      }
    }
  }

  fun openHistoryRecord(record: ScanRecordEntity) {
    val reevaluated =
      PhishingDetector.analyzeUrl(
          rawInput = record.originalInput,
          sourceType = record.toSourceType(),
          externalLookupConsent = settings.value.externalLookupConsent,
        )
        .copy(id = record.id, scannedAtMillis = record.scannedAtMillis)
    _activeUrlResult.value = reevaluated
  }

  fun closeResultDetail() {
    _activeUrlResult.value = null
  }

  fun updateMessageInput(value: String) {
    _messageInput.value = value
  }

  fun analyzeMessage(rawText: String = _messageInput.value) {
    _messageInput.value = rawText
    if (rawText.trim().isEmpty()) {
      _statusMessage.value = "Paste an SMS, email, or chat message to analyze."
      return
    }
    _messageResult.value = MessageAnalyzer.analyze(rawText)
  }

  fun clearMessage() {
    _messageInput.value = ""
    _messageResult.value = null
  }

  fun decodeQrImage(uri: Uri) {
    _qrState.value = QrUiState.Decoding
    viewModelScope.launch {
      val decodeResult = withContext(Dispatchers.IO) { QrCodeHelper.decodeFromUri(appContext, uri) }
      _qrState.value =
        when (decodeResult) {
          is QrDecodeResult.Success ->
            QrUiState.Decoded(payload = decodeResult.payload, previewBitmap = decodeResult.previewBitmap)
          is QrDecodeResult.Error -> QrUiState.Error(decodeResult.message)
        }
    }
  }

  fun inspectDemoQr(url: String) {
    viewModelScope.launch {
      val bitmap = withContext(Dispatchers.Default) { QrCodeHelper.generateDemoQrBitmap(url, 360) }
      _qrState.value = QrUiState.Decoded(payload = url, previewBitmap = bitmap)
    }
  }

  fun resetQrState() {
    _qrState.value = QrUiState.Idle
  }

  fun updateHistoryQuery(query: String) {
    _historyFilter.update { it.copy(query = query) }
  }

  fun updateHistoryLevel(level: RiskLevel?) {
    _historyFilter.update { it.copy(level = level) }
  }

  fun deleteScan(id: Long) {
    val docId = docIdMap.value[id] ?: return
    viewModelScope.launch {
      cloudRepository
        .deleteScan(currentUserId, docId)
        .onSuccess { _statusMessage.value = "Scan removed from history." }
        .onFailure { error ->
          _statusMessage.value = error.localizedMessage ?: "Failed to remove scan."
        }
    }
  }

  fun clearAllHistory() {
    viewModelScope.launch {
      cloudRepository
        .clearAllScans(currentUserId)
        .onSuccess { _statusMessage.value = "Scan history cleared." }
        .onFailure { error ->
          _statusMessage.value = error.localizedMessage ?: "Failed to clear scan history."
        }
    }
  }

  fun setExternalLookupConsent(enabled: Boolean) = settingsStore.setExternalLookupConsent(enabled)

  fun setShowMlComparison(enabled: Boolean) = settingsStore.setShowMlComparison(enabled)

  fun setShowBeginnerTips(enabled: Boolean) = settingsStore.setShowBeginnerTips(enabled)

  fun setShowHighRiskBanner(enabled: Boolean) = settingsStore.setShowHighRiskBanner(enabled)

  fun emitMessage(message: String) {
    _statusMessage.value = message
  }

  fun clearStatusMessage() {
    _statusMessage.value = null
  }

  private companion object {
    const val TAG = "PhishGuardVM"
  }
}
