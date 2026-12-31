import {SignIn} from "./signin.jsx";
import {
  React,
  ReactDOM,
  Field,
  Header,
  Controls,
  Tabs,
  Home,
  News,
  logo,
  empty,
  sections,
  languages,
  normalizeNews,
  useProgress,
} from "./components.js";
const { useState, useEffect, useRef } = React;
const post = (op, data) => window.ipc.postMessage(JSON.stringify({ op, data }));
function suppress(event){
  event.preventDefault();
  event.stopImmediatePropagation();
}
for(const type of ["contextmenu","pointerdown","pointerup","mousedown","mouseup","auxclick","click"]){
  window.addEventListener(type,e=>{if(type==="contextmenu" || e.button===2)suppress(e)},true);
}
window.addEventListener("keydown",e=>{
  if(e.key==="F12" || (e.shiftKey && e.key==="F10") ||
     (e.ctrlKey && (e.code==="KeyU" || e.shiftKey && ["KeyI","KeyJ","KeyC"].includes(e.code))))suppress(e);
},true);
function UpdateRequired(){
  return <div className="app required-screen" onMouseDown={e=>{
    if(e.button===0 && e.target.closest("[data-tauri-drag-region]") && !e.target.closest("button"))post("drag");
  }}>
    <Header center={null} window={<button type="button" className="update-close" aria-label="Закрыть" onClick={()=>post("close")}>×</button>}/>
    <div className="update-warning" role="alert">
      <svg width="23" height="23" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true"><circle cx="12" cy="12" r="10"/><path d="M12 6v8m0 2v2"/></svg>
      <div><strong>Установленная вами версия лаунчера устарела!</strong>
      <p>Перекачайте новую с <button type="button" onClick={()=>post("site")}>сайта</button></p></div>
    </div>
  </div>
}
const localList = (key) => {
  try {
    return JSON.parse(localStorage.getItem(key) || "[]");
  } catch {
    return [];
  }
};
const store = (key, val) => localStorage.setItem(key, JSON.stringify(val));
function Settings({
  config,
  change,
  task,
  action,
  section,
  setSection,
  status,
  heap,
}) {
  const s = config;
  const [presets, update] = useState(() => localList("presets"));
  const set = (key, val) => change({ ...s, [key]: val });
  const toggle = (key, label) => (
    <label className="inline">
      {label}
      <span className="s-switch">
        <input
          type="checkbox"
          checked={s[key]}
          onChange={(e) => set(key, e.target.checked)}
        />
        <i />
      </span>
    </label>
  );
  function savePreset() {
    const next = [
      ...presets,
      {
        ram: s.ram,
        auto: s.auto,
        fullscreen: s.fullscreen,
        connect: s.connect,
        language: s.language,
      },
    ];
    update(next);
    store("presets", next);
  }
  return (
    <main className="p-page settings-page">
      <aside className="p-side set-side s-enter">
        <nav className="set-nav">
          {sections.map((x) => (
            <button
              key={x.id}
              aria-current={x.id === section ? "page" : undefined}
              onClick={() => setSection(x.id)}
            >
              {x.name}
              <small>
                {
                  {
                    game: (s.auto ? heap : s.ram) / 1024 + " ГБ",
                    presets: "Свои настройки",
                    delivery: "Папка и проверка",
                  }[x.id]
                }
              </small>
            </button>
          ))}
        </nav>
        <button
          className="f-btn"
          disabled={!!task}
          onClick={() => action("save")}
        >
          Сохранить
        </button>
        <small className="settings-version">ExampleLaucnher</small>
      </aside>
      <section className="p-main s-enter" key={section}>
        <h2>{sections.find((x) => x.id === section).name}</h2>
        {status && <p className="result">{status}</p>}
        <div className="fields">
          {section === "game" && (
            <>
              <h3>Память　{(s.auto ? heap : s.ram) / 1024} ГБ</h3>
              <div className="s-seg">
                {[true, false].map((auto) => (
                  <button
                    key={String(auto)}
                    aria-pressed={s.auto === auto}
                    onClick={() => set("auto", auto)}
                  >
                    {auto ? "Авто (рекомендуется)" : "Вручную"}
                  </button>
                ))}
              </div>
              <input
                aria-label="Память"
                type="range"
                min="2048"
                max="16384"
                step="512"
                value={s.auto ? heap : s.ram}
                disabled={s.auto}
                onChange={(e) => set("ram", Number(e.target.value))}
              />
              {toggle("fullscreen", "Полноэкранный режим")}
              {toggle("connect", "Заходить на сервер сразу")}
              <label>
                Язык игры
                <select
                  value={s.language}
                  onChange={(e) => set("language", e.target.value)}
                >
                  {languages.map((l) => (
                    <option key={l.code} value={l.code}>
                      {l.name}
                    </option>
                  ))}
                </select>
              </label>
            </>
          )}
          {section === "presets" && (
            <>
              <p className="s-note">
                Сохраните параметры игры для быстрого переключения.
              </p>
              <button className="s-link" onClick={savePreset}>
                ＋ Создать пресет
              </button>
              {presets.map((preset, i) => (
                <div className="actions" key={i}>
                  <button
                    className="f-btn ghost"
                    onClick={() => {
                      change({ ...s, ...preset });
                      setSection("game");
                    }}
                  >
                    Пресет {i + 1} · {preset.auto ? "Авто" : preset.ram + " МБ"}{" "}
                    · {preset.language}
                  </button>
                  <button
                    className="s-link"
                    onClick={() => {
                      const next = presets.filter((_, k) => k !== i);
                      update(next);
                      store("presets", next);
                    }}
                  >
                    Удалить
                  </button>
                </div>
              ))}
            </>
          )}
          {section === "delivery" && (
            <>
              <div className="file-actions">
                <div><h3>Папка игры</h3>
                <p>Здесь хранятся моды, ресурсы и настройки Minecraft.</p>
                <button className="s-link" disabled={!!task} onClick={()=>post("gamefolder")}>Открыть папку игры ↗</button></div>
                <div><h3>Целостность сборки</h3>
                <p>Лаунчер восстановит отсутствующие и изменённые файлы. Копии изменённых настроек останутся в папке backup-config.</p>
                <button className="f-btn small" disabled={!!task} onClick={()=>action("verify")}>Проверить целостность сборки</button></div>
                <button className="s-link" disabled={!!task} onClick={()=>post("folder")}>Открыть папку с журналом ошибок ↗</button>
              </div>
            </>
          )}
        </div>
      </section>
    </main>
  );
}
function makeFailure(error, phase) {
  const clean=String(error)
    .replace(/[A-Za-z]:[\\/]+Users[\\/]+[^\\/\r\n]+/gi,"%USERPROFILE%")
    .replace(/(https?:\/\/[^\s?]+)\?[^\s]+/gi,"$1")
    .replace(/\b(?:bearer|password|token|cookie|authorization|session|pin)\b[:=\s]+[^\r\n]*/gi,"[скрыто]")
    .replace(/\b[a-f0-9]{16,}\b/gi,"[скрыто]").slice(0,1400);
  const time=new Date().toISOString();
  return {phase,clean,time,report:[navigator.platform.startsWith("Mac")?"ExampleLaucnher · macOS":"ExampleLaucnher · Windows x64",time,phase,clean].join("\n")};
}
function FailureNotice({failure,close}) {
  const [copy,setCopy]=useState("Скопировать ошибку");
  const area=useRef(null);
  async function copyReport(){
    try {
      await navigator.clipboard.writeText(failure.report);
      setCopy("Скопировано ✓");
    } catch {
      const field=area.current;
      if (!field) return;
      field.focus();field.select();
      let done=false;
      try{done=document.execCommand("copy")}catch{}
      if(!done){field.classList.add("manual");field.focus();field.select()}
      setCopy(done?"Скопировано ✓":"Нажмите Ctrl + C");
    }
  }
  return <aside className="failure-notice" aria-label="Ошибка лаунчера">
    <button className="failure-close" type="button" aria-label="Закрыть уведомление" onClick={close}>×</button>
    <div role="alert">
      <strong><span aria-hidden="true">!</span>{failure.phase}</strong>
      <p>{failure.clean}</p>
    </div>
    <textarea ref={area} readOnly tabIndex={-1} aria-label="Отчёт для администратора" value={failure.report}/>
    <button className="failure-copy" type="button" onClick={copyReport}>{copy}</button>
    <small>Для администратора</small>
  </aside>
}
function PlayerHead({pixels}){
  const canvas=useRef(null);
  React.useLayoutEffect(()=>{
    if(canvas.current && pixels?.length===256){
      const ctx=canvas.current.getContext("2d");
      ctx.putImageData(new ImageData(new Uint8ClampedArray(pixels),8,8),0,0);
    }
  },[pixels]);
  if(pixels?.length!==256)return <img src="/ui/head-0.png" alt=""/>;
  return <canvas className="player-head" width="8" height="8" aria-hidden="true" ref={canvas}/>;
}
function Launcher() {
  const [avatar,setAvatar]=useState(null);
  const owner=useRef("");
  const [obsolete,block]=useState(false);
  const transfer=useRef("Скачивание сборки");
  const [failure,setFailure]=useState(null);
  const phase=useRef("Запуск лаунчера");
  const notice=failure && <FailureNotice key={failure.time} failure={failure} close={()=>setFailure(null)}/>;
  const [user,setUser]=useState(""), [access,showAccess]=useState(false);
  const [s, config] = useState(null),
    [task, setTask] = useState("init"),
    [page, go] = useState("home"),
    [section, setSection] = useState("game");
  const [ready, setReady] = useState(false),
    [heap, setHeap] = useState(4096),
    [running, run] = useState(false),
    [status, message] = useState(""),
    [progress, advance] = useState(null);
  const [tab, setTab] = useState("news"),
    [selected, select] = useState(null),
    [read, setRead] = useState(() => localList("read")),
    [news, publish] = useState([]),
    [maximized, max] = useState(false);
  const figure = useRef(null),
    loaded = useRef(false);
  const loading = task==="verify" || (task==="run" && !running);
  const launch = useProgress(null, progress, loading, running);
  const unread = news.filter((n) => !read.includes(n.id)).length;
  function mark(ids) {
    setRead((prev) => {
      const next = [...new Set([...prev, ...ids])];
      store("read", next);
      return next;
    });
  }
  function action(op) {
    if(task || !user || obsolete)return;
    if(op==="verify" || op==="run"){
      phase.current=op==="verify"?"Проверка целостности сборки":"Подготовка запуска";
      if(op==="verify")go("home");
      advance({stage:"check",message:phase.current,percent:0});
    }
    setTask(op);
    message("");
    post(op,["verify","news"].includes(op)?undefined:s);
  }
  useEffect(() => {
    window.receive = (m) => {
      if(m.outdated){block(true);return;}
      if(m.verified){go("settings");setSection("delivery");}
      if(m.transfer)transfer.current=m.transfer;
      if(m.phase)phase.current=m.phase;
      if(m.bytes)phase.current=transfer.current;
      if(m.error && m.operation!=="login" && m.operation!=="news"){
        const title=m.operation==="init"?"Получение каталога":m.operation==="other"?"Ошибка лаунчера":phase.current;
        setFailure(makeFailure(m.error,title));
      }
      if(m.avatarOwner && m.avatarOwner===owner.current)setAvatar(m.avatar);
      if (m.user!==undefined) {
        if(owner.current!==m.user)setAvatar(null);
        owner.current=m.user;
        setUser(m.user);if(!m.user){go("home");loaded.current=false;}showAccess(false);message("");}
      if (m.accent) document.documentElement.style.setProperty("--acc",m.accent);
 if (m.config) config(m.config);
      if (m.ready !== undefined) setReady(m.ready);
      if (m.heap) setHeap(m.heap);
      if (m.status || m.error) message(m.error ? "❌ " + m.error : m.status);
      if (m.running) {run(true);advance(null);}
      if(m.status?.startsWith("Подготовка Java") || m.status?.startsWith("Запускаем Minecraft"))
        advance({stage:"check",message:m.status,percent:0});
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
          percent: m.total ? (100 * m.bytes) / m.total : 0,
          message: transfer.current+(m.status?.includes("GitHub")?" · GitHub":""),
        });
      if (m.checked && !m.running)
        advance({
          stage: "check",
          filesTotal: m.count,
          percent: (100 * m.checked) / m.count,
          message: m.file,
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
          Math.round(Math.min(innerWidth / 1120, innerHeight / 700) * 50) / 50,
        ),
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
  if(obsolete)return <UpdateRequired/>;
  if (!s) return <main className="boot-screen" aria-busy="true">
    <button className="boot-close" type="button" aria-label="Закрыть" onClick={()=>post("close")}>×</button>
    <div className="boot-content" role="status"><span className="boot-spinner" aria-hidden="true"/><strong>ExampleLaucnher</strong><p>{status || "Запускаем лаунчер…"}</p></div>{notice}
  </main>;
  const mode = {
    id: "custom-free",
    name: s.name,
    version: s.version,
    loader: s.loader,
    profileState: "ACTIVE",
    launchable: true,
  };
  const navigate = (target) => {
    message("");
    go(target);
  };
  const center = (
    <Tabs
      page={page}
      unread={unread}
      progress={loading ? launch.fraction : null}
      onHome={() => navigate("home")}
      onSettings={() => navigate("settings")}
      onNews={() => navigate("news")}
    />
  );
  const controls = (
    <Controls
      maximized={maximized}
      onMinimize={() => post("min")}
      onToggleMaximize={() => post("max")}
      onClose={() => post("close")}
    />
  );
  if(!user)return <SignIn controls={controls} post={post} busy={!!task} config={s} status={status} notice={notice}
    submit={data=>{setTask("login");message("");post("login",data)}}/>;
  return (
    <div
      className="app"
      data-screen={page}
      data-motion={s.reduced ? "calm" : "full"}
      onMouseDown={(e) => {
        if (
          e.button === 0 &&
          e.target.closest("[data-tauri-drag-region]") &&
          !e.target.closest("button")
        )
          post(e.detail === 2 ? "max" : "drag");
      }}
    >
      {notice}
      {access && <div className="device-overlay" onMouseDown={e=>{if(e.target===e.currentTarget)showAccess(false)}}>
        <form onSubmit={e=>e.preventDefault()}>
          <button type="button" className="dismiss" onClick={()=>showAccess(false)}>×</button>
          <h2 className="player-profile"><PlayerHead pixels={avatar}/>{user}</h2>
          <p>Аккаунт Example</p>
          <button type="button" disabled={!!task} onClick={()=>post("account")}>Открыть профиль на сайте ↗</button>
          <button type="button" disabled={!!task} onClick={()=>{setTask("logout");post("logout")}}>Выйти</button>
        </form></div>}
      <div className="app-field">
        <Field
          key={String(s.reduced)}
          cells={page === "home" ? logo : empty}
          anchor={figure}
          at={page}
          field={true}
          paused={running}
        />
      </div>
      <Header center={center} window={controls}>
        <button
          className="l-me"
          onClick={() => {message("");showAccess(true)}}
          title="Профиль"
        >
          <PlayerHead pixels={avatar}/>
          {user || "Войти"}
        </button>
      </Header>
      {page === "home" && (
        <Home
          mode={mode}
          modes={[mode]}
          selectedModeId={mode.id}
          launchDisabled={!!task}
          launchLabel={!user ? "Войти" : "Играть"}
          launchTitle={ready ? "Проверить и запустить Minecraft" : "Загрузить сборку и запустить Minecraft"}
          isLaunching={loading}
          isGameRunning={running}
          statusMessage={status}
          launch={launch}
          buildLine={
            ready
              ? "Сборка готова к игре"
              : s.available
                ? "Доступна загрузка"
                : "Каталог временно недоступен"
          }
          serverMode="free"
          memory={{
            text:
              "Память: " +
              (s.auto ? heap : s.ram) / 1024 +
              " GB" +
              (s.auto ? " (авто)" : ""),
          }}
          news={news}
          newsLoading={task === "news"}
          newsUnread={unread > 0}
          figure={figure}
          onLaunch={() => action("run")}
          onStop={() => post("cancel")}
          onCancelDelivery={() => post("cancel")}
          onReadNews={(id) => {
            select(id);
            setTab("news");
            go("news");
          }}
        />
      )}
      {page === "settings" && (
        <Settings
          config={s}
          change={config}
          {...{ section, setSection, action, task, status, heap }}
        />
      )}
      {page === "news" && (
        <News
          tab={tab}
          onTab={setTab}
          news={news}
          loading={task === "news"}
          error={
            status.startsWith("❌")
              ? status
              : !s.hasNews && !news.length
                ? "Новости пока недоступны"
                : ""
          }
          readIds={read}
          selectedId={selected}
          onSelect={select}
          onRead={(id) => mark([id])}
          onReadAll={() => mark(news.map((n) => n.id))}
          onRefresh={() => action("news")}
          notifications={[]}
          unreadNews={unread}
          unreadNotifications={0}
          figure={figure}
        />
      )}
    </div>
  );
}
ReactDOM.createRoot(document.getElementById("root")).render(<Launcher />);
