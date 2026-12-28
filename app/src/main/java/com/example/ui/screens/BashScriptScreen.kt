package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.BashScriptEngine
import com.example.model.BashModule
import com.example.model.ScriptFindingSeverity
import com.example.ui.components.CyberCard
import com.example.ui.components.DisclaimerStrip
import com.example.ui.components.SectionHeader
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
import com.example.ui.theme.RiskHighBorder
import com.example.ui.theme.RiskLow
import com.example.ui.theme.RiskMedium
import com.example.ui.theme.RiskMediumBg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BashScriptScreen(
  initialUrl: String,
  onBack: () -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val scope = rememberCoroutineScope()

  var targetUrl by remember(initialUrl) { mutableStateOf(initialUrl.ifBlank { "https://example.com" }) }
  var selectedModules by remember {
    mutableStateOf(
      setOf(
        BashModule.DNS_WHOIS,
        BashModule.TLS_CERT,
        BashModule.HTTP_HEADERS,
        BashModule.SOURCE_CAPTURE,
        BashModule.STATIC_GREP,
      )
    )
  }
  var includeTimestampDir by remember { mutableStateOf(true) }
  var showAuditor by remember { mutableStateOf(false) }
  var customAuditText by remember { mutableStateOf("") }

  val generated =
    remember(targetUrl, selectedModules, includeTimestampDir) {
      BashScriptEngine.generateScript(targetUrl, selectedModules, includeTimestampDir)
    }

  val auditFindings =
    remember(generated.scriptText, customAuditText, showAuditor) {
      val textToAudit = if (showAuditor && customAuditText.isNotBlank()) customAuditText else generated.scriptText
      BashScriptEngine.auditScript(textToAudit)
    }

  val saveShLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
      if (uri == null) return@rememberLauncherForActivityResult
      scope.launch {
        val result =
          withContext(Dispatchers.IO) {
            runCatching {
              context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(generated.scriptText.toByteArray(Charsets.UTF_8))
              } ?: error("Could not open destination file.")
            }
          }
        result
          .onSuccess { onNotify("Saved ${generated.fileName}") }
          .onFailure { onNotify("Save failed: ${it.localizedMessage}") }
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Header
    item {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("bash_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = CyberTextPrimary,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.bash_studio_title),
            style = MaterialTheme.typography.titleLarge,
            color = CyberTextPrimary,
          )
          Text(
            text = stringResource(R.string.bash_studio_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextSecondary,
          )
        }
      }
    }

    // Platform scope honesty notice
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CyberSurfaceElevated,
        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = "Bash execution notice",
            tint = ElectricBlue,
            modifier = Modifier.size(18.dp).padding(top = 1.dp),
          )
          Text(
            text = "Android sandboxes apps without GNU Bash. Build, safely single-quote, audit, copy, or export ready-to-run .sh triage scripts for Termux, Linux, macOS, or WSL.",
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextSecondary,
          )
        }
      }
    }

    // Mode Toggle: Generator vs Custom Script Auditor
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ModePill(
          label = "Script Builder",
          selected = !showAuditor,
          onClick = { showAuditor = false },
          modifier = Modifier.weight(1f).testTag("bash_mode_builder"),
        )
        ModePill(
          label = "Script Safety Auditor",
          selected = showAuditor,
          onClick = { showAuditor = true },
          modifier = Modifier.weight(1f).testTag("bash_mode_auditor"),
        )
      }
    }

    if (!showAuditor) {
      // Target URL input
      item {
        CyberCard(borderColor = ElectricBlue.copy(alpha = 0.35f)) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedTextField(
              value = targetUrl,
              onValueChange = { targetUrl = it },
              label = { Text("Target URL / Domain (auto single-quoted)") },
              singleLine = true,
              textStyle =
                MaterialTheme.typography.bodyMedium.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  color = CyberTextPrimary,
                ),
              shape = RoundedCornerShape(12.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = ElectricBlue,
                  unfocusedBorderColor = CyberBorder,
                  focusedContainerColor = CyberNavyBg.copy(alpha = 0.7f),
                  unfocusedContainerColor = CyberNavyBg.copy(alpha = 0.55f),
                  cursorColor = ElectricBlue,
                ),
              modifier = Modifier.fillMaxWidth().testTag("bash_target_url_input"),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Save output in timestamped folder",
                  style = MaterialTheme.typography.titleSmall,
                  color = CyberTextPrimary,
                )
                Text(
                  text = "Creates phishguard_<host>_<timestamp>/",
                  style = MaterialTheme.typography.bodySmall,
                  color = CyberTextMuted,
                )
              }
              Switch(
                checked = includeTimestampDir,
                onCheckedChange = { includeTimestampDir = it },
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = CyberNavyBg,
                    checkedTrackColor = ElectricBlue,
                  ),
              )
            }
          }
        }
      }

      // Module Selector
      item {
        CyberCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Defensive Script Modules (${selectedModules.size}/${BashModule.entries.size})",
              style = MaterialTheme.typography.titleMedium,
              color = CyberTextPrimary,
            )
            BashModule.entries.forEach { module ->
              val checked = module in selectedModules
              Row(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                      selectedModules =
                        if (checked && selectedModules.size > 1) selectedModules - module
                        else selectedModules + module
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Checkbox(
                  checked = checked,
                  onCheckedChange = {
                    selectedModules =
                      if (checked && selectedModules.size > 1) selectedModules - module
                      else selectedModules + module
                  },
                  colors =
                    CheckboxDefaults.colors(
                      checkedColor = ElectricBlue,
                      checkmarkColor = CyberNavyBg,
                      uncheckedColor = CyberTextMuted,
                    ),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = module.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = CyberTextPrimary,
                  )
                  Text(
                    text = "${module.subtitle} (${module.cliTools})",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberTextSecondary,
                  )
                }
              }
            }
          }
        }
      }

      // Export & Run Instructions Card
      item {
        CyberCard(borderColor = CyberIndigo.copy(alpha = 0.5f)) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = generated.fileName,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.5.sp,
                color = ElectricBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "${generated.lineCount} lines",
                style = MaterialTheme.typography.labelSmall,
                color = CyberTextMuted,
              )
            }
            Text(
              text = "Required CLI tools: ${generated.requiredTools.joinToString(", ")}",
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextSecondary,
            )
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = CyberNavyBg,
              border = BorderStroke(1.dp, CyberBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "$ ${generated.runCommand}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.5.sp,
                color = RiskLow,
                modifier = Modifier.padding(10.dp).horizontalScroll(rememberScrollState()),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = { saveShLauncher.launch(generated.fileName) },
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = ElectricBlue,
                    contentColor = CyberNavyBg,
                  ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("save_sh_button"),
              ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_save_sh), maxLines = 1)
              }
              OutlinedButton(
                onClick = {
                  clipboardManager.setText(AnnotatedString(generated.scriptText))
                  onNotify("Copied ${generated.fileName} to clipboard.")
                },
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("copy_sh_button"),
              ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_copy_script), maxLines = 1)
              }
              OutlinedButton(
                onClick = {
                  BashScriptEngine.shareBashScript(context, generated)
                    .onFailure { onNotify("Share failed: ${it.localizedMessage}") }
                },
                border = BorderStroke(1.dp, CyberIndigo),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp).testTag("share_sh_button"),
              ) {
                Icon(Icons.Filled.Share, contentDescription = "Share script", modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }

      // Live Script Preview
      item {
        CyberCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Terminal,
                contentDescription = "Bash script preview",
                tint = ElectricBlue,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Generated Bash Script Preview",
                style = MaterialTheme.typography.titleMedium,
                color = CyberTextPrimary,
              )
            }
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .heightIn(min = 140.dp, max = 380.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(CyberNavyBg)
                  .border(1.dp, CyberBorder, RoundedCornerShape(10.dp))
                  .padding(10.dp)
                  .horizontalScroll(rememberScrollState()),
            ) {
              Text(
                text = generated.scriptText,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = CyberTextPrimary,
              )
            }
          }
        }
      }
    } else {
      // Custom Script Safety Auditor
      item {
        CyberCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Paste Any Bash Script to Audit",
              style = MaterialTheme.typography.titleMedium,
              color = CyberTextPrimary,
            )
            OutlinedTextField(
              value = customAuditText,
              onValueChange = { customAuditText = it },
              placeholder = {
                Text(
                  text = "Leave blank to audit the generated PhishGuard script, or paste any .sh script here…",
                  style = MaterialTheme.typography.bodySmall,
                  color = CyberTextMuted,
                )
              },
              minLines = 6,
              maxLines = 12,
              textStyle =
                MaterialTheme.typography.bodySmall.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  color = CyberTextPrimary,
                ),
              shape = RoundedCornerShape(12.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = ElectricBlue,
                  unfocusedBorderColor = CyberBorder,
                  focusedContainerColor = CyberNavyBg.copy(alpha = 0.7f),
                  unfocusedContainerColor = CyberNavyBg.copy(alpha = 0.55f),
                  cursorColor = ElectricBlue,
                ),
              modifier = Modifier.fillMaxWidth().testTag("bash_audit_input"),
            )
          }
        }
      }
    }

    // Safety Audit Summary
    item {
      SectionHeader(
        title = "Static Shell Safety Audit",
        subtitle = "Checks shebang, strict mode, balanced blocks & risky commands",
      )
    }
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        auditFindings.forEach { finding ->
          val (accent, bg, icon) =
            when (finding.severity) {
              ScriptFindingSeverity.GOOD -> Triple(RiskLow, CyberSurfaceElevated, Icons.Filled.CheckCircle)
              ScriptFindingSeverity.WARN -> Triple(RiskMedium, RiskMediumBg, Icons.Filled.Warning)
              ScriptFindingSeverity.DANGER -> Triple(RiskHigh, RiskHighBg, Icons.Filled.Security)
            }
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = bg,
            border = BorderStroke(1.dp, if (finding.severity == ScriptFindingSeverity.DANGER) RiskHighBorder else accent.copy(alpha = 0.4f)),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Icon(
                imageVector = icon,
                contentDescription = finding.title,
                tint = accent,
                modifier = Modifier.size(18.dp).padding(top = 1.dp),
              )
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = finding.title,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = CyberTextPrimary,
                )
                Text(
                  text = finding.detail,
                  style = MaterialTheme.typography.bodySmall,
                  color = CyberTextSecondary,
                )
              }
            }
          }
        }
      }
    }

    item {
      DisclaimerStrip(
        text = "Review every script before executing it in Termux, Linux, macOS, or WSL. PhishGuard never runs arbitrary shell commands on your device."
      )
      Spacer(Modifier.height(10.dp))
    }
  }
}

@Composable
private fun ModePill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.height(48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    color = if (selected) ElectricBlue.copy(alpha = 0.16f) else CyberSurfaceElevated,
    border = BorderStroke(1.dp, if (selected) ElectricBlue else CyberBorder),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) ElectricBlue else CyberTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
