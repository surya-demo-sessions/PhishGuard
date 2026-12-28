package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.R
import com.example.data.AwarenessContent
import com.example.data.PhishGuardSettings
import com.example.ui.components.CyberCard
import com.example.ui.components.DisclaimerStrip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberNavyBg
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RiskHigh
import com.example.ui.theme.RiskHighBorder
import com.example.ui.theme.RiskLow

@Composable
fun SettingsScreen(
  settings: PhishGuardSettings,
  userDisplayName: String?,
  userEmail: String?,
  onSignOut: () -> Unit,
  onBack: () -> Unit,
  onToggleExternalConsent: (Boolean) -> Unit,
  onToggleMlComparison: (Boolean) -> Unit,
  onToggleBeginnerTips: (Boolean) -> Unit,
  onToggleHighRiskBanner: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = CyberTextPrimary,
          )
        }
        Column {
          Text(
            text = "Settings & Architecture",
            style = MaterialTheme.typography.titleLarge,
            color = CyberTextPrimary,
          )
          Text(
            text = "Account sync, privacy controls & expo reference",
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextSecondary,
          )
        }
      }
    }

    item {
      CyberCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.AccountCircle,
              contentDescription = "Google account",
              tint = ElectricBlue,
              modifier = Modifier.size(40.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = userDisplayName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.auth_account_section),
                style = MaterialTheme.typography.titleSmall,
                color = CyberTextPrimary,
              )
              if (!userEmail.isNullOrBlank()) {
                Text(
                  text = userEmail,
                  style = MaterialTheme.typography.bodySmall,
                  color = CyberTextSecondary,
                )
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CloudDone,
                  contentDescription = null,
                  tint = RiskLow,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = stringResource(R.string.auth_sync_active),
                  style = MaterialTheme.typography.bodySmall,
                  color = RiskLow,
                )
              }
            }
          }
          OutlinedButton(
            onClick = onSignOut,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = RiskHigh),
            border = androidx.compose.foundation.BorderStroke(1.dp, RiskHighBorder),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(text = stringResource(R.string.action_sign_out))
          }
        }
      }
    }

    item {
      CyberCard {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
          SettingsToggleRow(
            title = "External Threat-Intel Consent",
            subtitle = "Opt-in before ever sharing URLs with external APIs. This build stays 100% offline with zero API keys.",
            checked = settings.externalLookupConsent,
            onCheckedChange = onToggleExternalConsent,
          )
          HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 8.dp))
          SettingsToggleRow(
            title = "Show ML Model Comparison",
            subtitle = "Display the 10-feature Logistic Regression score alongside the weighted rule engine.",
            checked = settings.showMlComparison,
            onCheckedChange = onToggleMlComparison,
          )
          HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 8.dp))
          SettingsToggleRow(
            title = "Beginner-Friendly Tips",
            subtitle = "Show plain-language security explanations on scan screens.",
            checked = settings.showBeginnerTips,
            onCheckedChange = onToggleBeginnerTips,
          )
          HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 8.dp))
          SettingsToggleRow(
            title = "High-Risk Alert Banner",
            subtitle = "Highlight urgent caution banners when a URL scores 60 or higher.",
            checked = settings.showHighRiskBanner,
            onCheckedChange = onToggleHighRiskBanner,
          )
        }
      }
    }

    item {
      SectionHeader(
        title = "System Architecture Modules",
        subtitle = "Clean modular breakdown for your College Project Expo demo",
      )
    }

    items(AwarenessContent.architectureModules) { (fileName, role) ->
      CyberCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Text(
            text = fileName,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 12.5.sp,
            color = ElectricBlue,
          )
          Text(text = role, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
        }
      }
    }

    item {
      DisclaimerStrip(
        text = "PHISHGUARD never opens scanned URLs, never requests storage permissions, and never sends URLs to third-party servers without explicit consent."
      )
      Spacer(Modifier.height(10.dp))
    }
  }
}

@Composable
private fun SettingsToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary)
      Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = CyberNavyBg,
          checkedTrackColor = ElectricBlue,
        ),
    )
  }
}
