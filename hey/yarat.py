# "Hey Kei" uchun sun'iy ovozlar: python yarat.py SHARD N
import asyncio, os, sys, random, json, edge_tts
S,N=int(sys.argv[1]),int(sys.argv[2])
LAT={'uz':['Hey Key','Hey, Key!','Hey Key?'],'tr':['Hey Key','Hey, Key!'],'az':['Hey Key','Hey, Key!'],'en':['Hey Kay','Hey, Kay!','Hey Kay?'],'pl':['Hej Kej','Hej, Kej!'],'cs':['Hej Kej','Hej, Kej!'],'sk':['Hej Kej'],
 'hr':['Hej Kej'],'sl':['Hej Kej'],'sv':['Hej Kej'],'es':['Hey Kei','Jei Kei'],'pt':['Hey Kei'],'it':['Hey Kei'],'fi':['Hei Kei'],'et':['Hei Kei'],'id':['Hei Kei','Hey Kei!'],'ms':['Hei Kei'],'ro':['Hei Kei'],'lt':['Hei Kei'],'lv':['Hei Kei'],
 'ru':['Хэй Кей','Хей, Кей!'],'uk':['Хей Кей'],'bg':['Хей Кей'],'kk':['Хэй Кей','Хей, Кей!'],'mk':['Хеј Кеј'],'sr':['Хеј Кеј'],'mn':['Хэй Кэй'],'ko':['헤이 케이','헤이, 케이!'],'ja':['ヘイ、ケイ','ヘイケイ!']}
YAQIN=["Hey, kel!","Kel, ketdik.","Keyin kelaman.","Hey, kim bor?","Okey, tushundim.","Okey.","Hey, qayerdasan?","Kechir, eshitmadim.","Kecha keldim.","Hey, qiz!","Kel, keyingisini ko'ramiz.","Heykal oldida turibman.","Hech kim yo'q.","Hey, kechikyapsan!","He, keldingmi?","Ha, keyin.","Hay, keling endi.","Hey, bola!","Hey, do'stim, qalaysan?","Key, mayli.","Kim keldi?","Kelgin bu yoqqa.","Hey, ke!","Ke, o'ynaymiz.","Xey, qara!","Hey, telefoning jiringlayapti."]
ODDIY=["Bugun ishda juda charchadim, uyga borib dam olaman.","Ob-havo yaxshi, kechqurun futbol o'ynaymiz.","Telefonni ber, bitta qo'ng'iroq qilaman.","Onam osh qilyapti, tezroq kelinglar deyapti.","Ertaga soat to'qqizda uchrashamiz.","Bu qo'shiq menga juda yoqadi, balandroq qil.","Kutib tur, hozir chiqaman.","Necha pul bo'ldi? Qimmat ekan.","Dars qilishim kerak, imtihon yaqin.","Yuklarni omborga tashib bo'ldikmi?","Avtobus kech qoldi, piyoda ketdim.","Koreyaga borsam, albatta Seulni aylanaman.","Kinoni ko'rdingmi? Oxiri juda zo'r tugadi.","Choy damlab qo'ydim, ichasanmi?","Yo'q, men bunday deganim yo'q.","Ukam maktabdan keldi, qorni och.","O'yinda yana yutqazdim, internet sekin.","Rahmat, juda katta yordam berding.","Hammasi joyida, xavotir olma.","Mashinani qayerga qo'yding?","Kech bo'ldi, uxlash kerak.","Ikki kilo olma va bitta non oling.","Eshikni yop, sovuq kiryapti.","U kelmasa ham mayli, o'zimiz ketamiz.","Akam yangi telefon sotib oldi."]
INGL=["Okay, let's go.","Hey, can you help me?","Hey guys, welcome back.","The key is on the table.","Hey, OK, I get it.","Say it again, okay?","They came late today.","Hey Kate, how are you?","Hey, Kevin!","Hey Siri.","Okay Google.","He came home.","Hey kid, stop.","A cake, please.","Hey, take care."]
KOP=YAQIN+["Hey","Hey!","Key","Kei","Kel","Keyin","Okey, okey.","Ha, key.","Hey, hey!","Hay-hay!","Hey sen!","Hey, kecha qayerda eding?","Hey, kelyapsanmi?","He, key!","Xey, keling!","Hey, ketdik.","Nega kelmading?","Mayli, keyin gaplashamiz.","Qani, kel bu yoqqa.","Bekor ketdik-ey.","E, qo'y-ey.","Ey, Karim!","Hey, Kamol!","Hey, Kamila!","Hey, qani?","Ey, xudo.","Hoy, kim u?","Shey, haligi.","Hech gap emas.","Olti, yetti, sakkiz.","Kecha kech keldi, keyin ketdi.","Hey, Kerim aka!","Voy, sekin!","Hey, sekinroq.","Hey, qo'y endi."]
NV2=['uz-UZ-MadinaNeural','uz-UZ-SardorNeural','tr-TR-AhmetNeural','tr-TR-EmelNeural','az-AZ-BabekNeural','az-AZ-BanuNeural','id-ID-ArdiNeural','id-ID-GadisNeural','es-ES-AlvaroNeural','es-MX-DaliaNeural','it-IT-DiegoNeural','it-IT-ElsaNeural','pl-PL-MarekNeural','pl-PL-ZofiaNeural','fi-FI-HarriNeural','fi-FI-NooraNeural','hr-HR-SreckoNeural','ro-RO-AlinaNeural','et-EE-KertNeural','sq-AL-IlirNeural','ms-MY-OsmanNeural','en-US-AndrewMultilingualNeural','en-US-AvaMultilingualNeural','de-DE-FlorianMultilingualNeural']
async def main():
    os.makedirs('kl',exist_ok=True)
    V=sorted(v['ShortName'] for v in await edge_tts.list_voices())
    r=random.Random(7); ish=[]
    for v in V:
        t=v.split('-')[0]
        if t not in LAT or v.split('-')[1] in ('KE','NG','TZ'): continue
        for m in LAT[t]:
            for k in range(8 if t=='uz' else 3 if t in('tr','az','kk','ru') else 2):
                ish.append(('p',v,m,r.randrange(-25,40),r.randrange(-25,30)))
    NV=['uz-UZ-MadinaNeural','uz-UZ-SardorNeural','tr-TR-AhmetNeural','tr-TR-EmelNeural','az-AZ-BabekNeural','az-AZ-BanuNeural']
    for v in NV:
        for m in YAQIN: ish.append(('n',v,m,r.randrange(-20,30),r.randrange(-20,20)))
        if v[:2] in('uz','tr'):
            for m in ODDIY: ish.append(('n',v,m,r.randrange(-10,25),0))
    for v in ['en-US-AndrewNeural','en-US-AvaNeural','en-GB-RyanNeural','en-IN-NeerjaNeural']:
        for m in INGL: ish.append(('n',v,m,r.randrange(-15,25),0))
    if len(sys.argv)>3:
        ish=[('n',v,m,r.randrange(-20,35),r.randrange(-20,20)) for v in NV2 for m in KOP for _ in range(2 if v[:2]=='uz' else 1)]+[('n',v,m,r.randrange(-15,30),0) for v in NV2[2:6]+['kk-KZ-DauletNeural'] for m in ODDIY]
        ish=[('n',)+x[1:] for x in ish]
    ish=[(i+(50000 if len(sys.argv)>3 else 0),x) for i,x in enumerate(ish) if i%N==S]
    sem=asyncio.Semaphore(5); yoq=0; info={}
    async def bir(i,x):
        nonlocal yoq
        tur,v,m,rt,pt=x; f=f'kl/{tur}_{i:05d}_{v}.mp3'
        async with sem:
            for u in range(3):
                try:
                    await asyncio.wait_for(edge_tts.Communicate(m,v,rate=f'{rt:+d}%',pitch=f'{pt:+d}Hz').save(f),15)
                    if os.path.getsize(f)>500: return
                except Exception: await asyncio.sleep(1+u)
            yoq+=1
            if os.path.exists(f): os.remove(f)
    await asyncio.gather(*[bir(i,x) for i,x in ish])
    print('jami',len(ish),'olinmadi',yoq)
asyncio.run(main())
