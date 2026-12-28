package com.example

import com.example.engine.NetworkAndCurlEngine
import com.example.model.CurlFetchResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkAndCurlEngineTest {

  @Test
  fun validateTargetUrl_normalizesMissingScheme() {
    val result = NetworkAndCurlEngine.validateTargetUrl("example.com")
    assertTrue(result.isSuccess)
    assertEquals("https://example.com", result.getOrThrow().toString())
  }

  @Test
  fun validateTargetUrl_rejectsUnsafeSchemes() {
    assertTrue(NetworkAndCurlEngine.validateTargetUrl("file:///etc/passwd").isFailure)
    assertTrue(NetworkAndCurlEngine.validateTargetUrl("javascript:alert(1)").isFailure)
    assertTrue(NetworkAndCurlEngine.validateTargetUrl("ftp://example.com").isFailure)
    assertTrue(NetworkAndCurlEngine.validateTargetUrl("   ").isFailure)
  }

  @Test
  fun fetchSourceWithCurl_blocksLoopbackAndPrivateIps() {
    assertTrue(NetworkAndCurlEngine.fetchSourceWithCurl("http://127.0.0.1").isFailure)
    assertTrue(NetworkAndCurlEngine.fetchSourceWithCurl("http://localhost:8080").isFailure)
    assertTrue(NetworkAndCurlEngine.fetchSourceWithCurl("http://192.168.1.1").isFailure)
    assertTrue(NetworkAndCurlEngine.fetchSourceWithCurl("http://169.254.169.254").isFailure)
  }

  @Test
  fun curlFetchResult_formatsPlainTextExportWithHeadersAndBody() {
    val sample =
      CurlFetchResult(
        url = "https://example.com",
        finalUrl = "https://example.com/",
        statusCode = 200,
        statusMessage = "OK",
        contentType = "text/html; charset=utf-8",
        byteCount = 26,
        truncated = false,
        elapsedMs = 142,
        headers = listOf("Server" to "ECS", "X-Frame-Options" to "DENY"),
        bodyText = "<html><body>Hello</body></html>",
        suggestedFileName = "phishguard_source_example_com.txt",
        warnings = listOf("Test observation"),
      )
    val exported = sample.toPlainTextExport()
    assertTrue(exported.contains("PHISHGUARD - PLAIN-TEXT SOURCE CAPTURE"))
    assertTrue(exported.contains("HTTP Status : 200 OK"))
    assertTrue(exported.contains("X-Frame-Options: DENY"))
    assertTrue(exported.contains("<html><body>Hello</body></html>"))
    assertTrue(exported.contains("Test observation"))
  }
}
