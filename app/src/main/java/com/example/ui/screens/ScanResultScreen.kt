package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AssignmentLate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.PdfReportGenerator
import com.example.model.BrandFindingType
import com.example.model.RiskLevel
import com.example.model.UrlScanResult
import com.example.ui.components.AnimatedRiskGauge
import com.example.ui.components.CyberCard
import com.example.ui.components.DisclaimerStrip
import com.example.ui.components.RiskBadgePill
import com.example.ui.components.SectionHeader
import com.example.ui.components.accentColor
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberIndigo
import com.example.ui.theme.CyberNavyBg
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RiskHigh
import com.example.ui.theme.RiskHighBg
import com.example.ui.theme.RiskLow
import com.example.ui.theme.RiskLowBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScanResultScreen(
  result: UrlScanResult,
  showMlComparison: Boolean,
  showHighRiskBanner: Boolean,
  onBack: () -> Unit,
  onReportIncident: (String) -> Unit,
  onInspectNetwork: (String) -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val formattedDate =
    remember(result.scannedAtMillis) {
      SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault())
        .format(Date(result.scannedAtMillis))
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Top Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("result_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = CyberTextPrimary,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Security Assessment",
            style = MaterialTheme.typography.titleLarge,
            color = CyberTextPrimary,
          )
          Text(
            text = "${result.sourceType.label} • $formattedDate",
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextSecondary,
          )
        }
      }
    }

    // High-Risk Alert Banner
    if (showHighRiskBanner && result.riskLevel == RiskLevel.HIGH) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = RiskHighBg,
          border = BorderStroke(1.dp, RiskHigh.copy(alpha = 0.65f)),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Warning,
              contentDescription = "High risk warning",
              tint = RiskHigh,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = "High phishing risk detected. Do not enter passwords, OTPs, or payment details on this link.",
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextPrimary,
            )
          }
        }
      }
    }

    // Main Risk Gauge Card
    item {
      CyberCard(borderColor = result.riskLevel.accentColor().copy(alpha = 0.45f)) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AnimatedRiskGauge(score = result.riskScore, level = result.riskLevel)
          RiskBadgePill(level = result.riskLevel)
          Text(
            text = result.parsedUrl.normalizedUrl,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 12.5.sp,
            color = CyberTextPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
          if (!result.parsedUrl.isMalformed) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MetadataPill(
                label = "DOMAIN",
                value = result.parsedUrl.registeredDomain,
                modifier = Modifier.weight(1f),
              )
              MetadataPill(
                label = "PROTOCOL",
                value = if (result.parsedUrl.isHttps) "HTTPS (TLS)" else "HTTP (Plain)",
                modifier = Modifier.weight(0.7f),
              )
            }
          }
          Text(
            text = "Note: HTTPS encrypts traffic only — it does NOT verify that a site is trustworthy.",
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextMuted,
          )
        }
      }
    }

    // Export PDF & Incident Report Buttons
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = {
            PdfReportGenerator.generateAndShare(context, result)
              .onSuccess { onNotify("PDF report created and ready to share.") }
              .onFailure { onNotify("Could not generate PDF report: ${it.message}") }
          },
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_pdf_button"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ElectricBlue,
              contentColor = CyberNavyBg,
            ),
        ) {
          Icon(imageVector = Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(text = "Export Branded PDF Report", style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
          onClick = { onReportIncident(result.originalInput) },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("report_incident_from_result_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, RiskHigh.copy(alpha = 0.55f)),
        ) {
          Icon(
            imageVector = Icons.Filled.AssignmentLate,
            contentDescription = null,
            tint = RiskHigh,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Clicked This Link? Write Incident Report",
            style = MaterialTheme.typography.labelLarge,
            color = RiskHigh,
          )
        }
        OutlinedButton(
          onClick = { onInspectNetwork(result.parsedUrl.normalizedUrl) },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("inspect_network_from_result_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
        ) {
          Icon(
            imageVector = Icons.Filled.NetworkCheck,
            contentDescription = null,
            tint = ElectricBlue,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Inspect Network Path & cURL Source",
            style = MaterialTheme.typography.labelLarge,
            color = ElectricBlue,
          )
        }
      }
    }

    // Brand Impersonation Card
    result.brandFinding?.let { brand ->
      item {
        val isOfficial = brand.findingType == BrandFindingType.OFFICIAL_MATCH
        CyberCard(
          borderColor = if (isOfficial) RiskLow.copy(alpha = 0.5f) else RiskHigh.copy(alpha = 0.55f),
          containerColor = if (isOfficial) RiskLowBg else RiskHighBg,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = if (isOfficial) Icons.Outlined.VerifiedUser else Icons.Filled.Warning,
              contentDescription = brand.findingType.label,
              tint = if (isOfficial) RiskLow else RiskHigh,
              modifier = Modifier.size(22.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Brand Check: ${brand.brandName}",
                style = MaterialTheme.typography.titleMedium,
                color = CyberTextPrimary,
              )
              Text(
                text = "${brand.findingType.label} • Official: ${brand.officialDomain}",
                style = MaterialTheme.typography.labelSmall,
                color = if (isOfficial) RiskLow else RiskHigh,
              )
              Text(
                text = brand.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextSecondary,
              )
            }
          }
        }
      }
    }

    // Rule-Based vs ML Side-by-Side Comparison
    if (showMlComparison) {
      item {
        CyberCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SectionHeader(
              title = "Rule Engine vs. ML Model",
              subtitle = result.mlPrediction.modelName,
            )
            ComparisonBar(
              label = "Weighted Rule Engine",
              score = result.riskScore,
              accent = result.riskLevel.accentColor(),
              suffix = "/100",
            )
            ComparisonBar(
              label = "On-Device ML Confidence",
              score = result.mlPrediction.confidencePercent,
              accent = CyberIndigo,
              suffix = "%",
            )
            HorizontalDivider(color = CyberBorder)
            Text(
              text = "Top ML Feature Attributions",
              style = MaterialTheme.typography.titleSmall,
              color = CyberTextPrimary,
            )
            result.mlPrediction.featureContributions.take(5).forEach { feat ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${feat.featureName} (${feat.rawValue})",
                  style = MaterialTheme.typography.bodySmall,
                  color = CyberTextSecondary,
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val sign = if (feat.contribution >= 0) "+" else ""
                Text(
                  text = "$sign${"%.2f".format(feat.contribution)}",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 12.sp,
                  color = if (feat.contribution > 0.35f) RiskHigh else ElectricBlue,
                )
              }
            }
            Text(
              text = result.mlPrediction.note,
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextMuted,
            )
          }
        }
      }
    }

    // Reputation / Threat Intel Card
    item {
      CyberCard {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Outlined.Public,
            contentDescription = "Threat intelligence",
            tint = ElectricBlue,
            modifier = Modifier.size(22.dp),
          )
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "Reputation: ${result.reputation.statusLabel}",
              style = MaterialTheme.typography.titleMedium,
              color = CyberTextPrimary,
            )
            Text(
              text = "${result.reputation.source} • ${result.reputation.lastUpdated}",
              style = MaterialTheme.typography.labelSmall,
              color = ElectricBlue,
            )
            Text(
              text = result.reputation.detail,
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextSecondary,
            )
          }
        }
      }
    }

    // Indicators Section
    item {
      SectionHeader(
        title = "Detected Indicators (${result.indicators.size})",
        subtitle = "Why PHISHGUARD assigned a score of ${result.riskScore}/100",
      )
    }

    if (result.indicators.isEmpty()) {
      item {
        CyberCard {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = RiskLow,
            )
            Text(
              text = "No major URL heuristic warnings triggered. Still verify unexpected login or payment prompts.",
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextSecondary,
            )
          }
        }
      }
    } else {
      items(result.indicators) { ind ->
        val accent = ind.severity.accentColor()
        CyberCard(borderColor = accent.copy(alpha = 0.35f)) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector =
                    if (ind.points >= 20) Icons.Filled.Security else Icons.Outlined.LockOpen,
                  contentDescription = null,
                  tint = accent,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = ind.title,
                  style = MaterialTheme.typography.titleSmall,
                  color = CyberTextPrimary,
                )
              }
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.14f),
              ) {
                Text(
                  text = "+${ind.points}",
                  style = MaterialTheme.typography.labelSmall,
                  color = accent,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
            Text(
              text = ind.explanation,
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextSecondary,
            )
            Text(
              text = "Tip: ${ind.precaution}",
              style = MaterialTheme.typography.bodySmall,
              color = ElectricBlue.copy(alpha = 0.9f),
            )
          }
        }
      }
    }

    // Precautions Card
    item {
      CyberCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Recommended Safety Precautions",
            style = MaterialTheme.typography.titleMedium,
            color = CyberTextPrimary,
          )
          result.precautions.forEach { tip ->
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Box(
                modifier =
                  Modifier.padding(top = 6.dp)
                    .size(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(ElectricBlue)
              )
              Text(
                text = tip,
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextSecondary,
              )
            }
          }
        }
      }
    }

    item {
      DisclaimerStrip(
        text = "PHISHGUARD is a risk-assessment tool, not a guarantee that a website is safe or malicious."
      )
      Spacer(Modifier.height(10.dp))
    }
  }
}

@Composable
private fun MetadataPill(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = CyberSurfaceElevated,
    border = BorderStroke(1.dp, CyberBorder),
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
      Text(text = label, style = MaterialTheme.typography.labelSmall, color = CyberTextMuted)
      Text(
        text = value,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 11.5.sp,
        color = CyberTextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ComparisonBar(
  label: String,
  score: Int,
  accent: androidx.compose.ui.graphics.Color,
  suffix: String,
) {
  Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(text = label, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
      Text(
        text = "$score$suffix",
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.5.sp,
        color = accent,
      )
    }
    LinearProgressIndicator(
      progress = { (score.coerceIn(0, 100)) / 100f },
      modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
      color = accent,
      trackColor = CyberSurfaceElevated,
      strokeCap = StrokeCap.Round,
    )
  }
}
