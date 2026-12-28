package com.example.engine

import com.example.model.BrandFindingType
import com.example.model.IndicatorSeverity
import com.example.model.ParsedUrl
import com.example.model.RiskIndicator
import com.example.model.RiskLevel
import com.example.model.ScanSourceType
import com.example.model.UrlScanResult

/**
 * Weighted, transparent rule-based phishing risk-assessment engine.
 * Combines URL structural inspection, brand impersonation checks,
 * local reputation lookup, and on-device ML comparison.
 */
object PhishingDetector {
  private val SUSPICIOUS_KEYWORDS =
    listOf(
      "login" to 8,
      "signin" to 8,
      "verify" to 10,
      "secure" to 6,
      "update" to 7,
      "account" to 6,
      "password" to 12,
      "passwd" to 12,
      "otp" to 14,
      "kyc" to 12,
      "suspend" to 12,
      "confirm" to 7,
      "wallet" to 9,
      "bank" to 9,
      "prize" to 12,
      "reward" to 9,
      "claim" to 9,
      "urgent" to 11,
      "unlock" to 9,
    )

  private val HIGH_RISK_TLDS =
    setOf("xyz", "top", "zip", "mov", "click", "tk", "ml", "ga", "cf", "gq", "icu", "rest", "support")

  private val SHORTENERS =
    setOf("bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "rb.gy", "cutt.ly", "shorturl.at")

  fun analyzeUrl(
    rawInput: String,
    sourceType: ScanSourceType = ScanSourceType.URL,
    externalLookupConsent: Boolean = false,
  ): UrlScanResult {
    val parsed = UrlValidator.parse(rawInput)
    val indicators = mutableListOf<RiskIndicator>()
    val precautions = linkedSetOf<String>()

    if (parsed.isMalformed) {
      indicators +=
        RiskIndicator(
          title = "Malformed or Unsafe URL Format",
          severity = IndicatorSeverity.HIGH,
          points = 45,
          explanation =
            parsed.malformedReason
              ?: "The input does not follow a valid web URL structure and could not be safely verified.",
          precaution = "Do not open malformed or non-standard links. Ask the sender to confirm the official website.",
        )
      precautions += "Verify the exact web address by typing it manually into your browser."
      val ml = MlClassifier.predict(parsed, null)
      val rep = ReputationChecker.check(parsed, externalLookupConsent)
      return UrlScanResult(
        sourceType = sourceType,
        originalInput = rawInput,
        parsedUrl = parsed,
        riskScore = 45,
        riskLevel = RiskLevel.MEDIUM,
        indicators = indicators,
        precautions = precautions.toList(),
        brandFinding = null,
        mlPrediction = ml,
        reputation = rep,
      )
    }

    val urlLower = parsed.normalizedUrl.lowercase()
    val host = parsed.host.lowercase()
    val tld = host.substringAfterLast(".", "")

    // 1. IP Address instead of domain name
    if (parsed.isIpAddress) {
      indicators +=
        RiskIndicator(
          title = "IP Address Used Instead of Domain",
          severity = IndicatorSeverity.CRITICAL,
          points = 28,
          explanation =
            "The link points directly to numeric address \"$host\". Legitimate public banks and services almost always use a registered domain name.",
          precaution = "Avoid entering passwords or payment details on raw IP address websites.",
        )
    }

    // 2. URL length
    when {
      urlLower.length >= 110 ->
        indicators +=
          RiskIndicator(
            title = "Extremely Long URL (${urlLower.length} chars)",
            severity = IndicatorSeverity.HIGH,
            points = 18,
            explanation =
              "Long URLs are often used to hide the true domain or bury deceptive parameters on small mobile screens.",
            precaution = "Scroll carefully to inspect the main domain before trusting the link.",
          )
      urlLower.length >= 75 ->
        indicators +=
          RiskIndicator(
            title = "Long URL (${urlLower.length} chars)",
            severity = IndicatorSeverity.MEDIUM,
            points = 10,
            explanation =
              "Above-average URL length can obscure where the link actually leads.",
            precaution = "Check the registered domain right before the first single slash (/).",
          )
    }

    // 3. '@' symbol trick
    if (parsed.rawInput.contains("@")) {
      indicators +=
        RiskIndicator(
          title = "Misleading '@' Symbol in URL",
          severity = IndicatorSeverity.CRITICAL,
          points = 26,
          explanation =
            "Browsers ignore text before '@' in a URL authority and navigate to the host after it. Attackers use this to disguise fake domains.",
          precaution = "Treat any login link containing '@' as highly suspicious.",
        )
    }

    // 4. Excessive hyphens in domain/host
    val hyphenCount = host.count { it == '-' }
    if (hyphenCount >= 3) {
      indicators +=
        RiskIndicator(
          title = "Excessive Hyphens in Host ($hyphenCount)",
          severity = IndicatorSeverity.HIGH,
          points = 16,
          explanation =
            "Phishing domains often chain words with multiple hyphens (e.g., secure-bank-login-verify.com).",
          precaution = "Compare carefully with the organization's official domain spelling.",
        )
    } else if (hyphenCount == 2) {
      indicators +=
        RiskIndicator(
          title = "Multiple Hyphens in Host ($hyphenCount)",
          severity = IndicatorSeverity.LOW,
          points = 7,
          explanation = "Multiple hyphens can indicate a lookalike or hastily registered domain.",
          precaution = "Confirm the exact domain from an official app or bookmarked page.",
        )
    }

    // 5. Unusual subdomain depth
    val subParts = parsed.subdomain.split(".").filter { it.isNotBlank() }
    if (subParts.size >= 3) {
      indicators +=
        RiskIndicator(
          title = "Deep Subdomain Structure (${subParts.size} levels)",
          severity = IndicatorSeverity.HIGH,
          points = 16,
          explanation =
            "Subdomain \"${parsed.subdomain}\" stacks multiple levels to push the real registered domain \"${parsed.registeredDomain}\" out of sight.",
          precaution = "Always read the domain name from right to left (focus on ${parsed.registeredDomain}).",
        )
    } else if (subParts.size == 2 && subParts.first() != "www") {
      indicators +=
        RiskIndicator(
          title = "Nested Subdomain Structure",
          severity = IndicatorSeverity.LOW,
          points = 6,
          explanation = "Multiple subdomains are present before \"${parsed.registeredDomain}\".",
          precaution = "Confirm \"${parsed.registeredDomain}\" actually belongs to the expected service.",
        )
    }

    // 6. Percent encoding or punycode
    val percentMatches = Regex("%[0-9a-fA-F]{2}").findAll(urlLower).count()
    if (host.contains("xn--")) {
      indicators +=
        RiskIndicator(
          title = "Punycode / Internationalized Domain (xn--)",
          severity = IndicatorSeverity.HIGH,
          points = 20,
          explanation =
            "The host uses punycode encoding, which can sometimes render lookalike non-Latin characters mimicking trusted brands.",
          precaution = "Inspect the literal domain carefully and verify through an official bookmark.",
        )
    }
    if (percentMatches >= 3) {
      indicators +=
        RiskIndicator(
          title = "Heavy URL Percent-Encoding ($percentMatches sequences)",
          severity = IndicatorSeverity.MEDIUM,
          points = 12,
          explanation =
            "Excessive %XX encoding may be used to disguise keywords or redirect targets inside the URL.",
          precaution = "Do not enter sensitive credentials until the destination is verified.",
        )
    }

    // 7. Suspicious port
    if (parsed.port != null && parsed.port !in setOf(80, 443)) {
      indicators +=
        RiskIndicator(
          title = "Non-Standard Port (:${parsed.port})",
          severity = IndicatorSeverity.MEDIUM,
          points = 14,
          explanation =
            "Standard websites normally run on ports 80 (HTTP) or 443 (HTTPS). Port ${parsed.port} may indicate a temporary or unofficial server.",
          precaution = "Avoid signing into accounts hosted on unusual port numbers.",
        )
    }

    // 8. Suspicious keywords
    val matchedKeywords = SUSPICIOUS_KEYWORDS.filter { (kw, _) -> urlLower.contains(kw) }
    if (matchedKeywords.isNotEmpty()) {
      val kwPoints = matchedKeywords.sumOf { it.second }.coerceAtMost(24)
      val kwList = matchedKeywords.joinToString(", ") { it.first }
      indicators +=
        RiskIndicator(
          title = "Sensitive / Urgency Keywords ($kwList)",
          severity = if (matchedKeywords.size >= 2) IndicatorSeverity.MEDIUM else IndicatorSeverity.LOW,
          points = kwPoints,
          explanation =
            "Phishing URLs commonly combine action words like \"login\", \"verify\", \"otp\", or \"update\" to pressure users into acting quickly.",
          precaution = "Never trust a link just because it contains the word \"secure\" or \"verify\".",
        )
    }

    // 9. High-risk TLD
    if (!parsed.isIpAddress && tld in HIGH_RISK_TLDS) {
      indicators +=
        RiskIndicator(
          title = "Frequently Abused TLD (.$tld)",
          severity = IndicatorSeverity.MEDIUM,
          points = 15,
          explanation =
            "Low-cost top-level domains such as .$tld are statistically more common in short-lived phishing campaigns.",
          precaution = "Exercise extra caution before sharing personal details on .$tld domains.",
        )
    }

    // 10. URL Shortener
    if (parsed.registeredDomain in SHORTENERS || host in SHORTENERS) {
      indicators +=
        RiskIndicator(
          title = "Shortened URL Hides Destination",
          severity = IndicatorSeverity.MEDIUM,
          points = 14,
          explanation =
            "Link shorteners mask the real destination domain, making it impossible to verify safety from the text alone.",
          precaution = "Use a trusted URL expander preview or ask the sender for the full link.",
        )
    }

    // 11. Lack of HTTPS (with explicit note that HTTPS does NOT prove safety!)
    if (!parsed.isHttps) {
      indicators +=
        RiskIndicator(
          title = "Unencrypted Connection (HTTP)",
          severity = IndicatorSeverity.LOW,
          points = 8,
          explanation =
            "This URL uses plain HTTP without TLS encryption. Note: Using HTTPS only encrypts traffic — phishing sites frequently use HTTPS too.",
          precaution = "Never submit passwords, OTPs, or payment details over plain HTTP.",
        )
    }

    // 12. Double slash redirect pattern inside path
    if (parsed.path.contains("//")) {
      indicators +=
        RiskIndicator(
          title = "Double-Slash Redirect Pattern in Path",
          severity = IndicatorSeverity.MEDIUM,
          points = 10,
          explanation = "A double slash ('//') in the URL path can sometimes indicate an open-redirect lure.",
          precaution = "Inspect where the link ultimately directs before signing in.",
        )
    }

    // Brand impersonation check
    val brandFinding = BrandDetector.analyze(parsed)
    if (brandFinding != null && brandFinding.findingType != BrandFindingType.OFFICIAL_MATCH) {
      val brandPoints =
        when (brandFinding.findingType) {
          BrandFindingType.HOMOGLYPH_SUBSTITUTION -> 35
          BrandFindingType.SUBDOMAIN_IMPERSONATION -> 32
          BrandFindingType.HYPHENATED_LOOKALIKE -> 28
          BrandFindingType.SUSPICIOUS_RESEMBLANCE -> 24
          BrandFindingType.OFFICIAL_MATCH -> 0
        }
      indicators +=
        RiskIndicator(
          title = "${brandFinding.findingType.label}: ${brandFinding.brandName}",
          severity = IndicatorSeverity.CRITICAL,
          points = brandPoints,
          explanation = brandFinding.explanation,
          precaution =
            "Navigate directly to ${brandFinding.officialDomain} by typing it yourself or using your saved bookmark.",
        )
    }

    // Reputation check (offline privacy-first)
    val reputation = ReputationChecker.check(parsed, externalLookupConsent)
    if (reputation.isKnownMatch) {
      indicators +=
        RiskIndicator(
          title = "Local Threat List Match",
          severity = IndicatorSeverity.CRITICAL,
          points = 40,
          explanation = reputation.detail,
          precaution = "Do not open or interact with this URL. Report it if received unexpectedly.",
        )
    }

    // Slight reduction only when exact official brand domain + no critical flags
    val rawScore = indicators.sumOf { it.points }
    val officialBonus =
      if (
        brandFinding?.findingType == BrandFindingType.OFFICIAL_MATCH &&
          indicators.none { it.severity == IndicatorSeverity.CRITICAL }
      ) {
        10
      } else {
        0
      }
    val finalScore = (rawScore - officialBonus).coerceIn(0, 100)
    val riskLevel = RiskLevel.fromScore(finalScore)

    // Consolidate safety precautions
    indicators.forEach { precautions += it.precaution }
    precautions += "Remember: HTTPS (padlock icon) encrypts traffic but does NOT prove a site is legitimate."
    if (riskLevel == RiskLevel.LOW) {
      precautions +=
        "A Low Risk score is not a guarantee of safety — always double-check unexpected requests for login credentials or OTPs."
    } else {
      precautions += "Do not enter passwords, banking PINs, card numbers, or OTP codes on this page."
    }

    val mlPrediction = MlClassifier.predict(parsed, brandFinding)

    return UrlScanResult(
      sourceType = sourceType,
      originalInput = rawInput,
      parsedUrl = parsed,
      riskScore = finalScore,
      riskLevel = riskLevel,
      indicators = indicators.sortedByDescending { it.points },
      precautions = precautions.toList(),
      brandFinding = brandFinding,
      mlPrediction = mlPrediction,
      reputation = reputation,
    )
  }
}
