import io
import os
import shutil
import subprocess
import tempfile
import zipfile
from pathlib import Path
from flask import Flask, request, send_file, jsonify

app = Flask(__name__)

@app.get("/health")
def health():
    return jsonify({"status": "ok", "engine": "demucs"})

@app.post("/separate")
def separate():
    audio_bytes = request.get_data()
    if not audio_bytes:
        return jsonify({"error": "Envie os bytes do arquivo de audio no corpo da requisicao."}), 400

    workdir = Path(tempfile.mkdtemp(prefix="tmteclas_demucs_"))
    try:
        input_path = workdir / "input_audio.mp3"
        input_path.write_bytes(audio_bytes)
        out_dir = workdir / "out"
        out_dir.mkdir(parents=True, exist_ok=True)

        # Roda o Demucs (htdemucs -> vocals, drums, bass, other)
        cmd = [
            "demucs",
            "--two-stems" if request.args.get("two") == "1" else "-n",
            "vocals" if request.args.get("two") == "1" else "htdemucs",
            "-o", str(out_dir),
            str(input_path)
        ]
        subprocess.run(cmd, check=True)

        # Localiza os arquivos .wav gerados
        stem_files = list(out_dir.rglob("*.wav"))
        if not stem_files:
            return jsonify({"error": "Nenhum stem .wav foi gerado pelo Demucs."}), 500

        zip_buffer = io.BytesIO()
        with zipfile.ZipFile(zip_buffer, "w", zipfile.ZIP_DEFLATED) as zf:
            for sf in stem_files:
                # Padroniza nomes: vocals.wav, drums.wav, bass.wav, other.wav
                zf.write(sf, arcname=sf.name.lower())

        zip_buffer.seek(0)
        return send_file(
            zip_buffer,
            mimetype="application/zip",
            as_attachment=True,
            download_name="stems.zip"
        )
    except Exception as e:
        return jsonify({"error": str(e)}), 500
    finally:
        shutil.rmtree(workdir, ignore_errors=True)

if __name__ == "__main__":
    port = int(os.environ.get("PORT", "8080"))
    app.run(host="0.0.0.0", port=port)
