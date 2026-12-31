import bpy
from mathutils import Vector
scene=bpy.context.scene
rig=bpy.data.objects['AOD_Rig']
body=bpy.data.objects['AOD_Dummy']

def values(frame):
    rig.update_tag()
    scene.frame_set(frame)
    mesh=body.evaluated_get(bpy.context.evaluated_depsgraph_get()).data
    return ([v.co.copy() for v in mesh.vertices],
            [rig.pose.bones['spring_'+k].location.length*16 for k in ('chest','hips')])

def compare(a,b):
    return {i for i,(x,y) in enumerate(zip(a,b)) if (x-y).length>1e-6}

samples=[values(i) for i in range(1,73)]
peaks=[max(m[j] for _,m in samples) for j in (0,1)]
print('PEAKS',peaks,'END',samples[-1][1],'ground', [round(min(p.z for p in pts),3) for pts,m in samples[:54:3]])
assert .1<peaks[0]<=.289 and .1<peaks[1]<=.209
assert max(samples[-1][1])<.0001
rig['Motion']=0.
rest=values(48)[0]
rig['Motion']=1.
rig['Rigid_armor']=1.
assert not compare(rest, values(48)[0])
rig['Rigid_armor']=0.
active=[]
for part in ('chest','hips'):
    key='Motion_'+part
    rig[key]=0.
    changed=compare(samples[47][0],values(48)[0])
    assert changed and all(body.vertex_groups['spring_'+part].weight(i)>0 for i in changed)
    active.append(changed)
    rig[key]=.8
assert active[0].isdisjoint(active[1])
assert compare(rest,samples[47][0])==active[0]|active[1]
rig['Profile']=0.
male,steps=values(48)
assert max(steps)==0
rig['Motion']=0.
assert not compare(male,values(48)[0])
rig['Motion']=rig['Profile']=1.
rig.update_tag()
original=rig.animation_data.action
exec(compile(bpy.data.texts['Bake Motion.py'].as_string(),'Bake Motion.py','exec'),{'__name__':'__main__'})
assert rig.animation_data.action==original
assert not compare(samples[47][0],values(48)[0])
print('PASS: isolated mesh regions, profile, lock, repeat bake',list(map(len,active)))
