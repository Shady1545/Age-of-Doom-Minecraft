"""Run with the unmodified R-G v1.0 standard file open."""
from pathlib import Path
import bpy

root = Path.cwd()
D = bpy.data
C = bpy.context
s = C.scene
r = D.objects['R-G MC Rig v1.0']
r.name = 'AOD_RG_Female'
# Remove only dangling paths left behind by v1.0, never valid rig channels.
for curve in list(r.animation_data.drivers):
    try:
        r.path_resolve(curve.data_path)
    except ValueError:
        r.animation_data.drivers.remove(curve)
settings = D.objects['_設定']
settings['Slim Skin'] = True
settings.update_tag()
s.render.fps, s.frame_start, s.frame_end = 20, 1, 60
s.frame_set(1)
r.pose.bones['Hip'].bone.hide = False
for b in r.pose.bones:
    if any(k in b.name.lower() for k in ('eye','lip','pupil','mouse','face')):
        b.bone.hide = True
for o in list(C.view_layer.objects):
    if any(k in o.name for k in ('Iris','Eye','Reflection')):
        o.hide_set(True)
        o.hide_render = True

settings.hide_set(True)
# Keep the static UV face, including the polygons used by the mouth overlay.
face = D.objects['Face']
for slot in face.material_slots:
    if slot.material and slot.material.name == 'Mouse':
        slot.material = D.materials['Skin_Head_only']
for a in list(D.actions):
    if 'mixamo' in a.name or 'animation_pose' in a.name:
        D.actions.remove(a)
# Original 64x64 slim UV atlas. The second layer stays transparent.
atlas = D.images.new('AOD Jade Scout', width=64, height=64, alpha=True)
pixels = [0.]*(64*64*4)
palette = dict(h='20192d', p='392939', t='583848', s='d79875', f='f4bc91',
               w='ffeed7', e='109e8d', n='111521', a='222b3a', b='374256',
               g='075351', j='118379', l='37bba5', y='e1ac55', c='ffdd83')


def rect(x, y, width, height, color):
    rgb = bytes.fromhex(palette[color])
    for v in range(y,y+height):
        for u in range(x,x+width):
            i = 4*((63-v)*64+u)
            pixels[i:i+4] = [k/255 for k in rgb]+[1.]


def tile(x, y, lines):
    for j,line in enumerate(lines.split()):
        for i,letter in enumerate(line):
            rect(x+i,y+j,1,1,letter)


rect(0,0,32,16,'h')
rect(0,8,32,6,'p')
rect(8,0,8,8,'p')
tile(8,8,'hpttppph ppthhptp phffsfph hfsffsfh hnwffwnh hewffweh hssttssh hhsffshh')
for x in (0,16,24):
    tile(x,8,'ppthppth ppthptpp tphhptpp phpppthp hpphphtp hphhpphp hhphhhph hhhhhhhh')
rect(16,16,24,16,'g')
rect(20,16,8,4,'j')
tile(20,20,'hgsffsgp pjjssjjh gjgyygjg gjjccjjg gjjyyjjg agjjjjga aagjjgaa baaggaab naaaaaan nyyccyyn agggggga gjjnnjjg')
tile(32,20,'phpppthp hpphpphh hhphhhph ghhhhghg gjgjjgjg agjjjjga aagjjgaa baaggaab naaaaaan nyyyyyyn agggggga gjjnnjjg')
for x,y in ((40,16),(32,48)):
    rect(x,y,14,16,'a')
    rect(x,y,14,6,'g')
    rect(x,y+5,14,1,'j')
    rect(x,y+6,14,1,'y')
    rect(x,y+8,14,2,'b')
    rect(x,y+11,14,1,'g')
    rect(x,y+12,14,1,'j')
    rect(x,y+15,14,1,'n')
    rect(x+4,y+12,3,1,'y')
for x,y in ((0,16),(16,48)):
    rect(x,y,16,16,'a')
    rect(x,y+4,16,1,'g')
    rect(x,y+8,16,1,'n')
    rect(x,y+9,16,1,'b')
    rect(x,y+10,16,1,'g')
    rect(x,y+11,16,4,'n')
    rect(x+4,y+11,4,3,'a')
    rect(x+5,y+11,2,1,'y')
atlas.pixels[:] = pixels
atlas.pack()
for mat in D.materials:
    if mat.node_tree:
        for node in mat.node_tree.nodes:
            if node.type == 'TEX_IMAGE' and node.image == D.images.get('blenderSteve.png'):
                node.image = atlas
                node.interpolation = 'Closest'
                mat.node_tree.nodes.active = node

cache = D.objects.new('AOD_RG_Cache',None)
s.collection.objects.link(cache)
cache.hide_set(True)
cache.hide_render = True
for key, val, low, high in [('Motion',1.,0.,1.),('Chest_strength',1.,0.,1.),
                             ('Hip_strength',1.,0.,1.),('Rigid_armor',0.,0.,1.),
                             ('Stiffness',1.,.25,3.),('Damping',.58,.2,1.),('Mass',1.,.3,3.)]:
    r[key] = val
    r.id_properties_ui(key).update(min=low,max=high)
for name in ('Body','Body_Layer'):
    obj = D.objects[name]
    base = obj.shape_key_add(name='Basis')
    offsets = {k:obj.shape_key_add(name=k,from_mix=False) for k in ('ChestZ','ChestY','HipZ','HipY')}
    for i,v in enumerate(base.data):
        p = obj.matrix_world @ v.co
        x,y,z = p.x/.061,p.y/.061,p.z/.061
        if name=='Body_Layer':
            x,y,z = x/1.05,y/1.115,12+(z-11.715)/1.038
        waist = max(0,1-abs(z-17)/3.8)
        hip = max(0,1-abs(z-13.5)/2.6)
        chest = max(0,1-abs(z-21)/2.45)
        front = y < 0
        region = 'Chest' if front else 'Hip'
        w = (chest if front else hip)*min(1,abs(y)/1.9)*min(1,max(0,(4.1-abs(x))*.75))
        v.co.x *= 1-.115*waist+.035*hip
        v.co.y *= 1-.06*waist
        v.co.y += (-.64 if front else .52)*w*.061
        for k,shape in offsets.items():
            shape.data[i].co = v.co
            if k.startswith(region):
                shape.data[i].co[2 if k.endswith('Z') else 1] += .061*w
    for k,shape in offsets.items():
        cache[k] = 0.
        shape.slider_min = -1
        driver = shape.driver_add('value').driver
        for label, owner, prop in [('offset',cache,k),('gain',r,k[:-1]+'_strength'),
                                   ('power',r,'Motion'),('armor',r,'Rigid_armor')]:
            var = driver.variables.new()
            var.name = label
            var.targets[0].id = owner
            var.targets[0].data_path = '["'+prop+'"]'
        driver.expression = 'offset*gain*power*(1-armor)'

src = (root/'tools/rig/bake_motion.py').read_text('utf8')
solver = src[src.index('def solve'):src.index('def bake')]
code = (root/'tools/rig/rg_bake.py').read_text('utf-8-sig')
D.texts.new('Bake RG Motion.py').write(code.replace('def bake()',solver+'def bake()'))
D.texts.new('R-G License.txt').write((root/'rigs/RG-LICENSE.txt').read_text('utf8'))
C.view_layer.update()
print('SLIM',D.objects['L_Arm_Slim'].visible_get(),D.objects['L_Arm'].visible_get())
C.view_layer.objects.active = r
r.select_set(True)
if C.mode!='POSE': bpy.ops.object.mode_set(mode='POSE')
bpy.ops.pose.select_all(action='DESELECT')
r.data.bones.active = r.data.bones['Chest']
for area in C.screen.areas:
    if area.type=='VIEW_3D':
        sp=area.spaces.active
        sp.shading.type='SOLID'
        sp.shading.color_type='TEXTURE'
        sp.region_3d.view_location=(0,0,1.)
        sp.region_3d.view_distance=2.85
        sp.region_3d.view_perspective='ORTHO'
        from mathutils import Vector
        sp.region_3d.view_rotation=Vector((.45,-1,.16)).to_track_quat('Z','Y')
bpy.context.preferences.filepaths.save_version=0
bpy.ops.wm.save_as_mainfile(filepath=str(root/'rigs/AgeOfDoom-RG-Female.blend'),compress=True)
