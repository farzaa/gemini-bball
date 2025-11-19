package com.example.bballwithai.ui.screens

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.bballwithai.BasketballApp
import com.example.bballwithai.data.entity.Shot
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormAnalysisScreen(
    sessionId: Long,
    shotId: Long,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val repository = (context.applicationContext as BasketballApp).repository
    val scope = rememberCoroutineScope()

    var shot by remember { mutableStateOf<Shot?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(shotId) {
        scope.launch {
            repository.getShotById(shotId).collect { loadedShot ->
                shot = loadedShot
                isLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Form Analysis") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            shot?.let { currentShot ->
                FormAnalysisContent(
                    shot = currentShot,
                    modifier = Modifier.padding(padding)
                )
            } ?: Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Shot not found")
            }
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun FormAnalysisContent(
    shot: Shot,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // ExoPlayer setup
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            // If video clip path exists, load it
            shot.videoClipPath?.let { videoPath ->
                setMediaItem(MediaItem.fromUri(videoPath))
                prepare()
                playWhenReady = false
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Video Player
        if (shot.videoClipPath != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            useController = true
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                colors = CardDefaults.cardColors(containerColor = Color.LightGray)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = Color.Gray
                        )
                        Text(
                            text = "Video not available",
                            color = Color.Gray,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        // Shot Result
        ShotResultCard(shot = shot)

        // Biomechanics Metrics
        shot.formMetrics?.let { metrics ->
            BiomechanicsCard(metrics = metrics)
        }

        // AI Feedback
        shot.feedback?.let { feedback ->
            FeedbackCard(feedback = feedback)
        }

        // Shot Details
        ShotDetailsCard(shot = shot)
    }
}

@Composable
fun ShotResultCard(shot: Shot) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (shot.result.name == "MADE") {
                Color.Green.copy(alpha = 0.2f)
            } else {
                Color.Red.copy(alpha = 0.2f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Shot Result",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = shot.result.name,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (shot.result.name == "MADE") Color.Green else Color.Red
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Shot Type",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = shot.shotType.name.replace("_", " "),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun BiomechanicsCard(metrics: com.example.bballwithai.data.entity.FormMetrics) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "📐 Biomechanics Analysis",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            metrics.elbowAlignment?.let { score ->
                MetricBar(
                    label = "Elbow Alignment",
                    score = score,
                    description = "Vertical alignment of shooting arm"
                )
            }

            metrics.releaseHeight?.let { score ->
                MetricBar(
                    label = "Release Height",
                    score = score,
                    description = "Elbow position at release"
                )
            }

            metrics.kneeToToeAlignment?.let { score ->
                MetricBar(
                    label = "Knee-to-Toe",
                    score = score,
                    description = "Lower body balance"
                )
            }

            metrics.followThrough?.let { score ->
                MetricBar(
                    label = "Follow Through",
                    score = score,
                    description = "Wrist snap and extension"
                )
            }

            metrics.shoulderAlignment?.let { score ->
                MetricBar(
                    label = "Shoulder Alignment",
                    score = score,
                    description = "Square to basket"
                )
            }

            metrics.overallScore?.let { score ->
                Divider(modifier = Modifier.padding(vertical = 8.dp))
                MetricBar(
                    label = "Overall Form Score",
                    score = score,
                    description = "Combined form rating",
                    isOverall = true
                )
            }
        }
    }
}

@Composable
fun MetricBar(
    label: String,
    score: Int,
    description: String,
    isOverall: Boolean = false
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontWeight = if (isOverall) FontWeight.Bold else FontWeight.Normal,
                fontSize = if (isOverall) 16.sp else 14.sp
            )
            Text(
                text = "$score/100",
                fontWeight = FontWeight.Bold,
                color = getScoreColor(score)
            )
        }

        LinearProgressIndicator(
            progress = { score / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = getScoreColor(score),
            trackColor = Color.LightGray,
        )

        if (!isOverall) {
            Text(
                text = description,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
fun getScoreColor(score: Int): Color {
    return when {
        score >= 80 -> Color(0xFF4CAF50) // Green
        score >= 60 -> Color(0xFFFFA726) // Orange
        else -> Color(0xFFEF5350) // Red
    }
}

@Composable
fun FeedbackCard(feedback: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "🤖 AI Coach Feedback",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = feedback,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
fun ShotDetailsCard(shot: Shot) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Shot Details",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            DetailRow(label = "Shot ID", value = shot.id.toString())
            DetailRow(label = "Session ID", value = shot.sessionId.toString())

            shot.difficulty?.let { difficulty ->
                DetailRow(
                    label = "Difficulty",
                    value = "$difficulty/100",
                    valueColor = when {
                        difficulty >= 70 -> Color.Red
                        difficulty >= 40 -> Color(0xFFFFA726)
                        else -> Color.Green
                    }
                )
            }

            shot.consecutiveMakes?.let { streak ->
                if (streak > 0) {
                    DetailRow(
                        label = "Streak at time",
                        value = "$streak makes",
                        valueColor = Color(0xFFFF9800)
                    )
                }
            }

            shot.formMetrics?.arcHeight?.let { arc ->
                DetailRow(label = "Arc Height", value = String.format("%.2f m", arc))
            }

            shot.formMetrics?.entryAngle?.let { angle ->
                DetailRow(label = "Entry Angle", value = String.format("%.1f°", angle))
            }

            if (shot.positionX != null && shot.positionY != null) {
                DetailRow(
                    label = "Court Position",
                    value = "(${String.format("%.2f", shot.positionX)}, ${String.format("%.2f", shot.positionY)})"
                )
            }
        }
    }
}

@Composable
fun DetailRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}
