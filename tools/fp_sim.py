"""1인칭 주사 모션 시뮬레이터: 게임과 같은 PoseStack 순서로 팔·펜을 2D 화면에 그려 봄(화면을 못 볼 때 자세 맞추기용).
실행: python3 tools/fp_sim.py → /tmp/pen_seq.png. 숫자는 client/ClientSetup.java의 ARM_ANG·ARM_SX·ARM_SY·PEN_SCALE과 같게 유지"""
import os
import numpy as np, math, json, sys
from PIL import Image, ImageDraw
W,H=1280,684; FOV=70; ASP=W/H
def T(x,y,z):
    m=np.eye(4); m[:3,3]=[x,y,z]; return m
def R(axis,deg):
    a=math.radians(deg); c,s=math.cos(a),math.sin(a); m=np.eye(4)
    if axis=='x': m[1,1]=c;m[1,2]=-s;m[2,1]=s;m[2,2]=c
    if axis=='y': m[0,0]=c;m[0,2]=s;m[2,0]=-s;m[2,2]=c
    if axis=='z': m[0,0]=c;m[0,1]=-s;m[1,0]=s;m[1,1]=c
    return m
def S(k): m=np.eye(4); m[0,0]=m[1,1]=m[2,2]=k; return m
def proj(p):
    x,y,z=p[:3]; t=math.tan(math.radians(FOV/2))
    return ((x/(-z*t*ASP)+1)/2*W, (1-y/(-z*t))/2*H, z)
def box_faces(M,frm,to,col):
    xs=(frm[0],to[0]);ys=(frm[1],to[1]);zs=(frm[2],to[2]); out=[]
    corners=lambda pts:[M@np.array([*p,1]) for p in pts]
    qs=[[(x,y,z) for (y,z) in [(ys[0],zs[0]),(ys[1],zs[0]),(ys[1],zs[1]),(ys[0],zs[1])]] for x in xs]+\
       [[(x,y,z) for (x,z) in [(xs[0],zs[0]),(xs[1],zs[0]),(xs[1],zs[1]),(xs[0],zs[1])]] for y in ys]+\
       [[(x,y,z) for (x,y) in [(xs[0],ys[0]),(xs[1],ys[0]),(xs[1],ys[1]),(xs[0],ys[1])]] for z in zs]
    for q in qs:
        c=corners(q)
        if any(p[2]>-0.05 for p in c): continue
        pr=[proj(p) for p in c]
        out.append((sum(p[2] for p in c)/4,[(p[0],p[1]) for p in pr],col))
    return out
def seg(t,a,b): return min(1,max(0,(t-a)/(b-a)))
def ease(t): return t*t*(3-2*t)
def arm_M(prog,f=-1):
    a=ease(seg(prog,0,0.3))
    M=R('z',f*38*a)@T(f*(0.64-0.10*a),-0.6-0.7*(1-a)+0.02*a,-0.72)@R('y',f*45)@R('x',-12*a)@T(f*-1,3.6,3.5)@R('z',f*120)@R('x',200)@R('y',f*-135)@T(f*5.6,0,0)
    # left arm pivot (5,2,0)/16, box (-1,-2,-2)-(3,10,2)/16
    return M@T(5/16,2/16,0)
def item_base_020(prog,side=1):
    move=ease(seg(prog,0.2,0.6)); jab=ease(seg(prog,0.6,0.72)); press=seg(prog,0.72,1)
    M=T(side*0.56,-0.52,-0.72)@T(-side*0.5*move,0.06*move,0.02*move)@R('z',side*55*move)@R('x',-20*move)
    d=0.10*jab+0.02*press
    M=M@T(-side*0.64*d,0.77*d,-0.15*d)
    return M
def display(M,tr,rot,sc):
    return M@T(tr[0]/16,tr[1]/16,tr[2]/16)@R('x',rot[0])@R('y',rot[1])@R('z',rot[2])@S(sc)@T(-0.5,-0.5,-0.5)
def draw(faces,path,bg=(40,44,52)):
    img=Image.new("RGB",(W,H),bg); d=ImageDraw.Draw(img,"RGBA")
    for z,poly,c in sorted(faces,key=lambda a:a[0]): d.polygon(poly,fill=c,outline=(0,0,0,120))
    d.line([(W/2-8,H/2),(W/2+8,H/2)],fill=(255,255,255)); d.line([(W/2,H/2-8),(W/2,H/2+8)],fill=(255,255,255))
    img.save(path)
def model_faces(M,modelpath,tint=(216,58,58)):
    m=json.load(open(modelpath)); out=[]
    for e in m["elements"]:
        f=[v/16 for v in e["from"]]; t=[v/16 for v in e["to"]]
        fc=list(e["faces"].values())[0]; uv=fc["uv"]
        col={ (0.5,0.5):(214,238,248,90),(4.5,0.5):tint+(255,),(8.5,0.5):(186,192,200,255),(12.5,0.5):(36,36,42,255),
              (0.5,4.5):(78,86,96,255),(4.5,4.5):(210,214,220,255),(8.5,8.5):(232,236,242,255)}.get((uv[0],uv[1]),(60,130,210,255))
        out+=box_faces(M,f,t,col)
    return out
import numpy as np, math
ANG,SX,SY=70,0.25,-0.5
K=0.6
def armM(a,f=-1):
    return T(-f*SX*a, SY*a-0.7*(1-a),0)@R('z',f*ANG*a)@T(f*0.64,-0.6,-0.72)@R('y',f*45)@T(f*-1,3.6,3.5)@R('z',f*120)@R('x',200)@R('y',f*-135)@T(f*5.6,0,0)
def rot_to(a,b):
    a=a/np.linalg.norm(a); b=b/np.linalg.norm(b); v=np.cross(a,b); c=np.dot(a,b)
    if np.linalg.norm(v)<1e-6: return np.eye(4)
    vx=np.array([[0,-v[2],v[1]],[v[2],0,-v[0]],[-v[1],v[0],0]]); Rm=np.eye(3)+vx+vx@vx*(1/(1+c))
    m=np.eye(4); m[:3,:3]=Rm; return m
def slerp_mat(R0,R1,t):
    from scipy.spatial.transform import Rotation as Ro, Slerp
    r=Ro.from_matrix(np.stack([R0[:3,:3],R1[:3,:3]])); s=Slerp([0,1],r)(t).as_matrix(); m=np.eye(4); m[:3,:3]=s; return m
def frame(prog,f=-1):
    side=-f
    a=ease(seg(prog,0,0.3)); m=ease(seg(prog,0.15,0.5)); c=ease(seg(prog,0.5,0.6))
    A=armM(a,f)
    Pl=np.array([(5+3)/16 if f==-1 else (-5-3)/16, (2+5)/16, 0, 1]); Nl=np.array([-f,0,0,0])
    P=(A@Pl)[:3]; N=(A@Nl)[:3]; N/=np.linalg.norm(N)
    Rs=R("x",-15)@R("z",side*20)
    St=np.array([side*(0.56+1/16),-0.52-2.5/16,-0.72])+Rs[:3,:3]@np.array([0,9/16*0.75,0])
    Rc=rot_to(np.array([0,1,0]),-N)
    tip=St*(1-m)+(P+N*0.10)*m - N*0.11*c
    Rr=slerp_mat(Rs,Rc,m)
    pen=T(*tip)@Rr@S(K)@T(0,-9/16,0)@T(-0.5,-0.5,-0.5)
    F=box_faces(A@T(5/16 if f==-1 else -5/16,2/16,0),(-1/16 if f==-1 else -3/16,-2/16,-2/16),(3/16 if f==-1 else 1/16,10/16,2/16),(30,110,140,255))
    F+=model_faces(pen,os.path.join(os.path.dirname(__file__),"..","res")+"/assets/syrette/models/item/syringe_3d_t3.json")
    return F
if __name__=="__main__":
    from PIL import Image
    ps=[0.0,0.2,0.4,0.55,0.7,1.0]; tiles=[]
    for i,p in enumerate(ps):
        draw(frame(p),f"/tmp/p{i}.png"); tiles.append(Image.open(f"/tmp/p{i}.png").resize((427,228)))
    s=Image.new('RGB',(427*3+10,228*2+5),(255,255,255))
    for i,t in enumerate(tiles): s.paste(t,((i%3)*432,(i//3)*233))
    s.save('/tmp/pen_seq.png')
