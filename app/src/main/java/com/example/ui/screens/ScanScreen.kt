package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentLate
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AwarenessContent
import com.example.model.AnalyticsSummary
import com.example.ui.components.CyberCard
import com.example.ui.components.DisclaimerStrip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberNavyBg
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RiskHigh
import com.example.ui.theme.RiskLow
import com.example.ui.theme.RiskMedium
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun ScanScreen(
  urlInput: String,
  analytics: AnalyticsSummary,
  showBeginnerTips: Boolean,
  onUrlChange: (String) -> Unit,
  onScanClick: (String) -> Unit,
  onOpenMessages: () -> Unit,
  onOpenQr: () -> Unit,
  onOpenIncidentReport: () -> Unit,
  onOpenNetworkInspector: () -> Unit,
  onOpenBashStudio: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val previewPainter =
    if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_shield_1798285075515)
    else null

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Top Brand Bar
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = ElectricBlue.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
          ) {
            Icon(
              imageVector = Icons.Filled.Shield,
              contentDescription = "PhishGuard Shield",
              tint = ElectricBlue,
              modifier = Modifier.padding(8.dp).size(22.dp),
            )
          }
          Column {
            Text(
              text = "PHISHGUARD",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 18.sp,
              letterSpacing = 1.2.sp,
              color = CyberTextPrimary,
            )
            Text(
              text = "Verify Before You Click",
              style = MaterialTheme.typography.labelSmall,
              color = ElectricBlue,
            )
          }
        }
        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.testTag("settings_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = "Open settings",
            tint = CyberTextSecondary,
          )
        }
      }
    }

    // Hero Banner with Overlay Copy
    item {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(16f / 8.5f)
            .clip(RoundedCornerShape(22.dp))
            .background(CyberSurface),
      ) {
        AsyncImage(
          model = R.drawable.img_hero_shield_1798285075515,
          contentDescription = "Cybersecurity protection shield artwork",
          placeholder = previewPainter,
          error = previewPainter,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.horizontalGradient(
                  listOf(
                    CyberNavyBg.copy(alpha = 0.94f),
                    CyberNavyBg.copy(alpha = 0.72f),
                    Color.Transparent,
                  )
                )
              )
        )
        Column(
          modifier = Modifier.align(Alignment.CenterStart).padding(18.dp).fillMaxWidth(0.76f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = ElectricBlue.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f)),
          ) {
            Text(
              text = "OFFLINE-FIRST ENGINE",
              style = MaterialTheme.typography.labelSmall,
              color = ElectricBlue,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
          Text(
            text = "One Link Can Cost You Everything.",
            style = MaterialTheme.typography.headlineMedium,
            color = CyberTextPrimary,
            maxLines = 2,
          )
          Text(
            text = "Inspect suspicious URLs, lookalike brands, SMS traps & QR codes safely without opening them.",
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextSecondary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // Prominent URL Scanner Input Card
    item {
      CyberCard(borderColor = ElectricBlue.copy(alpha = 0.35f)) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Advanced URL Scanner",
            style = MaterialTheme.typography.titleLarge,
            color = CyberTextPrimary,
          )
          OutlinedTextField(
            value = urlInput,
            onValueChange = onUrlChange,
            modifier = Modifier.fillMaxWidth().testTag("url_input_field"),
            placeholder = {
              Text(
                text = stringResource(R.string.hint_url_input),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                color = CyberTextMuted,
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "URL address",
                tint = ElectricBlue,
              )
            },
            trailingIcon = {
              if (urlInput.isNotEmpty()) {
                IconButton(onClick = { onUrlChange("") }) {
                  Icon(
                    imageVector = Icons.Filled.Clear,
                    contentDescription = "Clear URL input",
                    tint = CyberTextSecondary,
                  )
                }
              }
            },
            singleLine = true,
            textStyle =
              MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                color = CyberTextPrimary,
              ),
            keyboardOptions =
              KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onScanClick(urlInput) }),
            shape = RoundedCornerShape(14.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricBlue,
                unfocusedBorderColor = CyberBorder,
                focusedContainerColor = CyberNavyBg.copy(alpha = 0.7f),
                unfocusedContainerColor = CyberNavyBg.copy(alpha = 0.55f),
                cursorColor = ElectricBlue,
              ),
          )
          Button(
            onClick = { onScanClick(urlInput) },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("analyze_url_button"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ElectricBlue,
                contentColor = CyberNavyBg,
              ),
          ) {
            Icon(
              imageVector = Icons.Filled.Shield,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_analyze_url),
              style = MaterialTheme.typography.labelLarge,
            )
          }
          if (showBeginnerTips) {
            Text(
              text = "Safe mode: Links are parsed purely as text — PhishGuard never connects to or opens the website.",
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextMuted,
            )
          }
        }
      }
    }

    // Quick-Test Expo Chips
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
          title = "Project Expo Quick-Test Links",
          subtitle = "Illustrative examples for live demonstration (not real threat feeds)",
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AwarenessContent.sampleUrls.forEach { sample ->
            Surface(
              modifier =
                Modifier.heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onScanClick(sample.url) }
                  .testTag("sample_${sample.label.lowercase().replace(" ", "_")}"),
              shape = RoundedCornerShape(14.dp),
              color = CyberSurfaceElevated,
              border = BorderStroke(1.dp, CyberBorder),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.Center,
              ) {
                Text(
                  text = sample.label,
                  style = MaterialTheme.typography.titleSmall,
                  color = CyberTextPrimary,
                )
                Text(
                  text = sample.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = CyberTextMuted,
                )
              }
            }
          }
        }
      }
    }

    // Live Summary Metrics Strip
    item {
      CyberCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Session Overview",
            style = MaterialTheme.typography.titleMedium,
            color = CyberTextPrimary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            MiniStatTile("Total", analytics.totalScans, ElectricBlue, Modifier.weight(1f))
            MiniStatTile("Low", analytics.lowCount, RiskLow, Modifier.weight(1f))
            MiniStatTile("Medium", analytics.mediumCount, RiskMedium, Modifier.weight(1f))
            MiniStatTile("High", analytics.highCount, RiskHigh, Modifier.weight(1f))
          }
        }
      }
    }

    // Secondary Tools Shortcut Grid
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ToolShortcutCard(
          title = "Message Analyzer",
          subtitle = "Inspect SMS & email scams",
          icon = Icons.Outlined.MarkEmailRead,
          accent = ElectricBlue,
          onClick = onOpenMessages,
          modifier = Modifier.weight(1f).testTag("shortcut_messages"),
        )
        ToolShortcutCard(
          title = "QR Code Scanner",
          subtitle = "Decode & inspect safely",
          icon = Icons.Filled.QrCodeScanner,
          accent = RiskLow,
          onClick = onOpenQr,
          modifier = Modifier.weight(1f).testTag("shortcut_qr"),
        )
      }
    }

    // Incident Report Entry Card
    item {
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenIncidentReport)
            .testTag("shortcut_incident_report"),
        shape = RoundedCornerShape(18.dp),
        color = RiskHigh.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, RiskHigh.copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(40.dp).clip(CircleShape).background(RiskHigh.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.AssignmentLate,
              contentDescription = null,
              tint = RiskHigh,
              modifier = Modifier.size(22.dp),
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Got Hacked? Incident Report",
              style = MaterialTheme.typography.titleMedium,
              color = CyberTextPrimary,
            )
            Text(
              text = "Document how it happened & export a recovery PDF",
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextSecondary,
            )
          }
        }
      }
    }

    // Network & cURL Inspector Entry Card
    item {
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenNetworkInspector)
            .testTag("shortcut_network_inspector"),
        shape = RoundedCornerShape(18.dp),
        color = ElectricBlue.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.40f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(40.dp).clip(CircleShape).background(ElectricBlue.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.NetworkCheck,
              contentDescription = null,
              tint = ElectricBlue,
              modifier = Modifier.size(22.dp),
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Network & cURL Inspector",
              style = MaterialTheme.typography.titleMedium,
              color = CyberTextPrimary,
            )
            Text(
              text = "Trace device-to-site path, TLS & save source as .txt",
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextSecondary,
            )
          }
        }
      }
    }

    // Bash Script Studio Entry Card
    item {
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenBashStudio)
            .testTag("shortcut_bash_studio"),
        shape = RoundedCornerShape(18.dp),
        color = CyberSurfaceElevated,
        border = BorderStroke(1.dp, CyberBorder),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(40.dp).clip(CircleShape).background(RiskLow.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Terminal,
              contentDescription = null,
              tint = RiskLow,
              modifier = Modifier.size(22.dp),
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Bash Script Studio",
              style = MaterialTheme.typography.titleMedium,
              color = CyberTextPrimary,
            )
            Text(
              text = "Generate & audit safe .sh triage scripts for Linux/Termux",
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextSecondary,
            )
          }
        }
      }
    }

    item {
      DisclaimerStrip(text = stringResource(R.string.disclaimer_short))
      Spacer(Modifier.height(6.dp))
    }
  }
}

@Composable
private fun MiniStatTile(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = CyberNavyBg.copy(alpha = 0.65f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = "$value",
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        color = color,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = CyberTextSecondary,
      )
    }
  }
}

@Composable
private fun ToolShortcutCard(
  title: String,
  subtitle: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    color = CyberSurface,
    border = BorderStroke(1.dp, CyberBorder),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
      }
      Text(text = title, style = MaterialTheme.typography.titleMedium, color = CyberTextPrimary)
      Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
    }
  }
}
