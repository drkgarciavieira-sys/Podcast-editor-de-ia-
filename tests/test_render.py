"""Testes da renderização real com FFmpeg (modules/render.py).

Os testes de integração geram um vídeo sintético com o próprio FFmpeg
(testsrc2 + tom senoidal), renderizam com cortes de câmera e conferem o
arquivo de saída com ffprobe. Sem FFmpeg instalado, eles são pulados.

Rode com:  python -m unittest discover -s tests -v
"""

import json
import logging
import os
import shutil
import subprocess
import tempfile
import unittest

from modules.render import VideoRenderer

HAS_FFMPEG = bool(shutil.which("ffmpeg") and shutil.which("ffprobe"))

FACE_DATA = {
    "left": {"center_x": 0.26, "center_y": 0.38},
    "right": {"center_x": 0.74, "center_y": 0.38},
}

CONFIG = {
    "output_resolution": "640x360",
    "fps": 30,
    "zoom_close": 1.35,
    "transition_duration": 0.5,
    "video_preset": "ultrafast",
}


def make_renderer(**overrides):
    config = dict(CONFIG, **overrides)
    logger = logging.getLogger("test-render")
    logger.addHandler(logging.NullHandler())
    return VideoRenderer(config, logger)


def probe(path):
    out = subprocess.run(
        [
            "ffprobe", "-v", "error",
            "-show_entries", "stream=codec_type,codec_name,width,height",
            "-show_entries", "format=duration",
            "-of", "json", path,
        ],
        capture_output=True, text=True, check=True,
    )
    return json.loads(out.stdout)


class NormalizeCutsTest(unittest.TestCase):
    def test_fills_gaps_and_tail_with_wide(self):
        cuts = [
            {"start": 2.0, "end": 4.0, "camera": "LEFT"},
            {"start": 6.0, "end": 8.0, "camera": "RIGHT"},
        ]
        result = VideoRenderer.normalize_cuts(cuts, 10.0)
        self.assertEqual(
            [(c["start"], c["end"], c["camera"]) for c in result],
            [
                (0.0, 2.0, "WIDE"),
                (2.0, 4.0, "LEFT"),
                (4.0, 6.0, "WIDE"),
                (6.0, 8.0, "RIGHT"),
                (8.0, 10.0, "WIDE"),
            ],
        )

    def test_clamps_merges_and_drops_overlaps(self):
        cuts = [
            {"start": -5.0, "end": 3.0, "camera": "LEFT"},
            {"start": 2.0, "end": 4.0, "camera": "RIGHT"},   # sobreposto
            {"start": 4.0, "end": 99.0, "camera": "LEFT"},
            {"start": 5.0, "end": 6.0, "camera": "LEFT"},    # dentro do anterior
        ]
        result = VideoRenderer.normalize_cuts(cuts, 10.0)
        self.assertEqual(result[0], {"start": 0.0, "end": 3.0, "camera": "LEFT"})
        self.assertEqual(result[-1]["end"], 10.0)
        # Cobertura contínua, sem buracos nem sobreposições.
        for prev, nxt in zip(result, result[1:]):
            self.assertEqual(prev["end"], nxt["start"])

    def test_empty_cuts_become_single_wide(self):
        self.assertEqual(
            VideoRenderer.normalize_cuts([], 12.0),
            [{"start": 0.0, "end": 12.0, "camera": "WIDE"}],
        )

    def test_unknown_camera_becomes_wide(self):
        result = VideoRenderer.normalize_cuts(
            [{"start": 0.0, "end": 5.0, "camera": "CLOSEUP"}], 5.0
        )
        self.assertEqual(result[0]["camera"], "WIDE")


class CameraRectTest(unittest.TestCase):
    def test_close_rect_is_zoomed_and_centered_on_face(self):
        renderer = make_renderer(zoom_close=2.0)
        x, y, w, h = renderer.camera_rect("LEFT", FACE_DATA, 1920, 1080)
        self.assertAlmostEqual(w, 0.5, places=6)
        self.assertAlmostEqual(h, 0.5, places=6)
        self.assertAlmostEqual(x + w / 2, 0.26, places=6)
        self.assertGreaterEqual(y, 0.0)
        self.assertLessEqual(y + h, 1.0)

    def test_weak_zoom_clamps_to_frame_edge(self):
        # Com zoom 1.35 o crop tem 74% da largura: não cabe centralizado
        # num rosto a 26% da borda, então ele encosta na lateral esquerda.
        renderer = make_renderer(zoom_close=1.35)
        x, _, w, _ = renderer.camera_rect("LEFT", FACE_DATA, 1920, 1080)
        self.assertAlmostEqual(w, 1 / 1.35, places=6)
        self.assertEqual(x, 0.0)

    def test_rect_stays_inside_frame_for_edge_faces(self):
        renderer = make_renderer(zoom_close=2.0)
        face_data = {"left": {"center_x": 0.02, "center_y": 0.05},
                     "right": {"center_x": 0.98, "center_y": 0.95}}
        for camera in ("LEFT", "RIGHT"):
            x, y, w, h = renderer.camera_rect(camera, face_data, 1920, 1080)
            self.assertGreaterEqual(x, 0.0)
            self.assertGreaterEqual(y, 0.0)
            self.assertLessEqual(x + w, 1.0)
            self.assertLessEqual(y + h, 1.0)

    def test_invalid_config_is_rejected(self):
        with self.assertRaises(ValueError):
            make_renderer(zoom_close=0.5)
        with self.assertRaises(ValueError):
            make_renderer(output_resolution="grande")


@unittest.skipUnless(HAS_FFMPEG, "FFmpeg/ffprobe não instalados")
class RenderIntegrationTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tmp = tempfile.mkdtemp(prefix="podcast-render-test-")
        cls.input_with_audio = os.path.join(cls.tmp, "input_audio.mp4")
        cls.input_silent = os.path.join(cls.tmp, "input_silent.mp4")
        subprocess.run(
            [
                "ffmpeg", "-y", "-v", "error",
                "-f", "lavfi", "-i", "testsrc2=size=640x360:rate=30:duration=6",
                "-f", "lavfi", "-i", "sine=frequency=440:duration=6",
                "-c:v", "libx264", "-preset", "ultrafast",
                "-c:a", "aac", "-shortest", cls.input_with_audio,
            ],
            check=True,
        )
        subprocess.run(
            [
                "ffmpeg", "-y", "-v", "error",
                "-f", "lavfi", "-i", "testsrc2=size=640x360:rate=30:duration=4",
                "-c:v", "libx264", "-preset", "ultrafast", cls.input_silent,
            ],
            check=True,
        )

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.tmp, ignore_errors=True)

    def test_renders_multicam_video_with_audio(self):
        output = os.path.join(self.tmp, "edited.mp4")
        cuts = [
            {"start": 0.0, "end": 2.0, "camera": "WIDE"},
            {"start": 2.0, "end": 4.0, "camera": "LEFT"},
            {"start": 4.0, "end": 6.0, "camera": "RIGHT"},
        ]
        self.assertTrue(
            make_renderer().render_video(self.input_with_audio, cuts, FACE_DATA, output)
        )
        info = probe(output)
        video = next(s for s in info["streams"] if s["codec_type"] == "video")
        audio = next(s for s in info["streams"] if s["codec_type"] == "audio")
        self.assertEqual((video["width"], video["height"]), (640, 360))
        self.assertEqual(video["codec_name"], "h264")
        self.assertEqual(audio["codec_name"], "aac")
        self.assertAlmostEqual(float(info["format"]["duration"]), 6.0, delta=0.2)

    def test_renders_silent_video_and_fills_tail(self):
        # Cortes cobrem só metade do vídeo: o resto vira plano aberto,
        # e a duração final continua sendo a do vídeo inteiro.
        output = os.path.join(self.tmp, "edited_silent.mp4")
        cuts = [{"start": 0.0, "end": 2.0, "camera": "LEFT"}]
        self.assertTrue(
            make_renderer().render_video(self.input_silent, cuts, FACE_DATA, output)
        )
        info = probe(output)
        self.assertFalse(any(s["codec_type"] == "audio" for s in info["streams"]))
        self.assertAlmostEqual(float(info["format"]["duration"]), 4.0, delta=0.2)

    def test_missing_input_raises_instead_of_fake_success(self):
        with self.assertRaises(FileNotFoundError):
            make_renderer().render_video(
                os.path.join(self.tmp, "nao_existe.mp4"), [], FACE_DATA,
                os.path.join(self.tmp, "out.mp4"),
            )


if __name__ == "__main__":
    unittest.main()
