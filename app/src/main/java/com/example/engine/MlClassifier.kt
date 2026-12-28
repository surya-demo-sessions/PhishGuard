package com.example.engine

import com.example.model.BrandFinding
import com.example.model.BrandFindingType
import com.example.model.MlFeatureContribution
import com.example.model.MlPrediction
import com.example.model.ParsedUrl
import com.example.model.RiskLevel
import kotlin.math.exp
import kotlin.math.log2

/**
 * Transparent on-device Logistic Regression style phishing feature classifier.
 *
 * Uses a documented linear logit model:
 *   z = bias + Σ(weight_i * feature_i)
 *   confidence = sigmoid(z) = 1 / (1 + e^-z)
 *
 * Note: Model confidence is a heuristic statistical score based on URL structure,
 * NOT the real-world probability that a website is malicious.
 */
object MlClassifier {
  private const val BIAS = -2.35f

  private val SUSPICIOUS_TLDS =
    setOf("xyz", "top", "zip", "mov", "click", "tk", "ml", "ga", "cf", "gq", "rest", "support", "icu")

  private val KEYWORDS =
    listOf(
      "login",
      "signin",
      "verify",
      "secure",
      "update",
      "account",
      "password",
      "otp",
      "bank",
      "wallet",
      "confirm",
      "suspend",
      "urgent",
      "reward",
      "bonus",
      "claim",
      "free",
      "kyc",
    )

  fun predict(parsed: ParsedUrl, brandFinding: BrandFinding?): MlPrediction {
    if (parsed.isMalformed) {
      return MlPrediction(
        confidencePercent = 50,
        predictedLevel = RiskLevel.MEDIUM,
        modelName = "On-Device Logistic Regression (10-Feature)",
        featureContributions =
          listOf(MlFeatureContribution("Malformed URL Syntax", "invalid", 2.35f)),
        note = "Input could not be parsed cleanly, so structural ML scoring is inconclusive.",
      )
    }

    val url = parsed.normalizedUrl.lowercase()
    val host = parsed.host.lowercase()
    val tld = host.substringAfterLast(".", "")

    val lenNorm = (url.length.toFloat() / 120f).coerceIn(0f, 1.5f)
    val dotCount = host.count { it == '.' }.coerceAtMost(6)
    val hyphenCount = host.count { it == '-' }.coerceAtMost(6)
    val digitRatio = url.count { it.isDigit() }.toFloat() / url.length.coerceAtLeast(1).toFloat()
    val entropy = shannonEntropy(host)
    val keywordHits = KEYWORDS.count { url.contains(it) }.coerceAtMost(5)
    val isIp = if (parsed.isIpAddress) 1f else 0f
    val hasEncodingOrAt = if (url.contains("@") || url.contains("%") || host.contains("xn--")) 1f else 0f
    val badTld = if (tld in SUSPICIOUS_TLDS) 1f else 0f
    val brandRisk =
      when (brandFinding?.findingType) {
        BrandFindingType.HOMOGLYPH_SUBSTITUTION -> 1.0f
        BrandFindingType.SUBDOMAIN_IMPERSONATION -> 0.9f
        BrandFindingType.HYPHENATED_LOOKALIKE -> 0.85f
        BrandFindingType.SUSPICIOUS_RESEMBLANCE -> 0.7f
        BrandFindingType.OFFICIAL_MATCH -> -0.7f
        null -> 0f
      }

    val contributions =
      listOf(
        MlFeatureContribution("URL Length", "${url.length} chars", lenNorm * 1.15f),
        MlFeatureContribution("Host Entropy", "%.2f bits".format(entropy), ((entropy - 2.6f).coerceAtLeast(0f)) * 0.55f),
        MlFeatureContribution("Host Dots", "$dotCount", ((dotCount - 2).coerceAtLeast(0)) * 0.55f),
        MlFeatureContribution("Host Hyphens", "$hyphenCount", hyphenCount * 0.42f),
        MlFeatureContribution("Digit Ratio", "${(digitRatio * 100).toInt()}%", digitRatio * 1.4f),
        MlFeatureContribution("Keyword Signals", "$keywordHits hit(s)", keywordHits * 0.62f),
        MlFeatureContribution("IP Host Flag", if (parsed.isIpAddress) "Yes" else "No", isIp * 2.1f),
        MlFeatureContribution("Encoding / @ / Punycode", if (hasEncodingOrAt > 0f) "Present" else "None", hasEncodingOrAt * 1.45f),
        MlFeatureContribution("High-Risk TLD", if (badTld > 0f) ".$tld" else ".$tld", badTld * 1.25f),
        MlFeatureContribution(
          "Brand Similarity",
          brandFinding?.findingType?.label ?: "None",
          brandRisk * 2.4f,
        ),
      )

    val logit = BIAS + contributions.sumOf { it.contribution.toDouble() }.toFloat()
    val sigmoid = 1.0 / (1.0 + exp(-logit.toDouble()))
    val percent = (sigmoid * 100.0).toInt().coerceIn(2, 98)

    return MlPrediction(
      confidencePercent = percent,
      predictedLevel = RiskLevel.fromScore(percent),
      modelName = "On-Device Logistic Regression (10-Feature)",
      featureContributions = contributions.sortedByDescending { kotlin.math.abs(it.contribution) },
      note =
        "Model confidence reflects structural similarity to phishing patterns (not a guaranteed probability of fraud). Compare side-by-side with the weighted rule engine.",
    )
  }

  private fun shannonEntropy(input: String): Float {
    if (input.isEmpty()) return 0f
    val counts = input.groupingBy { it }.eachCount()
    val len = input.length.toDouble()
    var entropy = 0.0
    for ((_, count) in counts) {
      val p = count / len
      entropy -= p * log2(p)
    }
    return entropy.toFloat()
  }
}
