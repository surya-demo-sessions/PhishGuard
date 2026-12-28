package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.FileProvider
import com.example.model.CurlFetchResult
import com.example.model.DeviceNetworkInfo
import com.example.model.NetworkAnalysisResult
import com.example.model.NetworkHop
import com.example.model.TlsCertificateInfo
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.nio.charset.Charset
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlin.math.roundToLong

object NetworkAndCurlEngine {
  private const val MAX_BODY_BYTES = 512 * 1024 // 512 KB safety cap
  private const val MAX_REDIRECTS = 5
  private const val CONNECT_TIMEOUT_MS = 8000
  private const val READ_TIMEOUT_MS = 8000
  private const val SOCKET_TIMEOUT_MS = 5000
  private const val USER_AGENT = "PhishGuard-SafeInspector/1.0"

  private val SECURITY_HEADERS =
    listOf(
      "strict-transport-security",
      "content-security-policy",
      "x-frame-options",
      "x-content-type-options",
      "referrer-policy",
    )

  fun validateTargetUrl(rawInput: String): Result<URL> {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) {
      return Result.failure(IllegalArgumentException("Enter a valid http:// or https:// URL."))
    }
    val candidate =
      if (trimmed.contains("://")) trimmed
      else "https://$trimmed"
    return runCatching {
      val parsed = URL(candidate)
      val protocol = parsed.protocol.lowercase(Locale.US)
      require(protocol == "http" || protocol == "https") {
        "Only http:// and https:// URLs are allowed for inspection."
      }
      require(parsed.host.isNotBlank()) { "URL is missing a valid hostname." }
      parsed
    }
  }

  private fun isBlockedAddress(addr: InetAddress): Boolean {
    if (
      addr.isLoopbackAddress ||
        addr.isSiteLocalAddress ||
        addr.isLinkLocalAddress ||
        addr.isAnyLocalAddress ||
        addr.isMulticastAddress
    ) {
      return true
    }
    if (addr is Inet4Address) {
      val b = addr.address
      val first = b[0].toInt() and 0xFF
      val second = b[1].toInt() and 0xFF
      // Block CGNAT 100.64.0.0/10
      if (first == 100 && second in 64..127) return true
      // Block 0.0.0.0/8
      if (first == 0) return true
    }
    return false
  }

  private fun classifyAddresses(addresses: List<InetAddress>): String {
    if (addresses.isEmpty()) return "Unresolved"
    val blocked = addresses.any { isBlockedAddress(it) }
    val hasV4 = addresses.any { it is Inet4Address }
    val hasV6 = addresses.any { it is Inet6Address }
    val family =
      when {
        hasV4 && hasV6 -> "IPv4 + IPv6"
        hasV6 -> "IPv6"
        else -> "IPv4"
      }
    return if (blocked) "Blocked Private/Local ($family)" else "Public $family"
  }

  fun inspectDeviceNetwork(context: Context): DeviceNetworkInfo {
    val cm = context.getSystemService(ConnectivityManager::class.java)
      ?: return DeviceNetworkInfo(
        isConnected = false,
        transportLabel = "Unavailable",
        hasInternetCapability = false,
        isValidated = false,
        isVpnActive = false,
        isMetered = false,
        localDnsServers = emptyList(),
        linkInterface = null,
      )
    val network = cm.activeNetwork
      ?: return DeviceNetworkInfo(
        isConnected = false,
        transportLabel = "Offline / No active network",
        hasInternetCapability = false,
        isValidated = false,
        isVpnActive = false,
        isMetered = false,
        localDnsServers = emptyList(),
        linkInterface = null,
      )
    val caps = cm.getNetworkCapabilities(network)
    val linkProps = cm.getLinkProperties(network)
    val transport =
      when {
        caps == null -> "Unknown"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN Tunnel"
        else -> "Other"
      }
    val dnsServers = linkProps?.dnsServers?.mapNotNull { it.hostAddress }.orEmpty()
    return DeviceNetworkInfo(
      isConnected = true,
      transportLabel = transport,
      hasInternetCapability = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true,
      isValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
      isVpnActive = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true,
      isMetered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == false,
      localDnsServers = dnsServers,
      linkInterface = linkProps?.interfaceName,
    )
  }

  fun analyzeNetwork(context: Context, rawUrl: String): Result<NetworkAnalysisResult> {
    val startTotal = System.nanoTime()
    val url = validateTargetUrl(rawUrl).getOrElse { return Result.failure(it) }
    val deviceNetwork = inspectDeviceNetwork(context)
    val warnings = mutableListOf<String>()

    if (!deviceNetwork.isConnected) {
      return Result.failure(IllegalStateException("Device has no active network connection."))
    }
    if (url.userInfo != null) {
      warnings.add("URL contains embedded userinfo (${url.userInfo}) — common phishing obfuscation.")
    }

    val host = url.host
    val port = if (url.port != -1) url.port else url.defaultPort
    val scheme = url.protocol.lowercase(Locale.US)

    // 1. DNS lookup
    val dnsStart = System.nanoTime()
    val addresses =
      try {
        InetAddress.getAllByName(host).toList()
      } catch (e: Exception) {
        return Result.failure(IllegalStateException("DNS lookup failed for '$host': ${e.localizedMessage}"))
      }
    val dnsLookupMs = ((System.nanoTime() - dnsStart) / 1_000_000.0).roundToLong()
    val resolvedIps = addresses.mapNotNull { it.hostAddress }.distinct()
    val ipClassification = classifyAddresses(addresses)

    if (addresses.any { isBlockedAddress(it) }) {
      return Result.failure(
        SecurityException(
          "Blocked connection to private/local IP (${resolvedIps.joinToString()}) for safety."
        )
      )
    }

    if (addresses.size > 1) {
      warnings.add("Host resolves to ${addresses.size} IP addresses (typical for CDN / load balancers).")
    }
    if (scheme == "http") {
      warnings.add("Plain HTTP connection — traffic between your device and server is unencrypted.")
    }

    // 2. TCP Connect RTT
    val tcpStart = System.nanoTime()
    var tcpConnectMs: Long? = null
    try {
      Socket().use { socket ->
        socket.connect(InetSocketAddress(addresses.first(), port), SOCKET_TIMEOUT_MS)
      }
      tcpConnectMs = ((System.nanoTime() - tcpStart) / 1_000_000.0).roundToLong()
    } catch (e: Exception) {
      warnings.add("Direct TCP connect to port $port failed: ${e.localizedMessage ?: "timeout"}.")
    }

    // 3. TLS Handshake & Certificate Inspection (for HTTPS)
    var tlsHandshakeMs: Long? = null
    var tlsInfo: TlsCertificateInfo? = null
    if (scheme == "https" && tcpConnectMs != null) {
      val tlsStart = System.nanoTime()
      runCatching {
        val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
        (factory.createSocket(host, port) as SSLSocket).use { sslSocket ->
          sslSocket.soTimeout = SOCKET_TIMEOUT_MS
          sslSocket.startHandshake()
          tlsHandshakeMs = ((System.nanoTime() - tlsStart) / 1_000_000.0).roundToLong()
          val session = sslSocket.session
          val leaf = session.peerCertificates.firstOrNull() as? X509Certificate
          if (leaf != null) {
            val now = System.currentTimeMillis()
            val notBefore = leaf.notBefore.time
            val notAfter = leaf.notAfter.time
            val validNow = now in notBefore..notAfter
            val daysLeft = (notAfter - now) / (1000L * 60L * 60L * 24L)
            val fmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
            tlsInfo =
              TlsCertificateInfo(
                protocol = session.protocol,
                cipherSuite = session.cipherSuite,
                subject = leaf.subjectX500Principal.name,
                issuer = leaf.issuerX500Principal.name,
                validFrom = fmt.format(Date(notBefore)),
                validUntil = fmt.format(Date(notAfter)),
                isCurrentlyValid = validNow,
                daysUntilExpiry = daysLeft,
              )
            if (!validNow) {
              warnings.add("TLS certificate is expired or not yet valid.")
            } else if (daysLeft in 0..14) {
              warnings.add("TLS certificate expires soon ($daysLeft days left).")
            }
          }
        }
      }.onFailure { err ->
        warnings.add("TLS handshake inspection failed: ${err.localizedMessage ?: "certificate error"}.")
      }
    }

    // 4. Trace HTTP redirects hop-by-hop (HEAD first, fallback to lightweight GET)
    val hops = mutableListOf<NetworkHop>()
    var currentUrl = url
    var finalHeaders: List<Pair<String, String>> = emptyList()
    var finalStatusCode: Int? = null
    var finalContentType: String? = null
    var finalContentLength: Long? = null
    var httpTtfbMs: Long? = null

    for (hopIndex in 1..MAX_REDIRECTS + 1) {
      // SSRF check on every hop
      val hopAddrs = runCatching { InetAddress.getAllByName(currentUrl.host).toList() }.getOrDefault(emptyList())
      if (hopAddrs.any { isBlockedAddress(it) }) {
        warnings.add("Redirect hop #$hopIndex to private/local host '${currentUrl.host}' was blocked.")
        break
      }

      val hopStart = System.nanoTime()
      val conn =
        (currentUrl.openConnection() as HttpURLConnection).apply {
          instanceFollowRedirects = false
          connectTimeout = CONNECT_TIMEOUT_MS
          readTimeout = READ_TIMEOUT_MS
          requestMethod = if (hopIndex == 1) "HEAD" else "GET"
          setRequestProperty("User-Agent", USER_AGENT)
          setRequestProperty("Accept-Encoding", "identity")
          useCaches = false
        }

      try {
        var code = conn.responseCode
        var msg = conn.responseMessage ?: ""
        // Some servers reject HEAD with 405/403 — retry with GET
        if (conn.requestMethod == "HEAD" && (code == 405 || code == 403 || code == 501)) {
          conn.disconnect()
          val getConn =
            (currentUrl.openConnection() as HttpURLConnection).apply {
              instanceFollowRedirects = false
              connectTimeout = CONNECT_TIMEOUT_MS
              readTimeout = READ_TIMEOUT_MS
              requestMethod = "GET"
              setRequestProperty("User-Agent", USER_AGENT)
              setRequestProperty("Accept-Encoding", "identity")
              useCaches = false
            }
          try {
            code = getConn.responseCode
            msg = getConn.responseMessage ?: ""
            val hopMs = ((System.nanoTime() - hopStart) / 1_000_000.0).roundToLong()
            if (httpTtfbMs == null) httpTtfbMs = hopMs
            val location = getConn.getHeaderField("Location")
            val nextUrl = if (!location.isNullOrBlank()) runCatching { URL(currentUrl, location) }.getOrNull() else null
            val downgrade =
              currentUrl.protocol.equals("https", true) &&
                nextUrl?.protocol.equals("http", true)
            hops.add(
              NetworkHop(
                hopNumber = hopIndex,
                url = currentUrl.toString(),
                statusCode = code,
                statusMessage = msg,
                location = nextUrl?.toString() ?: location,
                protocolDowngraded = downgrade,
                latencyMs = hopMs,
              )
            )
            finalHeaders = extractHeaders(getConn)
            finalStatusCode = code
            finalContentType = getConn.contentType
            finalContentLength = getConn.contentLengthLong.takeIf { it >= 0 }
            if (downgrade) warnings.add("Unsafe HTTPS -> HTTP downgrade detected at hop #$hopIndex.")
            if (code in 300..399 && nextUrl != null && hopIndex <= MAX_REDIRECTS) {
              if (nextUrl.protocol.lowercase(Locale.US) !in setOf("http", "https")) {
                warnings.add("Redirect to non-HTTP scheme '${nextUrl.protocol}' stopped.")
                break
              }
              currentUrl = nextUrl
              continue
            }
            break
          } finally {
            getConn.disconnect()
          }
        } else {
          val hopMs = ((System.nanoTime() - hopStart) / 1_000_000.0).roundToLong()
          if (httpTtfbMs == null) httpTtfbMs = hopMs
          val location = conn.getHeaderField("Location")
          val nextUrl = if (!location.isNullOrBlank()) runCatching { URL(currentUrl, location) }.getOrNull() else null
          val downgrade =
            currentUrl.protocol.equals("https", true) &&
              nextUrl?.protocol.equals("http", true)
          hops.add(
            NetworkHop(
              hopNumber = hopIndex,
              url = currentUrl.toString(),
              statusCode = code,
              statusMessage = msg,
              location = nextUrl?.toString() ?: location,
              protocolDowngraded = downgrade,
              latencyMs = hopMs,
            )
          )
          finalHeaders = extractHeaders(conn)
          finalStatusCode = code
          finalContentType = conn.contentType
          finalContentLength = conn.contentLengthLong.takeIf { it >= 0 }
          if (downgrade) warnings.add("Unsafe HTTPS -> HTTP downgrade detected at hop #$hopIndex.")
          if (code in 300..399 && nextUrl != null && hopIndex <= MAX_REDIRECTS) {
            if (nextUrl.protocol.lowercase(Locale.US) !in setOf("http", "https")) {
              warnings.add("Redirect to non-HTTP scheme '${nextUrl.protocol}' stopped.")
              break
            }
            currentUrl = nextUrl
            continue
          }
          break
        }
      } catch (e: Exception) {
        warnings.add("HTTP request error at hop #$hopIndex: ${e.localizedMessage ?: "connection failed"}.")
        break
      } finally {
        conn.disconnect()
      }
    }

    if (hops.size > 1) {
      warnings.add("URL redirects across ${hops.size} hops before reaching '${currentUrl.host}'.")
    }

    val lowerHeaderNames = finalHeaders.map { it.first.lowercase(Locale.US) }.toSet()
    val presentSec = SECURITY_HEADERS.filter { it in lowerHeaderNames }
    val missingSec = SECURITY_HEADERS.filterNot { it in lowerHeaderNames }

    val totalMs = ((System.nanoTime() - startTotal) / 1_000_000.0).roundToLong()

    return Result.success(
      NetworkAnalysisResult(
        targetUrl = url.toString(),
        finalUrl = currentUrl.toString(),
        host = host,
        port = port,
        scheme = scheme,
        deviceNetwork = deviceNetwork,
        resolvedIps = resolvedIps,
        ipClassification = ipClassification,
        dnsLookupMs = dnsLookupMs,
        tcpConnectMs = tcpConnectMs,
        tlsHandshakeMs = tlsHandshakeMs,
        httpTtfbMs = httpTtfbMs,
        totalMs = totalMs,
        tlsInfo = tlsInfo,
        redirectChain = hops,
        responseHeaders = finalHeaders,
        securityHeadersPresent = presentSec,
        securityHeadersMissing = missingSec,
        statusCode = finalStatusCode,
        contentType = finalContentType,
        contentLengthBytes = finalContentLength,
        warnings = warnings,
      )
    )
  }

  fun fetchSourceWithCurl(rawUrl: String): Result<CurlFetchResult> {
    val start = System.nanoTime()
    var currentUrl = validateTargetUrl(rawUrl).getOrElse { return Result.failure(it) }
    val warnings = mutableListOf<String>()

    for (hop in 0..MAX_REDIRECTS) {
      val addresses =
        try {
          InetAddress.getAllByName(currentUrl.host).toList()
        } catch (e: Exception) {
          return Result.failure(
            IllegalStateException("DNS resolution failed for '${currentUrl.host}': ${e.localizedMessage}")
          )
        }
      if (addresses.any { isBlockedAddress(it) }) {
        return Result.failure(
          SecurityException("Blocked fetch to private/local address (${currentUrl.host}) for safety.")
        )
      }

      val conn =
        (currentUrl.openConnection() as HttpURLConnection).apply {
          instanceFollowRedirects = false
          connectTimeout = CONNECT_TIMEOUT_MS
          readTimeout = READ_TIMEOUT_MS
          requestMethod = "GET"
          setRequestProperty("User-Agent", USER_AGENT)
          setRequestProperty("Accept", "text/html,application/xhtml+xml,text/plain,*/*;q=0.5")
          setRequestProperty("Accept-Encoding", "identity")
          useCaches = false
        }

      try {
        val code = conn.responseCode
        val message = conn.responseMessage ?: ""
        if (code in 300..399) {
          val location = conn.getHeaderField("Location")
          if (!location.isNullOrBlank() && hop < MAX_REDIRECTS) {
            val nextUrl = runCatching { URL(currentUrl, location) }.getOrNull()
              ?: return Result.failure(IllegalStateException("Malformed redirect location: $location"))
            val nextScheme = nextUrl.protocol.lowercase(Locale.US)
            if (nextScheme !in setOf("http", "https")) {
              return Result.failure(IllegalStateException("Refused redirect to unsupported scheme: $nextScheme"))
            }
            if (currentUrl.protocol.equals("https", true) && nextScheme == "http") {
              warnings.add("Redirect downgraded from HTTPS to plain HTTP.")
            }
            currentUrl = nextUrl
            continue
          }
        }

        val headers = extractHeaders(conn)
        val contentType = conn.contentType ?: "text/plain"
        val stream =
          try {
            if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
          } catch (_: Exception) {
            null
          }

        val out = ByteArrayOutputStream()
        var truncated = false
        if (stream != null) {
          stream.use { input ->
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
              val read = input.read(buffer)
              if (read == -1) break
              val remaining = MAX_BODY_BYTES - total
              if (read > remaining) {
                out.write(buffer, 0, remaining)
                total += remaining
                truncated = true
                break
              }
              out.write(buffer, 0, read)
              total += read
            }
          }
        }

        val bytes = out.toByteArray()
        val charset = parseCharset(contentType)
        val bodyText = String(bytes, charset)

        // Passive phishing indicators inside fetched source (never executed!)
        val lowerBody = bodyText.lowercase(Locale.US)
        if (lowerBody.contains("type=\"password\"") || lowerBody.contains("type='password'")) {
          warnings.add("Source contains a password input field — verify domain before entering credentials.")
        }
        if (lowerBody.contains("eval(") || lowerBody.contains("atob(")) {
          warnings.add("Source uses dynamic decoding/execution patterns (eval/atob) commonly seen in obfuscated pages.")
        }
        if (lowerBody.contains("<meta") && lowerBody.contains("http-equiv") && lowerBody.contains("refresh")) {
          warnings.add("Source contains a meta-refresh redirect tag.")
        }
        if (lowerBody.contains("window.location")) {
          warnings.add("Source references window.location redirection logic.")
        }
        if (lowerBody.contains("<form")) {
          warnings.add("Source contains an HTML <form> element — inspect its action URL carefully.")
        }
        if (truncated) {
          warnings.add("Response exceeded 512 KB and was safely truncated.")
        }

        val elapsedMs = ((System.nanoTime() - start) / 1_000_000.0).roundToLong()
        val sanitizedHost =
          currentUrl.host.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)
            .ifBlank { "site" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "phishguard_source_${sanitizedHost}_$stamp.txt"

        return Result.success(
          CurlFetchResult(
            url = rawUrl.trim(),
            finalUrl = currentUrl.toString(),
            statusCode = code,
            statusMessage = message,
            contentType = contentType,
            byteCount = bytes.size,
            truncated = truncated,
            elapsedMs = elapsedMs,
            headers = headers,
            bodyText = bodyText,
            suggestedFileName = fileName,
            warnings = warnings,
          )
        )
      } catch (e: Exception) {
        return Result.failure(
          IllegalStateException("cURL fetch failed: ${e.localizedMessage ?: "connection error"}")
        )
      } finally {
        conn.disconnect()
      }
    }

    return Result.failure(IllegalStateException("Too many redirects (exceeded $MAX_REDIRECTS hops)."))
  }

  private fun extractHeaders(conn: HttpURLConnection): List<Pair<String, String>> {
    val result = mutableListOf<Pair<String, String>>()
    var idx = 0
    while (true) {
      val key = conn.getHeaderFieldKey(idx)
      val value = conn.getHeaderField(idx)
      if (key == null && value == null) break
      if (key != null && value != null) {
        result.add(key to value)
      }
      idx++
    }
    return result
  }

  private fun parseCharset(contentType: String): Charset {
    val match = Regex("charset=([A-Za-z0-9_\\-]+)", RegexOption.IGNORE_CASE).find(contentType)
    val name = match?.groupValues?.getOrNull(1)
    return if (name != null) runCatching { Charset.forName(name) }.getOrDefault(Charsets.UTF_8)
    else Charsets.UTF_8
  }

  fun sharePlainTextFile(context: Context, fetch: CurlFetchResult): Result<Unit> = runCatching {
    val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
    val outFile = File(reportsDir, fetch.suggestedFileName)
    outFile.writeText(fetch.toPlainTextExport(), Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val shareIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "PhishGuard Source Capture: ${fetch.finalUrl}")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(shareIntent, "Share Plain-Text Source"))
  }
}
