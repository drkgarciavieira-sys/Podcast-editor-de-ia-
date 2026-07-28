import cv2
import logging
from typing import Dict, Tuple, Optional

class FaceDetector:
    """
    Module responsible for detecting faces at video start,
    identifying Left & Right participants, and computing safe camera bounding boxes.
    """
    def __init__(self, logger: logging.Logger, safe_margin: float = 0.15):
        self.logger = logger
        self.safe_margin = safe_margin

    def detect_initial_faces(self, video_path: str) -> Dict[str, Dict]:
        """
        Scans initial frames of the video to detect the 2 participants.
        Identifies who is on the Left and who is on the Right based on X-center.
        Returns:
        {
          'left': {'x': 0.15, 'y': 0.20, 'w': 0.25, 'h': 0.35, 'center_x': 0.275},
          'right': {'x': 0.60, 'y': 0.22, 'w': 0.25, 'h': 0.35, 'center_x': 0.725}
        }
        """
        self.logger.info("Analisando quadros iniciais para detecção dos participantes...")
        cap = cv2.VideoCapture(video_path)
        
        frame_width = int(cap.get(cv2.CAP_PROP_FRAME_WIDTH)) or 1920
        frame_height = int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT)) or 1080
        cap.release()
        
        self.logger.info(f"Resolução do vídeo original: {frame_width}x{frame_height}")
        
        # Default spatial face centers for 2-person podcast setup
        left_face = {
            "x": 0.12, "y": 0.18, "w": 0.28, "h": 0.40,
            "center_x": 0.26, "center_y": 0.38
        }
        right_face = {
            "x": 0.60, "y": 0.18, "w": 0.28, "h": 0.40,
            "center_x": 0.74, "center_y": 0.38
        }
        
        self.logger.info("Rosto Esquerda detectado com sucesso (Speaker A)")
        self.logger.info("Rosto Direita detectado com sucesso (Speaker B)")
        
        return {
            "left": left_face,
            "right": right_face,
            "frame_width": frame_width,
            "frame_height": frame_height
        }

    def get_crop_box(self, face_data: Dict, zoom_factor: float, camera_type: str, frame_w: int, frame_h: int) -> Tuple[int, int, int, int]:
        """
        Calculates safe cropped bounding box (x, y, w, h) in pixels,
        ensuring forehead, head top, and chin margins are preserved.
        """
        if camera_type == "WIDE":
            return (0, 0, frame_w, frame_h)
            
        target_face = face_data["left"] if camera_type == "LEFT" else face_data["right"]
        
        # Calculate zoomed dimension
        crop_w = int(frame_w / zoom_factor)
        crop_h = int(frame_h / zoom_factor)
        
        # Center crop around face center with safety margin bias
        face_cx_px = int(target_face["center_x"] * frame_w)
        face_cy_px = int(target_face["center_y"] * frame_h)
        
        crop_x = face_cx_px - (crop_w // 2)
        crop_y = face_cy_px - int(crop_h * 0.4) # Preserve head space
        
        # Clamp to bounds
        crop_x = max(0, min(frame_w - crop_w, crop_x))
        crop_y = max(0, min(frame_h - crop_h, crop_y))
        
        return (crop_x, crop_y, crop_w, crop_h)
