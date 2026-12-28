package com.example

import com.example.engine.BrandDetector
import com.example.engine.MessageAnalyzer
import com.example.engine.PhishingDetector
import com.example.engine.UrlValidator
import com.example.model.BrandFindingType
import com.example.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhishGuardEngineTest {
  @Test
  fun officialHttpsDomainIsLowRisk() {
    val result = PhishingDetector.analyzeUrl("https://www.github.com/login")
    assertEquals(RiskLevel.LOW, result.riskLevel)
    assertEquals(BrandFindingType.OFFICIAL_MATCH, result.brandFinding?.findingType)
  }

  @Test
  fun homoglyphLookalikeIsHighRisk() {
    val result = PhishingDetector.analyzeUrl("http://paypa1-secure-verify.xyz/login?update=account")
    assertEquals(RiskLevel.HIGH, result.riskLevel)
    assertTrue(result.riskScore >= 60)
    assertTrue(result.mlPrediction.confidencePercent in 2..98)
  }

  @Test
  fun subdomainBrandImpersonationDetected() {
    val parsed = UrlValidator.parse("https://paypal.com.account-verify-alert.top/signin")
    assertFalse(parsed.isMalformed)
    assertEquals("account-verify-alert.top", parsed.registeredDomain)
    val brand = BrandDetector.analyze(parsed)
    assertNotNull(brand)
    assertEquals(BrandFindingType.SUBDOMAIN_IMPERSONATION, brand?.findingType)
  }

  @Test
  fun ipAddressUrlFlagged() {
    val result = PhishingDetector.analyzeUrl("http://198.51.100.42:8080/bank/verify-otp")
    assertTrue(result.parsedUrl.isIpAddress)
    assertTrue(result.riskScore >= 60)
  }

  @Test
  fun malformedAndEmptyInputsHandledSafely() {
    val empty = PhishingDetector.analyzeUrl("   ")
    assertTrue(empty.parsedUrl.isMalformed)
    assertEquals(RiskLevel.MEDIUM, empty.riskLevel)

    val bad = PhishingDetector.analyzeUrl("javascript:alert(1)")
    assertTrue(bad.parsedUrl.isMalformed)
  }

  @Test
  fun messageAnalyzerDetectsPhishingCuesAndExtractsUrl() {
    val msg =
      "URGENT: Your bank account will be suspended within 24 hours! Share your OTP at http://secure-login-sbi-kyc.click/update"
    val analysis = MessageAnalyzer.analyze(msg)
    assertEquals(RiskLevel.HIGH, analysis.riskLevel)
    assertTrue(analysis.extractedUrls.contains("http://secure-login-sbi-kyc.click/update"))
    assertTrue(analysis.findings.isNotEmpty())
  }
}
