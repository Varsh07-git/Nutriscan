package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.io.InputStream
import java.util.concurrent.Executor

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CameraScanScreen(
    onScanCaptured: (Bitmap) -> Unit,
    onSimulateScan: (String) -> Unit,
    onBack: () -> Unit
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

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    val imageCapture = remember { ImageCapture.Builder().build() }
    var currentLensFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    var isCapturingPhoto by remember { mutableStateOf(false) }

    // Pulse animation for simulated laser
    var laserOffsetY by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            laserOffsetY = 0f
            delay(15)
            // Simulates high-precision scan laser sweeping down and up
            while (laserOffsetY < 1f) {
                laserOffsetY += 0.015f
                delay(20)
            }
            while (laserOffsetY > 0f) {
                laserOffsetY -= 0.015f
                delay(20)
            }
        }
    }

    // Media selector
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            try {
                val inputStream: InputStream? = context.contentResolver.openInputStream(it)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                if (bitmap != null) {
                    onScanCaptured(bitmap)
                }
            } catch (e: Exception) {
                Log.e("CameraScan", "Gallery select error: ${e.message}")
            }
        }
    }

    // Demo simulation items
    val demoFoods = listOf(
        DemoFoodItem("Oreo Cookies", "Sweet treats loaded with high fats & refined sugar.", "oreo"),
        DemoFoodItem("Coca-Cola Can", "Classic soda offering massive liquid fructose loads.", "soda"),
        DemoFoodItem("Tomato Ketchup", "Standard condiment packing surprising sodium.", "ketchup"),
        DemoFoodItem("Organic Oats", "Wholesome raw morning cereal flakes.", "granola")
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "NutriScan AI Camera",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painterResource(android.R.drawable.ic_menu_revert),
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = OrganicPrimary.copy(alpha = 0.9f)
                )
            )
        },
        containerColor = Color.Black
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (hasCameraPermission) {
                // Render Camera Preview
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }

                            val cameraSelector = CameraSelector.Builder()
                                .requireLensFacing(currentLensFacing)
                                .build()

                            try {
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    cameraSelector,
                                    preview,
                                    imageCapture
                                )
                            } catch (e: Exception) {
                                Log.e("CameraScan", "Binding fail: ${e.message}")
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Custom visually striking permission fallback instruction
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "No Camera Access",
                        tint = FoodModerate,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Camera Access Required",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Please enable your camera to capture food product labels, OCR text, and ingredients directly.",
                        color = Color.LightGray,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { launcher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHealthy),
                        modifier = Modifier.testTag("request_permission_button")
                    ) {
                        Text("Grant Permission", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // High Precision Scanner Laser Overlay Box
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .fillMaxHeight(0.48f)
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(24.dp))
                    .drawBehind {
                        // Soft green border bounding box
                        drawRoundRect(
                            color = FoodHealthy.copy(alpha = 0.8f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()),
                            size = size
                        )
                        
                        // Corner highlights
                        val cornerLen = 30.dp.toPx()
                        val thick = 6.dp.toPx()
                        
                        // Top Left Corner
                        drawLine(FoodHealthy, Offset(0f, 0f), Offset(cornerLen, 0f), strokeWidth = thick)
                        drawLine(FoodHealthy, Offset(0f, 0f), Offset(0f, cornerLen), strokeWidth = thick)
                        
                        // Top Right Corner
                        drawLine(FoodHealthy, Offset(size.width, 0f), Offset(size.width - cornerLen, 0f), strokeWidth = thick)
                        drawLine(FoodHealthy, Offset(size.width, 0f), Offset(size.width, cornerLen), strokeWidth = thick)
                        
                        // Bottom Left Corner
                        drawLine(FoodHealthy, Offset(0f, size.height), Offset(cornerLen, size.height), strokeWidth = thick)
                        drawLine(FoodHealthy, Offset(0f, size.height), Offset(0f, size.height - cornerLen), strokeWidth = thick)
                        
                        // Bottom Right Corner
                        drawLine(FoodHealthy, Offset(size.width, size.height), Offset(size.width - cornerLen, size.height), strokeWidth = thick)
                        drawLine(FoodHealthy, Offset(size.width, size.height), Offset(size.width, size.height - cornerLen), strokeWidth = thick)

                        // Glowing sweep laser beam
                        val currY = size.height * laserOffsetY
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    FoodHealthy.copy(alpha = 0.15f),
                                    FoodHealthy
                                )
                            ),
                            topLeft = Offset(0f, currY - 60.dp.toPx().coerceAtLeast(0f)),
                            size = Size(size.width, 60.dp.toPx().coerceAtMost(currY))
                        )
                        drawLine(
                            color = FoodHealthy,
                            start = Offset(0f, currY),
                            end = Offset(size.width, currY),
                            strokeWidth = 3.dp.toPx()
                        )
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Badge(
                        containerColor = Color.Black.copy(alpha = 0.7f),
                        contentColor = Color.White,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Text("PLACE INGREDIENT LABEL HERE", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Text(
                        "Hold steady. OCR Scanner is active.",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Lower Bar: Camera Actions & Demo Stimulation
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f), Color.Black)
                        )
                    )
                    .padding(vertical = 16.dp)
            ) {
                // Interactive Simulation Section for quick testing in browser
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = FoodHealthy, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Simulate Scan (Browser Tester)",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 16.dp)
                    ) {
                        items(demoFoods) { food ->
                            Card(
                                onClick = { onSimulateScan(food.queryKey) },
                                colors = CardDefaults.cardColors(containerColor = OrganicPrimary.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(food.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("Tab to analyze", color = Color.LightGray, fontSize = 9.sp)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = FoodHealthy, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Core shutter button row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left action: Gallery
                    IconButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.2f), CircleShape)
                            .size(48.dp)
                            .testTag("gallery_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = "Pick Image",
                            tint = Color.White
                        )
                    }

                    // Shutter button
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .background(Color.White.copy(alpha = 0.2f), CircleShape)
                            .padding(6.dp)
                    ) {
                        Button(
                            onClick = {
                                if (hasCameraPermission && !isCapturingPhoto) {
                                    isCapturingPhoto = true
                                    val executor = ContextCompat.getMainExecutor(context)
                                    imageCapture.takePicture(
                                        executor,
                                        object : ImageCapture.OnImageCapturedCallback() {
                                            override fun onCaptureSuccess(image: ImageProxy) {
                                                val bitmap = image.toBitmap()
                                                image.close()
                                                if (bitmap != null) {
                                                    // Fix photo rotation matrix if needed
                                                    val rotated = rotateBitmapIfRequired(bitmap, image.imageInfo.rotationDegrees)
                                                    onScanCaptured(rotated)
                                                }
                                                isCapturingPhoto = false
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                Log.e("CameraScan", "Capture fail: ${exception.message}")
                                                isCapturingPhoto = false
                                            }
                                        }
                                    )
                                } else {
                                    // Simulated shutter if permission not ready/browser environment
                                    onSimulateScan("oreo")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("shutter_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Capture Label",
                                tint = OrganicPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    // Right action: Lens Toggle
                    IconButton(
                        onClick = {
                            currentLensFacing = if (currentLensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        },
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.2f), CircleShape)
                            .size(48.dp)
                            .testTag("flip_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Autorenew,
                            contentDescription = "Flip Lens",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

// Helper structures
data class DemoFoodItem(
    val name: String,
    val info: String,
    val queryKey: String
)

// Extension function to safely decode ImageProxy to Bitmap
private fun ImageProxy.toBitmap(): Bitmap? {
    return try {
        val buffer = planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (e: Exception) {
        null
    }
}

private fun rotateBitmapIfRequired(bitmap: Bitmap, degrees: Int): Bitmap {
    if (degrees == 0) return bitmap
    val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}
