"""Import Normal or New CMotion channels from the supplied Anjello v3.4 scene."""
import re
import struct
import sys
from math import asin, cos, sqrt
from pathlib import Path

import bpy


def read_channels(data, style):
    # Specific to the uncompressed v3.4 layout. Reject reordered channels.
    def label(s):
        return s.encode('utf-16-be')

    end = data.index(label(style + ' CMotion Walk'))
    start = data.rindex(label('Hub Options'), 0, end)
    names = ['Push (P.Z)', 'Lift (P.Y)', 'Pitch (R.X)', 'Twist (R.Y)', 'Roll (R.Z)', 'Shift (P.X)']
    actions = sorted((m.start(), name.split()[0]) for name in names
                     for m in re.compile(re.escape(label(name))).finditer(data, start, end))
    expected = ('Push Lift Pitch Push Lift Pitch Lift Twist Twist Roll Pitch Roll '
                'Pitch Roll Lift Lift Roll Twist Pitch')
    if style == 'New':
        expected = 'Lift Lift Push Lift Push Push Lift Shift Twist Push Lift Shift Twist Twist Lift'
    if ' '.join(name for _, name in actions) != expected:
        raise ValueError('Unexpected CMotion channel order')
    signature = bytes.fromhex('0f000000020f0000001313')
    for i, (offset, name) in enumerate(actions):
        block = data[offset:actions[i + 1][0] if i + 1 < len(actions) else end]
        marker = label('sin(x * PI)')
        header, handles = block.split(marker, 1)
        amplitude, = struct.unpack_from('>d', header, header.index(signature) + len(signature))
        points = []
        for j, m in enumerate(re.finditer(bytes.fromhex('150117'), header)):
            x, y = struct.unpack_from('>dd', header, m.end())
            k = j * 62
            if handles[k:k+3] not in (b'\x15\x00\x17', b'\x15\x01\x17'):
                raise ValueError(f'Unexpected tangent record {i}/{j}')
            points.append((x, y, *struct.unpack_from('>dd9xdd', handles, k+3)))
        if points[0][0] != 0 or points[-1][0] != 1:
            raise ValueError('Incomplete cycle')
        yield amplitude / (100 if name in ('Push', 'Lift', 'Shift') else 1), points


def cubic(a, b, c, d, t):
    u = 1 - t
    return u**3*a + 3*u*u*t*b + 3*u*t*t*c + t**3*d


def sample(channel, phase):
    amplitude, points = channel
    for a, b in zip(points, points[1:]):
        if phase <= b[0]:
            lo, hi = 0., 1.
            for _ in range(28):
                t = (lo + hi) / 2
                if cubic(a[0], a[0]+a[4], b[0]+b[2], b[0], t) < phase:
                    lo = t
                else:
                    hi = t
            return amplitude * cubic(a[1], a[1]+a[5], b[1]+b[3], b[1], t)


args = sys.argv[sys.argv.index('--')+1:]
style = 'New' if '--new' in args else 'Normal'
channels = list(read_channels(Path(args[0]).read_bytes(), style))
scene = bpy.context.scene
scene.frame_start, scene.frame_end, scene.render.fps = 1, 20, 20
rig = bpy.data.objects['AOD_Rig']
rig['Profile'] = 0.
rig.update_tag()
bones = rig.pose.bones
dummy = bpy.data.objects['AOD_Dummy']
sides = ('r', 'l')
soles = {s: [v.index for v in dummy.data.vertices if v.co.z < .001
             and any(g.group == dummy.vertex_groups['shin_'+s].index for g in v.groups)]
         for s in sides}


def ground():
    mesh = dummy.evaluated_get(bpy.context.evaluated_depsgraph_get()).data
    return [min(mesh.vertices[j].co.z for j in soles[s]) for s in sides]


def rotate(name, x=0., y=0., z=0.):
    bone = bones[name]
    bone.rotation_euler = (x, y, z)
    bone.keyframe_insert(data_path='rotation_euler', frame=frame)


# Contacts 1/11, passing poses 6/16, wrap at 21.
for frame in range(1, 22):
    c = [sample(ch, ((frame-1) % 20)/20) for ch in channels]
    if style == 'New':
        # New drives hand and foot positions instead of the Normal rotation tracks.
        # Treat the two vertical tracks as absolute hip and upper body offsets.
        bones['pelvis'].location.y = c[0] + .014  # Neutral offset for the rigid boot.
        bones['pelvis'].keyframe_insert(data_path='location', frame=frame)
        for name in ('waist', 'chest'):
            rotate(name, y=-c[13]/2)
        bones['waist'].location.y = c[14]-c[0]
        bones['waist'].keyframe_insert(data_path='location', index=1, frame=frame)
        rotate('head', y=c[13])
        lifts = [c[3], c[1]]
        for i, s in enumerate(sides):
            push, lift = c[4-2*i], lifts[i]
            # Smooth knee flexion with an earlier peak on the swinging leg.
            knee = .12 + (3.77 - 1.38*push/.15)*asin(sqrt(max(0., lift)/.75))
            rotate('leg_'+s, -asin(push/(.75*cos(knee/2))) - knee/2)
            rotate('shin_'+s, knee)
            bones['leg_'+s].scale.y = 1.
            k = 9-4*i
            reach, rise, shift, twist = c[k:k+4]
            elbow = .21 + 6*rise
            # Shoulder-to-elbow 4 px, elbow-to-hand 6 px.
            rotate('arm_'+s, .6*elbow-asin(reach/.625), twist, -asin(shift/.625))
            rotate('forearm_'+s, -elbow)
            shoulder = bones['shoulder_'+s]
            shoulder.location.y = rise - reach**2/1.25 - .075*elbow**2
            shoulder.keyframe_insert(data_path='location', index=1, frame=frame)
    else:
        lifts = [c[1], c[4]]
        bones['pelvis'].location.y = c[6]
        bones['pelvis'].keyframe_insert(data_path='location', frame=frame)
        rotate('pelvis', y=c[7])
        for name in ('waist', 'chest'):
            rotate(name, y=(c[8]-c[7])/2, z=c[9]/2)
        rotate('head', c[18], c[17]-c[8], c[16]-c[9])
        for i, s in enumerate(sides):
            rotate('arm_'+s, c[10+2*i], z=c[11+2*i])
            shoulder = bones['shoulder_'+s]
            shoulder.location.y = c[14+i]
            shoulder.keyframe_insert(data_path='location', index=1, frame=frame)
            push, lift, pitch = c[3*i:3*i+3]
            # The shared shin includes the boot. Fold the knee to clear its toe.
            knee = pitch + (2.48 - 2.1*push/.25) * asin(sqrt(max(0., lift)/.75))
            rotate('leg_'+s, -asin(push/(.75*cos(knee/2))) - knee/2)
            rotate('shin_'+s, knee)
            bones['leg_'+s].scale.y = 1.
    # The lowest boot corner changes with pitch. Solve local length against
    # the actual mesh so both the source hip bob and sole lift survive.
    for _ in range(6):
        for i, z in enumerate(ground()):
            bones['leg_'+sides[i]].scale.y += (z-lifts[i])/.75
    for s in sides:
        bones['leg_'+s].keyframe_insert(data_path='scale', index=1, frame=frame)

action = rig.animation_data.action
action.name = 'AOD Male Walk • Anjello ' + style
for fc in action.layers[0].strips[0].channelbags[0].fcurves:
    fc.modifiers.new('CYCLES')
    for key in fc.keyframe_points:
        key.interpolation = 'LINEAR'
for f in range(1, 22):
    scene.frame_set(f)
    heights = ground()
    scales = [bones['leg_'+s].scale.y for s in sides]
    print(f, *(round(x, 5) for x in heights+scales))
    assert abs(min(heights)) < .001 and all(.9 < x < 1.1 for x in scales)
scene.frame_set(1)
bpy.context.preferences.filepaths.save_version = 0
output = 'AgeOfDoom-WalkNew.blend' if style == 'New' else 'AgeOfDoom-Walk.blend'
bpy.ops.wm.save_as_mainfile(filepath=str(Path(bpy.data.filepath).with_name(output)), compress=True)
