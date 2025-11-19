package com.example.bballwithai.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bballwithai.BasketballApp
import com.example.bballwithai.data.entity.Shot
import com.example.bballwithai.data.entity.ShotResult
import com.example.bballwithai.data.entity.ShotType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShotChartScreen(
    sessionId: Long,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val repository = (context.applicationContext as BasketballApp).repository
    val scope = rememberCoroutineScope()

    var shots by remember { mutableStateOf<List<Shot>>(emptyList()) }
    var totalShots by remember { mutableStateOf(0) }
    var madeShots by remember { mutableStateOf(0) }
    var selectedFilter by remember { mutableStateOf<ShotType?>(null) }

    LaunchedEffect(sessionId) {
        scope.launch {
            repository.getShotsBySession(sessionId).collect { shotList ->
                shots = shotList
                totalShots = shotList.size
                madeShots = shotList.count { it.result == ShotResult.MADE }
            }
        }
    }

    val filteredShots = if (selectedFilter != null) {
        shots.filter { it.shotType == selectedFilter }
    } else {
        shots
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Shot Chart") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Stats summary
            item {
                StatsCard(
                    totalShots = totalShots,
                    madeShots = madeShots,
                    percentage = if (totalShots > 0) (madeShots.toFloat() / totalShots * 100).toInt() else 0
                )
            }

            // Filter chips
            item {
                FilterChips(
                    selectedFilter = selectedFilter,
                    onFilterSelected = { selectedFilter = it }
                )
            }

            // Basketball court with shots
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp)
                ) {
                    BasketballCourt(
                        shots = filteredShots,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Shot breakdown by type
            item {
                ShotBreakdown(shots = shots)
            }

            // Shot list
            item {
                Text(
                    text = "All Shots (${filteredShots.size})",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            items(filteredShots) { shot ->
                ShotListItem(shot = shot)
            }
        }
    }
}

@Composable
fun StatsCard(totalShots: Int, madeShots: Int, percentage: Int) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem(label = "Total", value = totalShots.toString())
            StatItem(label = "Made", value = madeShots.toString(), color = Color.Green)
            StatItem(label = "Missed", value = (totalShots - madeShots).toString(), color = Color.Red)
            StatItem(label = "Accuracy", value = "$percentage%", color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun StatItem(label: String, value: String, color: Color = Color.Unspecified) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun FilterChips(
    selectedFilter: ShotType?,
    onFilterSelected: (ShotType?) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedFilter == null,
            onClick = { onFilterSelected(null) },
            label = { Text("All") }
        )
        FilterChip(
            selected = selectedFilter == ShotType.LAYUP,
            onClick = { onFilterSelected(ShotType.LAYUP) },
            label = { Text("Layups") }
        )
        FilterChip(
            selected = selectedFilter == ShotType.MID_RANGE,
            onClick = { onFilterSelected(ShotType.MID_RANGE) },
            label = { Text("Mid-Range") }
        )
        FilterChip(
            selected = selectedFilter == ShotType.THREE_POINTER,
            onClick = { onFilterSelected(ShotType.THREE_POINTER) },
            label = { Text("3-Pointers") }
        )
    }
}

@Composable
fun BasketballCourt(
    shots: List<Shot>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.padding(16.dp)) {
        val courtColor = Color.LightGray
        val lineColor = Color.White
        val strokeWidth = 3f

        val width = size.width
        val height = size.height

        // Draw court background
        drawRect(
            color = Color(0xFF4A90E2),
            size = size
        )

        // Draw half court (we're showing one half)
        // Baseline
        drawLine(
            color = lineColor,
            start = Offset(0f, height),
            end = Offset(width, height),
            strokeWidth = strokeWidth
        )

        // Sidelines
        drawLine(
            color = lineColor,
            start = Offset(0f, 0f),
            end = Offset(0f, height),
            strokeWidth = strokeWidth
        )
        drawLine(
            color = lineColor,
            start = Offset(width, 0f),
            end = Offset(width, height),
            strokeWidth = strokeWidth
        )

        // Free throw line
        val freeThrowY = height * 0.6f
        drawLine(
            color = lineColor,
            start = Offset(width * 0.2f, freeThrowY),
            end = Offset(width * 0.8f, freeThrowY),
            strokeWidth = strokeWidth
        )

        // Paint/Key
        drawRect(
            color = lineColor,
            topLeft = Offset(width * 0.2f, freeThrowY),
            size = Size(width * 0.6f, height - freeThrowY),
            style = Stroke(width = strokeWidth)
        )

        // Free throw circle
        drawCircle(
            color = lineColor,
            radius = width * 0.15f,
            center = Offset(width / 2, freeThrowY),
            style = Stroke(width = strokeWidth)
        )

        // Three-point arc
        val threePointPath = Path().apply {
            arcTo(
                rect = Rect(
                    left = width * 0.1f,
                    top = height * 0.2f,
                    right = width * 0.9f,
                    bottom = height * 1.5f
                ),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
        }
        drawPath(
            path = threePointPath,
            color = lineColor,
            style = Stroke(width = strokeWidth)
        )

        // Basket/Rim
        val rimRadius = width * 0.04f
        drawCircle(
            color = Color(0xFFFF6B35),
            radius = rimRadius,
            center = Offset(width / 2, height - 20f)
        )
        drawCircle(
            color = lineColor,
            radius = rimRadius,
            center = Offset(width / 2, height - 20f),
            style = Stroke(width = strokeWidth)
        )

        // Draw shots
        shots.forEach { shot ->
            if (shot.positionX != null && shot.positionY != null) {
                val x = shot.positionX * width
                val y = shot.positionY * height

                // Draw shot marker
                val shotColor = if (shot.result == ShotResult.MADE) {
                    Color.Green
                } else {
                    Color.Red
                }

                drawCircle(
                    color = shotColor.copy(alpha = 0.7f),
                    radius = 12f,
                    center = Offset(x, y)
                )
                drawCircle(
                    color = shotColor,
                    radius = 12f,
                    center = Offset(x, y),
                    style = Stroke(width = 2f)
                )
            }
        }
    }
}

@Composable
fun ShotBreakdown(shots: List<Shot>) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Shot Breakdown",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            ShotType.values().forEach { type ->
                val typeShots = shots.filter { it.shotType == type }
                val made = typeShots.count { it.result == ShotResult.MADE }
                val total = typeShots.size

                if (total > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = type.name.replace("_", " "))
                        Text(
                            text = "$made/$total (${if (total > 0) (made * 100 / total) else 0}%)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ShotListItem(shot: Shot) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shot.shotType.name.replace("_", " "),
                    fontWeight = FontWeight.Bold
                )
                if (shot.feedback != null) {
                    Text(
                        text = shot.feedback,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            }

            // Result indicator
            val resultColor = if (shot.result == ShotResult.MADE) Color.Green else Color.Red
            val resultText = if (shot.result == ShotResult.MADE) "✓" else "✗"

            Text(
                text = resultText,
                fontSize = 24.sp,
                color = resultColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}
