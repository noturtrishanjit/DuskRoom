package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.util.Range
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.PrecisionAdjustmentSlider
import com.example.ui.components.SubtleBadge
import com.example.ui.theme.DuskTheme
import com.example.ui.theme.DuskroomTheme
import kotlinx.coroutines.delay
import java.io.File

private data class CameraCapabilities(
    val hasFlash: Boolean = false,
    val supportsRaw: Boolean = false,
    val evRange: Range<Int>? = null,
    val evStep: Float = 0.33f,
    val isoRange: Range<Int>? = null,
    val minFocusDistance: Float = 0f
)

@OptIn(ExperimentalCamera2Interop::class)
@Composable
fun CameraScreen(
    onCapturedFile: (File, isRaw: Boolean) -> Unit,
    onBack: () -> Unit
) {
    DuskroomTheme(forceDark = true) {
        val colors = DuskTheme.colors
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current

        BackHandler(onBack = onBack)

        var hasCameraPermission by remember {
            mutableStateOf(
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
            )
        }

        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted -> hasCameraPermission = granted }

        LaunchedEffect(Unit) {
            if (!hasCameraPermission) {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        var useFrontCamera by remember { mutableStateOf(false) }
        var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
        var showGrid by remember { mutableStateOf(true) }
        var timerSeconds by remember { mutableIntStateOf(0) } // 0, 3, 10
        var countdown by remember { mutableIntStateOf(0) }
        var evIndex by remember { mutableIntStateOf(0) }
        var isCapturing by remember { mutableStateOf(false) }
        var statusHint by remember { mutableStateOf<String?>(null) }

        var capabilities by remember { mutableStateOf(CameraCapabilities()) }
        var boundCamera by remember { mutableStateOf<Camera?>(null) }
        var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
        val previewView = remember { PreviewView(context) }

        DisposableEffect(hasCameraPermission, useFrontCamera, flashMode) {
            if (!hasCameraPermission) return@DisposableEffect onDispose {}
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            val executor = ContextCompat.getMainExecutor(context)
            cameraProviderFuture.addListener({
                runCatching {
                    val provider = cameraProviderFuture.get()
                    provider.unbindAll()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setFlashMode(flashMode)
                        .build()
                    val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                    val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                    boundCamera = cam
                    imageCapture = capture

                    // Detect real hardware capabilities via Camera2
                    val c2Info = Camera2CameraInfo.from(cam.cameraInfo)
                    val evRange = cam.cameraInfo.exposureState.exposureCompensationRange
                    val evStep = cam.cameraInfo.exposureState.exposureCompensationStep.toFloat()
                    val isoRange = c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
                    val minFocus = c2Info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f
                    val caps = c2Info.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
                    val rawCap = caps?.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW) == true
                    val hasFlash = cam.cameraInfo.hasFlashUnit()

                    capabilities = CameraCapabilities(
                        hasFlash = hasFlash,
                        supportsRaw = rawCap,
                        evRange = if (evRange.lower != evRange.upper) evRange else null,
                        evStep = if (evStep > 0f) evStep else 0.33f,
                        isoRange = isoRange,
                        minFocusDistance = minFocus
                    )
                    evIndex = 0
                }.onFailure { err ->
                    statusHint = "Camera unavailable: ${err.localizedMessage ?: "No camera detected"}"
                }
            }, executor)

            onDispose {
                runCatching { cameraProviderFuture.get().unbindAll() }
            }
        }

        fun executeCapture() {
            val capture = imageCapture ?: return
            if (isCapturing) return
            isCapturing = true
            val outFile = File(context.cacheDir, "duskroom_cap_${System.currentTimeMillis()}.jpg")
            val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
            capture.takePicture(
                opts,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        isCapturing = false
                        onCapturedFile(outFile, false)
                    }
                    override fun onError(exception: ImageCaptureException) {
                        isCapturing = false
                        statusHint = exception.localizedMessage ?: "Capture failed."
                    }
                }
            )
        }

        LaunchedEffect(countdown) {
            if (countdown > 0) {
                delay(1000L)
                countdown--
                if (countdown == 0) executeCapture()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("camera_back_btn")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = colors.textPrimary)
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (capabilities.supportsRaw) {
                        SubtleBadge("RAW CAPABLE")
                    }
                    if (capabilities.hasFlash && !useFrontCamera) {
                        IconButton(onClick = {
                            flashMode = when (flashMode) {
                                ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
                                ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                else -> ImageCapture.FLASH_MODE_OFF
                            }
                        }) {
                            Icon(
                                when (flashMode) {
                                    ImageCapture.FLASH_MODE_ON -> Icons.Outlined.FlashOn
                                    ImageCapture.FLASH_MODE_AUTO -> Icons.Outlined.FlashAuto
                                    else -> Icons.Outlined.FlashOff
                                },
                                contentDescription = "Flash mode",
                                tint = if (flashMode != ImageCapture.FLASH_MODE_OFF) colors.accent else colors.textSecondary
                            )
                        }
                    }
                    IconButton(onClick = { showGrid = !showGrid }) {
                        Icon(Icons.Outlined.GridOn, "Toggle grid", tint = if (showGrid) colors.accent else colors.textSecondary)
                    }
                    IconButton(onClick = {
                        timerSeconds = when (timerSeconds) {
                            0 -> 3; 3 -> 10; else -> 0
                        }
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Timer, "Timer", tint = if (timerSeconds > 0) colors.accent else colors.textSecondary)
                            if (timerSeconds > 0) {
                                Text("${timerSeconds}s", color = colors.accent, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            if (!hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                        Text("Camera Access Required", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Grant camera permission to capture photos directly into Duskroom. Your images never leave your device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                        ) {
                            Text("Enable Camera", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                // Viewfinder
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.fillMaxSize()
                    )
                    if (showGrid) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val g = Color(0x40F5F5F2)
                            drawLine(g, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 0.75.dp.toPx())
                            drawLine(g, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 0.75.dp.toPx())
                            drawLine(g, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 0.75.dp.toPx())
                            drawLine(g, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 0.75.dp.toPx())
                        }
                    }
                    if (countdown > 0) {
                        Text(
                            text = "$countdown",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 68.sp),
                            color = colors.accent
                        )
                    }
                    statusHint?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warning,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(12.dp)
                                .background(Color(0xB3101010), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Bottom Camera Controls (shows ONLY hardware-supported controls)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(top = 12.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    capabilities.evRange?.let { range ->
                        PrecisionAdjustmentSlider(
                            label = "Exposure Comp (EV)",
                            value = evIndex.toFloat(),
                            range = range.lower.toFloat()..range.upper.toFloat(),
                            onValueChange = { idx ->
                                val intIdx = idx.toInt().coerceIn(range.lower, range.upper)
                                evIndex = intIdx
                                boundCamera?.cameraControl?.setExposureCompensationIndex(intIdx)
                            },
                            onReset = {
                                evIndex = 0
                                boundCamera?.cameraControl?.setExposureCompensationIndex(0)
                            },
                            formatValue = { "%+.1f EV".format(it * capabilities.evStep) }
                        )
                    }

                    // Honest hardware telemetry line
                    val capSummary = buildList {
                        capabilities.isoRange?.let { add("ISO ${it.lower}–${it.upper}") }
                        if (capabilities.minFocusDistance > 0f) add("AF/MF Ready")
                        if (capabilities.supportsRaw) add("DNG Sensor")
                    }.joinToString("  ·  ")
                    if (capSummary.isNotBlank()) {
                        Text(
                            text = capSummary,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp, letterSpacing = 1.0.sp),
                            color = colors.textMuted
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(48.dp))
                        // Precision shutter button
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, colors.accent, CircleShape)
                                .clickable(enabled = !isCapturing && countdown == 0) {
                                    if (timerSeconds > 0) countdown = timerSeconds else executeCapture()
                                }
                                .padding(6.dp)
                                .testTag("camera_shutter_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(if (isCapturing) colors.accent.copy(alpha = 0.5f) else colors.textPrimary)
                            )
                        }
                        IconButton(
                            onClick = { useFrontCamera = !useFrontCamera },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceSecondary)
                        ) {
                            Icon(Icons.Outlined.Cameraswitch, "Switch camera", tint = colors.textPrimary)
                        }
                    }
                }
            }
        }
    }
}
