// src/ui/signin.jsx
import { React, Field, Header, logo } from "./components.js";
var { useState, useRef, useLayoutEffect } = React;
function SignIn({ controls, busy, status, post: post2, submit, config, notice }) {
  const [name, setName] = useState(""), [password, setPassword] = useState("");
  const [visible, reveal] = useState(false), [remember, save] = useState(true);
  const [error, setError] = useState("");
  const anchor = useRef(null), frame = useRef(null);
  useLayoutEffect(() => {
    const box = frame.current;
    const size = () => {
      box.style.setProperty("--fit", Math.min(box.clientWidth / 740, box.clientHeight / 1030));
      box.style.setProperty("--bar-scale", Math.max(1, Math.min(2, box.clientWidth / 1120, box.clientHeight / 700)));
    };
    const observer = new ResizeObserver(size);
    observer.observe(box);
    size();
    return () => observer.disconnect();
  }, []);
  function login(e) {
    e.preventDefault();
    if (busy) return;
    if (!name.trim()) return setError("Введи ник или почту.");
    if (!password) return setError("Введи пароль.");
    setError("");
    submit({ name: name.trim(), password, remember });
    setPassword("");
    reveal(false);
  }
  return /* @__PURE__ */ React.createElement("div", { ref: frame, className: "app login-screen", "data-screen": "login", onMouseDown: (e) => {
    if (e.button === 0 && e.target.closest("[data-tauri-drag-region]") && !e.target.closest("button")) post2(e.detail === 2 ? "max" : "drag");
  } }, /* @__PURE__ */ React.createElement("div", { className: "app-field" }, /* @__PURE__ */ React.createElement(Field, { cells: logo, anchor, at: "home", field: true })), /* @__PURE__ */ React.createElement(Header, { center: null, window: controls }), /* @__PURE__ */ React.createElement("form", { className: "signin", onSubmit: login, autoComplete: "off" }, /* @__PURE__ */ React.createElement("div", { className: "login-shield", ref: anchor }), /* @__PURE__ */ React.createElement("h1", null, "Вход"), /* @__PURE__ */ React.createElement("div", { className: "login-message", role: "alert" }, error || status.replace(/^❌ /, "")), /* @__PURE__ */ React.createElement("label", { htmlFor: "identity" }, "Ник или почта"), /* @__PURE__ */ React.createElement("input", { id: "identity", value: name, onChange: (e) => {
    setName(e.target.value);
    setError("");
  }, maxLength: 254, placeholder: "Ник на сервере", autoCapitalize: "off", spellCheck: false }), /* @__PURE__ */ React.createElement("label", { htmlFor: "secret" }, "Пароль"), /* @__PURE__ */ React.createElement("div", { className: "password-line" }, /* @__PURE__ */ React.createElement("input", { id: "secret", type: visible ? "text" : "password", autoComplete: "off", value: password, onChange: (e) => {
    setPassword(e.target.value);
    setError("");
  }, maxLength: 128, placeholder: "Пароль от сайта" }), /* @__PURE__ */ React.createElement("button", { type: "button", className: "peek", "aria-label": visible ? "Скрыть пароль" : "Показать пароль", onClick: () => reveal(!visible) }, /* @__PURE__ */ React.createElement("svg", { width: "30", height: "30", viewBox: "0 0 24 24", fill: "none", stroke: "currentColor", strokeWidth: "2" }, /* @__PURE__ */ React.createElement("path", { d: "M2 12C6 3 18 3 22 12C18 21 6 21 2 12Z" }), /* @__PURE__ */ React.createElement("circle", { cx: "12", cy: "12", r: "3" }), visible && /* @__PURE__ */ React.createElement("path", { d: "M3 3L21 21" })))), /* @__PURE__ */ React.createElement("label", { className: "remember", title: "На 14 дней с момента входа" }, /* @__PURE__ */ React.createElement("input", { type: "checkbox", checked: remember, onChange: (e) => save(e.target.checked) }), "Запомнить на этом компьютере"), /* @__PURE__ */ React.createElement("button", { className: "enter", type: "submit", disabled: busy }, busy ? "Проверяем вход…" : "Войти"), /* @__PURE__ */ React.createElement("div", { className: "login-links" }, /* @__PURE__ */ React.createElement("button", { type: "button", disabled: busy, onClick: () => post2("register") }, "Регистрация на сайте"), /* @__PURE__ */ React.createElement("button", { type: "button", disabled: busy, onClick: () => post2("recover") }, "Забыли пароль"))), notice);
}

// src/ui/app.jsx
import {
  React as React2,
  ReactDOM,
  Field as Field2,
  Header as Header2,
  Controls,
  Tabs,
  Home,
  News,
  logo as logo2,
  empty,
  sections,
  languages,
  normalizeNews,
  useProgress
} from "./components.js";
var { useState: useState2, useEffect, useRef: useRef2 } = React2;
var post = (op, data) => window.ipc.postMessage(JSON.stringify({ op, data }));
function suppress(event) {
  event.preventDefault();
  event.stopImmediatePropagation();
}
for (const type of ["contextmenu", "pointerdown", "pointerup", "mousedown", "mouseup", "auxclick", "click"]) {
  window.addEventListener(type, (e) => {
    if (type === "contextmenu" || e.button === 2) suppress(e);
  }, true);
}
window.addEventListener("keydown", (e) => {
  if (e.key === "F12" || e.shiftKey && e.key === "F10" || e.ctrlKey && (e.code === "KeyU" || e.shiftKey && ["KeyI", "KeyJ", "KeyC"].includes(e.code))) suppress(e);
}, true);
function UpdateRequired() {
  return /* @__PURE__ */ React2.createElement("div", { className: "app required-screen", onMouseDown: (e) => {
    if (e.button === 0 && e.target.closest("[data-tauri-drag-region]") && !e.target.closest("button")) post("drag");
  } }, /* @__PURE__ */ React2.createElement(Header2, { center: null, window: /* @__PURE__ */ React2.createElement("button", { type: "button", className: "update-close", "aria-label": "Закрыть", onClick: () => post("close") }, "×") }), /* @__PURE__ */ React2.createElement("div", { className: "update-warning", role: "alert" }, /* @__PURE__ */ React2.createElement("svg", { width: "23", height: "23", viewBox: "0 0 24 24", fill: "none", stroke: "currentColor", strokeWidth: "2", "aria-hidden": "true" }, /* @__PURE__ */ React2.createElement("circle", { cx: "12", cy: "12", r: "10" }), /* @__PURE__ */ React2.createElement("path", { d: "M12 6v8m0 2v2" })), /* @__PURE__ */ React2.createElement("div", null, /* @__PURE__ */ React2.createElement("strong", null, "Установленная вами версия лаунчера устарела!"), /* @__PURE__ */ React2.createElement("p", null, "Перекачайте новую с ", /* @__PURE__ */ React2.createElement("button", { type: "button", onClick: () => post("site") }, "сайта")))));
}
var localList = (key) => {
  try {
    return JSON.parse(localStorage.getItem(key) || "[]");
  } catch {
    return [];
  }
};
var store = (key, val) => localStorage.setItem(key, JSON.stringify(val));
function Settings({
  config,
  change,
  task,
  action,
  section,
  setSection,
  status,
  heap
}) {
  const s = config;
  const [presets, update] = useState2(() => localList("presets"));
  const set = (key, val) => change({ ...s, [key]: val });
  const toggle = (key, label) => /* @__PURE__ */ React2.createElement("label", { className: "inline" }, label, /* @__PURE__ */ React2.createElement("span", { className: "s-switch" }, /* @__PURE__ */ React2.createElement(
    "input",
    {
      type: "checkbox",
      checked: s[key],
      onChange: (e) => set(key, e.target.checked)
    }
  ), /* @__PURE__ */ React2.createElement("i", null)));
  function savePreset() {
    const next = [
      ...presets,
      {
        ram: s.ram,
        auto: s.auto,
        fullscreen: s.fullscreen,
        connect: s.connect,
        language: s.language
      }
    ];
    update(next);
    store("presets", next);
  }
  return /* @__PURE__ */ React2.createElement("main", { className: "p-page settings-page" }, /* @__PURE__ */ React2.createElement("aside", { className: "p-side set-side s-enter" }, /* @__PURE__ */ React2.createElement("nav", { className: "set-nav" }, sections.map((x) => /* @__PURE__ */ React2.createElement(
    "button",
    {
      key: x.id,
      "aria-current": x.id === section ? "page" : void 0,
      onClick: () => setSection(x.id)
    },
    x.name,
    /* @__PURE__ */ React2.createElement("small", null, {
      game: (s.auto ? heap : s.ram) / 1024 + " ГБ",
      presets: "Свои настройки",
      delivery: "Папка и проверка"
    }[x.id])
  ))), /* @__PURE__ */ React2.createElement(
    "button",
    {
      className: "f-btn",
      disabled: !!task,
      onClick: () => action("save")
    },
    "Сохранить"
  ), /* @__PURE__ */ React2.createElement("small", { className: "settings-version" }, "ExampleLaucnher")), /* @__PURE__ */ React2.createElement("section", { className: "p-main s-enter", key: section }, /* @__PURE__ */ React2.createElement("h2", null, sections.find((x) => x.id === section).name), status && /* @__PURE__ */ React2.createElement("p", { className: "result" }, status), /* @__PURE__ */ React2.createElement("div", { className: "fields" }, section === "game" && /* @__PURE__ */ React2.createElement(React2.Fragment, null, /* @__PURE__ */ React2.createElement("h3", null, "Память　", (s.auto ? heap : s.ram) / 1024, " ГБ"), /* @__PURE__ */ React2.createElement("div", { className: "s-seg" }, [true, false].map((auto) => /* @__PURE__ */ React2.createElement(
    "button",
    {
      key: String(auto),
      "aria-pressed": s.auto === auto,
      onClick: () => set("auto", auto)
    },
    auto ? "Авто (рекомендуется)" : "Вручную"
  ))), /* @__PURE__ */ React2.createElement(
    "input",
    {
      "aria-label": "Память",
      type: "range",
      min: "2048",
      max: "16384",
      step: "512",
      value: s.auto ? heap : s.ram,
      disabled: s.auto,
      onChange: (e) => set("ram", Number(e.target.value))
    }
  ), toggle("fullscreen", "Полноэкранный режим"), toggle("connect", "Заходить на сервер сразу"), /* @__PURE__ */ React2.createElement("label", null, "Язык игры", /* @__PURE__ */ React2.createElement(
    "select",
    {
      value: s.language,
      onChange: (e) => set("language", e.target.value)
    },
    languages.map((l) => /* @__PURE__ */ React2.createElement("option", { key: l.code, value: l.code }, l.name))
  ))), section === "presets" && /* @__PURE__ */ React2.createElement(React2.Fragment, null, /* @__PURE__ */ React2.createElement("p", { className: "s-note" }, "Сохраните параметры игры для быстрого переключения."), /* @__PURE__ */ React2.createElement("button", { className: "s-link", onClick: savePreset }, "＋ Создать пресет"), presets.map((preset, i) => /* @__PURE__ */ React2.createElement("div", { className: "actions", key: i }, /* @__PURE__ */ React2.createElement(
    "button",
    {
      className: "f-btn ghost",
      onClick: () => {
        change({ ...s, ...preset });
        setSection("game");
      }
    },
    "Пресет ",
    i + 1,
    " · ",
    preset.auto ? "Авто" : preset.ram + " МБ",
    " ",
    "· ",
    preset.language
  ), /* @__PURE__ */ React2.createElement(
    "button",
    {
      className: "s-link",
      onClick: () => {
        const next = presets.filter((_, k) => k !== i);
        update(next);
        store("presets", next);
      }
    },
    "Удалить"
  )))), section === "delivery" && /* @__PURE__ */ React2.createElement(React2.Fragment, null, /* @__PURE__ */ React2.createElement("div", { className: "file-actions" }, /* @__PURE__ */ React2.createElement("div", null, /* @__PURE__ */ React2.createElement("h3", null, "Папка игры"), /* @__PURE__ */ React2.createElement("p", null, "Здесь хранятся моды, ресурсы и настройки Minecraft."), /* @__PURE__ */ React2.createElement("button", { className: "s-link", disabled: !!task, onClick: () => post("gamefolder") }, "Открыть папку игры ↗")), /* @__PURE__ */ React2.createElement("div", null, /* @__PURE__ */ React2.createElement("h3", null, "Целостность сборки"), /* @__PURE__ */ React2.createElement("p", null, "Лаунчер восстановит отсутствующие и изменённые файлы. Копии изменённых настроек останутся в папке backup-config."), /* @__PURE__ */ React2.createElement("button", { className: "f-btn small", disabled: !!task, onClick: () => action("verify") }, "Проверить целостность сборки")), /* @__PURE__ */ React2.createElement("button", { className: "s-link", disabled: !!task, onClick: () => post("folder") }, "Открыть папку с журналом ошибок ↗"))))));
}
function makeFailure(error, phase) {
  const clean = String(error).replace(/[A-Za-z]:[\\/]+Users[\\/]+[^\\/\r\n]+/gi, "%USERPROFILE%").replace(/(https?:\/\/[^\s?]+)\?[^\s]+/gi, "$1").replace(/\b(?:bearer|password|token|cookie|authorization|session|pin)\b[:=\s]+[^\r\n]*/gi, "[скрыто]").replace(/\b[a-f0-9]{16,}\b/gi, "[скрыто]").slice(0, 1400);
  const time = (/* @__PURE__ */ new Date()).toISOString();
  return { phase, clean, time, report: [navigator.platform.startsWith("Mac") ? "ExampleLaucnher · macOS" : "ExampleLaucnher · Windows x64", time, phase, clean].join("\n") };
}
function FailureNotice({ failure, close }) {
  const [copy, setCopy] = useState2("Скопировать ошибку");
  const area = useRef2(null);
  async function copyReport() {
    try {
      await navigator.clipboard.writeText(failure.report);
      setCopy("Скопировано ✓");
    } catch {
      const field = area.current;
      if (!field) return;
      field.focus();
      field.select();
      let done = false;
      try {
        done = document.execCommand("copy");
      } catch {
      }
      if (!done) {
        field.classList.add("manual");
        field.focus();
        field.select();
      }
      setCopy(done ? "Скопировано ✓" : "Нажмите Ctrl + C");
    }
  }
  return /* @__PURE__ */ React2.createElement("aside", { className: "failure-notice", "aria-label": "Ошибка лаунчера" }, /* @__PURE__ */ React2.createElement("button", { className: "failure-close", type: "button", "aria-label": "Закрыть уведомление", onClick: close }, "×"), /* @__PURE__ */ React2.createElement("div", { role: "alert" }, /* @__PURE__ */ React2.createElement("strong", null, /* @__PURE__ */ React2.createElement("span", { "aria-hidden": "true" }, "!"), failure.phase), /* @__PURE__ */ React2.createElement("p", null, failure.clean)), /* @__PURE__ */ React2.createElement("textarea", { ref: area, readOnly: true, tabIndex: -1, "aria-label": "Отчёт для администратора", value: failure.report }), /* @__PURE__ */ React2.createElement("button", { className: "failure-copy", type: "button", onClick: copyReport }, copy), /* @__PURE__ */ React2.createElement("small", null, "Для администратора"));
}
function PlayerHead({ pixels }) {
  const canvas = useRef2(null);
  React2.useLayoutEffect(() => {
    if (canvas.current && pixels?.length === 256) {
      const ctx = canvas.current.getContext("2d");
      ctx.putImageData(new ImageData(new Uint8ClampedArray(pixels), 8, 8), 0, 0);
    }
  }, [pixels]);
  if (pixels?.length !== 256) return /* @__PURE__ */ React2.createElement("img", { src: "/ui/head-0.png", alt: "" });
  return /* @__PURE__ */ React2.createElement("canvas", { className: "player-head", width: "8", height: "8", "aria-hidden": "true", ref: canvas });
}
function Launcher() {
  const [avatar, setAvatar] = useState2(null);
  const owner = useRef2("");
  const [obsolete, block] = useState2(false);
  const transfer = useRef2("Скачивание сборки");
  const [failure, setFailure] = useState2(null);
  const phase = useRef2("Запуск лаунчера");
  const notice = failure && /* @__PURE__ */ React2.createElement(FailureNotice, { key: failure.time, failure, close: () => setFailure(null) });
  const [user, setUser] = useState2(""), [access, showAccess] = useState2(false);
  const [s, config] = useState2(null), [task, setTask] = useState2("init"), [page, go] = useState2("home"), [section, setSection] = useState2("game");
  const [ready, setReady] = useState2(false), [heap, setHeap] = useState2(4096), [running, run] = useState2(false), [status, message] = useState2(""), [progress, advance] = useState2(null);
  const [tab, setTab] = useState2("news"), [selected, select] = useState2(null), [read, setRead] = useState2(() => localList("read")), [news, publish] = useState2([]), [maximized, max] = useState2(false);
  const figure = useRef2(null), loaded = useRef2(false);
  const loading = task === "verify" || task === "run" && !running;
  const launch = useProgress(null, progress, loading, running);
  const unread = news.filter((n) => !read.includes(n.id)).length;
  function mark(ids) {
    setRead((prev) => {
      const next = [.../* @__PURE__ */ new Set([...prev, ...ids])];
      store("read", next);
      return next;
    });
  }
  function action(op) {
    if (task || !user || obsolete) return;
    if (op === "verify" || op === "run") {
      phase.current = op === "verify" ? "Проверка целостности сборки" : "Подготовка запуска";
      if (op === "verify") go("home");
      advance({ stage: "check", message: phase.current, percent: 0 });
    }
    setTask(op);
    message("");
    post(op, ["verify", "news"].includes(op) ? void 0 : s);
  }
  useEffect(() => {
    window.receive = (m) => {
      if (m.outdated) {
        block(true);
        return;
      }
      if (m.verified) {
        go("settings");
        setSection("delivery");
      }
      if (m.transfer) transfer.current = m.transfer;
      if (m.phase) phase.current = m.phase;
      if (m.bytes) phase.current = transfer.current;
      if (m.error && m.operation !== "login" && m.operation !== "news") {
        const title = m.operation === "init" ? "Получение каталога" : m.operation === "other" ? "Ошибка лаунчера" : phase.current;
        setFailure(makeFailure(m.error, title));
      }
      if (m.avatarOwner && m.avatarOwner === owner.current) setAvatar(m.avatar);
      if (m.user !== void 0) {
        if (owner.current !== m.user) setAvatar(null);
        owner.current = m.user;
        setUser(m.user);
        if (!m.user) {
          go("home");
          loaded.current = false;
        }
        showAccess(false);
        message("");
      }
      if (m.accent) document.documentElement.style.setProperty("--acc", m.accent);
      if (m.config) config(m.config);
      if (m.ready !== void 0) setReady(m.ready);
      if (m.heap) setHeap(m.heap);
      if (m.status || m.error) message(m.error ? "❌ " + m.error : m.status);
      if (m.running) {
        run(true);
        advance(null);
      }
      if (m.status?.startsWith("Подготовка Java") || m.status?.startsWith("Запускаем Minecraft"))
        advance({ stage: "check", message: m.status, percent: 0 });
      if (m.news) {
        message("");
        try {
          publish(normalizeNews(m.news));
        } catch {
          message("Не удалось прочитать новости");
        }
      }
      if (m.bytes || m.transfer)
        advance({
          stage: "download",
          bytesDone: m.bytes,
          bytesTotal: m.total,
          speedBps: m.speed,
          percent: m.total ? 100 * m.bytes / m.total : 0,
          message: transfer.current + (m.status?.includes("GitHub") ? " · GitHub" : "")
        });
      if (m.checked && !m.running)
        advance({
          stage: "check",
          filesTotal: m.count,
          percent: 100 * m.checked / m.count,
          message: m.file
        });
      if (m.status?.startsWith("Распаковка"))
        advance({ stage: "unpack", message: m.status, percent: 100 });
      if (m.busy === false || m.error) {
        setTask("");
        run(false);
        advance(null);
      }
    };
    post("init");
    const resize = () => {
      const z = Math.max(
        1,
        Math.min(
          2,
          Math.round(Math.min(innerWidth / 1120, innerHeight / 700) * 50) / 50
        )
      );
      document.documentElement.style.zoom = z;
      document.documentElement.style.setProperty("--ui-scale", String(z));
      max(innerWidth >= screen.availWidth - 4);
    };
    resize();
    window.addEventListener("resize", resize);
    return () => window.removeEventListener("resize", resize);
  }, []);
  useEffect(() => {
    if (!obsolete && user && s && !task && !loaded.current) {
      loaded.current = true;
      if (s.hasNews && !s.offline) action("news");
    }
  }, [s, task, user]);
  document.documentElement.dataset.motion = s?.reduced ? "calm" : "full";
  if (obsolete) return /* @__PURE__ */ React2.createElement(UpdateRequired, null);
  if (!s) return /* @__PURE__ */ React2.createElement("main", { className: "boot-screen", "aria-busy": "true" }, /* @__PURE__ */ React2.createElement("button", { className: "boot-close", type: "button", "aria-label": "Закрыть", onClick: () => post("close") }, "×"), /* @__PURE__ */ React2.createElement("div", { className: "boot-content", role: "status" }, /* @__PURE__ */ React2.createElement("span", { className: "boot-spinner", "aria-hidden": "true" }), /* @__PURE__ */ React2.createElement("strong", null, "ExampleLaucnher"), /* @__PURE__ */ React2.createElement("p", null, status || "Запускаем лаунчер…")), notice);
  const mode = {
    id: "custom-free",
    name: s.name,
    version: s.version,
    loader: s.loader,
    profileState: "ACTIVE",
    launchable: true
  };
  const navigate = (target) => {
    message("");
    go(target);
  };
  const center = /* @__PURE__ */ React2.createElement(
    Tabs,
    {
      page,
      unread,
      progress: loading ? launch.fraction : null,
      onHome: () => navigate("home"),
      onSettings: () => navigate("settings"),
      onNews: () => navigate("news")
    }
  );
  const controls = /* @__PURE__ */ React2.createElement(
    Controls,
    {
      maximized,
      onMinimize: () => post("min"),
      onToggleMaximize: () => post("max"),
      onClose: () => post("close")
    }
  );
  if (!user) return /* @__PURE__ */ React2.createElement(
    SignIn,
    {
      controls,
      post,
      busy: !!task,
      config: s,
      status,
      notice,
      submit: (data) => {
        setTask("login");
        message("");
        post("login", data);
      }
    }
  );
  return /* @__PURE__ */ React2.createElement(
    "div",
    {
      className: "app",
      "data-screen": page,
      "data-motion": s.reduced ? "calm" : "full",
      onMouseDown: (e) => {
        if (e.button === 0 && e.target.closest("[data-tauri-drag-region]") && !e.target.closest("button"))
          post(e.detail === 2 ? "max" : "drag");
      }
    },
    notice,
    access && /* @__PURE__ */ React2.createElement("div", { className: "device-overlay", onMouseDown: (e) => {
      if (e.target === e.currentTarget) showAccess(false);
    } }, /* @__PURE__ */ React2.createElement("form", { onSubmit: (e) => e.preventDefault() }, /* @__PURE__ */ React2.createElement("button", { type: "button", className: "dismiss", onClick: () => showAccess(false) }, "×"), /* @__PURE__ */ React2.createElement("h2", { className: "player-profile" }, /* @__PURE__ */ React2.createElement(PlayerHead, { pixels: avatar }), user), /* @__PURE__ */ React2.createElement("p", null, "Аккаунт Example"), /* @__PURE__ */ React2.createElement("button", { type: "button", disabled: !!task, onClick: () => post("account") }, "Открыть профиль на сайте ↗"), /* @__PURE__ */ React2.createElement("button", { type: "button", disabled: !!task, onClick: () => {
      setTask("logout");
      post("logout");
    } }, "Выйти"))),
    /* @__PURE__ */ React2.createElement("div", { className: "app-field" }, /* @__PURE__ */ React2.createElement(
      Field2,
      {
        key: String(s.reduced),
        cells: page === "home" ? logo2 : empty,
        anchor: figure,
        at: page,
        field: true,
        paused: running
      }
    )),
    /* @__PURE__ */ React2.createElement(Header2, { center, window: controls }, /* @__PURE__ */ React2.createElement(
      "button",
      {
        className: "l-me",
        onClick: () => {
          message("");
          showAccess(true);
        },
        title: "Профиль"
      },
      /* @__PURE__ */ React2.createElement(PlayerHead, { pixels: avatar }),
      user || "Войти"
    )),
    page === "home" && /* @__PURE__ */ React2.createElement(
      Home,
      {
        mode,
        modes: [mode],
        selectedModeId: mode.id,
        launchDisabled: !!task,
        launchLabel: !user ? "Войти" : "Играть",
        launchTitle: ready ? "Проверить и запустить Minecraft" : "Загрузить сборку и запустить Minecraft",
        isLaunching: loading,
        isGameRunning: running,
        statusMessage: status,
        launch,
        buildLine: ready ? "Сборка готова к игре" : s.available ? "Доступна загрузка" : "Каталог временно недоступен",
        serverMode: "free",
        memory: {
          text: "Память: " + (s.auto ? heap : s.ram) / 1024 + " GB" + (s.auto ? " (авто)" : "")
        },
        news,
        newsLoading: task === "news",
        newsUnread: unread > 0,
        figure,
        onLaunch: () => action("run"),
        onStop: () => post("cancel"),
        onCancelDelivery: () => post("cancel"),
        onReadNews: (id) => {
          select(id);
          setTab("news");
          go("news");
        }
      }
    ),
    page === "settings" && /* @__PURE__ */ React2.createElement(
      Settings,
      {
        config: s,
        change: config,
        ...{ section, setSection, action, task, status, heap }
      }
    ),
    page === "news" && /* @__PURE__ */ React2.createElement(
      News,
      {
        tab,
        onTab: setTab,
        news,
        loading: task === "news",
        error: status.startsWith("❌") ? status : !s.hasNews && !news.length ? "Новости пока недоступны" : "",
        readIds: read,
        selectedId: selected,
        onSelect: select,
        onRead: (id) => mark([id]),
        onReadAll: () => mark(news.map((n) => n.id)),
        onRefresh: () => action("news"),
        notifications: [],
        unreadNews: unread,
        unreadNotifications: 0,
        figure
      }
    )
  );
}
ReactDOM.createRoot(document.getElementById("root")).render(/* @__PURE__ */ React2.createElement(Launcher, null));
