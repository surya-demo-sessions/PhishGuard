package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AssignmentLate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.IncidentPdfGenerator
import com.example.model.ExposedDataType
import com.example.model.IncidentEntryChannel
import com.example.model.IncidentReportData
import com.example.model.IncidentReportInput
import com.example.model.IncidentTimelineStep
import com.example.model.UserInteractionLevel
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
import com.example.ui.theme.RiskHigh
import com.example.ui.theme.RiskHighBg
import com.example.ui.theme.RiskLow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun IncidentReportScreen(
  prefillUrl: String,
  prefillMessage: String,
  generatedReport: IncidentReportData?,
  onGenerateReport: (IncidentReportInput) -> Unit,
  onEditReport: () -> Unit,
  onBack: () -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler {
    if (generatedReport != null) onEditReport() else onBack()
  }

  if (generatedReport != null) {
    IncidentReportPreview(
      report = generatedReport,
      onEdit = onEditReport,
      onBack = onBack,
      onNotify = onNotify,
      modifier = modifier,
    )
  } else {
    IncidentReportForm(
      prefillUrl = prefillUrl,
      prefillMessage = prefillMessage,
      onGenerate = onGenerateReport,
      onBack = onBack,
      onNotify = onNotify,
      modifier = modifier,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IncidentReportForm(
  prefillUrl: String,
  prefillMessage: String,
  onGenerate: (IncidentReportInput) -> Unit,
  onBack: () -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val defaultDate = remember {
    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
  }
  var victimName by remember { mutableStateOf("") }
  var contactInfo by remember { mutableStateOf("") }
  var incidentDate by remember { mutableStateOf(defaultDate) }
  var suspiciousUrl by remember(prefillUrl) { mutableStateOf(prefillUrl) }
  var senderSource by remember { mutableStateOf("") }
  var originalMessage by remember(prefillMessage) { mutableStateOf(prefillMessage) }
  var channel by remember { mutableStateOf(IncidentEntryChannel.SMS) }
  var interaction by remember { mutableStateOf(UserInteractionLevel.OPENED_LINK) }
  var exposedData by remember { mutableStateOf(setOf<ExposedDataType>()) }
  var financialLoss by remember { mutableStateOf("") }
  var userNotes by remember { mutableStateOf("") }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("incident_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = CyberTextPrimary,
            )
          }
          Column {
            Text(
              text = "Incident Report",
              style = MaterialTheme.typography.titleLarge,
              color = CyberTextPrimary,
            )
            Text(
              text = "Reconstruct how a phishing attack happened",
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextSecondary,
            )
          }
        }
        TextButton(
          onClick = {
            victimName = "Demo Reporter"
            suspiciousUrl = "http://paypa1-secure-verify.xyz/login?update=account"
            senderSource = "+91-98XXX-XXXXX (Unknown)"
            originalMessage =
              "URGENT: Your bank account will be suspended within 24 hours! Verify now and share your OTP at http://paypa1-secure-verify.xyz/login"
            channel = IncidentEntryChannel.SMS
            interaction = UserInteractionLevel.SHARED_OTP_PIN
            exposedData = setOf(ExposedDataType.PASSWORD, ExposedDataType.OTP_PIN)
            financialLoss = "Demo entry — no real loss"
            userNotes = "Clicked the link thinking it was an urgent security check, entered login and OTP."
            onNotify("Loaded illustrative demo incident.")
          },
          modifier = Modifier.heightIn(min = 48.dp).testTag("load_demo_incident_button"),
        ) {
          Text("Demo", color = ElectricBlue)
        }
      }
    }

    // Privacy banner
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = RiskHighBg,
        border = BorderStroke(1.dp, RiskHigh.copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.AssignmentLate,
            contentDescription = null,
            tint = RiskHigh,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = "Private & offline: incident details stay in memory only until you export the PDF. PhishGuard never opens the phishing link.",
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextPrimary,
          )
        }
      }
    }

    // Reporter & Timing
    item {
      CyberCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SectionHeader(title = "Reporter Details (Optional)", subtitle = "Leave blank for an anonymous PDF")
          CyberTextField(victimName, { victimName = it }, "Your Name / Label", "incident_name_field")
          CyberTextField(contactInfo, { contactInfo = it }, "Phone or Email (Optional)", "incident_contact_field")
          CyberTextField(incidentDate, { incidentDate = it }, "When did it happen?", "incident_date_field")
        }
      }
    }

    // Entry Channel & Source
    item {
      CyberCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SectionHeader(title = "How Did It Reach You?")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            IncidentEntryChannel.entries.forEach { item ->
              val selected = channel == item
              FilterChip(
                selected = selected,
                onClick = { channel = item },
                label = { Text(item.label) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricBlue.copy(alpha = 0.2f),
                    selectedLabelColor = ElectricBlue,
                    containerColor = CyberSurfaceElevated,
                    labelColor = CyberTextSecondary,
                  ),
              )
            }
          }
          CyberTextField(
            value = suspiciousUrl,
            onValueChange = { suspiciousUrl = it },
            label = "Suspicious / Phishing URL",
            tag = "incident_url_field",
            mono = true,
          )
          CyberTextField(
            value = senderSource,
            onValueChange = { senderSource = it },
            label = "Sender Number / Email / Handle (Optional)",
            tag = "incident_sender_field",
          )
        }
      }
    }

    // What Happened (Interaction Level)
    item {
      CyberCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SectionHeader(
            title = "What Happened Next?",
            subtitle = "Select the furthest step taken",
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            UserInteractionLevel.entries.forEach { level ->
              val selected = interaction == level
              FilterChip(
                selected = selected,
                onClick = { interaction = level },
                label = { Text(level.label) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RiskHigh.copy(alpha = 0.2f),
                    selectedLabelColor = RiskHigh,
                    containerColor = CyberSurfaceElevated,
                    labelColor = CyberTextSecondary,
                  ),
              )
            }
          }
        }
      }
    }

    // Potentially Exposed Data
    item {
      CyberCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SectionHeader(
            title = "Potentially Exposed Data",
            subtitle = "Select all that apply",
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ExposedDataType.entries.forEach { dataType ->
              val selected = dataType in exposedData
              FilterChip(
                selected = selected,
                onClick = {
                  exposedData = if (selected) exposedData - dataType else exposedData + dataType
                },
                label = { Text(dataType.label) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricBlue.copy(alpha = 0.2f),
                    selectedLabelColor = ElectricBlue,
                    containerColor = CyberSurfaceElevated,
                    labelColor = CyberTextSecondary,
                  ),
              )
            }
          }
          CyberTextField(
            value = financialLoss,
            onValueChange = { financialLoss = it },
            label = "Financial Loss Amount (Optional)",
            tag = "incident_loss_field",
          )
        }
      }
    }

    // Original Message & Notes
    item {
      CyberCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SectionHeader(
            title = "Message & Statement (Optional)",
            subtitle = "Helps reconstruct exact social-engineering cues",
          )
          CyberTextField(
            value = originalMessage,
            onValueChange = { originalMessage = it },
            label = "Original SMS / Email Text",
            tag = "incident_message_field",
            maxLines = 5,
          )
          CyberTextField(
            value = userNotes,
            onValueChange = { userNotes = it },
            label = "Describe in your own words what happened",
            tag = "incident_notes_field",
            maxLines = 5,
          )
        }
      }
    }

    item {
      Button(
        onClick = {
          onGenerate(
            IncidentReportInput(
              victimName = victimName,
              contactInfo = contactInfo,
              incidentDateText = incidentDate,
              suspiciousUrl = suspiciousUrl,
              senderOrSource = senderSource,
              originalMessage = originalMessage,
              channel = channel,
              interaction = interaction,
              exposedData = exposedData,
              financialLossText = financialLoss,
              userNotes = userNotes,
            )
          )
        },
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("generate_incident_report_button"),
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = RiskHigh,
            contentColor = CyberTextPrimary,
          ),
      ) {
        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Generate Incident Report", style = MaterialTheme.typography.labelLarge)
      }
      Spacer(Modifier.height(10.dp))
    }
  }
}

@Composable
private fun IncidentReportPreview(
  report: IncidentReportData,
  onEdit: () -> Unit,
  onBack: () -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val accent = report.overallSeverity.accentColor()

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("incident_preview_back")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Close report",
              tint = CyberTextPrimary,
            )
          }
          Column {
            Text(
              text = "Incident Report Ready",
              style = MaterialTheme.typography.titleLarge,
              color = CyberTextPrimary,
            )
            Text(
              text = report.referenceId,
              style = MaterialTheme.typography.labelSmall,
              color = ElectricBlue,
            )
          }
        }
        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_incident_button")) {
          Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = "Edit incident details",
            tint = CyberTextSecondary,
          )
        }
      }
    }

    // Severity & Executive Summary
    item {
      CyberCard(borderColor = accent.copy(alpha = 0.55f)) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "How It Happened",
              style = MaterialTheme.typography.titleMedium,
              color = CyberTextPrimary,
            )
            RiskBadgePill(level = report.overallSeverity)
          }
          Text(
            text = report.executiveSummary,
            style = MaterialTheme.typography.bodyMedium,
            color = CyberTextSecondary,
          )
        }
      }
    }

    // Export PDF CTA
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onEdit,
          modifier = Modifier.height(50.dp),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, CyberBorder),
        ) {
          Text("Edit", color = CyberTextPrimary)
        }
        Button(
          onClick = {
            IncidentPdfGenerator.generateAndShare(context, report)
              .onSuccess { onNotify("Incident Report PDF generated & ready to share.") }
              .onFailure { onNotify("Could not export PDF: ${it.message}") }
          },
          modifier = Modifier.weight(1f).height(50.dp).testTag("export_incident_pdf_button"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ElectricBlue,
              contentColor = CyberNavyBg,
            ),
        ) {
          Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Export Incident PDF", style = MaterialTheme.typography.labelLarge)
        }
      }
    }

    // Attack Timeline
    item {
      SectionHeader(
        title = "Attack Reconstruction Timeline",
        subtitle = "Step-by-step sequence based on your report and URL analysis",
      )
    }

    items(report.howItHappenedSteps, key = { it.stepNumber }) { step ->
      TimelineStepCard(step = step)
    }

    // Immediate Recovery Checklist
    item {
      SectionHeader(
        title = "Immediate Recovery Checklist",
        subtitle = "Prioritized actions based on what you shared or clicked",
      )
    }
    item {
      CyberCard(borderColor = RiskLow.copy(alpha = 0.4f)) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          report.immediateActionChecklist.forEach { action ->
            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = RiskLow,
                modifier = Modifier.padding(top = 2.dp).size(16.dp),
              )
              Text(
                text = action,
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextPrimary,
              )
            }
          }
        }
      }
    }

    item {
      DisclaimerStrip(text = report.forensicDisclaimer)
      Spacer(Modifier.height(10.dp))
    }
  }
}

@Composable
private fun TimelineStepCard(step: IncidentTimelineStep) {
  val accent = step.severity.accentColor()
  CyberCard(borderColor = accent.copy(alpha = 0.35f)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Box(
        modifier = Modifier.size(30.dp).clip(CircleShape).background(accent.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "${step.stepNumber}",
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          color = accent,
        )
      }
      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = step.phase,
          style = MaterialTheme.typography.labelSmall,
          color = accent,
        )
        Text(
          text = step.title,
          style = MaterialTheme.typography.titleSmall,
          color = CyberTextPrimary,
        )
        Text(
          text = step.detail,
          style = MaterialTheme.typography.bodySmall,
          color = CyberTextSecondary,
        )
      }
    }
  }
}

@Composable
private fun CyberTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  tag: String,
  mono: Boolean = false,
  maxLines: Int = 1,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label, color = CyberTextMuted) },
    singleLine = maxLines == 1,
    maxLines = maxLines,
    textStyle =
      if (mono) MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
      else MaterialTheme.typography.bodyMedium,
    shape = RoundedCornerShape(12.dp),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricBlue,
        unfocusedBorderColor = CyberBorder,
        focusedContainerColor = CyberNavyBg.copy(alpha = 0.7f),
        unfocusedContainerColor = CyberNavyBg.copy(alpha = 0.5f),
        cursorColor = ElectricBlue,
        focusedTextColor = CyberTextPrimary,
        unfocusedTextColor = CyberTextPrimary,
      ),
    modifier = Modifier.fillMaxWidth().testTag(tag),
  )
}
