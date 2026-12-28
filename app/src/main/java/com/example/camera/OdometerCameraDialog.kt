package com.example.camera

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Size
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.MaintenanceCalculator
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.Executors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OdometerCameraDialog(
    currentOdometerKm: Int,
    onDismiss: () -> Unit,
    onOdometerDetected: (Int) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var isTorchEnabled by remember { mutableStateOf(false) }
    var isScanningPaused by remember { mutableStateOf(false) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("وجّه الكاميرا ناحية عدّاد الكيلومترات") }
    var candidates by remember { mutableStateOf<List<Int>>(emptyList()) }
    var selectedText by remember { mutableStateOf("") }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val recognizer = remember {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            statusMessage = "تقدر تفتح المعرض وتختار صورة العدّاد"
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessingImage = true
            isScanningPaused = true
            statusMessage = "بنقرأ الأرقام من الصورة..."
            runCatching {
                val inputImage = InputImage.fromFilePath(context, uri)
                recognizer.process(inputImage)
                    .addOnSuccessListener { result ->
                        isProcessingImage = false
                        val found = OdometerOcrParser.extractCandidates(result.text, currentOdometerKm)
                        if (found.isNotEmpty()) {
                            candidates = found
                            selectedText = found.first().toString()
                            statusMessage = "اتعرفنا على القراءة — راجعها وأكّدها"
                        } else {
                            statusMessage = "مقدرناش نطلع رقم واضح، جرّب صورة تانية أو اكتبه يدوي"
                        }
                    }
                    .addOnFailureListener {
                        isProcessingImage = false
                        statusMessage = "حصلت مشكلة في قراءة الصورة، جرّب تاني"
                    }
            }.onFailure {
                isProcessingImage = false
                statusMessage = "تعذر فتح الصورة"
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            runCatching { recognizer.close() }
            analysisExecutor.shutdown()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF060E11))
            ) {
                if (hasCameraPermission) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val previewView = PreviewView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                            }

                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                runCatching {
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }

                                    var lastAnalysisTime = 0L
                                    val imageAnalysis = ImageAnalysis.Builder()
                                        .setTargetResolution(Size(1280, 720))
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()

                                    imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy: ImageProxy ->
                                        val now = System.currentTimeMillis()
                                        if (isScanningPaused || now - lastAnalysisTime < 450L) {
                                            imageProxy.close()
                                            return@setAnalyzer
                                        }
                                        val mediaImage = imageProxy.image
                                        if (mediaImage != null) {
                                            lastAnalysisTime = now
                                            val inputImage = InputImage.fromMediaImage(
                                                mediaImage,
                                                imageProxy.imageInfo.rotationDegrees
                                            )
                                            recognizer.process(inputImage)
                                                .addOnSuccessListener { result ->
                                                    val found = OdometerOcrParser.extractCandidates(
                                                        result.text,
                                                        currentOdometerKm
                                                    )
                                                    if (found.isNotEmpty() && !isScanningPaused) {
                                                        candidates = found
                                                        if (selectedText.isBlank()) {
                                                            selectedText = found.first().toString()
                                                        }
                                                        statusMessage = "لقينا قراءة! دوس عليها أو ثبّتها"
                                                    }
                                                }
                                                .addOnCompleteListener {
                                                    imageProxy.close()
                                                }
                                        } else {
                                            imageProxy.close()
                                        }
                                    }

                                    cameraProvider.unbindAll()
                                    val camera = cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        imageAnalysis
                                    )
                                    boundCamera = camera
                                }
                            }, ContextCompat.getMainExecutor(ctx))

                            previewView
                        }
                    )

                    // Sleek dashboard HUD viewfinder overlay
                    ScannerOverlay(
                        modifier = Modifier.fillMaxSize(),
                        isDetected = candidates.isNotEmpty()
                    )
                } else {
                    // Permission denied fallback view
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10323B)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "الكاميرا",
                                tint = Color(0xFF4AC2CE),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "اسمح باستخدام الكاميرا علشان تقرأ العدّاد",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "القراءة بتحصل على موبايلك بالكامل ومفيش أي صور بتطلع بره الجهاز.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFAEC4CB),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B6E7A)),
                            modifier = Modifier.testTag("grant_camera_button")
                        ) {
                            Text("فتح الكاميرا", color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("pick_odometer_photo_fallback")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = Color(0xFF4AC2CE),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("اختار صورة العدّاد", color = Color.White)
                        }
                    }
                }

                // Top controls bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .testTag("close_camera_scanner")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق",
                            tint = Color.White
                        )
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = Color(0xFF4AC2CE),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "قراءة العدّاد بالكاميرا",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (hasCameraPermission) {
                            IconButton(
                                onClick = {
                                    isTorchEnabled = !isTorchEnabled
                                    boundCamera?.cameraControl?.enableTorch(isTorchEnabled)
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (isTorchEnabled) Color(0xFF0B6E7A)
                                        else Color.Black.copy(alpha = 0.45f)
                                    )
                                    .testTag("toggle_torch_button")
                            ) {
                                Icon(
                                    imageVector = if (isTorchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                    contentDescription = "الفلاش",
                                    tint = Color.White
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                                .testTag("pick_odometer_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = "اختيار صورة من المعرض",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Bottom results and confirm sheet
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = Color(0xFF0F2127).copy(alpha = 0.96f),
                    tonalElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isProcessingImage) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color(0xFF4AC2CE),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = statusMessage,
                                color = Color(0xFFD5E6EB),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }

                        AnimatedVisibility(visible = candidates.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "الأرقام المقروءة (اضغط لاختيار):",
                                    color = Color(0xFF8AA8B1),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    candidates.forEach { reading ->
                                        val isSelected = selectedText == reading.toString()
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSelected) Color(0xFF0B6E7A) else Color(0xFF1A353E),
                                            modifier = Modifier
                                                .border(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) Color(0xFF6AD6E2) else Color(0xFF2B4D58),
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    selectedText = reading.toString()
                                                    isScanningPaused = true
                                                }
                                        ) {
                                            Text(
                                                text = "${MaintenanceCalculator.formatNumber(reading)} كم",
                                                color = Color.White,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = selectedText,
                                onValueChange = { input ->
                                    selectedText = input.filter { it.isDigit() }.take(7)
                                    isScanningPaused = true
                                },
                                label = { Text("القراءة بالكيلومتر", color = Color(0xFF9EBAC2)) },
                                placeholder = {
                                    Text(
                                        MaintenanceCalculator.formatNumber(currentOdometerKm),
                                        color = Color(0xFF56747D)
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color(0xFF4AC2CE),
                                    unfocusedBorderColor = Color(0xFF2C505B),
                                    cursorColor = Color(0xFF4AC2CE)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("camera_odometer_input")
                            )

                            if (isScanningPaused && hasCameraPermission) {
                                OutlinedButton(
                                    onClick = {
                                        isScanningPaused = false
                                        statusMessage = "وجّه الكاميرا ناحية العدّاد تاني"
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(56.dp)
                                ) {
                                    Text("مسح تاني", color = Color(0xFF6AD6E2), fontSize = 13.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                val parsed = selectedText.toIntOrNull()
                                if (parsed != null && parsed >= 0) {
                                    onOdometerDetected(parsed)
                                }
                            },
                            enabled = selectedText.toIntOrNull() != null,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF0B6E7A),
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFF1F3C45),
                                disabledContentColor = Color(0xFF6E8B94)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("confirm_camera_odometer")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "تأكيد وتحديث العدّاد",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerOverlay(
    modifier: Modifier = Modifier,
    isDetected: Boolean
) {
    Canvas(modifier = modifier) {
        val boxWidth = size.width * 0.84f
        val boxHeight = boxWidth * 0.34f
        val left = (size.width - boxWidth) / 2f
        val top = size.height * 0.30f
        val right = left + boxWidth
        val bottom = top + boxHeight
        val radius = CornerRadius(20.dp.toPx(), 20.dp.toPx())

        val cutoutPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(left, top, right, bottom),
                    cornerRadius = radius
                )
            )
        }

        clipPath(cutoutPath, clipOp = ClipOp.Difference) {
            drawRect(color = Color.Black.copy(alpha = 0.52f))
        }

        val frameColor = if (isDetected) Color(0xFF39C98E) else Color(0xFF4AC2CE)
        drawRoundRect(
            color = frameColor.copy(alpha = 0.45f),
            topLeft = Offset(left, top),
            size = androidx.compose.ui.geometry.Size(boxWidth, boxHeight),
            cornerRadius = radius,
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Corner ticks like a precision HUD viewfinder
        val tick = 26.dp.toPx()
        val strokeW = 4.dp.toPx()
        val corners = listOf(
            // Top-left
            Offset(left, top + tick) to Offset(left, top),
            Offset(left, top) to Offset(left + tick, top),
            // Top-right
            Offset(right - tick, top) to Offset(right, top),
            Offset(right, top) to Offset(right, top + tick),
            // Bottom-left
            Offset(left, bottom - tick) to Offset(left, bottom),
            Offset(left, bottom) to Offset(left + tick, bottom),
            // Bottom-right
            Offset(right - tick, bottom) to Offset(right, bottom),
            Offset(right, bottom) to Offset(right, bottom - tick)
        )
        corners.forEach { (start, end) ->
            drawLine(
                color = frameColor,
                start = start,
                end = end,
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}
