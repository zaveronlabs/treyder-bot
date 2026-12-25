# Ovoz egasini tanish: python kim/olch.py KL MODEL.onnx NOM -> natija/kim_NOM.txt
import sys,glob,os,subprocess,random,collections,time,json
from multiprocessing import Pool
import numpy as np, onnxruntime as ort
SR=16000
def oqi(f):
    b=subprocess.run(['ffmpeg','-v','error','-i',f,'-ar','16000','-ac','1','-f','s16le','-'],capture_output=True).stdout
    x=np.frombuffer(b,'<i2').astype('f')/32768
    n=len(x)//320*320
    if not n: return x[:0]
    q=np.sqrt((x[:n].reshape(-1,320)**2).mean(1)); m=q>max(q.max()*0.05,1e-4); m=np.convolve(m,np.ones(5),'same')>0
    return x[:n].reshape(-1,320)[m].ravel()
S=None
def och():
    global S
    so=ort.SessionOptions(); so.intra_op_num_threads=1; so.inter_op_num_threads=1
    S=ort.InferenceSession(sys.argv[2],so)
def emb(x):
    r=np.sqrt((x**2).mean())+1e-9; x=np.clip(x*(0.0316/r),-1,1).astype('f')
    e=S.run(None,{'x':x[None]})[0].ravel(); return e/np.linalg.norm(e)
def shovqin(x,snr,r):
    n=r.standard_normal(len(x)+64); n=np.convolve(n,np.ones(8)/8,'same')[:len(x)]
    return x+n.astype('f')*np.sqrt((x**2).mean()/(n**2).mean())/10**(snr/20)
def xona(x,r):
    h=np.zeros(3200); h[0]=1; k=r.integers(80,3200,60); h[k]+=r.standard_normal(60)*0.25*np.exp(-k/900.)
    return np.convolve(x,h)[:len(x)].astype('f')
if __name__=='__main__':
    t0=time.time(); fs=collections.defaultdict(list)
    for f in sorted(glob.glob(sys.argv[1]+'/**/*.mp3',recursive=True)): fs['_'.join(os.path.basename(f)[:-4].split('_')[2:])].append(f)
    rr=random.Random(1); ish=[]
    for v in sorted(fs): rr.shuffle(fs[v]); ish+=[(v,f) for f in fs[v][:26]]
    P=Pool(4,och); V=collections.defaultdict(list)
    for (v,_),x in zip(ish,P.map(oqi,[f for _,f in ish],8)): V[v].append(x)
    V={v:np.concatenate(x) for v,x in V.items()}
    egalar=[v for v in V if len(V[v])>20*SR]; qol=[v for v in V if v not in egalar and len(V[v])>1.2*SR]; r=np.random.default_rng(3)
    out=[f'{sys.argv[3]} {os.path.getsize(sys.argv[2])//1000} KB; ega {len(egalar)}, boshqa {len(qol)}']
    # namunalar: 12 s dan 3 soniyalik bo'laklar, toza va sun'iy shovqinli
    J=[]; K=[]
    for v in egalar:
        for i in range(0,9*SR+1,SR*3//2):
            y=V[v][i:i+3*SR]; J+=[y,shovqin(xona(y,r),8,r)]; K+=[(v,0),(v,1)]
    E=np.stack(P.map(emb,J,8)); T={v:[] for v in egalar}
    for v in egalar:
        for t in(0,1):
            q=np.mean([e for e,k in zip(E,K) if k==(v,t)],0); T[v].append(q/np.linalg.norm(q))
    for shart,snr in(('toza',None),('shovqin 10 dB+xona',10)):
        for d in(0.6,1.0,1.6,2.5):
            L=int(d*SR); J=[];K=[]
            for v in egalar+qol:
                x=V[v][12*SR:] if v in egalar else V[v]
                if len(x)<L: continue
                for i in r.integers(0,len(x)-L+1,16 if v in egalar else 3): y=x[i:i+L]; J.append(y if snr is None else shovqin(xona(y,r),snr,r)); K.append(v)
            E=np.stack(P.map(emb,J,16)); K=np.array(K)
            for nom in('toza namuna','2 namuna'):
                men,yot=[],[]
                for v in egalar:
                    b=E@T[v][0]
                    if nom[0]=='2': b=np.maximum(b,E@T[v][1])
                    men+=list(b[K==v]); yot+=list(b[K!=v])
                men,yot=np.array(men),np.array(yot)
                out.append(f'{shart} {d}s {nom}: '+' | '.join(f'men{p}% ch {np.percentile(men,100-p):.2f} begona {100*(yot>=np.percentile(men,100-p)).mean():.1f}%' for p in(99,97,95,90)))
    och(); x=np.random.randn(40000).astype('f')*.05; emb(x); t=time.time(); [emb(x) for _ in range(5)]
    out.append(f'2,5 s gap bitta oqimda {(time.time()-t)*200:.0f} ms; jami {time.time()-t0:.0f} s')
    os.makedirs('natija',exist_ok=True); open(f'natija/kim_{sys.argv[3]}.txt','w').write('\n'.join(out)); print('\n'.join(out))
