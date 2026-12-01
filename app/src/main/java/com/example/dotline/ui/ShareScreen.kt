package com.example.dotline.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.example.dotline.game.Puzzle
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.EncodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun ShareScreen(puzzle: Puzzle, onBack: () -> Unit) {
    val matrix = remember(puzzle) {
        QRCodeWriter().encode(puzzle.code, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 0))
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(20.dp))
        Text("Share", color = Palette.Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(32.dp))
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .shadow(18.dp, RoundedCornerShape(28.dp), ambientColor = Palette.Shadow, spotColor = Palette.Shadow)
                .clip(RoundedCornerShape(28.dp))
                .background(Palette.Surface)
                .padding(28.dp)
        ) {
            val module = size.width / matrix.width
            for (x in 0 until matrix.width) {
                for (y in 0 until matrix.height) {
                    if (matrix[x, y]) {
                        drawRoundRect(
                            Palette.Ink,
                            topLeft = Offset(x * module, y * module),
                            size = Size(module * 1.02f, module * 1.02f),
                            cornerRadius = CornerRadius(module * 0.25f),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("${puzzle.size}×${puzzle.size} puzzle", color = Palette.Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Ask a friend to tap Scan in Dotline and point the camera here",
            color = Palette.Muted,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
        )
        val friendTime = puzzle.friendTimeMs
        if (friendTime != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Includes your time ${formatTime(friendTime)}; they see it after solving",
                color = Palette.Muted,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.weight(1f))
        BottomPill("Back", Icons.AutoMirrored.Rounded.ArrowBack, onBack)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun ScanScreen(onScanned: (Puzzle) -> Unit, onHistory: () -> Unit, onPlay: () -> Unit, from: Screen) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnScanned by rememberUpdatedState(onScanned)
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(Manifest.permission.CAMERA)
    }

    Box(Modifier.fillMaxSize().background(Palette.Background)) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(20.dp))
            Text("Scan", color = Palette.Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(32.dp))
            if (granted) {
                val cameraProvider = remember { ProcessCameraProvider.getInstance(context) }
                val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
                DisposableEffect(Unit) {
                    onDispose {
                        cameraProvider.get().unbindAll()
                        analysisExecutor.shutdown()
                    }
                }
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(28.dp)),
                    factory = { viewContext ->
                        val previewView = PreviewView(viewContext)
                        val done = AtomicBoolean(false)
                        cameraProvider.addListener({
                            val preview = Preview.Builder().build()
                            preview.surfaceProvider = previewView.surfaceProvider
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                            analysis.setAnalyzer(analysisExecutor) { image ->
                                val plane = image.planes[0]
                                val bytes = ByteArray(plane.buffer.remaining())
                                plane.buffer.get(bytes)
                                val source = PlanarYUVLuminanceSource(bytes, plane.rowStride, image.height, 0, 0, image.width, image.height, false)
                                val text = try {
                                    QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source))).text
                                } catch (e: ReaderException) {
                                    null
                                }
                                image.close()
                                val scanned = text?.let { Puzzle.fromCode(it) }
                                if (scanned != null && done.compareAndSet(false, true)) {
                                    ContextCompat.getMainExecutor(viewContext).execute { currentOnScanned(scanned) }
                                }
                            }
                            val provider = cameraProvider.get()
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                        }, ContextCompat.getMainExecutor(viewContext))
                        previewView
                    },
                )
                Spacer(Modifier.height(24.dp))
                Text("Point the camera at a Dotline QR code", color = Palette.Muted, fontSize = 15.sp, textAlign = TextAlign.Center)
            } else {
                Text(
                    "Dotline needs the camera to scan a friend's puzzle",
                    color = Palette.Muted,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                PillButton("Allow camera", enabled = true) { launcher.launch(Manifest.permission.CAMERA) }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            BottomBar(active = Screen.Scan, from = from, onHistory = onHistory, onPlay = onPlay, onScan = {})
        }
    }
}
