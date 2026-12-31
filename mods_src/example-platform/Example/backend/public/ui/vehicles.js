import * as T from "./three.module.min.js";

// One indexed mesh per moving assembly. Project the paint onto the three principal planes.
import { skin, glazing, surface } from "./finish.js";
export const poses = [
  [-2.52, 0.245],
  [-2.49, 0.222],
  [-2.82, 0.095],
  [-2.79, 0.115],
  [-2.55, 0.165],
];
const olive = 0x566445,
  light = 0x76805a,
  deep = 0x37422e,
  rubber = 0x202221,
  iron = 0x383c39,
  bolt = 0x929280,
  windowBlue = 0x294351,
  white = 0xe6dbab;
const tau = 2 * Math.PI;
function assembly(id) {
  const material = surface(id);
  const positions = [],
    tints = [],
    uv = [],
    indices = [];
  function polygon(points, c) {
    const offset = positions.length / 3,
      rgb = new T.Color(c < 0 ? 0xffffff : c);
    const band = c === skin ? 1 : c === glazing ? 2 : 0;
    const v = points.map((p) => new T.Vector3(...p));
    const normal = new T.Triangle(...v.slice(0, 3)).getNormal(new T.Vector3());
    const abs = [Math.abs(normal.x), Math.abs(normal.y), Math.abs(normal.z)];
    const axis = abs.indexOf(Math.max(...abs));
    for (const [x, y, z] of points) {
      positions.push(x, y, z);
      const ao = 0.58 + Math.min(1, Math.max(0, y + 0.15)) * 0.42;
      tints.push(rgb.r * ao, rgb.g * ao, rgb.b * ao);
      uv.push(
        0.5 + (axis === 0 ? z : x) / 12,
        (band + 0.5 + (axis === 1 && id !== 4 ? z : y) / 12) / 3,
      );
    }
    for (let i = 2; i < points.length; i++)
      indices.push(offset, offset + i - 1, offset + i);
  }
  function loft(rings, c) {
    polygon(rings[0], c);
    for (let i = 1; i < rings.length; i++) {
      const a = rings[i - 1],
        b = rings[i];
      a.forEach((v, k) => {
        const j = (k + 1) % a.length;
        polygon([v, a[j], b[j], b[k]], c);
      });
    }
    polygon([...rings.at(-1)].reverse(), c);
  }
  function hull(frames, c = olive) {
    loft(
      frames.map(([x, y, w, h, cut = 0.28]) =>
        [
          [-1 + cut, 1],
          [1 - cut, 1],
          [1, 1 - cut],
          [1, cut - 1],
          [1 - cut, -1],
          [cut - 1, -1],
          [-1, cut - 1],
          [-1, 1 - cut],
        ].map(([u, v]) => [x, y + (v * h) / 2, (u * w) / 2]),
      ),
      c,
    );
  }
  function box(x, y, z, w, h, d, c = olive, rz = 0, ry = 0, rx = 0) {
    const e = new T.Euler(rx, ry, rz, "YXZ");
    loft(
      [-1, 1].map((s) =>
        [
          [-1, -1],
          [1, -1],
          [1, 1],
          [-1, 1],
        ].map(([i, j]) =>
          new T.Vector3((i * w) / 2, (j * h) / 2, (s * d) / 2)
            .applyEuler(e)
            .add(new T.Vector3(x, y, z))
            .toArray(),
        ),
      ),
      c,
    );
  }
  function tube(x, y, z, r, len, c = olive, axis = 0, n = 12, r2 = r) {
    loft(
      [-1, 1].map((s) =>
        Array.from({ length: n }, (_, i) => {
          const a = (tau * i) / n,
            b = s < 0 ? r : r2,
            v = b * Math.cos(a),
            w = b * Math.sin(a),
            l = len * s * 0.5;
          return [x, y, z].map((p, k) => p + [l, v, w][(k - axis + 3) % 3]);
        }),
      ),
      c,
    );
  }
  function mesh() {
    const g = new T.BufferGeometry();
    for (const [name, values, size] of [
      ["position", positions, 3],
      ["color", tints, 3],
      ["uv", uv, 2],
    ])
      g.setAttribute(name, new T.Float32BufferAttribute(values, size));
    g.setIndex(indices);
    g.computeVertexNormals();
    const m = new T.Mesh(g, material);
    m.castShadow = true;
    m.receiveShadow = true;
    return m;
  }

  function beam(from, to, r, c) {
    const f = new T.Vector3(...from),
      t = new T.Vector3(...to);
    const d = t.clone().sub(f).normalize();
    const u = d
      .clone()
      .cross(
        Math.abs(d.z) < 0.95 ? new T.Vector3(0, 0, 1) : new T.Vector3(0, 1, 0),
      )
      .normalize()
      .multiplyScalar(r);
    const v = d.clone().cross(u);
    loft(
      [f, t].map((p) =>
        [
          [-1, -1],
          [-1, 1],
          [1, 1],
          [1, -1],
        ].map(([i, j]) =>
          p.clone().addScaledVector(u, i).addScaledVector(v, j).toArray(),
        ),
      ),
      c,
    );
  }
  return { box, tube, hull, loft, mesh, polygon, beam };
}
function star(b, x, y, z, r, side, top = false) {
  for (const [size, color] of [
    [1, 0xf5ebd1],
    [0.74, 0xb32c25],
  ]) {
    const at = (a, len) => {
      const u = Math.sin(a) * len * r * size,
        v = Math.cos(a) * len * r * size,
        h = 0.007 * (2 - size);
      return top ? [x + v, y + h, z + u] : [x + u, y + v, z + side * h];
    };
    for (let i = 0; i < 10; i++)
      b.polygon(
        [
          at(0, 0),
          at((i * tau) / 10, i % 2 ? 0.46 : 1),
          at(((i + 1) * tau) / 10, i % 2 ? 1 : 0.46),
        ],
        color,
      );
  }
}
function wheel(b, x, y, z, r, w, tread) {
  const s = Math.sign(z) || 1;
  b.tube(x, y, z, r, w, rubber, 2, 20);
  for (const [diam, depth, color] of [
    [0.72, 0.5, iron],
    [0.62, 0.54, olive],
    [0.49, 0.56, deep],
    [0.28, 0.6, light],
    [0.16, 0.65, iron],
  ])
    b.tube(x, y, z + s * w * depth, r * diam, 0.045, color, 2, 14);
  for (let k = 0; k < 8; k++) {
    const a = (tau * k) / 8;
    b.tube(
      x + Math.sin(a) * r * 0.38,
      y + Math.cos(a) * r * 0.38,
      z + s * w * 0.61,
      0.018,
      0.036,
      bolt,
      2,
      6,
    );
  }
  if (tread)
    for (let k = 0; k < 28; k++) {
      const a = (tau * k) / 28;
      b.box(
        x + Math.sin(a) * r,
        y + Math.cos(a) * r,
        z,
        0.079,
        0.049,
        w * 1.03,
        0x2b2d2b,
        -a,
      );
    }
}
function armor(b, t, tank) {
  const { box, tube, hull } = b;
  hull(
    tank
      ? [
          [-2.9, 0.92, 2.4, 0.74],
          [-2.4, 0.85, 2.53, 0.96],
          [1.84, 0.85, 2.53, 0.96],
          [3.1, 0.8, 2.35, 0.2],
        ]
      : [
          [-3.14, 1.12, 1.96, 0.68],
          [-2.56, 1.11, 2.48, 1.08],
          [1.96, 1.12, 2.49, 1.19],
          [3.35, 1.05, 1.99, 0.23],
        ],
    skin,
  );
  for (const s of [-1, 1]) {
    if (tank) {
      const z = s * 1.22;
      box(0, 0.52, z, 5.25, 0.84, 0.48, rubber);
      for (let j = 0; j < 6; j++)
        wheel(b, (j - 2.5) * 0.8, 0.47, z, 0.386, 0.55, false);
      for (const end of [-1, 1]) {
        wheel(b, 2.59 * end, 0.59, z, 0.315, 0.55, false);
        for (let j = 0; j < 9; j++) {
          const a = -1.24 + j * 0.34;
          box(
            end * (2.59 + 0.355 * Math.cos(a)),
            0.59 + 0.355 * Math.sin(a),
            z,
            0.095,
            0.105,
            0.63,
            iron,
            a * end,
          );
        }
      }
      for (let j = 0; j < 34; j++) {
        const x = (j - 16.5) * 0.15;
        box(
          x,
          0.082 + Math.max(0, Math.abs(x) - 2) * 0.27,
          z,
          0.136,
          0.092,
          0.64,
          iron,
        );
        box(
          x,
          0.049 + Math.max(0, Math.abs(x) - 2) * 0.27,
          z,
          0.06,
          0.065,
          0.69,
          0x51534d,
        );
      }
      box(0, 1.19, z, 5.78, 0.22, 0.71, deep);
      for (let j = 0; j < 11; j++) {
        const x = (j - 5) * 0.509;
        box(x, 0.89, s * 1.527, 0.5, 0.58, 0.088, j === 0 ? iron : deep);
        box(x, 1.139, s * 1.591, 0.49, 0.41, 0.088, skin);
        box(x, 1.332, z, 0.49, 0.075, 0.62, j % 4 ? olive : light);
        for (const v of [-1, 1])
          box(x + v * 0.176, 1.23, s * 1.64, 0.04, 0.04, 0.018, bolt);
      }
      for (let i = 0; i < 5; i++)
        for (let j = 0; j < 4; j++)
          box(
            1.86 + i * 0.23,
            1.375 - i * 0.081,
            s * (0.155 + 0.305 * j),
            0.212,
            0.108,
            0.292,
            (i + j) % 3 ? olive : deep,
            -0.34,
          );
      for (let j = 0; j < 7; j++)
        box(-2.39, 0.69 + j * 0.119, s * 1.72, 1.58, 0.038, 0.045, olive);
      for (let j = 0; j < 4; j++)
        box(-3.12 + j * 0.49, 1.045, s * 1.702, 0.042, 0.8, 0.046, deep);
      box(0.93, 0.948, s * 1.65, 3.98, 0.072, 0.036, iron);
      box(0.93, 0.765, s * 1.606, 3.98, 0.267, 0.082, skin);
      box(2.82, 1.19, s * 1.3, 0.51, 0.096, 0.64, skin, -0.53);
      box(2.84, 0.87, s * 1.25, 0.16, 0.51, 0.61, rubber, 0.28);
      tube(-3.13, 1.05, s * 0.76, 0.296, 1.04, olive, 2);
      for (const zOff of [-0.4, 0.4])
        tube(-3.13, 1.05, s * (0.76 + zOff), 0.306, 0.06, iron, 2);
    } else {
      for (const x of [-2.27, -1, 1, 2.27]) {
        wheel(b, x, 0.572, s * 1.14, 0.55, 0.488, true);
        box(x, 1.175, s * 1.22, 1.23, 0.09, 0.38, deep);
      }
      box(0.03, 1.03, s * 1.21, 0.83, 0.88, 0.12, deep);
      box(0.03, 1.04, s * 1.285, 0.74, 0.75, 0.054, olive);
      for (const x of [-1.97, -1.31, -0.66, 0.61, 1.28]) {
        box(x, 1.39, s * 1.193, 0.29, 0.16, 0.087, deep);
        box(x, 1.42, s * 1.224, 0.19, 0.096, 0.061, rubber);
      }
      // Armoured windshield frame follows the slope of the bow.
      box(2.354, 1.58, 0.489 * s, 0.523, 0.056, 0.812, 0x829895, -0.377);
      box(2.359, 1.606, 0.489 * s, 0.429, 0.027, 0.713, glazing, -0.377);
      box(2.108, 1.708, 0.489 * s, 0.119, 0.052, 0.835, deep, -0.15);
      box(2.59, 1.574, 1.018 * s, 0.123, 0.193, 0.162, iron);
      box(2.68, 1.594, 1.018 * s, 0.062, 0.141, 0.129, light);
      for (const x of [-1.62, 1.62]) {
        for (const dx of [-0.11, 0.11])
          box(x + dx, 0.88, 1.382 * s, 0.041, 0.44, 0.05, olive);
        box(x, 0.67, 1.382 * s, 0.26, 0.045, 0.05, light);
      }
      box(0.04, 1.11, 1.327 * s, 0.76, 0.045, 0.035, deep);
      box(-0.12, 1.28, 1.33 * s, 0.2, 0.04, 0.05, light);
      box(-0.48, 1.66, 1.02 * s, 4.76, 0.062, 0.1, olive);
      for (let j = 0; j < 4; j++)
        box(1.47, 1.735, s * (0.19 + j * 0.176), 0.19, 0.103, 0.119, glazing);
      box(2.78, 1.32, s * 0.49, 0.14, 0.12, 0.87, olive);
      for (let j = 0; j < 6; j++)
        box(
          2.96,
          1.261,
          s * (0.082 + 0.16 * j),
          0.49,
          0.07,
          0.07,
          olive,
          -0.37,
        );

      tube(-2.87, 1.59, s * 0.73, 0.125, 1.18, iron);
    }
    box(
      2.68,
      tank ? 1.19 : 1.42,
      s * (tank ? 0.748 : 0.92),
      0.17,
      0.148,
      0.27,
      deep,
    );
    box(
      2.78,
      tank ? 1.19 : 1.42,
      s * (tank ? 0.748 : 0.92),
      0.043,
      0.095,
      0.186,
      white,
    );
    for (let j = 0; j < 14; j++)
      box(
        -2.4 + 0.081 * j,
        tank ? 1.36 : 1.675,
        0.45 * s,
        0.052,
        0.056,
        0.73,
        iron,
      );
  }
  if (!tank) {
    t.tube(0, 0.067, 0, 0.68, 0.152, deep, 1, 12);
    t.hull(
      [
        [-0.69, 0.25, 0.79, 0.19],
        [-0.44, 0.36, 0.95, 0.49],
        [0.36, 0.36, 0.95, 0.49],
        [0.598, 0.264, 0.67, 0.26],
      ],
      skin,
    );
    t.tube(-0.048, 0.638, 0, 0.328, 0.085, olive, 1, 10);
    t.box(0.36, 0.563, 0.29, 0.26, 0.203, 0.179, deep);
    t.box(0.5, 0.58, 0.29, 0.045, 0.145, 0.122, 0xbfd2d6);
    for (const s of [-1, 1]) {
      t.box(0.163, 0.443, 0.485 * s, 0.247, 0.111, 0.038, deep);
      t.box(0.161, 0.46, 0.509 * s, 0.179, 0.064, 0.017, 0x75939d);
    }
    t.box(0.51, 0.347, 0, 0.286, 0.232, 0.287, deep);
    t.tube(1.214, 0.357, 0, 0.038, 1.302, rubber);
    t.tube(0.777, 0.357, 0, 0.072, 0.361, iron);
    t.tube(1.84, 0.357, 0, 0.052, 0.17, iron);
    return;
  }
  const r = 1;
  t.tube(0, 0.15, 0, 1.18 * r, 0.36, deep, 1, 16, 1.1 * r);
  t.tube(-0.09, 0.425, 0, 1.14 * r, 0.37, olive, 1, 12, 0.87 * r);
  for (let j = 0; j < 22; j++) {
    const a = (tau * j) / 22,
      x = Math.cos(a) * r,
      z = Math.sin(a) * r;
    if (Math.abs(z) < 0.18 && x > 0) continue;
    t.box(
      1.081 * x,
      0.358,
      1.03 * z,
      0.25,
      0.38,
      0.291 * r,
      j % 5 ? olive : light,
      0.45,
      -a,
    );
    t.box(0.95 * x, 0.565, 0.92 * z, 0.273, 0.113, 0.277 * r, deep, 0.38, -a);
    t.box(1.19 * x, 0.39, 1.145 * z, 0.1, 0.047, 0.048, bolt, 0.3, -a);
  }
  t.box(-r - 0.19, 0.356, 0, 0.51, 0.55, 1.39 * r, deep);
  for (const s of [-1, 1]) {
    t.tube(-0.1, 0.661, 0.425 * r * s, 0.32 * r, 0.114, deep, 1, 12);
    t.tube(-0.1, 0.737, 0.425 * r * s, 0.29 * r, 0.048, olive, 1, 12);
    t.box(0.348, 0.669, 0.45 * r * s, 0.254, 0.193, 0.31, deep);
    t.box(0.481, 0.678, 0.45 * r * s, 0.025, 0.089, 0.235, windowBlue);
    for (let i = 0; i < 4; i++)
      t.box(
        -0.55 + i * 0.126,
        0.573,
        s * r,
        0.095,
        0.32,
        0.113,
        iron,
        0.36,
        0,
        -s * 0.478,
      );
    for (let j = 0; j < 4; j++)
      t.box(-r - 0.39, 0.33, s * j * 0.199 * r, 0.135, 0.601, 0.033, iron);
  }
  t.tube(-0.49, 1.019, -0.39, 0.012, 0.79, iron, 1, 6);
  t.tube(-0.139, 0.886, 0.39, 0.066, 0.329, iron, 1);
  t.box(0.023, 1.045, 0.39, 0.564, 0.128, 0.139, iron);
  t.tube(0.644, 1.079, 0.39, 0.031, 0.89, rubber);
  t.box(-0.013, 1.07, 0.545, 0.25, 0.216, 0.16, light);
  {
    t.box(1.02, 0.37, 0, 0.639, 0.396, 0.47, deep);
    for (const [x, len, rad, col] of [
      [2.97, 3.54, 0.085, olive],
      [1.42, 0.372, 0.145, deep],
      [2.46, 0.52, 0.123, deep],
      [4.62, 0.291, 0.11, 0xb69b77],
      [4.776, 0.02, 0.073, 0x080908],
    ])
      t.tube(x, 0.39, 0, rad, len, col);
    for (const x of [1.73, 2.15, 2.76, 3.22, 3.68, 4.14, 4.51])
      t.tube(x, 0.39, 0, 0.097, 0.043, iron);
  }
}
// Aircraft share the hinge convention, but have separate airframes.
function helicopter(b, r, t, gun) {
  const { box, tube, hull, beam, polygon } = b,
    trim = gun ? 0x878a9a : 0x455b48,
    edge = gun ? 0xbbbece : 0x88917a;
  const span = gun ? 4.25 : 4.83,
    count = gun ? 4 : 5;
  hull(
    [
      [-5.13, 1.81, 0.16, 0.22],
      [-4.53, 1.76, 0.29, 0.315],
      [-1.42, 1.54, 0.63, 0.66],
      [-0.83, 1.52, 0.81, 0.76],
    ],
    skin,
  );
  hull(
    [
      [-5.26, 2.77, 0.12, 0.343],
      [-5.02, 2.385, 0.24, 1.237],
      [-4.78, 2.23, 0.226, 1.083],
      [-4.25, 1.823, 0.265, 0.29],
    ],
    skin,
  );
  box(-4.218, 1.85, 0, 0.526, 0.072, gun ? 2.16 : 1.55, skin);
  tube(-5.04, 2.72, 0, 0.106, 0.535, iron, 2);
  t.tube(0, 0, 0, 0.124, 0.174, rubber, 2);
  const blades = gun ? 4 : 3;
  for (let k = 0; k < blades; k++) {
    const a = (k * tau) / blades + 0.26;
    t.box(
      0.385 * Math.cos(a),
      0.385 * Math.sin(a),
      0,
      0.69,
      0.077,
      0.034,
      gun ? trim : iron,
      a,
    );
    t.box(
      0.686 * Math.cos(a),
      0.686 * Math.sin(a),
      0,
      0.05,
      0.083,
      0.036,
      edge,
      a,
    );
  }
  const mast = gun ? 0.02 : 0.29;
  tube(mast, 2.672, 0, 0.086, 0.557, iron, 1);
  for (let k = 0; k < 3; k++)
    tube(mast, 2.63 + k * 0.117, 0, 0.193 - k * 0.022, 0.064, trim, 1);
  r.tube(0, 0, 0, 0.274, 0.14, iron, 1);
  r.tube(0, 0.09, 0, 0.171, 0.09, trim, 1);
  for (let k = 0; k < count; k++) {
    const a = (tau * k) / count + 0.25,
      x = Math.cos(a),
      z = Math.sin(a);
    r.box(0.321 * x, 0, 0.321 * z, 0.467, 0.107, 0.116, iron, 0, -a);
    r.box(
      ((span + 0.45) * x) / 2,
      0.01,
      ((span + 0.45) * z) / 2,
      span - 0.45,
      0.045,
      0.193,
      gun ? 0xa9aebe : 0x494941,
      0,
      -a,
    );
    r.box(
      (span - 0.092) * x,
      0.013,
      (span - 0.092) * z,
      0.189,
      0.051,
      0.195,
      gun ? 0xd4d8df : 0x928e79,
      0,
      -a,
    );
  }
  if (gun) {
    hull(
      [
        [-1.95, 1.51, 0.64, 0.69],
        [-1.15, 1.46, 1.04, 1.33],
        [0.22, 1.33, 0.943, 1.53],
        [1.14, 1.128, 0.818, 1.193],
        [2.43, 0.96, 0.723, 0.981],
        [3.17, 0.958, 0.586, 0.582],
        [3.49, 0.97, 0.387, 0.346],
      ],
      skin,
    );
    hull(
      [
        [-1.57, 2.089, 0.78, 0.307],
        [-0.76, 2.217, 0.936, 0.629],
        [0.364, 2.173, 0.883, 0.741],
        [0.95, 1.916, 0.752, 0.483],
      ],
      skin,
    );
    // Two stepped cockpits with separate windshield, side panels and sill.
    const hoops = [
      [0.47, 1.81, 2.365, 0.394],
      [1.31, 1.58, 2.285, 0.38],
      [1.749, 1.434, 2.01, 0.332],
      [2.313, 1.3, 1.92, 0.309],
      [2.871, 1.227, 1.304, 0.259],
    ];
    b.loft(
      hoops.map(([x, bot, top, w]) => [
        [x, bot, -w - 0.025],
        [x, top, -w * 0.814],
        [x, top, w * 0.814],
        [x, bot, w + 0.025],
      ]),
      glazing,
    );
    for (const [x, bot, top, w] of hoops)
      beam([x, top, -w * 0.85], [x, top, w * 0.85], 0.027, edge);
    for (const s of [-1, 1]) {
      const lower = hoops.map(([x, bot, top, w]) => [x, bot, s * (w + 0.025)]),
        upper = hoops.map(([x, bot, top, w]) => [x, top, s * w * 0.814]);
      upper.forEach((v, i) => {
        beam(lower[i], v, 0.028, edge);
        if (i > 0) {
          beam(upper[i - 1], v, 0.035, edge);
          beam(lower[i - 1], lower[i], 0.046, trim);
        }
      });
      box(1.962, 0.972, s * 0.394, 0.788, 0.539, 0.052, trim);
      box(1.962, 0.972, s * 0.425, 0.728, 0.481, 0.025, skin);
      box(2.18, 1.079, s * 0.45, 0.168, 0.044, 0.03, iron);
      tube(-0.574, 1.92, s * 0.558, 0.334, 1.96, skin, 0, 8);
      tube(-1.6, 1.92, s * 0.558, 0.297, 0.286, trim, 0, 8, 0.35);
      tube(-1.756, 1.92, s * 0.558, 0.229, 0.034, iron, 0, 8);
      tube(0.414, 1.92, s * 0.558, 0.254, 0.042, iron, 0, 8);
      for (let j = 0; j < 6; j++)
        box(-0.83 + j * 0.15, 1.912, s * 0.892, 0.044, 0.26, 0.021, trim);
      box(0.104, 1.198, s * 1.043, 1.14, 0.161, 1.274, skin, 0, -0.071 * s);
      box(0.024, 1.237, s * 1.683, 0.84, 0.226, 0.069, trim);
      tube(0.121, 0.879, s * 1.363, 0.178, 1.371, trim, 0, 12);
      tube(0.81, 0.879, s * 1.363, 0.169, 0.019, iron);
      for (let j = 0; j < 7; j++) {
        const a = (tau * j) / 7;
        tube(
          0.83,
          0.879 + 0.107 * Math.sin(a),
          s * 1.363 + 0.107 * Math.cos(a),
          0.037,
          0.025,
          bolt,
        );
      }
      for (let j = 0; j < 2; j++)
        for (let k = 0; k < 2; k++) {
          const z = s * (0.764 + j * 0.194),
            y = 0.692 - 0.213 * k;
          box(0.11, 0.81, z, 0.294, 0.512, 0.083, trim);
          tube(0.082, y, z, 0.091, 1.469, 0x242323);
          tube(0.37, y, z, 0.089, 0.092, 0xb18a3d);
        }
      for (const x of [-0.967, 1.256])
        beam([x, 0.72, s * 0.311], [x - 0.193, 0.092, s * 0.756], 0.053, trim);
      box(0.122, 0.08, s * 0.756, 3.669, 0.107, 0.108, trim);
      beam([1.943, 0.082, s * 0.756], [2.253, 0.228, s * 0.756], 0.052, trim);
      for (let k = 0; k < 5; k++)
        box(-1.17, 1.081 + k * 0.075, 0.53 * s, 0.378, 0.04, 0.021, 0x626371);
    }
    tube(3.144, 1.285, 0, 0.246, 0.349, trim, 1, 10);
    box(3.365, 1.279, 0, 0.065, 0.187, 0.241, glazing);
    tube(2.957, 0.52, 0, 0.217, 0.364, trim, 1);
    for (let k = 0; k < 3; k++)
      tube(
        3.375,
        0.466 + 0.045 * Math.cos((k * tau) / 3),
        0.045 * Math.sin((k * tau) / 3),
        0.026,
        1.094,
        iron,
      );
    tube(3.79, 0.466, 0, 0.087, 0.067, iron);
  } else {
    hull(
      [
        [-2.23, 1.596, 0.697, 0.793],
        [-1.49, 1.403, 1.608, 1.409],
        [-1.12, 1.354, 1.76, 1.576],
        [1.954, 1.354, 1.76, 1.576],
        [2.55, 1.284, 1.536, 1.373],
        [2.851, 1.127, 1.215, 0.974],
        [3.17, 1.023, 1.053, 0.796],
        [3.445, 1.012, 0.795, 0.608],
        [3.558, 1.041, 0.46, 0.441],
      ],
      skin,
    );
    hull(
      [
        [-1.331, 2.091, 0.946, 0.248],
        [-0.52, 2.232, 1.342, 0.547],
        [0.981, 2.303, 1.319, 0.561],
        [1.986, 2.091, 0.867, 0.348],
      ],
      skin,
    );
    box(0.62, 0.568, 0, 3.27, 0.079, 1.24, 0x577d79);
    for (const s of [-1, 1]) {
      tube(1.166, 2.244, s * 0.418, 0.322, 1.909, skin, 0, 10);
      tube(2.11, 2.244, s * 0.418, 0.329, 0.112, trim, 0, 10);
      tube(2.175, 2.244, s * 0.418, 0.253, 0.023, rubber, 0, 10);
      tube(2.192, 2.244, s * 0.418, 0.125, 0.061, iron);
      tube(-0.522, 2.255, s * 0.664, 0.194, 0.48, iron, 2);
      tube(-0.522, 2.255, s * 0.922, 0.141, 0.04, rubber, 2);
      tube(0.638, 0.822, s * 0.84, 0.166, 2.854, skin);
      box(1.491, 1.337, s * 0.89, 0.84, 1.117, 0.035, trim);
      box(1.491, 1.337, s * 0.914, 0.783, 1.058, 0.026, skin);
      box(1.687, 1.198, s * 0.942, 0.136, 0.038, 0.028, iron);
      for (const x of [-0.524, 0.074, 0.675, 1.491]) {
        tube(x, 1.494, s * 0.925, 0.175, 0.057, trim, 2, 12);
        tube(x, 1.494, s * 0.964, 0.138, 0.025, glazing, 2, 12);
      }
      star(b, -1.048, 1.389, 0.889 * s, 0.28, s);
      polygon(
        [
          [2.068, 1.889, s * 0.897],
          [2.566, 1.868, s * 0.821],
          [2.937, 1.862, s * 0.502],
          [2.968, 1.886, 0],
          [2.068, 1.98, 0],
        ],
        skin,
      );
      polygon(
        [
          [2.758, 1.33, s * 0.791],
          [3.421, 1.327, s * 0.566],
          [3.43, 1.108, s * 0.404],
          [2.758, 1.108, s * 0.683],
        ],
        skin,
      );
      const panes = [
        [
          [2.048, 1.32, 0.89],
          [2.068, 1.889, 0.897],
          [2.566, 1.868, 0.821],
          [2.758, 1.33, 0.791],
        ],
        [
          [2.765, 1.33, 0.764],
          [2.566, 1.868, 0.821],
          [2.937, 1.862, 0.502],
          [3.421, 1.327, 0.566],
        ],
        [
          [3.421, 1.327, 0.566],
          [2.937, 1.862, 0.502],
          [2.968, 1.886, 0],
          [3.548, 1.34, 0],
        ],
      ];
      for (const panel of panes) {
        const verts = panel.map(([x, y, z]) => [x, y, s * z]);
        polygon(verts, glazing);
        verts.forEach((p, i) => beam(p, verts[(i + 1) % 4], 0.029, edge));
      }
      beam([-0.762, 1.377, 0.893 * s], [-0.979, 0.279, 1.247 * s], 0.066, iron);
      beam([-0.151, 0.752, 0.814 * s], [-0.979, 0.279, 1.247 * s], 0.042, trim);
      wheel(b, -0.979, 0.281, s * 1.247, 0.28, 0.21, false);
      wheel(b, 2.69, 0.176, 0.129 * s, 0.175, 0.131, false);
      box(3.492, 1.108, 0.344 * s, 0.094, 0.131, 0.126, white);
    }
    tube(2.69, 0.487, 0, 0.073, 0.644, iron, 1);
  }
}

function aircraft(b) {
  const { hull, beam, box, tube, loft } = b,
    blue = 0x9abec1,
    tip = 0x477246;
  hull(
    [
      [-4.056, 1.486, 0.273, 0.324],
      [-2.81, 1.426, 0.756, 0.792],
      [-0.562, 1.187, 1.115, 1.191],
      [1.536, 1.179, 1.096, 1.21],
      [2.43, 1.21, 0.85, 0.951],
      [3.233, 1.122, 0.721, 0.766],
      [4.289, 0.888, 0.292, 0.286],
      [4.519, 0.84, 0.065, 0.09],
    ],
    skin,
  );
  hull(
    [
      [-2.72, 1.737, 0.376, 0.112],
      [0.714, 1.824, 0.692, 0.368],
      [1.881, 1.795, 0.808, 0.56],
      [2.22, 1.571, 0.726, 0.321],
    ],
    skin,
  );
  const canopy = [
    [1.872, 1.635, 2.067, 0.371],
    [2.443, 1.597, 2.063, 0.341],
    [2.716, 1.47, 1.942, 0.322],
    [3.218, 1.404, 1.529, 0.243],
  ];
  loft(
    canopy.map(([x, bot, top, w]) => [
      [x, bot, -w],
      [x, top, -w * 0.722],
      [x, top, w * 0.722],
      [x, bot, w],
    ]),
    glazing,
  );
  const fin = (base, l, r, height, L, R, c) =>
    loft(
      [
        [base, l, r],
        [height, L, R],
      ].map(([y, a, b]) => [
        [a, y, -0.089],
        [b, y, -0.089],
        [b, y, 0.089],
        [a, y, 0.089],
      ]),
      c,
    );
  fin(1.626, -3.824, -1.92, 3.019, -3.748, -3.194, skin);
  fin(3.017, -3.748, -3.194, 3.261, -3.725, -3.357, tip);
  for (const s of [-1, 1]) {
    star(b, -3.325, 2.502, s * 0.09, 0.207, s);
    beam([-3.55, 1.775, s * 0.093], [-3.566, 2.939, s * 0.093], 0.012, deep);
    // Stencil numerals on both sides of the fin.
    for (const [i, digit] of ["0110000", "1111110", "1101101"].entries()) {
      const x = -2.626 - i * 0.112;
      const bars = [
        [0, 0.072, 0],
        [0.041, 0.036, 1],
        [0.041, -0.036, 1],
        [0, -0.072, 0],
        [-0.041, -0.036, 1],
        [-0.041, 0.036, 1],
        [0, 0, 0],
      ];
      bars.forEach(([u, v, k], j) => {
        if (digit[j] === "1")
          box(
            x - u * s,
            1.932 + v,
            0.093 * s,
            k ? 0.018 : 0.093,
            k ? 0.075 : 0.018,
            0.012,
            0xcac6a9,
          );
      });
    }
    const spar = (x, y, z, w, xx, yy, zz, ww, h, c) =>
      loft(
        [
          [x, y, z, w, h],
          [xx, yy, zz, ww, h * 0.48],
        ].map(([a, b, d, f, k]) => [
          [a - f / 2, b - k, s * d],
          [a - f / 2, b + k, s * d],
          [a + f / 2, b + k, s * d],
          [a + f / 2, b - k, s * d],
        ]),
        c,
      );
    spar(-2.87, 1.446, 0.09, 1.236, -3.487, 1.467, 1.87, 0.548, 0.067, olive);
    spar(0.033, 1.424, 0.434, 2.204, -0.993, 1.29, 4.724, 0.901, 0.091, skin);
    spar(0.033, 1.342, 0.434, 2.204, -0.993, 1.25, 4.724, 0.901, 0.043, blue);
    beam([-1.017, 1.514, 0.532 * s], [-1.35, 1.333, 4.64 * s], 0.017, deep);
    star(b, -0.808, 1.393, 3.823 * s, 0.272, s, true);
    tube(-1.064, 1.282, 4.721 * s, 0.072, 1.187, tip);
    tube(-0.516, 1.282, 4.721 * s, 0.075, 0.123, white);
    tube(-0.412, 1.238, s * 0.701, 0.425, 3.578, skin, 0, 10, 0.482);
    tube(-0.412, 1.028, s * 0.706, 0.312, 3.587, blue, 0, 10);
    tube(1.396, 1.238, s * 0.701, 0.407, 0.056, iron, 0, 10);
    tube(1.435, 1.238, s * 0.701, 0.318, 0.04, 0x151b18, 0, 10);
    tube(-2.32, 1.255, s * 0.701, 0.337, 0.386, iron, 0, 10, 0.416);
    tube(-2.516, 1.255, s * 0.701, 0.255, 0.026, rubber);
    for (let i = 0; i < 4; i++) {
      const z = s * (1.412 + 0.809 * i),
        x = -0.031 - i * 0.233;
      box(x, 1.17 - 0.03 * i, z, 0.892, 0.29, 0.118, blue, -0.019);
      tube(x, 0.983 - 0.033 * i, z, 0.109, 1.232, blue);
      tube(x + 0.756, 0.983 - 0.033 * i, z, 0.111, 0.28, blue, 0, 8, 0.029);
      box(x - 0.517, 0.983 - 0.033 * i, z, 0.217, 0.289, 0.039, 0x81a8af);
    }
    canopy.forEach(([x, bot, top, w], i) => {
      const u = [x, top, w * 0.722 * s],
        v = [x, bot, w * s];
      beam(u, v, 0.027, olive);
      if (i > 0) {
        const [a, d, e, f] = canopy[i - 1];
        beam([a, e, f * 0.722 * s], u, 0.023, olive);
        beam([a, d, f * s], v, 0.024, light);
      }
    });
    beam([-0.311, 0.793, 0.583 * s], [-0.826, 0.235, 0.876 * s], 0.062, iron);
    box(-0.48, 0.546, s * 0.659, 0.487, 0.511, 0.047, blue);
    wheel(b, -0.826, 0.22, s * 0.91, 0.218, 0.204, false);
  }
  tube(2.297, 0.525, 0, 0.056, 0.727, iron, 1);
  box(2.364, 0.493, -0.192, 0.361, 0.357, 0.041, olive, 0.294);
  wheel(b, 2.297, 0.155, 0, 0.155, 0.153, false);
  tube(4.541, 0.844, 0, 0.017, 0.527, iron);
}
export function model(id) {
  const body = new T.Group(),
    b = assembly(id),
    r = assembly(id),
    t = assembly(id);
  const turret = new T.Group(),
    rotor = new T.Group(),
    tail = new T.Group();
  if (id < 2) {
    armor(b, t, id === 0);
    turret.add(t.mesh());
    turret.position.set(0.131, id === 0 ? 1.357 : 1.686, 0);
    if (id === 1) turret.position.x = 0.42;
  } else if (id < 4) {
    helicopter(b, r, t, id === 3);
    rotor.add(r.mesh());
    tail.add(t.mesh());
    rotor.position.set(id === 2 ? 0.29 : 0.02, 2.95, 0);
    tail.position.set(-5.04, 2.72, -0.19);
  } else aircraft(b);
  body.add(b.mesh(), turret, rotor, tail);
  body.userData = { turret, rotor, tail };
  return body;
}
