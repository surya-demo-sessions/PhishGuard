package com.example.engine

import com.example.model.ParsedUrl
import java.net.URI

/**
 * Safely parses and validates user-supplied URLs purely offline.
 * Never connects to, resolves, fetches, or opens any external URL.
 */
object UrlValidator {
  private val IPV4_REGEX =
    Regex("^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$")

  private val MULTI_PART_TLDS =
    setOf(
      "co.in",
      "co.uk",
      "org.uk",
      "ac.in",
      "gov.in",
      "net.in",
      "com.au",
      "co.jp",
      "com.br",
      "co.za",
      "com.mx",
      "co.nz",
    )

  fun parse(rawInput: String): ParsedUrl {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) {
      return malformed(trimmed, "URL input is empty. Paste a web link to inspect.")
    }
    if (trimmed.length > 2048) {
      return malformed(trimmed, "Input exceeds safe inspection limit (2048 characters).")
    }
    if (trimmed.any { it == '\n' || it == '\r' || it == '\t' || it == ' ' }) {
      return malformed(
        trimmed,
        "Contains whitespace or control characters — not a valid single URL.",
      )
    }

    val lower = trimmed.lowercase()
    if (
      lower.startsWith("javascript:") ||
        lower.startsWith("data:") ||
        lower.startsWith("vbscript:") ||
        lower.startsWith("file:")
    ) {
      return ParsedUrl(
        rawInput = trimmed,
        normalizedUrl = trimmed,
        scheme = lower.substringBefore(":"),
        host = "",
        registeredDomain = "",
        subdomain = "",
        port = null,
        path = "",
        query = "",
        isIpAddress = false,
        isHttps = false,
        isMalformed = true,
        malformedReason = "Potentially dangerous URI scheme (${lower.substringBefore(":")}:).",
      )
    }

    val hasExplicitScheme = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(trimmed)
    val candidate = if (hasExplicitScheme) trimmed else "http://$trimmed"

    val uri =
      try {
        URI(candidate)
      } catch (_: Exception) {
        return malformed(trimmed, "Malformed URL syntax — could not safely parse host or path.")
      }

    val scheme = (uri.scheme ?: "http").lowercase()
    val rawAuthority = uri.rawAuthority.orEmpty()
    val hostFromUri = uri.host?.lowercase()?.trimEnd('.')

    // Handle URLs with '@' user-info tricks where java.net.URI might still extract host or fail
    val extractedHost =
      when {
        !hostFromUri.isNullOrBlank() -> hostFromUri
        rawAuthority.contains("@") ->
          rawAuthority.substringAfterLast("@").substringBefore(":").lowercase().trimEnd('.')
        else -> rawAuthority.substringBefore(":").lowercase().trimEnd('.')
      }.removePrefix("[").removeSuffix("]")

    if (extractedHost.isBlank()) {
      return malformed(trimmed, "Missing domain name or host address.")
    }

    val isIpv4 = IPV4_REGEX.matches(extractedHost)
    val isIpv6 = extractedHost.contains(":") && !extractedHost.contains(" ")
    val isIp = isIpv4 || isIpv6

    if (!isIp && !extractedHost.contains(".")) {
      return malformed(
        trimmed,
        "Host \"$extractedHost\" is missing a top-level domain (e.g., .com, .org).",
      )
    }

    val port = if (uri.port != -1) uri.port else null
    val (registeredDomain, subdomain) =
      if (isIp) {
        extractedHost to ""
      } else {
        splitDomain(extractedHost)
      }

    return ParsedUrl(
      rawInput = trimmed,
      normalizedUrl = candidate,
      scheme = scheme,
      host = extractedHost,
      registeredDomain = registeredDomain,
      subdomain = subdomain,
      port = port,
      path = uri.rawPath.orEmpty(),
      query = uri.rawQuery.orEmpty(),
      isIpAddress = isIp,
      isHttps = scheme == "https",
      isMalformed = false,
      malformedReason = null,
    )
  }

  private fun splitDomain(host: String): Pair<String, String> {
    val parts = host.split(".").filter { it.isNotBlank() }
    if (parts.size <= 2) return host to ""
    val lastTwo = "${parts[parts.size - 2]}.${parts[parts.size - 1]}"
    val regCount = if (lastTwo in MULTI_PART_TLDS && parts.size >= 3) 3 else 2
    val registered = parts.takeLast(regCount).joinToString(".")
    val sub = parts.dropLast(regCount).joinToString(".")
    return registered to sub
  }

  private fun malformed(raw: String, reason: String) =
    ParsedUrl(
      rawInput = raw,
      normalizedUrl = raw,
      scheme = "",
      host = "",
      registeredDomain = "",
      subdomain = "",
      port = null,
      path = "",
      query = "",
      isIpAddress = false,
      isHttps = false,
      isMalformed = true,
      malformedReason = reason,
    )
}
