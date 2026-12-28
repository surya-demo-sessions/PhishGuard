package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AwarenessContent
import com.example.model.MessageAnalysisResult
import com.example.ui.components.CyberCard
import com.example.ui.components.DisclaimerStrip
import com.example.ui.components.RiskBadgePill
import com.example.ui.components.SectionHeader
import com.example.ui.components.accentColor
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberNavyBg
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun MessageAnalyzerScreen(
  messageInput: String,
  result: MessageAnalysisResult?,
  onMessageChange: (String) -> Unit,
  onAnalyze: (String) -> Unit,
  onClear: () -> Unit,
  onInspectUrl: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SectionHeader(
        title = "Phishing Message Analyzer",
        subtitle = "Paste suspicious SMS, email, or chat text to highlight social-engineering cues.",
      )
    }

    // Sample message chips
    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AwarenessContent.sampleMessages.forEach { sample ->
          Surface(
            modifier =
              Modifier.heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onAnalyze(sample.text) }
                .testTag("msg_sample_${sample.label.lowercase().replace(" ", "_")}"),
            shape = RoundedCornerShape(14.dp),
            color = CyberSurfaceElevated,
            border = BorderStroke(1.dp, CyberBorder),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.MarkEmailRead,
                contentDescription = null,
                tint = ElectricBlue,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = sample.label,
                style = MaterialTheme.typography.titleSmall,
                color = CyberTextPrimary,
              )
            }
          }
        }
      }
    }

    // Input Card
    item {
      CyberCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = messageInput,
            onValueChange = onMessageChange,
            modifier = Modifier.fillMaxWidth().heightIn(min = 128.dp).testTag("message_input_field"),
            placeholder = {
              Text(
                text = stringResource(R.string.hint_message_input),
                style = MaterialTheme.typography.bodyMedium,
                color = CyberTextMuted,
              )
            },
            maxLines = 8,
            shape = RoundedCornerShape(14.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricBlue,
                unfocusedBorderColor = CyberBorder,
                focusedContainerColor = CyberNavyBg.copy(alpha = 0.7f),
                unfocusedContainerColor = CyberNavyBg.copy(alpha = 0.5f),
                cursorColor = ElectricBlue,
              ),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (messageInput.isNotEmpty()) {
              TextButton(
                onClick = onClear,
                modifier = Modifier.height(48.dp),
              ) {
                Icon(Icons.Filled.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear")
              }
            }
            Button(
              onClick = { onAnalyze(messageInput) },
              modifier = Modifier.weight(1f).height(48.dp).testTag("analyze_message_button"),
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = ElectricBlue,
                  contentColor = CyberNavyBg,
                ),
            ) {
              Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(stringResource(R.string.action_analyze_message), style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }

    if (result != null) {
      // Score Header
      item {
        CyberCard(borderColor = result.riskLevel.accentColor().copy(alpha = 0.45f)) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(
                  text = "Message Risk Score",
                  style = MaterialTheme.typography.titleSmall,
                  color = CyberTextSecondary,
                )
                Text(
                  text = "${result.riskScore} / 100",
                  fontFamily = SpaceGroteskFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 30.sp,
                  color = result.riskLevel.accentColor(),
                )
              }
              RiskBadgePill(level = result.riskLevel)
            }

            // Highlighted Message Preview
            val highlighted =
              remember(result) {
                buildAnnotatedString {
                  append(result.originalText)
                  result.highlights.forEach { range ->
                    if (range.start >= 0 && range.end <= result.originalText.length && range.start < range.end) {
                      val color = range.severity.accentColor()
                      addStyle(
                        style =
                          SpanStyle(
                            background = color.copy(alpha = 0.24f),
                            color = CyberTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                          ),
                        start = range.start,
                        end = range.end,
                      )
                    }
                  }
                }
              }
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = CyberNavyBg.copy(alpha = 0.8f),
              border = BorderStroke(1.dp, CyberBorder),
            ) {
              Text(
                text = highlighted,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }
      }

      // Extracted URLs
      if (result.extractedUrls.isNotEmpty()) {
        item {
          SectionHeader(
            title = "Extracted Links (${result.extractedUrls.size})",
            subtitle = "Inspect links safely without opening them in a browser",
          )
        }
        items(result.extractedUrls) { url ->
          CyberCard(borderColor = ElectricBlue.copy(alpha = 0.35f)) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Link,
                contentDescription = null,
                tint = ElectricBlue,
              )
              Text(
                text = url,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.5.sp,
                color = CyberTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Button(
                onClick = { onInspectUrl(url) },
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = ElectricBlue.copy(alpha = 0.16f),
                    contentColor = ElectricBlue,
                  ),
              ) {
                Text("Inspect")
              }
            }
          }
        }
      }

      // Findings
      item {
        SectionHeader(
          title = "Detected Warning Signs (${result.findings.size})",
        )
      }
      if (result.findings.isEmpty()) {
        item {
          CyberCard {
            Text(
              text = "No obvious phishing phrasing detected. Still verify the sender identity independently.",
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextSecondary,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      } else {
        items(result.findings) { finding ->
          val accent = finding.severity.accentColor()
          CyberCard(borderColor = accent.copy(alpha = 0.35f)) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = finding.category,
                  style = MaterialTheme.typography.titleSmall,
                  color = CyberTextPrimary,
                )
                Text(
                  text = "+${finding.points}",
                  style = MaterialTheme.typography.labelSmall,
                  color = accent,
                )
              }
              Text(
                text = "Matched: \"${finding.matchedPhrase}\"",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.5.sp,
                color = accent,
              )
              Text(
                text = finding.explanation,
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
        text = "Message analysis highlights warning signs only and cannot alone prove fraud or safety."
      )
      Spacer(Modifier.height(6.dp))
    }
  }
}
