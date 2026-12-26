# OpenVoice V2 (MyShell, MIT) ovoz tusini almashtiruvchi: telefon uchun uchta ONNX faylga ajratiladi
#  tus_a: to'lqin (22050 Hz) -> yangi tusdagi ichki ko'rinish; tus_b: undan tovush; tus_c: ovoz egasining belgisi
import json, sys, torch, numpy as np, librosa, onnx, onnxruntime as ort, soundfile as sf
from onnx import numpy_helper, helper, TensorProto
from huggingface_hub import hf_hub_download
sys.path.insert(0, "OpenVoice")
from openvoice.models import SynthesizerTrn
R = "myshell-ai/OpenVoiceV2"
h = json.load(open(hf_hub_download(R, "converter/config.json"))); print(json.dumps(h))
m = SynthesizerTrn(len(h.get("symbols", [])), h["data"]["filter_length"] // 2 + 1, n_speakers=h["data"]["n_speakers"], **h["model"]).eval()
print(m.load_state_dict(torch.load(hf_hub_download(R, "converter/checkpoint.pth"), map_location="cpu", weights_only=False)["model"], strict=False))
for x in m.modules():
    try: torch.nn.utils.remove_weight_norm(x)
    except Exception: pass
print("zero_g", m.zero_g)
N, H = 1024, 256
class Spek(torch.nn.Module):
    def __init__(s):
        super().__init__(); w = torch.hann_window(N); k = torch.arange(N // 2 + 1)[:, None] * torch.arange(N)[None] * 2 * np.pi / N
        s.register_buffer("f", torch.cat([torch.cos(k) * w, -torch.sin(k) * w])[:, None].float())
    def forward(s, x):          # x: [1, n], chetlari oldindan 384 tadan to'ldirilgan
        y = torch.nn.functional.conv1d(x[:, None], s.f, stride=H); a, b = y[:, :N // 2 + 1], y[:, N // 2 + 1:]
        return torch.sqrt(a * a + b * b + 1e-6)
class A(torch.nn.Module):
    def __init__(s): super().__init__(); s.sp = Spek(); s.m = m
    def forward(s, x, eps, src, tgt):
        y = s.sp(x); k = torch.ones_like(y[:, :1]); q = s.m.enc_q; z0 = torch.zeros_like(src)
        e = q.enc(q.pre(y) * k, k, g=z0 if s.m.zero_g else src); mu, lg = torch.split(q.proj(e), q.out_channels, 1)
        return s.m.flow(s.m.flow(mu + eps * torch.exp(lg), k, g=src), k, g=tgt, reverse=True)
class B(torch.nn.Module):
    def __init__(s): super().__init__(); s.m = m
    def forward(s, z): return s.m.dec(z, g=torch.zeros(1, h["model"]["gin_channels"], 1) if s.m.zero_g else None)[:, 0]
class C(torch.nn.Module):
    def __init__(s): super().__init__(); s.sp = Spek(); s.m = m
    def forward(s, x): return s.m.ref_enc(s.sp(x).transpose(1, 2)).unsqueeze(-1)
a, b, c = A().eval(), B().eval(), C().eval()
x = torch.randn(1, H * 100 + N - H) * .1; g = torch.randn(1, h["model"]["gin_channels"], 1) * .1; e = torch.randn(1, 192, 100)
with torch.no_grad(): z = a(x, e * .3, g, g)
def exp(mod, arg, f, i, o, d): torch.onnx.export(mod, arg, f, input_names=i, output_names=o, dynamic_axes=d, opset_version=17, dynamo=False)
exp(a, (x, e, g, g), "tus_a.onnx", ["x", "eps", "src", "tgt"], ["z"], {"x": {1: "n"}, "eps": {2: "t"}, "z": {2: "t"}})
exp(b, (z,), "tus_b.onnx", ["z"], ["y"], {"z": {2: "t"}, "y": {1: "n"}})
exp(c, (x,), "tus_c.onnx", ["x"], ["g"], {"x": {1: "n"}})
def yarim(f, o):                # og'irliklar 16 bitda saqlanadi, hisob 32 bitda (telefon xotirasi va yuklash uchun)
    p = onnx.load(f); new = []; ni = []
    for t in p.graph.initializer:
        if t.data_type == TensorProto.FLOAT and np.prod(t.dims) > 256:
            v = numpy_helper.to_array(t); q = numpy_helper.from_array(v.astype(np.float16), t.name + "_h"); ni.append(q); new.append(helper.make_node("Cast", [q.name], [t.name], to=TensorProto.FLOAT))
        else: ni.append(t)
    del p.graph.initializer[:]; p.graph.initializer.extend(ni); old = list(p.graph.node); del p.graph.node[:]; p.graph.node.extend(new + old); onnx.checker.check_model(p); onnx.save(p, o)
S = {}
for k in "abc":
    yarim(f"tus_{k}.onnx", f"tus_{k}_16.onnx"); S[k] = ort.InferenceSession(f"tus_{k}_16.onnx", providers=["CPUExecutionProvider"])
za = S["a"].run(None, {"x": x.numpy(), "eps": e.numpy() * .3, "src": g.numpy(), "tgt": g.numpy()})[0]; yb = S["b"].run(None, {"z": z.numpy()})[0]
with torch.no_grad(): print("farq a", abs(za - z.numpy()).max(), "b", abs(yb - b(z).numpy()).max(), "c", abs(S["c"].run(None, {"x": x.numpy()})[0] - c(x).numpy()).max())
def belgi(*f):
    r = []
    for i in f:
        w, _ = librosa.load(i, sr=22050); w = np.pad(w, (384, 384), "reflect")[None]; r.append(S["c"].run(None, {"x": w.astype(np.float32)})[0][0, :, 0])
    r = np.mean(r, 0); return [round(float(v), 6) for v in r]
T = "natija/tayyor/"
json.dump({"jarvis": belgi(T + "d2_uz.wav", T + "d2_en.wav"), "ultron": belgi(T + "d3_uz.wav", T + "d3_en.wav"), "m1": belgi("tus/m1_iliq.wav", "tus/m1_jiddiy.wav")}, open("tus_belgi.json", "w"))
