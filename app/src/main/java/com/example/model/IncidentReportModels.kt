package com.example.model

enum class IncidentEntryChannel(val label: String) {
  SMS("SMS / Text"),
  EMAIL("Email"),
  SOCIAL_MEDIA("Social / Chat"),
  QR_CODE("QR Code"),
  SEARCH_AD("Search / Ad"),
  WEBSITE_POPUP("Pop-up / Redirect"),
}

enum class UserInteractionLevel(val label: String, val riskWeight: Int) {
  OPENED_LINK("Opened link only", 10),
  ENTERED_CREDENTIALS("Entered password", 35),
  SHARED_OTP_PIN("Shared OTP / PIN", 45),
  MADE_PAYMENT("Made a payment", 50),
  DOWNLOADED_FILE("Installed / opened file", 45),
}

enum class ExposedDataType(val label: String) {
  PASSWORD("Password / Login"),
  OTP_PIN("OTP / PIN / CVV"),
  BANK_CARD("Bank / Card Info"),
  PERSONAL_ID("Personal ID / Address"),
  EMAIL_ACCESS("Email Account"),
  DEVICE_ACCESS("Possible Malware"),
}

data class IncidentReportInput(
  val victimName: String = "",
  val contactInfo: String = "",
  val incidentDateText: String = "",
  val suspiciousUrl: String = "",
  val senderOrSource: String = "",
  val originalMessage: String = "",
  val channel: IncidentEntryChannel = IncidentEntryChannel.SMS,
  val interaction: UserInteractionLevel = UserInteractionLevel.OPENED_LINK,
  val exposedData: Set<ExposedDataType> = emptySet(),
  val financialLossText: String = "",
  val userNotes: String = "",
)

data class IncidentTimelineStep(
  val stepNumber: Int,
  val phase: String,
  val title: String,
  val detail: String,
  val severity: IndicatorSeverity,
)

data class IncidentReportData(
  val referenceId: String,
  val generatedAtMillis: Long,
  val input: IncidentReportInput,
  val urlAnalysis: UrlScanResult,
  val messageAnalysis: MessageAnalysisResult?,
  val overallSeverity: RiskLevel,
  val executiveSummary: String,
  val howItHappenedSteps: List<IncidentTimelineStep>,
  val exposureAssessment: String,
  val immediateActionChecklist: List<String>,
  val preventionRecommendations: List<String>,
  val forensicDisclaimer: String,
)
