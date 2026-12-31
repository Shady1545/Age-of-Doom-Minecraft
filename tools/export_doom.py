"""Run Blender in background with AgeOfDoom-RG-Doom.blend open, from repo root."""
from pathlib import Path
import bpy
import gzip
import struct
from collections import defaultdict

root = Path("src/client/resources/assets/ageofdoom")
images = [bpy.data.images[f'doom_{i}.png'] for i in range(4)]
# Minecraft player pivots in Blender world units. Local Y points down, front is -Z.
pivots = dict(head=(0, 1.5), body=(0, 1.5), arm_r=(-5/16, 22/16),
              arm_l=(5/16, 22/16), leg_r=(-1.9/16, .75), leg_l=(1.9/16, .75), cape=(0, 1.5))
objects = list(bpy.data.collections['Doom HD • v002'].objects)
assert len(objects) == 38
for obj in objects:
    obj.modifiers.clear()
    # Convert R-G's .061 units per pixel to Minecraft's 1/16.
    obj.parent = None
    obj.matrix_world.identity()
    for v in obj.data.vertices:
        v.co /= .061*16
    obj.data.update()


def binding(obj):
    groups = {g.name for g in obj.vertex_groups}
    if 'head' in groups:
        return 'head', None
    if 'Cape' in groups:
        return 'cape', 'Cape'
    for side in ('R','L'):
        for limb in ('Arm','Leg'):
            lower = f'{side}_{limb}_Bottom'
            if lower in groups:
                return f'{limb.lower()}_{side.lower()}', lower
    assert groups <= {'Hip','Chest','bend'} and groups, groups
    return 'body', 'Hip'


reference = bpy.data.objects["Maske"].copy()
reference.data = reference.data.copy()
bpy.context.scene.collection.objects.link(reference)

for lod, ratio in enumerate((.21, .042)):
    groups = defaultdict(bytearray)
    for obj in objects:
        count = len(obj.data.loop_triangles)
        if count > 100 and obj.name != 'Govde':
            modifier = obj.modifiers.new("Runtime detail", 'DECIMATE')
            detail = (.31, .065)[lod] if obj.name == "Maske" else ratio
            modifier.ratio = max(detail, 48 / count)
            modifier.use_collapse_triangulate = True
        if obj.name == "Maske":
            # Restore the original bevel lighting after reducing the triangles.
            transfer = obj.modifiers.new("Mask normals", 'DATA_TRANSFER')
            transfer.object = reference
            transfer.use_loop_data = True
            transfer.data_types_loops = {'CUSTOM_NORMAL'}
            transfer.loop_mapping = 'POLYINTERP_NEAREST'
        mesh = obj.evaluated_get(bpy.context.evaluated_depsgraph_get()).data
        mesh.calc_loop_triangles()
        material = obj.material_slots[0].material
        tex = next(images.index(n.image) for n in material.node_tree.nodes
                   if n.type == 'TEX_IMAGE' and n.image in images)
        part, child = binding(obj)
        index = obj.vertex_groups[child].index if child and child in obj.vertex_groups else -1
        px, pz = pivots[part]
        batch = groups[(list(pivots).index(part), tex)]
        normals = mesh.corner_normals
        uv = mesh.uv_layers.active.data
        for triangle in mesh.loop_triangles:
            if triangle.area < 1e-12:
                continue
            for loop in triangle.loops:
                vertex = mesh.vertices[mesh.loops[loop].vertex_index]
                x, y, z = obj.matrix_world @ vertex.co
                normal = normals[loop].vector
                if normal.length_squared < 1e-8:
                    normal = triangle.normal
                nx, ny, nz = normal.normalized()
                u, v = uv[loop].uv
                if obj.name == 'Govde':
                    # Chest and hip endpoints of the R-G bend curve.
                    t = min(1., max(0., (21-16*z)/6))
                    w = t*t*(3-2*t)
                else:
                    w = next((g.weight for g in vertex.groups if g.group == index), 0.)
                batch.extend(struct.pack(">9f", x-px, pz-z, y, u, 1-v, nx, -nz, ny, w))
        obj.modifiers.clear()
    with gzip.GzipFile(root / f"doom_{lod}.mesh.gz", "wb", mtime=0) as out:
        out.write(struct.pack(">4sI", b"AOD2", len(groups)))
        for (bone, tex), data in sorted(groups.items()):
            out.write(struct.pack(">BBI", bone, tex, len(data)//36))
            out.write(data)
    print("LOD", lod, sum(map(len, groups.values()))//108, "triangles")
