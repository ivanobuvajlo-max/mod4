# Своя панорама заката (равнопромежуточная проекция). Рисуется с нуля, без чужих картинок.
import numpy as np
from PIL import Image
W,H=4096,2048
rng=np.random.default_rng(5); G=rng.random((256,256)).astype(np.float32)
def vn(x,y):
    xi=np.floor(x).astype(np.int32); yi=np.floor(y).astype(np.int32)
    fx=(x-xi).astype(np.float32); fy=(y-yi).astype(np.float32)
    fx*=fx*(3-2*fx); fy*=fy*(3-2*fy)
    a=G[xi&255,yi&255]; b=G[(xi+1)&255,yi&255]; c=G[xi&255,(yi+1)&255]; d=G[(xi+1)&255,(yi+1)&255]
    return (a+(b-a)*fx)*(1-fy)+(c+(d-c)*fx)*fy
def fbm(x,y,n):
    s=0; a=.5
    for i in range(n):
        s+=a*vn(x,y); x,y=x*2.03+17.1,y*2.03+5.7; a*=.52
    return s
def smooth(a,b,x):
    t=np.clip((x-a)/(b-a),0,1); return t*t*(3-2*t)
def ramp(e,stops):
    return np.stack([np.interp(e,[s[0] for s in stops],[s[1][k] for s in stops]) for k in range(3)],-1).astype(np.float32)
out=np.zeros((H,W,3),np.uint8)
az=(np.arange(W)+.5)/W*2*np.pi
for y0 in range(0,H,256):
    el=(np.pi/2-(np.arange(y0,y0+256)+.5)/H*np.pi)[:,None]*np.ones((1,W))
    A=np.ones((256,1))*az[None,:]
    mirror=el<0; e=np.abs(el).astype(np.float32)
    col=ramp(e,[(0,(255,222,150)),(.05,(255,190,128)),(.13,(252,160,150)),(.25,(222,136,184)),(.42,(138,126,190)),(.75,(84,108,170)),(1.6,(62,88,150))])
    sun=np.exp(-(((np.angle(np.exp(1j*(A-1.2))))/0.55)**2+(e/0.12)**2))[...,None].astype(np.float32)
    col+=sun*(np.array([255,240,185],np.float32)-col)*.85
    cx,cz=np.cos(A)*np.cos(e),np.sin(A)*np.cos(e)
    # кучевые облака: плоскость в перспективе, чтобы у горизонта они уходили вдаль
    d=np.sin(e)+.16
    px,pz=cx/d*1.7,cz/d*1.7
    def dens(px,pz):
        big=fbm(px*.55+31,pz*.55+9,3)
        return smooth(.47,.66,big*.8+fbm(px*1.9,pz*1.9,6)*.45-.07)*smooth(.015,.09,e)*(1-.7*smooth(.7,1.2,e))
    D=dens(px,pz)
    top=dens(px*.93,pz*.93)          # что «выше» по экрану
    lit=np.clip((D-top)*2.2+.35,0,1)
    shade=ramp(e,[(0,(214,132,150)),(.2,(170,122,172)),(.6,(122,122,180)),(1.6,(120,130,185))])
    bright=ramp(e,[(0,(255,226,170)),(.2,(255,208,200)),(.6,(240,222,240)),(1.6,(225,225,245))])
    detail=(fbm(px*6,pz*6,4)-.5)[...,None]*55
    cloud=shade+(bright-shade)*np.clip(lit+(1-D)*.45,0,1)[...,None]+detail
    col+=(cloud-col)*(D*.96)[...,None]
    # тонкие перистые полосы у горизонта
    band=smooth(.5,.8,fbm(A/(2*np.pi)*40,e*90,5))*np.exp(-((e-.05)/.045)**2)
    col+=(np.array([255,232,190],np.float32)-col)*(band*.7)[...,None]
    # искры/звёзды
    star=(vn(A*190,e*190)>.93)&(vn(A*55+9,e*55)>.72)&(e>.12)
    col[star]+=(255-col[star])*.6
    # нижняя половина: мягкое отражение, как на мокром песке
    if mirror.any():
        ripple=(fbm(cx/d*9,cz/d*3,5)-.5)[...,None]
        water=col*.72+np.array([250,158,138],np.float32)*.28+ripple*46
        water+= (np.array([214,140,160],np.float32)-water)*smooth(.3,1.3,e)[...,None]*.55
        col=np.where(mirror[...,None],water,col)
    col+=(np.array([255,226,172],np.float32)-col)*np.exp(-(e/.018)**2)[...,None]*.7
    out[y0:y0+256]=np.clip(col+rng.random((256,W,1))-.5,0,255).astype(np.uint8)
img=Image.fromarray(out)
img.save('src/main/resources/assets/armorhud/textures/sky/sunset.png',optimize=True)
# превью: обычный взгляд игрока (FOV 100 по горизонтали, чуть вверх)
def view(yaw,pitch,w=960,h=540):
    f=w/2/np.tan(np.radians(50)); x,y=np.meshgrid(np.arange(w)-w/2,h/2-np.arange(h))
    cp,sp=np.cos(pitch),np.sin(pitch)
    dy=y*cp+f*sp; dz=f*cp-y*sp
    a=(np.arctan2(x,dz)+yaw)%(2*np.pi); e=np.arctan2(dy,np.hypot(x,dz))
    return Image.fromarray(out[((.5-e/np.pi)*H).astype(int).clip(0,H-1),(a/(2*np.pi)*W).astype(int)%W])
view(1.0,.14).save('/mnt/user-data/outputs/sky_preview.png')
