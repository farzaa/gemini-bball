package com.example.bballwithai.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bballwithai.BasketballApp
import com.example.bballwithai.data.entity.Session
import com.example.bballwithai.data.entity.Shot
import com.example.bballwithai.data.entity.ShotResult
import com.example.bballwithai.data.entity.ShotType
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDetailScreen(
    sessionId: Long,
    onNavigateToShotChart: () -> Unit,
    onNavigateToFormAnalysis: (Long) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val repository = (context.applicationContext as BasketballApp).repository
    val scope = rememberCoroutineScope()

    var session by remember { mutableStateOf<Session?>(null) }
    var shots by remember { mutableStateOf<List<Shot>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(sessionId) {
        scope.launch {
            repository.getSessionById(sessionId).collect { loadedSession ->
                session = loadedSession
            }
        }
        scope.launch {
            repository.getShotsBySession(sessionId).collect { shotList ->
                shots = shotList
                isLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Session Details") },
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Session Info
                session?.let { currentSession ->
                    item {
                        SessionInfoCard(session = currentSession)
                    }
                }

                // Overall Stats
                item {
                    OverallStatsCard(
                        totalShots = shots.size,
                        madeShots = shots.count { it.result == ShotResult.MADE },
                        longestStreak = session?.longestStreak ?: 0
                    )
                }

                // Shot Type Breakdown
                item {
                    ShotTypeBreakdownCard(shots = shots)
                }

                // Actions
                item {
                    ActionButtons(
                        onViewShotChart = onNavigateToShotChart,
                        hasShotsWithPosition = shots.any { it.positionX != null && it.positionY != null }
                    )
                }

                // Recent Shots
                item {
                    Text(
                        text = "All Shots (${shots.size})",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(shots.sortedByDescending { it.timestamp }) { shot ->
                    ShotCard(
                        shot = shot,
                        onClick = { onNavigateToFormAnalysis(shot.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun SessionInfoCard(session: Session) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val date = dateFormat.format(Date(session.startTime))
    val startTime = timeFormat.format(Date(session.startTime))
    val endTime = session.endTime?.let { timeFormat.format(Date(it)) } ?: "In Progress"

    val duration = session.endTime?.let {
        val durationMs = it - session.startTime
        val minutes = (durationMs / 1000 / 60).toInt()
        val seconds = ((durationMs / 1000) % 60).toInt()
        String.format("%d:%02d", minutes, seconds)
    } ?: "Ongoing"

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Session #${session.id}",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                InfoItem(label = "Date", value = date)
                InfoItem(label = "Time", value = "$startTime - $endTime")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                InfoItem(label = "Duration", value = duration)
                InfoItem(
                    label = "Accuracy",
                    value = "${session.shootingPercentage.toInt()}%",
                    valueColor = when {
                        session.shootingPercentage >= 70 -> Color.Green
                        session.shootingPercentage >= 50 -> Color(0xFFFFA726)
                        else -> Color.Red
                    }
                )
            }
        }
    }
}

@Composable
fun InfoItem(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
fun OverallStatsCard(
    totalShots: Int,
    madeShots: Int,
    longestStreak: Int
) {
    val missedShots = totalShots - madeShots
    val percentage = if (totalShots > 0) (madeShots.toFloat() / totalShots * 100).toInt() else 0

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Overall Statistics",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatBox(
                    label = "Total",
                    value = totalShots.toString(),
                    color = MaterialTheme.colorScheme.primary
                )
                StatBox(
                    label = "Made",
                    value = madeShots.toString(),
                    color = Color.Green
                )
                StatBox(
                    label = "Missed",
                    value = missedShots.toString(),
                    color = Color.Red
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatBox(
                    label = "Accuracy",
                    value = "$percentage%",
                    color = when {
                        percentage >= 70 -> Color.Green
                        percentage >= 50 -> Color(0xFFFFA726)
                        else -> Color.Red
                    }
                )
                StatBox(
                    label = "Best Streak",
                    value = longestStreak.toString(),
                    color = if (longestStreak > 0) Color(0xFFFF9800) else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun StatBox(
    label: String,
    value: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ShotTypeBreakdownCard(shots: List<Shot>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Shot Breakdown by Type",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            ShotType.values().forEach { type ->
                val typeShots = shots.filter { it.shotType == type }
                val made = typeShots.count { it.result == ShotResult.MADE }
                val total = typeShots.size

                if (total > 0) {
                    ShotTypeRow(
                        shotType = type,
                        made = made,
                        total = total
                    )
                }
            }

            if (shots.isEmpty()) {
                Text(
                    text = "No shots recorded yet",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun ShotTypeRow(
    shotType: ShotType,
    made: Int,
    total: Int
) {
    val percentage = if (total > 0) (made * 100 / total) else 0

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = shotType.name.replace("_", " "),
                fontWeight = FontWeight.Medium
            )
            LinearProgressIndicator(
                progress = { made.toFloat() / total.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = when {
                    percentage >= 70 -> Color.Green
                    percentage >= 50 -> Color(0xFFFFA726)
                    else -> Color.Red
                },
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = "$made/$total ($percentage%)",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
    }
}

@Composable
fun ActionButtons(
    onViewShotChart: () -> Unit,
    hasShotsWithPosition: Boolean
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Actions",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Button(
                onClick = onViewShotChart,
                modifier = Modifier.fillMaxWidth(),
                enabled = hasShotsWithPosition
            ) {
                Text("View Shot Chart")
                Spacer(modifier = Modifier.weight(1f))
                Icon(Icons.Default.KeyboardArrowRight, contentDescription = null)
            }

            if (!hasShotsWithPosition) {
                Text(
                    text = "Shot chart requires position data",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
        }
    }
}

@Composable
fun ShotCard(
    shot: Shot,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Result indicator
                    val resultColor = if (shot.result == ShotResult.MADE) Color.Green else Color.Red
                    Surface(
                        modifier = Modifier.size(24.dp),
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = resultColor
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (shot.result == ShotResult.MADE) "✓" else "✗",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = shot.shotType.name.replace("_", " "),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                if (shot.feedback != null) {
                    Text(
                        text = shot.feedback,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        modifier = Modifier.padding(top = 4.dp, start = 32.dp)
                    )
                }

                // Form score if available
                shot.formMetrics?.overallScore?.let { score ->
                    Text(
                        text = "Form: $score/100",
                        fontSize = 12.sp,
                        color = when {
                            score >= 80 -> Color.Green
                            score >= 60 -> Color(0xFFFFA726)
                            else -> Color.Red
                        },
                        modifier = Modifier.padding(top = 4.dp, start = 32.dp),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = "View details",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
