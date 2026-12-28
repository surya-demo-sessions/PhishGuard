package com.example.engine

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.model.IncidentReportData
import com.example.model.IndicatorSeverity
import com.example.model.RiskLevel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exports a comprehensive, branded PHISHGUARD Phishing Incident Report PDF
 * detailing how the attack likely happened, timeline evidence, exposure assessment,
 * and prioritized recovery checklist.
 */
object IncidentPdfGenerator {
  private const val PAGE_WIDTH = 595 // A4 width (pt)
  private const val PAGE_HEIGHT = 842 // A4 height (pt)
  private const val MARGIN = 38f
  private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

  fun generateAndShare(context: Context, report: IncidentReportData): Result<File> {
    return runCatching {
      val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
      val fileName = "PHISHGUARD_Incident_${report.referenceId}.pdf"
      val file = File(reportsDir, fileName)

      val document = PdfDocument()
      var pageNumber = 1
      var page =
        document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas = page.canvas
      var y = drawHeader(canvas, report)

      fun ensureSpace(needed: Float) {
        if (y + needed > PAGE_HEIGHT - 54f) {
          drawFooter(canvas, report.referenceId, pageNumber)
          document.finishPage(page)
          pageNumber += 1
          page =
            document.startPage(
              PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
          canvas = page.canvas
          y = MARGIN + 8f
        }
      }

      // 1. Severity & Case Summary Card
      ensureSpace(96f)
      y = drawSeverityBanner(canvas, report, y)

      // 2. Case Information Grid
      ensureSpace(120f)
      y = drawSectionTitle(canvas, "1. INCIDENT & REPORTER DETAILS", y)
      val reporter = report.input.victimName.trim().ifEmpty { "Not specified (Anonymous)" }
      val contact = report.input.contactInfo.trim().ifEmpty { "Not specified" }
      val dateStr =
        report.input.incidentDateText.trim().ifEmpty {
          SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            .format(Date(report.generatedAtMillis))
        }
      val sender = report.input.senderOrSource.trim().ifEmpty { "Unknown / Unverified" }

      y = drawKeyValue(canvas, "Reporter Name", reporter, y)
      y = drawKeyValue(canvas, "Contact Info", contact, y)
      y = drawKeyValue(canvas, "Incident Date/Time", dateStr, y)
      y = drawKeyValue(canvas, "Entry Channel", report.input.channel.label, y)
      y = drawKeyValue(canvas, "Sender / Source", sender, y)
      y = drawKeyValue(canvas, "User Action", report.input.interaction.label, y)
      if (report.input.financialLossText.isNotBlank()) {
        y = drawKeyValue(canvas, "Reported Loss", report.input.financialLossText.trim(), y)
      }
      y += 8f

      // 3. Executive Summary ("What Happened")
      ensureSpace(90f)
      y = drawSectionTitle(canvas, "2. EXECUTIVE SUMMARY — WHAT HAPPENED", y)
      y =
        drawWrappedText(
          canvas,
          report.executiveSummary,
          MARGIN,
          y,
          CONTENT_WIDTH,
          9.8f,
          Color.parseColor("#1E293B"),
          false,
        )
      y += 12f

      // 4. Step-by-Step "How It Happened" Timeline
      ensureSpace(70f)
      y = drawSectionTitle(canvas, "3. HOW THE ATTACK HAPPENED (STEP-BY-STEP TIMELINE)", y)
      report.howItHappenedSteps.forEach { step ->
        val detailHeight = estimateWrappedHeight(step.detail, CONTENT_WIDTH - 46f, 9.2f)
        ensureSpace(34f + detailHeight)
        val badgeColor = severityColorInt(step.severity)

        // Number circle
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor }
        canvas.drawCircle(MARGIN + 11f, y + 8f, 10f, circlePaint)
        val numPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
          }
        canvas.drawText("${step.stepNumber}", MARGIN + 11f, y + 11.5f, numPaint)

        // Phase & Title
        val phasePaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgeColor
            textSize = 8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
          }
        canvas.drawText(step.phase, MARGIN + 30f, y + 4f, phasePaint)

        val titleY =
          drawWrappedText(
            canvas,
            step.title,
            MARGIN + 30f,
            y + 16f,
            CONTENT_WIDTH - 32f,
            10f,
            Color.parseColor("#0F172A"),
            true,
          )
        val endY =
          drawWrappedText(
            canvas,
            step.detail,
            MARGIN + 30f,
            titleY + 1f,
            CONTENT_WIDTH - 32f,
            9.2f,
            Color.parseColor("#475569"),
            false,
          )

        // Connector line
        if (step.stepNumber < report.howItHappenedSteps.size) {
          canvas.drawLine(
            MARGIN + 11f,
            y + 20f,
            MARGIN + 11f,
            endY + 4f,
            Paint().apply {
              color = Color.parseColor("#CBD5E1")
              strokeWidth = 1.2f
            },
          )
        }
        y = endY + 10f
      }

      // 5. Technical Evidence (URL & Message)
      ensureSpace(95f)
      y = drawSectionTitle(canvas, "4. TECHNICAL EVIDENCE & ANALYSIS", y)
      val urlDisplay =
        report.input.suspiciousUrl.trim().ifEmpty { "No URL supplied by reporter" }
      y = drawKeyValue(canvas, "Suspicious URL", urlDisplay.take(220), y)
      y =
        drawKeyValue(
          canvas,
          "URL Risk Score",
          "${report.urlAnalysis.riskScore}/100 (${report.urlAnalysis.riskLevel.label})  •  ML Confidence: ${report.urlAnalysis.mlPrediction.confidencePercent}%",
          y,
        )
      if (!report.urlAnalysis.parsedUrl.isMalformed) {
        y =
          drawKeyValue(
            canvas,
            "Parsed Domain",
            "${report.urlAnalysis.parsedUrl.registeredDomain}  •  Protocol: ${if (report.urlAnalysis.parsedUrl.isHttps) "HTTPS (TLS)" else "HTTP (Unencrypted)"}",
            y,
          )
      }
      report.urlAnalysis.brandFinding?.let { bf ->
        y =
          drawKeyValue(
            canvas,
            "Brand Check",
            "${bf.brandName} — ${bf.findingType.label} (Official: ${bf.officialDomain})",
            y,
          )
      }
      if (report.urlAnalysis.indicators.isNotEmpty()) {
        val topList =
          report.urlAnalysis.indicators.take(6).joinToString(" | ") { "${it.title} (+${it.points})" }
        y = drawKeyValue(canvas, "Key Red Flags", topList, y)
      }
      if (report.messageAnalysis != null && report.input.originalMessage.isNotBlank()) {
        ensureSpace(50f)
        y =
          drawKeyValue(
            canvas,
            "Message Score",
            "${report.messageAnalysis.riskScore}/100 (${report.messageAnalysis.riskLevel.label})",
            y,
          )
        y =
          drawKeyValue(
            canvas,
            "Submitted Message",
            "\"${report.input.originalMessage.trim().take(280)}\"",
            y,
          )
      }
      y += 8f

      // 6. Exposure Assessment
      ensureSpace(64f)
      y = drawSectionTitle(canvas, "5. EXPOSURE & IMPACT ASSESSMENT", y)
      y =
        drawWrappedText(
          canvas,
          report.exposureAssessment,
          MARGIN,
          y,
          CONTENT_WIDTH,
          9.5f,
          Color.parseColor("#1E293B"),
          false,
        )
      y += 10f

      // 7. Immediate Recovery Checklist
      ensureSpace(60f)
      y = drawSectionTitle(canvas, "6. IMMEDIATE RECOVERY CHECKLIST", y)
      report.immediateActionChecklist.forEach { action ->
        val estH = estimateWrappedHeight(action, CONTENT_WIDTH - 22f, 9.4f)
        ensureSpace(estH + 10f)
        val boxRect = RectF(MARGIN + 2f, y - 7f, MARGIN + 11f, y + 2f)
        canvas.drawRect(
          boxRect,
          Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = Color.parseColor("#DC2626")
          },
        )
        y =
          drawWrappedText(
            canvas,
            action,
            MARGIN + 19f,
            y,
            CONTENT_WIDTH - 19f,
            9.4f,
            Color.parseColor("#0F172A"),
            false,
          ) + 5f
      }
      y += 6f

      // 8. Future Prevention Recommendations
      ensureSpace(55f)
      y = drawSectionTitle(canvas, "7. FUTURE PREVENTION TIPS", y)
      report.preventionRecommendations.forEach { tip ->
        ensureSpace(28f)
        y =
          drawWrappedText(
            canvas,
            "•  $tip",
            MARGIN + 4f,
            y,
            CONTENT_WIDTH - 4f,
            9.2f,
            Color.parseColor("#334155"),
            false,
          ) + 4f
      }

      // Disclaimer box
      ensureSpace(62f)
      y += 8f
      val disclaimerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 48f)
      canvas.drawRoundRect(
        disclaimerRect,
        8f,
        8f,
        Paint().apply { color = Color.parseColor("#F1F5F9") },
      )
      drawWrappedText(
        canvas,
        report.forensicDisclaimer,
        MARGIN + 10f,
        y + 14f,
        CONTENT_WIDTH - 20f,
        8.2f,
        Color.parseColor("#475569"),
        false,
      )

      drawFooter(canvas, report.referenceId, pageNumber)
      document.finishPage(page)

      FileOutputStream(file).use { out -> document.writeTo(out) }
      document.close()

      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "application/pdf"
          putExtra(Intent.EXTRA_STREAM, uri)
          putExtra(Intent.EXTRA_SUBJECT, "PHISHGUARD Incident Report — ${report.referenceId}")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      val chooser =
        Intent.createChooser(shareIntent, "Export PHISHGUARD Incident PDF").apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(chooser)
      file
    }
  }

  private fun drawHeader(canvas: Canvas, report: IncidentReportData): Float {
    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 110f, Paint().apply { color = Color.parseColor("#070D1B") })
    canvas.drawRect(0f, 106f, PAGE_WIDTH.toFloat(), 110f, Paint().apply { color = Color.parseColor("#EF4444") })

    val brandPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 21f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText("PHISHGUARD", MARGIN, 44f, brandPaint)

    val subPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FCA5A5")
        textSize = 11f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText("PHISHING INCIDENT & ATTACK RECONSTRUCTION REPORT", MARGIN, 62f, subPaint)

    val genDate =
      SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(report.generatedAtMillis))
    val metaPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textSize = 9.2f
      }
    canvas.drawText("Reference: ${report.referenceId}   |   Generated: $genDate", MARGIN, 86f, metaPaint)
    return 128f
  }

  private fun drawSeverityBanner(canvas: Canvas, report: IncidentReportData, startY: Float): Float {
    val (bgHex, borderHex, label) =
      when (report.overallSeverity) {
        RiskLevel.HIGH -> Triple("#FEF2F2", "#DC2626", "HIGH SEVERITY INCIDENT")
        RiskLevel.MEDIUM -> Triple("#FFFBEB", "#D97706", "MEDIUM SEVERITY INCIDENT")
        RiskLevel.LOW -> Triple("#ECFDF5", "#16A34A", "LOW EXPOSURE INCIDENT")
      }
    val rect = RectF(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + 72f)
    canvas.drawRoundRect(rect, 10f, 10f, Paint().apply { color = Color.parseColor(bgHex) })
    canvas.drawRoundRect(
      rect,
      10f,
      10f,
      Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        color = Color.parseColor(borderHex)
      },
    )

    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor(borderHex)
        textSize = 13.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText(label, MARGIN + 16f, startY + 28f, titlePaint)

    val descPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#334155")
        textSize = 9.5f
      }
    canvas.drawText(
      "Channel: ${report.input.channel.label}   •   Action: ${report.input.interaction.label}   •   URL Score: ${report.urlAnalysis.riskScore}/100",
      MARGIN + 16f,
      startY + 48f,
      descPaint,
    )
    return startY + 92f
  }

  private fun drawSectionTitle(canvas: Canvas, title: String, y: Float): Float {
    val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0284C7")
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText(title, MARGIN, y + 10f, paint)
    canvas.drawLine(
      MARGIN,
      y + 15f,
      PAGE_WIDTH - MARGIN,
      y + 15f,
      Paint().apply {
        color = Color.parseColor("#CBD5E1")
        strokeWidth = 0.9f
      },
    )
    return y + 29f
  }

  private fun drawKeyValue(canvas: Canvas, key: String, value: String, y: Float): Float {
    val kPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#475569")
        textSize = 9.2f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText(key, MARGIN, y, kPaint)
    return drawWrappedText(
      canvas,
      value,
      MARGIN + 124f,
      y,
      CONTENT_WIDTH - 124f,
      9.2f,
      Color.parseColor("#0F172A"),
      false,
    ) + 4f
  }

  private fun severityColorInt(severity: IndicatorSeverity): Int =
    when (severity) {
      IndicatorSeverity.CRITICAL, IndicatorSeverity.HIGH -> Color.parseColor("#DC2626")
      IndicatorSeverity.MEDIUM -> Color.parseColor("#D97706")
      IndicatorSeverity.LOW -> Color.parseColor("#0284C7")
      IndicatorSeverity.INFO -> Color.parseColor("#475569")
    }

  private fun estimateWrappedHeight(text: String, maxWidth: Float, textSize: Float): Float {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.textSize = textSize }
    val words = text.split(" ")
    var line = ""
    var lines = 1
    for (word in words) {
      val candidate = if (line.isEmpty()) word else "$line $word"
      if (paint.measureText(candidate) <= maxWidth) line = candidate
      else {
        lines += 1
        line = word
      }
    }
    return lines * textSize * 1.4f
  }

  private fun drawWrappedText(
    canvas: Canvas,
    text: String,
    x: Float,
    startY: Float,
    maxWidth: Float,
    textSize: Float,
    color: Int,
    bold: Boolean,
  ): Float {
    val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = textSize
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
      }
    val words = text.replace("\n", " ").split(" ")
    var line = ""
    var y = startY
    val lineHeight = textSize * 1.38f
    for (word in words) {
      val testLine = if (line.isEmpty()) word else "$line $word"
      if (paint.measureText(testLine) <= maxWidth) {
        line = testLine
      } else {
        canvas.drawText(line, x, y, paint)
        y += lineHeight
        line = word
      }
    }
    if (line.isNotEmpty()) {
      canvas.drawText(line, x, y, paint)
      y += lineHeight
    }
    return y
  }

  private fun drawFooter(canvas: Canvas, refId: String, pageNumber: Int) {
    canvas.drawLine(
      MARGIN,
      PAGE_HEIGHT - 36f,
      PAGE_WIDTH - MARGIN,
      PAGE_HEIGHT - 36f,
      Paint().apply {
        color = Color.parseColor("#E2E8F0")
        strokeWidth = 0.8f
      },
    )
    val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textSize = 8.2f
      }
    canvas.drawText("PHISHGUARD Incident Report ($refId)  •  Generated offline on-device", MARGIN, PAGE_HEIGHT - 22f, paint)
    canvas.drawText("Page $pageNumber", PAGE_WIDTH - MARGIN - 34f, PAGE_HEIGHT - 22f, paint)
  }
}
