"""Optional texture refresh from the supplied HD v002 scene."""
from pathlib import Path
import bpy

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
