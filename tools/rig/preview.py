"""Two evaluated snapshots; does not write to the source rig."""
from pathlib import Path
import bpy
from mathutils import Vector, Matrix
from math import radians
sc=bpy.context.scene
r=bpy.data.objects['AOD_Rig']
body=bpy.data.objects['AOD_Dummy']
bpy.ops.object.mode_set(mode='OBJECT')
for profile,angle,x in [(0.,-22,-.86),(1.,26,.85)]:
    r['Profile']=profile
    for p in r.pose.bones:
        p.rotation_euler.zero()
    poses={'arm_r':(-24,0,-6),'forearm_r':(-74,0,0),'arm_l':(12,0,10),
           'forearm_l':(-22,0,0),'leg_r':(-12,0,-6),'leg_l':(4,0,6),
           'shin_r':(16,0,0),'waist':(5,4,0),'chest':(-9,-12,0),'head':(6,18,0)}
    if profile:
        poses={'arm_r':(16,0,-10),'forearm_r':(-53,0,0),'arm_l':(-52,0,5),
               'forearm_l':(-36,0,0),'leg_r':(5,0,-9),'shin_r':(18,0,0),'leg_l':(-45,0,7),
               'shin_l':(69,0,0),'waist':(9,-7,0),'chest':(7,13,0),'head':(-16,-17,0)}
    for name,angles in poses.items():
        r.pose.bones[name].rotation_euler=tuple(map(radians,(*angles[:2],-angles[2])))
    r.update_tag()
    bpy.context.view_layer.update()
    obj=body.evaluated_get(bpy.context.evaluated_depsgraph_get())
    me=bpy.data.meshes.new_from_object(obj)
    ob=bpy.data.objects.new('View',me)
    sc.collection.objects.link(ob)
    ob.location=(x,0,-min(v.co.z for v in me.vertices))
    ob.rotation_euler.z=radians(angle)
body.hide_render=True
def material(name,rgb):
    m=bpy.data.materials.new(name)
    m.diffuse_color=(*rgb,1)
    m.use_nodes=True
    m.node_tree.nodes.get('Principled BSDF').inputs['Base Color'].default_value=(*rgb,1)
    return m
floor=material('floor',(.028,.041,.062))
bpy.ops.mesh.primitive_plane_add(size=200)
bpy.context.object.data.materials.append(floor)
for x in (-.86,.85):
    bpy.ops.mesh.primitive_cylinder_add(vertices=64,radius=.755,depth=.09, location=(x,0,-.042))
    bpy.context.object.data.materials.append(material('base',(.078,.114,.151)))
    bpy.context.object.modifiers.new('lip','BEVEL').width=.016
sc.world=bpy.data.worlds.new("Studio")
sc.world.color=(.28,.35,.46)
for loc,power,col,size in [((-3,-4,5),275,(.93,1,1),4),((3,-1,4),210,(.74,.86,1),3),((1,3,3),230,(.32,1,.83),2)]:
    bpy.ops.object.light_add(type='AREA',location=loc)
    light=bpy.context.object
    light.data.energy=power
    light.data.color=col
    light.data.shape='DISK'
    light.data.size=size
    light.rotation_euler=(Vector((0,0,1))-light.location).to_track_quat('-Z','Y').to_euler()
bpy.ops.object.camera_add(location=(0,-7,2.95))
cam=bpy.context.object
cam.rotation_euler=(Vector((0,0,.94))-cam.location).to_track_quat('-Z','Y').to_euler()
cam.data.type='ORTHO'
cam.data.ortho_scale=3.67
sc.camera=cam
sc.render.engine='CYCLES'
sc.cycles.samples=8
sc.cycles.use_denoising=True
sc.render.resolution_x=960
sc.render.resolution_y=680
sc.render.resolution_percentage=100
sc.render.filepath=str(Path(bpy.data.filepath).with_name('Profiles.png'))
bpy.ops.render.render(write_still=True)
