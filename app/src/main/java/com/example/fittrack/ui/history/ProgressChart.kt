package com.example.fittrack.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.fittrack.R
import java.util.Locale

@Composable
fun ProgressChart(values: List<Double>) {
    if (values.isEmpty()) { Text(stringResource(R.string.no_chart_results)); return }
    val accent = MaterialTheme.colorScheme.tertiary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val labelStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    val highest = values.maxOrNull() ?: 0.0
    val chartLimit = highest.coerceAtLeast(1.0) * 1.15
    val description = stringResource(R.string.chart_description,
        values.joinToString(", ") { String.format(Locale.ENGLISH, "%.1f", it) })
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.chart_caption, highest), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Canvas(Modifier.fillMaxWidth().height(190.dp).semantics { contentDescription = description }) {
            val maxLabel = String.format(Locale.ENGLISH, "%.0f", chartLimit)
            val left = measurer.measure(maxLabel, labelStyle).size.width + 12.dp.toPx()
            val right = size.width - 12.dp.toPx()
            val top = 12.dp.toPx()
            val bottom = size.height - 30.dp.toPx()
            for (index in 0..3) {
                val y = top + (bottom - top) * index / 3f
                drawLine(grid, Offset(left, y), Offset(right, y))
                val text = String.format(Locale.ENGLISH, "%.0f", chartLimit * (3 - index) / 3)
                drawText(measurer, text, topLeft = Offset(0f, y - 8.dp.toPx()), style = labelStyle)
            }
            val points = values.mapIndexed { index, weight ->
                val x = if (values.size == 1) (left + right) / 2f else left + (right - left) * index / values.lastIndex
                Offset(x, bottom - (bottom - top) * (weight / chartLimit).toFloat())
            }
            for (index in 0 until points.lastIndex) drawLine(accent, points[index], points[index + 1],
                strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            points.forEach { drawCircle(accent, 4.dp.toPx(), it) }
            listOf(0, values.lastIndex / 2, values.lastIndex).distinct().forEach { index ->
                val text = (index + 1).toString()
                val width = measurer.measure(text, labelStyle).size.width
                drawText(measurer, text, topLeft = Offset(points[index].x - width / 2, bottom + 8.dp.toPx()), style = labelStyle)
            }
        }
        Text("Weight, kg · Sessions, oldest first", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
