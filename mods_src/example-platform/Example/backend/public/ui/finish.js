import * as T from "./three.module.min.js";

// Three bands of metalwork, paint and glazing. One texel is 1/48 of a model unit.
export const skin = -1,
  glazing = -2;
const finishes = [
  [89, 98, 64],
  [96, 105, 73],
  [58, 87, 64],
  [167, 169, 186],
  [88, 101, 64],
];
const cache = new Map();
export const frost = { value: 0 };
function coat(shader) {
  shader.uniforms.frost = frost;
  shader.fragmentShader =
    "uniform float frost;\n" +
    shader.fragmentShader.replace(
      "#include <normal_fragment_begin>",
      `
   #include <normal_fragment_begin>
   // Add a cool reflection on glass and settle snow on upward-facing panels.
   vec3 worldN=inverseTransformDirection(normal,viewMatrix);
   if(vMapUv.y>0.666667) {
     float fresnel=pow(1.0-clamp(normal.z,0.0,1.0),3.0);
     diffuseColor.rgb+=vec3(.11,.18,.21)*(.17+fresnel)*(.7+.3*worldN.y);
   } else if (frost>0.0) {
     vec2 cell=floor(vMapUv*vec2(144.,432.));
     float fleck=fract(52.982*fract(dot(cell,vec2(.06711,.005837))));
     float snow=smoothstep(.56,.86,worldN.y+.16*fleck-.09);
     diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.705,.79,.9),frost*snow*(.94+.06*fleck));
   }
  `,
    );
}

export function surface(id) {
  if (cache.has(id)) return cache.get(id);
  const width = 576,
    data = new Uint8Array(width * width * 3 * 4);
  let seed = 9103 + id;
  const rand = () =>
    (seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0) / 4294967296;
  const noise = Array.from({ length: 4096 }, () => rand());
  const sample = (x, y) => noise[(x & 63) + 64 * (y & 63)];
  const stripe = [
    [2.28, 0.25, 0.54],
    [0.9, -0.35, 0.41],
    [-0.72, 0.38, 0.72],
    [-2.65, -0.42, 0.78],
    [-4.5, 0.4, 0.7],
  ];
  for (let y = 0; y < width; y++)
    for (let x = 0; x < width; x++) {
      const u = (x - 288) / 48,
        v = (y - 288) / 48;
      const p = sample(x >> 2, y >> 2),
        q = sample(x >> 4, y >> 4);
      const grain = rand(),
        f = 0.89 + 0.06 * q + 0.08 * p + 0.045 * grain;
      let tint = finishes[id];
      if (id === 2) {
        const t = Math.floor(v * 12) / 12;
        const a =
          Math.floor(u * 12) / 12 +
          0.108 * Math.sin(t * 7 + u) +
          0.09 * (p - 0.5);
        if (
          stripe.some(
            ([mid, slope, r]) =>
              Math.abs(a - mid - slope * (t - 1.26)) <
              r * 0.51 + 0.1 * Math.sin(t * 4.5 + mid),
          )
        )
          tint = [187, 151, 108];
      } else if (id === 4 && v < 0.87 + 0.04 * Math.sin(u * 2))
        tint = [148, 187, 190];
      const lineX = x % 28,
        lineY = y % 23;
      const line = lineX === 0 || lineY === 0;
      const lip = lineX === 1 || lineY === 1;
      const stud =
        (lineX === 3 && lineY % 6 === 3) || (lineY === 3 && lineX % 7 === 4);
      const paintFactor = f * (line ? 0.81 : lip ? 1.062 : stud ? 1.17 : 1);
      const reflect = 0.46 + 0.36 * Math.sin(6 * u + 7 * v) + 0.14 * grain;
      const j = 4 * (x + y * width),
        stride = 4 * width * width;
      for (let k = 0; k < 3; k++) {
        data[j + k] = Math.min(255, 255 * f * (grain < 0.024 ? 0.73 : 1));
        data[j + stride + k] = Math.min(
          255,
          Math.round(tint[k] * paintFactor + (grain > 0.997 ? 25 : 0)),
        );
        data[j + 2 * stride + k] = [13, 21, 30][k] + [21, 39, 44][k] * reflect;
      }
      data[j + 3] = data[j + stride + 3] = data[j + 2 * stride + 3] = 255;
    }
  const map = new T.DataTexture(data, width, width * 3);
  map.colorSpace = T.SRGBColorSpace;
  map.generateMipmaps = true;
  map.minFilter = T.NearestMipmapLinearFilter;
  map.magFilter = T.NearestFilter;
  map.needsUpdate = true;
  const mat = new T.MeshLambertMaterial({
    map,
    vertexColors: true,
    side: T.DoubleSide,
    flatShading: true,
  });
  mat.onBeforeCompile = coat;
  cache.set(id, mat);
  return mat;
}
