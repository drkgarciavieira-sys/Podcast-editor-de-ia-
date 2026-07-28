package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainViewModel
import com.example.ui.theme.CameraWideColor
import com.example.ui.theme.SpeakerALeftColor
import com.example.ui.theme.SpeakerBRightColor
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSecondary
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant

@Composable
fun StudioPreviewScreen(
    viewModel: MainViewModel,
    activeCamera: String,
    activeSpeaker: String,
    currentTime: Float,
    totalDuration: Float,
    isPlaying: Boolean,
    isProcessing: Boolean,
    processingProgress: Float
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header Banner
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = StudioPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Estúdio Multicâmera IA",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Text(
                    text = "3 Câmeras Virtuais · Transições Suaves · WhisperX",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = if (activeCamera == "WIDE") CameraWideColor.copy(alpha = 0.2f)
                else if (activeCamera == "LEFT") SpeakerALeftColor.copy(alpha = 0.2f)
                else SpeakerBRightColor.copy(alpha = 0.2f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, StudioBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (activeCamera == "WIDE") CameraWideColor
                                else if (activeCamera == "LEFT") SpeakerALeftColor
                                else SpeakerBRightColor
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (activeCamera) {
                            "LEFT" -> "Câmera 2 (Close Esq)"
                            "RIGHT" -> "Câmera 3 (Close Dir)"
                            else -> "Câmera 1 (Plano Aberto)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Live Virtual Camera Viewport Frame
        VirtualCameraViewport(
            activeCamera = activeCamera,
            activeSpeaker = activeSpeaker,
            currentTime = currentTime,
            totalDuration = totalDuration
        )

        // Player Controls
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            shape = RoundedCornerShape(16.dp),
            border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(StudioBorder, StudioBorder)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.togglePlayback() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(StudioPrimary)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Tempo: ${String.format("%.1f", currentTime)}s",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Total: ${String.format("%.1f", totalDuration)}s",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Slider(
                            value = currentTime,
                            onValueChange = { viewModel.seekTo(it) },
                            valueRange = 0f..totalDuration,
                            colors = SliderDefaults.colors(
                                thumbColor = StudioSecondary,
                                activeTrackColor = StudioPrimary,
                                inactiveTrackColor = StudioSurfaceVariant
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Speaker Active Badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurfaceVariant, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = StudioSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Locutor Ativo (WhisperX):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = activeSpeaker,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (activeSpeaker.contains("Esquerda")) SpeakerALeftColor
                        else if (activeSpeaker.contains("Direita")) SpeakerBRightColor
                        else CameraWideColor
                    )
                }
            }
        }

        // 3-Camera Selector Bar
        Text(
            text = "Câmeras Virtuais do Sistema",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CameraCardButton(
                title = "Câmera 1",
                subtitle = "Plano Aberto (Ambos)",
                isActive = activeCamera == "WIDE",
                color = CameraWideColor,
                modifier = Modifier.weight(1f)
            )
            CameraCardButton(
                title = "Câmera 2",
                subtitle = "Close Esquerda (Speaker A)",
                isActive = activeCamera == "LEFT",
                color = SpeakerALeftColor,
                modifier = Modifier.weight(1f)
            )
            CameraCardButton(
                title = "Câmera 3",
                subtitle = "Close Direita (Speaker B)",
                isActive = activeCamera == "RIGHT",
                color = SpeakerBRightColor,
                modifier = Modifier.weight(1f)
            )
        }

        // Action Run Pipeline Button
        Button(
            onClick = { viewModel.runAutoEditPipeline() },
            enabled = !isProcessing,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = StudioPrimary,
                disabledContainerColor = StudioSurfaceVariant
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isProcessing) "Processando Edição..." else "EXECUTAR EDIÇÃO AUTOMÁTICA",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        if (isProcessing) {
            Column(modifier = Modifier.fillMaxWidth()) {
                LinearProgressIndicator(
                    progress = { processingProgress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = StudioSecondary,
                    trackColor = StudioSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Aguarde... Diarização, enquadramento e renderização de vídeo em andamento.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun VirtualCameraViewport(
    activeCamera: String,
    activeSpeaker: String,
    currentTime: Float,
    totalDuration: Float
) {
    // Smooth transition animations
    val targetZoom = when (activeCamera) {
        "LEFT", "RIGHT" -> 1.35f
        else -> 1.0f
    }
    val animatedZoom by animateFloatAsState(
        targetValue = targetZoom,
        animationSpec = tween(durationMillis = 500)
    )

    val targetOffsetX = when (activeCamera) {
        "LEFT" -> 0.24f
        "RIGHT" -> -0.24f
        else -> 0.0f
    }
    val animatedOffsetX by animateFloatAsState(
        targetValue = targetOffsetX,
        animationSpec = tween(durationMillis = 500)
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF090A0F)),
        border = CardDefaults.outlinedCardBorder().copy(brush = Brush.linearGradient(listOf(StudioBorder, StudioBorder)))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Studio Background Grid
                val gridStep = 40.dp.toPx()
                for (x in 0..w.toInt() step gridStep.toInt()) {
                    drawLine(
                        color = Color(0xFF1B1D2A),
                        start = Offset(x.toFloat(), 0f),
                        end = Offset(x.toFloat(), h),
                        strokeWidth = 1f
                    )
                }
                for (y in 0..h.toInt() step gridStep.toInt()) {
                    drawLine(
                        color = Color(0xFF1B1D2A),
                        start = Offset(0f, y.toFloat()),
                        end = Offset(w, y.toFloat()),
                        strokeWidth = 1f
                    )
                }

                // Studio Table Illustration
                drawRoundRect(
                    color = Color(0xFF1E2133),
                    topLeft = Offset(w * 0.1f, h * 0.65f),
                    size = Size(w * 0.8f, h * 0.25f),
                    cornerRadius = CornerRadius(16f, 16f)
                )

                // Microphones
                drawCircle(color = Color(0xFF3F4462), radius = 12f, center = Offset(w * 0.3f, h * 0.62f))
                drawCircle(color = Color(0xFF3F4462), radius = 12f, center = Offset(w * 0.7f, h * 0.62f))

                // Speaker A (Left Person Avatar)
                val leftCenterX = w * (0.28f + animatedOffsetX)
                val leftCenterY = h * 0.40f
                val headRadius = 28f * animatedZoom

                // Speaker A Body
                drawRoundRect(
                    color = if (activeCamera == "LEFT") SpeakerALeftColor else Color(0xFF32364E),
                    topLeft = Offset(leftCenterX - (36f * animatedZoom), leftCenterY + headRadius),
                    size = Size(72f * animatedZoom, 90f * animatedZoom),
                    cornerRadius = CornerRadius(20f, 20f)
                )
                // Speaker A Head
                drawCircle(
                    color = if (activeCamera == "LEFT") SpeakerALeftColor else Color(0xFF4A5072),
                    radius = headRadius,
                    center = Offset(leftCenterX, leftCenterY)
                )

                // Face Bounding Box - Left Person (Cyan)
                if (activeCamera == "LEFT" || activeCamera == "WIDE") {
                    val boxW = 88f * animatedZoom
                    val boxH = 110f * animatedZoom
                    drawRoundRect(
                        color = SpeakerALeftColor,
                        topLeft = Offset(leftCenterX - (boxW / 2), leftCenterY - headRadius - 10f),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(
                            width = if (activeCamera == "LEFT") 3f else 1.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                        )
                    )
                }

                // Speaker B (Right Person Avatar)
                val rightCenterX = w * (0.72f + animatedOffsetX)
                val rightCenterY = h * 0.40f

                // Speaker B Body
                drawRoundRect(
                    color = if (activeCamera == "RIGHT") SpeakerBRightColor else Color(0xFF32364E),
                    topLeft = Offset(rightCenterX - (36f * animatedZoom), rightCenterY + headRadius),
                    size = Size(72f * animatedZoom, 90f * animatedZoom),
                    cornerRadius = CornerRadius(20f, 20f)
                )
                // Speaker B Head
                drawCircle(
                    color = if (activeCamera == "RIGHT") SpeakerBRightColor else Color(0xFF4A5072),
                    radius = headRadius,
                    center = Offset(rightCenterX, rightCenterY)
                )

                // Face Bounding Box - Right Person (Coral)
                if (activeCamera == "RIGHT" || activeCamera == "WIDE") {
                    val boxW = 88f * animatedZoom
                    val boxH = 110f * animatedZoom
                    drawRoundRect(
                        color = SpeakerBRightColor,
                        topLeft = Offset(rightCenterX - (boxW / 2), rightCenterY - headRadius - 10f),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(
                            width = if (activeCamera == "RIGHT") 3f else 1.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                        )
                    )
                }

                // Safe Margin Top Guideline Line (Headroom protection)
                drawLine(
                    color = Color(0x66FFC107),
                    start = Offset(0f, h * 0.15f),
                    end = Offset(w, h * 0.15f),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                )
            }

            // Top Overlay Labels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "REC · 1080p 30fps",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.Red,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Zoom: ${String.format("%.2f", animatedZoom)}x",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Bottom Headroom Safety Margin Indicator Label
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 28.dp)
                    .background(Color(0xCC000000), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "MARGEM DE SEGURANÇA (cabeça/testa)",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = Color(0xFFFFC107)
                )
            }
        }
    }
}

@Composable
fun CameraCardButton(
    title: String,
    subtitle: String,
    isActive: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val containerBg by animateColorAsState(
        targetValue = if (isActive) color.copy(alpha = 0.18f) else StudioSurface
    )

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerBg),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.linearGradient(
                listOf(if (isActive) color else StudioBorder, if (isActive) color else StudioBorder)
            )
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isActive) color else Color.Gray)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) color else Color.White
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
