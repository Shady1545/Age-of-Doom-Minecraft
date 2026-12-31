"""Preview a short run, jump and landing. The template stays unanimated."""
from pathlib import Path
from math import pi, sin, cos, radians
import bpy

scene=bpy.context.scene
scene.frame_end=72
r=bpy.data.objects['AOD_Rig']
r['Profile']=1.
r.update_tag()
for frame in range(1,73):
    phase=(frame-1)*pi/6
    stride=min(1,(frame-1)/5,max(0,(33-frame)/6))
    jump=max(0.,1-((frame-41)/7)**2)
    land=max(0.,1-abs(frame-49)/4)
    pelvis=r.pose.bones['pelvis']
    pelvis.location=(0,(-.07+.045*cos(2*phase))*stride+.36*jump-.135*land,0)
    pelvis.keyframe_insert(data_path='location',frame=frame)
    def turn(name,x,y=0,z=0):
        p=r.pose.bones[name]
        p.rotation_euler=tuple(map(radians,(x,y,z)))
        p.keyframe_insert(data_path='rotation_euler',frame=frame)
    turn('waist',6*stride+11*land,6*sin(phase)*stride)
    turn('chest',5*stride+7*land,-13*sin(phase)*stride)
    turn('head',-9*stride-15*land)
    for side,sign in [('l',1),('r',-1)]:
        swing=sign*sin(phase)*stride
        turn('arm_'+side,31*swing-32*jump-25*land,0,-sign*(5+10*jump))
        turn('forearm_'+side,-52*stride-32*jump-20*land)
        turn('leg_'+side,-34*swing-15*stride-(26+sign*16)*jump-36*land,0,-sign*3)
        turn('shin_'+side,42*stride+30*swing+46*jump+72*land)
r.animation_data.action.name='AOD • Run and landing'
# Ground the supporting boot after FK rotations. Preserve the airborne arc.
for frame in range(1,73):
    scene.frame_set(frame)
    mesh=bpy.data.objects['AOD_Dummy'].evaluated_get(bpy.context.evaluated_depsgraph_get()).data
    desired=.36*max(0.,1-((frame-41)/7)**2)
    pelvis.location.y+=desired-min(v.co.z for v in mesh.vertices)
    pelvis.keyframe_insert(data_path='location',frame=frame)
scene.frame_set(1)
exec(compile(bpy.data.texts['Bake Motion.py'].as_string(),'Bake Motion.py','exec'),{'__name__':'__main__'})
bpy.context.preferences.filepaths.save_version=0
bpy.ops.wm.save_as_mainfile(filepath=str(Path(bpy.data.filepath).with_name('AgeOfDoom-Motion.blend')),compress=True)
