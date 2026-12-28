# Набор своих панорам: галактики, сияния, облачные закаты, луна. Без чужих картинок.
import numpy as np
from PIL import Image
exec(open('tools/sky.py').read().split('out=np.zeros')[0])
W,H=3072,1536
az=(np.arange(W)+.5)/W*2*np.pi
def c(*v): return np.array(v,np.float32)
def screen(col,light):  # мягкое сложение света без пересвета в плоское пятно
    return 255-(255-col)*(1-np.clip(light/255,0,1))
def render(name,kind,sky,a,b,sunc=None,sun=(1.2,.14),seed=0):
    out=np.zeros((H,W,3),np.uint8)
    for y0 in range(0,H,256):
        n=min(256,H-y0)
        el=(np.pi/2-(np.arange(y0,y0+n)+.5)/H*np.pi)[:,None]*np.ones((1,W))
        A=np.ones((n,1))*az[None,:]; e=np.abs(el).astype(np.float32); s=seed*7.3
        d3=(np.cos(A)*np.cos(e),np.sin(el),np.sin(A)*np.cos(e)); cx,cy,cz=d3
        col=ramp(e,list(zip((0,.12,.35,.75,1.6),sky)))
        # угол до светила
        ang=np.arccos(np.clip(cx*np.cos(sun[0])*np.cos(sun[1])+np.sin(e)*np.sin(sun[1])+cz*np.sin(sun[0])*np.cos(sun[1]),-1,1))
        if kind=='galaxy':
            warp=fbm(cx*3+s,cz*3+el*3,5)
            dist=el-.45-.25*np.sin(A+seed)+(warp-.5)*.5
            band=np.exp(-(dist/.34)**2)*1.5
            n1=smooth(.35,.8,fbm(cx*5+el*4+s,cz*5-el*2,6)); n2=smooth(.45,.8,fbm(cx*9+31,cz*9+el*7,5))
            col=screen(col,(band*n1)[...,None]*c(*a)+(band*n2)[...,None]*c(*b)+(np.exp(-(dist/.1)**2)*n1*n2)[...,None]*180)
            col*=1-(smooth(.52,.72,fbm(cx*7+el*9+5,cz*7,5))*band*.6)[...,None]
        if kind=='aurora':
            for k,(base,amp,colr,p) in enumerate([(.32,.15,a,1.15),(.52,.2,b,.95),(.17,.08,a,.55),(.8,.2,b,.6)]):
                wave=base+amp*np.sin(A*2+k*2.1+seed)+(fbm(cx*3+k*9+s,cz*3,4)-.5)*.34
                d=el-wave
                curtain=np.where(d>0,np.exp(-d/.2),np.exp(-(d/.02)**2))
                rays=.3+1.05*fbm(A/(2*np.pi)*230+k*50+d*9,e*2.2,3)
                light=curtain*rays*smooth(.3,.62,fbm(cx*1.6+k*13+s,cz*1.6+4,3))*p
                glow=np.exp(-(d/.13)**2)*light
                col=screen(col,light[...,None]*c(*colr)+glow[...,None]*c(*colr)*.45+np.clip(light-.6,0,1)[...,None]*190)
        if kind=='moon' or sunc is not None:
            lc=c(*(sunc or a))
            col=screen(col,lc*(.55*np.exp(-(ang/.5)**2)+.7*np.exp(-(ang/.14)**2))[...,None])
            ray=fbm(np.arctan2(e-sun[1],np.angle(np.exp(1j*(A-sun[0]))))*9+s,ang*.6,4)
            col=screen(col,lc*(smooth(.45,.75,ray)*np.exp(-ang/.55)*.4)[...,None])
            r=.075 if kind=='moon' else .05
            disc=smooth(r+.004,r-.004,ang)
            face=np.clip(1-.35*smooth(.45,.7,fbm(cx*40,cy*40+cz*40,5)),0,1) if kind=='moon' else np.ones_like(ang)
            col+=(np.minimum(lc*.25+200,255)*face[...,None]-col)*disc[...,None]
        if kind in('clouds','moon'):
            d=np.sin(e)+.16; px,pz=cx/d*1.7+s,cz/d*1.7
            def dens(px,pz):
                return smooth(.46,.68,fbm(px*.55+31,pz*.55+9,3)*.8+fbm(px*1.9,pz*1.9,6)*.45-.07)*smooth(.015,.09,e)*(1-.6*smooth(.75,1.25,e))
            D=dens(px,pz); lit=np.clip((D-dens(px*.91,pz*.91))*2.4+.3,0,1)
            shade,bright=c(*a),c(*b)
            cloud=shade+(bright-shade)*lit[...,None]+((fbm(px*6,pz*6,4)-.5)*70)[...,None]
            # золотой кант у края облаков рядом со светилом
            rim=(D*(1-D)*4)*np.exp(-ang/.7)
            cloud=screen(cloud,rim[...,None]*c(*(sunc or (170,200,255))))
            col+=(cloud-col)*(D*.94)[...,None]
        dens_star={'galaxy':.9,'aurora':.94,'moon':.96}.get(kind,.975)
        st=smooth(dens_star,.997,vn(A*240+s,e*240))*(vn(A*71+9,e*71)>.5)*smooth(.03,.2,e)
        if kind!='clouds' or seed%2==0: col=screen(col,(st*255)[...,None])
        low=el<0
        if low.any():
            ripple=((fbm(cx/(np.sin(e)+.16)*9,cz/(np.sin(e)+.16)*3,5)-.5)*40)[...,None]
            water=col*.68+c(*sky[2])*.2+ripple
            col=np.where(low[...,None],water,col)
        col=screen(col,c(*sky[0])*(np.exp(-(e/.02)**2)*.35)[...,None])
        out[y0:y0+n]=np.clip(col+rng.random((n,W,1))-.5,0,255).astype(np.uint8)
    Image.fromarray(out).save(f'src/main/resources/assets/armorhud/textures/sky/{name}.png',optimize=True)
    f=480/2/np.tan(np.radians(50)); x,y=np.meshgrid(np.arange(480)-240,135-np.arange(270)); p=.28
    dy=y*np.cos(p)+f*np.sin(p); dz=f*np.cos(p)-y*np.sin(p)
    A=(np.arctan2(x,dz)+1.0)%(2*np.pi); E=np.arctan2(dy,np.hypot(x,dz))
    return Image.fromarray(out[((.5-E/np.pi)*H).astype(int).clip(0,H-1),(A/(2*np.pi)*W).astype(int)%W])
S=[
 ('galaxy_violet','galaxy',[(40,20,70),(22,12,52),(12,8,36),(6,5,22),(3,3,14)],(150,60,230),(240,80,190)),
 ('galaxy_blue','galaxy',[(10,40,70),(6,24,54),(4,14,38),(3,8,24),(2,4,14)],(40,110,240),(40,220,220)),
 ('galaxy_red','galaxy',[(70,18,20),(44,8,22),(24,5,20),(12,3,14),(5,2,8)],(220,30,50),(255,120,60)),
 ('aurora_green','aurora',[(10,44,40),(6,30,38),(4,18,32),(3,10,24),(2,5,16)],(40,255,140),(40,220,230)),
 ('aurora_pink','aurora',[(48,16,56),(28,10,48),(16,8,38),(8,5,26),(4,3,16)],(255,60,190),(140,90,255)),
 ('dawn_gold','clouds',[(255,214,140),(250,170,120),(196,140,160),(96,130,186),(60,100,170)],(150,100,140),(255,228,190),(255,190,100)),
 ('sunset_fire','clouds',[(255,170,60),(240,90,50),(170,40,70),(70,30,86),(30,24,66)],(80,24,52),(255,130,60),(255,120,40)),
 ('day_clear','clouds',[(200,230,255),(150,200,250),(100,165,240),(62,126,222),(40,96,196)],(150,176,214),(255,255,255),(255,240,200)),
 ('moon_night','moon',[(30,56,100),(18,38,80),(10,24,58),(6,14,38),(3,8,24)],(30,42,74),(120,150,205),(150,190,255)),
 ('blood_moon','moon',[(90,20,24),(56,10,22),(30,6,20),(16,4,14),(8,2,8)],(34,8,18),(150,40,46),(255,60,40)),
]
sheet=Image.new('RGB',(960,1350))
for i,s in enumerate(S):
    name,kind,sky,a,b=s[:5]; sunc=s[5] if len(s)>5 else None
    im=render(name,kind,sky,a,b,sunc,(1.25,.3 if kind=='moon' else .13),i)
    sheet.paste(im,((i%2)*480,(i//2)*270))
sheet.save('/mnt/user-data/outputs/skies_preview.png')
