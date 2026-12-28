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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ScanRecordEntity
import com.example.data.toRiskLevel
import com.example.data.toSourceType
import com.example.model.AnalyticsSummary
import com.example.model.RiskLevel
import com.example.ui.components.CyberCard
import com.example.ui.components.RecentRiskBarChart
import com.example.ui.components.RiskBadgePill
import com.example.ui.components.RiskDistributionDonut
import com.example.ui.components.SectionHeader
import com.example.ui.components.accentColor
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
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.viewmodel.HistoryFilterState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
  allScans: List<ScanRecordEntity>,
  filteredScans: List<ScanRecordEntity>,
  analytics: AnalyticsSummary,
  filter: HistoryFilterState,
  onQueryChange: (String) -> Unit,
  onLevelFilterChange: (RiskLevel?) -> Unit,
  onOpenRecord: (ScanRecordEntity) -> Unit,
  onDeleteRecord: (Long) -> Unit,
  onClearAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showClearDialog by remember { mutableStateOf(false) }

  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      containerColor = CyberSurfaceElevated,
      title = { Text("Clear Scan History?", color = CyberTextPrimary) },
      text = {
        Text(
          "All locally saved SQLite scan records will be permanently removed from this device.",
          color = CyberTextSecondary,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showClearDialog = false
            onClearAll()
          }
        ) {
          Text("Clear All", color = RiskHigh)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearDialog = false }) { Text("Cancel", color = CyberTextPrimary) }
      },
    )
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "History & Analytics",
            style = MaterialTheme.typography.titleLarge,
            color = CyberTextPrimary,
          )
          Text(
            text = "Stored locally in SQLite (Room)",
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextSecondary,
          )
        }
        if (allScans.isNotEmpty()) {
          TextButton(
            onClick = { showClearDialog = true },
            modifier = Modifier.height(48.dp).testTag("clear_history_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = null,
              tint = RiskHigh,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text("Clear", color = RiskHigh)
          }
        }
      }
    }

    // Analytics Donut & Recent Risk Chart
    item {
      CyberCard {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          RiskDistributionDonut(summary = analytics)
          if (allScans.isNotEmpty()) {
            RecentRiskBarChart(scans = allScans)
          }
        }
      }
    }

    // Search & Filter Controls
    item {
      OutlinedTextField(
        value = filter.query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().testTag("history_search_field"),
        placeholder = {
          Text(
            text = stringResource(R.string.hint_search_history),
            color = CyberTextMuted,
          )
        },
        leadingIcon = {
          Icon(Icons.Filled.Search, contentDescription = null, tint = ElectricBlue)
        },
        trailingIcon = {
          if (filter.query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }) {
              Icon(Icons.Filled.Clear, contentDescription = "Clear search", tint = CyberTextSecondary)
            }
          }
        },
        singleLine = true,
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
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val options: List<Pair<String, RiskLevel?>> =
          listOf(
            "All (${allScans.size})" to null,
            "Low (${analytics.lowCount})" to RiskLevel.LOW,
            "Medium (${analytics.mediumCount})" to RiskLevel.MEDIUM,
            "High (${analytics.highCount})" to RiskLevel.HIGH,
          )
        options.forEach { (label, level) ->
          val selected = filter.level == level
          FilterChip(
            selected = selected,
            onClick = { onLevelFilterChange(level) },
            label = { Text(label) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = (level?.accentColor() ?: ElectricBlue).copy(alpha = 0.18f),
                selectedLabelColor = level?.accentColor() ?: ElectricBlue,
                containerColor = CyberSurfaceElevated,
                labelColor = CyberTextSecondary,
              ),
          )
        }
      }
    }

    item {
      SectionHeader(title = "Scan Log (${filteredScans.size})")
    }

    if (filteredScans.isEmpty()) {
      item {
        CyberCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.History,
              contentDescription = null,
              tint = ElectricBlue.copy(alpha = 0.65f),
              modifier = Modifier.size(38.dp),
            )
            Text(
              text =
                if (allScans.isEmpty()) "No Scans Recorded Yet"
                else "No Matches for Current Filter",
              style = MaterialTheme.typography.titleMedium,
              color = CyberTextPrimary,
            )
            Text(
              text =
                if (allScans.isEmpty())
                  "Analyze any URL or QR code on the Scan tab — your history and analytics charts will update live."
                else "Try clearing your search text or selecting 'All'.",
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextSecondary,
            )
          }
        }
      }
    } else {
      items(filteredScans, key = { it.id }) { record ->
        val level = record.toRiskLevel()
        val timeText =
          remember(record.scannedAtMillis) {
            SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
              .format(Date(record.scannedAtMillis))
          }
        Surface(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { onOpenRecord(record) }
              .testTag("history_item_${record.id}"),
          shape = RoundedCornerShape(16.dp),
          color = CyberSurface,
          border = BorderStroke(1.dp, CyberBorder),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = level.accentColor().copy(alpha = 0.14f),
              border = BorderStroke(1.dp, level.accentColor().copy(alpha = 0.4f)),
              modifier = Modifier.size(50.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Text(
                  text = "${record.riskScore}",
                  fontFamily = SpaceGroteskFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 18.sp,
                  color = level.accentColor(),
                )
              }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = record.host,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = CyberTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
                RiskBadgePill(level = level)
              }
              Text(
                text = record.summaryLine,
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${record.toSourceType().label} • $timeText • ${record.indicatorCount} indicator(s)",
                style = MaterialTheme.typography.labelSmall,
                color = CyberTextMuted,
              )
            }
            IconButton(
              onClick = { onDeleteRecord(record.id) },
              modifier = Modifier.testTag("delete_scan_${record.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Delete scan",
                tint = CyberTextMuted,
              )
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(6.dp)) }
  }
}
