# Ovoz egasi modeli uchun old qism: xom tovush -> kaldi fbank (80), o'rtachasi ayirilgan. python old.py CHIQISH.onnx
import torch, numpy as np, torch.nn as nn, torch.nn.functional as F, sys
def mel_bank(nm=80,nfft=512,sr=16000,lo=20.0,hi=8000.0):
    m=lambda f:1127.0*np.log(1+f/700.0); a,b=m(lo),m(hi); d=(b-a)/(nm+1); W=np.zeros((nm,nfft//2+1))
    fr=m(np.arange(nfft//2)*sr/nfft)
    for i in range(nm):
        l,c,r=a+i*d,a+(i+1)*d,a+(i+2)*d
        u=(fr-l)/(c-l); v=(r-fr)/(r-c); W[i,:nfft//2]=np.maximum(0,np.minimum(u,v))
    return W
class Old(nn.Module):
    def __init__(s):
        super().__init__()
        N=400; n=np.arange(N); w=(0.5-0.5*np.cos(2*np.pi*n/(N-1)))**0.85
        A=np.eye(N)-np.ones((N,N))/N                       # doimiy qismni olib tashlash
        P=np.eye(N)-0.97*np.eye(N,k=-1); P[0,0]=1-0.97      # preemphasis
        k=np.arange(257)[:,None]
        B=np.concatenate([np.cos(2*np.pi*k*n/512),np.sin(2*np.pi*k*n/512)])@np.diag(w)@P@A
        s.register_buffer('B',torch.tensor(B[:,None,:],dtype=torch.float32)); s.register_buffer('M',torch.tensor(mel_bank().T,dtype=torch.float32))
    def forward(s,x):
        y=F.conv1d(x[:,None,:]*32768.0,s.B,stride=160)
        f=torch.log(((y[:,:257]**2+y[:,257:]**2).transpose(1,2)@s.M).clamp_min(1.1920929e-07))
        return f-f.mean(1,keepdim=True)
if __name__=='__main__':
    torch.onnx.export(Old().eval(),(torch.randn(1,16000)*.1,),sys.argv[1],input_names=['x'],output_names=['f'],dynamic_axes={'x':{1:'n'},'f':{1:'t'}},opset_version=17,dynamo=False)
