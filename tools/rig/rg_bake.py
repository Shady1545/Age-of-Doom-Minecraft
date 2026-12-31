"""Bake R-G secondary motion from the evaluated torso. Run in Blender Text Editor."""
import bpy
from math import ceil, tau, sqrt
from mathutils import Vector


def bake():
    s = bpy.context.scene
    r = bpy.data.objects['AOD_RG_Female']
    cache = bpy.data.objects['AOD_RG_Cache']
    frames = range(s.frame_start, s.frame_end+1)
    start = s.frame_current, s.frame_subframe
    old = cache.animation_data.action if cache.animation_data else None
    if old and not old.get('aod_bake'):
        raise ValueError('Move the custom cache action before baking')
    samples = {'Chest': [], 'Hip': []}
    try:
        for f in frames:
            s.frame_set(f)
            for key, offset in [('Chest', (0,-2,9)), ('Hip', (0,2,1.5))]:
                b = r.pose.bones[key]
                rest = r.matrix_world
                pose = rest @ b.matrix @ b.bone.matrix_local.inverted()
                point = pose @ Vector((-offset[1], 0, offset[2]))
                samples[key].append((point, pose.to_quaternion(), pose.to_scale().y*16))
        action = bpy.data.actions.new('RG Secondary')
        action['aod_bake'] = True
        cache.animation_data_create().action = action
        fps = s.render.fps / s.render.fps_base
        for key, hz, limit in [('Chest', 3.7, .36), ('Hip', 4.5, .26)]:
            freq = tau*hz*sqrt(r['Stiffness']/r['Mass'])
            for f, (x,y,z) in zip(frames, solve(samples[key], fps, freq, r['Damping'], limit/16)):
                # Rig local X points toward the character's front.
                for axis, value in zip('ZY', (y, -x)):
                    prop = key+axis
                    cache[prop] = value*16
                    cache.keyframe_insert(data_path='["'+prop+'"]', frame=f)
        if old and not old.users:
            bpy.data.actions.remove(old)
    finally:
        s.frame_set(start[0], subframe=start[1])


if __name__ == '__main__':
    bake()
