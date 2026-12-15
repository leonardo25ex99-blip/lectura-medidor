package com.leonardo.medidorluz.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leonardo.medidorluz.logic.DialMath
import kotlin.math.cos
import kotlin.math.sin

/** Una carátula de medidor con su flecha de sentido de giro. */
@Composable
fun MeterDial(
    value: Float,
    clockwise: Boolean,
    label: String,
    modifier: Modifier = Modifier,
    needleColor: Color = RojoManecilla,
    animate: Boolean = true,
    status: Boolean? = null,
) {
    val anim by animateFloatAsState(
        targetValue = value,
        animationSpec = tween(if (animate) 550 else 0),
        label = "dial"
    )
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.82f)
        ) {
            val w = size.width
            val r = w * 0.43f
            val c = Offset(w / 2f, size.height - r - w * 0.03f)
            val stroke = w * 0.025f

            // Flecha de sentido de giro
            val ar = r + w * 0.1f
            drawArc(
                color = Color(0xFF6B7785),
                startAngle = -125f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(c.x - ar, c.y - ar),
                size = Size(ar * 2, ar * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val endDeg = if (clockwise) -55.0 else -125.0
            val th = Math.toRadians(endDeg)
            val p = Offset(c.x + (ar * cos(th)).toFloat(), c.y + (ar * sin(th)).toFloat())
            val tx = if (clockwise) -sin(th).toFloat() else sin(th).toFloat()
            val ty = if (clockwise) cos(th).toFloat() else -cos(th).toFloat()
            val nx = -ty
            val ny = tx
            val hl = w * 0.08f
            drawLine(Color(0xFF6B7785), p, Offset(p.x - tx * hl + nx * hl * 0.6f, p.y - ty * hl + ny * hl * 0.6f), stroke, StrokeCap.Round)
            drawLine(Color(0xFF6B7785), p, Offset(p.x - tx * hl - nx * hl * 0.6f, p.y - ty * hl - ny * hl * 0.6f), stroke, StrokeCap.Round)

            // Carátula
            val face = when (status) { true -> Color(0xFFDDF5E3); false -> Color(0xFFFCDCDC); null -> Color.White }
            drawCircle(face, r, c)
            if (status == null) {
                drawCircle(Color(0xFF2B2F36), r, c, style = Stroke(width = stroke * 1.2f))
            } else {
                drawCircle(if (status) Verde else Color(0xFFD32F2F), r, c, style = Stroke(width = stroke * 3f))
            }

            for (k in 0 until 10) {
                val deg = if (clockwise) k * 36.0 else -k * 36.0
                val rad = Math.toRadians(deg)
                val s = sin(rad).toFloat()
                val co = cos(rad).toFloat()
                drawLine(
                    Color(0xFF2B2F36),
                    Offset(c.x + s * r * 0.88f, c.y - co * r * 0.88f),
                    Offset(c.x + s * r * 0.97f, c.y - co * r * 0.97f),
                    stroke * 0.8f
                )
            }
            drawIntoCanvas { canvas ->
                val paint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = r * 0.26f
                    color = Color(0xFF1C1F24).toArgb()
                }
                for (k in 0 until 10) {
                    val deg = if (clockwise) k * 36.0 else -k * 36.0
                    val rad = Math.toRadians(deg)
                    val x = c.x + sin(rad).toFloat() * r * 0.66f
                    val y = c.y - cos(rad).toFloat() * r * 0.66f + paint.textSize * 0.36f
                    canvas.nativeCanvas.drawText(k.toString(), x, y, paint)
                }
            }

            // Manecilla
            val a = Math.toRadians(DialMath.valueToAngle(anim, clockwise).toDouble())
            val dx = sin(a).toFloat()
            val dy = -cos(a).toFloat()
            drawLine(
                needleColor,
                Offset(c.x - dx * r * 0.14f, c.y - dy * r * 0.14f),
                Offset(c.x + dx * r * 0.6f, c.y + dy * r * 0.6f),
                strokeWidth = r * 0.11f,
                cap = StrokeCap.Round
            )
            drawCircle(Color(0xFF2B2F36), r * 0.1f, c)
        }
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Panel metálico con las 5 carátulas. */
@Composable
fun DialsPanel(
    values: List<Float>,
    directions: List<Boolean>,
    modifier: Modifier = Modifier,
    status: List<Boolean?>? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFE9EDF2))
            .border(3.dp, GrisBorde, RoundedCornerShape(16.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (directions[0]) "Giro horario" else "Giro antihorario", fontSize = 11.sp, color = Color(0xFF55606E))
            Text(if (directions.last()) "Giro horario" else "Giro antihorario", fontSize = 11.sp, color = Color(0xFF55606E))
        }
        Row(Modifier.fillMaxWidth()) {
            val n = values.size
            val labels = DialMath.labelsFor(n)
            for (i in 0 until n) {
                MeterDial(
                    value = values[i],
                    clockwise = directions[i],
                    label = labels[i],
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp),
                    needleColor = if ((n - 1 - i) % 2 == 0 && i != 0) Color(0xFF2B2F36) else RojoManecilla,
                    status = status?.getOrNull(i)
                )
            }
        }
    }
}

@Composable
private fun SmallButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(width = 42.dp, height = 30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFF2F4F7))
            .border(1.dp, GrisBorde, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3A4350))
    }
}

/** Fila de 5 dígitos con botones + / −. */
@Composable
fun DigitEditor(
    digits: List<Int>,
    status: List<Boolean?>? = null,
    onChange: (index: Int, delta: Int) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        digits.forEachIndexed { i, d ->
            Column(
                Modifier.padding(horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SmallButton("+") { onChange(i, 1) }
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .size(width = 42.dp, height = 54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when (status?.getOrNull(i)) {
                                true -> Color(0xFFDDF5E3); false -> Color(0xFFFCDCDC); null -> Color.White
                            }
                        )
                        .border(
                            2.dp,
                            when (status?.getOrNull(i)) {
                                true -> Verde; false -> Color(0xFFD32F2F); null -> if (i == 0) Azul else GrisBorde
                            },
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$d", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                SmallButton("−") { onChange(i, -1) }
            }
        }
        Spacer(Modifier.width(6.dp))
        Text("kWh", fontSize = 18.sp, fontWeight = FontWeight.Medium)
    }
}

/** Ilustración pequeña de medidor con marco de escaneo. */
@Composable
fun MiniMeterScan(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(Color(0xFF8E9AA8))
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension * 0.42f
        drawCircle(Color(0xFFCFD6DE), r, c)
        drawCircle(Color(0xFF59636F), r, c, style = Stroke(4f))
        val dr = r * 0.17f
        for (i in 0 until 5) {
            val dc = Offset(c.x - r * 0.68f + i * r * 0.34f, c.y)
            drawCircle(Color.White, dr, dc)
            drawCircle(Color(0xFF59636F), dr, dc, style = Stroke(2f))
            val a = Math.toRadians(i * 70.0 + 20)
            drawLine(
                RojoManecilla, dc,
                Offset(dc.x + (sin(a) * dr * 0.8).toFloat(), dc.y - (cos(a) * dr * 0.8).toFloat()),
                3f
            )
        }
        val g = Color(0xFF00C853)
        drawLine(g, Offset(c.x, 0f), Offset(c.x, size.height), 2f)
        drawLine(g, Offset(0f, c.y), Offset(size.width, c.y), 2f)
        val l = size.minDimension * 0.18f
        val m = 8f
        val sw = 5f
        drawLine(g, Offset(m, m), Offset(m + l, m), sw); drawLine(g, Offset(m, m), Offset(m, m + l), sw)
        drawLine(g, Offset(size.width - m, m), Offset(size.width - m - l, m), sw); drawLine(g, Offset(size.width - m, m), Offset(size.width - m, m + l), sw)
        drawLine(g, Offset(m, size.height - m), Offset(m + l, size.height - m), sw); drawLine(g, Offset(m, size.height - m), Offset(m, size.height - m - l), sw)
        drawLine(g, Offset(size.width - m, size.height - m), Offset(size.width - m - l, size.height - m), sw); drawLine(g, Offset(size.width - m, size.height - m), Offset(size.width - m, size.height - m - l), sw)
    }
}
