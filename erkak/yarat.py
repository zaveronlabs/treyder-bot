# Gapiring Edge v2 ning erkak ovozi (m1) bilan namunalar: qaysi ohang sokin va sovuqqon chiqadi
# tokenizers 0.21: yangisida encode yo'q
import hashlib, glob, os, numpy as np, soundfile as sf
from gapiring import Gapiring
G = "Xayrli kech, boss. Bugungi sakkizta vazifadan oltitasi bajarildi. Hamma narsa joyida, faqat bitta dars qoldi. Hozir boshlaymizmi?"
os.makedirs("natija/erkak", exist_ok=True)
t = Gapiring("edge")
def f0(x):
    r = []
    for i in range(0, len(x) - 1200, 480):
        w = x[i:i+1200] - x[i:i+1200].mean()
        if np.sqrt((w ** 2).mean()) < .02: continue
        a = np.correlate(w, w, "full")[1199:]; a /= a[0]; l = 80 + a[80:320].argmax()
        if a[l] > .5: r.append(24000 / l)
    return np.percentile(r, [10, 50, 90])
for r, m in [("assistant_formal", "neutral"), ("assistant_formal", "warm"), ("assistant_formal", "empathetic"), ("assistant", "warm"), ("assistant", "cheerful"), ("operator", "warm"), ("narrator", "tale"), ("narrator", "article")]:
    best = None
    for u in range(4):
        try: a = np.concatenate([np.asarray(c, dtype="float32").ravel() for c in t.stream(G, voice="m1", role=r, manner=m)])
        except Exception as e: print(r, m, "XATO", repr(e)); break
        q = f0(a); k = q[2] / q[0]; print(r, m, u, q.round(), "keng", round(k, 2), "sek", round(len(a) / 24000, 1))
        if best is None or k > best[0]: best = (k, a)
    if best: sf.write(f"natija/erkak/{r}_{m}.wav", best[1], 24000, subtype="PCM_16")
