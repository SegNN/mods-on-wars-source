import {React,Field,Header,logo} from "./components.js";
const {useState,useRef,useLayoutEffect}=React;
export function SignIn({controls, busy, status, post, submit, config, notice}) {
  const [name,setName]=useState(""), [password,setPassword]=useState("");
  const [visible,reveal]=useState(false), [remember,save]=useState(true);
  const [error,setError]=useState("");
  const anchor=useRef(null), frame=useRef(null);
  useLayoutEffect(()=>{
    const box=frame.current;
    const size=()=>{
      box.style.setProperty("--fit", Math.min(box.clientWidth/740,box.clientHeight/1030));
      box.style.setProperty("--bar-scale",Math.max(1,Math.min(2,box.clientWidth/1120,box.clientHeight/700)));
    };
    const observer=new ResizeObserver(size);
    observer.observe(box); size();
    return ()=>observer.disconnect();
  },[]);
  function login(e){
    e.preventDefault();
    if(busy)return;
    if(!name.trim())return setError("Введи ник или почту.");
    if(!password)return setError("Введи пароль.");
    setError("");
    submit({name:name.trim(),password,remember});
    setPassword("");reveal(false);
  }
  return <div ref={frame} className="app login-screen" data-screen="login" onMouseDown={e=>{
    if(e.button===0 && e.target.closest("[data-tauri-drag-region]") && !e.target.closest("button"))post(e.detail===2?"max":"drag");
  }}>
    <div className="app-field"><Field cells={logo} anchor={anchor} at="home" field={true} /></div>
    <Header center={null} window={controls}/>
    <form className="signin" onSubmit={login} autoComplete="off">
      <div className="login-shield" ref={anchor}/>
      <h1>Вход</h1>
      <div className="login-message" role="alert">{error || status.replace(/^❌ /,"")}</div>
      <label htmlFor="identity">Ник или почта</label>
      <input id="identity" value={name} onChange={e=>{setName(e.target.value);setError("")}} maxLength={254} placeholder="Ник на сервере" autoCapitalize="off" spellCheck={false}/>
      <label htmlFor="secret">Пароль</label>
      <div className="password-line">
        <input id="secret" type={visible?"text":"password"} autoComplete="off" value={password} onChange={e=>{setPassword(e.target.value);setError("")}} maxLength={128} placeholder="Пароль от сайта"/>
        <button type="button" className="peek" aria-label={visible?"Скрыть пароль":"Показать пароль"} onClick={()=>reveal(!visible)}>
          <svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"><path d="M2 12C6 3 18 3 22 12C18 21 6 21 2 12Z"/><circle cx="12" cy="12" r="3"/>{visible&&<path d="M3 3L21 21"/>}</svg>
        </button>
      </div>
      <label className="remember" title="На 14 дней с момента входа">
        <input type="checkbox" checked={remember} onChange={e=>save(e.target.checked)}/>Запомнить на этом компьютере
      </label>
      <button className="enter" type="submit" disabled={busy}>{busy?"Проверяем вход…":"Войти"}</button>
      <div className="login-links">
        <button type="button" disabled={busy} onClick={()=>post("register")}>Регистрация на сайте</button>
        <button type="button" disabled={busy} onClick={()=>post("recover")}>Забыли пароль</button>
      </div>
    </form>
    {notice}
  </div>
}
