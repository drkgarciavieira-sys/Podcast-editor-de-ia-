import os
import sys
import glob
import time
from modules.utils import setup_logging, load_config, get_device, check_ffmpeg, ensure_directories
from modules.speaker_detection import SpeakerDetector
from modules.face_detection import FaceDetector
from modules.camera_logic import CameraLogic
from modules.render import VideoRenderer

def main():
    logger = setup_logging()
    logger.info("=" * 60)
    logger.info("  PODCAST AUTO EDITOR AI - EDIÇÃO MULTICÂMERA AUTOMÁTICA")
    logger.info("=" * 60)
    
    # 1. Carregar Configurações
    config = load_config("config.json")
    ensure_directories(config)
    
    # 2. Verificar Ambiente & Hardware
    device = get_device()
    ffmpeg_ok = check_ffmpeg()
    
    logger.info(f"Aceleração de Hardware: {device}")
    logger.info(f"FFmpeg instalado: {'SIM' if ffmpeg_ok else 'NÃO (recomenda-se instalar)'}")
    
    input_dir = config.get("input_dir", "input")
    output_dir = config.get("output_dir", "output")
    temp_dir = config.get("temp_dir", "temp")
    
    # 3. Buscar Vídeos na Pasta Input
    video_extensions = ["*.mp4", "*.mkv", "*.mov", "*.avi"]
    input_videos = []
    for ext in video_extensions:
        input_videos.extend(glob.glob(os.path.join(input_dir, ext)))
        
    if not input_videos:
        logger.warning(f"Nenhum vídeo encontrado na pasta '{input_dir}'!")
        logger.info(f"Por favor, insira um vídeo de podcast (.mp4, .mov, .mkv) na pasta '{input_dir}' e execute novamente.")
        return

    logger.info(f"Encontrado(s) {len(input_videos)} vídeo(s) para processamento em lote.")

    # 4. Processar cada vídeo
    failures = 0
    for video_path in input_videos:
        filename = os.path.basename(video_path)
        output_name = f"edited_{filename}"
        output_path = os.path.join(output_dir, output_name)
        
        logger.info("-" * 50)
        logger.info(f"Iniciando pipeline para: {filename}")
        
        # Passo A: Detecção Inicial dos Rostos (Câmera 2 = Esquerda, Câmera 3 = Direita)
        face_detector = FaceDetector(logger, safe_margin=config.get("safe_margin", 0.15))
        face_data = face_detector.detect_initial_faces(video_path)
        
        # Passo B: Diarização de Locutores com WhisperX / Pyannote
        speaker_detector = SpeakerDetector(logger, device=device)
        audio_segments = speaker_detector.run_diarization(video_path, temp_dir)
        
        # Passo C: Lógica Inteligente de Seleção de Câmeras
        camera_logic = CameraLogic(config, logger)
        total_duration = audio_segments[-1]["end"] if audio_segments else 60.0
        camera_cuts = camera_logic.generate_camera_cuts(audio_segments, total_duration)
        
        # Passo D: Renderização do Vídeo com Transições Easing Suaves
        renderer = VideoRenderer(config, logger)
        try:
            renderer.render_video(video_path, camera_cuts, face_data, output_path)
        except Exception as exc:
            failures += 1
            logger.error(f"Falha ao renderizar {filename}: {exc}")
            continue

        logger.info(f"Processamento concluído com SUCESSO para {filename}!")
        logger.info(f"Vídeo final disponível em: {output_path}")

    logger.info("=" * 60)
    if failures:
        logger.error(f"  {failures} vídeo(s) falharam na renderização. Veja os erros acima.")
    else:
        logger.info("  TODOS OS PODCASTS FORAM PROCESSADOS E EDITADOS COM SUCESSO!")
    logger.info("=" * 60)
    return 1 if failures else 0

if __name__ == "__main__":
    sys.exit(main())
