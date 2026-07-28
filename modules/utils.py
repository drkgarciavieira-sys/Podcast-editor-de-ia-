import os
import json
import logging
import subprocess
import torch

def setup_logging(log_file: str = "podcast_editor.log") -> logging.Logger:
    logger = logging.getLogger("PodcastAutoEditor")
    logger.setLevel(logging.INFO)
    
    if logger.hasHandlers():
        logger.handlers.clear()
        
    formatter = logging.Formatter('[%(asctime)s] [%(levelname)s] %(message)s', '%Y-%m-%d %H:%M:%S')
    
    # Console handler
    ch = logging.StreamHandler()
    ch.setFormatter(formatter)
    logger.addHandler(ch)
    
    # File handler
    fh = logging.FileHandler(log_file, encoding='utf-8')
    fh.setFormatter(formatter)
    logger.addHandler(fh)
    
    return logger

def load_config(config_path: str = "config.json") -> dict:
    if not os.path.exists(config_path):
        default_config = {
            "zoom_close": 1.35,
            "transition_duration": 0.5,
            "minimum_camera_time": 2.0,
            "safe_margin": 0.15,
            "output_resolution": "1920x1080",
            "fps": 30,
            "device": "auto",
            "audio_sample_rate": 44100,
            "input_dir": "input",
            "output_dir": "output",
            "temp_dir": "temp"
        }
        with open(config_path, "w", encoding="utf-8") as f:
            json.dump(default_config, f, indent=2)
        return default_config
        
    with open(config_path, "r", encoding="utf-8") as f:
        return json.load(f)

def get_device() -> str:
    if torch.cuda.is_available():
        gpu_name = torch.cuda.get_device_name(0)
        return f"cuda ({gpu_name})"
    return "cpu"

def check_ffmpeg() -> bool:
    try:
        res = subprocess.run(["ffmpeg", "-version"], stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        return res.returncode == 0
    except Exception:
        return False

def ensure_directories(config: dict):
    for key in ["input_dir", "output_dir", "temp_dir"]:
        folder = config.get(key, key.replace("_dir", ""))
        os.makedirs(folder, exist_ok=True)
    os.makedirs("models", exist_ok=True)
