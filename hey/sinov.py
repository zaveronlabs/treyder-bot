import asyncio, glob, os, subprocess, sys, json, random, wave
import numpy as np, sherpa_onnx, edge_tts
M=glob.glob('m/sherpa-onnx-kws*')[0]
def f(p): return [x for x in sorted(glob.glob(f'{M}/{p}*.onnx')) if 'int8' in x or p.startswith('decoder')][0]
print('fayllar', {os.path.basename(x):os.path.getsize(x) for x in glob.glob(M+'/*')})
enc=[x for x in glob.glob(M+'/encoder*.onnx') if 'int8' in x][0]; dec=[x for x in glob.glob(M+'/decoder*.onnx') if 'int8' not in x][0]; jo=[x for x in glob.glob(M+'/joiner*.onnx') if 'int8' in x][0]
print(enc,dec,jo)
SOZ=["HEY KAY","HEY KEY","HEY KAI","HEY K","HEY CASEY"][:4]
toks=sherpa_onnx.text2token(SOZ,tokens=M+'/tokens.txt',tokens_type='bpe',bpe_model=M+'/bpe.model')
print(list(zip(SOZ,toks)))
def wav(p):
    r=subprocess.run(['ffmpeg','-v','error','-i',p,'-ac','1','-ar','16000','-f','s16le','-'],capture_output=True).stdout
    return np.frombuffer(r,dtype=np.int16).astype(np.float32)/32768
async def ovoz(t,v,o,rate='+0%'):
    if not os.path.exists(o):
        for _ in range(4):
            try: await edge_tts.Communicate(t,v,rate=rate).save(o); return
            except Exception as e: err=e; await asyncio.sleep(2)
        print('ovoz yo\'q',v,err)
MUS=['uz-UZ-MadinaNeural','uz-UZ-SardorNeural','tr-TR-AhmetNeural','ru-RU-DmitryNeural','kk-KZ-DauletNeural','en-US-AndrewNeural','en-US-AvaNeural','en-IN-PrabhatNeural','ko-KR-InJoonNeural','en-GB-RyanNeural']
MATN={'uz':['Hey Kei!','Hey Key','Hey Kei, nima gap?'],'tr':['Hey Key'],'ru':['Хэй Кей','Эй, Кей!'],'kk':['Хэй Кей'],'en':['Hey Kay!','Hey Kei, what is up?'],'ko':['헤이 케이']}
SAL=['Ha, mayli, keyin gaplashamiz. Kecha ishda juda charchadim, lekin hammasi joyida.','Hey, qayerdasan? Kel, ketdik uyga, kech bo\'ldi.','Keyin kelaman dedi, lekin kelmadi. Hech kim bilmaydi.','Okey, okey, tushundim. Kel, keyingi o\'yinni boshlaymiz.','Bugun ob-havo yaxshi, kechqurun futbol o\'ynaymiz, keyin choy ichamiz.','Hoy, kim bor? Kechir, eshitmay qoldim.','He, keldingmi? Kecha qayerda eding?','Telefonni ber, kerakli joyga qo\'ng\'iroq qilaman.']
async def main():
    os.makedirs('w',exist_ok=True); j=[]
    for v in MUS:
        for i,t in enumerate(MATN[v[:2]]):
            for r in ('+0%','+25%'): j.append(ovoz(t,v,f'w/p_{v}_{i}_{r[1:3]}.mp3',r))
    for v in MUS[:2]:
        for i,t in enumerate(SAL): j.append(ovoz(t,v,f'w/n_{v}_{i}.mp3'))
    s=asyncio.Semaphore(6)
    async def y(c):
        async with s: await c
    await asyncio.gather(*[y(c) for c in j])
asyncio.run(main())
rnd=np.random.default_rng(1)
P={p:wav(p) for p in sorted(glob.glob('w/p_*.mp3')) if os.path.getsize(p)>0}
N={p:wav(p) for p in sorted(glob.glob('w/n_*.mp3')) if os.path.getsize(p)>0}
for p in glob.glob('natija/*.wav'): N[p]=wav(p)
if os.path.exists('uzun.mp3'): N['andrew']=wav('uzun.mp3')[16000*60:16000*660]
print('salbiy soat',sum(len(x) for x in N.values())/16000/3600)
def yur(kw,x):
    st=kw.create_stream(); n=0
    x=np.concatenate([np.zeros(8000,np.float32),x,np.zeros(16000,np.float32)])
    for i in range(0,len(x),1600):
        st.accept_waveform(16000,x[i:i+1600])
        while kw.is_ready(st):
            kw.decode_stream(st)
            if kw.get_result(st): n+=1; kw.reset_stream(st)
    return n
import time
from concurrent.futures import ProcessPoolExecutor
TOP={'kay':[0],'kay+k':[0,3],'hammasi':[0,1,2,3]}[os.environ['TOPLAM']]
def sina(a):
    th,sc=a; kf=f'k_{th}.txt'
    open(kf,'w').write('\n'.join(' '.join(toks[i])+f' :{sc} #{th} @K{i}' for i in TOP)+'\n')
    kw=sherpa_onnx.KeywordSpotter(tokens=M+'/tokens.txt',encoder=enc,decoder=dec,joiner=jo,num_threads=1,keywords_file=kf,keywords_score=sc,keywords_threshold=th)
    g=np.random.default_rng(1)
    ok=[p for p,x in P.items() if yur(kw,x)]
    sh=[p for p,x in P.items() if yur(kw,x*.5+g.normal(0,.012,len(x)).astype(np.float32))]
    t=time.time(); fp={p:n for p,x in N.items() if (n:=yur(kw,x))}; t=time.time()-t
    uz=[p for p in P if '_uz-' in p]
    return f"{os.environ['TOPLAM']} {th} {sc} topdi {len(ok)}/{len(P)} shovqinda {len(sh)} uz {len([p for p in ok if p in uz])}/{len(uz)} yolg'on {sum(fp.values())} {dict(list(fp.items())[:6])} vaqt {t:.0f}s topilmagan {[p[4:-4] for p in P if p not in ok]}"
with ProcessPoolExecutor(4) as ex:
    for l in ex.map(sina,((.25,1.0),(.15,1.5),(.1,2.0),(.05,2.5))): print(l,flush=True)
