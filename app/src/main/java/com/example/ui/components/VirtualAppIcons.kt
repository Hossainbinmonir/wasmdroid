package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.VirtualAppId
import com.example.ui.theme.WasmdroidPalette

@Composable
fun VirtualAppIcon(
    appId: VirtualAppId,
    circular: Boolean,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val shape = if (circular) CircleShape else RoundedCornerShape(16.dp)
    val olive = WasmdroidPalette.OlivePrimary

    val bgColor = when (appId) {
        VirtualAppId.WORK_HUB -> Color(0xFF1A2A20)
        VirtualAppId.FILES -> Color.White
        VirtualAppId.FILE_MANAGER -> olive
        VirtualAppId.NOTES -> olive
        VirtualAppId.CALCULATOR -> olive
        VirtualAppId.FENNEC -> Color(0xFF1E173B)
        VirtualAppId.GAME_2048 -> Color.White
        VirtualAppId.AUDIO_FX -> Color(0xFF9F3E67)
        VirtualAppId.CLOCK -> Color(0xFF2B2E33)
        VirtualAppId.ETAR -> Color.White
        VirtualAppId.FOSS_BROWSER -> Color(0xFFF4F1E2)
        VirtualAppId.GALLERY -> Color.White
        VirtualAppId.MUSIC -> Color.White
        VirtualAppId.SETTINGS -> Color.White
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        when (appId) {
            VirtualAppId.WORK_HUB -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val w = this.size.width
                    val h = this.size.height
                    // Briefcase handle
                    drawRoundRect(
                        color = Color(0xFFA8D58E),
                        topLeft = Offset(w * 0.32f, h * 0.08f),
                        size = Size(w * 0.36f, h * 0.22f),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(width = 5f)
                    )
                    // Briefcase body
                    drawRoundRect(
                        color = WasmdroidPalette.OliveBright,
                        topLeft = Offset(0f, h * 0.24f),
                        size = Size(w, h * 0.66f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    // Clasp
                    drawCircle(
                        color = Color(0xFFA8D58E),
                        radius = w * 0.1f,
                        center = Offset(w * 0.5f, h * 0.54f)
                    )
                }
            }

            VirtualAppId.FILES -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(11.dp)) {
                    val w = this.size.width
                    val h = this.size.height
                    val tab = Path().apply {
                        moveTo(0f, h * 0.25f)
                        lineTo(w * 0.42f, h * 0.25f)
                        lineTo(w * 0.54f, h * 0.36f)
                        lineTo(w, h * 0.36f)
                        lineTo(w, h * 0.88f)
                        lineTo(0f, h * 0.88f)
                        close()
                    }
                    drawPath(tab, color = Color(0xFF6B9CF2))
                    drawRoundRect(
                        color = Color(0xFFDCE8FC),
                        topLeft = Offset(0f, h * 0.42f),
                        size = Size(w, h * 0.46f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }

            VirtualAppId.FILE_MANAGER -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(13.dp)) {
                    val w = this.size.width
                    val h = this.size.height
                    val path = Path().apply {
                        moveTo(0f, h * 0.18f)
                        lineTo(w * 0.4f, h * 0.18f)
                        lineTo(w * 0.52f, h * 0.32f)
                        lineTo(w, h * 0.32f)
                        lineTo(w, h * 0.85f)
                        lineTo(0f, h * 0.85f)
                        close()
                    }
                    drawPath(path, color = Color.White, style = Stroke(width = 5f, cap = StrokeCap.Round))
                    drawLine(
                        color = Color.White,
                        start = Offset(0f, h * 0.48f),
                        end = Offset(w, h * 0.48f),
                        strokeWidth = 4f
                    )
                }
            }

            VirtualAppId.NOTES -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(13.dp)) {
                    val w = this.size.width
                    val h = this.size.height
                    val stroke = 5.5f
                    drawLine(Color.White, Offset(w * 0.08f, h * 0.25f), Offset(w * 0.72f, h * 0.25f), stroke, StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.08f, h * 0.5f), Offset(w * 0.55f, h * 0.5f), stroke, StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.08f, h * 0.75f), Offset(w * 0.42f, h * 0.75f), stroke, StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.62f, h * 0.78f), Offset(w * 0.92f, h * 0.45f), 8f, StrokeCap.Round)
                }
            }

            VirtualAppId.CALCULATOR -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val w = this.size.width
                    val h = this.size.height
                    val s = 5.5f
                    // minus
                    drawLine(Color.White, Offset(0f, h * 0.22f), Offset(w * 0.34f, h * 0.22f), s, StrokeCap.Round)
                    // multiply
                    drawLine(Color.White, Offset(w * 0.66f, h * 0.08f), Offset(w * 0.96f, h * 0.36f), s, StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.96f, h * 0.08f), Offset(w * 0.66f, h * 0.36f), s, StrokeCap.Round)
                    // plus
                    drawLine(Color.White, Offset(0f, h * 0.78f), Offset(w * 0.34f, h * 0.78f), s, StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.17f, h * 0.61f), Offset(w * 0.17f, h * 0.95f), s, StrokeCap.Round)
                    // equals
                    drawLine(Color.White, Offset(w * 0.64f, h * 0.68f), Offset(w * 0.98f, h * 0.68f), s, StrokeCap.Round)
                    drawLine(Color.White, Offset(w * 0.64f, h * 0.86f), Offset(w * 0.98f, h * 0.86f), s, StrokeCap.Round)
                }
            }

            VirtualAppId.FENNEC -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(9.dp)) {
                    val w = this.size.width
                    val h = this.size.height
                    // Ears
                    val leftEar = Path().apply {
                        moveTo(w * 0.12f, h * 0.55f)
                        lineTo(w * 0.16f, h * 0.12f)
                        lineTo(w * 0.44f, h * 0.38f)
                        close()
                    }
                    val rightEar = Path().apply {
                        moveTo(w * 0.88f, h * 0.55f)
                        lineTo(w * 0.84f, h * 0.12f)
                        lineTo(w * 0.56f, h * 0.38f)
                        close()
                    }
                    val snout = Path().apply {
                        moveTo(w * 0.12f, h * 0.55f)
                        lineTo(w * 0.5f, h * 0.88f)
                        lineTo(w * 0.88f, h * 0.55f)
                        lineTo(w * 0.5f, h * 0.34f)
                        close()
                    }
                    drawPath(leftEar, Color(0xFFE7B65A))
                    drawPath(rightEar, Color(0xFFE7B65A))
                    drawPath(snout, Color(0xFFF6D984))
                    drawCircle(Color(0xFF1E173B), radius = w * 0.045f, center = Offset(w * 0.37f, h * 0.62f))
                    drawCircle(Color(0xFF1E173B), radius = w * 0.045f, center = Offset(w * 0.63f, h * 0.62f))
                    drawCircle(Color(0xFF1E173B), radius = w * 0.055f, center = Offset(w * 0.5f, h * 0.85f))
                }
            }

            VirtualAppId.GAME_2048 -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(11.dp)) {
                    val w = this.size.width
                    val h = this.size.height
                    drawRoundRect(
                        color = Color(0xFF47699B),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    val gap = 4f
                    val cellW = (w - gap * 4) / 3f
                    val cellH = (h - gap * 4) / 3f
                    for (r in 0..2) {
                        for (c in 0..2) {
                            drawRoundRect(
                                color = if (r == 1 && c < 2) Color(0xFF6B8EC2) else Color(0xFF5679AE),
                                topLeft = Offset(gap + c * (cellW + gap), gap + r * (cellH + gap)),
                                size = Size(cellW, cellH),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }
                }
                Text(
                    text = "20\n48",
                    color = Color.White,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            VirtualAppId.AUDIO_FX -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    val w = this.size.width
                    val h = this.size.height
                    val cone = Path().apply {
                        moveTo(w * 0.1f, h * 0.9f)
                        lineTo(w * 0.5f, h * 0.25f)
                        lineTo(w * 0.9f, h * 0.9f)
                        close()
                    }
                    drawPath(cone, Color(0xFF2D2E32))
                    drawCircle(Color.White, radius = w * 0.22f, center = Offset(w * 0.5f, h * 0.44f))
                }
            }

            VirtualAppId.CLOCK -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val c = Offset(this.size.width / 2f, this.size.height / 2f)
                    drawLine(Color.White, c, Offset(c.x - 12f, c.y - 18f), 5f, StrokeCap.Round)
                    drawLine(Color(0xFFE7B65A), c, Offset(c.x + 20f, c.y + 6f), 5f, StrokeCap.Round)
                    drawCircle(Color(0xFFE7B65A), radius = 5f, center = c)
                }
            }

            VirtualAppId.ETAR -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val w = this.size.width
                    val h = this.size.height
                    drawRoundRect(
                        color = Color(0xFF8ABAB3),
                        topLeft = Offset(0f, 0f),
                        size = Size(w, h * 0.34f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawCircle(Color(0xFF3E4A4B), radius = 4f, center = Offset(w * 0.28f, h * 0.18f))
                    drawCircle(Color(0xFF3E4A4B), radius = 4f, center = Offset(w * 0.72f, h * 0.18f))
                }
                Text(
                    text = "30",
                    color = Color(0xFF2A3036),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            VirtualAppId.FOSS_BROWSER -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val c = Offset(this.size.width / 2f, this.size.height / 2f)
                    val r = this.size.minDimension / 2f
                    val oliveInk = Color(0xFF68642B)
                    drawCircle(oliveInk, radius = r, center = c, style = Stroke(4.5f))
                    drawOval(
                        oliveInk,
                        topLeft = Offset(c.x - r * 0.45f, c.y - r),
                        size = Size(r * 0.9f, r * 2f),
                        style = Stroke(4f)
                    )
                    drawLine(oliveInk, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 4f)
                }
            }

            VirtualAppId.GALLERY -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(11.dp)) {
                    val w = this.size.width
                    val h = this.size.height
                    drawRoundRect(
                        color = Color(0xFFD6E4FA),
                        topLeft = Offset(0f, h * 0.14f),
                        size = Size(w, h * 0.72f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawCircle(Color(0xFFE5B84B), radius = w * 0.11f, center = Offset(w * 0.7f, h * 0.3f))
                    val m1 = Path().apply {
                        moveTo(0f, h * 0.86f)
                        lineTo(w * 0.42f, h * 0.42f)
                        lineTo(w * 0.75f, h * 0.86f)
                        close()
                    }
                    val m2 = Path().apply {
                        moveTo(w * 0.48f, h * 0.86f)
                        lineTo(w * 0.78f, h * 0.48f)
                        lineTo(w, h * 0.86f)
                        close()
                    }
                    drawPath(m1, Color(0xFF6B9CF2))
                    drawPath(m2, Color(0xFF2B3544))
                }
            }

            VirtualAppId.MUSIC -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(13.dp)) {
                    val w = this.size.width
                    val h = this.size.height
                    val noteColor = Color(0xFFB34C7B)
                    drawLine(noteColor, Offset(w * 0.35f, h * 0.22f), Offset(w * 0.88f, h * 0.12f), 7f, StrokeCap.Round)
                    drawLine(noteColor, Offset(w * 0.35f, h * 0.22f), Offset(w * 0.35f, h * 0.75f), 6f, StrokeCap.Round)
                    drawLine(noteColor, Offset(w * 0.88f, h * 0.12f), Offset(w * 0.88f, h * 0.66f), 6f, StrokeCap.Round)
                    drawCircle(noteColor, radius = w * 0.16f, center = Offset(w * 0.24f, h * 0.78f))
                    drawCircle(noteColor, radius = w * 0.16f, center = Offset(w * 0.76f, h * 0.68f))
                }
            }

            VirtualAppId.SETTINGS -> {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    val c = Offset(this.size.width / 2f, this.size.height / 2f)
                    val gearTeal = Color(0xFF6A8A92)
                    drawCircle(gearTeal, radius = this.size.minDimension * 0.36f, center = c, style = Stroke(12f))
                    for (i in 0 until 8) {
                        val angle = Math.toRadians((i * 45).toDouble())
                        val start = Offset(
                            c.x + (this.size.minDimension * 0.32f * kotlin.math.cos(angle)).toFloat(),
                            c.y + (this.size.minDimension * 0.32f * kotlin.math.sin(angle)).toFloat()
                        )
                        val end = Offset(
                            c.x + (this.size.minDimension * 0.47f * kotlin.math.cos(angle)).toFloat(),
                            c.y + (this.size.minDimension * 0.47f * kotlin.math.sin(angle)).toFloat()
                        )
                        drawLine(gearTeal, start, end, strokeWidth = 10f, cap = StrokeCap.Round)
                    }
                    drawCircle(Color(0xFFCFE0E4), radius = this.size.minDimension * 0.2f, center = c)
                    drawCircle(Color(0xFF2B3538), radius = this.size.minDimension * 0.09f, center = c)
                }
            }
        }
    }
}
