package com.example.engine

import com.example.model.ParsedUrl
import com.example.model.ReputationResult

/**
 * Privacy-first local reputation checker.
 * Never transmits user URLs to external threat-intelligence services without explicit consent.
 *
 * Clearly distinguishes local educational demo entries from live third-party feeds.
 */
object ReputationChecker {
  private const val LOCAL_DB_SOURCE = "PhishGuard Offline Demo Database"
  private const val LOCAL_DB_DATE = "Local snapshot (built-in)"

  // Purely synthetic/educational demo domains for College Project Expo testing
  private val DEMO_FLAGGED_DOMAINS =
    setOf(
      "paypa1-secure-verify.xyz",
      "amaz0n-account-update.top",
      "secure-login-sbi-kyc.click",
      "free-prize-claim-now.tk",
      "microsoft-support-alert.icu",
    )

  fun check(parsed: ParsedUrl, externalLookupConsent: Boolean): ReputationResult {
    if (parsed.isMalformed || parsed.host.isBlank()) {
      return ReputationResult(
        statusLabel = "Unavailable",
        isKnownMatch = false,
        source = LOCAL_DB_SOURCE,
        lastUpdated = LOCAL_DB_DATE,
        detail = "URL could not be parsed into a valid domain for reputation lookup.",
        dataAvailable = false,
      )
    }

    val host = parsed.host.lowercase()
    val reg = parsed.registeredDomain.lowercase()

    if (host in DEMO_FLAGGED_DOMAINS || reg in DEMO_FLAGGED_DOMAINS) {
      return ReputationResult(
        statusLabel = "Flagged (Demo Pattern)",
        isKnownMatch = true,
        source = LOCAL_DB_SOURCE,
        lastUpdated = LOCAL_DB_DATE,
        detail =
          "Matches an illustrative phishing pattern stored inside the local Project Expo test list (not a live external threat feed).",
        dataAvailable = true,
      )
    }

    val privacyNote =
      if (externalLookupConsent) {
        "External lookup consent is enabled, but this offline build does not ship with a third-party API key. No URL was transmitted off your device. Add a server-side Safe Browsing proxy in production."
      } else {
        "No URLs were sent to third-party services. Enable opt-in consent in Settings to review external lookup options."
      }

    return ReputationResult(
      statusLabel = "Not Listed Locally",
      isKnownMatch = false,
      source = LOCAL_DB_SOURCE,
      lastUpdated = LOCAL_DB_DATE,
      detail = "Not present in the local demo database. Being unlisted does NOT mean a site is safe. $privacyNote",
      dataAvailable = true,
    )
  }
}
