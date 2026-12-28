package com.example.model

enum class RiskLevel(val label: String, val rangeLabel: String) {
  LOW("Low Risk", "0–29"),
  MEDIUM("Medium Risk", "30–59"),
  HIGH("High Risk", "60–100");

  companion object {
    fun fromScore(score: Int): RiskLevel =
      when {
        score >= 60 -> HIGH
        score >= 30 -> MEDIUM
        else -> LOW
      }
  }
}

enum class IndicatorSeverity(val label: String) {
  INFO("Info"),
  LOW("Low"),
  MEDIUM("Medium"),
  HIGH("High"),
  CRITICAL("Critical"),
}

enum class ScanSourceType(val label: String) {
  URL("URL Scan"),
  QR("QR Code"),
  MESSAGE("Message"),
}

data class RiskIndicator(
  val title: String,
  val severity: IndicatorSeverity,
  val points: Int,
  val explanation: String,
  val precaution: String,
)

data class ParsedUrl(
  val rawInput: String,
  val normalizedUrl: String,
  val scheme: String,
  val host: String,
  val registeredDomain: String,
  val subdomain: String,
  val port: Int?,
  val path: String,
  val query: String,
  val isIpAddress: Boolean,
  val isHttps: Boolean,
  val isMalformed: Boolean,
  val malformedReason: String? = null,
)

data class BrandFinding(
  val brandName: String,
  val officialDomain: String,
  val findingType: BrandFindingType,
  val similarityScore: Float,
  val explanation: String,
)

enum class BrandFindingType(val label: String) {
  OFFICIAL_MATCH("Official Domain Match"),
  SUSPICIOUS_RESEMBLANCE("Suspicious Resemblance"),
  SUBDOMAIN_IMPERSONATION("Brand in Subdomain"),
  HOMOGLYPH_SUBSTITUTION("Character Substitution"),
  HYPHENATED_LOOKALIKE("Hyphenated Lookalike"),
}

data class MlFeatureContribution(
  val featureName: String,
  val rawValue: String,
  val contribution: Float,
)

data class MlPrediction(
  val confidencePercent: Int,
  val predictedLevel: RiskLevel,
  val modelName: String,
  val featureContributions: List<MlFeatureContribution>,
  val note: String,
)

data class ReputationResult(
  val statusLabel: String,
  val isKnownMatch: Boolean,
  val source: String,
  val lastUpdated: String,
  val detail: String,
  val dataAvailable: Boolean,
)

data class UrlScanResult(
  val id: Long = 0,
  val sourceType: ScanSourceType = ScanSourceType.URL,
  val originalInput: String,
  val parsedUrl: ParsedUrl,
  val riskScore: Int,
  val riskLevel: RiskLevel,
  val indicators: List<RiskIndicator>,
  val precautions: List<String>,
  val brandFinding: BrandFinding?,
  val mlPrediction: MlPrediction,
  val reputation: ReputationResult,
  val scannedAtMillis: Long = System.currentTimeMillis(),
)

data class TextHighlightRange(
  val start: Int,
  val end: Int,
  val category: String,
  val severity: IndicatorSeverity,
)

data class MessageFinding(
  val category: String,
  val matchedPhrase: String,
  val severity: IndicatorSeverity,
  val points: Int,
  val explanation: String,
)

data class MessageAnalysisResult(
  val originalText: String,
  val riskScore: Int,
  val riskLevel: RiskLevel,
  val findings: List<MessageFinding>,
  val highlights: List<TextHighlightRange>,
  val extractedUrls: List<String>,
  val precautions: List<String>,
  val scannedAtMillis: Long = System.currentTimeMillis(),
)

data class AnalyticsSummary(
  val totalScans: Int = 0,
  val lowCount: Int = 0,
  val mediumCount: Int = 0,
  val highCount: Int = 0,
  val avgRiskScore: Int = 0,
)
