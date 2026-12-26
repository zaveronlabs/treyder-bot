import onnxruntime as ort,numpy as np,cv2,glob,os,sys,collections,rapidocr_onnxruntime as R
m=os.path.join(os.path.dirname(R.__file__),'models/ch_PP-OCRv3_rec_infer.onnx')
s=ort.InferenceSession(m); ch=s.get_modelmeta().custom_metadata_map['character'].splitlines(); ch=['']+ch+[' ']
print(len(ch),s.get_inputs()[0].shape,s.get_outputs()[0].shape)
def rec(im):
    h,w=im.shape[:2]; W=max(48,int(w*48/h)); W=min(W,320)
    x=cv2.resize(im,(W,48),interpolation=cv2.INTER_LINEAR).astype(np.float32)/127.5-1
    z=np.zeros((1,3,48,max(W,160)),np.float32); z[0,:,:,:W]=x.transpose(2,0,1)
    o=s.run(None,{s.get_inputs()[0].name:z})[0][0]; a=o.argmax(1); q=[];t='';l=0
    for i,c in enumerate(a):
        if c and c!=l: t+=ch[c]; q.append(o[i,c])
        l=c
    return t,float(np.mean(q)) if q else 0
if __name__=='__main__':
    for v in '1234':
        C=collections.Counter(); H=collections.Counter()
        for f in sorted(glob.glob(f'c{v}/*.png')):
            t,q=rec(cv2.imread(f)); C[t]+=1; H[t]+= q>.8
        print(v,sum(C.values()),[(k,n,H[k]) for k,n in C.most_common(28)])
