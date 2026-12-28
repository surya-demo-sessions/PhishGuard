package com.example.engine

import com.example.model.BrandFindingType
import com.example.model.ExposedDataType
import com.example.model.IncidentReportData
import com.example.model.IncidentReportInput
import com.example.model.IncidentTimelineStep
import com.example.model.IndicatorSeverity
import com.example.model.MessageAnalysisResult
import com.example.model.RiskLevel
import com.example.model.ScanSourceType
import com.example.model.UrlScanResult
import com.example.model.UserInteractionLevel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Reconstructs a clear, plain-English "How It Happened" phishing incident report offline
 * by combining user-reported events with PhishGuard's URL, Brand, ML, and Message engines.
 *
 * Never connects to, opens, or transmits the suspicious URL or victim notes off-device.
 */
object IncidentReportBuilder {
  fun build(
    input: IncidentReportInput,
    externalLookupConsent: Boolean = false,
  ): IncidentReportData {
    val now = System.currentTimeMillis()
    val urlText = input.suspiciousUrl.trim()
    val sourceType =
      if (input.channel == com.example.model.IncidentEntryChannel.QR_CODE) ScanSourceType.QR
      else ScanSourceType.URL

    val urlAnalysis = PhishingDetector.analyzeUrl(urlText, sourceType, externalLookupConsent)
    val messageAnalysis: MessageAnalysisResult? =
      if (input.originalMessage.trim().isNotEmpty()) MessageAnalyzer.analyze(input.originalMessage)
      else null

    val severityScore = computeIncidentSeverityScore(input, urlAnalysis, messageAnalysis)
    val overallSeverity = RiskLevel.fromScore(severityScore)

    val referenceId = generateReferenceId(now, urlText)
    val steps = buildTimelineSteps(input, urlAnalysis, messageAnalysis, referenceId)
    val executiveSummary = buildExecutiveSummary(input, urlAnalysis, messageAnalysis, overallSeverity)
    val exposureAssessment = buildExposureAssessment(input)
    val immediateActions = buildImmediateChecklist(input)
    val prevention = buildPreventionTips(input, urlAnalysis)

    return IncidentReportData(
      referenceId = referenceId,
      generatedAtMillis = now,
      input = input,
      urlAnalysis = urlAnalysis,
      messageAnalysis = messageAnalysis,
      overallSeverity = overallSeverity,
      executiveSummary = executiveSummary,
      howItHappenedSteps = steps,
      exposureAssessment = exposureAssessment,
      immediateActionChecklist = immediateActions,
      preventionRecommendations = prevention,
      forensicDisclaimer =
        "FORENSIC NOTE: This report reconstructs the probable phishing sequence strictly from user-provided details and offline URL/message structural analysis. It does not inspect live server logs, verify actual account breaches, or constitute a formal police or legal finding.",
    )
  }

  private fun computeIncidentSeverityScore(
    input: IncidentReportInput,
    urlAnalysis: UrlScanResult,
    messageAnalysis: MessageAnalysisResult?,
  ): Int {
    val interactionScore = input.interaction.riskWeight
    val urlComponent = (urlAnalysis.riskScore * 0.45f).toInt()
    val msgComponent = ((messageAnalysis?.riskScore ?: 0) * 0.15f).toInt()
    val dataBonus = (input.exposedData.size * 7).coerceAtMost(28)
    val lossBonus = if (input.financialLossText.trim().isNotEmpty()) 15 else 0
    return (interactionScore + urlComponent + msgComponent + dataBonus + lossBonus).coerceIn(0, 100)
  }

  private fun generateReferenceId(timestamp: Long, seed: String): String {
    val datePart = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(timestamp))
    val hashPart = (abs((seed + timestamp).hashCode()) % 9000) + 1000
    return "PG-INC-$datePart-$hashPart"
  }

  private fun buildExecutiveSummary(
    input: IncidentReportInput,
    url: UrlScanResult,
    msg: MessageAnalysisResult?,
    severity: RiskLevel,
  ): String {
    val targetLabel =
      when {
        url.parsedUrl.isMalformed && input.suspiciousUrl.isBlank() -> "an unspecified link"
        url.parsedUrl.isMalformed -> "\"${input.suspiciousUrl.trim().take(60)}\" (malformed/non-standard)"
        else -> "the domain \"${url.parsedUrl.registeredDomain}\""
      }

    val brandClause =
      when {
        url.brandFinding != null && url.brandFinding.findingType != BrandFindingType.OFFICIAL_MATCH ->
          " The link exhibits a ${url.brandFinding.findingType.label.lowercase()} resembling ${url.brandFinding.brandName} (official domain: ${url.brandFinding.officialDomain})."
        url.parsedUrl.isIpAddress ->
          " Instead of a registered organization name, the link pointed directly to a raw IP address (${url.parsedUrl.host})."
        else -> ""
      }

    val msgClause =
      if (msg != null && msg.findings.isNotEmpty()) {
        val topCues = msg.findings.take(2).joinToString(" and ") { it.category.lowercase() }
        " The accompanying message contained social-engineering cues including $topCues."
      } else {
        ""
      }

    val actionClause =
      when (input.interaction) {
        UserInteractionLevel.OPENED_LINK ->
          "The user reported opening the link without submitting credentials or authorizing payments, which limits immediate credential exposure — though caution and session monitoring remain recommended."
        UserInteractionLevel.ENTERED_CREDENTIALS ->
          "The user reported entering login credentials on the destination page, creating a strong risk of unauthorized account takeover until passwords are changed and active sessions are revoked."
        UserInteractionLevel.SHARED_OTP_PIN ->
          "The user reported sharing an OTP, PIN, or security code, which may allow attackers to authorize sign-ins or financial transactions immediately."
        UserInteractionLevel.MADE_PAYMENT ->
          "The user reported authorizing a payment or transfer${lossClause(input)}, making urgent bank or payment-provider escalation critical."
        UserInteractionLevel.DOWNLOADED_FILE ->
          "The user reported downloading or opening a file from the suspicious source, creating a risk of unwanted software or credential theft on the device."
      }

    val whenText = input.incidentDateText.trim().ifEmpty { "the reported date" }
    return "On $whenText, a ${severity.label.lowercase()} phishing incident was reported via ${input.channel.label} involving $targetLabel (URL risk score: ${url.riskScore}/100).$brandClause$msgClause $actionClause"
  }

  private fun lossClause(input: IncidentReportInput): String =
    if (input.financialLossText.trim().isNotEmpty()) " (reported amount: ${input.financialLossText.trim()})"
    else ""

  private fun buildTimelineSteps(
    input: IncidentReportInput,
    url: UrlScanResult,
    msg: MessageAnalysisResult?,
    referenceId: String,
  ): List<IncidentTimelineStep> {
    val steps = mutableListOf<IncidentTimelineStep>()
    val senderInfo =
      input.senderOrSource.trim().ifEmpty { "an unverified or spoofed sender" }

    // Step 1: Lure Delivery
    steps +=
      IncidentTimelineStep(
        stepNumber = 1,
        phase = "INITIAL CONTACT",
        title = "Suspicious lure arrived via ${input.channel.label}",
        detail =
          "The incident began when content from $senderInfo reached the user through ${input.channel.label}." +
            if (input.incidentDateText.isNotBlank()) " Reported time: ${input.incidentDateText.trim()}." else "",
        severity = IndicatorSeverity.INFO,
      )

    // Step 2: Social-Engineering Hook
    val hookDetail =
      if (msg != null && msg.findings.isNotEmpty()) {
        val cats = msg.findings.joinToString(", ") { it.category }
        "Analysis of the provided message scored ${msg.riskScore}/100 and flagged: $cats. These tactics commonly push victims to act quickly without verifying."
      } else if (input.channel == com.example.model.IncidentEntryChannel.QR_CODE) {
        "QR codes conceal their true URL until decoded, preventing the user from spotting suspicious wording before scanning."
      } else {
        "Attackers typically create urgency, fear of account lock, or tempting rewards so victims skip inspecting the real web address. (No original message text was supplied for detailed cue analysis.)"
      }
    steps +=
      IncidentTimelineStep(
        stepNumber = 2,
        phase = "DECEPTIVE HOOK",
        title = "Psychological pressure or hidden link masked the risk",
        detail = hookDetail,
        severity =
          if ((msg?.riskScore ?: 0) >= 60) IndicatorSeverity.HIGH
          else if ((msg?.riskScore ?: 0) >= 30) IndicatorSeverity.MEDIUM
          else IndicatorSeverity.LOW,
      )

    // Step 3: Landing URL & Spoofing Mechanics
    val topIndicators = url.indicators.take(3)
    val urlDetail =
      when {
        input.suspiciousUrl.trim().isEmpty() ->
          "No URL was provided. Add the exact suspicious link whenever available so future analysis can pinpoint spoofing tricks."
        topIndicators.isNotEmpty() -> {
          val bulletSummary = topIndicators.joinToString("; ") { "${it.title} (+${it.points} pts)" }
          "PhishGuard scored the link ${url.riskScore}/100 (${url.riskLevel.label}) vs. ML confidence ${url.mlPrediction.confidencePercent}%. Key anomalies: $bulletSummary."
        }
        else ->
          "The URL scored ${url.riskScore}/100 with few structural anomalies. Note that newly registered phishing pages or HTTPS links can still mimic legitimate portals."
      }
    steps +=
      IncidentTimelineStep(
        stepNumber = 3,
        phase = "LINK MECHANICS",
        title = "Suspicious destination inspected (${url.parsedUrl.host.ifBlank { "unparsed link" }})",
        detail = urlDetail,
        severity =
          when (url.riskLevel) {
            RiskLevel.HIGH -> IndicatorSeverity.CRITICAL
            RiskLevel.MEDIUM -> IndicatorSeverity.MEDIUM
            RiskLevel.LOW -> IndicatorSeverity.LOW
          },
      )

    // Step 4: User Interaction / Capture Stage
    val interactionDetail =
      when (input.interaction) {
        UserInteractionLevel.OPENED_LINK ->
          "The user opened the link but did not report submitting credentials, OTPs, files, or payments. Simple page visits rarely compromise modern updated browsers alone, but attackers may still record your IP or click confirmation."
        UserInteractionLevel.ENTERED_CREDENTIALS ->
          "Submitting a username and password on a cloned login page transmits those credentials straight to the attacker's server, often followed by redirecting the victim to the real site to hide the theft."
        UserInteractionLevel.SHARED_OTP_PIN ->
          "Providing a one-time password (OTP), PIN, or CVV lets an attacker bypass two-factor verification during a real login or payment session initiated in the background."
        UserInteractionLevel.MADE_PAYMENT ->
          "Authorizing a transfer or card payment${lossClause(input)} routes funds directly to a scammer-controlled account or merchant."
        UserInteractionLevel.DOWNLOADED_FILE ->
          "Downloading or opening an untrusted attachment/APK can expose the device to spyware, credential stealers, or unauthorized remote access."
      }
    steps +=
      IncidentTimelineStep(
        stepNumber = 4,
        phase = "COMPROMISE POINT",
        title = "User interaction: ${input.interaction.label}",
        detail = interactionDetail,
        severity =
          if (input.interaction == UserInteractionLevel.OPENED_LINK) IndicatorSeverity.MEDIUM
          else IndicatorSeverity.CRITICAL,
      )

    // Step 5: Exposure & Likely Attacker Next Steps
    val exposedSummary =
      if (input.exposedData.isEmpty()) {
        "No specific sensitive data items were selected. Monitor linked accounts for unexpected sign-ins or alerts."
      } else {
        "Potentially exposed items: ${input.exposedData.joinToString(", ") { it.label }}. Attackers may attempt password reuse on other sites, unauthorized transfers, or further impersonation using your details."
      }
    steps +=
      IncidentTimelineStep(
        stepNumber = 5,
        phase = "POTENTIAL IMPACT",
        title = "Data & account exposure assessment",
        detail = exposedSummary,
        severity =
          if (input.exposedData.isNotEmpty() || input.financialLossText.isNotBlank()) IndicatorSeverity.HIGH
          else IndicatorSeverity.LOW,
      )

    // Step 6: Preservation & Recovery
    steps +=
      IncidentTimelineStep(
        stepNumber = 6,
        phase = "CONTAINMENT",
        title = "Evidence preserved & recovery initiated",
        detail =
          "Save screenshots of the message, sender ID, transaction receipts, and this PDF report (Ref: $referenceId). Follow the prioritized checklist below to lock down affected accounts immediately.",
        severity = IndicatorSeverity.INFO,
      )

    return steps
  }

  private fun buildExposureAssessment(input: IncidentReportInput): String {
    val parts = mutableListOf<String>()
    if (input.exposedData.isNotEmpty()) {
      parts += "Marked as potentially exposed: ${input.exposedData.joinToString(", ") { it.label }}."
    } else {
      parts += "No specific compromised data fields were marked."
    }
    if (input.financialLossText.trim().isNotEmpty()) {
      parts += "Reported financial loss: ${input.financialLossText.trim()}."
    }
    if (input.userNotes.trim().isNotEmpty()) {
      parts += "Additional user statement: ${input.userNotes.trim()}"
    }
    return parts.joinToString(" ")
  }

  private fun buildImmediateChecklist(input: IncidentReportInput): List<String> {
    val actions = linkedSetOf<String>()

    if (
      input.interaction == UserInteractionLevel.MADE_PAYMENT ||
        input.interaction == UserInteractionLevel.SHARED_OTP_PIN ||
        ExposedDataType.BANK_CARD in input.exposedData ||
        ExposedDataType.OTP_PIN in input.exposedData ||
        input.financialLossText.isNotBlank()
    ) {
      actions += "Call your bank or payment provider's official fraud helpline immediately to block cards, freeze UPI/accounts, and dispute unauthorized transactions."
      actions += "File an official cybercrime report promptly (e.g., India: cybercrime.gov.in or helpline 1930; US: ic3.gov; UK: actionfraud.police.uk) attaching this PDF and transaction receipts."
    }

    if (
      input.interaction == UserInteractionLevel.ENTERED_CREDENTIALS ||
        ExposedDataType.PASSWORD in input.exposedData ||
        ExposedDataType.EMAIL_ACCESS in input.exposedData
    ) {
      actions += "Immediately change the password on the affected account using a DIFFERENT, trusted device — and update any other account that reused the same password."
      actions += "Sign out of all active devices/sessions and enable app-based Two-Factor Authentication (2FA)."
      actions += "Check email forwarding rules and recovery phone/email settings to ensure attackers did not leave backdoor access."
    }

    if (
      input.interaction == UserInteractionLevel.DOWNLOADED_FILE ||
        ExposedDataType.DEVICE_ACCESS in input.exposedData
    ) {
      actions += "Disconnect the device from Wi-Fi/mobile data temporarily, uninstall unknown recent apps, and run a full security scan (Google Play Protect / trusted antivirus)."
      actions += "If suspicious banking apps or remote-access tools were installed, consider backing up essential photos/docs and performing a factory reset."
    }

    if (ExposedDataType.PERSONAL_ID in input.exposedData) {
      actions += "Watch closely for identity-theft signs (unexpected SIM swap alerts, credit inquiries, or KYC messages) and notify the relevant issuer if government ID copies were shared."
    }

    actions += "Preserve evidence: keep screenshots of the original message, sender number/email, call logs, URL, and payment references — do not delete chats before filing a report."
    actions += "Warn close contacts if the scam used your social or messaging account so they do not click follow-up links."
    return actions.toList()
  }

  private fun buildPreventionTips(input: IncidentReportInput, url: UrlScanResult): List<String> {
    val tips = linkedSetOf<String>()
    tips += "Never trust urgent SMS/email links — always open the official bank/service app or type your saved bookmark manually."
    tips += "Read domains right-to-left before the first single slash (/). Ignore misleading brand words hidden in subdomains."
    if (url.brandFinding != null && url.brandFinding.findingType != BrandFindingType.OFFICIAL_MATCH) {
      tips += "Bookmark the real official domain (${url.brandFinding.officialDomain}) to prevent future lookalike mistakes."
    }
    tips += "Remember: HTTPS (padlock icon) encrypts traffic only — it does NOT prove a site is legitimate."
    tips += "Never share OTPs, CVVs, or UPI PINs with callers or websites claiming to send refunds or unblock KYC."
    return tips.toList()
  }
}
