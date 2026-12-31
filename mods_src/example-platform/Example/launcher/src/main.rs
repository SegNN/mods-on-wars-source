#![cfg_attr(all(windows,not(debug_assertions)), windows_subsystem = "windows")]
mod config;
mod models;
mod services;
mod ui;
use anyhow::Result;
use models::{Action, Event};
use serde_json::json;
use std::{
    fs::OpenOptions,
    io::Write,
    sync::{
        Arc,
        atomic::{AtomicBool, Ordering},
    },
};
use tao::{
    dpi::LogicalSize,
    event::{Event as TaoEvent, WindowEvent},
    event_loop::{ControlFlow, EventLoopBuilder},
    window::{WindowBuilder,Icon},

};
#[cfg(windows)]
use tao::platform::windows::{IconExtWindows,WindowBuilderExtWindows};
fn log(message: &str) {
    if let Ok(root) = config::home() {
        static LOCK: std::sync::Mutex<()> = std::sync::Mutex::new(());
        let Ok(_lock) = LOCK.lock() else { return };
        let path = root.join("launcher.log");
        if path.metadata().is_ok_and(|m| m.len() > 2_000_000) {
            let _ = std::fs::rename(&path, root.join("launcher.previous.log"));
        }
        if let Ok(mut f) = OpenOptions::new()
            .create(true)
            .append(true)
            .open(root.join("launcher.log"))
        {
            let mut message = message.to_string();
            for var in ["USERPROFILE", "APPDATA", "LOCALAPPDATA", "HOME"] {
                if let Ok(path) = std::env::var(var) {
                    if !path.is_empty() {
                        message = message.replace(&path, &format!("%{var}%"));
                    }
                }
            }
            if [
                "bearer ",
                "token=",
                "password=",
                "cookie:",
                "authorization:",
            ]
            .iter()
            .any(|k| message.to_lowercase().contains(k))
            {
                message = "Конфиденциальные данные скрыты".into();
            }
            let time = std::time::SystemTime::now()
                .duration_since(std::time::UNIX_EPOCH)
                .unwrap_or_default();
            let _ = writeln!(
                f,
                "{}.{:03} {}",
                time.as_secs(),
                time.subsec_millis(),
                message.replace(['\n', '\r'], " ")
            );
        }
    }
}
fn main() {
    if let Err(err) = run() {
        log(&format!("{err:#}"));
        eprintln!("{err:#}");
        std::process::exit(1)
    }
}
fn run() -> Result<()> {
    log(&format!("ExampleLaucnher · {} {} · 1.1.0",std::env::consts::OS,std::env::consts::ARCH));
    services::version::initialize()?;
    let smoke = std::env::args_os().any(|a| a == "--smoke-test");
    let lock = OpenOptions::new()
        .read(true)
        .create(true)
        .append(true)
        .open(config::home()?.join("instance.lock"))?;
    lock.try_lock()?;
    let el = EventLoopBuilder::<Event>::with_user_event().build();
    #[cfg(windows)]
    let icon=Icon::from_resource(1,Some(tao::dpi::PhysicalSize::new(32,32))).ok();
    let builder = WindowBuilder::new();
    #[cfg(windows)]
    let builder = builder.with_taskbar_icon(icon.clone()).with_window_icon(icon);
    let window = builder
        .with_visible(!smoke || cfg!(target_os="macos"))
        .with_title("ExampleLaucnher")
        .with_inner_size(LogicalSize::new(1120., 700.))
        .with_min_inner_size(LogicalSize::new(940., 620.))
        .with_decorations(false)
        .build(&el)?;
    let proxy = el.create_proxy();
    services::version::monitor(services::Worker(proxy.clone()));
    services::avatar::monitor(services::Worker(proxy.clone()));
    let mut context = wry::WebContext::new(Some(config::home()?.join("WebView")));
    let view = ui::create(&window, proxy.clone(), &mut context)?;
    let stop = Arc::new(AtomicBool::new(false));
    let mut busy = false;
    el.run(move |e, _, flow| {
        let _keep_lock=&lock;
        *flow = ControlFlow::Wait;
        let send = |data: serde_json::Value| {
            if let Err(e) = view.evaluate_script(&format!("window.receive({data})")) {
                log(&e.to_string())
            }
        };
        match e {
            TaoEvent::WindowEvent {
                event: WindowEvent::CloseRequested,
                ..
            } => *flow = ControlFlow::Exit,
            TaoEvent::UserEvent(Event::Output(data)) => send(data),
            TaoEvent::UserEvent(Event::Done) => {
                #[cfg(target_os="macos")]
                {
                    log("WebKit request finished");
                    let _=view.evaluate_script("setTimeout(()=>{if(document.querySelector('.signin button[type=submit],.h-play,.update-warning button'))window.ipc.postMessage('ui-visible')},500)");
                }
                busy = false;
                send(json!({"busy":false}));
                if smoke {let _=view.evaluate_script("setTimeout(()=>{if(document.querySelector('.update-warning button') || document.querySelector('.l-logo img')?.naturalWidth && document.querySelector('.signin button[type=submit], .h-play')?.textContent && getComputedStyle(document.documentElement).getPropertyValue('--acc').trim()==='#ff6b00') window.ipc.postMessage(JSON.stringify({op:'close'}))},800)");}
            }
            #[cfg(target_os="macos")]
            TaoEvent::UserEvent(Event::Input(raw)) if raw=="ui-visible"=>log("WebKit interface ready"),
            TaoEvent::UserEvent(Event::Input(raw)) => match serde_json::from_str::<Action>(&raw) {
                Ok(Action::Close) if smoke=>{log("WebView2 IPC OK"); *flow=ControlFlow::Exit},
                Ok(Action::Close) => *flow = ControlFlow::Exit,
                Ok(Action::Min) => window.set_minimized(true),
                Ok(Action::Max) => window.set_maximized(!window.is_maximized()),
                Ok(Action::Drag) => {
                    let _ = window.drag_window();
                }
                Ok(Action::Site) => {
                    let _=services::open_site();
                }
                Ok(_) if services::version::blocked()=>send(json!({"outdated":true})),
                Ok(Action::Cancel) => stop.store(true, Ordering::Relaxed),
                Ok(action) if !busy => {
                    busy = true;
                    stop.store(false, Ordering::Relaxed);
                    let flag = stop.clone();
                    let w = services::Worker(proxy.clone());
                    send(json!({"busy":true}));
                    std::thread::spawn(move || {
                        let op = match &action {
                            Action::Run(_) => "run",
                            Action::Verify => "verify", Action::Init => "init",
                            Action::Login{..} => "login", Action::News => "news",
                            _ => "other",
                        };
                        log(&format!("{op} start"));
                        if let Err(e) = w.execute(action, &flag) {
                            if flag.load(Ordering::Relaxed) {
                                w.status("Операция отменена");
                            } else {
                            let msg = format!("{e:#}");
                            log(&format!("{op} error: {msg}"));
                            w.send(json!({"error":msg,"operation":op}));
                            }
                        }
                        let _ = w.0.send_event(Event::Done);
                    });
                }
                Err(_) => send(json!({"error":"Неверная команда интерфейса"})),
                _ => {}
            },
            _ => {}
        }
    })
}
