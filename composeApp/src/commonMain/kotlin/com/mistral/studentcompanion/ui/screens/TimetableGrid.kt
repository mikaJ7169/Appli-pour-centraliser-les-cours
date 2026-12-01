package com.mistral.studentcompanion.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mistral.studentcompanion.formatMinutes

data class GridEntry(
    val id: Long,
    val title: String,
    val startMin: Int,
    val endMin: Int,
    val room: String,
    val isExam: Boolean,
    val isVisio: Boolean
)

data class GridDay(
    val label: String,
    val dateLabel: String,
    val entries: List<GridEntry>
)

@Composable
fun TimetableGrid(days: List<GridDay>, weekMode: Boolean) {
    val allEntries = days.flatMap { it.entries }
    if (allEntries.isEmpty()) {
        Text("Rien cette semaine.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }

    val firstHour = (allEntries.minOf { it.startMin } / 60).coerceAtMost(12)
    val lastHour = ((allEntries.maxOf { it.endMin } + 59) / 60).coerceAtLeast(18)
    val hourHeight = if (weekMode) 58.dp else 68.dp
    val columnWidth = if (weekMode) 118.dp else androidx.compose.ui.unit.Dp.Unspecified

    val gridHeight = hourHeight * (lastHour - firstHour)

    Row(Modifier.fillMaxWidth()) {
        Column(Modifier.width(44.dp)) {
            for (h in firstHour until lastHour) {
                Box(Modifier.height(hourHeight), contentAlignment = Alignment.TopStart) {
                    Text(
                        "%02dh".format(h),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        val scroll = rememberScrollState()
        val grid = @Composable {
            Row(Modifier.fillMaxWidth()) {
                days.forEach { day ->
                    Column(
                        Modifier.then(
                            if (weekMode) Modifier.width(columnWidth) else Modifier.fillMaxWidth()
                        ).padding(horizontal = 3.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                day.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                day.dateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.fillMaxWidth().height(gridHeight)) {
                            for (h in 1 until (lastHour - firstHour)) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .offset(y = hourHeight * h)
                                        .height(1.dp)
                                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                )
                            }
                            day.entries.forEach { entry ->
                                val top = hourHeight * ((entry.startMin - firstHour * 60) / 60f)
                                val height = hourHeight * ((entry.endMin - entry.startMin) / 60f)
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .offset(y = top)
                                        .height(height)
                                        .padding(1.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .background(
                                            if (entry.isExam) Color(0x33FF4D4D)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        entry.title +
                                            (if (entry.isExam) " ✓" else "") +
                                            (if (entry.isVisio) " ▸" else ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.isExam) Color(0xFFFF4D4D)
                                        else MaterialTheme.colorScheme.onBackground,
                                        maxLines = if (weekMode) 3 else 5
                                    )
                                    if (!weekMode) {
                                        Text(
                                            "${formatMinutes(entry.startMin)}–${formatMinutes(entry.endMin)}" +
                                                if (entry.room.isNotBlank()) " · ${entry.room}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.align(Alignment.BottomStart)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val vScroll = rememberScrollState()
        if (weekMode) {
            Column(
                Modifier
                    .verticalScroll(vScroll)
                    .horizontalScroll(scroll)
            ) { grid() }
        } else {
            Column(Modifier.verticalScroll(vScroll)) { grid() }
        }
    }
}
