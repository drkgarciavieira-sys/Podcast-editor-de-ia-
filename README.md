# PodcastAutoEditor - Editor Automático de Podcast com IA 🎙️🎬

Sistema profissional e totalmente automatizado para transformar gravações de podcast com apenas uma câmera fixa (com 2 participantes) em uma edição multicâmera dinâmica, inteligente e com movimentos de câmera ultra suaves.

---

## 🌟 Funcionalidades Principais

- **Câmeras Virtuais Automáticas**:
  - **Câmera 1 (Plano Aberto)**: Mostra ambos os participantes.
  - **Câmera 2 (Close Esquerda)**: Enquadra a pessoa sentada à esquerda.
  - **Câmera 3 (Close Direita)**: Enquadra a pessoa sentada à direita.
- **Transições e Zooms Animados Suaves**:
  - Curvas de interpolação *Ease-In / Ease-Out* (Cubic Easing) sem cortes secos ou movimentos bruscos.
- **Detecção de Voz e Diarização Automática**:
  - Utiliza **WhisperX** e **Pyannote** para identificar o locutor ativo (*Speaker A* vs *Speaker B*).
- **Detecção Facial e Enquadramento Inteligente**:
  - Detecta e acompanha rostos no início do vídeo via OpenCV / MediaPipe.
  - Mantém margem de segurança ajustável (`safe_margin`) garantindo que nenhuma cabeça, testa ou queixo seja cortado.
- **Regras Inteligentes Anticâmera Maluca**:
  - Tempo mínimo de retenção de câmera (padrão: 2.0 segundos).
  - Ignora frases muito curtas ou interrupções rápidas.
  - Retorna ao plano aberto em sobreposições de vozes, risadas simultâneas ou incertezas de voz.
- **Execução em Lote com Aceleração de Hardware**:
  - Suporte automático para GPU NVIDIA (CUDA / NVENC) com *fallback* transparente para CPU.

---

## 📂 Estrutura do Projeto

```
PodcastAutoEditor/
├── input/                   # Coloque seus vídeos brutos aqui (.mp4, .mov, .mkv)
├── output/                  # Os vídeos editados automaticamente serão salvos aqui
├── temp/                    # Arquivos temporários de processamento e áudio
├── models/                  # Modelos de IA (WhisperX / Pyannote / MediaPipe)
├── modules/
│   ├── __init__.py
│   ├── speaker_detection.py # Diarização de áudio e inteligência de locutores
│   ├── face_detection.py    # Detecção e enquadramento de rostos (Esquerda/Direita)
│   ├── camera_logic.py      # Motor de decisão e regras de troca de câmera
│   ├── zoom_engine.py       # Suavização de zoom e interpolação Ease-In/Out
│   ├── render.py            # Renderização de vídeo em 1080p 30fps H264
│   └── utils.py             # Utilitários, logs e validação de GPU/FFmpeg
├── config.json              # Arquivo de configuração de parâmetros
├── main.py                  # Ponto de entrada principal
├── install.py               # Script de instalação e verificação
├── requirements.txt         # Dependências Python
├── run.sh / run.bat         # Atalhos de execução
├── install.sh / install.bat # Atalhos de instalação
└── README.md                # Documentação completa
```

---

## ⚙️ Configuração (`config.json`)

Você pode personalizar os parâmetros facilmente sem alterar o código:

```json
{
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
```

---

## 🚀 Instalação e Execução

### 1. Instalação Automática
No Linux/macOS:
```bash
./install.sh
```
No Windows:
```cmd
install.bat
```

### 2. Execução
1. Coloque os seus vídeos de podcast gravados na pasta `input/`.
2. Execute o comando:
```bash
python main.py
```
ou simplesmente:
```bash
./run.sh    # no Linux/macOS
run.bat     # no Windows
```
3. O vídeo editado será gerado automaticamente na pasta `output/` com o prefixo `edited_`.

---

## 🛠️ Solução de Problemas (Troubleshooting)

- **FFmpeg não encontrado**: Certifique-se de que o FFmpeg está instalado e adicionado às Variáveis de Ambiente do seu sistema operacional.
- **Erro de Memória GPU**: Defina `"device": "cpu"` no `config.json` caso não possua uma GPU NVIDIA dedicada com memória suficiente.
