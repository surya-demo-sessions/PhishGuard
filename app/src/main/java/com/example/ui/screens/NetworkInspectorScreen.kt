package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.NetworkAndCurlEngine
import com.example.model.CurlFetchResult
import com.example.model.NetworkAnalysisResult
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
fun NetworkInspectorScreen(
  urlInput: String,
  networkResult: NetworkAnalysisResult?,
  curlResult: CurlFetchResult?,
  isAnalyzingNetwork: Boolean,
  isFetchingSource: Boolean,
  errorMessage: String?,
  onUrlChange: (String) -> Unit,
  onRunNetworkAnalysis: (String) -> Unit,
  onRunCurlFetch: (String) -> Unit,
  onBack: () -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var showAllHeaders by remember { mutableStateOf(false) }

  val saveDocumentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
      val currentFetch = curlResult ?: return@rememberLauncherForActivityResult
      if (uri == null) return@rememberLauncherForActivityResult
      scope.launch {
        val saved =
          withContext(Dispatchers.IO) {
            runCatching {
              context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(currentFetch.toPlainTextExport().toByteArray(Charsets.UTF_8))
              } ?: error("Could not open destination file.")
            }
          }
        saved
          .onSuccess { onNotify("Plain-text source saved (${currentFetch.suggestedFileName}).") }
          .onFailure { onNotify("Failed to save file: ${it.localizedMessage}") }
      }
    }

  val busy = isAnalyzingNetwork || isFetchingSource

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Header
    item {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("network_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = CyberTextPrimary,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.network_inspector_title),
            style = MaterialTheme.typography.titleLarge,
            color = CyberTextPrimary,
          )
          Text(
            text = stringResource(R.string.network_inspector_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextSecondary,
          )
        }
      }
    }

    // Explicit Safety Notice
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = RiskMediumBg,
        border = BorderStroke(1.dp, RiskMedium.copy(alpha = 0.55f)),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = "Live connection warning",
            tint = RiskMedium,
            modifier = Modifier.size(18.dp).padding(top = 1.dp),
          )
          Text(
            text = "Explicit live inspection: Tapping either button contacts the remote host, which can expose your IP address to a suspicious site. Source is saved purely as plain text (512 KB cap) and is never executed. Private/local IPs are blocked.",
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextPrimary,
          )
        }
      }
    }

    // Target URL + Action Buttons
    item {
      CyberCard(borderColor = ElectricBlue.copy(alpha = 0.35f)) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedTextField(
            value = urlInput,
            onValueChange = onUrlChange,
            modifier = Modifier.fillMaxWidth().testTag("network_url_input"),
            label = { Text("Target URL (http:// or https://)") },
            placeholder = {
              Text(
                text = "https://example.com",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                color = CyberTextMuted,
              )
            },
            trailingIcon = {
              if (urlInput.isNotEmpty()) {
                IconButton(onClick = { onUrlChange("") }) {
                  Icon(
                    imageVector = Icons.Filled.Clear,
                    contentDescription = "Clear URL",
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
              KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { if (!busy) onRunNetworkAnalysis(urlInput) }),
            shape = RoundedCornerShape(12.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricBlue,
                unfocusedBorderColor = CyberBorder,
                focusedContainerColor = CyberNavyBg.copy(alpha = 0.7f),
                unfocusedContainerColor = CyberNavyBg.copy(alpha = 0.55f),
                cursorColor = ElectricBlue,
              ),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { onRunNetworkAnalysis(urlInput) },
              enabled = !busy,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = ElectricBlue,
                  contentColor = CyberNavyBg,
                ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(50.dp).testTag("run_network_analysis_button"),
            ) {
              if (isAnalyzingNetwork) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  color = CyberNavyBg,
                  strokeWidth = 2.dp,
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.NetworkCheck,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              }
              Spacer(Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.action_analyze_network),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            OutlinedButton(
              onClick = { onRunCurlFetch(urlInput) },
              enabled = !busy,
              border = BorderStroke(1.dp, CyberIndigo),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricBlue),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(50.dp).testTag("run_curl_fetch_button"),
            ) {
              if (isFetchingSource) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  color = ElectricBlue,
                  strokeWidth = 2.dp,
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.Download,
                  contentDescription = null,
                  tint = ElectricBlue,
                  modifier = Modifier.size(18.dp),
                )
              }
              Spacer(Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.action_curl_download),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // Error Banner
    if (!errorMessage.isNullOrBlank()) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = RiskHighBg,
          border = BorderStroke(1.dp, RiskHighBorder),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.Warning,
              contentDescription = "Inspection error",
              tint = RiskHigh,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = errorMessage,
              style = MaterialTheme.typography.bodySmall,
              color = CyberTextPrimary,
            )
          }
        }
      }
    }

    // NETWORK ANALYSIS RESULTS
    if (networkResult != null) {
      item {
        SectionHeader(
          title = "Device ↔ Site Network Analysis",
          subtitle = "${networkResult.host}:${networkResult.port} • ${networkResult.totalMs} ms total",
        )
      }

      // Visual Path Diagram
      item { NetworkPathDiagramCard(result = networkResult) }

      // Latency Breakdown
      item { LatencyBreakdownCard(result = networkResult) }

      // Device Network & Resolved IPs
      item { DeviceAndIpCard(result = networkResult) }

      // TLS Certificate Details
      networkResult.tlsInfo?.let { tls ->
        item {
          CyberCard(
            borderColor = if (tls.isCurrentlyValid) RiskLow.copy(alpha = 0.45f) else RiskHigh.copy(alpha = 0.55f)
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Lock,
                  contentDescription = "TLS certificate",
                  tint = if (tls.isCurrentlyValid) RiskLow else RiskHigh,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "TLS Certificate (${tls.protocol})",
                  style = MaterialTheme.typography.titleMedium,
                  color = CyberTextPrimary,
                )
              }
              InfoLine("Status", if (tls.isCurrentlyValid) "Valid (${tls.daysUntilExpiry} days left)" else "Expired / Invalid")
              InfoLine("Cipher", tls.cipherSuite)
              InfoLine("Window", "${tls.validFrom} → ${tls.validUntil}")
              InfoLine("Issuer", tls.issuer)
              InfoLine("Subject", tls.subject)
            }
          }
        }
      }

      // Redirect Chain
      if (networkResult.redirectChain.isNotEmpty()) {
        item {
          CyberCard {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Redirect Chain (${networkResult.redirectChain.size} hop${if (networkResult.redirectChain.size == 1) "" else "s"})",
                style = MaterialTheme.typography.titleMedium,
                color = CyberTextPrimary,
              )
              networkResult.redirectChain.forEach { hop ->
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = if (hop.protocolDowngraded) RiskHighBg else CyberSurfaceElevated,
                  border = BorderStroke(1.dp, if (hop.protocolDowngraded) RiskHighBorder else CyberBorder),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = "Hop #${hop.hopNumber} • HTTP ${hop.statusCode}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hop.protocolDowngraded) RiskHigh else ElectricBlue,
                      )
                      Text(
                        text = "${hop.latencyMs} ms",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        color = CyberTextSecondary,
                      )
                    }
                    Text(
                      text = hop.url,
                      fontFamily = JetBrainsMonoFontFamily,
                      fontSize = 11.5.sp,
                      color = CyberTextPrimary,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (!hop.location.isNullOrBlank()) {
                      Text(
                        text = "→ ${hop.location}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = if (hop.protocolDowngraded) RiskHigh else CyberTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Security Headers Audit
      item {
        CyberCard {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "HTTP Security Headers (${networkResult.securityHeadersPresent.size}/5)",
              style = MaterialTheme.typography.titleMedium,
              color = CyberTextPrimary,
            )
            networkResult.securityHeadersPresent.forEach { header ->
              HeaderAuditRow(name = header, present = true)
            }
            networkResult.securityHeadersMissing.forEach { header ->
              HeaderAuditRow(name = header, present = false)
            }
          }
        }
      }

      if (networkResult.warnings.isNotEmpty()) {
        item { WarningsCard(title = "Network Warnings", warnings = networkResult.warnings) }
      }
    }

    // CURL PLAIN-TEXT SOURCE RESULT
    if (curlResult != null) {
      item {
        SectionHeader(
          title = "cURL Plain-Text Source Capture",
          subtitle = "HTTP ${curlResult.statusCode} • ${curlResult.byteCount} bytes • ${curlResult.elapsedMs} ms",
        )
      }

      item {
        CyberCard(borderColor = CyberIndigo.copy(alpha = 0.55f)) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Command preview
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = CyberNavyBg,
              border = BorderStroke(1.dp, CyberBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = curlResult.curlCommandPreview(),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.5.sp,
                color = ElectricBlue,
                modifier = Modifier.padding(10.dp).horizontalScroll(rememberScrollState()),
              )
            }

            InfoLine("Final URL", curlResult.finalUrl)
            InfoLine("Content-Type", curlResult.contentType)
            InfoLine(
              "Size",
              "${curlResult.byteCount} bytes${if (curlResult.truncated) " (truncated at 512 KB)" else ""}",
            )
            InfoLine("Suggested File", curlResult.suggestedFileName)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = { saveDocumentLauncher.launch(curlResult.suggestedFileName) },
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = ElectricBlue,
                    contentColor = CyberNavyBg,
                  ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("save_source_txt_button"),
              ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(text = stringResource(R.string.action_save_txt), maxLines = 1)
              }

              OutlinedButton(
                onClick = {
                  NetworkAndCurlEngine.sharePlainTextFile(context, curlResult)
                    .onFailure { onNotify("Could not share file: ${it.localizedMessage}") }
                },
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("share_source_txt_button"),
              ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(text = stringResource(R.string.action_share_txt), maxLines = 1)
              }
            }
          }
        }
      }

      if (curlResult.warnings.isNotEmpty()) {
        item { WarningsCard(title = "Passive Source Observations", warnings = curlResult.warnings) }
      }

      // Response Headers (expandable)
      if (curlResult.headers.isNotEmpty()) {
        item {
          CyberCard {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Response Headers (${curlResult.headers.size})",
                  style = MaterialTheme.typography.titleMedium,
                  color = CyberTextPrimary,
                )
                TextButton(onClick = { showAllHeaders = !showAllHeaders }) {
                  Text(if (showAllHeaders) "Hide" else "Show all", color = ElectricBlue)
                }
              }
              val displayed = if (showAllHeaders) curlResult.headers else curlResult.headers.take(5)
              displayed.forEach { (k, v) -> InfoLine(k, v) }
            }
          }
        }
      }

      // Plain-text Source Preview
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
                imageVector = Icons.Filled.Code,
                contentDescription = "Source preview",
                tint = ElectricBlue,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Source Preview (Plain Text)",
                style = MaterialTheme.typography.titleMedium,
                color = CyberTextPrimary,
              )
            }
            val previewText =
              remember(curlResult.bodyText) {
                if (curlResult.bodyText.length > 6000) {
                  curlResult.bodyText.take(6000) +
                    "\n\n… [Preview clipped at 6,000 chars — tap Save as .txt for the full ${curlResult.byteCount}-byte capture]"
                } else {
                  curlResult.bodyText.ifBlank { "(Empty response body)" }
                }
              }
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .heightIn(min = 120.dp, max = 380.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(CyberNavyBg)
                  .border(1.dp, CyberBorder, RoundedCornerShape(10.dp))
                  .padding(10.dp)
                  .horizontalScroll(rememberScrollState()),
            ) {
              Text(
                text = previewText,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = CyberTextPrimary,
              )
            }
          }
        }
      }
    }

    item {
      DisclaimerStrip(
        text = "PHISHGUARD downloads source strictly as plain text and inspects transport metadata only. It never executes JavaScript or submits credentials."
      )
      Spacer(Modifier.height(10.dp))
    }
  }
}

@Composable
private fun NetworkPathDiagramCard(result: NetworkAnalysisResult) {
  CyberCard {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "Connection Path",
        style = MaterialTheme.typography.titleMedium,
        color = CyberTextPrimary,
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        PathNode("Device", result.deviceNetwork.transportLabel, ElectricBlue)
        Icon(
          Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          tint = CyberTextMuted,
          modifier = Modifier.size(16.dp),
        )
        PathNode("DNS", "${result.dnsLookupMs} ms", CyberIndigo)
        Icon(
          Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          tint = CyberTextMuted,
          modifier = Modifier.size(16.dp),
        )
        PathNode(
          "TCP:${result.port}",
          result.tcpConnectMs?.let { "$it ms" } ?: "Fail",
          if (result.tcpConnectMs != null) RiskLow else RiskHigh,
        )
        if (result.scheme == "https") {
          Icon(
            Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = CyberTextMuted,
            modifier = Modifier.size(16.dp),
          )
          PathNode(
            "TLS",
            result.tlsHandshakeMs?.let { "$it ms" } ?: "N/A",
            if (result.tlsInfo?.isCurrentlyValid == true) RiskLow else RiskMedium,
          )
        }
        Icon(
          Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          tint = CyberTextMuted,
          modifier = Modifier.size(16.dp),
        )
        PathNode(
          "HTTP",
          result.statusCode?.toString() ?: "Err",
          if ((result.statusCode ?: 500) < 400) RiskLow else RiskHigh,
        )
      }
    }
  }
}

@Composable
private fun PathNode(label: String, detail: String, color: Color) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = color.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(text = label, style = MaterialTheme.typography.labelLarge, color = CyberTextPrimary)
      Text(
        text = detail,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 10.5.sp,
        color = color,
      )
    }
  }
}

@Composable
private fun LatencyBreakdownCard(result: NetworkAnalysisResult) {
  val maxMs = maxOf(result.totalMs, 1L).toFloat()
  CyberCard {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "Timing Breakdown",
        style = MaterialTheme.typography.titleMedium,
        color = CyberTextPrimary,
      )
      TimingBar("DNS Resolution", result.dnsLookupMs, maxMs, CyberIndigo)
      result.tcpConnectMs?.let { TimingBar("TCP Connect RTT", it, maxMs, ElectricBlue) }
      result.tlsHandshakeMs?.let { TimingBar("TLS Handshake", it, maxMs, RiskLow) }
      result.httpTtfbMs?.let { TimingBar("HTTP First Hop TTFB", it, maxMs, RiskMedium) }
    }
  }
}

@Composable
private fun TimingBar(label: String, ms: Long, maxMs: Float, color: Color) {
  Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(text = label, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
      Text(
        text = "$ms ms",
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = color,
      )
    }
    LinearProgressIndicator(
      progress = { (ms / maxMs).coerceIn(0.03f, 1f) },
      modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
      color = color,
      trackColor = CyberSurfaceElevated,
      strokeCap = StrokeCap.Round,
    )
  }
}

@Composable
private fun DeviceAndIpCard(result: NetworkAnalysisResult) {
  val dev = result.deviceNetwork
  CyberCard {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Router,
          contentDescription = "Device network",
          tint = ElectricBlue,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Device & DNS Endpoint",
          style = MaterialTheme.typography.titleMedium,
          color = CyberTextPrimary,
        )
      }
      InfoLine("Transport", "${dev.transportLabel}${if (dev.isVpnActive) " + VPN" else ""}")
      InfoLine("Metered / Valid", "${if (dev.isMetered) "Metered" else "Unmetered"} • ${if (dev.isValidated) "Validated" else "Unvalidated"}")
      dev.linkInterface?.let { InfoLine("Interface", it) }
      if (dev.localDnsServers.isNotEmpty()) {
        InfoLine("Local DNS", dev.localDnsServers.joinToString(", "))
      }
      HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 4.dp))
      InfoLine("IP Class", result.ipClassification)
      InfoLine("Resolved IPs", result.resolvedIps.joinToString(", ").ifBlank { "None" })
      result.statusCode?.let { InfoLine("Final HTTP", "$it • ${result.contentType ?: "unknown"}") }
    }
  }
}

@Composable
private fun HeaderAuditRow(name: String, present: Boolean) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = if (present) Icons.Filled.CheckCircle else Icons.Filled.Warning,
        contentDescription = null,
        tint = if (present) RiskLow else RiskMedium,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = name,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 11.5.sp,
        color = CyberTextPrimary,
      )
    }
    Text(
      text = if (present) "Present" else "Missing",
      style = MaterialTheme.typography.labelSmall,
      color = if (present) RiskLow else RiskMedium,
    )
  }
}

@Composable
private fun WarningsCard(title: String, warnings: List<String>) {
  CyberCard(borderColor = RiskMedium.copy(alpha = 0.45f)) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(text = title, style = MaterialTheme.typography.titleMedium, color = RiskMedium)
      warnings.forEach { w ->
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = RiskMedium,
            modifier = Modifier.size(15.dp).padding(top = 2.dp),
          )
          Text(text = w, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
        }
      }
    }
  }
}

@Composable
private fun InfoLine(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = CyberTextMuted,
      modifier = Modifier.width(102.dp),
    )
    Text(
      text = value,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 11.5.sp,
      color = CyberTextPrimary,
      modifier = Modifier.weight(1f),
    )
  }
}
