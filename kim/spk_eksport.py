import torch, numpy as np, librosa, sys, onnxruntime as ort, time
import torch.nn as nn, torch.nn.functional as F
D=sys.argv[1]
ck=torch.load(D+'/rz/resemblyzer/pretrained.pt',map_location='cpu',weights_only=True)
st={k:v for k,v in ck['model_state'].items() if k.split('.')[0] in('lstm','linear')}
class M(nn.Module):
    def __init__(s):
        super().__init__()
        s.lstm=nn.LSTM(40,256,3,batch_first=True); s.linear=nn.Linear(256,256)
        n=np.arange(400); w=0.5-0.5*np.cos(2*np.pi*n/400); k=np.arange(201)[:,None]
        b=np.concatenate([np.cos(2*np.pi*k*n/400)*w, np.sin(2*np.pi*k*n/400)*w])[:,None,:]
        s.register_buffer('b',torch.tensor(b,dtype=torch.float32))
        s.register_buffer('mel',torch.tensor(librosa.filters.mel(sr=16000,n_fft=400,n_mels=40).T,dtype=torch.float32))
    def forward(s,x):                       # x: [1, N] -1..1
        x=F.pad(x[:,None,:],(200,200))
        y=F.conv1d(x,s.b,stride=160)
        p=(y[:,:201]**2+y[:,201:]**2).transpose(1,2)
        o,_=s.lstm(p@s.mel)
        e=torch.relu(s.linear(o[:,-1]))
        return e/(e.norm(dim=1,keepdim=True)+1e-9)
m=M().eval(); print(m.load_state_dict(st,strict=False))
x=torch.randn(1,25600)*0.05
torch.onnx.export(m,(x,),D+'/ovozim.onnx',input_names=['x'],output_names=['e'],dynamic_axes={'x':{1:'n'}},opset_version=17,dynamo=False)
s=ort.InferenceSession(D+'/ovozim.onnx')
for n in(8000,25600,40000):
    x=np.random.randn(1,n).astype('f')*0.05
    mel=librosa.feature.melspectrogram(y=x[0],sr=16000,n_fft=400,hop_length=160,n_mels=40).astype('f').T
    o,_=m.lstm(torch.tensor(mel)[None]); e=torch.relu(m.linear(o[:,-1])); e=(e/e.norm()).detach().numpy()
    t=time.time(); y=s.run(None,{'x':x})[0]; print(n,float((y*e).sum()),round((time.time()-t)*1000,1),'ms')
