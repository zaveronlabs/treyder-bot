# Tayyor ovozlar: 1) OmniVoice "voice design" bilan yasalgan, aslida yo'q odam ovozlari; 2) egalari TTS uchun CC0 qilib topshirgan ovozlar
# (Unmute Voice Donation Project). Har biri o'zbekcha gapiradi, tushunarliligi o'zbekcha tanib olish modeli bilan o'lchanadi.
import sys, os, glob, json, re, numpy as np, soundfile as sf, torch
torch.set_num_threads(4)
from omnivoice import OmniVoice, OmniVoiceGenerationConfig
from transformers import pipeline
UZ = "Xayrli kech, boss. Bugungi sakkizta vazifadan oltitasi bajarildi. Hamma tizim barqaror ishlayapti. Faqat bitta dars qoldi. Hozir ochaymi?"
EN = "Good evening, sir. All systems are running normally. I have prepared a short summary for you. There is one small problem, but I have already found a solution."
YASA = {"d1": "male, middle-aged, low pitch, british accent", "d2": "male, middle-aged, moderate pitch, british accent", "d3": "male, elderly, low pitch, british accent", "d4": "male, young adult, low pitch, british accent", "d5": "male, middle-aged, very low pitch, british accent"}
kim = sys.argv[1]; os.makedirs("chiq", exist_ok=True)
m = OmniVoice.from_pretrained("k2-fsa/OmniVoice", device_map="cpu", dtype=torch.float32, load_asr=kim[0] == "x")
g = OmniVoiceGenerationConfig(num_step=24, guidance_scale=2.0)
def f0(x):
    r = []
    for i in range(0, len(x) - 1200, 480):
        w = x[i:i+1200] - x[i:i+1200].mean()
        if np.sqrt((w ** 2).mean()) < .02: continue
        a = np.correlate(w, w, "full")[1199:]; a /= a[0]; l = 70 + a[70:300].argmax()
        if a[l] > .5: r.append(24000 / l)
    return np.percentile(r, [10, 50, 90]).round().tolist() if r else [0, 0, 0]
if kim[0] == "d":
    torch.manual_seed(7); a = m.generate(text=EN, language="en", instruct=YASA[kim], generation_config=g)[0]; ref = f"chiq/{kim}_en.wav"; sf.write(ref, a, 24000); rt = EN; print(kim, YASA[kim], "en", f0(a), round(len(a) / 24000, 1), flush=True)
else:
    # topshirilgan ovozlar ichidan jonli ohangli, past erkak ovozi
    from huggingface_hub import snapshot_download
    p = snapshot_download("kyutai/tts-voices", allow_patterns=["voice-donations/*_enhanced.wav"]); l = []
    for f in sorted(glob.glob(p + "/voice-donations/*_enhanced.wav")):
        x, s = sf.read(f, dtype="float32"); x = x if x.ndim == 1 else x.mean(1)
        import librosa; y = librosa.resample(x, orig_sr=s, target_sr=24000); q = f0(y / (abs(y).max() + 1e-6) * .8)
        if 85 < q[1] < 125: l.append((q[2] / q[0], f, q))
    l.sort(reverse=True); print(len(l), [(os.path.basename(b), c) for _, b, c in l[:8]], flush=True); ref = l[int(kim[1]) - 1][1]; rt = None; print(kim, ref)
pr = m.create_voice_clone_prompt(ref_audio=ref, ref_text=rt)
asr = pipeline("automatic-speech-recognition", "islomov/rubaistt_v2_medium", device="cpu")
soz = lambda t: re.sub(r"[^a-z ]", "", re.sub("[ʻʼ‘’`']", "", t.lower())).split()
def xato(a, b):
    d = list(range(len(b) + 1))
    for i, x in enumerate(a):
        n = [i + 1]
        for j, y in enumerate(b): n.append(min(d[j + 1] + 1, n[j] + 1, d[j] + (x != y)))
        d = n
    return d[-1] / len(a)
yx = None
for u in range(3):
    torch.manual_seed(100 + u); a = m.generate(text=UZ, language="uz", voice_clone_prompt=pr, generation_config=g)[0]
    import librosa
    t = asr({"raw": librosa.resample(a, orig_sr=24000, target_sr=16000), "sampling_rate": 16000})["text"]; e = xato("".join(soz(UZ)), "".join(soz(t))); q = f0(a); print(kim, u, "harf xatosi", round(e, 3), "f0", q, "sek", round(len(a) / 24000, 1), "|", t, flush=True)
    if yx is None or (round(e, 2), -q[2] / max(1, q[0])) < yx[0]: yx = ((round(e, 2), -q[2] / max(1, q[0])), a)
sf.write(f"chiq/{kim}_uz.wav", yx[1], 24000)
# 3-urinish: Python 3.12
