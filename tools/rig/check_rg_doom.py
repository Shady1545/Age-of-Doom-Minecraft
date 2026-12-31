"""Check the saved R-G Doom file and stage a non-destructive test pose."""
import bpy
from math import radians

D = bpy.data
r = D.objects['AOD_RG_Doom']
costume = D.collections['Doom HD • v002'].objects
assert len(costume) == 38
for o in costume:
    assert o.visible_get() and o.modifiers[-1].object == r
    assert all(g.name in r.pose.bones for g in o.vertex_groups)
    assert all(abs(sum(g.weight for g in v.groups)-1)<1e-5 for v in o.data.vertices)


def coords(name):
    o = D.objects[name].evaluated_get(bpy.context.evaluated_depsgraph_get())
    return [o.matrix_world @ v.co for v in o.data.vertices]


def turn(name, x=0, y=0, z=0):
    b = r.pose.bones[name]
    b.rotation_mode = 'XYZ'
    b.rotation_euler = tuple(map(radians,(x,y,z)))
    bpy.context.view_layer.update()


def check(name, before, threshold):
    after = coords(name)
    assert max((a-b).length for a,b in zip(before,after)) > threshold, name
    assert max(abs((a-before[0]).length-(b-after[0]).length)
               for a,b in zip(before,after)) < .0001, name


for side, suffix in [('R','Sag'),('L','Sol')]:
    for part, obj, angle in [('Arm','Manset_',-50),('Leg','Bot_',38)]:
        name = obj+suffix
        before = coords(name)
        turn(side+'_'+part+'_Bottom',angle)
        check(name,before,.04)
        turn(side+'_'+part+'_Bottom')
before = coords('Maske')
turn('head',y=16)
check('Maske',before,.05)
cape = coords('Pelerin')
turn('Cape',z=18)
assert max((a-b).length for a,b in zip(cape,coords('Pelerin')))>.1
turn('R_Arm',-32,z=9)
turn('R_Arm_Bottom',-48)
turn('L_Arm',8,z=-8)
turn('L_Arm_Bottom',-17)
turn('R_Leg',-18,z=6)
turn('R_Leg_Bottom',32)
turn('L_Leg',7,z=-6)
turn('Chest',y=-10,z=-4)
print('Doom binding QA OK')
