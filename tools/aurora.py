# Своя ночная панорама с северным сиянием. Берёт шум и помощники из sky.py.
import numpy as np
from PIL import Image
exec(open('tools/sky.py').read().split('out=np.zeros')[0])
out=np.zeros((H,W,3),np.uint8)
az=(np.arange(W)+.5)/W*2*np.pi
for y0 in range(0,H,256):
    el=(np.pi/2-(np.arange(y0,y0+256)+.5)/H*np.pi)[:,None]*np.ones((1,W))
    A=np.ones((256,1))*az[None,:]; e=np.abs(el).astype(np.float32)
    cx,cz=np.cos(A)*np.cos(e),np.sin(A)*np.cos(e)
    col=ramp(e,[(0,(14,40,58)),(.12,(10,30,56)),(.5,(7,15,38)),(1.6,(3,6,20))])
    haze=fbm(cx*2.5+40,cz*2.5+e*3,5); col+=(smooth(.45,.8,haze)*.5)[...,None]*np.array([10,34,52],np.float32)
    # три ленты: яркий нижний край, вверх тянутся тонкие лучи
    for k,(base,amp,colr,power) in enumerate([(.30,.14,(40,255,190),1.0),(.46,.18,(30,190,255),.85),(.18,.07,(130,90,255),.55)]):
        wave=base+amp*np.sin(A*2+k*2.1)+(fbm(cx*3+k*9,cz*3,4)-.5)*.32
        d=e-wave
        curtain=np.where(d>0,np.exp(-d/.17),np.exp(-(d/.022)**2))
        rays=.35+.95*fbm(A/(2*np.pi)*256*.9+k*50+d*9,e*2.2,3)
        part=smooth(.3,.62,fbm(cx*1.6+k*13,cz*1.6+4,3))
        light=(curtain*rays*part*power)[...,None]
        col+=light*np.array(colr,np.float32)*.9+np.clip(light-.65,0,1)*120
    star=vn(A*200,e*200); s=smooth(.9,.985,star)*(vn(A*61+9,e*61)>.55)
    col+=(s*200)[...,None]
    col=np.where((el<0)[...,None],col*.55+np.array([4,10,20],np.float32),col)
    out[y0:y0+256]=np.clip(col+rng.random((256,W,1))-.5,0,255).astype(np.uint8)
Image.fromarray(out).save('src/main/resources/assets/armorhud/textures/sky/aurora.png',optimize=True)
exec('def view'+open('tools/sky.py').read().split('def view')[1].split('view(1.0')[0])
view(.3,.3).save('/mnt/user-data/outputs/aurora_preview.png')
