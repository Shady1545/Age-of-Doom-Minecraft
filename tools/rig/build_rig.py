"""Blender 5.3, factory startup. Build a shared 32-pixel character rig, Z up, front -Y."""
from pathlib import Path
from math import radians, sin, cos, pi
import bpy
from mathutils import Vector

base = Path(__file__).resolve().parents[2]
bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene
scene.render.fps = 20
scene.frame_end = 60
scene.unit_settings.system = 'NONE'
asset = bpy.data.collections.new("AOD · Character")
scene.collection.children.link(asset)
widgets = bpy.data.collections.new("AOD · Shapes")
scene.collection.children.link(widgets)
widgets.hide_render = widgets.hide_viewport = True
data = bpy.data.armatures.new("AOD • Shared v1")
rig = bpy.data.objects.new("AOD_Rig", data)
asset.objects.link(rig)
rig.show_in_front = True
data.display_type = 'STICK'
bpy.context.view_layer.objects.active = rig
rig.select_set(True)
groups = {g:data.collections.new(g) for g in ['Body','FK','IK','Cape','Mechanism']}
groups['Mechanism'].is_visible = False
groups['Secondary']=data.collections.new('Secondary')
groups['Secondary'].is_visible=False
cache=bpy.data.objects.new('AOD_MotionCache',None)
asset.objects.link(cache)
cache.empty_display_size=.001
cache.hide_select=True
bpy.ops.object.mode_set(mode='EDIT')
def v(*p):
    return Vector(p)/16

shapes = {}
def bone(name, start, end, parent, group, size=None, offset=(0,0,0)):
    b = data.edit_bones.new(name)
    b.head, b.tail = v(*start), v(*end)
    if parent:
        b.parent = data.edit_bones[parent]
    b.use_deform = group not in ('Mechanism','IK') and name!='root'
    groups[group].assign(b)
    if size:
        shapes[name]=(size,offset,group)
    return b

bone('root',(0,0,0),(0,0,2),None,'Body',(10,0,8))
bone('pelvis',(0,0,12),(0,0,16),'root','Body',(4.45,0,2.6),(0,1,0))
bone('waist',(0,0,16),(0,0,20),'pelvis','Body',(4.45,0,2.6),(0,1,0))
bone('chest',(0,0,20),(0,0,24),'waist','Body',(4.45,0,2.6),(0,1,0))
bone('head',(0,0,24),(0,0,32),'chest','Body',(4.6,0,4.6),(0,8.35,0))
bone('cape',(0,2.2,23),(0,3.7,9),'chest','Cape',(3.7,0,.5),(0,13,0))
bone('spring_chest',(0,-2,21),(0,-2,22),'chest','Secondary')
bone('spring_hips',(0,2,13),(0,2,14),'pelvis','Secondary')
for suffix, sign in [('l',1),('r',-1)]:
    x=sign*5
    bone('shoulder_'+suffix,(x,0,22),(x,0,23),'chest','Mechanism')
    for limb,lo,c,z,j,tip,pole in [('arm','forearm',x,22,18,12,9), ('leg','shin',sign*1.9,12,6,0,-9)]:
        tag=limb+'_'+suffix
        parent='shoulder_'+suffix if limb=='arm' else 'pelvis'
        off=sign if limb=='arm' else sign*.1
        joint=(c,.025 if limb=="arm" else -.025,j)
        bone(tag,(c,0,z),joint,parent,'FK',(2.13,0,2.18),(off,1.5,0))
        child=bone(lo+'_'+suffix,joint,(c,0,tip),tag,'FK',(2.13,0,2.18),(off,3.7,0))
        child.use_connect=True
        anchor='root'
        if limb=='arm':
            anchor='target_base_'+suffix
            bone(anchor,(0,0,0),(0,0,1),'root','Mechanism')
        bone('ik_'+tag,(c,0,tip),(c,0,tip+1),anchor,'IK',(2.4,.66,2.4),(off,0,0))
        bone('pole_'+tag,(c,pole,j),(c,pole,j+1),anchor,'IK',(1,1,1))
bpy.ops.object.mode_set(mode='POSE')
def prop(k,value,low,high,desc):
    rig[k]=value
    rig.id_properties_ui(k).update(min=low,max=high,description=desc,default=value)

def drive(owner,path,idx,key,expr='v'):
    fc=owner.driver_add(path,idx) if idx is not None else owner.driver_add(path)
    d=fc.driver
    var=d.variables.new()
    var.name='v'
    var.type='SINGLE_PROP'
    var.targets[0].id=rig
    var.targets[0].data_path='["'+key+'"]'
    d.expression=expr

prop('Profile',0.,0.,1.,'0 = Erkek (4 px), 1 = Kadın (3 px)')
prop('Height',1.,.75,1.4,'Uniform overall scale')
prop('Motion',1.,0.,1.,'Secondary motion level')
prop('Rigid_armor',0.,0.,1.,'1 = lock both springs')
prop('Mass',1.,.5,2.,'Effective mass, bake again after editing')
prop('Stiffness',1.,.5,2.,'Spring stiffness, bake again after editing')
prop('Damping',.59,.35,1.,'Damping ratio, bake again after editing')
for region in ('chest','hips'):
    prop('Motion_'+region,.8,0.,1.,'Independent local motion level')
    for axis in range(3):
        name=region+str(axis)
        cache[name]=0.
        d=rig.pose.bones['spring_'+region].driver_add('location',axis).driver
        for varname,obj,key in [('disp',cache,name),('profile',rig,'Profile'),('gain',rig,'Motion'),
                                ('localgain',rig,'Motion_'+region),('armor',rig,'Rigid_armor')]:
            var=d.variables.new()
            var.name=varname
            var.type='SINGLE_PROP'
            var.targets[0].id=obj
            var.targets[0].data_path='["'+key+'"]'
        d.expression='disp*profile*gain*localgain*(1-armor)'
for axis in range(3):
    drive(rig,'scale',axis,'Height')
for suffix,sign in [('l',1),('r',-1)]:
    drive(rig.pose.bones['target_base_'+suffix],'location',0,'Profile',str(-sign/32)+'*v')
    drive(rig.pose.bones['shoulder_'+suffix],'location',0,'Profile',str(-sign/32)+'*v')
    for limb,lower in [('arm','forearm'),('leg','shin')]:
        tag=limb+'_'+suffix
        key='IK_'+tag
        prop(key,0.,0.,1.,'0 = FK, 1 = IK')
        p=rig.pose.bones[lower+'_'+suffix]
        p.lock_ik_y=p.lock_ik_z=True
        p.lock_rotation=(False,True,True)
        ik=p.constraints.new('IK')
        ik.target=ik.pole_target=rig
        ik.subtarget='ik_'+tag
        ik.pole_subtarget='pole_'+tag
        ik.chain_count=2
        ik.use_stretch=False
        ik.pole_angle=radians(90 if limb=='arm' else -90)
        drive(ik,'influence',None,key)

def widget(name,size,offset):
    a,b,c=size
    if b==0:
        pts=[(a*cos(t*pi/12),0,c*sin(t*pi/12)) for t in range(24)]
        lines=[(t,(t+1)%24) for t in range(24)]
    else:
        pts=[(i*a,j*b,k*c) for i in (-1,1) for j in (-1,1) for k in (-1,1)]
        lines=[(i,i^k) for k in (1,2,4) for i in range(8) if not i&k]
    me=bpy.data.meshes.new(name)
    me.from_pydata([(Vector(p)+Vector(offset))/16 for p in pts],lines,[])
    ob=bpy.data.objects.new('WGT_'+name,me)
    widgets.objects.link(ob)
    return ob

for p in rig.pose.bones:
    p.rotation_mode='XYZ'
    if p.name not in shapes:
        continue
    size,offset,g=shapes[p.name]
    p.custom_shape=widget(p.name,size,offset)
    p.use_custom_shape_bone_size=False
    p.lock_scale=(True,)*3
    if g!='IK' and p.name not in ('root','pelvis'):
        p.lock_location=(True,)*3
    if g=='IK':
        p.lock_rotation=(True,)*3
    p.color.palette='CUSTOM'
    color=p.color.custom
    color.normal={'Body':(.18,.95,.64),'Cape':(.8,.42,1),'IK':(1,.71,.14),'FK':(.2,.69,1) if p.name.endswith('_l') else (1,.31,.25)}[g]
    color.select=(1,1,.6)
    color.active=(1,1,1)
bpy.ops.object.mode_set(mode='OBJECT')
groups['IK'].is_visible=False
groups['Cape'].is_visible=False

# Continuous chamfered sections, with narrow weighted bands at the hinges.
palette={'Carbon':(.025,.043,.065),'Steel':(.16,.23,.28),'Edge':(.43,.56,.59),
         'Jade':(.018,.27,.19),'Light':(.13,.86,.52),'Brass':(.86,.49,.12),'Glass':(.006,.018,.03)}
verts=[]; slim=[]; faces=[]; mats=[]; weights=[]
def face(ids,mat):
    faces.append(ids)
    mats.append(list(palette).index(mat))

def section(x,sx,rows,joints,default):
    previous=None
    for z,width,depth,sw,sd,color in rows:
        a=width/2; b=depth/2
        cut=.24
        ring=[]
        w={default:1.}
        for height,below,above in joints:
            if z>=height-.95:
                t=min(1.,max(0.,(z-height+.95)/1.9))
                w={below:1-t,above:t}
        for dx,dy in [(-a+cut,-b),(a-cut,-b),(a,-b+cut),(a,b-cut),(a-cut,b),(-a+cut,b),(-a,b-cut),(-a,-b+cut)]:
            ring.append(len(verts))
            verts.append(v(x+dx,dy,z))
            slim.append(v(sx+dx*sw/width,dy*sd/depth,z))
            local=w.copy()
            if default=='pelvis':
                # Transfer only the surface under the flexible panels, never the spine.
                front=dy<0
                parent,spring,center,radius=('chest','spring_chest',21.32,2.25) if front else ('pelvis','spring_hips',13.45,1.73)
                falloff=max(0.,1-abs(z-center)/radius)
                amount=falloff*local.get(parent,0.)*(.94 if abs(dx)<a else .46)
                if amount:
                    local[parent]-=amount
                    local[spring]=amount
                    slim[-1].y+=(-.52 if front else .43)*amount/16
            weights.append(local)
        if previous:
            for i in range(8):
                m=color
                if color=='Glass' and i>1 and i<7:
                    m='Carbon'
                k=(i+1)%8
                face([previous[i],previous[k],ring[k],ring[i]],m)
        else:
            for i in range(1,7): face([ring[0],ring[i+1],ring[i]],color)
        previous=ring
    for i in range(1,7): face([ring[0],ring[i],ring[i+1]],rows[-1][-1])

def rings(rows):
    return [(z,w,d,w,d,c) for z,w,d,c in rows]
section(0,0,rings([(23.74,7.4,7.4,'Carbon'),(24.39,7.96,7.96,'Steel'),
    (26.6,7.96,7.96,'Steel'),(26.78,7.96,7.96,'Brass'),(28.95,7.96,7.96,'Glass'),
    (29.22,7.96,7.96,'Edge'),(31.68,7.96,7.96,'Carbon'),(32,7.32,7.32,'Steel')]),[],'head')
section(0,0,[
    (12.02,7.65,3.77,7.6,3.77,'Carbon'),(13,7.92,4,7.7,3.94,'Steel'),
    (13.3,7.92,4,7.6,3.91,'Brass'),(14,7.81,3.95,7.21,3.84,'Carbon'),
    (15,7.72,3.92,6.73,3.63,'Jade'),(16,7.62,3.75,6.42,3.47,'Jade'),
    (17,7.72,3.91,6.55,3.52,'Jade'),(18,7.74,3.92,6.76,3.64,'Steel'),
    (19,7.78,3.9,7.02,3.78,'Jade'),(20,7.76,3.83,7.31,3.81,'Jade'),
    (21,7.92,4,7.57,4,'Jade'),(21.32,7.92,4,7.63,4,'Light'),
    (23.44,7.92,4,7.8,4,'Steel'),(23.98,7.4,3.6,7.24,3.6,'Carbon')],
    [(16,'pelvis','waist'),(20,'waist','chest')],'pelvis')
for s,sign in [('l',1),('r',-1)]:
    rows=[(12,3.65,'Carbon'),(12.22,3.92,'Steel'),(14.6,3.92,'Carbon'),
          (15.06,3.92,'Brass'),(16.97,3.92,'Steel'),(17.18,3.7,'Edge'),
          (18,3.58,'Carbon'),(18.85,3.72,'Carbon'),(19.12,3.92,'Jade'),
          (21.1,3.92,'Jade'),(21.46,3.92,'Brass'),(23.64,3.92,'Steel'),(24,3.25,'Edge')]
    section(sign*6,sign*5.5,[(z,w,w,w-1,w,c) for z,w,c in rows],
            [(18,'forearm_'+s,'arm_'+s)],'forearm_'+s)
    rows=[(0,3.83,4.02,'Carbon'),(.55,3.94,4.16,'Carbon'),(.79,3.94,4.16,'Steel'),
          (2.6,3.94,4.04,'Carbon'),(2.95,3.94,4.04,'Brass'),(4.98,3.87,3.98,'Steel'),
          (5.26,3.57,3.65,'Carbon'),(6,3.55,3.56,'Carbon'),(6.74,3.57,3.65,'Carbon'),
          (7.02,3.87,3.94,'Jade'),(10.7,3.92,3.96,'Steel'),(12.18,3.84,3.85,'Carbon')]
    section(sign*2,sign*2,[(z,w,d,w-.27,d-.18,c) for z,w,d,c in rows],
            [(6,'shin_'+s,'leg_'+s)],'shin_'+s)
# Recessed shoulder crossbar stays inside the outer shells at rest.
section(0,0,[(21.54,10.15,2.7,9.15,2.7,'Carbon'),(22.69,10.15,2.7,9.15,2.7,'Carbon')],[],'chest')
me=bpy.data.meshes.new('AOD_Profile')
me.from_pydata(verts,[],faces)
me.update()
body=bpy.data.objects.new('AOD_Dummy',me)
asset.objects.link(body)
for name,c in palette.items():
    m=bpy.data.materials.new(name)
    m.diffuse_color=(*c,1)
    m.metallic=.42 if name in ('Steel','Edge','Brass') else .08
    m.roughness=.36
    m.use_nodes=True
    shader=m.node_tree.nodes.get('Principled BSDF')
    shader.inputs['Base Color'].default_value=(*c,1)
    shader.inputs['Roughness'].default_value=m.roughness
    shader.inputs['Metallic'].default_value=m.metallic
    me.materials.append(m)
for f,m in zip(me.polygons,mats):
    f.material_index=m
    # Interpolate along the torso, keeping the eight side planes distinct.
    if 64 <= min(f.vertices) and max(f.vertices) < 176 and len(f.vertices)==4:
        f.use_smooth=True
for edge in me.edges:
    i,j=edge.vertices
    if 64<=i<176 and 64<=j<176 and abs(i-j)==8:
        edge.use_edge_sharp=True
body.shape_key_add(name='Basis')
shape=body.shape_key_add(name='Slim')
for pt,co in zip(shape.data,slim):
    pt.co=co
drive(shape,'value',None,'Profile')
for name in sorted({k for w in weights for k in w}):
    vg=body.vertex_groups.new(name=name)
    for i,w in enumerate(weights):
        if w.get(name,0)>0: vg.add([i],w[name],'REPLACE')
body.parent=rig
body.hide_select=True
mod=body.modifiers.new("Shared skeleton",'ARMATURE')
mod.object=rig
mod.use_deform_preserve_volume=True
rig.select_set(True)
bpy.ops.object.mode_set(mode='POSE')
data.bones.active=data.bones['pelvis']
for area in bpy.context.screen.areas:
    if area.type=='PROPERTIES':area.spaces.active.context='OBJECT'
    if area.type!='VIEW_3D':continue
    sp=area.spaces.active
    sp.region_3d.view_distance=3.6
    sp.region_3d.view_location=(0,0,1)
    sp.region_3d.view_rotation=Vector((-.32,1,-.22)).to_track_quat('-Z','Y')
    sp.region_3d.view_perspective='ORTHO'
    sp.shading.color_type='MATERIAL'
    sp.overlay.show_relationship_lines=False
    sp.overlay.show_cursor=False
    sp.overlay.show_floor=False
    sp.overlay.show_axis_x=sp.overlay.show_axis_y=False
bpy.data.texts.new('README').write((base/'rigs/README.md').read_text(encoding='utf8'))
bpy.data.texts.new('Bake Motion.py').write((base/'tools/rig/bake_motion.py').read_text(encoding='utf8'))
bpy.context.preferences.filepaths.save_version=0
bpy.ops.wm.save_as_mainfile(filepath=str(base/'rigs/AgeOfDoom-V1.blend'),compress=True)
