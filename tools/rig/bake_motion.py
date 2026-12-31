"""Run from Blender's Text Editor. Only AOD_MotionCache receives new keys."""
from math import ceil, sqrt, tau
import bpy
from mathutils import Vector


def solve(points, fps, omega, damping, limit):
    """Relative displacement under base acceleration, in world space."""
    dt = 1 / fps
    steps = max(4, ceil(dt * omega * 8))
    h = dt / steps
    x, velocity = Vector(), Vector()
    for i, (origin, rotation, scale) in enumerate(points):
        prev = points[max(i-1, 0)][0]
        nxt = points[min(i+1, len(points)-1)][0]
        if max((origin-prev).length, (nxt-origin).length) > scale * .85:
            # A teleport is a cut, not an impulse.
            x.zero()
            velocity.zero()
        elif i:
            acceleration = (prev + nxt - 2 * origin) * (fps * fps)
            for _ in range(steps):
                velocity -= (acceleration + omega**2*x + 2*damping*omega*velocity) * h
                x += velocity*h
                if x.length > limit*scale:
                    x.normalize()
                    velocity -= x*max(0., velocity.dot(x))
                    x *= limit*scale
        local = (rotation.inverted() @ x) / scale
        yield (local.x*.48, local.y, local.z*.68)


def bake():
    scene = bpy.context.scene
    rig = bpy.data.objects['AOD_Rig']
    cache = bpy.data.objects['AOD_MotionCache']
    settings = [('chest', 3.7, .36), ('hips', 4.5, .26)]
    frames = range(scene.frame_start, scene.frame_end+1)
    current, sub = scene.frame_current, scene.frame_subframe
    fps = scene.render.fps/scene.render.fps_base
    frequency = sqrt(rig['Stiffness']/rig['Mass'])
    damping = rig['Damping']
    samples = {name: [] for name,_,_ in settings}
    try:
        for frame in frames:
            scene.frame_set(frame)
            for region,_,_ in settings:
                bone = rig.pose.bones['spring_'+region]
                parent = bone.parent
                # Reconstruct the unperturbed anchor. Re-baking never reads old spring offsets.
                pose = rig.matrix_world @ parent.matrix @ parent.bone.matrix_local.inverted() @ bone.bone.matrix_local
                samples[region].append((pose.translation.copy(),pose.to_quaternion(),pose.to_scale().y))
        old = cache.animation_data.action if cache.animation_data else None
        if old and not old.get('aod_bake'):
            raise ValueError('Motion cache has a custom action. Move it before baking.')
        action = bpy.data.actions.new('AOD • Secondary')
        action['aod_bake'] = True
        cache.animation_data_create().action = action
        for name, hz, pixels in settings:
            offsets = solve(samples[name],fps,tau*hz*frequency,damping,pixels/16)
            for frame, values in zip(frames,offsets):
                for axis, value in enumerate(values):
                    key = name+str(axis)
                    cache[key] = value
                    cache.keyframe_insert(data_path='["'+key+'"]',frame=frame)
        for layer in action.layers:
            for strip in layer.strips:
                for bag in strip.channelbags:
                    for fc in bag.fcurves:
                        for key in fc.keyframe_points:
                            key.interpolation='LINEAR'
        if old and not old.users:
            bpy.data.actions.remove(old)
        print('AOD secondary motion baked',len(frames),'frames')
    finally:
        scene.frame_set(current,subframe=sub)


if __name__ == '__main__':
    bake()
