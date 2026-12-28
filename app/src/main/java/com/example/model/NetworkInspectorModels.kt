package com.example.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NetworkHop(
  val hopNumber: Int,
  val url: String,
  val statusCode: Int,
  val statusMessage: String,
  val location: String?,
  val protocolDowngraded: Boolean,
  val latencyMs: Long,
)

data class TlsCertificateInfo(
  val protocol: String,
  val cipherSuite: String,
  val subject: String,
  val issuer: String,
  val validFrom: String,
  val validUntil: String,
  val isCurrentlyValid: Boolean,
  val daysUntilExpiry: Long,
)

data class DeviceNetworkInfo(
  val isConnected: Boolean,
  val transportLabel: String,
  val hasInternetCapability: Boolean,
  val isValidated: Boolean,
  val isVpnActive: Boolean,
  val isMetered: Boolean,
  val localDnsServers: List<String>,
  val linkInterface: String?,
)

data class NetworkAnalysisResult(
  val targetUrl: String,
  val finalUrl: String,
  val host: String,
  val port: Int,
  val scheme: String,
  val deviceNetwork: DeviceNetworkInfo,
  val resolvedIps: List<String>,
  val ipClassification: String,
  val dnsLookupMs: Long,
  val tcpConnectMs: Long?,
  val tlsHandshakeMs: Long?,
  val httpTtfbMs: Long?,
  val totalMs: Long,
  val tlsInfo: TlsCertificateInfo?,
  val redirectChain: List<NetworkHop>,
  val responseHeaders: List<Pair<String, String>>,
  val securityHeadersPresent: List<String>,
  val securityHeadersMissing: List<String>,
  val statusCode: Int?,
  val contentType: String?,
  val contentLengthBytes: Long?,
  val warnings: List<String>,
  val analyzedAtMillis: Long = System.currentTimeMillis(),
)

data class CurlFetchResult(
  val url: String,
  val finalUrl: String,
  val statusCode: Int,
  val statusMessage: String,
  val contentType: String,
  val byteCount: Int,
  val truncated: Boolean,
  val elapsedMs: Long,
  val headers: List<Pair<String, String>>,
  val bodyText: String,
  val suggestedFileName: String,
  val warnings: List<String>,
  val fetchedAtMillis: Long = System.currentTimeMillis(),
) {
  fun curlCommandPreview(): String =
    "curl -i -L --max-redirs 5 -A \"PhishGuard-SafeInspector/1.0\" \"$url\""

  fun toPlainTextExport(): String {
    val timestamp =
      SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date(fetchedAtMillis))
    return buildString {
      appendLine("================================================================")
      appendLine("PHISHGUARD - PLAIN-TEXT SOURCE CAPTURE (cURL Inspector)")
      appendLine("================================================================")
      appendLine("Captured At : $timestamp")
      appendLine("Requested   : $url")
      appendLine("Final URL   : $finalUrl")
      appendLine("HTTP Status : $statusCode $statusMessage")
      appendLine("Content-Type: $contentType")
      appendLine("Bytes Read  : $byteCount${if (truncated) " (truncated at 512 KB cap)" else ""}")
      appendLine("Elapsed     : ${elapsedMs} ms")
      appendLine("Command     : ${curlCommandPreview()}")
      if (warnings.isNotEmpty()) {
        appendLine()
        appendLine("--- Passive Safety Observations ---")
        warnings.forEach { appendLine("! $it") }
      }
      appendLine()
      appendLine("--- Response Headers ---")
      headers.forEach { (k, v) -> appendLine("$k: $v") }
      appendLine()
      appendLine("--- Source Body (Plain Text - Never Executed) ---")
      appendLine(bodyText)
    }
  }
}
