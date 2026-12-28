package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.engine.QrCodeHelper
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberNavyBg
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RiskHigh
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun LiveQrCameraScreen(
  onQrDecoded: (String) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onClose)
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val haptics = LocalHapticFeedback.current

  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var permissionDenied by remember { mutableStateOf(false) }
  var cameraError by remember { mutableStateOf<String?>(null) }
  var torchEnabled by remember { mutableStateOf(false) }
  var hasTorch by remember { mutableStateOf(false) }
  var boundCamera by remember { mutableStateOf<Camera?>(null) }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasPermission = granted
      permissionDenied = !granted
    }

  LaunchedEffect(Unit) {
    if (!hasPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
  val alreadyDecoded = remember { AtomicBoolean(false) }
  val previewView = remember {
    PreviewView(context).apply {
      scaleType = PreviewView.ScaleType.FILL_CENTER
    }
  }

  DisposableEffect(hasPermission, lifecycleOwner) {
    var provider: ProcessCameraProvider? = null
    if (hasPermission) {
      val future = ProcessCameraProvider.getInstance(context)
      future.addListener(
        {
          try {
            val cameraProvider = future.get()
            provider = cameraProvider
            val preview =
              Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
              }
            val analyzer =
              ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { analysis ->
                  analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    try {
                      if (!alreadyDecoded.get()) {
                        val decoded = QrCodeHelper.decodeImageProxy(imageProxy)
                        if (!decoded.isNullOrBlank() && alreadyDecoded.compareAndSet(false, true)) {
                          ContextCompat.getMainExecutor(context).execute {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onQrDecoded(decoded)
                          }
                        }
                      }
                    } finally {
                      imageProxy.close()
                    }
                  }
                }
            cameraProvider.unbindAll()
            val camera =
              cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analyzer,
              )
            boundCamera = camera
            hasTorch = camera.cameraInfo.hasFlashUnit()
            cameraError = null
          } catch (_: Exception) {
            cameraError =
              "Unable to start the rear camera on this device. You can still upload a QR image from your gallery."
          }
        },
        ContextCompat.getMainExecutor(context),
      )
    }
    onDispose {
      try {
        provider?.unbindAll()
      } catch (_: Exception) {
      }
      boundCamera = null
    }
  }

  DisposableEffect(Unit) {
    onDispose { analysisExecutor.shutdown() }
  }

  Box(modifier = modifier.fillMaxSize().background(CyberNavyBg)) {
    when {
      hasPermission && cameraError == null -> {
        AndroidView(
          factory = { previewView },
          modifier = Modifier.fillMaxSize().testTag("camera_preview_view"),
        )
        ScannerViewfinderOverlay(modifier = Modifier.fillMaxSize())
      }
      cameraError != null -> {
        PermissionOrErrorFallback(
          title = "Camera Unavailable",
          message = cameraError.orEmpty(),
          primaryLabel = "Go Back",
          onPrimary = onClose,
          isError = true,
        )
      }
      else -> {
        PermissionOrErrorFallback(
          title = if (permissionDenied) "Camera Permission Denied" else "Camera Access Required",
          message =
            if (permissionDenied)
              "PhishGuard needs camera access to scan QR codes live. You can grant permission or go back and upload a QR image instead."
            else
              "Allow camera access to scan QR codes in real time. PhishGuard never opens decoded links automatically.",
          primaryLabel = "Grant Camera Permission",
          onPrimary = { permissionLauncher.launch(Manifest.permission.CAMERA) },
          secondaryLabel = "Upload Image Instead",
          onSecondary = onClose,
          isError = permissionDenied,
        )
      }
    }

    // Top Controls Overlay
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Surface(
        shape = CircleShape,
        color = CyberNavyBg.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, CyberBorder),
      ) {
        IconButton(onClick = onClose, modifier = Modifier.testTag("camera_close_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Close camera scanner",
            tint = CyberTextPrimary,
          )
        }
      }

      if (hasPermission && cameraError == null) {
        Surface(
          shape = RoundedCornerShape(50),
          color = CyberNavyBg.copy(alpha = 0.72f),
          border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Shield,
              contentDescription = null,
              tint = ElectricBlue,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "SAFE LIVE SCAN",
              style = MaterialTheme.typography.labelSmall,
              color = ElectricBlue,
            )
          }
        }
      }

      if (hasPermission && hasTorch && cameraError == null) {
        Surface(
          shape = CircleShape,
          color =
            if (torchEnabled) ElectricBlue.copy(alpha = 0.25f)
            else CyberNavyBg.copy(alpha = 0.72f),
          border = BorderStroke(1.dp, if (torchEnabled) ElectricBlue else CyberBorder),
        ) {
          IconButton(
            onClick = {
              val next = !torchEnabled
              torchEnabled = next
              boundCamera?.cameraControl?.enableTorch(next)
            },
            modifier = Modifier.testTag("camera_torch_button"),
          ) {
            Icon(
              imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
              contentDescription = if (torchEnabled) "Turn off flashlight" else "Turn on flashlight",
              tint = if (torchEnabled) ElectricBlue else CyberTextPrimary,
            )
          }
        }
      } else {
        Spacer(Modifier.size(48.dp))
      }
    }

    // Bottom Helper Caption while live camera is active
    if (hasPermission && cameraError == null) {
      Surface(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        shape = RoundedCornerShape(16.dp),
        color = CyberNavyBg.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, CyberBorder),
      ) {
        Text(
          text = "Align a QR code inside the frame. Decoded links are inspected offline before you ever open them.",
          style = MaterialTheme.typography.bodySmall,
          color = CyberTextPrimary,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
      }
    }
  }
}

@Composable
private fun ScannerViewfinderOverlay(modifier: Modifier = Modifier) {
  val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
  val lineProgress by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1900, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "scan_line_y",
    )

  Canvas(modifier = modifier) {
    val boxSize = minOf(size.width, size.height) * 0.68f
    val left = (size.width - boxSize) / 2f
    val top = (size.height - boxSize) / 2f - 24.dp.toPx()
    val cornerRadius = 22.dp.toPx()

    val cutoutPath =
      Path().apply {
        addRoundRect(
          RoundRect(
            rect = Rect(left, top, left + boxSize, top + boxSize),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
          )
        )
      }

    // Dim area outside the viewfinder
    clipPath(cutoutPath, clipOp = ClipOp.Difference) {
      drawRect(color = CyberNavyBg.copy(alpha = 0.62f), size = size)
    }

    // Corner brackets
    val bracketLen = 30.dp.toPx()
    val stroke = 4.dp.toPx()
    val bracketColor = ElectricBlue
    val right = left + boxSize
    val bottom = top + boxSize

    // Top-left
    drawLine(bracketColor, Offset(left, top + bracketLen), Offset(left, top), stroke, StrokeCap.Round)
    drawLine(bracketColor, Offset(left, top), Offset(left + bracketLen, top), stroke, StrokeCap.Round)
    // Top-right
    drawLine(bracketColor, Offset(right - bracketLen, top), Offset(right, top), stroke, StrokeCap.Round)
    drawLine(bracketColor, Offset(right, top), Offset(right, top + bracketLen), stroke, StrokeCap.Round)
    // Bottom-left
    drawLine(bracketColor, Offset(left, bottom - bracketLen), Offset(left, bottom), stroke, StrokeCap.Round)
    drawLine(bracketColor, Offset(left, bottom), Offset(left + bracketLen, bottom), stroke, StrokeCap.Round)
    // Bottom-right
    drawLine(bracketColor, Offset(right - bracketLen, bottom), Offset(right, bottom), stroke, StrokeCap.Round)
    drawLine(bracketColor, Offset(right, bottom), Offset(right, bottom - bracketLen), stroke, StrokeCap.Round)

    // Animated scan line
    val scanY = top + 14.dp.toPx() + (boxSize - 28.dp.toPx()) * lineProgress
    drawLine(
      color = ElectricBlue.copy(alpha = 0.9f),
      start = Offset(left + 14.dp.toPx(), scanY),
      end = Offset(right - 14.dp.toPx(), scanY),
      strokeWidth = 2.5.dp.toPx(),
      cap = StrokeCap.Round,
    )
    drawRect(
      color = ElectricBlue.copy(alpha = 0.14f),
      topLeft = Offset(left + 14.dp.toPx(), scanY - 12.dp.toPx()),
      size = Size(boxSize - 28.dp.toPx(), 12.dp.toPx()),
    )
  }
}

@Composable
private fun PermissionOrErrorFallback(
  title: String,
  message: String,
  primaryLabel: String,
  onPrimary: () -> Unit,
  secondaryLabel: String? = null,
  onSecondary: (() -> Unit)? = null,
  isError: Boolean = false,
) {
  Box(
    modifier = Modifier.fillMaxSize().padding(28.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = CyberSurface,
      border = BorderStroke(1.dp, if (isError) RiskHigh.copy(alpha = 0.5f) else CyberBorder),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.CameraAlt,
          contentDescription = null,
          tint = if (isError) RiskHigh else ElectricBlue,
          modifier = Modifier.size(44.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = CyberTextPrimary,
          textAlign = TextAlign.Center,
        )
        Text(
          text = message,
          style = MaterialTheme.typography.bodySmall,
          color = CyberTextSecondary,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Button(
          onClick = onPrimary,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("camera_permission_primary"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ElectricBlue,
              contentColor = CyberNavyBg,
            ),
        ) {
          Text(primaryLabel, style = MaterialTheme.typography.labelLarge)
        }
        if (secondaryLabel != null && onSecondary != null) {
          OutlinedButton(
            onClick = onSecondary,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(secondaryLabel, color = CyberTextPrimary)
          }
        }
      }
    }
  }
}
