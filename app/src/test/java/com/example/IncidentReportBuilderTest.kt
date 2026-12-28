package com.example

import com.example.engine.IncidentReportBuilder
import com.example.model.ExposedDataType
import com.example.model.IncidentEntryChannel
import com.example.model.IncidentReportInput
import com.example.model.RiskLevel
import com.example.model.UserInteractionLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IncidentReportBuilderTest {
  @Test
  fun highSeverityOtpIncidentProducesDetailedTimelineAndRecoverySteps() {
    val input =
      IncidentReportInput(
        victimName = "Test User",
        incidentDateText = "28 Dec 2026, 10:15 AM",
        suspiciousUrl = "http://paypa1-secure-verify.xyz/login?update=account",
        senderOrSource = "+91-90000-00000",
        originalMessage =
          "URGENT: Account suspended! Share your OTP now at http://paypa1-secure-verify.xyz/login",
        channel = IncidentEntryChannel.SMS,
        interaction = UserInteractionLevel.SHARED_OTP_PIN,
        exposedData = setOf(ExposedDataType.PASSWORD, ExposedDataType.OTP_PIN, ExposedDataType.BANK_CARD),
        financialLossText = "5000",
      )
    val report = IncidentReportBuilder.build(input)
    assertEquals(RiskLevel.HIGH, report.overallSeverity)
    assertEquals(6, report.howItHappenedSteps.size)
    assertTrue(report.executiveSummary.contains("PayPal"))
    assertTrue(report.howItHappenedSteps.last().detail.contains(report.referenceId))
    assertTrue(report.immediateActionChecklist.any { it.contains("bank", ignoreCase = true) })
  }

  @Test
  fun openedLinkOnlySafeFallbackHandlesEmptyUrl() {
    val input =
      IncidentReportInput(
        suspiciousUrl = "",
        channel = IncidentEntryChannel.EMAIL,
        interaction = UserInteractionLevel.OPENED_LINK,
      )
    val report = IncidentReportBuilder.build(input)
    assertEquals(6, report.howItHappenedSteps.size)
    assertTrue(report.referenceId.startsWith("PG-INC-"))
    assertTrue(report.forensicDisclaimer.contains("FORENSIC NOTE"))
  }
}
