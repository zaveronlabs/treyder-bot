import sys,struct,numpy as np
sys.argv=['x']
exec(open('/tmp/oy/rec.py').read().split("if __name__")[0].replace("print(","(lambda *a:None)("))
i=sys.stdin.buffer; o_=sys.stdout.buffer
while True:
    h=i.read(8)
    if len(h)<8: break
    w,hh=struct.unpack('>ii',h); d=np.frombuffer(i.read(w*hh*3),np.uint8).reshape(hh,w,3)[:,:,::-1]
    t,q=rec(d); b=t.encode(); o_.write(struct.pack('>if',len(b),q)+b); o_.flush()
