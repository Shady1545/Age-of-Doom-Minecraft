"""Build the male R-G Doom rig from R-G v1.0 and the supplied HD v002 model."""
from pathlib import Path
import sys
import bpy
from mathutils import Vector, Matrix
import bmesh

root = Path.cwd()
D, C = bpy.data, bpy.context
s = C.scene
r = D.objects['R-G MC Rig v1.0']
r.name = 'AOD_RG_Doom'
for curve in list(r.animation_data.drivers):
    try:
        r.path_resolve(curve.data_path)
    except ValueError:
        r.animation_data.drivers.remove(curve)
for a in list(D.actions):
    if 'mixamo' in a.name or 'animation_pose' in a.name:
        D.actions.remove(a)
for b in r.pose.bones:
    if any(k in b.name.lower() for k in ('eye','lip','pupil','mouse','face')):
        b.bone.hide = True
# Keep the original driver targets while excluding the dummy and face.
for o in list(s.objects):
    if o.type=='MESH' and not o.name.startswith('WGT'):
        o.hide_render=True
        if o.name in C.view_layer.objects:
            o.hide_set(True)
        for f in list(o.animation_data.drivers) if o.animation_data else []:
            if f.data_path in ('hide_viewport','hide_render'):
                o.animation_data.drivers.remove(f)
        o.hide_render=True
r.data.bones['Hip'].hide=False
r.data.bones['Hip'].use_deform=True
r.data.bones['Chest'].use_deform=True
C.view_layer.objects.active=r
r.select_set(True)
bpy.ops.object.mode_set(mode='EDIT')
eb=r.data.edit_bones
cape=eb.new('Cape')
cape.head=(-3,0,11)
cape.tail=(-4,0,0)
cape.parent=eb['Chest']
bpy.ops.object.mode_set(mode='OBJECT')
C.view_layer.update()
# Load only the 38 supplied costume meshes, not the source scene or scripts.
with D.libraries.load(sys.argv[-1]) as (src,dst):
    dst.objects=[n for n in src.objects if n!='Zemin']
costume=D.collections.new('Doom HD • v002')
s.collection.children.link(costume)
texdir=root/'src/client/resources/assets/ageofdoom/textures/entity'
images=[]
for i in range(4):
    im=D.images.load(str(texdir/f'doom_{i}.png'))
    im.pack()
    im.filepath='//'+im.name
    images.append(im)
objects=[o for o in dst.objects if o and o.type=='MESH' and o.vertex_groups]
assert len(objects)==38, len(objects)
for o in objects:
    costume.objects.link(o)
C.view_layer.update()
for o in objects:
    part=o.vertex_groups[0].name
    objname=o.name
    o.modifiers.clear()
    mat=o.material_slots[0].material
    for node in mat.node_tree.nodes:
        if node.type=='TEX_IMAGE' and node.image:
            for idx,kind in enumerate(('Skin','Kask','Kumas','Aksesuar')):
                if node.image.name.startswith('Doom_'+kind+'_4096'):
                    node.image=images[idx]
                    mat.node_tree.nodes.active=node
    world=o.matrix_world.copy()
    o.parent=None
    o.matrix_world=Matrix.Identity(4)
    o.data.transform(Matrix.Scale(.061*16,4) @ world)
    o.vertex_groups.clear()
    if objname in ('Govde','Kol_Sag','Kol_Sol','Bacak_Sag','Bacak_Sol'):
        bm=bmesh.new()
        bm.from_mesh(o.data)
        center=18 if part=='body' else 17.95 if part.startswith('arm') else 6.5
        cuts=range(13,24) if part=='body' else [center-1,center,center+1]
        for z in cuts:
            bmesh.ops.bisect_plane(bm,geom=list(bm.verts)+list(bm.edges)+list(bm.faces),
                                   plane_co=(0,0,z*.061),plane_no=(0,0,1),dist=.000001)
        bm.to_mesh(o.data)
        bm.free()
    def assign(name,i,w=1.):
        if w>0:
            (o.vertex_groups.get(name) or o.vertex_groups.new(name=name)).add([i],w,'REPLACE')
    for v in o.data.vertices:
        z=v.co.z/.061
        if part=='head':
            assign('head',v.index)
        elif part=='body':
            if objname=='Govde':
                assign('bend',v.index)
            elif objname=='Pelerin':
                w=max(0,min(1,(22-z)/5))
                assign('Chest',v.index,1-w)
                assign('Cape',v.index,w)
            else:
                assign('Hip' if objname.startswith(('Kemer','Etek')) else 'Chest',v.index)
        else:
            side=part[-1].upper()
            arm=part.startswith('arm')
            limb=side+('_Arm' if arm else '_Leg')
            w=max(0,min(1,((17.95 if arm else 6.5)-z)/2+.5)) if objname.startswith(('Kol_','Bacak_')) else 1.
            assign(('DEF_' if arm else '')+limb,v.index,1-w)
            assign(limb+'_Bottom',v.index,w)
    o.modifiers.new('R-G • Doom','ARMATURE').object=r
    o.parent=r
    o.matrix_parent_inverse=r.matrix_world.inverted()
    o.hide_render=False
    o.hide_set(False)
    for v in o.data.vertices:
        assert abs(sum(g.weight for g in v.groups)-1)<1e-5
    o.data.update()
D.texts.new('R-G License.txt').write((root/'rigs/RG-LICENSE.txt').read_text('utf8'))
s.render.fps,s.frame_start,s.frame_end=20,1,60
s.frame_set(1)
bpy.ops.object.mode_set(mode='POSE')
bpy.ops.pose.select_all(action='DESELECT')
r.data.bones.active=r.data.bones['Chest']
for area in C.screen.areas:
    if area.type=='VIEW_3D':
        sp=area.spaces.active
        sp.shading.type='SOLID'
        sp.shading.color_type='TEXTURE'
        sp.region_3d.view_location=(0,0,1.03)
        sp.region_3d.view_distance=3.
        sp.region_3d.view_perspective='ORTHO'
        sp.region_3d.view_rotation=Vector((.42,-1,.16)).to_track_quat('Z','Y')
C.preferences.filepaths.save_version=0
bpy.ops.wm.save_as_mainfile(filepath=str(root/'rigs/AgeOfDoom-RG-Doom.blend'),compress=True)
