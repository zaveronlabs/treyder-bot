# Ovoz egasini tanish: python kim/olch.py KL  -> natija/kim.txt
import sys,glob,os,subprocess,random,collections
from concurrent.futures import ThreadPoolExecutor as T, ProcessPoolExecutor as P
import numpy as np, onnxruntime as ort
SR=16000
def oqi(f):
    b=subprocess.run(['ffmpeg','-v','error','-i',f,'-ar','16000','-ac','1','-f','s16le','-'],capture_output=True).stdout
    x=np.frombuffer(b,'<i2').astype('f')/32768
    n=len(x)//320*320; q=np.sqrt((x[:n].reshape(-1,320)**2).mean(1)); 
    if not len(q): return x[:0]
    m=q>max(q.max()*0.05,1e-4); m=np.convolve(m,np.ones(5),'same')>0
    return x[:n].reshape(-1,320)[m].ravel()
so=ort.SessionOptions(); so.intra_op_num_threads=1; so.inter_op_num_threads=1
s=ort.InferenceSession('kim/ovozim.onnx',so)
def emb(x):
    r=np.sqrt((x**2).mean())+1e-9; x=np.clip(x*(0.0316/r),-1,1)
    es=[s.run(None,{'x':x[i:i+25600][None].astype('f')})[0][0] for i in range(0,max(1,len(x)-12800),12800)]
    e=np.mean(es,0); return e/np.linalg.norm(e)
def shovqin(x,snr,r):
    if snr is None: return x
    n=r.standard_normal(len(x)+64); n=np.convolve(n,np.ones(8)/8,'same')[:len(x)]
    return x+n.astype('f')*np.sqrt((x**2).mean()/(n**2).mean())/10**(snr/20)
def xona(x,r):   # telefon uzoqda: yengil aks-sado
    h=np.zeros(3200); h[0]=1; k=r.integers(80,3200,60); h[k]+=r.standard_normal(60)*0.25*np.exp(-k/900.)
    return np.convolve(x,h)[:len(x)].astype('f')
if __name__=='__main__':
    fs=collections.defaultdict(list)
    for f in glob.glob(sys.argv[1]+'/**/*.mp3',recursive=True): fs['_'.join(os.path.basename(f)[:-4].split('_')[2:])].append(f)
    rr=random.Random(1); V={}
    with T(8) as p:
        for v in sorted(fs):
            rr.shuffle(fs[v]); 
            V[v]=p.map(oqi,fs[v][:70])
        V={v:np.concatenate(list(x)) for v,x in V.items()}
    out=[f'{len(V)} ovoz; uzunligi (s): '+', '.join(f'{v} {len(x)/SR:.0f}' for v,x in V.items() if len(x)>22*SR)]
    r=np.random.default_rng(3)
    egalar=[v for v in V if len(V[v])>22*SR]
    # guruh (cohort): ega bo'lmagan ovozlar yarmi; begona: qolgan yarmi + boshqa egalar
    qol=[v for v in V if v not in egalar and len(V[v])>1.2*SR]; koh=qol[::2]; beg=qol[1::2]+egalar
    C=np.stack([emb(V[v][:8*SR]) for v in koh])
    np.save('natija/kohort.npy',C.astype('f'))
    out.append(f'ega {len(egalar)}, cohort {len(koh)}, begona {len(beg)}')
    for shart,snr,uz in(('toza',None,0),('shovqin 10 dB + xona',10,1)):
        for d in(0.6,1.0,1.6,2.5):
            L=int(d*SR); E={}
            for v in beg:
                x=V[v] if v not in egalar else V[v][12*SR:]
                if len(x)<L: continue
                E[v]=[emb(shovqin(xona(y,r) if uz else y,snr,r)) for y in (x[i:i+L] for i in r.integers(0,len(x)-L+1,24 if v in egalar else 4))]
            for nom in('cos','norm'):
                men,yot,yot_j=[],[],[]
                for v in egalar:
                    q=np.mean([emb(V[v][:12*SR][i:i+3*SR]) for i in range(0,9*SR+1,SR*3//2)],0); q/=np.linalg.norm(q)
                    cq=np.sort(C@q)[-15:]
                    def ball(e):
                        z=float(e@q)
                        if nom=='cos': return z
                        ce=np.sort(C@e)[-15:]
                        return ((z-cq.mean())/(cq.std()+.02)+(z-ce.mean())/(ce.std()+.02))/2
                    for w,es in E.items(): (men if w==v else yot).extend(ball(e) for e in es)
                men,yot=np.array(men),np.array(yot)
                b='  '.join(f'men {p}% o`tsa: chegara {np.percentile(men,100-p):.2f} begona {100*(yot>=np.percentile(men,100-p)).mean():.1f}%' for p in(99,97,95,90))
                out.append(f'{shart} {d}s {nom}: {b}')
    open('natija/kim.txt','w').write('\n'.join(out)); print('\n'.join(out))
