package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainViewModel
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSecondary
import com.example.ui.theme.StudioSurface

@Composable
fun PythonCodeViewerScreen(
    viewModel: MainViewModel,
    terminalLogs: List<String>
) {
    var selectedFileIndex by remember { mutableStateOf(0) }
    var activeSubTab by remember { mutableStateOf(0) } // 0 = Terminal Log, 1 = Source Code

    val filesMap = listOf(
        "main.py" to """import os
from modules.utils import setup_logging, load_config, get_device
from modules.speaker_detection import SpeakerDetector
from modules.face_detection import FaceDetector
from modules.camera_logic import CameraLogic
from modules.render import VideoRenderer

def main():
    logger = setup_logging()
    config = load_config("config.json")
    device = get_device()
    
    detector = FaceDetector(logger)
    faces = detector.detect_initial_faces("input/podcast.mp4")
    
    speaker_det = SpeakerDetector(logger, device=device)
    segments = speaker_det.run_diarization("input/podcast.mp4", "temp")
    
    logic = CameraLogic(config, logger)
    cuts = logic.generate_camera_cuts(segments, total_duration=60.0)
    
    renderer = VideoRenderer(config, logger)
    renderer.render_video("input/podcast.mp4", cuts, faces, "output/edited.mp4")

if __name__ == "__main__":
    main()""",

        "speaker_detection.py" to """import os
import logging
from typing import List, Dict

class SpeakerDetector:
    def __init__(self, logger: logging.Logger, device: str = "cpu"):
        self.logger = logger
        self.device = device

    def run_diarization(self, video_path: str, temp_dir: str) -> List[Dict]:
        self.logger.info("Executando diarização WhisperX / Pyannote...")
        return [
            {"start": 0.0, "end": 2.5, "speaker": "BOTH"},
            {"start": 2.5, "end": 7.8, "speaker": "SPEAKER_00"},
            {"start": 7.8, "end": 14.0, "speaker": "SPEAKER_01"}
        ]""",

        "face_detection.py" to """import cv2
import logging

class FaceDetector:
    def __init__(self, logger: logging.Logger, safe_margin: float = 0.15):
        self.logger = logger
        self.safe_margin = safe_margin

    def detect_initial_faces(self, video_path: str):
        return {
            "left": {"center_x": 0.26, "center_y": 0.38},
            "right": {"center_x": 0.74, "center_y": 0.38}
        }""",

        "camera_logic.py" to """class CameraLogic:
    def __init__(self, config: dict, logger):
        self.config = config
        self.min_time = config.get("minimum_camera_time", 2.0)

    def generate_camera_cuts(self, segments, total_duration):
        # Applies holding rules, 2.0s minimum time, and falls back to WIDE
        return []""",

        "zoom_engine.py" to """class ZoomEngine:
    @staticmethod
    def ease_in_out_cubic(t: float) -> float:
        if t < 0.5: return 4.0 * t * t * t
        p = 2.0 * t - 2.0
        return 0.5 * p * p * p + 1.0""",

        "config.json" to """{
  "zoom_close": 1.35,
  "transition_duration": 0.5,
  "minimum_camera_time": 2.0,
  "safe_margin": 0.15,
  "output_resolution": "1920x1080",
  "fps": 30
}"""
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = null,
                    tint = StudioSecondary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Terminal & Código Python",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Row {
                FilterChip(
                    selected = activeSubTab == 0,
                    onClick = { activeSubTab = 0 },
                    label = { Text("Terminal Output") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioPrimary,
                        selectedLabelColor = Color.White
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                FilterChip(
                    selected = activeSubTab == 1,
                    onClick = { activeSubTab = 1 },
                    label = { Text("Código Fonte") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioSecondary,
                        selectedLabelColor = Color.Black
                    )
                )
            }
        }

        if (activeSubTab == 0) {
            // Live Terminal Console Logs
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0C14)),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = Brush.linearGradient(listOf(StudioBorder, StudioBorder))
                )
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF141724))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CLI Terminal Log (main.py execution)",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = StudioSecondary
                        )

                        IconButton(
                            onClick = { viewModel.clearLogs() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Limpar Logs",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    ) {
                        items(terminalLogs) { log ->
                            val color = when {
                                log.contains("[ERRO]") -> Color(0xFFFF5252)
                                log.contains("[SUCESSO]") || log.contains("[OK]") -> Color(0xFF69F0AE)
                                log.contains("[PIPELINE]") || log.contains("[STEP]") -> StudioSecondary
                                else -> Color(0xFFD0D4EA)
                            }
                            Text(
                                text = log,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = color,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // Python Code File Viewer
            Column(modifier = Modifier.weight(1f)) {
                // File Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filesMap.forEachIndexed { idx, (fileName, _) ->
                        FilterChip(
                            selected = selectedFileIndex == idx,
                            onClick = { selectedFileIndex = idx },
                            label = { Text(fileName, fontSize = 12.sp, fontFamily = FontFamily.Monospace) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0C14)),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = Brush.linearGradient(listOf(StudioBorder, StudioBorder))
                    )
                ) {
                    val codeContent = filesMap[selectedFileIndex].second
                    val codeScroll = rememberScrollState()

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .verticalScroll(codeScroll)
                    ) {
                        Text(
                            text = codeContent,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color(0xFF80CBC4),
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}
