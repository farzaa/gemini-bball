package com.example.bballwithai.ui.screens

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.bballwithai.data.entity.ShotResult
import com.example.bballwithai.service.ShotPhase
import com.example.bballwithai.ui.components.DebugOverlay
import com.example.bballwithai.viewmodel.RecordingViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import kotlinx.coroutines.delay

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RecordingScreen(
    viewModel: RecordingViewModel,
    onNavigateBack: () -> Unit
) {
    val permissionsState = rememberMultiplePermissionsState(
        listOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
    )

    LaunchedEffect(Unit) {
        permissionsState.launchMultiplePermissionRequest()
    }

    if (permissionsState.allPermissionsGranted) {
        RecordingContent(
            viewModel = viewModel,
            onNavigateBack = onNavigateBack
        )
    } else {
        PermissionDeniedScreen(onNavigateBack = onNavigateBack)
    }
}

@Composable
fun RecordingContent(
    viewModel: RecordingViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showFeedback by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }

    // Video picker launcher
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { videoUri ->
            viewModel.processUploadedVideo(videoUri)
        }
    }

    // Camera setup
    val previewView = remember { PreviewView(context) }
    val cameraController = remember {
        com.example.bballwithai.service.CameraController(context, lifecycleOwner)
    }

    // Initialize camera
    LaunchedEffect(Unit) {
        try {
            cameraController.startCamera(
                previewView = previewView,
                imageAnalyzer = viewModel.imageAnalyzer
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Handle video recording
    LaunchedEffect(uiState.isRecording, uiState.sessionId) {
        if (uiState.isRecording && uiState.sessionId != null) {
            val videoFile = java.io.File(
                context.filesDir,
                "basketball_videos/session_${uiState.sessionId}_${System.currentTimeMillis()}.mp4"
            )
            videoFile.parentFile?.mkdirs()

            cameraController.startRecording(videoFile) { error ->
                // Handle recording error
                android.util.Log.e("RecordingScreen", "Recording error: $error")
            }
        } else {
            cameraController.stopRecording()
        }
    }

    // Cleanup on dispose
    DisposableEffect(Unit) {
        onDispose {
            cameraController.shutdown()
        }
    }

    LaunchedEffect(uiState.lastShotFeedback) {
        uiState.lastShotFeedback?.let {
            feedbackText = it
            showFeedback = true
            delay(4000)
            showFeedback = false
        }
    }

    Scaffold {padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Camera Preview
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // Top bar with back button
            TopAppBar(
                title = { Text("Recording Session") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (uiState.isRecording) {
                            viewModel.endSession()
                        }
                        onNavigateBack()
                    }) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black.copy(alpha = 0.5f),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )

            // Stats Overlay
            StatsOverlay(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 80.dp, start = 16.dp),
                shotsMade = uiState.shotsMade,
                shotsMissed = uiState.shotsMissed,
                currentStreak = uiState.currentStreak,
                lastShotResult = uiState.lastShotResult
            )

            // Shot Phase Indicator
            if (uiState.currentPhase != ShotPhase.IDLE) {
                PhaseIndicator(
                    phase = uiState.currentPhase,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 80.dp, end = 16.dp)
                )
            }

            // Feedback Overlay
            if (showFeedback && feedbackText.isNotEmpty()) {
                FeedbackOverlay(
                    feedback = feedbackText,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 100.dp, start = 24.dp, end = 24.dp)
                )
            }


            // Debug Overlay (Bottom Left)
            DebugOverlay(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 16.dp, start = 16.dp)
                    .widthIn(max = 200.dp),
                phase = uiState.currentPhase.toString(),
                shotsMade = uiState.shotsMade,
                shotsMissed = uiState.shotsMissed,
                streak = uiState.currentStreak,
                isRecording = uiState.isRecording,
                sessionId = uiState.sessionId
            )

            // Processing Overlay
            if (uiState.isProcessingVideo) {
                ProcessingOverlay(
                    message = uiState.processingMessage ?: "Processing...",
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Controls
            RecordingControls(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp),
                isRecording = uiState.isRecording,
                isProcessing = uiState.isProcessingVideo,
                onStartSession = { viewModel.startSession() },
                onEndSession = {
                    viewModel.endSession()
                    onNavigateBack()
                },
                onUploadVideo = {
                    videoPickerLauncher.launch("video/*")
                }
            )
        }
    }
}

@Composable
fun StatsOverlay(
    modifier: Modifier = Modifier,
    shotsMade: Int,
    shotsMissed: Int,
    currentStreak: Int,
    lastShotResult: ShotResult?
) {
    val totalShots = shotsMade + shotsMissed
    val percentage = if (totalShots > 0) (shotsMade.toFloat() / totalShots * 100).toInt() else 0

    // Animate color on shot
    val animatedColor by animateColorAsState(
        targetValue = when (lastShotResult) {
            ShotResult.MADE -> Color.Green
            ShotResult.MISSED -> Color.Red
            null -> Color.White
        },
        animationSpec = tween(durationMillis = 500)
    )

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Color.Black.copy(alpha = 0.6f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "🏀 $shotsMade/$totalShots ($percentage%)",
                color = animatedColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Made: $shotsMade",
                color = Color.White,
                fontSize = 16.sp
            )

            Text(
                text = "Missed: $shotsMissed",
                color = Color.White,
                fontSize = 16.sp
            )

            if (currentStreak > 0) {
                Text(
                    text = "🔥 Streak: $currentStreak",
                    color = Color(0xFFFF9800),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun PhaseIndicator(
    phase: ShotPhase,
    modifier: Modifier = Modifier
) {
    val phaseText = when (phase) {
        ShotPhase.IDLE -> ""
        ShotPhase.STANCE -> "Stance"
        ShotPhase.CROUCH -> "Loading..."
        ShotPhase.RELEASE -> "Release!"
        ShotPhase.FOLLOW_THROUGH -> "Follow Through"
        ShotPhase.LANDING -> "Landing"
    }

    if (phaseText.isNotEmpty()) {
        Card(
            modifier = modifier,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
            )
        ) {
            Text(
                text = phaseText,
                modifier = Modifier.padding(12.dp),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun FeedbackOverlay(
    feedback: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Color.Black.copy(alpha = 0.8f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = feedback,
            modifier = Modifier.padding(16.dp),
            color = Color.White,
            fontSize = 16.sp,
            lineHeight = 22.sp
        )
    }
}

@Composable
fun RecordingControls(
    modifier: Modifier = Modifier,
    isRecording: Boolean,
    isProcessing: Boolean,
    onStartSession: () -> Unit,
    onEndSession: () -> Unit,
    onUploadVideo: () -> Unit
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Upload button (only show when not recording or processing)
        if (!isRecording && !isProcessing) {
            Button(
                onClick = onUploadVideo,
                modifier = Modifier
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Upload,
                    contentDescription = "Upload Video",
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("UPLOAD", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Record/Stop button
        if (!isRecording && !isProcessing) {
            Button(
                onClick = onStartSession,
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Red
                )
            ) {
                Text("START", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        } else if (isRecording) {
            Button(
                onClick = onEndSession,
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Gray
                )
            ) {
                Text("STOP", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ProcessingOverlay(
    message: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth(0.8f)
            .padding(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Black.copy(alpha = 0.9f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(48.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = message,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun PermissionDeniedScreen(onNavigateBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Permissions Required") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Camera and audio permissions are required to record your basketball session.",
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Please grant permissions in your device settings.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
