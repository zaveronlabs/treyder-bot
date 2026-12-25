import glob, os, subprocess, random, time, json, sys
import numpy as np, onnxruntime as ort
from concurrent.futures import ProcessPoolExecutor
import multiprocessing as mp; mp.set_start_method('fork')
T0=time.time(); L=lambda *a: print(f'[{time.time()-T0:.0f}s]',*a,flush=True)
SR=16000; W=16
def ses(p):
    o=ort.SessionOptions(); o.intra_op_num_threads=1; o.inter_op_num_threads=1
    return ort.InferenceSession(p,o,providers=['CPUExecutionProvider'])
_m=None
def bel(x):                      # x: float, int16 masshtabida -> (n,96), 80 ms qadam
    global _m
    if _m is None: _m=(ses('mel.onnx'),ses('emb.onnx'))
    s=_m[0].run(None,{_m[0].get_inputs()[0].name:x[None].astype(np.float32)})[0].reshape(-1,32)/10+2
    n=(len(s)-76)//8+1
    w=np.stack([s[i*8:i*8+76] for i in range(n)])[...,None].astype(np.float32)
    return _m[1].run(None,{_m[1].get_inputs()[0].name:w})[0].reshape(n,96)
def oqi(p):
    r=subprocess.run(['ffmpeg','-v','error','-i',p,'-ac','1','-ar','16000','-f','s16le','-'],capture_output=True).stdout
    return np.frombuffer(r,np.int16).astype(np.float32)
def kes(x):
    if len(x)<1600: return x
    e=np.array([np.sqrt((x[i:i+160]**2).mean()) for i in range(0,len(x)-160,160)]); k=np.where(e>e.max()*.04)[0]
    return x[max(0,k[0]*160-320):min(len(x),k[-1]*160+480)]
def shov(g,n,rang):               # rangli shovqin
    f=np.fft.rfft(g.normal(size=n)); k=np.arange(len(f))+1.; f=f/k**(rang/2); y=np.fft.irfft(f,n); return y/(y.std()+1e-9)
def xona(g,x):                    # yengil aks-sado + telefon mikrofoni ohangi
    if g.random()<.6:
        n=int(SR*g.uniform(.05,.35)); h=g.normal(size=n)*np.exp(-np.arange(n)/(n/5)); h[0]=0; h*=g.uniform(.1,.6)/np.sqrt((h**2).sum()); h[0]=1
        x=np.convolve(x,h)[:len(x)+1600]
    if g.random()<.5:
        F=np.fft.rfft(x); f=np.fft.rfftfreq(len(x),1/SR); F*=10**(np.interp(f,[0,200,1000,3000,8000],g.uniform(-9,6,5))/20); x=np.fft.irfft(F,len(x))
    return x
def ishla(a):
    seed,mus,n,fonlar=a; g=np.random.default_rng(seed); X=[];Y=[];
    for _ in range(n):
        p=mus[g.integers(len(mus))]; x=KL[p].copy(); x=xona(g,x); D=int(3.4*SR); y=np.zeros(D)
        poz='/p_' in p
        sil=g.integers(0,4000) if poz else g.integers(0,12000)
        x=x[-(D-sil):]; y[D-sil-len(x):D-sil]=x
        if g.random()<.35 and D-sil-len(x)>9000:      # oldida boshqa gap
            q=KL[NEG[g.integers(len(NEG))]]; k=D-sil-len(x)-int(g.integers(1500,6000)); q=q[-k:]; y[k-len(q):k]+=q*g.uniform(.3,1)
        if poz and sil>1500 and g.random()<.5:         # ketidan gap davom etadi
            q=KL[NEG[g.integers(len(NEG))]][:sil-800]; y[D-sil+800:D-sil+800+len(q)]+=q
        r=np.sqrt((x**2).mean())+1e-9; y=y/r
        y+=shov(g,D,g.choice([0,1,2]))*10**(-g.uniform(3,40)/20)
        if g.random()<.4:
            q=KL[fonlar[g.integers(len(fonlar))]]; q=np.resize(q,D); y+=q/(q.std()+1e-9)*10**(-g.uniform(6,22)/20)
        y=np.clip(y*g.choice([200,500,1200,2500,5000])*g.uniform(.7,1.3),-32768,32767)
        X.append(bel(y)[-W:]); Y.append(poz)
    return np.array(X,np.float32),np.array(Y)
def oqim(a):                      # sinov: 5 soniyalik oqim, eng katta ehtimol uchun belgilar
    p,sh,seed=a; g=np.random.default_rng(seed); x=KL[p]; y=np.concatenate([np.zeros(int(2.4*SR)),x,np.zeros(SR)]); y/=np.sqrt((x**2).mean())+1e-9
    y+=shov(g,len(y),1)*10**(-sh/20); return p,bel(np.clip(y*1500,-32768,32767))
if __name__=='__main__':
    fs=sorted(glob.glob('kl/**/*.mp3',recursive=True))
    fs=[f.replace('\\','/') for f in fs]
    with ProcessPoolExecutor(4) as ex: KL={p:kes(x) for p,x in zip(fs,ex.map(oqi,fs,chunksize=32)) if len(x)>1600}
    an=oqi('uzun.mp3')
    POS=[p for p in KL if '/p_' in p and len(KL[p])<2.2*SR]; NEG=[p for p in KL if '/n_' in p]
    for i in range(120): KL[f'fon_{i}']=an[i*8*SR:(i+1)*8*SR]
    ax=np.random.default_rng(11); AK=[]
    for i in range(500):                          # ingliz gapidan tasodifiy bo'laklar ham 'manfiy' (sinovdagi qismdan tashqari)
        k=int(ax.integers(0,990*SR)); KL[f'kl/a/n_a{i}_Andrew.mp3']=an[k:k+int(ax.integers(SR,4*SR))]; AK.append(f'kl/a/n_a{i}_Andrew.mp3')
    FON=[f'fon_{i}' for i in range(120)]+NEG
    ovoz=lambda p:p.split('_')[-1][:-4]
    vs=sorted({ovoz(p) for p in POS}); r=random.Random(3); sin=set(r.sample(vs,len(vs)//6))|{'uz-UZ-SardorNeural','kk-KZ-DauletNeural'}
    L('musbat',len(POS),'manfiy',len(NEG),'ovoz',len(vs),'sinovda',len(sin),'uzunlik',np.percentile([len(KL[p])/SR for p in POS],[5,50,95]))
    ptr=[p for p in POS if ovoz(p) not in sin]; pte=[p for p in POS if ovoz(p) in sin]
    ntr=[p for i,p in enumerate(NEG) if 'Sardor' not in p]; nte=[p for p in NEG if 'Sardor' in p]
    uz=lambda l:[p for p in l if ovoz(p)[:2] in('uz','tr','az','kk')]
    def toplam(P,Nn,s0):
        P2=P+uz(P)*3
        J=[(s0+i,P2,250,FON) for i in range(28)]+[(s0+500+i,Nn+AK,250,FON) for i in range(60)]
        with ProcessPoolExecutor(4) as ex: R=list(ex.map(ishla,J))
        return np.concatenate([a for a,_ in R]),np.concatenate([b for _,b in R])
    V=np.load('val.npy',mmap_mode='r'); V=np.array(V).reshape(-1,96).astype(np.float32); yar=len(V)*6//10; L('tashqi belgilar',V.shape,len(V)*.08/3600,'soat')
    import torch, torch.nn as nn
    torch.manual_seed(1); torch.set_num_threads(4)
    def model(): return nn.Sequential(nn.Flatten(),nn.LayerNorm(W*96),nn.Linear(W*96,96),nn.ReLU(),nn.Dropout(.3),nn.LayerNorm(96),nn.Linear(96,48),nn.ReLU(),nn.Linear(48,1))
    AN=bel(an[2000*SR//2:][:600*SR])
    def orgat(X,Y,VT):
        m=model(); o=torch.optim.AdamW(m.parameters(),1e-3,weight_decay=.02); st=2600; sch=torch.optim.lr_scheduler.OneCycleLR(o,2e-3,total_steps=st)
        Xt=torch.tensor(X); Pi=np.where(Y)[0]; Ni=np.where(~Y)[0]; vt=torch.tensor(VT); g=np.random.default_rng(5); qiy=None
        for i in range(st):
            m.train(); ps=g.choice(Pi,256); ns=g.choice(Ni,384); vi=g.integers(0,len(VT)-W,768)
            if qiy is not None: vi[:256]=g.choice(qiy,256); ns[:192]=g.choice(qn,192)
            vb=vt[torch.tensor(vi)[:,None]+torch.arange(W)]
            x=torch.cat([Xt[ps],Xt[ns],vb]); y=torch.zeros(len(x)); y[:256]=.97
            w=torch.ones(len(x)); w[256:640]=2.; w[640:]=2.
            l=(nn.functional.binary_cross_entropy_with_logits(m(x)[:,0],y,reduction='none')*w).mean(); o.zero_grad(); l.backward(); o.step(); sch.step()
            if i in(600,1000,1400,1800,2200):                    # eng ko'p adashtirgan joylar
                s=ball(m,VT); qiy=np.argsort(-s)[:3000]
                with torch.no_grad(): q=m(Xt[Ni])[:,0].numpy()
                qn=Ni[np.argsort(-q)[:2500]]
        m.eval(); return m
    def ball(m,F):
        m.eval(); f=torch.tensor(np.asarray(F)); n=len(F)-W+1
        with torch.no_grad(): return np.concatenate([torch.sigmoid(m(f[torch.arange(i,min(n,i+8192))[:,None]+torch.arange(W)]))[:,0].numpy() for i in range(0,n,8192)])
    def urish(s,th):                                   # ketma-ket 2 ta, keyin 2 s dam
        n=0;i=1
        while i<len(s):
            if s[i]>th and s[i-1]>th*.6: n+=1;i+=25
            else: i+=1
        return n
    REJIM=os.environ.get('REJIM','sinov')
    if REJIM=='sinov':
      X,Y=toplam(ptr,ntr,0); L("o'rgatish to'plami",X.shape)
      m=orgat(X,Y,V[:yar]); L("o'rgandi")
      with ProcessPoolExecutor(4) as ex:
          TE={sh:list(ex.map(oqim,[(p,sh,i) for i,p in enumerate(pte)],chunksize=8)) for sh in(25,8)}; TN=list(ex.map(oqim,[(p,25,i) for i,p in enumerate(nte)],chunksize=8))
      vs2=ball(m,V[yar:]); asr=ball(m,AN); soat=len(vs2)*.08/3600
      out=[]
      for th in(.3,.5,.6,.7,.8,.9,.95):
          q=f'th {th}: '
          for sh in TE:
              R=[(p,urish(ball(m,f),th)>0) for p,f in TE[sh]]; U=[b for p,b in R if 'uz-UZ' in p]; T=[b for p,b in R if ovoz(p)[:2] in('tr','az','kk')]
              q+=f"shovqin{sh}: {np.mean([b for _,b in R]):.0%} (uz {np.mean(U):.0%} n{len(U)}, turkiy {np.mean(T) if T else 0:.0%}) "
          q+=f"| yolg'on: {urish(vs2,th)/soat:.2f}/soat, ingliz 10 daq {urish(asr,th)}, o'xshash uz {sum(urish(ball(m,f),th)>0 for _,f in TN)}/{len(TN)} {[p.split('/')[-1][:7] for p,f in TN if urish(ball(m,f),th)>0][:8]}"
          L(q)
      sys.exit()
    # yakuniy model: hamma ovozlar bilan
    X,Y=toplam(POS,NEG,9000); m=orgat(np.concatenate([X]),Y,V); L('yakuniy')
    os.makedirs('natija',exist_ok=True)
    torch.onnx.export(nn.Sequential(m,nn.Sigmoid()),torch.zeros(1,W,96),'natija/heykei.onnx',input_names=['x'],output_names=['y'],opset_version=17,dynamo=False)
    s=ses('natija/heykei.onnx'); f=oqim(([p for p in POS if 'uz-UZ-Sardor' in p][0],25,0))[1]; print('tekshir',[round(float(s.run(None,{'x':f[i:i+W][None]})[0][0,0]),3) for i in range(0,len(f)-W+1,4)])
    # Java nusxasini solishtirish uchun namuna
    p=[p for p in POS if 'uz-UZ-Sardor' in p][0]; y=np.concatenate([np.zeros(2*SR),KL[p],np.zeros(SR)]).astype(np.int16); y.astype('<i2').tofile('natija/namuna.pcm')
    print('hajm',os.path.getsize('natija/heykei.onnx')); L('tamom')
