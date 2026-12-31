const $ = (q) => document.querySelector(q),
  viaSite = location.pathname === "/admin";
let token = "",
  data,
  original,
  group = "project",
  pageKey = "start",
  dirty = false,
  saving = false,
  timer,
  filter = "Все",
  generation = 0;
const drafts = new Map();
const icons = {
  project: "M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z",
  server: "M3 4h18v6H3z M3 14h18v6H3z M7 7h1 M7 17h1",
  build: "M12 2 3 7v10l9 5 9-5V7z M3 7l9 5 9-5 M12 12v10 M7.5 4.5l9 5",
  news: "M4 20a2 2 0 0 1-2-2V5h16v13a2 2 0 0 0 4 0V9h-4 M4 20h16 M6 9h8 M6 13h8 M6 16h4",
  pages: "M5 2h10l4 4v16H5z M14 2v6h5 M9 12h6 M9 16h6",
  media:
    "M3 4h18v16H3z M3 17l5-5 5 5 3-3 5 5 M15 9a1.5 1.5 0 1 0 3 0 1.5 1.5 0 0 0-3 0",
  faq: "M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0 M9 9a3 3 0 1 1 4 3q-1 0-1 2 M12 17v.1",
  socials:
    "M9 15l6-6 M10 7l2-2a5 5 0 0 1 7 7l-2 2 M14 17l-2 2a5 5 0 0 1-7-7l2-2",
  stats: "M3 21V10h6v11z M9 21V3h6v18z M15 21V14h6v7z",
  support: "M4 18H3v-6a9 9 0 0 1 18 0v5q0 4-5 4h-4 M3 12h4v6H3z M17 12h4v6h-4z",
  logout: "M10 4H4v16h6 M10 12h11 M17 8l4 4-4 4",
  open: "M14 4h6v6 M20 4l-10 10 M10 5H4v15h15v-6",
  save: "M4 12l5 5L20 6",
  plus: "M12 5v14 M5 12h14",
  up: "M5 15l7-7 7 7",
  down: "M5 9l7 7 7-7",
  trash: "M3 6h18 M9 6V3h6v3 M6 6l1 15h10l1-15 M10 10v7 M14 10v7",
  palette:
    "M12 2A10 10 0 1 0 12 22q3 0 2-3t3-3q5 0 5-5a10 10 0 0 0-10-9 M7 10v.4 M12 7v.4 M17 10v.4 M8 15v.4",
};
function icon(key) {
  const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
  const path = document.createElementNS(svg.namespaceURI, "path");
  svg.setAttribute("viewBox", "0 0 24 24");
  svg.setAttribute("aria-hidden", "true");
  path.setAttribute("d", icons[key]);
  svg.append(path);
  return svg;
}
function el(tag, text = "", cls = "") {
  const v = document.createElement(tag);
  v.className = cls;
  v.textContent = text;
  return v;
}
function button(label, fn, cls = "", symbol) {
  const b = el("button", label, cls);
  b.type = "button";
  if (symbol) b.prepend(icon(symbol));
  b.onclick = async () => {
    if (b.disabled) return;
    b.disabled = true;
    try {
      await fn();
    } catch (e) {
      notify(e.message, true);
    } finally {
      b.disabled = false;
    }
  };
  return b;
}
function notify(text, bad = false) {
  const out = $("output");
  out.textContent = text;
  out.hidden = false;
  out.className = bad ? "error" : "";
  clearTimeout(timer);
  timer = setTimeout(() => (out.hidden = true), bad ? 8000 : 3400);
}
const groups = {
  project: [
    "Проект",
    "Настройки проекта",
    "Название, описание и оформление сайта",
  ],
  server: ["Сервер", "Игровой сервер", "Подключение и статус на сайте"],
  build: [
    "Сборка",
    "Сборка лаунчера",
    "Версия игры, файлы и контрольные суммы",
  ],
  news: ["Новости", "Новости", "Публикации для сайта и лаунчера"],
  pages: ["Страницы", "Страницы сайта", "Тексты разделов и документов"],
  media: ["Медиа", "Медиа", "Материалы сообщества"],
  faq: ["Вопросы", "Вопросы и ответы", "Справка для игроков"],
  socials: ["Соцсети", "Социальные сети", "Ссылки на сообщества проекта"],
  stats: [
    "Лидеры",
    "Таблица лидеров",
    "Позиция игрока определяется порядком в списке",
  ],
  support: ["Поддержка", "Поддержка", "Обращения игроков и пополнение баланса"],
};
const nav = $("nav"),
  content = $("#content");
const labels = {
  name: "Название проекта",
  tagline: "Подзаголовок",
  description: "Описание",
  accent: "Акцентный цвет",
  contact: "Ссылка для связи",
  server: "Адрес сервера",
  port: "Порт",
  stage: "Статус сервера",
  online: "Игроков онлайн",
  capacity: "Всего мест",
  version: "Версия Minecraft",
  loader: "Загрузчик",
  program: "Файл клиента внутри ZIP",
  url: "Ссылка на сборку",
  hash: "SHA-256 архива",
  manifest: "SHA-256 манифеста",
  rules: "Правила",
  start: "Как начать играть",
  agreement: "Соглашение",
  privacy: "Конфиденциальность",
  shop: "Магазин",
  head: "Редактор головы",
};
function change() {
  dirty = JSON.stringify(data) !== original;
  $("#undo").hidden = !dirty;
  $("#save").classList.toggle("changed", dirty);
  updatePreview();
}
function field(
  key,
  obj = data,
  label = labels[key],
  type = "text",
  placeholder = "",
) {
  const wrap = el("label", label),
    f = el(type === "textarea" ? "textarea" : "input");
  if (type !== "textarea") f.type = type;
  f.value = obj[key] ?? "";
  f.dataset.key = key;
  f.placeholder = placeholder;
  if (type === "number") f.min = "0";
  f.oninput = () => {
    obj[key] = type === "number" ? Number(f.value) : f.value;
    change();
  };
  wrap.append(f);
  return wrap;
}
function card(title, symbol, ...elements) {
  const panel = el("article"),
    heading = el("h2", title);
  heading.prepend(icon(symbol));
  panel.append(heading, ...elements);
  return panel;
}
function row(...nodes) {
  const r = el("div", "", "row");
  r.append(...nodes);
  return r;
}
function stack(...nodes) {
  const r = el("div", "", "stack");
  r.append(...nodes);
  return r;
}
function preview() {
  const box = el("div", "", "stack preview");
  const tile = el("div", "", "scene");
  const logo = el("img");
  logo.src = "/ui/logo.png";
  logo.alt = "";
  const body = el("div", "", "scene-body");
  body.append(logo, el("h3"), el("p"));
  tile.append(el("small", "Предпросмотр"), body);
  const stat = card("Сводка сервера", "server");
  stat.append(el("p", "", "status"), el("div", "", "capacity"));
  for (const title of ["Игроки", "Версия игры", "Загрузчик"]) {
    const r = el("div", "", "pair");
    r.append(el("span", title), el("b"));
    stat.append(r);
  }
  box.append(tile, stat);
  return box;
}
function updatePreview() {
  if (!$(".preview")) return;
  $(".scene h3").textContent = data.name || "Название";
  $(".scene p").textContent = data.tagline;
  $(".status").textContent = live.stage;
  $(".capacity").style.setProperty(
    "--filled",
    Math.min(100, (live.online * 100) / Math.max(live.capacity, 1)) + "%",
  );
  document
    .querySelectorAll(".pair b")
    .forEach(
      (b, i) =>
        (b.textContent = [
          live.available ? live.online + " / " + live.capacity : "—",
          data.version,
          data.loader,
        ][i]),
    );
  const valid = /^#[0-9a-f]{6}$/i.test(data.accent);
  if (valid) {
    $(".scene").style.setProperty("--glow", data.accent);
    if ($("#color")) $("#color").value = data.accent;
  }
}
function project() {
  const color = field("accent"),
    swatch = el("input");
  swatch.type = "color";
  swatch.id = "color";
  swatch.setAttribute("aria-label", "Выбрать цвет");
  const input = color.querySelector("input");
  swatch.oninput = () => {
    input.value = swatch.value;
    input.oninput();
  };
  const pair = el("div", "", "picker");
  pair.append(swatch, input);
  color.append(pair);
  const first = card(
    "Основная информация",
    "project",
    field("name"),
    field("tagline"),
    field("description", data, labels.description, "textarea"),
  );
  const style = card(
    "Оформление и контакты",
    "palette",
    row(color, field("contact", data, labels.contact, "url", "https://…")),
  );
  content.append(stack(first, style), preview());
}
function server() {
 content.append(stack(
   card("Подключение","server",field("server",data,labels.server,"text","IP-адрес или домен"),field("port",data,labels.port,"number")),
   card("Статус и онлайн","stats",el("p","Число игроков и лимит мест поступают с игрового сервера каждые 8 секунд. Лимит задаётся в server.properties."),button("Обновить статус",refreshStatus,"soft"))
 ),preview())
}
let live={stage:"Получаем данные…",available:false,online:0,capacity:0}
async function refreshStatus(){
 if(document.hidden || !data)return
 try{
  const r=await fetch("/api/status",{signal:AbortSignal.timeout(6000)})
  if(!r.ok)throw Error()
  live=await r.json()
 }catch{live={stage:"Статус недоступен",available:false,online:0,capacity:0}}
 updatePreview()
}
setInterval(refreshStatus,10000)
document.addEventListener("visibilitychange",refreshStatus)
function build() {
  content.append(
    stack(
      card(
        "Клиент игры",
        "build",
        row(field("version"), field("loader")),
        field("program"),
        field("url", data, labels.url, "url"),
      ),
      card("Контрольные суммы", "pages", field("hash"), field("manifest")),
    ),
    preview(),
  );
}
function pages() {
  const tabs = el("div", "", "chips");
  for (const k of ["start", "rules", "shop", "head", "agreement", "privacy"])
    tabs.append(
      button(
        labels[k],
        () => {
          pageKey = k;
          render();
        },
        k === pageKey ? "active" : "",
      ),
    );
  content.append(
    card(
      "Раздел сайта",
      "pages",
      tabs,
      field(pageKey, data, labels[pageKey], "textarea"),
    ),
  );
}
const lists = {
  news: [
    "Новость",
    "Добавить новость",
    {
      title: "Заголовок",
      category: "Категория",
      date: "Дата",
      content: "Текст новости",
    },
  ],
  faq: ["Вопрос", "Добавить вопрос", { title: "Вопрос", content: "Ответ" }],
  media: [
    "Материал",
    "Добавить материал",
    { title: "Название", url: "HTTPS-ссылка" },
  ],
  stats: [
    "Игрок",
    "Добавить игрока",
    { name: "Ник игрока", score: "Результат" },
  ],
};
function listEditor() {
  const [noun, add, fields] = lists[group],
    list = data[group];
  const controls = el("div", "", "between");
  controls.append(
    el("span", "Записей · " + list.length),
    button(
      add,
      () => {
        const item = Object.fromEntries(
          Object.keys(fields).map((k) => [k, ""]),
        );
        if (group === "news")
          Object.assign(item, {
            id: Math.max(0, ...list.map((n) => n.id)) + 1,
            date: new Date().toISOString().slice(0, 10),
            category: "Проект",
          });
        list.unshift(item);
        change();
        render();
        content.querySelector("input").focus();
      },
      "soft",
      "plus",
    ),
  );
  content.append(controls);
  if (!list.length) content.append(el("p", "Здесь пока нет записей", "empty"));
  list.forEach((v, i) => {
    const box = card(
      noun + " " + (group === "news" ? "№" + v.id : i + 1),
      group,
    );
    const actions = el("div", "", "tools");
    function tool(key, title, fn) {
      const b = button("", fn, "", key);
      b.title = title;
      b.setAttribute("aria-label", title);
      actions.append(b);
    }
    function move(to) {
      [list[i], list[to]] = [list[to], list[i]];
      change();
      render();
    }
    if (i) tool("up", "Поднять", () => move(i - 1));
    if (i < list.length - 1) tool("down", "Опустить", () => move(i + 1));
    tool("trash", "Удалить", () => {
      if (confirm("Удалить запись?")) {
        list.splice(i, 1);
        change();
        render();
      }
    });
    box.querySelector("h2").append(actions);
    const inputs = Object.keys(fields).map((k) =>
      field(
        k,
        v,
        fields[k],
        { date: "date", content: "textarea", url: "url" }[k] || "text",
      ),
    );
    if (group === "news")
      box.append(inputs[0], row(inputs[1], inputs[2]), inputs[3]);
    else if (group === "faq") box.append(...inputs);
    else box.append(row(...inputs));
    content.append(box);
  });
}
async function api(method, body) {
  const r = await fetch("/api/admin", {
    method,
    headers: { "X-Admin-Code": token, "Content-Type": "application/json" },
    body: body ? JSON.stringify(body) : undefined,
  });
  const v = await r.json();
  if (!r.ok) throw Error(v.error);
  return v;
}
async function staff(path, body) {
  const r = await fetch("/api/staff/" + path, {
    method: body ? "POST" : "GET",
    headers: { "X-Admin-Code": token, "Content-Type": "application/json" },
    body: body ? JSON.stringify(body) : undefined,
  });
  if (path.startsWith("file") && r.ok) {
    const a = document.createElement("a");
    a.href = URL.createObjectURL(await r.blob());
    a.download = "attachment." + r.headers.get("Content-Type").split("/")[1];
    a.click();
    setTimeout(() => URL.revokeObjectURL(a.href), 10000);
    return;
  }
  const v = await r.json();
  if (!r.ok) throw Error(v.error);
  return v;
}
async function support(version) {
  const credit = card("Баланс FP", "stats");
  const result = el("p", "Общий баланс сайта и игры");
  let attempt;
  const lookup = button("Проверить баланс",async()=>{
    const row=await staff("balance?name="+encodeURIComponent(nick.value.trim()));
    result.textContent=row.name+" · "+row.coins+" FP";
  },"soft");
  const nick = el("input"),
    amount = el("input");
  nick.placeholder = "Ник игрока";
  amount.placeholder = "Количество FP";
  amount.type = "number";
  amount.min = "1";
  amount.max = "100000";
  const pay = button(
    "Начислить",
    async () => {
      if (
        !nick.value.trim() ||
        !amount.value ||
        !amount.checkValidity() ||
        !Number.isInteger(+amount.value)
      )
        throw Error("Укажите ник и целое число от 1 до 100 000");
      const name=nick.value.trim(), value=+amount.value;
      if (!attempt || attempt.name!==name || attempt.amount!==value)
        attempt={name,amount:value,opId:crypto.randomUUID()};
      pay.disabled=true;
      try {
        const row=await staff("credit",attempt);
        attempt=null;
        amount.value="";
        result.textContent=name+" · "+row.coins+" FP";
        notify("Баланс пополнен на "+value+" FP");
      } finally {pay.disabled=false;}
    },
    "soft",
  );
  credit.append(row(nick, amount, pay),row(lookup,result));
  const list = el("div", "", "stack");
  list.append(el("p", "Загружаем обращения…", "empty"));
  content.append(credit, list);
  const tickets = await staff("support");
  if (version !== generation) return;
  list.replaceChildren();
  const tabs = el("div", "", "chips");
  for (const key of ["Все", "Открытые", "Закрытые"]) {
    const count = tickets.filter(
      (t) => key === "Все" || (key === "Закрытые") === (t.status === "Закрыто"),
    ).length;
    tabs.append(
      button(
        key + " · " + count,
        () => {
          filter = key;
          render();
        },
        filter === key ? "active" : "",
      ),
    );
  }
  tabs.append(button("Обновить", () => render()));
  list.append(tabs);
  for (const t of tickets) {
    const closed = t.status === "Закрыто";
    if (filter !== "Все" && closed !== (filter === "Закрытые")) continue;
    const box = card("#" + t.id + " · " + t.title, "support");
    box.append(
      el(
        "p",
        [t.category, "Игрок №" + t.uid, t.status].join("   ·   "),
        "meta",
      ),
    );
    for (const m of t.messages) {
      const bubble = el("div", "", m.staff ? "bubble reply" : "bubble");
      bubble.append(
        el(
          "small",
          (m.staff ? "Поддержка" : "Игрок") +
            " · " +
            new Date(m.created).toLocaleString("ru-RU"),
        ),
        el("p", m.body),
      );
      if (m.attached)
        bubble.append(
          button("Скачать вложение", () => staff("file?id=" + m.id), "soft"),
        );
      box.append(bubble);
    }
    if (!closed) {
      const answer = el("textarea");
      answer.placeholder = "Ответ игроку";
      answer.value = drafts.get(t.id) || "";
      answer.oninput = () => drafts.set(t.id, answer.value);
      const respond = async (close) => {
        if (close && !confirm("Закрыть обращение №" + t.id + "?")) return;
        if (!close && !answer.value.trim()) throw Error("Введите ответ");
        await staff(
          close ? "close" : "reply",
          close ? { id: t.id } : { id: t.id, body: answer.value },
        );
        drafts.delete(t.id);
        if (version === generation) render();
        notify(close ? "Обращение закрыто" : "Ответ отправлен");
      };
      box.append(
        answer,
        row(
          button("Ответить", () => respond(false), "primary"),
          button("Закрыть обращение", () => respond(true)),
        ),
      );
    }
    list.append(box);
  }
  if (!list.querySelector("article"))
    list.append(el("p", "Обращений пока нет", "empty"));
}
function render() {
  const version = ++generation;
  const [title, heading, explain] = groups[group];
  $("#current").textContent = title;
  $("#sections").replaceChildren(icon(group), title, icon("down"));
  $("#sections").setAttribute("aria-expanded", "false");
  $("#title").textContent = heading;
  $("#subtitle").textContent = explain;
  $("#save").hidden = group === "support" && !dirty;
  nav
    .querySelectorAll("button")
    .forEach((b) =>
      b.setAttribute(
        "aria-current",
        b.dataset.tab === group ? "page" : "false",
      ),
    );
  content.replaceChildren();
  content.dataset.group = group;
  content.className = ["project", "server", "build"].includes(group)
    ? "columns"
    : "stack";
  if (group in lists) listEditor();
  else if (group === "support")
    support(version).catch((e) => {
      if (generation === version) {
        content.querySelector(".empty")?.remove();
        notify(e.message, true);
      }
    });
  else if (group === "socials")
    content.append(
      card(
        "Ссылки на сообщества",
        "socials",
        ...["Telegram", "Discord", "YouTube", "TikTok"].map((k, i) =>
          field(i, data.socials, k, "url", "https://…"),
        ),
      ),
    );
  else ({ project, server, build, pages })[group]();
  change();
}
$("#sections").onclick = (e) => {
  const b = e.currentTarget;
  b.setAttribute(
    "aria-expanded",
    String(b.getAttribute("aria-expanded") !== "true"),
  );
};
function mount() {
  nav.replaceChildren();
  for (const k of Object.keys(groups)) {
    const label = { project: "Управление", news: "Контент", stats: "Игроки" }[
      k
    ];
    if (label) nav.append(el("small", label));
    const b = button(
      groups[k][0],
      () => {
        group = k;
        render();
        window.scrollTo(0, 0);
        if (nav.offsetWidth)
          b.scrollIntoView({ block: "nearest", inline: "nearest" });
      },
      "",
      k,
    );
    b.dataset.tab = k;
    nav.append(b);
  }
  $("#editor").hidden = false;
  render();
}
async function login() {
  try {
    data = await api("GET");
    original = JSON.stringify(data);
    $("#code").value = "";
    $("#login").hidden = true;
    mount();
    refreshStatus();
  } catch (err) {
    token = "";
    notify(err.message, true);
    if (viaSite) {
      const a = el("a", "Вернуться в профиль", "return");
      a.href = "/account";
      document.body.append(a);
    }
  }
}
$("#login").onsubmit = (e) => {
  e.preventDefault();
  token = $("#code").value;
  login();
};
$("#save").prepend(icon("save"));
$("#save").onclick = async () => {
  if (saving || !data) return;
  const invalid = content.querySelector(":invalid");
  if (invalid) {
    invalid.reportValidity();
    return;
  }
  saving = true;
  $("#editor").inert = true;
  $("#save").textContent = "Сохранение…";
  try {
    data = await api("PUT", data);
    original = JSON.stringify(data);
    change();
    if (group === "support") $("#save").hidden = true;
    notify("Изменения сохранены");
  } catch (e) {
    notify(e.message, true);
  } finally {
    saving = false;
    $("#editor").inert = false;
    $("#save").replaceChildren(icon("save"), "Сохранить");
  }
};
$("#undo").onclick = () => {
  if (confirm("Отменить несохранённые изменения во всех разделах?")) {
    data = JSON.parse(original);
    render();
  }
};
window.addEventListener("beforeunload", (e) => {
  if (dirty) {
    e.preventDefault();
    e.returnValue = "";
  }
});
$("#logout").append(icon("logout"), viaSite ? "В профиль" : "Выйти");
$("#logout").onclick = () => {
  if (viaSite) return location.assign("/account");
  if (dirty && !confirm("Выйти без сохранения?")) return;
  dirty = false;
  location.reload();
};
$("#website").append(icon("open"));
if (viaSite) login();
else {
  $("#website").hidden = true;
  $("#login").hidden = false;
}
