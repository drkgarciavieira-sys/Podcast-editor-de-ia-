package com.example.engine

import com.example.data.db.CameraCutEntity
import com.example.data.model.PodcastConfig
import kotlin.math.max
import kotlin.math.min

/**
 * Android Multicam Engine mirroring the Python execution pipeline.
 * Evaluates face coordinates, speaker audio diarization intervals,
 * 2s camera hold rule, safe head margins, and smooth cubic zoom easing.
 */
class MulticamEngine {

    data class FaceBounds(
        val xRatio: Float,
        val yRatio: Float,
        val wRatio: Float,
        val hRatio: Float,
        val centerX: Float,
        val centerY: Float
    )

    data class AudioSegment(
        val startTime: Float,
        val endTime: Float,
        val speaker: String, // "SPEAKER_00" (Left), "SPEAKER_01" (Right), "BOTH"
        val text: String
    )

    data class ActiveCameraFrame(
        val cameraType: String, // "WIDE", "LEFT", "RIGHT"
        val currentZoom: Float,
        val cropX: Float,
        val cropY: Float,
        val cropW: Float,
        val cropH: Float,
        val easeProgress: Float
    )

    val leftFace = FaceBounds(
        xRatio = 0.12f, yRatio = 0.18f, wRatio = 0.28f, hRatio = 0.40f,
        centerX = 0.26f, centerY = 0.38f
    )

    val rightFace = FaceBounds(
        xRatio = 0.60f, yRatio = 0.18f, wRatio = 0.28f, hRatio = 0.40f,
        centerX = 0.74f, centerY = 0.38f
    )

    fun generateSampleDiarization(): List<AudioSegment> {
        return listOf(
            AudioSegment(0.0f, 3.2f, "BOTH", "Sejam bem-vindos ao Podcast Tech Talk! Hoje com dois convidados especiais."),
            AudioSegment(3.2f, 8.5f, "SPEAKER_00", "Olá pessoal! É um prazer estar aqui para discutir sobre Inteligência Artificial."),
            AudioSegment(8.5f, 9.2f, "SPEAKER_00", "Com certeza..."), // short phrase
            AudioSegment(9.2f, 16.0f, "SPEAKER_01", "Com certeza! O processamento automático de vídeo com WhisperX revolucionou tudo."),
            AudioSegment(16.0f, 18.5f, "BOTH", "[Risos simultâneos] Exatamente, economiza horas de edição no estúdio!"),
            AudioSegment(18.5f, 25.0f, "SPEAKER_00", "A detecção de rostos garante que nenhum participante fique fora de enquadramento."),
            AudioSegment(25.0f, 32.0f, "SPEAKER_01", "E a interpolação suave de zoom evita aquele efeito brusco e incômodo de troca de câmera."),
            AudioSegment(32.0f, 38.0f, "SPEAKER_00", "Sim! A câmera 1 mostra o plano aberto e as câmeras 2 e 3 dão o close individual."),
            AudioSegment(38.0f, 42.0f, "BOTH", "Obrigado a todos que assistiram! Até o próximo episódio.")
        )
    }

    fun processCameraCuts(
        projectId: Long,
        segments: List<AudioSegment>,
        config: PodcastConfig
    ): List<CameraCutEntity> {
        val minHold = config.minimumCameraTime
        val rawCuts = mutableListOf<CameraCutEntity>()

        for (seg in segments) {
            val camType = when (seg.speaker) {
                "SPEAKER_00" -> "LEFT"
                "SPEAKER_01" -> "RIGHT"
                else -> "WIDE"
            }
            val speakerName = when (seg.speaker) {
                "SPEAKER_00" -> "Speaker A (Esquerda)"
                "SPEAKER_01" -> "Speaker B (Direita)"
                else -> "Ambos (Plano Aberto)"
            }

            val cropBox = calculateCropBox(camType, config.zoomClose)

            rawCuts.add(
                CameraCutEntity(
                    projectId = projectId,
                    startTime = seg.startTime,
                    endTime = seg.endTime,
                    cameraType = camType,
                    speakerName = speakerName,
                    cropX = cropBox[0],
                    cropY = cropBox[1],
                    cropWidth = cropBox[2],
                    cropHeight = cropBox[3]
                )
            )
        }

        // Apply intelligent minimum duration & merging rules
        val refined = mutableListOf<CameraCutEntity>()
        var currentCut: CameraCutEntity? = null

        for (cut in rawCuts) {
            val dur = cut.endTime - cut.startTime
            var processedCut = cut

            // Rule: Short phrases (< 1.2s) fall back to WIDE shot
            if (dur < 1.2f && processedCut.cameraType != "WIDE") {
                val wideBox = calculateCropBox("WIDE", 1.0f)
                processedCut = processedCut.copy(
                    cameraType = "WIDE",
                    speakerName = "Ambos (Plano Aberto)",
                    cropX = wideBox[0],
                    cropY = wideBox[1],
                    cropWidth = wideBox[2],
                    cropHeight = wideBox[3]
                )
            }

            if (currentCut == null) {
                currentCut = processedCut
                continue
            }

            if (currentCut.cameraType == processedCut.cameraType) {
                currentCut = currentCut.copy(endTime = processedCut.endTime)
            } else {
                val currentDur = currentCut.endTime - currentCut.startTime
                if (currentDur < minHold) {
                    val extendedEnd = currentCut.startTime + minHold
                    currentCut = currentCut.copy(endTime = extendedEnd)
                    processedCut = processedCut.copy(startTime = max(extendedEnd, processedCut.startTime))
                }
                if (processedCut.startTime < processedCut.endTime) {
                    refined.add(currentCut)
                    currentCut = processedCut
                }
            }
        }
        if (currentCut != null) {
            refined.add(currentCut)
        }

        return refined
    }

    fun calculateCropBox(cameraType: String, zoomClose: Float): FloatArray {
        if (cameraType == "WIDE") {
            return floatArrayOf(0.0f, 0.0f, 1.0f, 1.0f)
        }
        val targetFace = if (cameraType == "LEFT") leftFace else rightFace
        val cropW = 1.0f / zoomClose
        val cropH = 1.0f / zoomClose

        var cropX = targetFace.centerX - (cropW / 2f)
        var cropY = targetFace.centerY - (cropH * 0.4f) // Preserve head headroom

        cropX = max(0.0f, min(1.0f - cropW, cropX))
        cropY = max(0.0f, min(1.0f - cropH, cropY))

        return floatArrayOf(cropX, cropY, cropW, cropH)
    }

    /**
     * Calculates smooth Ease-In-Out cubic transition for preview player
     */
    fun easeInOutCubic(t: Float): Float {
        val clamped = t.coerceIn(0.0f, 1.0f)
        return if (clamped < 0.5f) {
            4.0f * clamped * clamped * clamped
        } else {
            val p = 2.0f * clamped - 2.0f
            0.5f * p * p * p + 1.0f
        }
    }
}
