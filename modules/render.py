"""Renderização real do vídeo editado usando FFmpeg.

O pipeline monta um único filtergraph do FFmpeg:

1. ``ffprobe`` lê duração, resolução e presença de áudio do vídeo original.
2. Os cortes de câmera são normalizados para cobrir o vídeo inteiro
   (buracos e o trecho depois do último corte viram plano aberto).
3. Cada segmento é recortado (crop) na câmera virtual correspondente e
   redimensionado para a resolução de saída. No início de cada segmento,
   o retângulo de crop desliza do enquadramento anterior para o novo com
   easing cúbico (ease-in-out), gerando o zoom/pan suave sem cortes secos:
   o ``scale`` com ``eval=frame`` anima o tamanho do quadro e o ``crop``
   anima a posição, ambos com expressões avaliadas quadro a quadro.
4. Os segmentos são concatenados e o áudio original é remontado,
   codificando em H.264 (yuv420p) + AAC com ``+faststart``.

Nenhum sucesso é anunciado sem o arquivo de saída existir de verdade:
se o FFmpeg falhar, uma exceção com o final do log é levantada.
"""

import json
import logging
import os
import shutil
import subprocess
import tempfile
import time
from typing import Dict, List, Tuple

# Retângulo de crop normalizado: (x, y, largura, altura), frações de 0 a 1
# das dimensões do quadro original.
Rect = Tuple[float, float, float, float]

WIDE_RECT: Rect = (0.0, 0.0, 1.0, 1.0)


def _clamp(value: float, low: float, high: float) -> float:
    return max(low, min(high, value))


def _fmt(value: float) -> str:
    """Formata um float para uso dentro de expressões do FFmpeg."""
    return f"{value:.6f}"


class VideoRenderer:
    """Renderiza o vídeo multicâmera final com FFmpeg.

    Configurações usadas (todas opcionais, com padrões sensatos):
    ``output_resolution`` ("1920x1080"), ``fps`` (30), ``zoom_close``
    (1.35), ``transition_duration`` (0.5s), ``video_crf`` (18) e
    ``video_preset`` ("medium").
    """

    def __init__(self, config: dict, logger: logging.Logger):
        self.config = config
        self.logger = logger
        self.resolution = config.get("output_resolution", "1920x1080")
        self.out_w, self.out_h = self._parse_resolution(self.resolution)
        self.fps = float(config.get("fps", 30))
        if self.fps <= 0:
            raise ValueError(f"fps inválido: {self.fps}")
        self.zoom_close = float(config.get("zoom_close", 1.35))
        if self.zoom_close < 1.0:
            raise ValueError(f"zoom_close deve ser >= 1.0, recebido: {self.zoom_close}")
        self.transition_duration = max(0.0, float(config.get("transition_duration", 0.5)))
        self.crf = int(config.get("video_crf", 18))
        self.preset = str(config.get("video_preset", "medium"))

    # ------------------------------------------------------------------
    # Configuração e sondagem do arquivo de entrada
    # ------------------------------------------------------------------
    @staticmethod
    def _parse_resolution(resolution: str) -> Tuple[int, int]:
        try:
            width_s, height_s = str(resolution).lower().split("x", 1)
            width, height = int(width_s), int(height_s)
        except (ValueError, AttributeError) as exc:
            raise ValueError(
                f"output_resolution inválida: {resolution!r} (esperado, por exemplo, '1920x1080')"
            ) from exc
        if width <= 0 or height <= 0:
            raise ValueError(f"output_resolution inválida: {resolution!r}")
        # H.264 com yuv420p exige dimensões pares.
        return width - (width % 2), height - (height % 2)

    @staticmethod
    def _require_tool(name: str) -> str:
        path = shutil.which(name)
        if not path:
            raise RuntimeError(
                f"{name} não encontrado no PATH. Instale o FFmpeg para renderizar."
            )
        return path

    def probe_input(self, input_video_path: str) -> dict:
        """Retorna {duration, width, height, has_audio} via ffprobe."""
        ffprobe = self._require_tool("ffprobe")
        cmd = [
            ffprobe, "-v", "error",
            "-show_entries", "stream=codec_type,width,height",
            "-show_entries", "format=duration",
            "-of", "json",
            input_video_path,
        ]
        result = subprocess.run(cmd, capture_output=True, text=True)
        if result.returncode != 0:
            raise RuntimeError(
                f"ffprobe falhou para {input_video_path!r}: {result.stderr.strip()}"
            )
        data = json.loads(result.stdout or "{}")
        streams = data.get("streams", [])
        video = next((s for s in streams if s.get("codec_type") == "video"), None)
        if video is None:
            raise RuntimeError(f"Nenhuma faixa de vídeo encontrada em {input_video_path!r}")
        duration = float(data.get("format", {}).get("duration") or 0.0)
        if duration <= 0:
            raise RuntimeError(f"Não foi possível determinar a duração de {input_video_path!r}")
        return {
            "duration": duration,
            "width": int(video["width"]),
            "height": int(video["height"]),
            "has_audio": any(s.get("codec_type") == "audio" for s in streams),
        }

    # ------------------------------------------------------------------
    # Normalização dos cortes e geometria das câmeras virtuais
    # ------------------------------------------------------------------
    @staticmethod
    def normalize_cuts(camera_cuts: List[Dict], total_duration: float) -> List[Dict]:
        """Ordena, limita ao vídeo e preenche buracos com plano aberto.

        Garante uma lista contínua cobrindo [0, total_duration], sem
        sobreposições, com segmentos vizinhos da mesma câmera fundidos.
        """
        cleaned = []
        for cut in camera_cuts or []:
            start = _clamp(float(cut.get("start", 0.0)), 0.0, total_duration)
            end = _clamp(float(cut.get("end", 0.0)), 0.0, total_duration)
            camera = str(cut.get("camera", "WIDE")).upper()
            if camera not in ("WIDE", "LEFT", "RIGHT"):
                camera = "WIDE"
            if end > start:
                cleaned.append({"start": start, "end": end, "camera": camera})
        cleaned.sort(key=lambda c: (c["start"], c["end"]))

        filled: List[Dict] = []
        cursor = 0.0
        for cut in cleaned:
            if cut["end"] <= cursor:
                continue  # totalmente sobreposto por um corte anterior
            start = max(cut["start"], cursor)
            if start > cursor:
                filled.append({"start": cursor, "end": start, "camera": "WIDE"})
            filled.append({"start": start, "end": cut["end"], "camera": cut["camera"]})
            cursor = cut["end"]
        if cursor < total_duration:
            filled.append({"start": cursor, "end": total_duration, "camera": "WIDE"})

        merged: List[Dict] = []
        for cut in filled:
            if merged and merged[-1]["camera"] == cut["camera"]:
                merged[-1]["end"] = cut["end"]
            else:
                merged.append(dict(cut))
        return merged

    def camera_rect(self, camera: str, face_data: Dict, src_w: int, src_h: int) -> Rect:
        """Retângulo de crop normalizado da câmera virtual pedida."""
        if camera == "WIDE":
            return WIDE_RECT

        face = (face_data or {}).get("left" if camera == "LEFT" else "right") or {}
        center_x = float(face.get("center_x", 0.26 if camera == "LEFT" else 0.74))
        center_y = float(face.get("center_y", 0.38))

        # Maior retângulo com a proporção da saída que cabe no quadro,
        # reduzido pelo fator de zoom do close.
        src_aspect = src_w / src_h
        out_aspect = self.out_w / self.out_h
        if out_aspect >= src_aspect:
            crop_w, crop_h = 1.0, src_aspect / out_aspect
        else:
            crop_w, crop_h = out_aspect / src_aspect, 1.0
        crop_w /= self.zoom_close
        crop_h /= self.zoom_close

        # Centraliza no rosto, com folga acima da cabeça (o rosto fica a
        # 40% da altura do crop, como no FaceDetector.get_crop_box).
        x = _clamp(center_x - crop_w / 2.0, 0.0, 1.0 - crop_w)
        y = _clamp(center_y - crop_h * 0.4, 0.0, 1.0 - crop_h)
        return (x, y, crop_w, crop_h)

    # ------------------------------------------------------------------
    # Construção do filtergraph
    # ------------------------------------------------------------------
    @staticmethod
    def _easing_expr(transition: float) -> str:
        """Expressão FFmpeg do easing cúbico em função de ``t`` (0 a 1)."""
        u = f"min(t/{_fmt(transition)},1)"
        return f"if(lt({u},0.5),4*pow({u},3),1-pow(-2*{u}+2,3)/2)"

    def _segment_filter(
        self,
        index: int,
        cut: Dict,
        from_rect: Rect,
        to_rect: Rect,
    ) -> str:
        start, end = cut["start"], cut["end"]
        duration = end - start
        transition = min(self.transition_duration, duration)
        animated = transition > 0 and from_rect != to_rect

        if animated:
            ease = self._easing_expr(transition)

            def lerp(a: float, b: float) -> str:
                return f"({_fmt(a)}+({_fmt(b - a)})*{ease})"

            rect_x = lerp(from_rect[0], to_rect[0])
            rect_y = lerp(from_rect[1], to_rect[1])
            rect_w = lerp(from_rect[2], to_rect[2])
            rect_h = lerp(from_rect[3], to_rect[3])
            scale_w = f"ceil({self.out_w}/{rect_w}/2)*2"
            scale_h = f"ceil({self.out_h}/{rect_h}/2)*2"
            crop_x = f"min(max(in_w*{rect_x},0),in_w-{self.out_w})"
            crop_y = f"min(max(in_h*{rect_y},0),in_h-{self.out_h})"
            scale = f"scale=w='{scale_w}':h='{scale_h}':eval=frame:flags=bicubic"
        else:
            scale_w = max(self.out_w, int(round(self.out_w / to_rect[2] / 2.0)) * 2)
            scale_h = max(self.out_h, int(round(self.out_h / to_rect[3] / 2.0)) * 2)
            crop_x = str(int(_clamp(round(to_rect[0] * scale_w), 0, scale_w - self.out_w)))
            crop_y = str(int(_clamp(round(to_rect[1] * scale_h), 0, scale_h - self.out_h)))
            scale = f"scale=w={scale_w}:h={scale_h}:flags=bicubic"

        return (
            f"[0:v]trim=start={_fmt(start)}:end={_fmt(end)},"
            f"setpts=PTS-STARTPTS,fps={_fmt(self.fps)},"
            f"{scale},crop={self.out_w}:{self.out_h}:x='{crop_x}':y='{crop_y}',"
            f"setsar=1,format=yuv420p,settb=AVTB[v{index}]"
        )

    def build_filtergraph(
        self,
        cuts: List[Dict],
        face_data: Dict,
        probe: dict,
    ) -> str:
        src_w, src_h = probe["width"], probe["height"]
        rects = [self.camera_rect(c["camera"], face_data, src_w, src_h) for c in cuts]

        parts = []
        for i, cut in enumerate(cuts):
            from_rect = rects[i - 1] if i > 0 else rects[i]
            parts.append(self._segment_filter(i, cut, from_rect, rects[i]))

        labels = "".join(f"[v{i}]" for i in range(len(cuts)))
        parts.append(f"{labels}concat=n={len(cuts)}:v=1:a=0[vout]")

        if probe["has_audio"]:
            parts.append(
                f"[0:a]atrim=start=0:end={_fmt(probe['duration'])},"
                "asetpts=PTS-STARTPTS,aresample=48000[aout]"
            )
        return ";\n".join(parts)

    # ------------------------------------------------------------------
    # Renderização
    # ------------------------------------------------------------------
    def render_video(
        self,
        input_video_path: str,
        camera_cuts: List[Dict],
        face_data: Dict,
        output_path: str,
    ) -> bool:
        """Renderiza ``output_path`` a partir dos cortes; True se gerado.

        Levanta RuntimeError (com o trecho final do log do FFmpeg) se a
        renderização falhar, em vez de anunciar um sucesso falso.
        """
        ffmpeg = self._require_tool("ffmpeg")
        if not os.path.isfile(input_video_path):
            raise FileNotFoundError(f"Vídeo de entrada não encontrado: {input_video_path}")

        probe = self.probe_input(input_video_path)
        cuts = self.normalize_cuts(camera_cuts, probe["duration"])
        filtergraph = self.build_filtergraph(cuts, face_data, probe)

        output_dir = os.path.dirname(os.path.abspath(output_path))
        os.makedirs(output_dir, exist_ok=True)

        self.logger.info(f"Iniciando renderização com FFmpeg -> {output_path}")
        self.logger.info(
            f"Entrada: {probe['width']}x{probe['height']}, {probe['duration']:.1f}s, "
            f"áudio={'sim' if probe['has_audio'] else 'não'} | "
            f"Saída: {self.out_w}x{self.out_h} a {self.fps:g}fps, H.264 CRF {self.crf} | "
            f"{len(cuts)} segmento(s) de câmera"
        )
        for idx, cut in enumerate(cuts, 1):
            self.logger.info(
                f"  Segmento {idx}/{len(cuts)}: "
                f"[{cut['start']:.1f}s - {cut['end']:.1f}s] -> {cut['camera']}"
            )

        # O filtergraph vai em arquivo para não brigar com o escape de
        # vírgulas e aspas das expressões na linha de comando.
        graph_file = None
        started = time.time()
        try:
            with tempfile.NamedTemporaryFile(
                "w", suffix=".ffgraph", delete=False, encoding="utf-8"
            ) as handle:
                handle.write(filtergraph)
                graph_file = handle.name

            cmd = [
                ffmpeg, "-hide_banner", "-y",
                "-i", input_video_path,
                "-filter_complex_script", graph_file,
                "-map", "[vout]",
            ]
            if probe["has_audio"]:
                cmd += ["-map", "[aout]", "-c:a", "aac", "-b:a", "192k"]
            cmd += [
                "-c:v", "libx264",
                "-preset", self.preset,
                "-crf", str(self.crf),
                "-r", _fmt(self.fps),
                "-movflags", "+faststart",
                "-progress", "pipe:1",
                "-nostats",
                output_path,
            ]

            self._run_ffmpeg(cmd, probe["duration"])
        finally:
            if graph_file and os.path.exists(graph_file):
                os.unlink(graph_file)

        if not os.path.isfile(output_path) or os.path.getsize(output_path) == 0:
            raise RuntimeError(f"FFmpeg terminou sem gerar o arquivo: {output_path}")

        elapsed = time.time() - started
        size_mb = os.path.getsize(output_path) / (1024 * 1024)
        self.logger.info(
            f"Vídeo renderizado em {elapsed:.1f}s ({size_mb:.1f} MB): "
            f"{os.path.abspath(output_path)}"
        )
        return True

    def _run_ffmpeg(self, cmd: List[str], total_duration: float) -> None:
        """Executa o FFmpeg reportando progresso; levanta erro se falhar."""
        # stderr vai para arquivo temporário: se fosse um pipe, um log
        # longo encheria o buffer e travaria o FFmpeg no meio da renderização.
        with tempfile.TemporaryFile(mode="w+", encoding="utf-8", errors="replace") as err_file:
            process = subprocess.Popen(
                cmd,
                stdout=subprocess.PIPE,
                stderr=err_file,
                text=True,
            )
            last_reported = -10
            assert process.stdout is not None
            for line in process.stdout:
                # Linhas do -progress: out_time_us=<microssegundos>
                if line.startswith("out_time_us=") and total_duration > 0:
                    try:
                        seconds = int(line.split("=", 1)[1]) / 1_000_000
                    except ValueError:
                        continue
                    percent = min(100, int(seconds / total_duration * 100))
                    if percent >= last_reported + 10:
                        last_reported = percent
                        self.logger.info(f"Renderizando... {percent}%")
            process.stdout.close()
            return_code = process.wait()
            err_file.seek(0)
            stderr = err_file.read()
        if return_code != 0:
            tail = "\n".join(stderr.strip().splitlines()[-15:])
            raise RuntimeError(
                f"FFmpeg falhou (código {return_code}). Últimas linhas do log:\n{tail}"
            )
