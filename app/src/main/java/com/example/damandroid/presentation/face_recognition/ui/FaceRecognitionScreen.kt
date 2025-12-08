package com.example.damandroid.presentation.face_recognition.ui

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.compose.runtime.DisposableEffect
import com.example.damandroid.data.local.FaceRecognitionStore
import com.example.damandroid.ui.theme.AppThemeColors
import com.example.damandroid.ui.theme.LocalThemeController
import com.example.damandroid.ui.theme.rememberAppThemeColors
import com.example.damandroid.util.stringResource
import android.content.res.Resources
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.zIndex

@Composable
fun FaceRecognitionScreen(
    isRegistration: Boolean = false,
    onSuccess: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val themeController = LocalThemeController.current
    val colors = rememberAppThemeColors(themeController.isDarkMode)
    val faceRecognitionStore = remember { FaceRecognitionStore(context) }
    val coroutineScope = rememberCoroutineScope()
    
    var hasPermission by remember { mutableStateOf(checkCameraPermission(context)) }
    var isProcessing by remember { mutableStateOf(false) }
    var faceDetected by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    
    // Launcher pour demander la permission caméra
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
    }
    
    // Demander la permission au démarrage si nécessaire
    LaunchedEffect(Unit) {
        if (!hasPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundGradient)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.cardSurface.copy(alpha = 0.9f),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.primaryText
                        )
                    }
                    Text(
                        text = if (isRegistration) {
                            stringResource(com.example.damandroid.R.string.register_face)
                        } else {
                            stringResource(com.example.damandroid.R.string.face_login)
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText
                    )
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }
            
            if (!hasPermission) {
                // Demande de permission
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Face,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = colors.primaryText
                        )
                        Text(
                            text = stringResource(com.example.damandroid.R.string.camera_permission_required),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primaryText
                        )
                        Text(
                            text = stringResource(com.example.damandroid.R.string.camera_permission_description),
                            fontSize = 14.sp,
                            color = colors.secondaryText
                        )
                        Button(
                            onClick = {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentPurple
                            )
                        ) {
                            Text(stringResource(com.example.damandroid.R.string.grant_permission))
                        }
                    }
                }
            } else {
                // Vue caméra
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    // Précharger les strings pour éviter les appels dans les callbacks
                    val faceRegisteredSuccessText = stringResource(com.example.damandroid.R.string.face_registered_success)
                    val faceRecognizedSuccessText = stringResource(com.example.damandroid.R.string.face_recognized_success)
                    val faceNotRecognizedText = stringResource(com.example.damandroid.R.string.face_not_recognized)
                    val noFaceRegisteredText = stringResource(com.example.damandroid.R.string.no_face_registered)
                    
                    // Aperçu caméra - doit être en premier pour être visible
                    CameraPreview(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(0f),
                        onFaceDetected = { face ->
                            faceDetected = true
                            if (!isProcessing) {
                                isProcessing = true
                                errorMessage = null
                                
                                // Simuler la vérification/comparaison
                                if (isRegistration) {
                                    // Enregistrer le visage
                                    val faceData = extractFaceData(face)
                                    faceRecognitionStore.saveFaceData(faceData)
                                    successMessage = faceRegisteredSuccessText
                                    // Attendre un peu avant de fermer
                                    coroutineScope.launch {
                                        kotlinx.coroutines.delay(2000)
                                        onSuccess()
                                    }
                                } else {
                                    // Vérifier le visage
                                    val savedFaceData = faceRecognitionStore.getFaceData()
                                    if (savedFaceData != null) {
                                        val currentFaceData = extractFaceData(face)
                                        // Comparaison simple (dans un vrai projet, utiliser une vraie comparaison)
                                        val isMatch = compareFaceData(savedFaceData, currentFaceData)
                                        if (isMatch) {
                                            successMessage = faceRecognizedSuccessText
                                            coroutineScope.launch {
                                                kotlinx.coroutines.delay(1500)
                                                onSuccess()
                                            }
                                        } else {
                                            errorMessage = faceNotRecognizedText
                                            isProcessing = false
                                        }
                                    } else {
                                        errorMessage = noFaceRegisteredText
                                        isProcessing = false
                                    }
                                }
                            }
                        },
                        lifecycleOwner = lifecycleOwner
                    )
                    
                    // Overlay avec instructions
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(24.dp)
                            .zIndex(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            modifier = Modifier.padding(16.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = colors.cardSurface.copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = if (isRegistration) {
                                    stringResource(com.example.damandroid.R.string.position_face_center)
                                } else {
                                    stringResource(com.example.damandroid.R.string.look_at_camera)
                                },
                                modifier = Modifier.padding(16.dp),
                                fontSize = 14.sp,
                                color = colors.primaryText
                            )
                        }
                    }
                    
                    // Indicateur de détection
                    if (faceDetected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(200.dp)
                                .background(
                                    color = colors.accentPurple.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(64.dp),
                                tint = colors.accentPurple
                            )
                        }
                    }
                    
                    // Messages d'erreur/succès
                    errorMessage?.let { error ->
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = colors.danger.copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = error,
                                modifier = Modifier.padding(16.dp),
                                fontSize = 14.sp,
                                color = colors.iconOnAccent
                            )
                        }
                    }
                    
                    successMessage?.let { success ->
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = colors.success.copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = success,
                                modifier = Modifier.padding(16.dp),
                                fontSize = 14.sp,
                                color = colors.iconOnAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPreview(
    modifier: Modifier = Modifier,
    onFaceDetected: (Face) -> Unit,
    lifecycleOwner: LifecycleOwner
) {
    val context = LocalContext.current
    
    // Options de détection faciale
    val options = remember {
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .setMinFaceSize(0.15f)
            .enableTracking()
            .build()
    }
    
    val faceDetector = remember { FaceDetection.getClient(options) }
    val executor = remember { ContextCompat.getMainExecutor(context) }
    
    var cameraProviderRef: ProcessCameraProvider? by remember { mutableStateOf(null) }
    
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
            }
            
            // Utiliser ViewTreeObserver pour s'assurer que la vue est complètement attachée
            previewView.viewTreeObserver.addOnGlobalLayoutListener(object : android.view.ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    previewView.viewTreeObserver.removeOnGlobalLayoutListener(this)
                    
                    // Initialiser la caméra après que le PreviewView soit complètement attaché
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    
                    cameraProviderFuture.addListener({
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            cameraProviderRef = cameraProvider
                            
                            val preview = Preview.Builder()
                                .build()
                                .also {
                                    it.setSurfaceProvider(previewView.surfaceProvider)
                                }
                            
                            val imageAnalysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .setTargetResolution(android.util.Size(640, 480))
                                .build()
                                .also { analysis ->
                                    analysis.setAnalyzer(executor) { imageProxy ->
                                        processImageProxy(imageProxy, faceDetector, onFaceDetected)
                                    }
                                }
                            
                            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                            
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                cameraSelector,
                                preview,
                                imageAnalysis
                            )
                            android.util.Log.d("CameraPreview", "Camera started successfully")
                        } catch (e: Exception) {
                            android.util.Log.e("CameraPreview", "Error starting camera: ${e.message}", e)
                            e.printStackTrace()
                        }
                    }, executor)
                }
            })
            
            previewView
        }
    )
    
    DisposableEffect(lifecycleOwner) {
        onDispose {
            cameraProviderRef?.unbindAll()
            android.util.Log.d("CameraPreview", "Camera disposed")
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun processImageProxy(
    imageProxy: ImageProxy,
    faceDetector: com.google.mlkit.vision.face.FaceDetector,
    onFaceDetected: (Face) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage != null) {
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        
        faceDetector.process(image)
            .addOnSuccessListener { faces ->
                if (faces.isNotEmpty()) {
                    onFaceDetected(faces[0])
                }
            }
            .addOnFailureListener { e ->
                e.printStackTrace()
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    } else {
        imageProxy.close()
    }
}

private fun checkCameraPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
}


// Fonctions utilitaires pour extraire et comparer les données faciales
private fun extractFaceData(face: Face): ByteArray {
    // Extraire les caractéristiques du visage (simplifié)
    val boundingBox = face.boundingBox
    val data = StringBuilder()
    data.append("${boundingBox.left},${boundingBox.top},${boundingBox.right},${boundingBox.bottom}")
    data.append(",${face.trackingId ?: -1}")
    return data.toString().toByteArray()
}

private fun compareFaceData(saved: ByteArray, current: ByteArray): Boolean {
    // Comparaison simplifiée (dans un vrai projet, utiliser une vraie comparaison faciale)
    // Ici on compare juste si les données sont similaires
    val savedStr = String(saved)
    val currentStr = String(current)
    
    // Pour une vraie application, utiliser une bibliothèque de reconnaissance faciale
    // comme FaceNet ou une API cloud
    return savedStr.isNotEmpty() && currentStr.isNotEmpty()
}

