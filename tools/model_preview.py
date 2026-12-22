"""자바 모델 JSON을 텍스처까지 입혀 그려 보는 확인 도구. python3 tools/model_preview.py [res 폴더] [출력.png]"""
import json,sys,math,numpy as np
from PIL import Image
sys.path.insert(0,'tools')
from fp_sim import T,R,S,display
RES=sys.argv[1] if len(sys.argv)>1 else 'res'; OUT=sys.argv[2] if len(sys.argv)>2 else '/tmp/model_preview.png'
P=lambda ns,k:f'{RES}/assets/syrette/{k}/{ns.split(":")[1]}'
def corners(k,a,b):
    x0,y0,z0=a;x1,y1,z1=b   # 바닐라 FaceInfo 순서(좌상,좌하,우하,우상)
    return {'north':[(x1,y1,z0),(x1,y0,z0),(x0,y0,z0),(x0,y1,z0)],'south':[(x0,y1,z1),(x0,y0,z1),(x1,y0,z1),(x1,y1,z1)],
     'west':[(x0,y1,z0),(x0,y0,z0),(x0,y0,z1),(x0,y1,z1)],'east':[(x1,y1,z1),(x1,y0,z1),(x1,y0,z0),(x1,y1,z0)],
     'up':[(x0,y1,z0),(x0,y1,z1),(x1,y1,z1),(x1,y1,z0)],'down':[(x0,y0,z1),(x0,y0,z0),(x1,y0,z0),(x1,y0,z1)]}[k]
def quads(name,M,tint=(255,255,255)):
    m=json.load(open(P(name,'models')+'.json'));tx={k:np.array(Image.open(P(v,'textures')+'.png').convert('RGBA')) for k,v in m['textures'].items()}
    out=[]
    for e in m['elements']:
        r=e.get('rotation');L=np.eye(4)
        if r: o=[v/16 for v in r['origin']];L=T(*o)@R(r['axis'],r['angle'])@T(*[-v for v in o])
        for k,f in e['faces'].items():
            q=corners(k,[v/16 for v in e['from']],[v/16 for v in e['to']]);u=f['uv'];uv=[(u[0],u[1]),(u[0],u[3]),(u[2],u[3]),(u[2],u[1])]
            n=f.get('rotation',0)//90;uv=uv[n:]+uv[:n]
            out.append(([(M@L@np.array([*c,1]))[:3] for c in q],uv,tx[f['texture'][1:]],tint if f.get('tintindex')==1 else (255,255,255),e.get('shade',True)))
    return out,m
def solid(M,a,b,c):
    t=np.full((1,1,4),255,np.uint8);t[0,0,:3]=c
    return [([(M@np.array([*p,1]))[:3] for p in corners(k,[v/16 for v in a],[v/16 for v in b])],[(0,0)]*4,t,(255,255,255),True) for k in('north','south','east','west','up','down')]
def render(qs,W,H,proj,bg=(150,172,186),ss=2):
    w,h=W*ss,H*ss;im=np.empty((h,w,3));im[:]=bg;zb=np.full((h,w),1e9);Lt=np.array([.25,.85,.5]);Lt/=np.linalg.norm(Lt)
    for P3,uv,t,tc,sh in qs:
        P3=np.array(P3);n=np.cross(P3[1]-P3[0],P3[2]-P3[0]);l=np.linalg.norm(n)
        if l<1e-12: continue
        n/=l;s=(.55+.45*max(0,n@Lt)) if sh else 1;Q=np.array([proj(p) for p in P3])*[ss,ss,1]
        if (Q[:,2]<=.03).any(): continue
        a=Q[1,:2]-Q[0,:2];b=Q[2,:2]-Q[0,:2]
        if a[0]*b[1]-a[1]*b[0]>=0: continue   # 뒷면 안 그림(게임과 같게)
        for tr in((0,1,2),(0,2,3)):
            A,U=Q[list(tr)],np.array(uv,float)[list(tr)];x0,y0=np.maximum(np.floor(A[:,:2].min(0)),0).astype(int);x1,y1=np.minimum(np.ceil(A[:,:2].max(0)),[w-1,h-1]).astype(int)
            if x1<x0 or y1<y0: continue
            X,Y=np.meshgrid(np.arange(x0,x1+1)+.5,np.arange(y0,y1+1)+.5);(ax,ay,az),(bx,by,bz),(cx,cy,cz)=A;d=(by-cy)*(ax-cx)+(cx-bx)*(ay-cy)
            if abs(d)<1e-9: continue
            u=((by-cy)*(X-cx)+(cx-bx)*(Y-cy))/d;v=((cy-ay)*(X-cx)+(ax-cx)*(Y-cy))/d;q=1-u-v;iz=u/az+v/bz+q/cz
            with np.errstate(all='ignore'): z=1/iz
            m=(u>=-1e-6)&(v>=-1e-6)&(q>=-1e-6)&(z<zb[y0:y1+1,x0:x1+1])
            su=(u*U[0,0]/az+v*U[1,0]/bz+q*U[2,0]/cz)*z;sv=(u*U[0,1]/az+v*U[1,1]/bz+q*U[2,1]/cz)*z
            hh,ww=t.shape[:2];c=t[np.clip((sv/16*hh)[m].astype(int),0,hh-1),np.clip((su/16*ww)[m].astype(int),0,ww-1)][:,:3]
            zb[y0:y1+1,x0:x1+1][m]=z[m];im[y0:y1+1,x0:x1+1][m]=c*np.array(tc)/255*s
    return Image.fromarray(np.clip(im,0,255).astype(np.uint8)).resize((W,H),Image.LANCZOS)
def ortho(W,H,sc): return lambda p:(W/2+p[0]*sc,H/2-p[1]*sc,100-p[2])
def persp(W,H,fov=70):
    f=H/2/math.tan(math.radians(fov/2));return lambda p:(W/2+p[0]/max(-p[2],1e-3)*f,H/2-p[1]/max(-p[2],1e-3)*f,-p[2])
def held(name,tint,extra=np.eye(4)):
    M=extra@T(.64,-.6,-.72)@R('y',45)@T(-1,3.6,3.5)@R('z',120)@R('x',200)@R('y',-135)@T(5.6,0,0)@T(-5/16,2/16,0)
    q=solid(M,(-3,4,-2),(1,10,2),(222,176,142))+solid(M,(-3.05,-2,-2.05),(1.05,4,2.05),(92,104,92))
    m=json.load(open(P(name,'models')+'.json'))['display']['thirdperson_righthand']
    I=display(M@R('x',-90)@R('y',180)@T(1/16,.125,-.625),m['translation'],m['rotation'],m['scale'][0])
    return q+quads(name,I,tint)[0]
if __name__=='__main__':
    W,H=800,450;t3='syrette:item/syringe_3d_t3';blue=(47,184,255);o=Image.new('RGB',(W*2,H*2+560),(236,238,236))
    o.paste(render(held(t3,blue),W,H,persp(W,H)),(0,0))
    a=1;st=1;ex=T(-.55*a,.12*a,-.15*a-.08*st)@R('z',28*a)
    op=t3+'_open' if RES=='res' else t3
    o.paste(render(held(op,blue,ex),W,H,persp(W,H)),(W,0))
    for i,(n,c) in enumerate(((t3,blue),(op,blue))):
        o.paste(render(quads(n,R('z',-90)@T(-.5,-.5,-.5),c)[0],W,H//2,ortho(W,H//2,750),(236,238,236)),(0,H+i*H//2))
    row=[('syrette:item/syringe_3d_'+t,c) for t,c in(('empty',(255,)*3),('t2',(216,58,58)),('t3',blue),('t4',(176,28,44)),('t5',(240,112,176)))]
    for i,(n,c) in enumerate(row): o.paste(render(quads(n,R('x',12)@R('y',-15)@T(-.5,-.5,-.5),c)[0],160,H,ortho(160,H,480),(236,238,236)),(W+i*160,H))
    b='syrette:block/injector_bench'
    o.paste(render(quads(b,R('x',28)@R('y',-147)@T(-.5,-.62,-.5))[0],W,560,ortho(W,560,330),(236,238,236)),(0,H*2))
    g=json.load(open(P(b,'models')+'.json')).get('display',{}).get('gui',{'rotation':[30,225,0],'translation':[0,0,0],'scale':[.625]*3})
    M=T(*[v/16 for v in g['translation']])@R('x',g['rotation'][0])@R('y',g['rotation'][1])@S(g['scale'][0])@T(-.5,-.5,-.5)
    o.paste(render(quads(b,M)[0],560,560,ortho(560,560,560),(139,139,139)),(W+100,H*2))
    o.save(OUT)
