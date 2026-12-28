package com.example.engine

import com.example.model.IndicatorSeverity
import com.example.model.MessageAnalysisResult
import com.example.model.MessageFinding
import com.example.model.RiskLevel
import com.example.model.TextHighlightRange

/**
 * Analyzes suspicious SMS, email, or chat messages offline for social-engineering signals.
 * Extracts embedded URLs safely without opening them.
 */
object MessageAnalyzer {
  private data class PatternRule(
    val category: String,
    val regex: Regex,
    val severity: IndicatorSeverity,
    val points: Int,
    val explanation: String,
  )

  private val URL_REGEX =
    Regex("""(?i)\b(?:https?://|www\.)[^\s<>"{}|\\^`\[\]]+""")

  private val RULES =
    listOf(
      PatternRule(
        category = "OTP / Password Request",
        regex =
          Regex(
            """(?i)\b(share\s+your\s+otp|send\s+otp|enter\s+your\s+password|verify\s+password|one[- ]time\s+password|pin\s+number|cvv|atm\s+pin|login\s+credentials)\b"""
          ),
        severity = IndicatorSeverity.CRITICAL,
        points = 28,
        explanation =
          "Legitimate banks and services never ask you to share your OTP, PIN, CVV, or password via SMS, email, or chat.",
      ),
      PatternRule(
        category = "Urgency or Threat Language",
        regex =
          Regex(
            """(?i)\b(urgent|immediately|act\s+now|within\s+\d+\s*(?:hours?|hrs?|minutes?|mins?)|account\s+(?:will\s+be\s+)?(?:suspended|blocked|locked|closed|terminated)|final\s+warning|legal\s+action)\b"""
          ),
        severity = IndicatorSeverity.HIGH,
        points = 18,
        explanation =
          "Urgent deadlines and threats of account suspension are designed to rush victims into skipping verification.",
      ),
      PatternRule(
        category = "Fake Prize / Lottery Lure",
        regex =
          Regex(
            """(?i)\b(congratulations|you\s+(?:have\s+)?won|lottery|jackpot|claim\s+your\s+(?:prize|reward|bonus|gift)|free\s+iphone|cash\s+prize|lucky\s+winner)\b"""
          ),
        severity = IndicatorSeverity.HIGH,
        points = 20,
        explanation =
          "Unexpected prize or lottery notifications often lure users into paying fake fees or sharing personal information.",
      ),
      PatternRule(
        category = "Suspicious Payment Request",
        regex =
          Regex(
            """(?i)\b(gift\s+card|wire\s+transfer|crypto|bitcoin|usdt|pay\s+a\s+small\s+fee|processing\s+fee|refund\s+link|upi\s+pin|collect\s+request)\b"""
          ),
        severity = IndicatorSeverity.HIGH,
        points = 22,
        explanation =
          "Requests for irreversible payments (gift cards, crypto, UPI PIN) are a common hallmark of financial scams.",
      ),
      PatternRule(
        category = "Impersonation Cue",
        regex =
          Regex(
            """(?i)\b(kyc\s+(?:expired|update|pending)|customer\s+support\s+team|security\s+department|tax\s+refund|income\s+tax|delivery\s+failed|customs\s+fee|dear\s+valued\s+customer|dear\s+user)\b"""
          ),
        severity = IndicatorSeverity.MEDIUM,
        points = 14,
        explanation =
          "Generic greetings and official-sounding department claims (KYC, customs, tax refund) are frequently used in impersonation scams.",
      ),
      PatternRule(
        category = "Action Click Pressure",
        regex =
          Regex(
            """(?i)\b(click\s+(?:here|below|the\s+link)|tap\s+(?:here|link)|update\s+now|verify\s+now|login\s+now|open\s+attachment)\b"""
          ),
        severity = IndicatorSeverity.MEDIUM,
        points = 12,
        explanation =
          "Encouraging immediate clicks bypasses normal caution — always open official apps or bookmarks directly instead.",
      ),
    )

  fun analyze(rawText: String): MessageAnalysisResult {
    val text = rawText.trim()
    val findings = mutableListOf<MessageFinding>()
    val highlights = mutableListOf<TextHighlightRange>()
    val seenCategories = mutableSetOf<String>()

    var score = 0

    for (rule in RULES) {
      val matches = rule.regex.findAll(text).toList()
      if (matches.isNotEmpty()) {
        val firstMatch = matches.first()
        findings +=
          MessageFinding(
            category = rule.category,
            matchedPhrase = firstMatch.value,
            severity = rule.severity,
            points = rule.points,
            explanation = rule.explanation,
          )
        if (seenCategories.add(rule.category)) {
          score += rule.points
        }
        matches.forEach { m ->
          highlights +=
            TextHighlightRange(
              start = m.range.first,
              end = m.range.last + 1,
              category = rule.category,
              severity = rule.severity,
            )
        }
      }
    }

    val extractedUrls =
      URL_REGEX.findAll(text)
        .map { it.value.trimEnd('.', ',', ';', ')', ']') }
        .distinct()
        .toList()

    if (extractedUrls.isNotEmpty()) {
      URL_REGEX.findAll(text).forEach { m ->
        highlights +=
          TextHighlightRange(
            start = m.range.first,
            end = m.range.last + 1,
            category = "Embedded Link",
            severity = IndicatorSeverity.MEDIUM,
          )
      }
      // Score highest-risk embedded URL briefly without saving it yet
      val maxUrlRisk = extractedUrls.maxOf { PhishingDetector.analyzeUrl(it).riskScore }
      if (maxUrlRisk >= 30) {
        val boost = (maxUrlRisk * 0.35f).toInt().coerceAtMost(30)
        score += boost
        findings +=
          MessageFinding(
            category = "Suspicious Embedded Link",
            matchedPhrase = extractedUrls.first(),
            severity = if (maxUrlRisk >= 60) IndicatorSeverity.CRITICAL else IndicatorSeverity.HIGH,
            points = boost,
            explanation =
              "Embedded URL scored $maxUrlRisk/100 in PhishGuard's URL engine. Inspect each extracted link below before ever tapping it.",
          )
      }
    }

    // Unusual all-caps shouting ratio
    val letters = text.filter { it.isLetter() }
    if (letters.length >= 25) {
      val upperRatio = letters.count { it.isUpperCase() }.toFloat() / letters.length
      if (upperRatio > 0.45f) {
        score += 8
        findings +=
          MessageFinding(
            category = "Unusual Capitalization Pattern",
            matchedPhrase = "${(upperRatio * 100).toInt()}% uppercase",
            severity = IndicatorSeverity.LOW,
            points = 8,
            explanation = "Excessive ALL-CAPS text is sometimes used to create panic or bypass casual reading.",
          )
      }
    }

    val finalScore = score.coerceIn(0, 100)
    val precautions =
      buildList {
        add("Do not click links directly inside unexpected SMS messages or emails.")
        add("Never share OTPs, banking PINs, CVVs, or passwords with anyone.")
        if (extractedUrls.isNotEmpty()) {
          add("Tap \"Inspect\" on each extracted link below to run a full URL risk assessment.")
        }
        add("Verify alerts by contacting the company through its official app or website.")
        add("Message text analysis alone cannot prove fraud — always corroborate with the official source.")
      }

    return MessageAnalysisResult(
      originalText = text,
      riskScore = finalScore,
      riskLevel = RiskLevel.fromScore(finalScore),
      findings = findings.sortedByDescending { it.points },
      highlights = mergeHighlights(highlights),
      extractedUrls = extractedUrls,
      precautions = precautions,
    )
  }

  private fun mergeHighlights(ranges: List<TextHighlightRange>): List<TextHighlightRange> {
    if (ranges.isEmpty()) return emptyList()
    val sorted = ranges.sortedWith(compareBy({ it.start }, { -it.severity.ordinal }))
    val result = mutableListOf<TextHighlightRange>()
    for (range in sorted) {
      val last = result.lastOrNull()
      if (last == null || range.start >= last.end) {
        result.add(range)
      } else if (range.severity.ordinal > last.severity.ordinal) {
        result[result.lastIndex] = range
      }
    }
    return result
  }
}
