let me;
const route = location.pathname;
const tabs = {
  profile: "Профиль",
  purchases: "Покупки",
  coupons: "Купоны",
  settings: "Почта и вход",
  support: "Поддержка",
};
const faceBase =
  "3333333333333333333333333111111311444411181001811100001100222200";
const paints = [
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
function portrait(face) {
  const canvas = el("canvas");
  canvas.width = canvas.height = 8;
  const c = canvas.getContext("2d");
  Array.from(face || faceBase).forEach((v, i) => {
    c.fillStyle = paints[v];
    c.fillRect(i % 8, i >> 3, 1, 1);
  });
  return canvas;
}
let profileSkin=null,skinTools=null,skinSync,skinReady=false;
function refreshHeads(){
  const cube=document.querySelector(".cab .portrait .cube");
  const user=document.querySelector(".userLink canvas");
  const texture=profileSkin?skinTools.atlas(profileSkin.pixels):null;
  const front=()=>texture?skinTools.side(texture,8,8):portrait(me.face);
  if(user)user.replaceWith(front());
  if(!cube)return;
  const link=cube.parentElement;
  link.href=texture?"/account#skin":"/head";
  link.querySelector("small").textContent=texture?"Изменить скин":"Перекрасить";
  if(texture){
    cube.classList.add("skin-cube");
    cube.replaceChildren(front(),skinTools.side(texture,16,8),skinTools.side(texture,0,8),skinTools.side(texture,8,0));
  }else{
    cube.classList.remove("skin-cube");
    cube.replaceChildren(front(),el("i"),el("i"),el("i"));
  }
}
async function loadProfileSkin(){
  const [tools,skin]=await Promise.all([import("./skin-editor.js"),api("skin")]);
  skinTools=tools;profileSkin=skin;skinReady=true;
  refreshHeads();skinSync?.(skin);
}
async function saveProfileSkin(data){
  await api("skin",data||{reset:true});
  profileSkin=data;refreshHeads();
  try{localStorage.setItem("example.skin.changed",JSON.stringify({name:me.name,time:Date.now()}))}catch{}
}
window.addEventListener("storage",e=>{
  if(me&&e.key==="example.skin.changed"&&e.newValue){
    try{if(JSON.parse(e.newValue).name===me.name)loadProfileSkin().catch(()=>{});}catch{}
  }
});
async function api(action, body) {
  const res = await fetch(
    "/api/account/" + action,
    body
      ? {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(body),
        }
      : {},
  );
  const result = await res.json();
  if (!res.ok) {
    if (res.status === 401 && me && action !== "login")
      location.assign("/login");
    throw Error(result.error);
  }
  return result;
}
function notice(msg, err = false) {
  const parent = document.querySelector("dialog[open]") || document.body;
  let n = parent.querySelector(":scope > .notice");
  if (!n) {
    n = el("div", null, "notice");
    n.role = "status";
    parent.append(n);
  }
  n.textContent = msg;
  n.style.color = err ? "var(--bad)" : "var(--ok)";
  clearTimeout(n.timer);
  n.timer = setTimeout(() => n.remove(), 5000);
}
function button(title, fn, cls = "f-btn") {
  const b = el("button", title, cls);
  b.type = "button";
  b.onclick = async () => {
    b.disabled = true;
    try {
      await fn();
    } catch (e) {
      notice(e.message, true);
    } finally {
      b.disabled = false;
    }
  };
  return b;
}
function modal(title) {
  const d = el("dialog", null, "pane");
  d.append(
    button("×", () => d.close(), "dismiss"),
    el("h3", title),
  );
  d.setAttribute("aria-label", title);
  d.querySelector(".dismiss").setAttribute("aria-label", "Закрыть");
  d.onclose = () => d.remove();
  document.body.append(d);
  d.showModal();
  return d;
}
function form(
  action,
  fields,
  label,
  done = () => location.reload(),
  extra = {},
) {
  const f = el("form", null, "fields");
  for (const [key, title, type = "text", value = ""] of fields) {
    const l = el("label", title),
      i = el(
        Array.isArray(type) ? "select" : type === "area" ? "textarea" : "input",
      );
    if (Array.isArray(type)) type.forEach((v) => i.append(new Option(v, v)));
    else if (type === "area") {
      i.rows = 6;
      i.minLength = 3;
      i.maxLength = 4000;
    } else {
      i.type = type;
      if (type === "password") {
        i.minLength = 10;
        i.maxLength = 128;
        i.autocomplete =
          key === "current" || action === "login"
            ? "current-password"
            : "new-password";
      }
      if (type === "file")
        i.accept = "image/png,image/webp,image/jpeg,video/mp4";
      if (type === "checkbox") l.className = "remember";
      if (value) i.value = value;
    }
    if (key === "title") {
      i.minLength = 3;
      i.maxLength = 120;
    }
    if (key === "name" && action === "register")
      i.pattern = "[a-zA-Z0-9_]{3,20}";
    i.required = !["file", "checkbox"].includes(type);
    i.name = key;
    l.append(i);
    f.append(l);
  }
  const out = el("output"),
    submit = el("button", label, "f-btn");
  submit.type = "submit";
  out.role = "alert";
  f.append(out, submit);
  f.onsubmit = async (e) => {
    e.preventDefault();
    submit.disabled = true;
    out.textContent = "";
    submit.textContent =
      action === "login"
        ? "Входим…"
        : action === "register"
          ? "Создаём аккаунт…"
          : "Отправляем…";

    try {
      const b = Object.fromEntries(new FormData(f));
      if (b.file?.size > 5242880) throw Error("Размер файла до 5 МБ");
      if (b.file?.size)
        b.file = await new Promise((ok, no) => {
          const r = new FileReader();
          r.onload = () => ok(r.result);
          r.onerror = no;
          r.readAsDataURL(b.file);
        });
      else delete b.file;
      const result = await api(action, { ...b, ...extra });
      out.textContent = "";
      done(result);
    } catch (err) {
      out.textContent = err.message;
    } finally {
      submit.textContent = label;
      submit.disabled = false;
    }
  };
  return f;
}
// Forms on /login and /register are also used by the dialog in the site header.
function revealPassword(input) {
  const box = el("div", null, "secret-entry");
  const toggle = el("button", null, "reveal");
  toggle.type = "button";
  const icon = document.createElementNS("http://www.w3.org/2000/svg", "svg");
  icon.setAttribute("viewBox", "0 0 24 24");
  icon.setAttribute("aria-hidden", "true");
  for (const path of [
    "M2 12Q12 -3 22 12Q12 27 2 12Z",
    "M15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0",
    "M3 3l18 18",
  ]) {
    const part = document.createElementNS(icon.namespaceURI, "path");
    part.setAttribute("d", path);
    icon.append(part);
  }
  toggle.append(icon);
  function state(visible) {
    input.type = visible ? "text" : "password";
    toggle.title = visible ? "Скрыть пароль" : "Показать пароль";
    toggle.setAttribute("aria-label", toggle.title);
    toggle.setAttribute("aria-pressed", String(visible));
  }
  state(false);
  toggle.onclick = () => state(input.type === "password");
  input.replaceWith(box);
  box.append(input, toggle);
}
function authPage(root, name, overlay = false) {
  const host = el(
    overlay ? "dialog" : "main",
    null,
    overlay ? "accessDialog" : "accessPage",
  );
  const panel = el("section", null, "accessPanel");
  const close = overlay
    ? button("×", () => host.close(), "dismiss")
    : link("×", "/", "dismiss");
  close.setAttribute("aria-label", overlay ? "Закрыть" : "На главную");
  const title = el(overlay ? "h2" : "h1");
  title.id = "access-title";
  host.setAttribute("aria-labelledby", title.id);
  const tip = el("p", null, "accessTip");
  const logo = makeImage("logo.png");
  const top = el("div", null, "accessTitle");
  top.append(logo, title);
  host.append(panel);
  root.append(host);
  const labels = {
    login: "Вход",
    register: "Регистрация",
    recover: "Восстановление",
    reset: "Новый пароль",
  };
  const submits = {
    login: "Войти",
    register: "Создать аккаунт",
    recover: "Получить код",
    reset: "Сохранить пароль",
  };
  let mail = "",
    identity = "",
    status = "";
  function show(view) {
    const reg = view === "register",
      login = view === "login",
      reset = view === "reset";
    title.textContent =
      login && name.length <= 9 ? "Вход в " + name : labels[view];
    if (!overlay) document.title = labels[view] + " · " + name;
    const fields = [];
    if (reg || login)
      fields.push([
        "name",
        reg ? "Ник игрока" : "Ник или почта",
        "text",
        reg ? "" : identity,
      ]);
    if (!login) fields.push(["email", "Электронная почта", "email", mail]);
    if (reset) fields.push(["pin", "Код восстановления"]);
    if (view !== "recover")
      fields.push(["password", reset ? "Новый пароль" : "Пароль", "password"]);
    if (login || reg) fields.push(["remember", "Запомнить меня", "checkbox"]);
    const f = form(view, fields, submits[view], () => {
      if (login || reg) {
        location.assign("/account");
        return;
      }
      if (!host.isConnected || !f.isConnected) return;
      mail = f.elements.namedItem("email").value.trim();
      if (reset) {
        identity = mail;
        status = "Пароль изменён. Войдите с новым паролем.";
        show("login");
      } else show("reset");
    });
    f.noValidate = true;
    const hints = {
      name: reg
        ? "3–20 символов. Латиница, цифры и _"
        : "Введите ник или почту",
      email: "Введите адрес с @ и доменом",
      password: "От 10 до 128 символов",
      pin: "Введите код восстановления",
    };
    const placeholders = {
      name: reg ? "Ваш ник" : "Ник или адрес почты",
      email: "name@example.com",
      password: login ? "Введите пароль" : "Минимум 10 символов",
      pin: "Код из сообщения",
    };
    const controls = [];
    for (const input of f.querySelectorAll("input:not([type=checkbox])")) {
      const key = input.name;
      const descriptor = input.parentElement;
      const column = el("div", null, "inputColumn");
      descriptor.replaceWith(column);
      column.append(descriptor, input);
      input.id = "access-" + key;
      descriptor.htmlFor = input.id;
      input.spellcheck = false;
      input.autocapitalize = "off";
      input.placeholder = placeholders[key];
      if (key !== "password")
        input.autocomplete =
          key === "name"
            ? "username"
            : key === "pin"
              ? "one-time-code"
              : "email";
      if (key === "email") input.maxLength = 254;
      if (key === "name") input.maxLength = reg ? 20 : 254;
      if (key === "password") revealPassword(input);
      const error = el("small", null, "fieldIssue");
      error.id = input.id + "-issue";
      input.setAttribute("aria-describedby", error.id);
      column.append(error);
      function validate() {
        const value = input.value.trim();
        const bad =
          !value ||
          !input.validity.valid ||
          (key === "email" && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)) ||
          (key === "password" && value.length < 10);
        error.textContent = bad ? hints[key] : "";
        input.setAttribute("aria-invalid", String(bad));
        return !bad;
      }
      input.onblur = () => {
        if (input.value) validate();
      };
      input.oninput = () => {
        if (input.getAttribute("aria-invalid") === "true") validate();
        f.querySelector("output").textContent = "";
      };
      controls.push({ input, validate });
    }
    const submit = f.onsubmit;
    f.onsubmit = async (e) => {
      e.preventDefault();
      if (f.hasAttribute("aria-busy")) return;
      const issues = controls.filter((row) => !row.validate());
      if (issues.length) {
        issues[0].input.focus();
        return;
      }
      f.setAttribute("aria-busy", "true");
      try {
        await submit(e);
      } finally {
        f.removeAttribute("aria-busy");
      }
    };
    const remember = f.querySelector(".remember");
    if (remember) {
      remember.prepend(remember.querySelector("input"));
      const row = el("div", null, "accessOptions");
      remember.replaceWith(row);
      row.append(remember);
      if (login)
        row.append(
          button(
            "Забыли пароль?",
            () => {
              identity = f.elements.namedItem("name").value.trim();
              if (identity.includes("@")) mail = identity;
              show("recover");
            },
            "accessLink",
          ),
        );
    }
    tip.textContent = login
      ? status
      : reg
        ? "Выберите ник для игры на сервере " + name + "."
        : reset
          ? "Код действует 15 минут. В локальной версии он сохраняется в папке ExampleAdmin на сервере."
          : "Укажите подтверждённую почту вашего аккаунта " + name + ".";
    tip.classList.toggle("success", login && !!status);
    status = "";
    const next = login ? "register" : "login";
    const alternate = el("div", null, "accessAlternate");
    if (login || reg)
      alternate.append(el("span", reg ? "Уже есть аккаунт?" : "Нет аккаунта?"));
    const caption = login
      ? "Зарегистрироваться"
      : reg
        ? "Войти"
        : "Вернуться ко входу";
    const change =
      overlay || (!reg && !login)
        ? button(caption, () => show(next), "accessLink")
        : link(caption, "/" + next, "accessLink");
    alternate.append(change);
    panel.replaceChildren(close, top, tip, f, alternate);
    if (host.open) controls[0].input.focus({ preventScroll: true });
  }
  show(route === "/register" ? "register" : location.search === "?recover=1" ? "recover" : "login");
  if (overlay) {
    host.onclose = () => host.remove();
    host.onclick = (e) => {
      if (e.target === host) host.close();
    };
    host.showModal();
    if (matchMedia("(pointer:fine)").matches)
      panel.querySelector("input").focus();
  }
}

function purchase(title, cost) {
  if (!me) return authPage(document.body, document.title, true);
  const d = modal(title);
  d.append(
    el("p", "С баланса будет списано " + cost + " FP."),
    button("Купить за " + cost + " FP", async () => {
      await api("buy", { title });
      location.assign("/account/purchases");
    }),
  );
}
function shopActions(parent, owned = []) {
  const row = el("div", null, "buyRow");
  for (const [title, cost] of Object.entries({
    Проходка: 100,
    GOLD: 220,
    "Место на сервере": 50,
  })) {
    const b = button(title + " · " + cost + " FP", () => purchase(title, cost));
    if (owned.includes(title)) {
      b.disabled = true;
      b.textContent = title + " · есть";
    }
    row.append(b);
  }
  parent.append(
    row,
    el("p", "Для пополнения баланса обратитесь к администратору сервера."),
    link("Связаться с поддержкой →", "/account/support", "s-link"),
  );
}
async function accountPage(root) {
  const tab = route.split("/")[2] || "profile";
  const p = await api("profile");
  const main = el("main", null, "cab"),
    intro = el("div", null, "intro"),
    info = el("div"),
    avatar = link("", "/head", "portrait");
  const cube = el("div", null, "cube");
  cube.append(portrait(p.face), el("i"), el("i"), el("i"));
  avatar.append(cube, el("small", "Перекрасить"));
  const pass = p.owned.includes("Проходка");
  info.append(
    el("h1", p.name),
    el("span", pass ? "С проходкой" : "Без проходки"),
    el("b", p.coins + " FP", "balance"),
    link("Пополнить", "/shop", "s-link"),
  );
  intro.append(info, avatar);
  const nav = el("nav", null, "cabTabs");
  for (const [key, label] of Object.entries(tabs))
    nav.append(
      link(
        label,
        key === "profile" ? "/account" : "/account/" + key,
        key === tab ? "active" : "",
      ),
    );
  nav.append(
    button(
      "Выйти",
      async () => {
        await api("logout", {});
        location.assign("/");
      },
      "exit",
    ),
  );
  const area = el("section", null, "area");
  area.dataset.tab = tab;
  main.append(intro, nav, area);
  root.append(main);
  refreshHeads();
  document.title = tabs[tab] + " · Example";
  nav.querySelector(".active")?.setAttribute("aria-current", "page");
  if (tab === "profile") {
    const box=el("div",null,"pane");
    box.append(el("h3","Лаунчер Example"), el("p","Войдите в лаунчере с ником или почтой и паролем от этого аккаунта. На личном компьютере вход можно запомнить на 14 дней."),link("Скачать лаунчер","/ExampleLaucnher.exe","f-btn"));
    if (p.is_admin === 1) area.append(link("Панель администратора", "/admin", "f-btn"));
    area.append(box);
    async function showSkin(){
      try{
        if(!skinReady)await loadProfileSkin();
        skinSync=await skinTools.editor(area,profileSkin,portrait(p.face),saveProfileSkin);
      }catch(err){
        const retry=button("Повторить загрузку скина",async()=>{
          retry.remove();area.querySelector(".skin-editor")?.remove();await showSkin();
        },"s-link");
        area.prepend(retry);
        notice("Не удалось загрузить скин",true);
      }
    }
    await showSkin();
    const offer = el("div", null, "pane offer"),
      stats = el("div", null, "metrics");
    offer.append(
      el("h3", pass ? "Проходка активна" : "Проходки пока нет"),
      pass
        ? link("Как играть", "/start", "f-btn")
        : button("Купить проходку", () => purchase("Проходка", 100)),
    );
    for (const [n, l] of [
      [p.kills, "Убийств"],
      [p.deaths, "Смертей"],
      [+(p.kills / Math.max(1, p.deaths)).toFixed(2), "Убийств на смерть"],
      [p.minutes + "м", "Время в игре"],
    ]) {
      const v = el("div");
      v.append(el("h2", String(n)), el("small", l));
      stats.append(v);
    }
    area.append(
      offer,
      stats,
      link(
        p.verified ? "Почта подтверждена" : "Подтвердить почту →",
        "/account/settings",
        "s-link",
      ),
    );
    return;
  }
  async function load() {
    area.replaceChildren(el("p", "Загрузка…"));
    try {
      const data = await api(tab);
      area.replaceChildren();
      if (tab === "settings") {
        area.classList.add("columns");
        const left = el("article"),
          right = el("article");
        left.append(
          el("h3", data.verified ? "Почта подтверждена" : "Почта"),
          form(
            "email",
            [
              ["email", "Адрес", "email", data.email],
              ["current", "Текущий пароль", "password"],
            ],
            "Сохранить почту",
          ),
        );
        if (!data.verified)
          left.append(
            button(
              "Получить код",
              async () => {
                const { file } = await api("send", {});
                const d = modal("Подтверждение");
                d.append(
                  el(
                    "p",
                    "Локальная доставка в %LOCALAPPDATA%\\ExampleAdmin\\" +
                      file +
                      ". Код действует 15 минут.",
                  ),
                  form("verify", [["pin", "Код"]], "Подтвердить"),
                );
              },
              "s-link",
            ),
          );
        right.append(
          el("h3", "Сменить пароль"),
          form(
            "password",
            [
              ["current", "Текущий пароль", "password"],
              ["password", "Новый пароль", "password"],
            ],
            "Сменить пароль",
          ),
        );
        area.append(left, right);
        return;
      }
      if (tab === "support") {
        area.classList.add("columns");
        const left = el("article"),
          right = el("article");
        left.append(
          el("h3", "Написать нам"),
          form(
            "support",
            [
              [
                "category",
                "О чём",
                [
                  "Лаунчер и игра",
                  "Ошибка или вылет",
                  "Лаги и FPS",
                  "Аккаунт и вход",
                  "Покупки и монеты",
                  "Вопрос по правилам",
                  "Другой вопрос",
                  "Жалоба на игрока",
                ],
              ],
              ["title", "Тема"],
              ["body", "Что случилось", "area"],
              ["file", "Фото или видео до 5 МБ", "file"],
            ],
            "Отправить",
            () => {
              notice("Обращение отправлено");
              load();
            },
          ),
        );
        const pack = new URLSearchParams(location.search).get("pack");
        if (pack && /^\d{2,4}$/.test(pack)) {
          left.querySelector("select").value = "Покупки и монеты";
          left.querySelector("input").value = "Пополнение на " + pack + " FP";
          left.querySelector("textarea").value =
            "Подскажите, как пополнить баланс на " + pack + " FP?";
        }
        right.append(el("h3", "Мои обращения"));
        if (!data.length) right.append(el("p", "Обращений пока нет."));
        for (const t of data) {
          const row = button(
            t.title,
            () => {
              const d = modal(t.title);
              for (const m of t.messages) {
                d.append(
                  el("small", m.staff ? "Поддержка" : "Вы"),
                  el("p", m.body),
                );
                if (m.attached)
                  d.append(
                    link(
                      "Скачать вложение",
                      "/api/account/file?id=" + m.id,
                      "s-link",
                    ),
                  );
              }
              if (t.status !== "Закрыто")
                d.append(
                  form(
                    "reply",
                    [["body", "Сообщение", "area"]],
                    "Ответить",
                    () => {
                      d.close();
                      load();
                    },
                    { id: t.id },
                  ),
                  button(
                    "Закрыть обращение",
                    async () => {
                      await api("close", { id: t.id });
                      d.close();
                      load();
                    },
                    "s-link",
                  ),
                );
            },
            "ticket",
          );
          row.append(
            el(
              "small",
              new Date(t.created).toLocaleDateString("ru") + " · " + t.status,
            ),
          );
          right.append(row);
        }
        area.append(left, right);
        return;
      }
      if (!data.length) {
        area.classList.add("emptyHistory");
        area.append(
          makeImage(tab === "coupons" ? "gold-key.webp" : "private-key.webp"),
          el("h3", tabs[tab]),
        );
      }
      if (!data.length)
        area.append(
          el(
            "p",
            tab === "coupons"
              ? "Купонов пока нет. Новый придёт после покупки."
              : "Покупок пока нет.",
          ),
        );
      for (const item of data) {
        const row = el("div", null, "ticket");
        if (tab === "purchases")
          row.append(
            el("b", item.title + " · " + item.cost + " FP"),
            el("small", new Date(item.created).toLocaleString("ru")),
          );
        else
          row.append(
            el("b", "+" + item.amount + " FP"),
            item.used
              ? el("small", "Использован")
              : button("Применить", async () => {
                  await api("redeem", { id: item.id });
                  location.reload();
                }),
          );
        area.append(row);
      }
      area.append(link("В магазин", "/shop", "f-btn"));
    } catch (e) {
      area.replaceChildren(
        el("p", e.message),
        button("Попробовать ещё раз", load),
      );
    }
  }
  await load();
}
