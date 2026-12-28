"""Run Blender in background with the supplied v002 blend open, from repo root."""
from pathlib import Path
import bpy
import gzip
import struct
from collections import defaultdict

root = Path("src/client/resources/assets/ageofdoom")
textures = root / "textures/entity"
textures.mkdir(parents=True, exist_ok=True)
names = ["Skin", "Kask", "Kumas", "Aksesuar"]
images = [bpy.data.images[f"Doom_{name}_4096.png"] for name in names]
for index, src in enumerate(images):
    src.scale(2048, 2048)
    src.filepath_raw = str((textures / f"doom_{index}.png").resolve())
    src.file_format = 'PNG'
    if index in (1, 2):
        # Leave headroom for the runtime steel shading and compensate for the
        # loss of Blender studio lighting on the hood. Preserve original UVs.
        scene = bpy.context.scene
        scene.view_settings.view_transform = 'Standard'
        scene.view_settings.look = 'None'
        scene.view_settings.exposure = 1.65 if index == 1 else .55
        scene.render.image_settings.file_format = 'PNG'
        scene.render.image_settings.color_mode = 'RGB'
        scene.render.image_settings.color_depth = '8'
        src.save_render(src.filepath_raw, scene=scene)
    else:
        src.save()

# Minecraft player pivots in Blender world units. Local Y points down, front is -Z.
pivots = dict(head=(0, 1.5), body=(0, 1.5), arm_r=(-5/16, 22/16),
              arm_l=(5/16, 22/16), leg_r=(-1.9/16, .75), leg_l=(1.9/16, .75))
objects = [o for o in bpy.context.scene.objects if o.type == 'MESH' and o.name != 'Zemin']
assert len(objects) == 38
for obj in objects:
    obj.modifiers.clear()

reference = bpy.data.objects["Maske"].copy()
reference.data = reference.data.copy()
bpy.context.scene.collection.objects.link(reference)

for lod, ratio in enumerate((.21, .042)):
    groups = defaultdict(bytearray)
    for obj in objects:
        count = len(obj.data.loop_triangles)
        if count > 100:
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
        part = obj.vertex_groups[0].name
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
                batch.extend(struct.pack(">8f", x-px, pz-z, y, u, 1-v, nx, -nz, ny))
        obj.modifiers.clear()
    with gzip.GzipFile(root / f"doom_{lod}.mesh.gz", "wb", mtime=0) as out:
        out.write(struct.pack(">4sI", b"AOD1", len(groups)))
        for (bone, tex), data in sorted(groups.items()):
            out.write(struct.pack(">BBI", bone, tex, len(data)//32))
            out.write(data)
    print("LOD", lod, sum(map(len, groups.values()))//96, "triangles")
