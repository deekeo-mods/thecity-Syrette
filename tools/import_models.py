"""새 주사기·조제대 모델(tools/model_src) → 게임 파일. 저장소 맨 위에서: python3 tools/import_models.py
주사기 bbmodel(베드락) → 자바 아이템 모델: 뚜껑 닫힘(syringe_3d_*) + 뚜껑 없음(syringe_3d_*_open, 주사하는 동안).
종류 색 = tintindex 1(ClientSetup 색), 티어 색 = 텍스처에 미리 칠함."""
import json,glob,os
from PIL import Image
A='res/assets/syrette/'; S='tools/model_src/'
W=lambda p,d:(os.makedirs(os.path.dirname(p),exist_ok=True),open(p,'w',encoding='utf-8').write(json.dumps(d,ensure_ascii=False,indent=1)+'\n'))
bb=json.load(open(S+'syrette_pen.bbmodel',encoding='utf-8'))
els={e['uuid']:e for e in bb['elements']}
grp={g['uuid']:g for g in bb.get('groups',[])}
parts={}
def walk(n,name):
    if isinstance(n,str): parts.setdefault(name,[]).append(els[n]); return
    nm=n.get('name') or grp[n['uuid']]['name']
    for c in n.get('children',[]): walk(c,nm)
for n in bb['outliner']: walk(n,None)
TW,TH=bb['resolution']['width'],bb['resolution']['height']
OY=4.8  # 몸통 가운데(y 3.2)가 모델 가운데(8,8,8)
r=lambda v:round(v,5)
def conv(e,tex,tint,off=(8,OY,8),TW=TW,TH=TH):
    o={'from':[r(a+b) for a,b in zip(e['from'],off)],'to':[r(a+b) for a,b in zip(e['to'],off)]}
    rot=[(ax,a) for ax,a in zip('xyz',e.get('rotation',[0,0,0])) if abs(a)>1e-6]
    assert len(rot)<=1,e
    if rot:
        assert rot[0][1]%22.5==0 and abs(rot[0][1])<=45
        o['rotation']={'angle':rot[0][1],'axis':rot[0][0],'origin':[r(a+b) for a,b in zip(e['origin'],off)]}
    f={}
    for k,v in e['faces'].items():
        if v.get('texture') is None: continue
        u=v['uv'];d={'uv':[r(u[0]*16/TW),r(u[1]*16/TH),r(u[2]*16/TW),r(u[3]*16/TH)],'texture':tex}
        if v.get('rotation'): d['rotation']=v['rotation']
        if tint is not None: d['tintindex']=tint
        f[k]=d
    o['faces']=f; return o
DISP=json.load(open('tools/model_src/pen_display.json'))
def model(tier,cap):
    E=[]
    for n in ('body','needle','tint_tier','button_tint_type','liquid_tint_type')+(('cap_tint_type','cap_dark') if cap else ()):
        if tier=='empty' and n=='liquid_tint_type': continue
        tinted=n.endswith('tint_type')
        tex='#tier' if n=='tint_tier' or (tinted and tier=='empty') else '#pen'
        for e in parts[n]: E.append(conv(e,tex,1 if tinted and tier!='empty' else None))
    return {'credit':'Syrette (tools/import_models.py)','gui_light':'front','textures':{'pen':'syrette:item/syringe_pen','tier':f'syrette:item/syringe_pen_{tier}','particle':'syrette:item/syringe_pen_'+tier},'elements':E,'display':DISP}
base=Image.open(S+'syrette_pen.png').convert('RGBA')
base.save(A+'textures/item/syringe_pen.png')
TC={'empty':(150,156,166),'t2':(70,205,105),'t3':(55,150,255),'t4':(255,150,30),'t5':(190,90,255)}
for t,c in TC.items():
    ch=[b.point(lambda v,m=m:v*m//255) for b,m in zip(base.split()[:3],c)]
    Image.merge('RGBA',ch+[base.split()[3]]).save(A+f'textures/item/syringe_pen_{t}.png')
    W(A+f'models/item/syringe_3d_{t}.json',model(t,True))
    if t!='empty': W(A+f'models/item/syringe_3d_{t}_open.json',model(t,False))
# 주사하는 동안 = 뚜껑 없는 모델 (syrette:injecting, ClientSetup)
for p in sorted(glob.glob(A+'models/item/*_injector.json')):
    n=os.path.basename(p)[:-5]; d=json.load(open(p,encoding='utf-8')); d.pop('overrides',None)
    b=d['base']['parent']; o=json.loads(json.dumps(d)); o['base']['parent']=b+'_open'
    W(A+f'models/item/open/{n}.json',o)
    d['overrides']=[{'predicate':{'syrette:injecting':1},'model':f'syrette:item/open/{n}'}]; W(p,d)
# 조제대
d=json.load(open(S+'syrette_bench.json',encoding='utf-8')); d['textures']={k:'syrette:block/injector_bench' for k in d['textures']}; d.pop('groups',None)
W(A+'models/block/injector_bench.json',d); Image.open(S+'syrette_bench.png').save(A+'textures/block/injector_bench.png')
print({k:len(v) for k,v in parts.items()})
# 주사기 케이스(0.9.6): 손에 든·바닥 = 닫힌 3D 모델, 인벤토리·액자 = 평면 그림. 그림은 1인칭 케이스(client/PenPlayer)와 같이 씀
CASE_DISP=json.load(open(S+'case_display.json'))
for size,item in (('large','large_injector_case'),('small','injector_case')):
    c=json.load(open(S+f'syrette_case_{size}.bbmodel',encoding='utf-8')); t=f'syrette:item/injector_case_3d_{size}'
    Image.open(S+f'syrette_case_{size}.png').convert('RGBA').save(A+f'textures/item/injector_case_3d_{size}.png')
    E=[conv(e,'#case',None,(8,5.75,8),c['resolution']['width'],c['resolution']['height']) for e in c['elements']]
    W(A+f'models/item/case_3d_{size}.json',{'credit':'Syrette (tools/import_models.py)','gui_light':'front','textures':{'case':t,'particle':t},'elements':E,'display':CASE_DISP})
    W(A+f'models/item/icon/{item}.json',{'parent':'minecraft:item/generated','textures':{'layer0':f'syrette:item/{item}'}})
    W(A+f'models/item/{item}.json',{'loader':'neoforge:separate_transforms','gui_light':'front','base':{'parent':f'syrette:item/case_3d_{size}'},
        'perspectives':{k:{'parent':f'syrette:item/icon/{item}'} for k in ('gui','fixed')}})
# 1인칭 애니메이션(client/PenPlayer): 모델·동작 그대로 복사
for a,b in (('syrette_pen.geo.json','pen.geo.json'),('syrette_pen.animation.json','pen.animation.json'),('syrette_case_large.geo.json','case_large.geo.json'),('syrette_case_small.geo.json','case_small.geo.json')):
    json.dump(json.load(open(S+a,encoding='utf-8')),open(A+'syrette_anim/'+b,'w',encoding='utf-8'),separators=(',',':'))
