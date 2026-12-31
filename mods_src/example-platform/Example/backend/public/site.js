function makeImage(src, alt = "") {
  const picture = el("img");
  picture.src = "/ui/" + src;
  picture.alt = alt;
  return picture;
}
function drawField(hero) {
  const canvas = el("canvas"),
    ctx = canvas.getContext("2d");
  canvas.setAttribute("aria-hidden", "true");
  hero.prepend(canvas);
  const reduced = matchMedia("(prefers-reduced-motion: reduce)");
  const mouse = { x: -500, y: -500 };
  hero.onpointermove = (e) => {
    const box = hero.getBoundingClientRect();
    mouse.x = e.clientX - box.left;
    mouse.y = e.clientY - box.top;
  };
  hero.onpointerleave = () => (mouse.x = -500);
  let width,
    height,
    frame,
    visible = true;
  function paint(time) {
    ctx.clearRect(0, 0, width, height);
    if (document.body.classList.contains("snowy")) {
      Winter.aurora(ctx, width, height, time / 1000, mouse);
      if (visible && !reduced.matches) frame = requestAnimationFrame(paint);
      return;
    }
    const phase = time / 1350;
    for (let y = 10; y < height; y += 21)
      for (let x = 10; x < width; x += 21) {
        const d = Math.hypot(x - mouse.x, y - mouse.y);
        const push = Math.max(0, 1 - d / 135);
        const glow = Math.max(
          0,
          1 -
            Math.hypot(
              (x - width * 0.5) / (width * 0.62),
              (y - height * 0.68) / (height * 0.8),
            ),
        );
        const size = 1 + glow * 1.25 + push * 2;
        ctx.fillStyle =
          "rgba(255,159,83," +
          (0.035 +
            glow *
              glow *
              (0.21 + 0.15 * Math.sin(x * 0.021 + y * 0.015 + phase)) +
            push * 0.55) +
          ")";
        ctx.fillRect(
          x + (x - mouse.x) * push * 0.35,
          y + (y - mouse.y) * push * 0.35,
          size,
          size,
        );
      }
    if (visible && !reduced.matches) frame = requestAnimationFrame(paint);
  }
  function refresh() {
    cancelAnimationFrame(frame);
    paint(0);
  }
  new ResizeObserver(() => {
    width = hero.clientWidth;
    height = hero.clientHeight;
    const scale = Math.min(2, devicePixelRatio);
    canvas.width = width * scale;
    canvas.height = height * scale;
    ctx.scale(scale, scale);
    refresh();
  }).observe(hero);
  new IntersectionObserver(([entry]) => {
    visible = entry.isIntersecting;
    refresh();
  }).observe(hero);
  reduced.onchange = refresh;
  window.addEventListener("seasonchange", refresh);
}
function emblem() {
  const block = el("div", null, "emblem");
  block.setAttribute("aria-hidden", "true");
  for (let y = 0; y < 16; y++) {
    for (let x = 0; x < 16; x++) {
      const cell = el("i");
      cell.style.backgroundPosition =
        (x * 100) / 15 + "% " + (y * 100) / 15 + "%";
      cell.style.animationDelay = Math.random() * 0.55 + "s";
      block.append(cell);
    }
  }
  return block;
}
function wordmark(name) {
  const title = el("h1", null, "wordmark");
  title.setAttribute("aria-label", name);
  const letters = Array.from(name);
  const split = Math.floor(letters.length / 2);
  title.append(
    el("span", letters.slice(0, split).join("")),
    emblem(),
    el("span", letters.slice(split).join("")),
  );
  if (letters.length > 9) title.classList.add("longName");
  return title;
}
const sections = [
  ["top", "Главная", "logo.png"],
  ["garage", "Гараж", "veh-btr80.webp"],
  ["modes", "Режимы", "map.png"],
  ["shop", "Магазин", "private-key.webp"],
  ["leaders", "Лидеры", "head-0.png"],
  ["talk", "Связь", "news.png"],
];
function navigation(root, home) {
  const nav = el("nav", null, "l-hot"),
    ul = el("ul");
  nav.setAttribute("aria-label", "Разделы главной");
  const buttons = sections.map(([id, text, img], index) => {
    const li = el("li"),
      b = el("button");
    b.type = "button";
    b.setAttribute("aria-label", text);
    const icon = makeImage(img);
    if (id === "talk") {
      const plane = el("i", null, "plane");
      b.append(el("small", String(index + 1)), plane, el("span", text));
    } else b.append(el("small", String(index + 1)), icon, el("span", text));
    b.onclick = () => {
      if (!home) {
        location.assign("/#" + id);
        return;
      }
      glide(document.getElementById(id));
    };
    li.append(b);
    ul.append(li);
    return b;
  });
  nav.append(el("div", null, "l-xp"), ul);
  root.append(nav);
  if (!home) {
    const idx = {
      "/start": 0,
      "/status": 0,
      "/rules": 2,
      "/shop": 3,
      "/head": 3,
      "/news": 4,
      "/stats": 4,
      "/media": 5,
    }[route];
    if (idx !== undefined) buttons[idx].setAttribute("aria-current", "true");
    return;
  }
  const targets = sections.map(([id]) => document.getElementById(id));
  function update() {
    const scrollLength = document.documentElement.scrollHeight - innerHeight;
    const current =
      scrollY >= scrollLength - 5
        ? targets.length - 1
        : targets.findLastIndex(
            (n) => n.getBoundingClientRect().top <= innerHeight * 0.42,
          );
    buttons.forEach((b, i) =>
      b.setAttribute("aria-current", String(i === current)),
    );
    nav.style.setProperty(
      "--xp",
      (100 * scrollY) / Math.max(1, scrollLength) + "%",
    );
  }
  addEventListener("scroll", update, { passive: true });
  addEventListener("resize", update);
  addEventListener("keydown", (e) => {
    if (
      !document.querySelector("dialog[open]") &&
      !e.target.matches("input,textarea,select,[contenteditable]") &&
      !e.altKey &&
      !e.ctrlKey &&
      !e.metaKey &&
      !e.repeat &&
      /^[1-6]$/.test(e.key)
    )
      buttons[Number(e.key) - 1].click();
  });
  if (location.hash)
    targets.find((t) => t.id === location.hash.slice(1))?.scrollIntoView();
  update();
}
function homePage(root, s) {
  document.body.classList.add("landing");
  const hero = el("section", null, "l-hero landingHero");
  hero.id = "top";
  const actions = el("div", null, "l-own l-free");
  const download = link("", "/ExampleLaucnher.exe", "f-btn big"),
    start = el("span", "Скачать лаунчер"),
    shop = link("", "#shop", "f-btn big ghost"),
    offer = el("span", "Купить проходку");
  start.append(el("em", "бесплатный доступ"));
  offer.append(el("em", "бонусы каждый вайп"));
  const note = el("small", "Minecraft " + s.version);
  note.role = "status";
  download.append(el("b", "↓"), start);
  shop.append(offer);
  actions.append(download, shop);
  const subtitle =
    s.description === "Соберите отряд, выберите снаряжение и вступайте в бой."
      ? "Военный сервер Minecraft с собственной техникой и дронами. Каждый вайп — новая карта."
      : s.description;
  hero.append(wordmark(s.name), el("p", subtitle), actions, note);
  root.append(hero);
  drawField(hero);
  const main = el("main");
  root.append(main);
  lowerPage(main, s);
}
function garageView(root) {
  const garage = el("section", null, "l-garage showroom");
  garage.id = "garage";
  const label = el("b", null, "l-ghost"),
    stage = el("div", null, "l-stage"),
    spec = el("div", null, "l-spec"),
    choices = el("div", null, "f-vtabs");
  const heading = el("h3"),
    copy = el("p");
  label.setAttribute("aria-hidden", "true");
  const desc = el("div");
  desc.append(heading, copy);
  spec.append(el("h2", "Гараж"), desc);
  const vehicles = [
    [
      "t72",
      "Т-72Б3",
      "Танк. 125-мм пушка с подкалиберными, кумулятивными и осколочными снарядами.",
    ],
    [
      "btr80",
      "БТР-80",
      "Бронетранспортёр. Вмещает весь отряд и пересекает реки с помощью водомётов.",
    ],
    [
      "mi8",
      "Ми-8",
      "Транспортный вертолёт. Доставляет десант туда, где наземная техника не пройдёт.",
    ],
    [
      "ah1z",
      "AH-1Z",
      "Ударный вертолёт. Оснащён ракетами Hellfire, пушкой под носом и тепловизором стрелка.",
    ],
    [
      "su25",
      "Су-25",
      "Штурмовик. Несёт ракеты С-8 и тепловые ловушки. В случае попадания можно катапультироваться.",
    ],
  ];
  let active, show;
  import("/ui/garage.js")
    .then((module) => {
      show = module.garage(stage);
      if (show) show(active);
    })
    .catch(() => notice("Режим предпросмотра", true));
  function select(index) {
    if (index === active) return;
    active = index;
    const [id, name, detail] = vehicles[index];
    const vehicle = makeImage("veh-" + id + ".webp", name);
    stage.querySelector("img")?.remove();
    stage.prepend(vehicle);
    show?.(index);
    clearTimeout(desc.timer);
    const commit = () => {
      heading.textContent = name;
      copy.textContent = detail;
      spec.removeAttribute("data-hush");
    };
    if (
      heading.textContent &&
      show &&
      !matchMedia("(prefers-reduced-motion: reduce)").matches
    ) {
      spec.setAttribute("data-hush", "");
      desc.timer = setTimeout(commit, 650);
    } else commit();
    const tab = choices.children[index];
    if (choices.scrollWidth > choices.clientWidth && index > 0)
      choices.scrollTo({
        left: tab.offsetLeft + (tab.offsetWidth - choices.clientWidth) / 2,
        behavior: "smooth",
      });

    clearTimeout(label.timer);
    if (
      !label.textContent ||
      matchMedia("(prefers-reduced-motion: reduce)").matches
    )
      label.textContent = name;
    else {
      label.style.opacity = "0";
      label.timer = setTimeout(() => {
        label.textContent = name;
        label.style.opacity = "";
        label.animate(
          [
            { opacity: 0, translate: "60px" },
            { opacity: 1, translate: "0px" },
          ],
          { duration: 350, easing: "cubic-bezier(.25,.1,.35,1)" },
        );
      }, 350);
    }

    Array.from(choices.children).forEach((button, k) =>
      button.setAttribute("aria-pressed", String(k === index)),
    );
  }
  vehicles.forEach(([id, name], index) => {
    const button = el("button");
    button.type = "button";
    button.append(makeImage("veh-" + id + ".webp"), el("span", name));
    button.onclick = () => select(index);
    button.onkeydown = (e) => {
      if (!["ArrowLeft", "ArrowRight"].includes(e.key)) return;
      e.preventDefault();
      select(
        (index + (e.key === "ArrowRight" ? 1 : -1) + vehicles.length) %
          vehicles.length,
      );
      choices.children[active].focus();
    };
    choices.append(button);
  });
  garage.append(label, stage, spec, choices);
  root.append(garage);
  select(0);
}
function faceEditor() {
  const editor = el("article", null, "faceEditor"),
    grid = el("div", null, "pixelGrid"),
    palette = el("div", null, "palette");
  const colors = [
    "#ffc69b",
    "#c69372",
    "#693921",
    "#2a1c17",
    "#ffffff",
    "#ff6b00",
    "#546735",
    "#a62728",
    "#242638",
  ];
  const original =
    me?.face ||
    "3333333333333333333333333111111311444411181001811100001100222200";
  let selected = 5;
  const pixels = [];
  const canvas = el("canvas");
  canvas.width = canvas.height = 8;
  const ctx = canvas.getContext("2d");
  function fill(i, color) {
    pixels[i] = colors.indexOf(color);
    grid.children[i].style.background = color;
    ctx.fillStyle = color;
    ctx.fillRect(i % 8, Math.floor(i / 8), 1, 1);
  }
  for (let i = 0; i < 64; i++) {
    const cell = el("button");
    cell.setAttribute("aria-label", "Пиксель " + (i + 1));
    cell.onclick = () => fill(i, colors[selected]);
    cell.onpointerenter = (e) => {
      if (e.buttons === 1) cell.click();
    };
    grid.append(cell);
  }
  function reset() {
    [...original].forEach((c, i) => fill(i, colors[c]));
  }
  reset();
  colors.forEach((color, i) => {
    const chip = el("button");
    chip.style.background = color;
    chip.setAttribute("aria-label", "Цвет " + (i + 1));
    chip.onclick = () => {
      selected = i;
      for (const b of palette.children)
        b.setAttribute("aria-pressed", String(b === chip));
    };
    palette.append(chip);
  });
  palette.children[selected].click();
  const controls = el("div", null, "paint"),
    save = el("button", "Скачать PNG", "s-link"),
    undo = el("button", "Сбросить", "s-link");
  save.onclick = () => {
    const a = link("", canvas.toDataURL());
    a.download = "example-face.png";
    a.click();
  };
  undo.onclick = reset;
  controls.append(canvas, grid, palette);
  editor.append(el("h3", "Своя голова"), controls, save, undo);
  editor.append(
    button(
      "В профиль",
      async () => {
        if (!me) return location.assign("/login");
        await api("face", { face: pixels.join("") });
        location.assign("/account");
      },
      "s-link",
    ),
  );
  return editor;
}
function storefront(store, s) {
  const packs = [
    ["Новобранец", 52, 199],
    ["Боец", 157, 600],
    ["Сержант", 330, 1239],
    ["Офицер", 550, 2039],
    ["Ветеран", 1150, 4239],
    ["Генерал", 2875, 11519],
  ];
  const layout = el("div", null, "l-shop");
  function tile(span, card) {
    const block = el("div");
    block.style.setProperty("--span", span);
    block.append(card);
    layout.append(block);
  }
  const card = el("article", null, "f-card f-coins"),
    info = el("div", null, "packInfo"),
    options = el("ul", null, "packOptions");
  const now = el("div", null, "f-coins-now"),
    total = el("b"),
    range = el("input"),
    note = el("p"),
    bottom = el("footer"),
    cost = el("b"),
    action = link("", "/account/support", "f-btn big");
  const fmt = (n) => n.toLocaleString("ru-RU");
  now.append(makeImage("fp-coin.png"), total);
  Object.assign(range, { type: "range", min: 10, max: 3000, step: 10 });
  range.setAttribute("aria-label", "Сколько монет");
  bottom.append(cost, action);
  info.append(el("h3", "FP-монеты"), now, range, note, bottom);
  function select(amount) {
    const best = packs.find(
      ([, qty, price]) => qty >= amount && price <= amount * 4,
    );
    const selected = best?.[1] || amount;
    total.textContent = fmt(amount);
    range.value = amount;
    range.style.setProperty("--p", (amount - 10) / 29.9 + "%");
    range.setAttribute("aria-valuetext", fmt(amount) + " FP");
    cost.textContent = fmt(best?.[2] ?? amount * 4) + " ₽";
    note.textContent = best
      ? "Пакет «" +
        best[0] +
        "» — " +
        fmt(selected) +
        " FP за " +
        cost.textContent +
        "."
      : "Одна монета стоит 4 ₽.";
    action.textContent = "Запросить " + fmt(selected) + " FP";
    action.href = "/account/support?pack=" + selected;
    Array.from(options.children).forEach((li, k) => {
      li.toggleAttribute("data-best", packs[k][1] === selected);
      li.firstChild.setAttribute(
        "aria-pressed",
        String(packs[k][1] === selected),
      );
    });
  }
  packs.forEach(([name, amount, price], i) => {
    const li = el("li"),
      btn = el("button"),
      title = el("span", name);
    title.append(el("b", fmt(amount) + " FP"));
    btn.append(
      makeImage("pack-" + (i + 1) + ".webp"),
      title,
      el("em", fmt(price) + " ₽"),
    );
    btn.onclick = () => select(amount);
    li.append(btn);
    options.append(li);
  });
  range.oninput = () => select(+range.value);
  select(550);
  card.append(info, options, el("i", null, "f-card-edge"));
  tile(4, card);
  if (store.tagName !== "MAIN") {
    for (const [name, img, price, details] of [
      [
        "Проходка",
        "private-key.webp",
        100,
        "Открывает приватные режимы сервера.",
      ],
      ["GOLD", "gold-key.webp", 220, "Дополнительный статус в профиле."],
    ]) {
      const item = el("article", null, "f-card f-pass");
      const foot = el("footer");
      foot.append(
        el("b", price + " FP"),
        button(
          "Купить",
          () => purchase(name, price),
          name === "GOLD" ? "f-btn gold" : "f-btn",
        ),
      );
      if (name === "GOLD") item.dataset.gold = "";
      item.append(
        makeImage(img),
        el("h3", name),
        el("p", details),
        foot,
        el("i", null, "f-card-edge"),
      );
      tile(1, item);
    }
    const editor = faceEditor();
    editor.classList.add("f-card");
    tile(2, editor);
    const seat = el("article", null, "f-card p-seat"),
      foot = el("footer"),
      copy = el("div");
    copy.append(
      el("h3", "Место на сервере"),
      el("p", "Дополнительная привилегия для вашего профиля."),
    );
    foot.append(
      el("b", "50 FP"),
      button("Купить", () => purchase("Место на сервере", 50)),
    );
    seat.append(copy, el("div"), foot);
    tile(4, seat);
  }
  store.append(layout);
}
function lowerPage(root, s) {
  garageView(root);
  function section(id, heading, cls = "") {
    const section = el("section", null, "l-wrap " + cls);
    section.id = id;
    section.append(el("h2", heading));
    root.append(section);
    return section;
  }
  const modes = section("modes", "Куда сегодня"),
    row = el("div", null, "l-modes");
  for (const [name, img, tag, description, path, action] of [
    [
      s.name + " вайп",
      "mode.webp",
      "бесплатно",
      "Проходка не нужна. Бесплатный доступ открыт.",
      "/start",
      "Как начать играть",
    ],
    [
      "С проходкой",
      "field.webp",
      "бонусы",
      "Играйте с отрядом на закрытых картах и участвуйте в приватных режимах.",
      "#shop",
      "Выбрать проходку",
    ],
  ]) {
    const article = el("article"),
      figure = el("figure"),
      details = el("div");
    figure.append(makeImage(img));
    details.append(
      el("span", tag),
      el("h3", name),
      el("p", description),
      link(action + "  →", path),
    );
    article.append(figure, details);
    row.append(article);
  }
  modes.append(row);
  storefront(section("shop", "Магазин"), s);
  const duo = el("section", null, "l-wrap l-duo");
  duo.id = "leaders";
  root.append(duo);
  const leaders = el("div"),
    news = el("div"),
    search = el("input"),
    list = el("div");
  search.type = "search";
  search.placeholder = "Найди себя по нику";
  function updateList() {
    const matches = s.stats
      .map((player, i) => ({ ...player, rank: i + 1 }))
      .filter((p) => p.name.toLowerCase().includes(search.value.toLowerCase()));
    list.replaceChildren();
    if (!matches.length)
      list.append(
        el("p", s.stats.length ? "Игрок не найден" : s.stage, "copy"),
      );
    for (const player of matches.slice(0, 5)) {
      const line = el("div", null, "playerRow");
      line.append(
        el("small", player.rank),
        makeImage("head-0.png"),
        el("strong", player.name),
        el("b", player.score),
      );
      list.append(line);
    }
  }
  search.oninput = updateList;
  updateList();
  leaders.append(
    el("h2", "Лидеры"),
    search,
    list,
    link("Весь топ →", "/stats"),
  );
  news.append(el("h2", "Новости"));
  s.news.slice(0, 3).forEach((item, i) => {
    const a = link("", "/news#item-" + item.id, "story"),
      body = el("div");
    body.append(
      el("small", item.date),
      el("h3", item.title),
      el("p", item.content),
    );
    a.append(makeImage(i % 2 ? "mode.webp" : "field.webp"), body);
    news.append(a);
  });
  news.append(link("Все новости →", "/news"));
  duo.append(leaders, news);
  const faq = section("faq", "Вопросы", "l-faq"),
    questions = el("div", null, "f-faq");
  for (const item of s.faq) {
    const d = el("details");
    d.append(el("summary", item.title), el("p", item.content));
    questions.append(d);
  }
  faq.append(questions);
  const talk = section("talk", "Мы тут");
  social(talk, s.socials);
  animatePage();
}

const el = (tag, text, cls) => {
  const n = document.createElement(tag);
  if (text) n.textContent = text;
  if (cls) n.className = cls;
  return n;
};
const link = (text, path, cls) => {
  const n = el("a", text, cls);
  n.href = path;
  if(path==="/ExampleLaucnher.exe"){
    n.setAttribute("aria-haspopup","dialog");
    n.onclick=e=>{e.preventDefault();downloadDialog()};
  }
  return n;
};
function downloadDialog(){
  if(document.querySelector(".download-picker[open]"))return;
  const d=modal("Скачать лаунчер");
  d.classList.add("download-picker");
  d.addEventListener("click",e=>{
    if(e.target!==d)return;
    const r=d.getBoundingClientRect();
    if(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom)d.close();
  });
  const row=(system,description,path,shape)=>{
    const a=el(path?"a":"button",null,"download-os");
    if(path)a.href=path;
    const icon=document.createElementNS("http://www.w3.org/2000/svg","svg");
    icon.setAttribute("viewBox","0 0 24 24");
    icon.setAttribute("aria-hidden","true");
    const symbol=document.createElementNS(icon.namespaceURI,"path");
    symbol.setAttribute("d",shape);
    icon.append(symbol);
    const label=el("span");
    label.append(el("strong","Скачать для "+system),el("small",description));
    a.append(icon,label,el("b",path?"↓":"⌄"));
    return a;
  };
  const win=row("Windows","Windows 10 и 11 · x64 · EXE","/ExampleLaucnher.exe","M2 4l9-1v8H2zm10-1.2L22 1.5V11H12zM2 12h9v8l-9-1zm10 0h10v10l-10-1.6z");
  const mac=row("macOS","Выберите процессор Mac · DMG или ZIP",null,"M17 12c0-2 1.1-3.5 3-4.5-1.2-1.6-2.8-2.3-4.4-2.3-1.5 0-2.6.9-3.7.9-1.1 0-2.4-.9-3.6-.9C5.1 5.2 3 8 3 11.6c0 3.3 1.6 6.7 3.4 9 1 1.2 1.8 1.7 2.9 1.4 2.2-.8 3.1-1 5.2-.1 1.4.5 2.4-.1 3.3-1.3 1.3-1.5 2.2-3.2 2.7-4.8-2.2-.8-3.5-2.1-3.5-3.8zM12 5c0-2.5 1.9-4.6 4.4-5 0 2.5-1.8 4.8-4.4 5z");
  const variants=el("div",null,"download-models");
  variants.hidden=true;
  variants.id="mac-models";
  variants.setAttribute("aria-live","polite");
  mac.setAttribute("aria-controls",variants.id);
  mac.setAttribute("aria-expanded","false");
  mac.onclick=async()=>{
    variants.hidden=!variants.hidden;
    mac.setAttribute("aria-expanded",String(!variants.hidden));
    if(variants.hidden)return;
    variants.textContent="Проверяем версии…";
    try{
      const response=await fetch("/api/mac-builds");
      if(!response.ok)throw Error();
      const available=await response.json();
      variants.replaceChildren();
      for(const [arch,name] of [["aarch64","Apple Silicon (M1 и новее)"],["x86_64","Intel"]]){
        const enabled=available.includes(arch);
        const item=el("div",null,"mac-choice");
        item.append(el("strong",name));
        if(enabled){
          for(const ext of ["dmg","zip"]){
            const a=el("a",ext.toUpperCase()+" ↓");
            a.href="/ExampleLaucnher-"+arch+"."+ext;
            a.setAttribute("aria-label","Скачать "+ext.toUpperCase()+" для "+name);
            item.append(a);
          }
        }else item.append(el("small","Пока недоступно"));
        variants.append(item);
      }
      variants.append(el("small","Процессор указан в меню Apple → «Об этом Mac». Для установки откройте DMG и перетащите лаунчер в «Программы»."));
    }catch{variants.textContent="Не удалось загрузить список. Откройте раздел ещё раз."}
  };
  const linux=row("Linux","Ubuntu 24.04+ · x86_64 · AppImage","/ExampleLaucnher-x86_64.AppImage","M9 2h6v2h2v5l3 6-2 2 2 4h-7l-1-2-1 2H4l2-4-2-2 3-6V4h2zm1 3v2h1V5zm3 0v2h1V5zm-4 5-2 5 2 2h6l2-2-2-5z");
  d.append(el("p","Выберите операционную систему"),win,mac,variants,linux);
}
fetch("/api/site")
  .then((r) => r.json())
  .then(async (s) => {
    const legacy = location.port === "4870" && !s.accountsEnabled;
    me = legacy ? null : await api("me");
    document.documentElement.style.setProperty("--acc", s.accent);
    document.title = s.name;
    const root = document.querySelector("#root"),
      header = el("header", null, "l-bar");
    const state = link("● На сервере " + s.online, "/status", "l-state status");
    header.append(
      state,
      link("Как играть", "/start", "guide"),
      link("Скачать лаунчер", "/ExampleLaucnher.exe", "f-btn ghost"),
    );
    const user = link(
      me ? me.name + " · " + me.coins + " FP" : "Войти",
      me ? "/account" : "/login",
      "userLink",
    );
    const authRoute = route === "/login" || route === "/register";
    if (me)
      user.replaceChildren(portrait(me.face), el("span", user.textContent));
    else if (!authRoute && !legacy)
      user.onclick = (e) => {
        if (e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
        e.preventDefault();
        authPage(document.body, s.name, true);
      };
    const winter = Winter.button();
    if (route !== "/") {
      const brand = link(s.name, "/", "brandHome");
      brand.prepend(makeImage("logo.png"));
      header.prepend(brand);
    }
    const left = el("div", null, "l-bar-left"),
      right = el("div", null, "l-bar-right");
    const mark = header.querySelector(".brandHome");
    if (mark) left.append(mark);
    state.replaceChildren(el("i"), el("span"));
    function showStatus(live){
      const on=live.available===true;
      state.lastElementChild.textContent=on?"На сервере "+live.online:"Сервер недоступен";
      state.style.color=on?"":"#b9aaa0";
      state.firstElementChild.style.backgroundColor="currentColor";
      const meter=document.querySelector('meter[aria-label="Заполненность сервера"]');
      if(meter && location.pathname==="/status"){
        const box=meter.closest("article");
        box.querySelector("h3").textContent=live.stage;
        box.querySelector("p").textContent=on?live.online+" / "+live.capacity+" игроков":"Нет связи с игровым сервером";
        meter.hidden=!on;
        meter.max=Math.max(1,live.capacity);meter.value=live.online;
      }
    }
    showStatus(s);
    async function refreshStatus(){
      if(document.hidden)return;
      try{
        const r=await fetch("/api/status",{signal:AbortSignal.timeout(6000)});
        if(!r.ok)throw Error();
        showStatus(await r.json());
      }catch{showStatus({stage:"Статус недоступен",available:false,online:0,capacity:0})}
    }
    setInterval(refreshStatus,10000);
    if(me){
      let busy=false;
      async function refreshFP(){
        if(document.hidden||busy)return;
        busy=true;
        try{
          const current=await api("me");
          if(!current||current.name!==me.name)return;
          me.coins=current.coins;
          const label=user.querySelector("span");
          if(label) label.textContent=current.name+" · "+current.coins+" FP";
          const balance=document.querySelector(".cab .balance");
          if(balance) balance.textContent=current.coins+" FP";
        }catch(e){console.warn("Баланс FP временно недоступен");}
        finally{busy=false;}
      }
      setInterval(refreshFP,5000);
      document.addEventListener("visibilitychange",refreshFP);
    }
    document.addEventListener("visibilitychange",refreshStatus);
    left.append(state);
    const launcher = header.querySelector(".f-btn");
    launcher.prepend(el("b", "↓"));
    right.append(winter);
    if (!authRoute) right.append(user);
    right.append(launcher);
    header.replaceChildren(left, right);
    if (route === "/") {
      root.dataset.page = "home";
      root.classList.add("l");
    }

    if (legacy) {
      user.href = "http://127.0.0.1:4880/";
      user.textContent = "Новая версия →";
    }
    root.append(header);
    const paths = [
      ["/", "Главная", "logo.png"],
      ["/news", "Новости", "news.png"],
      ["/rules", "Правила", "map.png"],
      ["/shop", "Магазин", "private-key.webp"],
      ["/stats", "Лидеры", "head-0.png"],
      ["/faq", "Вопросы", "gear.png"],
    ];
    const path = location.pathname;
    function card(title, text, img) {
      const c = el("article", null, "f-card");
      if (img) {
        const i = el("img");
        i.src = img;
        i.alt = "";
        c.append(i);
      }
      c.append(el("h3", title), el("p", text, "copy"));
      return c;
    }
    if(me)await loadProfileSkin().catch(()=>{});
    if (path.startsWith("/account")) await accountPage(root);
    else if (authRoute) authPage(root, s.name);
    else if (path === "/") {
      homePage(root, s);
    } else {
      const main = el("main", null, "content");
      const title =
        paths.find((p) => p[0] === path)?.[1] ||
        {
          "/start": "Как начать играть",
          "/status": "Статус сервера",
          "/media": "Медиа",
          "/agreement": "Соглашение",
          "/privacy": "Конфиденциальность",
          "/head": "Своя голова",
        }[path];
      const banner = el("div", null, "viewBanner");
      const icons = {
        "/news": "news.png",
        "/rules": "map.png",
        "/status": "gear.png",
        "/faq": "gear.png",
        "/shop": "private-key.webp",
        "/head": "head-0.png",
        "/stats": "head-0.png",
        "/media": "map.png",
      };
      const icon = makeImage(icons[path] || "logo.png");
      banner.append(el("h1", title), icon);
      main.append(banner);
      main.dataset.view = path.slice(1);

      if (path === "/shop") {
        shopActions(main, me ? (await api("profile")).owned : []);
        main.id = "shop";
        storefront(main, s);
      } else if (path === "/news") {
        for (const n of s.news) {
          const entry = card(n.title, n.content);
          entry.id = "item-" + n.id;
          entry.classList.add("bulletin");
          entry.prepend(el("small", n.date + " · " + n.category));
          const preview = makeImage(n.id % 2 ? "field.webp" : "mode.webp");
          entry.prepend(preview);

          main.append(entry);
        }
        if (!s.news.length) main.append(el("p", "Новостей пока нет."));
        requestAnimationFrame(() =>
          document.getElementById(location.hash.slice(1))?.scrollIntoView(),
        );
      } else if (path === "/faq") {
        for (const f of s.faq) {
          const d = el("details");
          d.append(el("summary", f.title), el("p", f.content));
          main.append(d);
        }
      } else if (path === "/stats") {
        const results = el("div", null, "scoreList"),
          search = el("input", null, "findPlayer");
        search.type = "search";
        search.placeholder = "Найди себя по нику";
        search.setAttribute("aria-label", "Ник игрока");
        function filter() {
          const q = search.value.trim().toLowerCase();
          results.replaceChildren();
          s.stats.forEach((v, i) => {
            if (!v.name.toLowerCase().includes(q)) return;
            const row = el("div", null, "playerRow");
            row.append(
              el("small", String(i + 1)),
              makeImage("head-0.png"),
              el("b", v.name),
              el("strong", String(v.score)),
            );
            results.append(row);
          });
          if (!results.childElementCount)
            results.append(
              el(
                "p",
                q
                  ? "Игрок не найден"
                  : "Статистика появится после открытия сервера.",
                "copy",
              ),
            );
        }
        search.oninput = filter;
        filter();
        main.append(
          search,
          results,
          link("Статус сервера →", "/status", "s-link"),
        );
      } else if (path === "/media") {
        if (!s.media.length) main.append(el("p", "Публикаций пока нет."));
        const gallery = el("div", null, "gallery");
        for (const m of s.media) {
          const item = button(
            "",
            () => {
              const d = modal(m.title);
              const photo = el("img");
              photo.src = m.url;
              photo.alt = m.title;
              d.append(photo);
              d.classList.add("lightbox");
            },
            "mediaButton",
          );
          item.append(card(m.title, "", m.url));
          gallery.append(item);
        }
        main.append(gallery);
        if (!s.media.length) social(main, s.socials);
      } else if (path === "/status") {
        main.append(
          card(s.stage, s.online + " / " + s.capacity + " игроков"),
          el(
            "p",
            s.server ? s.server + ":" + s.port : "Адрес будет опубликован",
          ),
        );
      } else {
        main.append(el("p", s[path.slice(1)], "copy"));
        if (path === "/head") {
          main.querySelector("p").remove();
          main.append(faceEditor());
        }
        if (path === "/start") {
          const steps = el("div", null, "steps");
          const source = main.querySelector(".copy");
          for (const [i, t] of source.innerText
            .split(/\n+/)
            .filter(Boolean)
            .entries()) {
            const step = el("article", null, "f-card");
            step.append(
              el("b", String(i + 1).padStart(2, "0")),
              el("p", t.replace(/^\d+\.\s*/, "")),
            );
            steps.append(step);
          }
          source.replaceWith(steps);
          main.append(
            link("↓ Скачать лаунчер", "/ExampleLaucnher.exe", "f-btn"),
            link("Вопросы →", "/faq", "s-link"),
          );
        }
      }
      root.append(main);
    }
    if (path === "/status") {
      const main = document.querySelector(".content"),
        meter = el("meter");
      meter.max = Math.max(1, s.capacity);
      meter.value = s.online;
      meter.setAttribute("aria-label", "Заполненность сервера");
      main.querySelector("article").append(meter);
        showStatus(s);
      main.append(link("Как начать играть →", "/start", "s-link"));
    }
    if (path === "/faq" || path === "/rules") {
      const main = document.querySelector(".content");
      main.append(link("Задать вопрос →", "/account/support", "s-link"));
    }
    const footer = el("footer", null, "l-foot");
    for (const [p, t] of [
      ...paths,
      ["/start", "Как играть"],
      ["/status", "Статус"],
      ["/media", "Медиа"],
      ["/agreement", "Соглашение"],
      ["/privacy", "Конфиденциальность"],
      ["/head", "Своя голова"],
    ])
      footer.append(link(t, p));
    const footnav = el("nav"),
      legal = el("div");
    footnav.append(...Array.from(footer.children));
    if (s.contact) footnav.append(link("Поддержка", s.contact));
    legal.append(
      el(
        "small",
        "© " +
          new Date().getFullYear() +
          " " +
          s.name +
          ". Проект не связан с Mojang AB и Microsoft.",
      ),
    );
    footer.append(footnav, legal);
    root.append(footer);
    if (!authRoute) navigation(root, path === "/");
    Winter.mount();
  })
  .catch((err) => {
    console.error(err);
    document.querySelector("#root").replaceChildren(
      el("p", "Не удалось загрузить сайт."),
      button("Повторить", () => location.reload()),
    );
  });
