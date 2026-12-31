"""Retarget existing Quaternius Standard clips to Doom and export their FK samples."""
import bpy
import math
import struct
import sys
from pathlib import Path
from mathutils import Vector

D,C = bpy.data,bpy.context
base = Path.cwd()
source = Path(sys.argv[-1]).resolve()
template = D.filepath
bpy.ops.wm.read_factory_settings(use_empty=True)
s = C.scene
s.render.fps = 30
bpy.ops.import_scene.gltf(filepath=str(source))
a = next(x for x in C.selected_objects if x.type=='ARMATURE')
a.animation_data.use_nla = False
names = ('Idle_Loop','Walk_Loop','Sprint_Loop')
limbs = [('R',True),('L',True),('R',False),('L',False)]


def angles(side, arm):
    def point(n):
        return a.matrix_world @ a.pose.bones['DEF-'+n+'.'+side].head
    u,m,t = map(point, ('upper_arm','forearm','hand') if arm else ('thigh','shin','foot'))
    v = (m-u).normalized()
    lower = (t-m).normalized()
    pitch = math.atan2(v.y,-v.z)
    spread = math.asin(v.x)
    # R-G has one hinge and the armored boot includes the foot.
    # Match the wrist/sole direction, keeping the source upper segment.
    if arm:
        bend = -min(v.angle(lower),2.)
        spread = max(-.105,min(.105,spread))  # clearance under the mantle
    else:
        sole = (t+point('toe'))*.5
        delta = (sole-m).normalized()
        bend = max(0,min(math.atan2(delta.y,-delta.z)-pitch,math.radians(100)))
        # The thigh and shin are both shorter relative to the torso on R-G.
        pitch *= .82
        bend *= .82
    return pitch,spread,bend


clips = {}
for name in names:
    ac = D.actions[name]
    a.animation_data.action = ac
    a.animation_data.action_slot = ac.slots[0]
    frames = []
    for i in range(int(ac.frame_range[1])):
        s.frame_set(i)
        frames.append([x for pair in limbs for x in angles(*pair)])
    clips[name] = frames

bpy.ops.wm.open_mainfile(filepath=template,load_ui=False,use_scripts=False)
s = C.scene
s.render.fps = 30
r = D.objects['AOD_RG_Doom']
# Static garment clearance for the three clips.
cape = r.pose.bones['Cape']
cape.rotation_mode = 'XYZ'
cape.rotation_euler.z = math.radians(18)
ad = r.animation_data_create()
rest = r.location.copy()
out = base/'src/client/resources/assets/ageofdoom/doom_rg.clips'
with out.open('wb') as stream:
    stream.write(b'RG01')
    for name,frames in clips.items():
        action = D.actions.new('Quaternius • '+name)
        action.use_fake_user = True
        ad.action = action
        stream.write(struct.pack('>i',len(frames)))
        for f,row in enumerate(frames+[frames[0]],1):
            s.frame_set(f)
            r.location = rest
            for j,(side,arm) in enumerate(limbs):
                pitch,spread,bend = row[j*3:j*3+3]
                limb = side+('_Arm' if arm else '_Leg')
                for bone,xyz in [(limb,(pitch,0,-spread)),(limb+'_Bottom',(bend,0,0))]:
                    b = r.pose.bones[bone]
                    b.rotation_mode = 'XYZ'
                    b.rotation_euler = xyz
                    b.keyframe_insert(data_path='rotation_euler', frame=f)
            C.view_layer.update()
            graph = C.evaluated_depsgraph_get()
            boots = [D.objects['Bot_'+side].evaluated_get(graph) for side in ('Sag','Sol')]
            floor = min((o.matrix_world@v.co).z for o in boots for v in o.data.vertices)
            r.location.z -= floor
            r.keyframe_insert(data_path='location',frame=f)
            if f <= len(frames):
                stream.write(struct.pack('>13f',*row,floor/.061/16))
        for fc in action.layers[0].strips[0].channelbags[0].fcurves:
            fc.modifiers.new('CYCLES')
            for key in fc.keyframe_points:
                key.interpolation = 'LINEAR'
        print(name,len(frames))
ad.action = D.actions['Quaternius • Walk_Loop']
s.frame_start,s.frame_end = 1,len(clips['Walk_Loop'])
s.frame_set(1)
C.preferences.filepaths.save_version = 0
bpy.ops.wm.save_as_mainfile(filepath=str(base/'rigs/Doom-Movement.blend'),compress=True)
