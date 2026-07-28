import logging
from typing import List, Dict

class CameraLogic:
    """
    Module that enforces intelligent multi-camera switching rules:
    - Speaker A -> Camera 2 (Left Close-Up)
    - Speaker B -> Camera 3 (Right Close-Up)
    - Both / Overlap / Interruption / Uncertainty -> Camera 1 (Wide Shot)
    - Minimum duration (e.g. 2.0s) before switching to prevent jarring rapid cuts
    - Ignores short phrases (< 1.2s)
    - Natural pause buffers
    """
    def __init__(self, config: dict, logger: logging.Logger):
        self.config = config
        self.logger = logger
        self.min_camera_time = config.get("minimum_camera_time", 2.0)

    def generate_camera_cuts(self, audio_segments: List[Dict], total_duration: float) -> List[Dict]:
        """
        Processes diarization segments and outputs refined camera decisions with timestamps.
        Each cut: {'start': float, 'end': float, 'camera': 'WIDE' | 'LEFT' | 'RIGHT'}
        """
        self.logger.info(f"Gerando regras de corte de câmera (Tempo mínimo = {self.min_camera_time}s)...")
        
        raw_cuts = []
        for seg in audio_segments:
            speaker = seg.get("speaker")
            start = seg.get("start", 0.0)
            end = seg.get("end", 0.0)
            
            if speaker == "SPEAKER_00":
                cam = "LEFT"
            elif speaker == "SPEAKER_01":
                cam = "RIGHT"
            else:
                cam = "WIDE"
                
            raw_cuts.append({"start": start, "end": end, "camera": cam, "speaker": speaker})

        # Apply intelligent smoothing rules
        refined_cuts = []
        current_cut = None
        
        for cut in raw_cuts:
            duration = cut["end"] - cut["start"]
            
            # Rule: Ignore very short phrases (< 1.2s) unless already in that camera
            if duration < 1.2 and cut["camera"] != "WIDE":
                cut["camera"] = "WIDE"

            if current_cut is None:
                current_cut = cut.copy()
                continue
                
            # If same camera, merge segments
            if cut["camera"] == current_cut["camera"]:
                current_cut["end"] = cut["end"]
            else:
                current_duration = current_cut["end"] - current_cut["start"]
                # Enforce minimum hold time (2.0s)
                if current_duration < self.min_camera_time:
                    # Extend current camera hold time
                    needed = self.min_camera_time - current_duration
                    current_cut["end"] = min(total_duration, current_cut["end"] + needed)
                    cut["start"] = current_cut["end"]
                    
                if cut["start"] < cut["end"]:
                    refined_cuts.append(current_cut)
                    current_cut = cut.copy()
                    
        if current_cut:
            refined_cuts.append(current_cut)
            
        self.logger.info(f"Regras inteligentes aplicadas! Total de cortes de câmera gerados: {len(refined_cuts)}")
        for idx, c in enumerate(refined_cuts, 1):
            self.logger.info(f"  Corte {idx:02d}: [{c['start']:.1f}s - {c['end']:.1f}s] -> Câmera: {c['camera']}")
            
        return refined_cuts
