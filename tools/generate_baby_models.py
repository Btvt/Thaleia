#!/usr/bin/env python3
"""Generate the schematic baby GLB models for the Thaleia Baby page (stages 06-07).

The models are simplified educational shapes, not medical images and not to scale.
Output: app/src/main/assets/baby/models/<modelId>.glb, one file per modelId in development.json.

No third-party libraries are needed. Run from the project root:
    python tools/generate_baby_models.py
"""
import json
import math
import os
import struct
import sys

OUT_DIR = os.path.join("app", "src", "main", "assets", "baby", "models")

SKIN_SOFT = {"name": "SchematicSkin", "color": (0.93, 0.70, 0.63), "roughness": 0.62}
SKIN_WARM = {"name": "SchematicSkin", "color": (0.95, 0.74, 0.66), "roughness": 0.6}
CELL_SKIN = {"name": "SchematicCells", "color": (0.92, 0.60, 0.56), "roughness": 0.58}
EYE = {"name": "SchematicEye", "color": (0.36, 0.26, 0.25), "roughness": 0.35}
CORD = {"name": "SchematicCord", "color": (0.96, 0.83, 0.78), "roughness": 0.5}


def rot_matrix(rx, ry, rz):
    cx, sx = math.cos(rx), math.sin(rx)
    cy, sy = math.cos(ry), math.sin(ry)
    cz, sz = math.cos(rz), math.sin(rz)
    # R = Rz @ Ry @ Rx
    return (
        (cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx),
        (sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx),
        (-sy, cy * sx, cy * cx),
    )


def mat_vec(m, v):
    return (
        m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
        m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
        m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2],
    )


def cross(a, b):
    return (
        a[1] * b[2] - a[2] * b[1],
        a[2] * b[0] - a[0] * b[2],
        a[0] * b[1] - a[1] * b[0],
    )


def norm(v):
    length = math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
    if length < 1e-12:
        return (0.0, 1.0, 0.0)
    return (v[0] / length, v[1] / length, v[2] / length)


def dist(a, b):
    return math.sqrt((a[0] - b[0]) ** 2 + (a[1] - b[1]) ** 2 + (a[2] - b[2]) ** 2)


def lerp3(a, b, t):
    return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t)


def basis_from_y(direction):
    """Rotation matrix whose local Y axis points along direction (columns x, y, z)."""
    y = norm(direction)
    ref = (0.0, 0.0, 1.0) if abs(y[2]) < 0.9 else (1.0, 0.0, 0.0)
    x = norm(cross(ref, y))
    z = cross(x, y)
    return ((x[0], y[0], z[0]), (x[1], y[1], z[1]), (x[2], y[2], z[2]))


class Mesh:
    def __init__(self, skin, need_eye=False, cord=False):
        self.materials = [skin] + ([EYE] if need_eye else []) + ([CORD] if cord else [])
        self.semantic = {"skin": 0}
        if need_eye:
            self.semantic["eye"] = len(self.materials) - (2 if cord else 1)
        if cord:
            self.semantic["cord"] = len(self.materials) - 1
        self.positions = []
        self.normals = []
        self.groups = [[] for _ in self.materials]

    def material_id(self, material):
        return self.semantic[material]

    def add_ellipsoid(
        self,
        center,
        radii,
        rot=(0.0, 0.0, 0.0),
        stacks=10,
        slices=14,
        basis=None,
        material="skin",
    ):
        cx, cy, cz = center
        a, b, c = radii
        r = basis if basis is not None else rot_matrix(*rot)
        mat = self.material_id(material)
        base = len(self.positions)
        for i in range(stacks + 1):
            lat = -math.pi / 2 + math.pi * i / stacks
            cl, sl = math.cos(lat), math.sin(lat)
            for j in range(slices):
                lon = 2 * math.pi * j / slices
                x = a * cl * math.cos(lon)
                y = b * sl
                z = c * cl * math.sin(lon)
                nx = cl * math.cos(lon) / a
                ny = sl / b
                nz = cl * math.sin(lon) / c
                px, py, pz = mat_vec(r, (x, y, z))
                n = norm(mat_vec(r, (nx, ny, nz)))
                self.positions.append((px + cx, py + cy, pz + cz))
                self.normals.append(n)
        for i in range(stacks):
            for j in range(slices):
                j2 = (j + 1) % slices
                v0 = base + i * slices + j
                v1 = base + i * slices + j2
                v2 = base + (i + 1) * slices + j
                v3 = base + (i + 1) * slices + j2
                self._tri(v0, v1, v2, mat)
                self._tri(v1, v3, v2, mat)

    def _tri(self, i0, i1, i2, mat):
        p0, p1, p2 = self.positions[i0], self.positions[i1], self.positions[i2]
        e1 = (p1[0] - p0[0], p1[1] - p0[1], p1[2] - p0[2])
        e2 = (p2[0] - p0[0], p2[1] - p0[1], p2[2] - p0[2])
        n = cross(e1, e2)
        if n[0] * n[0] + n[1] * n[1] + n[2] * n[2] < 1e-16:
            return
        avg = (
            self.normals[i0][0] + self.normals[i1][0] + self.normals[i2][0],
            self.normals[i0][1] + self.normals[i1][1] + self.normals[i2][1],
            self.normals[i0][2] + self.normals[i1][2] + self.normals[i2][2],
        )
        if n[0] * avg[0] + n[1] * avg[1] + n[2] * avg[2] < 0:
            self.groups[mat].extend((i0, i2, i1))
        else:
            self.groups[mat].extend((i0, i1, i2))

    def add_chain(self, points, radii, hand=None, stacks=10, slices=14, material="skin"):
        # One stretched ellipsoid per limb segment, plus a sphere at each joint.
        for k in range(len(points) - 1):
            p0, p1 = points[k], points[k + 1]
            r0, r1 = radii[k], radii[k + 1]
            length = dist(p0, p1)
            if length < 1e-6:
                continue
            radius = (r0 + r1) / 2
            center = lerp3(p0, p1, 0.5)
            direction = (p1[0] - p0[0], p1[1] - p0[1], p1[2] - p0[2])
            self.add_ellipsoid(
                center,
                (radius, length / 2 + radius * 0.6, radius),
                basis=basis_from_y(direction),
                stacks=stacks,
                slices=slices,
                material=material,
            )
        for point, radius in zip(points, radii):
            self.add_ellipsoid(point, (radius, radius, radius), stacks=8, slices=12, material=material)
        if hand is not None:
            hx, hy, hz, hr = hand
            self.add_ellipsoid((hx, hy, hz), (hr, hr * 0.72, hr), stacks=8, slices=12, material=material)


def add_head(mesh, center, radii, eyes=True, ears=True, nose=True, cheeks=False, eye_scale=1.0):
    hx, hy, hz = center
    a, b, c = radii
    mesh.add_ellipsoid(center, radii, stacks=16, slices=20)
    if cheeks:
        for side in (-1, 1):
            mesh.add_ellipsoid(
                (hx + side * a * 0.46, hy - b * 0.28, hz + c * 0.66),
                (a * 0.34, b * 0.30, c * 0.30),
                stacks=8,
                slices=12,
            )
    if ears:
        for side in (-1, 1):
            mesh.add_ellipsoid(
                (hx + side * a * 0.97, hy - b * 0.02, hz - c * 0.06),
                (a * 0.10, b * 0.19, c * 0.12),
                stacks=8,
                slices=12,
            )
    if eyes:
        for side in (-1, 1):
            mesh.add_ellipsoid(
                (hx + side * a * 0.36, hy + b * 0.06, hz + c * 0.90),
                (a * 0.13 * eye_scale, b * 0.085 * eye_scale, c * 0.07 * eye_scale),
                stacks=8,
                slices=12,
                material="eye",
            )
    if nose:
        mesh.add_ellipsoid(
            (hx, hy - b * 0.14, hz + c * 0.96),
            (a * 0.10, b * 0.09, c * 0.10),
            stacks=8,
            slices=12,
        )


def build_cells():
    """Weeks 1-3: a ball of cells. No recognisable embryo at this stage."""
    mesh = Mesh(CELL_SKIN)
    cells = [
        ((0.0, 0.0, 0.0), 0.115),
        ((0.11, 0.03, 0.02), 0.085),
        ((-0.10, 0.04, -0.02), 0.082),
        ((0.03, 0.11, -0.03), 0.085),
        ((0.02, -0.11, 0.03), 0.083),
        ((0.06, -0.04, 0.10), 0.080),
        ((-0.06, -0.03, -0.10), 0.080),
        ((-0.08, -0.08, 0.05), 0.075),
        ((0.09, 0.08, -0.05), 0.078),
        ((0.0, 0.06, -0.09), 0.076),
        ((-0.03, 0.09, 0.08), 0.072),
        ((0.10, -0.07, -0.04), 0.074),
        ((-0.11, 0.0, 0.07), 0.070),
        ((0.02, -0.02, -0.12), 0.070),
        ((-0.02, 0.12, 0.02), 0.065),
    ]
    for center, radius in cells:
        mesh.add_ellipsoid(center, (radius, radius, radius), stacks=10, slices=14)
    return mesh


def build_embryo():
    """Weeks 4-8: a small curled C-shape with a large head, tail and limb buds."""
    mesh = Mesh(CELL_SKIN)
    cx, cy, radius = 0.02, 0.0, 0.23
    count = 26
    for i in range(count):
        t = math.radians(98 + (300 - 98) * i / (count - 1))
        f = i / (count - 1)
        r = 0.080 * (1 - f) + 0.046 * f
        mesh.add_ellipsoid(
            (cx + radius * math.cos(t), cy + radius * math.sin(t), 0.0),
            (r, r, r * 0.9),
            stacks=8,
            slices=12,
        )
    mesh.add_ellipsoid(
        (cx + radius * math.cos(math.radians(98)) + 0.015, cy + radius * math.sin(math.radians(98)) + 0.02, 0.0),
        (0.13, 0.145, 0.12),
        rot=(0.0, 0.0, math.radians(-25)),
        stacks=12,
        slices=16,
    )
    mesh.add_ellipsoid(
        (cx + radius * math.cos(math.radians(300)), cy + radius * math.sin(math.radians(300)), 0.0),
        (0.038, 0.038, 0.034),
        stacks=8,
        slices=12,
    )
    for deg in (142, 166, 212, 242):
        t = math.radians(deg)
        x = cx + (radius + 0.082) * math.cos(t)
        y = cy + (radius + 0.082) * math.sin(t)
        mesh.add_ellipsoid((x, y, 0.0), (0.056, 0.03, 0.03), rot=(0.0, 0.0, t), stacks=8, slices=12)
    return mesh


def build_fetus(
    skin,
    head_c,
    head_r,
    neck_c,
    neck_r,
    torso_c,
    torso_r,
    belly_c,
    belly_r,
    arm_scale,
    leg_scale,
    arm_r,
    hand_r,
    leg_r,
    foot_r,
    eyes=True,
    ears=True,
    nose=True,
    cheeks=False,
    eye_scale=1.0,
    head_down=False,
    cord=True,
):
    """A curled fetal shape built from one shared template with per-stage proportions."""
    mesh = Mesh(skin, need_eye=eyes, cord=cord)
    add_head(
        mesh,
        head_c,
        head_r,
        eyes=eyes,
        ears=ears,
        nose=nose,
        cheeks=cheeks,
        eye_scale=eye_scale,
    )
    mesh.add_ellipsoid(neck_c, neck_r, stacks=8, slices=12)
    mesh.add_ellipsoid(torso_c, torso_r, stacks=12, slices=16)
    mesh.add_ellipsoid(belly_c, belly_r, stacks=10, slices=14)

    tc_x, tc_y, _ = torso_c
    shoulder_y = tc_y + torso_r[1] * 0.58
    hip_y = tc_y - torso_r[1] * 0.95

    for side in (-1, 1):
        shoulder = (tc_x + side * torso_r[0] * 0.82, shoulder_y, 0.015)
        elbow = (
            tc_x + side * (torso_r[0] * 0.82 + 0.060 * arm_scale),
            shoulder_y - 0.095 * arm_scale,
            0.060 * arm_scale,
        )
        wrist = (
            tc_x + side * torso_r[0] * 0.30,
            shoulder_y - 0.165 * arm_scale,
            0.105 * arm_scale,
        )
        hand = (
            wrist[0] - side * 0.015,
            wrist[1] - 0.020 * arm_scale,
            wrist[2] + 0.012,
            hand_r,
        )
        mesh.add_chain([shoulder, elbow, wrist], list(arm_r), hand=hand, stacks=10, slices=14)

        hip = (tc_x + side * torso_r[0] * 0.46, hip_y + 0.01, 0.018)
        knee = (
            hip[0] + side * 0.075 * leg_scale,
            hip_y - 0.130 * leg_scale,
            0.080 * leg_scale,
        )
        ankle = (
            tc_x + side * torso_r[0] * 0.22,
            hip_y - 0.250 * leg_scale,
            0.105 * leg_scale,
        )
        foot = (
            ankle[0],
            ankle[1] - 0.018 * leg_scale,
            ankle[2] + 0.012,
            foot_r,
        )
        mesh.add_chain([hip, knee, ankle], list(leg_r), hand=foot, stacks=10, slices=14)

    if cord:
        # Soft umbilical cord: a tapered curl from the belly, out to the side and up.
        bx, by, bz = belly_c
        brx, bry, brz = belly_r
        t = torso_r[0]
        cord_points = [
            (bx + 0.08 * t, by + 0.08 * bry, bz + brz * 0.86),
            (bx + 0.92 * t, by + 0.34 * bry, bz + brz * 1.16),
            (bx + 1.64 * t, by + 0.04 * bry, bz + brz * 0.96),
            (bx + 1.92 * t, by - 0.54 * bry, bz + brz * 0.66),
            (bx + 1.46 * t, by - 0.94 * bry, bz + brz * 0.56),
        ]
        cord_radii = [0.15 * t, 0.135 * t, 0.12 * t, 0.105 * t, 0.085 * t]
        # Low-resolution segments keep the GLB small.
        for k in range(len(cord_points) - 1):
            p0, p1 = cord_points[k], cord_points[k + 1]
            radius = (cord_radii[k] + cord_radii[k + 1]) / 2
            center = lerp3(p0, p1, 0.5)
            direction = (p1[0] - p0[0], p1[1] - p0[1], p1[2] - p0[2])
            mesh.add_ellipsoid(
                center,
                (radius, dist(p0, p1) / 2 + radius * 0.6, radius),
                basis=basis_from_y(direction),
                stacks=6,
                slices=9,
                material="cord",
            )
        for point, radius in zip(cord_points, cord_radii):
            mesh.add_ellipsoid(point, (radius, radius, radius), stacks=5, slices=8, material="cord")

    if head_down:
        # Head-down position (cephalic): rotate 180 degrees about the Z axis.
        mesh.positions = [(-x, -y, z) for (x, y, z) in mesh.positions]
        mesh.normals = [(-x, -y, z) for (x, y, z) in mesh.normals]
    return mesh


def build_embryo_to_fetus():
    return build_fetus(
        skin=SKIN_SOFT,
        head_c=(0.01, 0.27, 0.0),
        head_r=(0.185, 0.200, 0.175),
        neck_c=(0.01, 0.085, 0.0),
        neck_r=(0.058, 0.060, 0.055),
        torso_c=(0.0, 0.0, 0.0),
        torso_r=(0.095, 0.125, 0.085),
        belly_c=(0.005, -0.075, 0.005),
        belly_r=(0.085, 0.085, 0.078),
        arm_scale=0.55,
        leg_scale=0.55,
        arm_r=(0.032, 0.027, 0.023),
        hand_r=0.030,
        leg_r=(0.043, 0.035, 0.029),
        foot_r=0.036,
        eyes=True,
        ears=False,
        nose=False,
        cheeks=False,
        eye_scale=0.85,
    )


def build_early_fetal():
    return build_fetus(
        skin=SKIN_SOFT,
        head_c=(0.01, 0.26, 0.0),
        head_r=(0.162, 0.183, 0.158),
        neck_c=(0.01, 0.078, 0.0),
        neck_r=(0.060, 0.065, 0.056),
        torso_c=(0.0, 0.0, 0.0),
        torso_r=(0.108, 0.140, 0.092),
        belly_c=(0.008, -0.085, 0.008),
        belly_r=(0.092, 0.092, 0.080),
        arm_scale=0.76,
        leg_scale=0.76,
        arm_r=(0.038, 0.032, 0.026),
        hand_r=0.034,
        leg_r=(0.050, 0.040, 0.032),
        foot_r=0.042,
        eyes=True,
        ears=True,
        nose=True,
        cheeks=False,
        eye_scale=0.95,
    )


def build_growth_and_movement():
    return build_fetus(
        skin=SKIN_SOFT,
        head_c=(0.015, 0.245, 0.0),
        head_r=(0.143, 0.163, 0.138),
        neck_c=(0.012, 0.072, 0.0),
        neck_r=(0.064, 0.070, 0.060),
        torso_c=(0.0, 0.0, 0.0),
        torso_r=(0.125, 0.155, 0.102),
        belly_c=(0.010, -0.090, 0.010),
        belly_r=(0.108, 0.102, 0.090),
        arm_scale=0.95,
        leg_scale=1.0,
        arm_r=(0.043, 0.036, 0.029),
        hand_r=0.038,
        leg_r=(0.056, 0.045, 0.036),
        foot_r=0.046,
        eyes=True,
        ears=True,
        nose=True,
        cheeks=False,
        eye_scale=1.0,
    )


def build_stronger_movements():
    return build_fetus(
        skin=SKIN_SOFT,
        head_c=(0.015, 0.245, 0.0),
        head_r=(0.145, 0.163, 0.140),
        neck_c=(0.012, 0.074, 0.0),
        neck_r=(0.068, 0.073, 0.063),
        torso_c=(0.0, 0.0, 0.0),
        torso_r=(0.135, 0.160, 0.108),
        belly_c=(0.010, -0.090, 0.012),
        belly_r=(0.115, 0.108, 0.096),
        arm_scale=1.0,
        leg_scale=1.05,
        arm_r=(0.047, 0.039, 0.031),
        hand_r=0.041,
        leg_r=(0.060, 0.049, 0.039),
        foot_r=0.049,
        eyes=True,
        ears=True,
        nose=True,
        cheeks=False,
        eye_scale=1.0,
    )


def build_lungs_and_senses():
    return build_fetus(
        skin=SKIN_WARM,
        head_c=(0.015, 0.245, 0.0),
        head_r=(0.150, 0.165, 0.146),
        neck_c=(0.012, 0.078, 0.0),
        neck_r=(0.072, 0.076, 0.067),
        torso_c=(0.0, 0.0, 0.0),
        torso_r=(0.145, 0.165, 0.117),
        belly_c=(0.012, -0.090, 0.014),
        belly_r=(0.123, 0.113, 0.103),
        arm_scale=1.04,
        leg_scale=1.1,
        arm_r=(0.051, 0.042, 0.034),
        hand_r=0.044,
        leg_r=(0.066, 0.054, 0.043),
        foot_r=0.054,
        eyes=True,
        ears=True,
        nose=True,
        cheeks=True,
        eye_scale=1.05,
    )


def build_third_trimester_growth():
    return build_fetus(
        skin=SKIN_WARM,
        head_c=(0.015, 0.245, 0.0),
        head_r=(0.152, 0.162, 0.148),
        neck_c=(0.012, 0.082, 0.0),
        neck_r=(0.082, 0.082, 0.076),
        torso_c=(0.0, 0.0, 0.0),
        torso_r=(0.162, 0.178, 0.133),
        belly_c=(0.012, -0.090, 0.016),
        belly_r=(0.138, 0.128, 0.118),
        arm_scale=1.08,
        leg_scale=1.16,
        arm_r=(0.059, 0.049, 0.039),
        hand_r=0.048,
        leg_r=(0.074, 0.060, 0.048),
        foot_r=0.058,
        eyes=True,
        ears=True,
        nose=True,
        cheeks=True,
        eye_scale=1.08,
    )


def build_getting_ready():
    return build_fetus(
        skin=SKIN_WARM,
        head_c=(0.015, 0.250, 0.0),
        head_r=(0.158, 0.165, 0.153),
        neck_c=(0.012, 0.088, 0.0),
        neck_r=(0.086, 0.086, 0.080),
        torso_c=(0.0, 0.0, 0.0),
        torso_r=(0.174, 0.184, 0.143),
        belly_c=(0.012, -0.090, 0.016),
        belly_r=(0.148, 0.133, 0.127),
        arm_scale=1.16,
        leg_scale=1.26,
        arm_r=(0.065, 0.054, 0.043),
        hand_r=0.052,
        leg_r=(0.081, 0.066, 0.052),
        foot_r=0.062,
        eyes=True,
        ears=True,
        nose=True,
        cheeks=True,
        eye_scale=1.1,
        head_down=True,
    )


def build_term():
    return build_fetus(
        skin=SKIN_WARM,
        head_c=(0.015, 0.250, 0.0),
        head_r=(0.161, 0.168, 0.156),
        neck_c=(0.012, 0.090, 0.0),
        neck_r=(0.090, 0.090, 0.084),
        torso_c=(0.0, 0.0, 0.0),
        torso_r=(0.180, 0.190, 0.150),
        belly_c=(0.012, -0.090, 0.016),
        belly_r=(0.155, 0.140, 0.134),
        arm_scale=1.22,
        leg_scale=1.34,
        arm_r=(0.070, 0.058, 0.046),
        hand_r=0.056,
        leg_r=(0.087, 0.070, 0.056),
        foot_r=0.066,
        eyes=True,
        ears=True,
        nose=True,
        cheeks=True,
        eye_scale=1.12,
        head_down=True,
    )


def normalize_mesh(mesh, target_height=1.0):
    xs = [p[0] for p in mesh.positions]
    ys = [p[1] for p in mesh.positions]
    zs = [p[2] for p in mesh.positions]
    min_x, max_x = min(xs), max(xs)
    min_y, max_y = min(ys), max(ys)
    min_z, max_z = min(zs), max(zs)
    height = max_y - min_y
    scale = target_height / height
    cx = (min_x + max_x) / 2
    cy = (min_y + max_y) / 2
    cz = (min_z + max_z) / 2
    mesh.positions = [((x - cx) * scale, (y - cy) * scale, (z - cz) * scale) for (x, y, z) in mesh.positions]
    return mesh


def pad4(data, fill=b"\x00"):
    remainder = len(data) % 4
    return data if remainder == 0 else data + fill * (4 - remainder)


def write_glb(mesh, name, path):
    positions = mesh.positions
    normals = mesh.normals
    pos_bytes = pad4(b"".join(struct.pack("<3f", *p) for p in positions))
    norm_bytes = pad4(b"".join(struct.pack("<3f", *n) for n in normals))
    index_groups = [g for g in mesh.groups if g]
    index_bytes = [pad4(b"".join(struct.pack("<I", i) for i in g)) for g in index_groups]

    buffer_views = [
        {"buffer": 0, "byteOffset": 0, "byteLength": len(pos_bytes), "target": 34962},
        {"buffer": 0, "byteOffset": len(pos_bytes), "byteLength": len(norm_bytes), "target": 34962},
    ]
    accessors = [
        {
            "bufferView": 0,
            "componentType": 5126,
            "count": len(positions),
            "type": "VEC3",
            "min": [min(p[0] for p in positions), min(p[1] for p in positions), min(p[2] for p in positions)],
            "max": [max(p[0] for p in positions), max(p[1] for p in positions), max(p[2] for p in positions)],
        },
        {"bufferView": 1, "componentType": 5126, "count": len(normals), "type": "VEC3"},
    ]
    offset = len(pos_bytes) + len(norm_bytes)
    primitives = []
    used_materials = []
    non_empty_indices = [i for i, group in enumerate(mesh.groups) if group]
    for group_index, group_material_index in enumerate(non_empty_indices):
        group = index_groups[group_index]
        group_bytes = index_bytes[group_index]
        buffer_views.append(
            {"buffer": 0, "byteOffset": offset, "byteLength": len(group_bytes), "target": 34963}
        )
        offset += len(group_bytes)
        accessors.append(
            {
                "bufferView": len(buffer_views) - 1,
                "componentType": 5125,
                "count": len(group),
                "type": "SCALAR",
            }
        )
        primitives.append(
            {
                "attributes": {"POSITION": 0, "NORMAL": 1},
                "indices": len(accessors) - 1,
                "material": len(used_materials),
                "mode": 4,
            }
        )
        used_materials.append(mesh.materials[group_material_index])

    bin_blob = pos_bytes + norm_bytes + b"".join(index_bytes)
    gltf = {
        "asset": {"version": "2.0", "generator": "Thaleia tools/generate_baby_models.py"},
        "scene": 0,
        "scenes": [{"nodes": [0]}],
        "nodes": [{"mesh": 0, "name": name}],
        "meshes": [{"name": name, "primitives": primitives}],
        "materials": [
            {
                "name": material["name"],
                "pbrMetallicRoughness": {
                    "baseColorFactor": [material["color"][0], material["color"][1], material["color"][2], 1.0],
                    "metallicFactor": 0.0,
                    "roughnessFactor": material.get("roughness", 0.6),
                },
                "doubleSided": True,
            }
            for material in used_materials
        ],
        "buffers": [{"byteLength": len(bin_blob)}],
        "bufferViews": buffer_views,
        "accessors": accessors,
    }

    json_bytes = pad4(json.dumps(gltf, separators=(",", ":")).encode("utf-8"), b" ")
    total_length = 12 + 8 + len(json_bytes) + 8 + len(bin_blob)
    with open(path, "wb") as handle:
        handle.write(struct.pack("<4sII", b"glTF", 2, total_length))
        handle.write(struct.pack("<I4s", len(json_bytes), b"JSON"))
        handle.write(json_bytes)
        handle.write(struct.pack("<I4s", len(bin_blob), b"BIN\x00"))
        handle.write(bin_blob)
    return total_length, len(positions), sum(len(g) for g in index_groups) // 3


BUILDERS = {
    "stage_early": build_cells,
    "stage_embryo": build_embryo,
    "stage_embryo_to_fetus": build_embryo_to_fetus,
    "stage_early_fetal": build_early_fetal,
    "stage_growth_and_movement": build_growth_and_movement,
    "stage_stronger_movements": build_stronger_movements,
    "stage_lungs_and_senses": build_lungs_and_senses,
    "stage_third_trimester_growth": build_third_trimester_growth,
    "stage_getting_ready": build_getting_ready,
    "stage_term": build_term,
}


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    total = 0
    for model_id, builder in BUILDERS.items():
        mesh = normalize_mesh(builder())
        path = os.path.join(OUT_DIR, model_id + ".glb")
        size, verts, tris = write_glb(mesh, model_id, path)
        total += size
        print(f"{model_id}.glb: {size} bytes, {verts} vertices, {tris} triangles")
    print(f"Total: {total} bytes ({total / 1024:.0f} KB) in {len(BUILDERS)} models")
    return 0


if __name__ == "__main__":
    sys.exit(main())
