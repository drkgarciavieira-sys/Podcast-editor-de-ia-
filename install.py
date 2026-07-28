import os
import sys
import subprocess

def run_command(cmd, description):
    print(f"[INSTALL] {description}...")
    try:
        res = subprocess.run(cmd, shell=True, check=True, capture_output=True, text=True)
        print(f"[OK] {description} concluído.")
        return True
    except subprocess.CalledProcessError as e:
        print(f"[ERRO] Falha em: {description}")
        print(e.stderr)
        return False

def main():
    print("=" * 60)
    print(" Instalação Automática - Editor Automático de Podcast com IA")
    print("=" * 60)
    
    # 1. Verificar Versão do Python
    py_ver = sys.version_info
    print(f"Versão do Python: {py_ver.major}.{py_ver.minor}.{py_ver.micro}")
    if py_ver.major < 3 or (py_ver.major == 3 and py_ver.minor < 9):
        print("[AVISO] Recomenda-se Python 3.9 ou superior.")

    # 2. Criar Pastas Principais
    folders = ["input", "output", "temp", "models"]
    for folder in folders:
        os.makedirs(folder, exist_ok=True)
        print(f"[OK] Pasta criada/verificada: {folder}/")

    # 3. Verificar FFmpeg
    try:
        res = subprocess.run(["ffmpeg", "-version"], stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        if res.returncode == 0:
            print("[OK] FFmpeg encontrado no sistema.")
        else:
            print("[AVISO] FFmpeg não encontrado no PATH. Por favor, instale o FFmpeg.")
    except Exception:
        print("[AVISO] FFmpeg não instalado ou não disponível no terminal.")

    # 4. Instalar Dependências Pip
    print("\nInstalando dependências do requirements.txt...")
    run_command("pip install -r requirements.txt", "Instalação de pacotes Python")

    print("\n" + "=" * 60)
    print(" Instalação concluída com sucesso!")
    print(" Coloque seus vídeos na pasta 'input/' e execute 'python main.py' ou 'run.sh'/'run.bat'.")
    print("=" * 60)

if __name__ == "__main__":
    main()
