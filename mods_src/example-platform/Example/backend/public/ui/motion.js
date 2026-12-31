let scrollFrame;
function glide(target) {
  cancelAnimationFrame(scrollFrame);
  const start = performance.now(),
    from = scrollY;
  const end = () =>
    Math.max(
      0,
      Math.min(
        document.documentElement.scrollHeight - innerHeight,
        target.getBoundingClientRect().top +
          scrollY -
          24 -
          (parseFloat(getComputedStyle(target).scrollMarginTop) || 0),
      ),
    );
  const ms = Math.min(1300, 560 + Math.abs(from - end()) * 0.15);
  const controller = new AbortController();
  function stop() {
    controller.abort();
    cancelAnimationFrame(scrollFrame);
  }
  for (const event of ["pointerdown", "wheel", "touchstart", "keydown"])
    window.addEventListener(event, stop, {
      passive: true,
      signal: controller.signal,
    });
  function draw(now) {
    const t = matchMedia("(prefers-reduced-motion: reduce)").matches
      ? 1
      : Math.max(0, Math.min(1, (now - start) / ms));
    scrollTo({
      top:
        from + (end() - from) * (t < 0.5 ? 4 * t ** 3 : 1 - 4 * (1 - t) ** 3),
      behavior: "instant",
    });
    if (t < 1) scrollFrame = requestAnimationFrame(draw);
    else stop();
  }
  draw(start);
}
function social(parent, urls) {
  const items = [
    ["Telegram", "Новости и анонсы", "#36abee", "https://telegram.org/"],
    ["Discord", "Общение и отряды", "#7782ff", "https://discord.com/"],
    ["YouTube", "Ролики и обзоры", "#ff4343", "https://www.youtube.com/"],
    ["TikTok", "Короткие видео", "#37efe2", "https://www.tiktok.com/"],
  ];
  const wrap = el("div", null, "f-social"),
    list = el("ul"),
    stage = el("div", null, "f-social-stage"),
    canvas = el("canvas"),
    ctx = canvas.getContext("2d");
  stage.append(canvas);
  wrap.append(list, stage);
  parent.append(wrap);
  canvas.width = canvas.height = 512;
  const shapes = [
    "M0 8L15.5 1L12 15L7 11L4 14L4 10L13 4L7 10L5 12L6 10L11 6L4 9Z",
    "M1 12L3 4L7 3L7 4L9 4L9 3L13 4L15 12L12 14L11 12L5 12L4 14Z M4 8H6V10H4Z M10 8H12V10H10Z",
    "M1 4H15V12H1Z M6 5L11 8L6 11Z",
    "M8 1H11Q11 4 15 4V7L11 6V11A5 5 0 1 1 7 6V9A2 2 0 1 0 8 11Z",
  ];
  let index = -1,
    paused = false,
    visible = false,
    raf,
    particles = [];
  const reduced = matchMedia("(prefers-reduced-motion: reduce)").matches;
  function choose(i) {
    if (index === i) return;
    index = i;
    Array.from(list.children).forEach((li, k) =>
      li.firstChild.toggleAttribute("data-on", k === i),
    );
    const points = [];
    const path = new Path2D(shapes[i]);
    for (let x = 0; x < 16; x++)
      for (let y = 0; y < 16; y++)
        if (ctx.isPointInPath(path, x + 0.5, y + 0.5, "evenodd"))
          points.push({ x: x * 30 + 31, y: y * 30 + 31 });
    points.sort(() => Math.random() - 0.5);
    while (particles.length < points.length) {
      const a = Math.random() * 6.28,
        r = 300 + 600 * Math.random();
      particles.push({
        x: 256 + r * Math.cos(a),
        y: 256 + r * Math.sin(a),
        s: 0,
        vx: 0,
        vy: 0,
      });
    }
    particles.forEach((p, k) => {
      p.goal = points[k];
      p.wait = Math.random() * 12;
    });
    if (reduced) draw();
  }
  const cursor = { x: -500, y: -500 };
  canvas.onpointermove = (e) => {
    const rect = canvas.getBoundingClientRect();
    const scale = 512 / Math.min(rect.height, rect.width);
    cursor.x = (e.clientX - rect.left - rect.width * 0.5) * scale + 256;
    cursor.y = (e.clientY - rect.top - rect.height * 0.5) * scale + 256;
  };
  canvas.onpointerleave = () => (cursor.x = -500);
  function draw() {
    ctx.clearRect(0, 0, 512, 512);
    for (const p of particles) {
      if (!reduced && p.wait-- > 0) continue;
      if (p.goal) {
        const { x, y } = p.goal;
        const dx = p.x - cursor.x,
          dy = p.y - cursor.y;
        const d = Math.hypot(dx, dy) + 0.01,
          f = (Math.max(0, 1 - d / 94) * 6) / d;
        p.vx = (p.vx + (x - p.x) * 0.064 + f * dx) * 0.76;
        p.vy = (p.vy + (y - p.y) * 0.064 + f * dy) * 0.76;
        p.x = reduced ? x : p.x + p.vx;
        p.y = reduced ? y : p.y + p.vy;
      }
      p.s += ((p.goal ? 1 : 0) - p.s) * (reduced ? 1 : 0.14);
      const size = 27 * p.s;
      ctx.fillStyle = items[index][2];
      ctx.globalAlpha = 0.72 + (0.27 * p.y) / 512;
      ctx.fillRect(p.x - size / 2, p.y - size / 2, size, size);
    }
    if (visible && !reduced) raf = requestAnimationFrame(draw);
  }
  items.forEach(([name, desc, color, url], i) => {
    const li = el("li"),
      a = link("", urls?.[i] || url),
      icon = el("canvas");
    icon.width = icon.height = 16;
    const c = icon.getContext("2d");
    c.fillStyle = color;
    c.fill(new Path2D(shapes[i]), "evenodd");
    a.target = "_blank";
    a.rel = "noopener noreferrer";
    a.append(icon, el("b", name), el("span", desc), el("strong", "↗"));
    a.onpointerenter =
      a.onfocus =
      a.onclick =
        () => {
          paused = true;
          choose(i);
        };
    li.append(a);
    list.append(li);
  });
  list.onpointerleave = list.onfocusout = () => (paused = false);
  choose(0);
  new IntersectionObserver(([e]) => {
    visible = e.isIntersecting;
    cancelAnimationFrame(raf);
    if (visible) draw();
  }).observe(stage);
  if (!reduced)
    setInterval(() => {
      if (visible && !paused) choose((index + 1) % 4);
    }, 3200);
}
function animatePage() {
  const reveal = new IntersectionObserver(
    (entries) =>
      entries.forEach((e) => {
        if (e.isIntersecting) {
          e.target.dataset.in = "";
          reveal.unobserve(e.target);
        }
      }),
    { threshold: 0.15 },
  );
  for (const n of document.querySelectorAll(
    "#modes article,#leaders>*,#faq>*,#talk .f-social,.l-shop>div",
  )) {
    n.classList.add("f-rise");
    n.style.setProperty(
      "--d",
      n.matches("#leaders>:last-child") ? ".08s" : "0s",
    );
    reveal.observe(n);
  }
  document.addEventListener("click", (e) => {
    const a = e.target.closest('a[href^="#"]');
    if (!a) return;
    const t = document.getElementById(a.hash.slice(1));
    if (t) {
      e.preventDefault();
      glide(t);
    }
  });
}
