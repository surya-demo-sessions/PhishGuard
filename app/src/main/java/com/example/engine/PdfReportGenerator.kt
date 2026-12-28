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
import com.example.model.RiskLevel
import com.example.model.UrlScanResult
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates branded PHISHGUARD PDF security assessment reports locally using
 * Android's native PdfDocument API, saved to cacheDir/reports/ and shared via FileProvider.
 */
object PdfReportGenerator {
  private const val PAGE_WIDTH = 595 // A4 width in PostScript points
  private const val PAGE_HEIGHT = 842 // A4 height in PostScript points
  private const val MARGIN = 40f

  fun generateAndShare(context: Context, result: UrlScanResult): Result<File> {
    return runCatching {
      val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
      val safeTimestamp =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(result.scannedAtMillis))
      val file = File(reportsDir, "PHISHGUARD_Report_$safeTimestamp.pdf")

      val document = PdfDocument()
      var pageNumber = 1
      var page =
        document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      var canvas = page.canvas
      var y = drawHeader(canvas, result)

      fun ensureSpace(needed: Float) {
        if (y + needed > PAGE_HEIGHT - 56f) {
          drawFooter(canvas, pageNumber)
          document.finishPage(page)
          pageNumber += 1
          page =
            document.startPage(
              PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
          canvas = page.canvas
          y = MARGIN + 10f
        }
      }

      // Risk Summary Box
      ensureSpace(98f)
      y = drawRiskSummaryCard(canvas, result, y)

      // Engine Comparison & Reputation
      ensureSpace(88f)
      y = drawSectionTitle(canvas, "ASSESSMENT METADATA & REPUTATION", y)
      y =
        drawKeyValue(
          canvas,
          "Rule-Based Engine",
          "${result.riskScore}/100 (${result.riskLevel.label})",
          y,
        )
      y =
        drawKeyValue(
          canvas,
          "On-Device ML Model",
          "${result.mlPrediction.confidencePercent}% structural confidence (${result.mlPrediction.predictedLevel.label})",
          y,
        )
      y =
        drawKeyValue(
          canvas,
          "Threat Intelligence",
          "${result.reputation.statusLabel} — ${result.reputation.source}",
          y,
        )
      y = drawKeyValue(canvas, "Brand Check", result.brandFinding?.let { "${it.brandName} — ${it.findingType.label}" } ?: "No brand impersonation pattern matched", y)
      y += 10f

      // Warning Indicators
      ensureSpace(48f)
      y = drawSectionTitle(canvas, "IDENTIFIED INDICATORS (${result.indicators.size})", y)
      if (result.indicators.isEmpty()) {
        y =
          drawWrappedText(
            canvas,
            "No major heuristic warning signs were triggered. Remember: Low Risk does not guarantee a website is safe.",
            MARGIN,
            y,
            PAGE_WIDTH - MARGIN * 2,
            10f,
            Color.parseColor("#334155"),
            false,
          )
        y += 8f
      } else {
        result.indicators.forEach { ind ->
          ensureSpace(64f)
          val titleLine = "[${ind.severity.label.uppercase()}  +${ind.points} pts]  ${ind.title}"
          y =
            drawWrappedText(
              canvas,
              titleLine,
              MARGIN,
              y,
              PAGE_WIDTH - MARGIN * 2,
              10.5f,
              Color.parseColor("#0F172A"),
              true,
            )
          y =
            drawWrappedText(
              canvas,
              ind.explanation,
              MARGIN + 10f,
              y + 2f,
              PAGE_WIDTH - MARGIN * 2 - 10f,
              9.5f,
              Color.parseColor("#475569"),
              false,
            )
          y += 10f
        }
      }

      // Precautions
      ensureSpace(50f)
      y = drawSectionTitle(canvas, "RECOMMENDED SAFETY PRECAUTIONS", y)
      result.precautions.forEach { tip ->
        ensureSpace(34f)
        y =
          drawWrappedText(
            canvas,
            "•  $tip",
            MARGIN + 6f,
            y,
            PAGE_WIDTH - MARGIN * 2 - 6f,
            9.8f,
            Color.parseColor("#1E293B"),
            false,
          )
        y += 4f
      }

      // Disclaimer box
      ensureSpace(66f)
      y += 10f
      val disclaimerPaint = Paint().apply { color = Color.parseColor("#F1F5F9") }
      val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 48f)
      canvas.drawRoundRect(rect, 8f, 8f, disclaimerPaint)
      drawWrappedText(
        canvas,
        "DISCLAIMER: PHISHGUARD is an educational cybersecurity risk-assessment tool. Neither a Low Risk score nor HTTPS guarantees that a website is legitimate. Always verify sensitive login or payment requests directly through official channels.",
        MARGIN + 12f,
        y + 15f,
        PAGE_WIDTH - MARGIN * 2 - 24f,
        8.5f,
        Color.parseColor("#475569"),
        false,
      )

      drawFooter(canvas, pageNumber)
      document.finishPage(page)

      FileOutputStream(file).use { out -> document.writeTo(out) }
      document.close()

      val uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "application/pdf"
          putExtra(Intent.EXTRA_STREAM, uri)
          putExtra(Intent.EXTRA_SUBJECT, "PHISHGUARD Security Report — ${result.parsedUrl.host}")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      val chooser =
        Intent.createChooser(shareIntent, "Share PHISHGUARD PDF Report").apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(chooser)
      file
    }
  }

  private fun drawHeader(canvas: Canvas, result: UrlScanResult): Float {
    val bgPaint = Paint().apply { color = Color.parseColor("#070D1B") }
    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 112f, bgPaint)

    val accentPaint = Paint().apply { color = Color.parseColor("#38BDF8") }
    canvas.drawRect(0f, 108f, PAGE_WIDTH.toFloat(), 112f, accentPaint)

    val brandPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 22f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText("PHISHGUARD", MARGIN, 46f, brandPaint)

    val subPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38BDF8")
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    canvas.drawText("Intelligent Phishing Website Detection System  •  Security Report", MARGIN, 64f, subPaint)

    val dateStr =
      SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        .format(Date(result.scannedAtMillis))
    val metaPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textSize = 9.5f
      }
    canvas.drawText("Scanned: $dateStr   |   Source: ${result.sourceType.label}", MARGIN, 88f, metaPaint)

    return 132f
  }

  private fun drawRiskSummaryCard(canvas: Canvas, result: UrlScanResult, startY: Float): Float {
    val (bgHex, accentHex) =
      when (result.riskLevel) {
        RiskLevel.LOW -> "#ECFDF5" to "#16A34A"
        RiskLevel.MEDIUM -> "#FFFBEB" to "#D97706"
        RiskLevel.HIGH -> "#FEF2F2" to "#DC2626"
      }
    val cardRect = RectF(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + 86f)
    canvas.drawRoundRect(cardRect, 10f, 10f, Paint().apply { color = Color.parseColor(bgHex) })
    canvas.drawRoundRect(
      cardRect,
      10f,
      10f,
      Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        color = Color.parseColor(accentHex)
      },
    )

    val scorePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor(accentHex)
        textSize = 28f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText("${result.riskScore}/100", MARGIN + 16f, startY + 40f, scorePaint)

    val badgePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor(accentHex)
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText(result.riskLevel.label.uppercase(), MARGIN + 16f, startY + 62f, badgePaint)

    val urlLabelPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText("INSPECTED URL", MARGIN + 145f, startY + 26f, urlLabelPaint)
    drawWrappedText(
      canvas,
      result.parsedUrl.normalizedUrl.take(150),
      MARGIN + 145f,
      startY + 42f,
      PAGE_WIDTH - MARGIN * 2 - 160f,
      9.8f,
      Color.parseColor("#0F172A"),
      false,
    )

    return startY + 106f
  }

  private fun drawSectionTitle(canvas: Canvas, title: String, y: Float): Float {
    val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0284C7")
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText(title, MARGIN, y + 12f, paint)
    canvas.drawLine(
      MARGIN,
      y + 18f,
      PAGE_WIDTH - MARGIN,
      y + 18f,
      Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f },
    )
    return y + 32f
  }

  private fun drawKeyValue(canvas: Canvas, key: String, value: String, y: Float): Float {
    val kPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#475569")
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText(key, MARGIN, y, kPaint)
    return drawWrappedText(
      canvas,
      value,
      MARGIN + 132f,
      y,
      PAGE_WIDTH - MARGIN * 2 - 132f,
      9.5f,
      Color.parseColor("#0F172A"),
      false,
    ) + 6f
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
    val words = text.split(" ")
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

  private fun drawFooter(canvas: Canvas, pageNumber: Int) {
    val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textSize = 8.5f
      }
    canvas.drawLine(
      MARGIN,
      PAGE_HEIGHT - 36f,
      PAGE_WIDTH - MARGIN,
      PAGE_HEIGHT - 36f,
      Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 0.8f },
    )
    canvas.drawText(
      "Generated offline by PHISHGUARD  •  One Link Can Cost You Everything. Verify Before You Click.",
      MARGIN,
      PAGE_HEIGHT - 22f,
      paint,
    )
    canvas.drawText("Page $pageNumber", PAGE_WIDTH - MARGIN - 36f, PAGE_HEIGHT - 22f, paint)
  }
}
