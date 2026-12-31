// Snowfall and winter ornamentation. All artwork is drawn in local pixel grids.
const Winter = (() => {
  const root = document.documentElement;
  const reduce = matchMedia("(prefers-reduced-motion: reduce)");
  let control,
    dispose,
    enabled = false;
  const now = new Date(Date.now() + 3 * 3600000);
  const day = (now.getUTCMonth() + 1) * 100 + now.getUTCDate();
  const holiday = day >= 1225 || day < 107;
  const inSeason = day >= 1201 || day < 301;
  // The switch stays available all year for previewing the festive scene.
  const variant = holiday || !inSeason ? 2 : 1;
  function random(seed) {
    return () =>
      (seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0) / 4294967296;
  }
  function layer(parent, name, w, h) {
    const c = document.createElement("canvas");
    c.setAttribute("aria-hidden", "true");
    c.className = name;
    if (w) c.width = w;
    if (h) c.height = h;
    parent?.append(c);
    return c;
  }
  function prepare(c, width, height) {
    const dpr = Math.min(devicePixelRatio, 2);
    c.width = Math.round(width * dpr);
    c.height = Math.round(height * dpr);
    const ctx = c.getContext("2d");
    ctx.scale(dpr, dpr);
    return ctx;
  }
  // Seamless hills whose lower 28 rows continue into the garage.
  function drift(back) {
    const h = back ? 32 : variant === 2 ? 50 : 59,
      w = back ? 300 : 240;
    const c = layer(null, "", w, h),
      ctx = c.getContext("2d");
    const colors = [
      "#fff",
      "#f5f9ff",
      "#e4eefb",
      "#d3e2f5",
      "#c0d3eb",
      "#a3bcda",
      "#809cc0",
      "#637fa5",
      "#4c678e",
      "#3c5479",
      "#304564",
      "#233451",
      "#18233a",
      "#131c2c",
    ];
    const rnd = random(245);
    for (let x = 0; x < w; x++) {
      const a = (2 * Math.PI * x) / w,
        crest = back ? 8 : 9;
      const surface = Math.round(
        crest +
          (back ? 3.5 : 2.65) * Math.sin(3 * a + 0.32) +
          1.85 * Math.sin(5 * a + 2) +
          1.4 * Math.cos(9 * a - 0.3) +
          0.78 * Math.cos(17 * a) +
          0.3 * rnd(),
      );
      for (let y = surface; y < h; y++) {
        const d = y - surface,
          shade = (x + y) % 2 === 0 ? 0.37 : -0.37;
        if (!back && d > 21 && rnd() < (d - 21) / 12) continue;
        const k = Math.max(
          0,
          Math.floor((d - 1.6) * 0.55 + shade + rnd() * 0.74),
        );
        ctx.fillStyle = colors[Math.min(colors.length - 1, k + (back ? 6 : 0))];
        ctx.fillRect(x, y, 1, 1);
      }
    }
    return "url(" + c.toDataURL() + ")";
  }
  function frostLine(c, width, depth, seed) {
    const rnd = random(seed);
    const w = Math.max(1, Math.round(width / 3.5));
    c.width = w;
    c.height = 8;
    const ctx = c.getContext("2d");
    let crest = 2;
    for (let x = 0; x < w; x++) {
      if (rnd() < 0.45) crest = 1 + Math.floor(rnd() * 3);
      const y = crest + Math.max(0, 2 - Math.min(x, w - 1 - x));
      ctx.fillStyle = "#fcfdff";
      ctx.fillRect(x, y, 1, 5 - y);
      ctx.fillStyle = "#d6e3f5";
      ctx.fillRect(x, 5, 1, 1);
      ctx.fillStyle = "#a9bdd7";
      if (rnd() < depth) ctx.fillRect(x, 6, 1, rnd() > 0.8 ? 2 : 1);
    }
  }
  // Trace the upper edge of each actual glyph so an edited project name still fits.
  function cap(c, span) {
    const style = getComputedStyle(span),
      size = parseFloat(style.fontSize);
    const w = span.offsetWidth,
      h = span.offsetHeight;
    if (!w || !h) return;
    const ctx = prepare(c, w + 24, h + 32);
    const mask = layer(null, "", w + 24, h + 32).getContext("2d", {
      willReadFrequently: true,
    });
    mask.font =
      style.fontWeight + " " + style.fontSize + " " + style.fontFamily;
    mask.letterSpacing = style.letterSpacing;
    const metrics = mask.measureText(span.textContent);
    const baseline =
      (h + metrics.fontBoundingBoxAscent - metrics.fontBoundingBoxDescent) *
        0.5 +
      16;
    const offset =
      style.textAlign === "right"
        ? w - metrics.width
        : style.textAlign === "center"
          ? (w - metrics.width) / 2
          : 0;
    mask.fillText(span.textContent, 12 + offset, baseline);
    const { data, width } = mask.getImageData(0, 0, w + 24, h + 32);
    const step = Math.max(3, Math.round(size * 0.035));
    const rand = random(w + 597);
    for (let x = 6; x < width; x += step) {
      let top = Infinity;
      for (let y = 0; y < 16 + h * 0.59; y++) {
        if (data[(y * width + x) * 4 + 3] > 84) {
          top = y;
          break;
        }
      }
      if (!Number.isFinite(top)) continue;
      const pile = (variant === 1 ? 2 : 1) + Math.floor(rand() * 1.5);
      const y = top - pile * step;
      ctx.fillStyle = "#fff";
      ctx.fillRect(x - step / 2, y, step, (pile + 1) * step);
      ctx.fillStyle = "#e1eaf5";
      ctx.fillRect(x - step / 2, top + step, step, step);
      ctx.fillStyle = "#a6bbd6";
      if (rand() < 0.63)
        ctx.fillRect(
          x - step / 2,
          top + 2 * step,
          step,
          step * (rand() > 0.8 ? 2 : 1),
        );
    }
  }
  function ornaments(hero, observe) {
    let idx = 0;
    for (const node of document.querySelectorAll(
      ".l-hot,.f-vtabs button,.f-card,.l-modes article,.a-next",
    )) {
      const c = layer(node, "w-frost");
      const seed = ++idx * 183;
      observe(node, () => frostLine(c, node.clientWidth - 18, 0.33, seed));
    }
    if (!hero) return;
    hero.querySelectorAll("h1 span").forEach((span) => {
      const c = layer(span, "letter-cap");
      const paint = () => cap(c, span);
      observe(span, paint);
      document.fonts.ready.then(() => {
        if (c.isConnected) paint();
      });
    });
  }
  function snowfall() {
    const c = layer(document.getElementById("root"), "w-snow");
    const ctx = c.getContext("2d");
    let flakes = [],
      w,
      h;
    function resize() {
      w = c.clientWidth;
      h = c.clientHeight;
      prepare(c, w, h);
      const rnd = random(2034);
      flakes = Array.from(
        { length: Math.min(1500, Math.round((w * h) / 2080)) },
        () => {
          const n = rnd(),
            r = n < 0.48 ? 2 : n < 0.82 ? 4 : 7;
          return {
            x: rnd() * w,
            y: rnd() * h,
            r,
            speed: 14 + r * 6 + rnd() * 16,
            a: r * 0.087 + 0.04 + rnd() * 0.18,
            phase: rnd() * 6.28,
          };
        },
      );
    }
    function draw(t) {
      ctx.clearRect(0, 0, w, h);
      ctx.fillStyle = "#ecf6ff";
      for (const p of flakes) {
        const x =
          p.x +
          12 * Math.sin(p.phase + t * 0.58) +
          Math.sin(t * 0.23 + p.y * 0.002) * 16 -
          t * p.r * 0.47;
        const y = ((p.y + t * p.speed) % (h + 16)) - 8;
        ctx.globalAlpha = p.a;
        ctx.fillRect(Math.floor(((x % w) + w) % w), Math.floor(y), p.r, p.r);
      }
    }
    return { resize, draw, c };
  }
  // Bright columns of dots move along two overlapping ribbons.
  function aurora(ctx, w, h, t, mouse) {
    const step = w < 700 ? 13 : 18;
    ctx.clearRect(0, 0, w, h);
    for (let x = step * 0.5; x < w; x += step) {
      const u = x / w,
        g = x * 0.009 + t * 0.34;
      const arc =
        0.31 +
        0.076 * Math.sin(u * 8.7 + t * 0.26) +
        0.041 * Math.sin(g * 1.6 - t * 0.62);
      const fold =
        0.5 + 0.5 * Math.sin(g * 2.15 + 1.6 * Math.sin(g * 1.38 - t * 0.65));
      const intensity =
        (0.21 + 0.79 * fold ** 2) *
        (0.83 + 0.32 * Math.cos(g * 0.86 + t * 0.28));
      for (let y = step * 0.5; y < h; y += step) {
        const v = y / h,
          dy = (v - arc) * 8,
          dx = (u - 0.5) * 2;
        const halo = Math.exp(-dy * dy * 0.64) * intensity;
        const lower =
          0.17 *
          Math.exp(-((v - 0.88) ** 2 * 22 + dx * dx * 6)) *
          (0.63 + 0.37 * Math.sin(g + v * 12));
        const dist = Math.hypot(x - mouse.x, y - mouse.y),
          repel = Math.max(0, 1 - dist / 135);
        const alpha = halo + lower + repel * 0.53;
        if (alpha < 0.019) continue;
        ctx.fillStyle =
          dy < -0.65 ? "#a4aaff" : dy < 0.92 ? "#6affe1" : "#95b8ef";
        ctx.globalAlpha = Math.min(0.94, alpha);
        const r = 1.6 + halo * 1.5 + repel * 2;
        ctx.fillRect(
          x + (x - mouse.x) * repel * 0.42,
          y + (y - mouse.y) * repel * 0.42,
          r,
          r,
        );
      }
    }
    ctx.globalAlpha = 1;
  }
  function particleLogo(hero, observe, winter) {
    const block = hero.querySelector(".emblem");
    const canvas = layer(
      block,
      winter ? "particle-mark holiday-mark" : "particle-mark",
    );
    const ctx = canvas.getContext("2d");
    const data = layer(null, "", 16, 16).getContext("2d");
    const img = new Image();
    const badge = [],
      symbol = [];
    const rgb = (x, y, color) => ({ x, y, color });
    const add = (arr, x, y, c) => arr.push(rgb(x, y, c));
    function load() {
      data.imageSmoothingEnabled = false;
      data.drawImage(img, 0, 0, 16, 16);
      const px = data.getImageData(0, 0, 16, 16).data;
      for (let y = -1; y < 16; y++)
        for (let x = 0; x < 16; x++) {
          const d = Math.abs(x - 7.5),
            i = 4 * (y * 16 + x);
          if (
            winter &&
            ((y === -1 && d < 4) ||
              (y === 0 && d < 6) ||
              (y === 1 && [3, 7, 8, 12].includes(x)) ||
              (variant === 1 && y > 0 && y < 4 && d < 7 && y < (x % 3) + 3))
          )
            add(badge, x, y, "#fafcff");
          else if (winter && y >= 1 && y < 3 && [3, 7, 12].includes(x))
            add(badge, x, y, "#bacedf");
          else if (y >= 0 && px[i + 3] > 90)
            add(
              badge,
              x,
              y,
              "rgb(" + px[i] + "," + px[i + 1] + "," + px[i + 2] + ")",
            );
        }
      canvas.classList.add("ready");
      draw(0);
    }
    img.onload = load;
    img.src = "/ui/logo.png";
    const bulbs = new Map([
      [86, "#ff7b71"],
      [104, "#ffdb6d"],
      [119, "#6cc7ff"],
      [153, "#ffda67"],
      [165, "#ff7670"],
      [185, "#75caff"],
      [197, "#ffdd72"],
      [216, "#ff8077"],
      [228, "#79c6ff"],
      [234, "#ffda67"],
    ]);
    const spreads = [1, 2, 1, 1, 2, 3, 4, 2, 3, 4, 5, 3, 4, 5, 6, 1];
    if (winter)
      for (let y = 0; y < 16; y++)
        for (let x = 0; x < 16; x++) {
          const a = Math.floor(Math.abs(x - 7.5)),
            b = Math.floor(Math.abs(y - 7.5));
          if (variant === 1) {
            const lo = Math.min(a, b),
              hi = Math.max(a, b);
            if (
              hi < 7 &&
              (!lo ||
                (lo === hi && hi < 6) ||
                (hi === lo + 3 && hi >= 4 && hi < 6))
            )
              add(symbol, x, y, hi < 3 ? "#f6fcff" : "#a6d6ff");
          } else if (a < spreads[y]) {
            const edge = a === spreads[y] - 1 && [5, 9, 13].includes(y);
            const col =
              y < 3
                ? "#ffdb70"
                : y === 15
                  ? "#793813"
                  : edge
                    ? "#f9f6ec"
                    : bulbs.get(y * 16 + x) ||
                      ((x + y * 3) % 4 === 0 ? "#528643" : "#80c467");
            add(symbol, x, y, col);
          }
        }
    const offsets = Array.from({ length: 272 }, () => ({
      x: 0,
      y: 0,
      vx: 0,
      vy: 0,
      hold: 0,
    }));
    const mouse = { x: -50, y: -50 };
    const burst = random(182);
    let previous = 0;
    const where = (e) => {
      const rect = block.getBoundingClientRect();
      return [
        ((e.clientX - rect.left) * 16) / rect.width,
        ((e.clientY - rect.top) * 16) / rect.height,
      ];
    };
    const alternate = (t) => winter && t >= 3.2 && Math.floor(t / 9) % 2 === 0;
    const inside = (x, y) => x >= 0 && x <= 16 && y >= 0 && y <= 16;
    let hovering = false;
    function move(e) {
      if (e.pointerType !== "mouse" && e.pointerType !== "pen") return;
      const [x, y] = where(e);
      const over = inside(x, y);
      // One impulse on entry. Nearby pixels continue to follow the pointer.
      if (over && !hovering && !winter) scatterAt(x, y, true);
      hovering = over;
      mouse.x = x;
      mouse.y = y;
    }
    function leave() {
      hovering = false;
      mouse.x = mouse.y = -50;
    }
    function scatter(e) {
      if (e.target.closest("button,a,input")) return;
      const [x, y] = where(e);
      if (inside(x, y)) scatterAt(x, y, false);
    }
    function scatterAt(x, y, hover) {
      const time = performance.now(),
        t = (time - start) / 1000;
      const target = alternate(t) ? symbol : badge;
      target.forEach((point, i) => {
        const state = offsets[i];
        const dx = point.x + 0.5 + state.x - x,
          dy = point.y + 0.5 + state.y - y;
        const d = Math.hypot(dx, dy) || 1;
        const speed =
          ((hover ? 0.76 : 1) * (22 + burst() * 27)) / (1 + 0.102 * d);
        state.vx = (dx * speed) / d;
        state.vy = (dy * speed) / d - (hover ? 6 : 12);
        state.hold = time + 165 + burst() * (hover ? 175 : 400);
      });
    }
    if (!reduce.matches) {
      hero.addEventListener("pointermove", move, { passive: true });
      hero.addEventListener("pointerleave", leave);
      hero.addEventListener("pointerdown", scatter);
    }
    function draw(time) {
      const now = performance.now();
      const dt = Math.max(0.001, Math.min(0.045, (now - previous) / 1000));
      previous = now;
      const size = canvas.width / 32;
      const elapsed =
        !winter || time < 3.2 ? time : time < 9 ? time - 3.2 : time % 9;
      const tree = alternate(time);
      const into = tree ? symbol : badge,
        from = !winter || tree ? badge : symbol;
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      const transition = !reduce.matches && elapsed < 1.32;
      for (
        let k = 0;
        k < (transition ? Math.max(into.length, from.length) : into.length);
        k++
      ) {
        const dest = into[k % into.length],
          src = from[k % from.length];
        if (!dest || !src) continue;
        const lag = ((k * 43) % 97) / 250;
        const a = transition
          ? Math.max(0, Math.min(1, (elapsed - lag) / 0.92))
          : 1;
        const v = 1 - (1 - a) ** 4;
        const r =
          0.78 *
          size *
          (k >= into.length ? 1 - v : k >= from.length || time < 3.2 ? v : 1);
        if (r < 0.1) continue;
        const x = dest.x + (time < 3.2 ? 0 : (src.x - dest.x) * (1 - v));
        const y = dest.y + (time < 3.2 ? 0 : (src.y - dest.y) * (1 - v));
        const drift = Math.sin(Math.PI * v);
        const o = offsets[k];
        const dx = x + 0.5 - mouse.x,
          dy = y + 0.5 - mouse.y;
        const distance = Math.hypot(dx, dy) || 0.01;
        const force =
          (winter ? 2.1 : 3.2) * Math.max(0, 1 - distance / 5.6) ** 2;
        if (o.hold < now) {
          o.vx += ((dx / distance) * force - o.x) * dt * 146;
          o.vy += ((dy / distance) * force - o.y) * dt * 146;
        }
        const drag = Math.exp(-dt * (o.hold > now ? 6 : 14));
        o.vx *= drag;
        o.vy *= drag;
        o.x += dt * o.vx;
        o.y += dt * o.vy;
        const left =
          (8 + x + 0.5 + o.x + drift * Math.sin(k * 87) * 2.1) * size - r / 2;
        const top =
          (8 + y + 1.5 + o.y + drift * Math.cos(k * 11) * 2.3) * size - r / 2;
        const glint = reduce.matches
          ? 0
          : Math.max(
              0,
              1 -
                Math.abs((((x + y) * 0.115 - time * 0.55 + 2500) % 5) - 2.5) *
                  2.4,
            );
        ctx.fillStyle = v < 0.43 && time >= 3.2 ? src.color : dest.color;
        if (glint > 0) {
          ctx.fillRect(left, top, r, r);
          ctx.fillStyle = "rgba(230,247,255," + glint * 0.36 + ")";
        }
        ctx.fillRect(left, top, r, r);
      }
    }
    const start = performance.now();
    observe(block, () => {
      canvas.width = Math.round(
        block.clientWidth * 2 * Math.min(devicePixelRatio, 2),
      );
      canvas.height = Math.round((canvas.width * 33) / 32);

      if (reduce.matches) draw(0);
    });
    return {
      draw: (time) =>
        draw(reduce.matches ? 0 : Math.max(0, (time - start) / 1000)),
      dispose() {
        img.onload = null;
        canvas.remove();
        hero.removeEventListener("pointermove", move);
        hero.removeEventListener("pointerleave", leave);
        hero.removeEventListener("pointerdown", scatter);
      },
    };
  }
  function mount() {
    dispose?.();
    const hero = document.querySelector(".landingHero");
    if (!enabled && !hero) return;
    const callbacks = new Map();
    const observer = new ResizeObserver((entries) => {
      for (const entry of entries) callbacks.get(entry.target)?.();
    });
    const observe = (node, paint) => {
      callbacks.set(node, paint);
      observer.observe(node);
      paint();
    };
    const snow = enabled ? snowfall() : null;
    if (snow) {
      observe(snow.c, () => {
        snow.resize();
        snow.draw(0);
      });
      if (hero) {
        root.style.setProperty("--w-bank", drift(false));
        root.style.setProperty("--w-bank-tall", "var(--w-bank)");
        root.style.setProperty("--w-drift-back", drift(true));
      }
      ornaments(hero, observe);
    }
    let frame = 0,
      last = 0;
    const logo = hero && particleLogo(hero, observe, enabled);
    function animate(time) {
      if (!reduce.matches) frame = requestAnimationFrame(animate);
      if (logo && scrollY < hero.offsetHeight) logo.draw(time);
      if (!snow || (time - last < 30 && !reduce.matches)) return;
      last = time;
      snow.draw(reduce.matches ? 0 : time / 1000);
    }
    function resume() {
      cancelAnimationFrame(frame);
      if (!document.hidden) animate(performance.now());
    }
    resume();
    document.addEventListener("visibilitychange", resume);
    dispose = () => {
      document.removeEventListener("visibilitychange", resume);
      cancelAnimationFrame(frame);
      observer.disconnect();
      logo?.dispose();
      document
        .querySelectorAll(".letter-cap,.w-frost,.w-snow")
        .forEach((el) => el.remove());
      for (const key of ["--w-bank", "--w-bank-tall", "--w-drift-back"])
        root.style.removeProperty(key);
      dispose = null;
    };
  }
  function apply(on) {
    enabled = on;
    if (on) root.dataset.winter = variant;
    else delete root.dataset.winter;
    document.body.classList.toggle("snowy", on);
    control.setAttribute("aria-pressed", String(on));
    control.title = on ? "Выключить зиму" : "Включить зиму";
    window.dispatchEvent(new Event("seasonchange"));
  }
  function button() {
    control = document.createElement("button");
    control.type = "button";
    control.className = "season w-switch";
    control.setAttribute("aria-label", "Зимняя тема");
    const icon = layer(control, "snow-icon", 11, 11);
    const ctx = icon.getContext("2d");
    ctx.fillStyle = "#fff";
    for (let x = 0; x <= 10; x++)
      for (let y = 0; y <= 10; y++) {
        const a = Math.abs(x - 5),
          b = Math.abs(y - 5);
        if (
          !a ||
          !b ||
          (a === b && a < 4) ||
          (a + b === 5 && Math.abs(a - b) === 3)
        )
          ctx.fillRect(x, y, 1, 1);
      }
    let stored = null;
    try {
      stored = localStorage.getItem("winter");
    } catch {}
    apply(stored === null ? inSeason : stored === "true");
    control.onclick = () => {
      apply(!enabled);
      try {
        localStorage.setItem("winter", String(enabled));
      } catch {}
      mount();
    };
    reduce.onchange = mount;
    return control;
  }
  return { button, mount, aurora };
})();
