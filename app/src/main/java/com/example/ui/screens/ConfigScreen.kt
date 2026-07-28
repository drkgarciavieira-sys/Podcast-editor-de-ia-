package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PodcastConfig
import com.example.ui.MainViewModel
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSecondary
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant

@Composable
fun ConfigScreen(
    viewModel: MainViewModel,
    config: PodcastConfig
) {
    val scrollState = rememberScrollState()

    var zoomClose by remember(config) { mutableFloatStateOf(config.zoomClose) }
    var transitionDuration by remember(config) { mutableFloatStateOf(config.transitionDuration) }
    var minCameraTime by remember(config) { mutableFloatStateOf(config.minimumCameraTime) }
    var safeMargin by remember(config) { mutableFloatStateOf(config.safeMargin) }
    var resolution by remember(config) { mutableStateOf(config.outputResolution) }
    var fps by remember(config) { mutableStateOf(config.fps) }
    var useGpu by remember(config) { mutableStateOf(config.useGpuAcceleration) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = StudioSecondary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Configurações (config.json)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Text(
                    text = "Ajuste os parâmetros do algoritmo multicâmera",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = {
                    val defaultCfg = PodcastConfig()
                    zoomClose = defaultCfg.zoomClose
                    transitionDuration = defaultCfg.transitionDuration
                    minCameraTime = defaultCfg.minimumCameraTime
                    safeMargin = defaultCfg.safeMargin
                    resolution = defaultCfg.outputResolution
                    fps = defaultCfg.fps
                    useGpu = defaultCfg.useGpuAcceleration
                    viewModel.updateConfig(defaultCfg)
                },
                shape = RoundedCornerShape(12.dp),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = Brush.linearGradient(listOf(StudioBorder, StudioBorder))
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Padrão", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // 1. Zoom Close Level
        ConfigSliderCard(
            title = "Nível de Zoom nos Closes (zoom_close)",
            valueText = "${String.format("%.2f", zoomClose)}x",
            icon = Icons.Default.ZoomIn,
            description = "Fator de aproximação digital nas Câmeras 2 (Esq) e 3 (Dir)"
        ) {
            Slider(
                value = zoomClose,
                onValueChange = {
                    zoomClose = it
                    viewModel.updateConfig(
                        config.copy(
                            zoomClose = zoomClose,
                            transitionDuration = transitionDuration,
                            minimumCameraTime = minCameraTime,
                            safeMargin = safeMargin,
                            outputResolution = resolution,
                            fps = fps,
                            useGpuAcceleration = useGpu
                        )
                    )
                },
                valueRange = 1.10f..2.0f,
                colors = SliderDefaults.colors(
                    thumbColor = StudioSecondary,
                    activeTrackColor = StudioPrimary,
                    inactiveTrackColor = StudioSurfaceVariant
                )
            )
        }

        // 2. Minimum Camera Hold Time
        ConfigSliderCard(
            title = "Tempo Mínimo por Câmera (minimum_camera_time)",
            valueText = "${String.format("%.1f", minCameraTime)}s",
            icon = Icons.Default.Speed,
            description = "Duração mínima que a câmera permanece fixada antes de trocar"
        ) {
            Slider(
                value = minCameraTime,
                onValueChange = {
                    minCameraTime = it
                    viewModel.updateConfig(
                        config.copy(
                            zoomClose = zoomClose,
                            transitionDuration = transitionDuration,
                            minimumCameraTime = minCameraTime,
                            safeMargin = safeMargin,
                            outputResolution = resolution,
                            fps = fps,
                            useGpuAcceleration = useGpu
                        )
                    )
                },
                valueRange = 0.5f..5.0f,
                colors = SliderDefaults.colors(
                    thumbColor = StudioSecondary,
                    activeTrackColor = StudioPrimary,
                    inactiveTrackColor = StudioSurfaceVariant
                )
            )
        }

        // 3. Transition Duration
        ConfigSliderCard(
            title = "Duração da Transição de Zoom (transition_duration)",
            valueText = "${String.format("%.2f", transitionDuration)}s",
            icon = Icons.Default.Videocam,
            description = "Tempo da animação Ease-In/Out suave entre enquadramentos"
        ) {
            Slider(
                value = transitionDuration,
                onValueChange = {
                    transitionDuration = it
                    viewModel.updateConfig(
                        config.copy(
                            zoomClose = zoomClose,
                            transitionDuration = transitionDuration,
                            minimumCameraTime = minCameraTime,
                            safeMargin = safeMargin,
                            outputResolution = resolution,
                            fps = fps,
                            useGpuAcceleration = useGpu
                        )
                    )
                },
                valueRange = 0.1f..2.0f,
                colors = SliderDefaults.colors(
                    thumbColor = StudioSecondary,
                    activeTrackColor = StudioPrimary,
                    inactiveTrackColor = StudioSurfaceVariant
                )
            )
        }

        // 4. Safe Margin (Headroom)
        ConfigSliderCard(
            title = "Margem de Segurança de Cabeça (safe_margin)",
            valueText = "${String.format("%.2f", safeMargin)}",
            icon = Icons.Default.Settings,
            description = "Margem superior em relação à testa e queixo dos participantes"
        ) {
            Slider(
                value = safeMargin,
                onValueChange = {
                    safeMargin = it
                    viewModel.updateConfig(
                        config.copy(
                            zoomClose = zoomClose,
                            transitionDuration = transitionDuration,
                            minimumCameraTime = minCameraTime,
                            safeMargin = safeMargin,
                            outputResolution = resolution,
                            fps = fps,
                            useGpuAcceleration = useGpu
                        )
                    )
                },
                valueRange = 0.05f..0.30f,
                colors = SliderDefaults.colors(
                    thumbColor = StudioSecondary,
                    activeTrackColor = StudioPrimary,
                    inactiveTrackColor = StudioSurfaceVariant
                )
            )
        }

        // 5. Output Resolution & FPS
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = CardDefaults.outlinedCardBorder().copy(
                brush = Brush.linearGradient(listOf(StudioBorder, StudioBorder))
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Resolução e Taxa de Quadros (output_resolution / fps)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("1920x1080", "1280x720", "3840x2160").forEach { resOpt ->
                        FilterChip(
                            selected = resolution == resOpt,
                            onClick = {
                                resolution = resOpt
                                viewModel.updateConfig(
                                    config.copy(
                                        zoomClose = zoomClose,
                                        transitionDuration = transitionDuration,
                                        minimumCameraTime = minCameraTime,
                                        safeMargin = safeMargin,
                                        outputResolution = resolution,
                                        fps = fps,
                                        useGpuAcceleration = useGpu
                                    )
                                )
                            },
                            label = { Text(resOpt) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(24, 30, 60).forEach { fpsOpt ->
                        FilterChip(
                            selected = fps == fpsOpt,
                            onClick = {
                                fps = fpsOpt
                                viewModel.updateConfig(
                                    config.copy(
                                        zoomClose = zoomClose,
                                        transitionDuration = transitionDuration,
                                        minimumCameraTime = minCameraTime,
                                        safeMargin = safeMargin,
                                        outputResolution = resolution,
                                        fps = fps,
                                        useGpuAcceleration = useGpu
                                    )
                                )
                            },
                            label = { Text("$fpsOpt FPS") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioSecondary,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }
            }
        }

        // 6. Hardware Acceleration GPU Toggle
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = CardDefaults.outlinedCardBorder().copy(
                brush = Brush.linearGradient(listOf(StudioBorder, StudioBorder))
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Memory,
                        contentDescription = null,
                        tint = StudioSecondary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Aceleração por GPU NVIDIA (CUDA / NVENC)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Acelera diarização e renderização FFmpeg",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = useGpu,
                    onCheckedChange = {
                        useGpu = it
                        viewModel.updateConfig(
                            config.copy(
                                zoomClose = zoomClose,
                                transitionDuration = transitionDuration,
                                minimumCameraTime = minCameraTime,
                                safeMargin = safeMargin,
                                outputResolution = resolution,
                                fps = fps,
                                useGpuAcceleration = useGpu
                            )
                        )
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = StudioPrimary
                    )
                )
            }
        }
    }
}

@Composable
fun ConfigSliderCard(
    title: String,
    valueText: String,
    icon: ImageVector,
    description: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.linearGradient(listOf(StudioBorder, StudioBorder))
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = StudioPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = StudioSecondary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}
