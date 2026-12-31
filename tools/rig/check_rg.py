import bpy
from math import sin, pi
D = bpy.data
s = bpy.context.scene
r = D.objects['AOD_RG_Female']
cache = D.objects['AOD_RG_Cache']
for side in ('L','R'):
    assert D.objects[side+'_Arm_Slim'].visible_get()
    assert not D.objects[side+'_Arm'].visible_get()
assert D.images['AOD Jade Scout'].packed_file
assert r.data.bones['bend'].bbone_segments == 16
for f in range(1,61):
    t = (f-1)*pi/10
    r.location.z = .732+.09*sin(t)
    r.location.y = .035*sin(t)
    r.keyframe_insert(data_path='location',frame=f)
    for name,angle in [('Hip',-.12),('Chest',.24)]:
        b=r.pose.bones[name]
        b.rotation_mode='XYZ'
        b.rotation_euler.x=angle*sin(t)
        b.keyframe_insert(data_path='rotation_euler',frame=f)
def run():
    exec(D.texts['Bake RG Motion.py'].as_string(),{'__name__':'__main__'})
    values=[]
    for f in range(1,61):
        s.frame_set(f)
        shapes = D.objects['Body'].data.shape_keys.key_blocks
        values.append([shapes[k].value for k in ('ChestZ','ChestY','HipZ','HipY')])
    return values
v=run()
assert v == run()
print('peak', [max(map(abs,axis)) for axis in zip(*v)])
for i,lim in [(0,.36),(2,.26)]:
    assert .001<max((row[i]**2+row[i+1]**2)**.5 for row in v)<=lim+.0001
s.frame_set(24)
for key in ('Motion','Rigid_armor'):
    r[key] = 1.-r[key]
    r.update_tag()
    bpy.context.view_layer.update()
    assert all(abs(D.objects[n].data.shape_keys.key_blocks[k].value)<1e-6 for n in ('Body','Body_Layer') for k in ('ChestZ','HipZ','ChestY','HipY'))
    r[key] = 1.-r[key]
    r.update_tag()
    bpy.context.view_layer.update()
assert max(abs(row[1]) for row in v)>.001
assert max(abs(row[3]) for row in v)>.001
print('RG QA OK')
