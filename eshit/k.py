import glob, numpy as np, librosa, torch
from transformers import pipeline
from resemblyzer import VoiceEncoder, preprocess_wav
asr = pipeline("automatic-speech-recognition", "islomov/rubaistt_v2_medium", device="cpu"); e = VoiceEncoder("cpu", verbose=False)
b = {k: e.embed_utterance(preprocess_wav("natija/tayyor/" + v)) for k, v in {"jarvis": "d2_uz.wav", "ultron": "d3_uz.wav", "m1": None}.items() if v}
for f in sorted(glob.glob("eshit/*.wav")):
    x, _ = librosa.load(f, sr=16000); v = e.embed_utterance(preprocess_wav(f))
    print("NATIJA", f, {k: round(float(v @ g), 3) for k, g in b.items()}, asr({"raw": x, "sampling_rate": 16000})["text"], flush=True)
