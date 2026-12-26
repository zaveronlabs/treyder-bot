import cv2,sys,numpy as np
v=sys.argv[1]; ts=[float(x) for x in sys.argv[3:]]
c=cv2.VideoCapture(f'/tmp/claude-0/-home-claude/e478fcb6-2786-57b6-963b-75f95f04ce00/scratchpad/spike/v{v}.mp4'); R=[]
for t in ts:
    c.set(cv2.CAP_PROP_POS_MSEC,t*1000); ok,f=c.read(); f=cv2.resize(f,(800,360),interpolation=cv2.INTER_AREA); cv2.putText(f,str(t),(5,350),0,.7,(0,255,255),2); R.append(f)
if len(R)%2: R.append(R[-1]*0)
cv2.imwrite(sys.argv[2],np.concatenate([np.concatenate(R[i:i+2],1) for i in range(0,len(R),2)],0))
