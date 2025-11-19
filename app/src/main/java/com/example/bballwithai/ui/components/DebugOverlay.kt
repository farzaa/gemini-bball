package com.example.bballwithai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Simple debug overlay that displays real-time debugging information.
 * Shows key metrics and states for troubleshooting.
 */
@Composable
fun DebugOverlay(
    phase: String = "IDLE",
    shotsMade: Int = 0,
    shotsMissed: Int = 0,
    streak: Int = 0,
    isRecording: Boolean = false,
    sessionId: Long? = null,
    modifier: Modifier = Modifier
) {
    val totalShots = shotsMade + shotsMissed
    val percentage = if (totalShots > 0) (shotsMade.toFloat() / totalShots * 100) else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.7f))
            .padding(8.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "🔍 DEBUG INFO",
            color = Color.Yellow,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.labelSmall
        )

        Spacer(modifier = Modifier.height(4.dp))

        DebugLine("Session ID", sessionId?.toString() ?: "None")
        DebugLine("Recording", if (isRecording) "✅ Active" else "❌ Stopped")
        DebugLine("Phase", phase)

        Spacer(modifier = Modifier.height(4.dp))

        DebugLine("Total Shots", totalShots.toString())
        DebugLine("Made", shotsMade.toString())
        DebugLine("Missed", shotsMissed.toString())
        DebugLine("Accuracy", "${String.format("%.1f", percentage)}%")
        DebugLine("Streak", streak.toString())

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "💡 Check logcat for detailed logs",
            color = Color(0xFFBBBBBB),
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun DebugLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$label:",
            color = Color(0xFFAAAAAA),
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
