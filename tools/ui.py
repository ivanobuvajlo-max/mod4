# Маски для стекла: круг и кант с бликами (светлее сверху слева и снизу справа).
import numpy as np, json
from PIL import Image
n=128; y,x=np.mgrid[0:n,0:n]+.5-n/2; r=np.hypot(x,y)
def save(name,a):
    p=f'src/main/resources/assets/armorhud/textures/ui/{name}.png'
    w=np.full_like(a,255)
    Image.fromarray(np.dstack([w,w,w,np.clip(a,0,1)*255]).astype(np.uint8),'RGBA').save(p)
    json.dump({"texture":{"blur":True,"clamp":True}},open(p+'.mcmeta','w'))
save('disc',np.clip((64-r)/1.6,0,1))
light=((x+y)/(1.414*np.maximum(r,1)))**2
save('rim',np.clip((64-r)/1.5,0,1)*np.clip((r-58.5)/2,0,1)*(.3+.7*light**1.5))
