import * as T from "./three.module.min.js";
import { model, poses } from "./vehicles.js";
import { frost } from "./finish.js";
// A broken ice edge, coarse texture and a soft fade into the dark floor.
function snowPlatform() {
  const size = 192,
    pixels = new Uint8Array(size * size * 4);
  let seed = 119;
  const rand = () =>
    (seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0) / 4294967296;
  const noise = Array.from({ length: 4096 }, rand);
  const sample = (x, y) => noise[(x & 63) + 64 * (y & 63)];
  for (let y = 0; y < size; y++)
    for (let x = 0; x < size; x++) {
      const k = 4 * (x + y * size),
        u = (x - 96) / 96,
        v = (y - 96) / 96;
      const rough =
        sample(x >> 3, y >> 3) * 0.14 +
        sample(x >> 2, y >> 2) * 0.1 +
        rand() * 0.05;
      const edge = Math.hypot(u, v);
      const light =
        rand() * 0.05 +
        sample(x >> 1, y >> 1) * 0.056 +
        sample(x >> 3, y >> 3) * 0.036;
      const value = (0.914 + light) * Math.min(1, 1.53 - edge);
      pixels[k] = 149 * value;
      pixels[k + 1] = 172 * value;
      pixels[k + 2] = 204 * value;
      pixels[k + 3] =
        255 * Math.max(0, Math.min(1, (0.727 + rough - edge) * 12));
    }
  const texture = new T.DataTexture(pixels, size, size);
  texture.colorSpace = T.SRGBColorSpace;
  texture.needsUpdate = true;
  const mesh = new T.Mesh(
    new T.PlaneGeometry(10.3, 9.3),
    new T.MeshLambertMaterial({
      map: texture,
      transparent: true,
      depthWrite: false,
      alphaTest: 0.02,
    }),
  );
  mesh.rotation.x = -Math.PI / 2;
  mesh.position.y = -0.012;
  mesh.receiveShadow = true;
  return mesh;
}
export function garage(stage) {
  const canvas = document.createElement("canvas"),
    context = canvas.getContext("webgl2", { alpha: true, antialias: true });
  if (!context) return;
  const renderer = new T.WebGLRenderer({
    canvas,
    context,
    alpha: true,
    antialias: true,
  });
  const scene = new T.Scene(),
    camera = new T.OrthographicCamera(-5, 5, 3, -3, 0.1, 80);
  lightStudio(scene, renderer);
  const ground = new T.Mesh(
    new T.PlaneGeometry(24, 22),
    new T.ShadowMaterial({ opacity: 0.38 }),
  );
  ground.rotation.x = -Math.PI / 2;
  ground.position.y = -0.018;
  ground.receiveShadow = true;
  const platform = snowPlatform();
  scene.add(ground, platform);
  const models = Array.from({ length: 5 }, (_, i) => model(i));
  const reduced = matchMedia("(prefers-reduced-motion: reduce)").matches;
  let dirty = true,
    current = -1,
    previous = -1,
    dir = 1,
    start = 0,
    last = 0,
    frame = 0,
    visible = false,
    drag = null,
    spin = 0,
    angle = 0,
    pitch = 0.29,
    target = 0.29,
    aim = 0,
    idle = 0;
  const spec = stage.parentElement.querySelector(".l-spec");
  function season() {
    frost.value = Number(document.body.classList.contains("snowy"));
    platform.visible = Boolean(frost.value);
    ground.visible = !platform.visible;
    dirty = true;
  }
  season();
  new MutationObserver(season).observe(document.body, {
    attributes: true,
    attributeFilter: ["class"],
  });
  let inset = 0;
  function resize() {
    const w = stage.clientWidth,
      h = stage.clientHeight;
    dirty = true;
    inset =
      spec && getComputedStyle(spec).position === "absolute"
        ? spec.offsetWidth + 14
        : 0;
    renderer.setPixelRatio(
      Math.min(2, Math.max(devicePixelRatio, w < 540 ? 1.75 : 1)),
    );
    renderer.setSize(w, h, false);
  }
  new ResizeObserver(resize).observe(stage);
  function draw(t) {
    if (!visible) return;
    frame = requestAnimationFrame(draw);
    if (
      current < 0 ||
      !stage.clientWidth ||
      !stage.clientHeight ||
      (reduced && !dirty)
    )
      return;
    if (t - last < 12) return;
    dirty = false;
    const dt = Math.min(0.05, (t - last) / 1000);
    last = t;
    if (!drag) {
      spin += ((!reduced && t - idle > 2200 ? -0.16 : 0) - spin) * dt * 2.2;
      angle += spin * dt;
    }
    pitch += (target - pitch) * (reduced ? 1 : dt * 8);
    const progress = reduced ? 1 : Math.min(1, (t - start) / 900);
    const flying = current === 2 || current === 3;
    const focusY = flying ? 1.68 : 1.41;
    const radius = [5.08, 4.36, 5.99, 5.99, 5.17][current];
    const halfH = Math.max(
      (radius * stage.clientHeight) / Math.max(1, stage.clientWidth - inset),
      (current < 2 ? 2.44 : flying ? 2.84 : 2.88) +
        Math.max(0, pitch - 0.3) * (flying ? 5.8 : 4.7),
    );
    camera.top = halfH;
    camera.bottom = -halfH;
    camera.right = (halfH * stage.clientWidth) / stage.clientHeight;
    camera.left = -camera.right;
    camera.updateProjectionMatrix();
    camera.position.set(0, focusY + 18 * Math.sin(pitch), 18 * Math.cos(pitch));
    camera.lookAt(0, focusY, 0);
    platform.position.x = (camera.right * inset) / stage.clientWidth;
    platform.scale.set(flying ? 1.17 : current === 1 ? 0.93 : 1, 1, 1);
    models.forEach((m, i) => {
      if (!m.visible) return;
      m.position.x =
        (camera.right * inset) / stage.clientWidth +
        (i === current
          ? dir * 12 * (1 - progress) ** 4
          : -dir * 12 * ((t - start) / 380) ** 2);
      if (i !== current && (t - start > 380 || reduced)) {
        m.visible = false;
        return;
      }
      if (i === current) m.rotation.y = angle + poses[i][0];
      const { turret, rotor, tail } = m.userData;
      turret.rotation.y += (aim - turret.rotation.y) * (reduced ? 1 : dt * 2.4);
      if (!reduced && (i === 2 || i === 3)) {
        rotor.rotation.y += dt * 7;
        tail.rotation.z += dt * 15.4;
      }
    });
    renderer.render(scene, camera);
  }
  models.forEach((m) => {
    scene.add(m);
    m.visible = false;
  });
  new IntersectionObserver(([e]) => {
    dirty = true;
    visible = e.isIntersecting;
    if (visible) idle = performance.now();
    cancelAnimationFrame(frame);
    if (visible) frame = requestAnimationFrame(draw);
  }).observe(stage);
  canvas.tabIndex = 0;
  canvas.setAttribute(
    "aria-label",
    "Вращение техники — перетащите или используйте стрелки",
  );
  canvas.onpointerdown = (e) => {
    drag = e;
    spin = 0;
    canvas.setPointerCapture(e.pointerId);
  };
  canvas.onpointermove = (e) => {
    const box = canvas.getBoundingClientRect();
    dirty = true;
    aim = Math.max(
      -0.7,
      Math.min(0.7, ((e.clientX - box.left) / box.width - 0.5) * 1.4),
    );
    if (!drag || drag.pointerId !== e.pointerId) return;
    const dx = ((e.clientX - drag.clientX) * 4.2) / Math.min(box.width, 900);
    angle += dx;
    spin = reduced ? 0 : dx * 38;
    if (e.pointerType === "mouse")
      target = Math.min(
        0.62,
        Math.max(0.02, target + (e.clientY - drag.clientY) * 0.004),
      );
    drag = e;
  };
  canvas.onpointerleave = () => {
    aim = 0;
    dirty = true;
  };
  canvas.onpointerup =
    canvas.onpointercancel =
    canvas.onlostpointercapture =
      () => {
        drag = null;
        idle = performance.now();
      };
  canvas.onkeydown = (e) => {
    if (["ArrowLeft", "ArrowRight"].includes(e.key)) {
      e.preventDefault();
      dirty = true;
      angle += e.key === "ArrowLeft" ? -0.3 : 0.3;
      idle = performance.now();
    }
  };
  canvas.onwebglcontextlost = (e) => {
    e.preventDefault();
    stage.classList.add("lost");
  };
  canvas.onwebglcontextrestored = () => {
    dirty = true;
    stage.classList.remove("lost");
  };
  stage.append(canvas);
  resize();
  return (i) => {
    dirty = true;
    previous = current;
    current = i;
    target = poses[i][1];
    if (previous < 0) pitch = target;
    dir = i > previous ? 1 : -1;
    start = performance.now() - (previous < 0 ? 1000 : 0);
    angle = spin = 0;
    const { turret, rotor, tail } = models[i].userData;
    turret.rotation.y = rotor.rotation.y = tail.rotation.z = 0;
    idle = performance.now();
    aim = 0;
    models.forEach((m, k) => (m.visible = k === current || k === previous));
  };
}

export function lightStudio(scene, renderer) {
  const key = new T.DirectionalLight(0xfff9ea, 2.82),
    rim = new T.DirectionalLight(0xffb060, 2.0);
  key.position.set(3, 7, 5);
  rim.position.set(-4, 3, -5);
  scene.add(key, rim, new T.HemisphereLight(0xe5edff, 0x8e8581, 2.25));
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = T.PCFShadowMap;
  key.castShadow = true;
  Object.assign(key.shadow.camera, {
    left: -6,
    right: 6,
    top: 6,
    bottom: -6,
    near: 0.1,
    far: 25,
  });
  key.shadow.camera.updateProjectionMatrix();
  key.shadow.mapSize.set(512, 512);
  key.shadow.normalBias = 0.018;
  key.shadow.bias = -0.0002;
}
