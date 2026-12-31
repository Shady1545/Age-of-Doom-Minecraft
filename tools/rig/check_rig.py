import bpy
from mathutils import Vector,Matrix
r=bpy.data.objects['AOD_Rig']
pb=r.pose.bones
def update():
    r.update_tag()
    bpy.context.view_layer.update()
for profile in (0.,1.):
    r['Profile']=profile
    update()
    assert abs(pb['arm_l'].head.x - (5-.5*profile)/16)<1e-5
    assert bpy.data.objects['AOD_Dummy'].data.shape_keys.key_blocks[1].value==profile
    print('profile',profile,pb['arm_l'].head[:],bpy.data.objects['AOD_Dummy'].data.shape_keys.key_blocks[1].value)
    for s in ('l','r'):
        for k,child,y in [('arm','forearm',1),('leg','shin',-1)]:
            key=k+'_'+s
            ctrl=pb['ik_'+key]
            upper=pb[key]
            lower=pb[child+'_'+s]
            print("start",key,tuple(ctrl.head),tuple(lower.tail))
            dest=Vector((upper.head.x,0,lower.tail.z+.18))
            ctrl.matrix=Matrix.Translation(dest-ctrl.head)@ctrl.matrix
            r['IK_'+key]=1.
            update()
            assert y*lower.head.y > .12 and (dest-lower.tail).length < .001, key
            print(key,'joint',tuple(round(x,3) for x in lower.head),'error',round((dest-lower.tail).length,5),'pole',y*lower.head.y)
            r['IK_'+key]=0.
            ctrl.matrix_basis=Matrix.Identity(4)
            update()

    from math import radians
    import math
    for name in ('waist','chest'):
        pb[name].rotation_euler.x=radians(20)
        update()
    assert abs((pb['chest'].matrix @ pb['chest'].bone.matrix_local.inverted()).to_quaternion().angle-radians(40))<.001
    for name in ('waist','chest'):
        pb[name].rotation_euler.zero()
    for s in ('r','l'):
        pb['forearm_'+s].rotation_euler.x=radians(-90)
        pb['shin_'+s].rotation_euler.x=radians(90)
    update()
    assert pb['forearm_l'].tail.y<-.34 and pb['shin_r'].tail.y>.34
    obj=bpy.data.objects['AOD_Dummy'].evaluated_get(bpy.context.evaluated_depsgraph_get())
    assert all(math.isfinite(v.co.length) for v in obj.data.vertices)
    for p in pb:
        p.rotation_euler.zero()
    update()
for owner in (r,bpy.data.objects['AOD_Dummy'].data.shape_keys):
    assert all(f.driver.is_valid for f in owner.animation_data.drivers)
print('AOD PASS: both profiles, FK, IK, hinge directions, two spine joints, drivers')
