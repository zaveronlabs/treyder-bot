# Gapiring Edge v2 ning erkak ovozi (m1) bilan namunalar: qaysi ohang sokin va sovuqqon chiqadi
# tokenizers 0.21: yangisida encode yo'q
import hashlib, glob, os, numpy as np, soundfile as sf
from gapiring import Gapiring
G = "Xush kelibsan, boss. Barcha tizimlar tayyor. Soat sakkizda darsing bor. Buyruq ber, qolganini o'zim bajaraman."
os.makedirs("natija/erkak", exist_ok=True)
t = Gapiring("edge")
for nom, kw in {
    "rasmiy_jiddiy": dict(role="assistant_formal", manner="serious"), "rasmiy_sokin": dict(role="assistant_formal", manner="calm"),
    "rasmiy_sekin": dict(role="assistant_formal", manner="calm", pace="slow"), "operator_jiddiy": dict(role="operator", manner="serious"),
    "yordamchi_jiddiy": dict(role="assistant", manner="serious"), "kitob": dict(role="narrator", manner="book"), "charchagan": dict(role="emotional", manner="tired")}.items():
    try:
        a = np.concatenate([np.asarray(c, dtype="float32").ravel() for c in t.stream(G, voice="m1", **kw)])
        sf.write(f"natija/erkak/{nom}.wav", a, 24000, subtype="PCM_16"); print(nom, len(a) / 24000)
    except Exception as e: print(nom, "XATO", repr(e))
