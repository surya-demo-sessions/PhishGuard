package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ScanRecordEntity
import com.example.model.AnalyticsSummary
import com.example.model.IndicatorSeverity
import com.example.model.RiskLevel
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RiskHigh
import com.example.ui.theme.RiskHighBg
import com.example.ui.theme.RiskHighBorder
import com.example.ui.theme.RiskLow
import com.example.ui.theme.RiskLowBg
import com.example.ui.theme.RiskLowBorder
import com.example.ui.theme.RiskMedium
import com.example.ui.theme.RiskMediumBg
import com.example.ui.theme.RiskMediumBorder
import com.example.ui.theme.SpaceGroteskFontFamily

fun RiskLevel.accentColor(): Color =
  when (this) {
    RiskLevel.LOW -> RiskLow
    RiskLevel.MEDIUM -> RiskMedium
    RiskLevel.HIGH -> RiskHigh
  }

fun RiskLevel.containerColor(): Color =
  when (this) {
    RiskLevel.LOW -> RiskLowBg
    RiskLevel.MEDIUM -> RiskMediumBg
    RiskLevel.HIGH -> RiskHighBg
  }

fun RiskLevel.borderColor(): Color =
  when (this) {
    RiskLevel.LOW -> RiskLowBorder
    RiskLevel.MEDIUM -> RiskMediumBorder
    RiskLevel.HIGH -> RiskHighBorder
  }

fun IndicatorSeverity.accentColor(): Color =
  when (this) {
    IndicatorSeverity.CRITICAL -> RiskHigh
    IndicatorSeverity.HIGH -> RiskHigh.copy(alpha = 0.9f)
    IndicatorSeverity.MEDIUM -> RiskMedium
    IndicatorSeverity.LOW -> ElectricBlue
    IndicatorSeverity.INFO -> CyberTextSecondary
  }

@Composable
fun CyberCard(
  modifier: Modifier = Modifier,
  borderColor: Color = CyberBorder,
  containerColor: Color = CyberSurface,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
    tonalElevation = 0.dp,
    content = content,
  )
}

@Composable
fun RiskBadgePill(level: RiskLevel, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = level.containerColor(),
    border = BorderStroke(1.dp, level.borderColor()),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(level.accentColor()))
      Text(
        text = level.label.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = level.accentColor(),
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun AnimatedRiskGauge(
  score: Int,
  level: RiskLevel,
  modifier: Modifier = Modifier,
  size: Dp = 152.dp,
) {
  val animatedFraction by
    animateFloatAsState(
      targetValue = (score.coerceIn(0, 100)) / 100f,
      animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
      label = "risk_gauge_fraction",
    )
  val accent = level.accentColor()
  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
      val strokeWidth = 14.dp.toPx()
      val inset = strokeWidth / 2f
      val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
      val topLeft = Offset(inset, inset)
      // Background track
      drawArc(
        color = CyberSurfaceElevated,
        startAngle = 140f,
        sweepAngle = 260f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )
      // Active sweep
      drawArc(
        brush = Brush.sweepGradient(listOf(accent.copy(alpha = 0.7f), accent, accent)),
        startAngle = 140f,
        sweepAngle = 260f * animatedFraction,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "$score",
        fontFamily = SpaceGroteskFontFamily,
        fontSize = 40.sp,
        fontWeight = FontWeight.Bold,
        color = accent,
      )
      Text(
        text = "OUT OF 100",
        style = MaterialTheme.typography.labelSmall,
        color = CyberTextMuted,
      )
    }
  }
}

@Composable
fun RiskDistributionDonut(summary: AnalyticsSummary, modifier: Modifier = Modifier) {
  val total = summary.totalScans.coerceAtLeast(1).toFloat()
  val lowSweep = (summary.lowCount / total) * 360f
  val medSweep = (summary.mediumCount / total) * 360f
  val highSweep = (summary.highCount / total) * 360f

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    Box(modifier = Modifier.size(116.dp), contentAlignment = Alignment.Center) {
      Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
        val stroke = 16.dp.toPx()
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        if (summary.totalScans == 0) {
          drawArc(
            color = CyberSurfaceElevated,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke),
          )
        } else {
          var start = -90f
          listOf(lowSweep to RiskLow, medSweep to RiskMedium, highSweep to RiskHigh).forEach {
            (sweep, color) ->
            if (sweep > 0f) {
              drawArc(
                color = color,
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt),
              )
              start += sweep
            }
          }
        }
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "${summary.totalScans}",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 22.sp,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(text = "SCANS", style = MaterialTheme.typography.labelSmall, color = CyberTextMuted)
      }
    }

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      LegendRow("Low Risk (0–29)", summary.lowCount, RiskLow)
      LegendRow("Medium Risk (30–59)", summary.mediumCount, RiskMedium)
      LegendRow("High Risk (60–100)", summary.highCount, RiskHigh)
      Spacer(Modifier.height(2.dp))
      Text(
        text = "Average Score: ${summary.avgRiskScore}/100",
        style = MaterialTheme.typography.labelSmall,
        color = ElectricBlue,
      )
    }
  }
}

@Composable
private fun LegendRow(label: String, count: Int, color: Color) {
  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
    Spacer(Modifier.width(8.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = CyberTextSecondary,
      modifier = Modifier.weight(1f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = "$count",
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp,
      color = color,
    )
  }
}

@Composable
fun RecentRiskBarChart(scans: List<ScanRecordEntity>, modifier: Modifier = Modifier) {
  val recent = scans.take(10).reversed()
  if (recent.isEmpty()) return
  Column(modifier = modifier.fillMaxWidth()) {
    Text(
      text = "Recent Risk Scores (oldest → newest)",
      style = MaterialTheme.typography.titleSmall,
      color = CyberTextSecondary,
    )
    Spacer(Modifier.height(10.dp))
    Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
      val count = recent.size
      val gap = 8.dp.toPx()
      val barWidth = ((size.width - gap * (count - 1)) / count.toFloat()).coerceAtLeast(10f)
      // 30 and 60 threshold guide lines
      listOf(0.3f to RiskMedium.copy(alpha = 0.25f), 0.6f to RiskHigh.copy(alpha = 0.25f)).forEach {
        (pct, col) ->
        val y = size.height * (1f - pct)
        drawLine(color = col, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1.dp.toPx())
      }
      recent.forEachIndexed { idx, record ->
        val fraction = (record.riskScore / 100f).coerceIn(0.06f, 1f)
        val barHeight = size.height * fraction
        val x = idx * (barWidth + gap)
        val color =
          when (record.riskLevel) {
            RiskLevel.HIGH.name -> RiskHigh
            RiskLevel.MEDIUM.name -> RiskMedium
            else -> RiskLow
          }
        drawRoundRect(
          color = color,
          topLeft = Offset(x, size.height - barHeight),
          size = Size(barWidth, barHeight),
          cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )
      }
    }
  }
}

@Composable
fun DisclaimerStrip(text: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = CyberSurfaceElevated.copy(alpha = 0.85f),
    border = BorderStroke(1.dp, CyberBorder),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.Info,
        contentDescription = "Disclaimer",
        tint = ElectricBlue,
        modifier = Modifier.size(16.dp).padding(top = 1.dp),
      )
      Text(text = text, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
    }
  }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
  Column(modifier = modifier.fillMaxWidth()) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
    if (!subtitle.isNullOrBlank()) {
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = CyberTextSecondary,
      )
    }
  }
}
