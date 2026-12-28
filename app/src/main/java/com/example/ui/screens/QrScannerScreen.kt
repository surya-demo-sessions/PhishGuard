package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.QrCodeHelper
import com.example.ui.components.CyberCard
import com.example.ui.components.DisclaimerStrip
import com.example.ui.components.SectionHeader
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
import com.example.viewmodel.QrUiState

private data class DemoQrItem(val title: String, val subtitle: String, val url: String)

private val EXPO_QR_DEMOS =
  listOf(
    DemoQrItem("Safe Portal QR", "Official GitHub sign-in link", "https://www.github.com/login"),
    DemoQrItem(
      "Lookalike Brand QR",
      "Homoglyph PayPal lure (demo)",
      "http://paypa1-secure-verify.xyz/login",
    ),
    DemoQrItem(
      "IP Address QR",
      "Raw IPv4 banking lure (demo)",
      "http://198.51.100.42:8080/bank/verify-otp",
    ),
  )

@Composable
fun QrScannerScreen(
  qrState: QrUiState,
  onOpenLiveCamera: () -> Unit,
  onPickImage: (android.net.Uri) -> Unit,
  onInspectDemoQr: (String) -> Unit,
  onScanExtractedUrl: (String) -> Unit,
  onReset: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        onPickImage(uri)
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SectionHeader(
        title = "QR Code Link Scanner",
        subtitle = "Upload a QR image to extract and inspect its link safely — never opens automatically.",
      )
    }

    // Upload Card (Zero-Permission Photo Picker)
    item {
      CyberCard(borderColor = ElectricBlue.copy(alpha = 0.35f)) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(64.dp)
                .clip(CircleShape)
                .background(ElectricBlue.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.QrCodeScanner,
              contentDescription = "QR Scanner",
              tint = ElectricBlue,
              modifier = Modifier.size(32.dp),
            )
          }
          Text(
            text = "Scan Live or Upload Image",
            style = MaterialTheme.typography.titleLarge,
            color = CyberTextPrimary,
          )
          Text(
            text = "Point your camera at any QR code or pick a PNG/JPG/WebP image (up to 5 MB). Links are never opened automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = CyberTextSecondary,
          )
          Button(
            onClick = onOpenLiveCamera,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("open_live_camera_button"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = ElectricBlue,
                contentColor = CyberNavyBg,
              ),
          ) {
            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_live_camera_qr), style = MaterialTheme.typography.labelLarge)
          }
          OutlinedButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upload_qr_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
          ) {
            Icon(
              Icons.Filled.UploadFile,
              contentDescription = null,
              tint = ElectricBlue,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              stringResource(R.string.action_pick_qr),
              style = MaterialTheme.typography.labelLarge,
              color = ElectricBlue,
            )
          }
        }
      }
    }

    // Active QR Decode State
    when (qrState) {
      QrUiState.Idle -> Unit
      QrUiState.Decoding -> {
        item {
          CyberCard {
            Row(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              CircularProgressIndicator(
                color = ElectricBlue,
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp,
              )
              Text(
                text = "Safely validating and decoding QR image…",
                style = MaterialTheme.typography.bodyMedium,
                color = CyberTextPrimary,
              )
            }
          }
        }
      }
      is QrUiState.Error -> {
        item {
          CyberCard(
            borderColor = RiskHigh.copy(alpha = 0.5f),
            containerColor = RiskHighBg,
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = RiskHigh)
                Text(
                  text = "QR Decoding Failed",
                  style = MaterialTheme.typography.titleMedium,
                  color = CyberTextPrimary,
                )
              }
              Text(
                text = qrState.message,
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextSecondary,
              )
              OutlinedButton(
                onClick = onReset,
                modifier = Modifier.height(48.dp),
              ) {
                Text("Dismiss")
              }
            }
          }
        }
      }
      is QrUiState.Decoded -> {
        item {
          CyberCard(borderColor = RiskLow.copy(alpha = 0.45f)) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = "Decoded QR Payload",
                style = MaterialTheme.typography.titleMedium,
                color = RiskLow,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                qrState.previewBitmap?.let { bmp ->
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    modifier = Modifier.size(84.dp),
                  ) {
                    Image(
                      bitmap = bmp.asImageBitmap(),
                      contentDescription = "Decoded QR code preview",
                      modifier = Modifier.fillMaxSize().padding(6.dp),
                    )
                  }
                }
                Surface(
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(12.dp),
                  color = CyberNavyBg.copy(alpha = 0.75f),
                  border = BorderStroke(1.dp, CyberBorder),
                ) {
                  Text(
                    text = qrState.payload,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.5.sp,
                    color = CyberTextPrimary,
                    modifier = Modifier.padding(10.dp),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedButton(
                  onClick = onReset,
                  modifier = Modifier.height(48.dp),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Text("Clear")
                }
                Button(
                  onClick = { onScanExtractedUrl(qrState.payload) },
                  modifier = Modifier.weight(1f).height(48.dp).testTag("scan_qr_payload_button"),
                  shape = RoundedCornerShape(12.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = ElectricBlue,
                      contentColor = CyberNavyBg,
                    ),
                ) {
                  Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Run Risk Assessment")
                }
              }
            }
          }
        }
      }
    }

    // Built-in Project Expo Demo QR Codes
    item {
      SectionHeader(
        title = "Project Expo Demo QR Codes",
        subtitle = "Tap any generated QR code below to preview & analyze it without needing a second screen.",
      )
    }
    items(EXPO_QR_DEMOS) { demo ->
      val qrBitmap = remember(demo.url) { QrCodeHelper.generateDemoQrBitmap(demo.url, 180) }
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onInspectDemoQr(demo.url) }
            .testTag("demo_qr_${demo.title.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(16.dp),
        color = CyberSurfaceElevated,
        border = BorderStroke(1.dp, CyberBorder),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (qrBitmap != null) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = Color.White,
              modifier = Modifier.size(62.dp),
            ) {
              Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = "${demo.title} QR code",
                modifier = Modifier.fillMaxSize().padding(4.dp),
              )
            }
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = demo.title, style = MaterialTheme.typography.titleMedium, color = CyberTextPrimary)
            Text(text = demo.subtitle, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
            Text(
              text = demo.url,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.5.sp,
              color = CyberTextMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    item {
      DisclaimerStrip(
        text = "Watch out for \"quishing\" (QR phishing) on parking meters, flyers, and refund messages. Always inspect the decoded domain first."
      )
      Spacer(Modifier.height(6.dp))
    }
  }
}
