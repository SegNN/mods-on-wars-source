mod auth;
pub mod avatar;
mod backup;
mod catalog;
mod delivery;
mod delta;
#[cfg(windows)]
mod direct;
#[cfg(any(target_os="macos",target_os="linux"))]
mod direct {
    pub static ENABLED: std::sync::atomic::AtomicBool=std::sync::atomic::AtomicBool::new(false);
    pub fn request<T>(f:impl FnOnce()->Result<T,ureq::Error>)->Result<T,ureq::Error>{ f() }
    pub fn prefer_direct()->bool{false}
    pub fn fallback(){}
}
#[cfg(windows)]
const OPEN:&str="explorer.exe";
#[cfg(target_os="macos")]
const OPEN:&str="/usr/bin/open";
#[cfg(target_os="linux")]
const OPEN:&str="xdg-open";
mod runner;
mod setup;
mod verify;
pub mod version;
pub fn open_site() -> std::io::Result<std::process::Child> {
    std::process::Command::new(OPEN)
        .arg(format!("{}/", catalog::BASE.trim()))
        .spawn()
}
use crate::{
    config,
    models::{Action, Event},
};
use anyhow::{Context, Result, bail};
use serde_json::{Value, json};
use std::{sync::atomic::AtomicBool, time::Duration};
use tao::event_loop::EventLoopProxy;
use ureq::tls::{RootCerts, TlsConfig, TlsProvider};

static NAME: std::sync::Mutex<String> = std::sync::Mutex::new(String::new());
static DEVICE: std::sync::Mutex<Option<String>> = std::sync::Mutex::new(None);
fn session() -> Result<String> {
    DEVICE
        .lock()
        .unwrap()
        .clone()
        .ok_or_else(|| anyhow::anyhow!("Войдите в Example"))
}
pub struct Worker(pub EventLoopProxy<Event>);
impl Worker {
    pub fn send(&self, data: Value) {
        let _ = self.0.send_event(Event::Output(data));
    }
    pub fn status(&self, text: impl AsRef<str>) {
        self.send(json!({"status":text.as_ref()}))
    }
    fn catalog(&self) -> Result<()> {
        let mut s = config::load()?;
        let mut current = false;
        match catalog::fetch() {
            Ok(r) => {
                r.apply(&mut s);
                current = r.installed(&config::home()?.join("client"));
                self.send(json!({"accent":r.accent}));
            }
            Err(e) => {
                crate::log(&format!("catalog: {e:#}"));
                self.status("Нет связи с каталогом");
            }
        }
        let mut value = s.player_view();
        value["offline"] = json!(auth::offline());
        self.send(json!({"config":value,"ready":current&&config::program(&s)?.is_file(),"heap":config::heap(&s)}));
        Ok(())
    }
    pub fn execute(&self, action: Action, stop: &AtomicBool) -> Result<()> {
        if version::blocked() {
            return Err(version::reject(self));
        }
        if matches!(
            action,
            Action::Init | Action::Login { .. } | Action::Verify | Action::Run(_)
        ) {
            direct::ENABLED.store(true, std::sync::atomic::Ordering::Relaxed);
            #[cfg(target_os="macos")]
            if matches!(action,Action::Init) {
                let s=config::load()?;
                self.send(json!({"config":s.player_view(),"heap":config::heap(&s)}));
            }
            version::check(self)?;
        }
        match action {
            Action::Account | Action::Register | Action::Recover => {
                let route = match action {
                    Action::Register => "/register",
                    Action::Recover => "/login?recover=1",
                    _ => "/account",
                };
                std::process::Command::new(OPEN)
                    .arg(format!("{}{route}", catalog::BASE.trim()))
                    .spawn()?;
            }
            Action::GameFolder => {
                let root = config::home()?.join("game");
                std::fs::create_dir_all(&root)?;
                std::process::Command::new(OPEN)
                    .arg(root)
                    .spawn()?;
            }
            Action::Folder => {
                std::process::Command::new(OPEN)
                    .arg(config::home()?)
                    .spawn()?;
            }
            Action::Logout => auth::logout(self)?,
            Action::Login {
                name,
                password,
                remember,
            } => {
                auth::login(self, name, password, remember)?;
                self.catalog()?;
            }
            Action::Init => {
                let s = config::load()?;
                direct::ENABLED.store(true, std::sync::atomic::Ordering::Relaxed);
                self.send(json!({"config":s.player_view(),"heap":config::heap(&s)}));
                if let Err(e) = auth::restore(self) {
                    crate::log(&format!("restore: {e}"));
                    self.send(json!({"error":e.to_string(),"operation":"login"}));
                } else if session().is_ok() {
                    self.catalog()?
                }
            }
            Action::Verify | Action::Run(_) => {
                let verify_only = matches!(action, Action::Verify);
                let mut s = config::load()?;
                if let Action::Run(prefs) = action {
                    s.apply_preferences(&prefs);
                }
                auth::validate(self)?;
                s.username = NAME.lock().unwrap().clone();
                self.send(json!({"phase":"Получение каталога"}));
                let release = catalog::fetch().context("Не удалось получить версию сборки")?;
                release.apply(&mut s);
                let root = config::home()?;
                let client = root.join("client");
                anyhow::ensure!(
                    s.program == "files.json" && !release.url.is_empty(),
                    "Сборка не опубликована"
                );
                let installed = release.installed(&client);
                if !installed || verify::verify(&client, stop, |_, _, _| {}).is_err() {
                    anyhow::ensure!(
                        !stop.load(std::sync::atomic::Ordering::Relaxed),
                        "Проверка отменена"
                    );
                    delivery::install(self, s.clone(), stop, &release)?;
                }
                self.send(json!({"phase":"Проверка целостности сборки"}));
                release.check_manifest(&client)?;
                verify::run(&client, self, stop)?;
                delta::sync(self, stop, verify_only)?;
                config::save(&s)?;
                self.send(json!({"config":s.player_view(),"ready":true}));
                if verify_only {
                    self.send(json!({"verified":true,"status":"Проверка завершена. Файлы сборки в порядке."}));
                } else {
                    version::check(self)?;
                    self.send(json!({"phase":"Подготовка запуска"}));
                    runner::start(self, s, stop)?
                }
            }
            Action::Save(prefs) => {
                let mut s = config::load()?;
                s.apply_preferences(&prefs);
                config::save(&s)?;
                self.send(json!({"status":"Настройки сохранены","ready":config::program(&s)?.is_file(),"heap":config::heap(&s)}))
            }
            Action::News => {
                let response: Value = api(12)
                    .get(format!("{}/api/news", catalog::BASE.trim()))
                    .call()?
                    .body_mut()
                    .with_config()
                    .limit(2_000_000)
                    .read_json()?;
                let items = parse_news(&response)?;
                self.send(json!({"news":items.iter().take(300).collect::<Vec<_>>()}));
            }
            _ => bail!("Неизвестная операция"),
        }
        Ok(())
    }
}
fn agent(seconds: u64) -> ureq::Agent {
    make_agent(seconds, true)
}
fn api(seconds: u64) -> ureq::Agent {
    make_agent(seconds, catalog::BASE.trim() != "http://127.0.0.1:4870")
}
fn make_agent(seconds: u64, https: bool) -> ureq::Agent {
    let config = ureq::Agent::config_builder()
        .proxy(None)
        .https_only(https)
        .max_redirects(0)
        .timeout_global(Some(Duration::from_secs(seconds)))
        .timeout_connect(Some(Duration::from_secs(seconds.min(30))))
        .timeout_per_read(Some(Duration::from_secs(seconds.min(90))))
        .tls_config(
            TlsConfig::builder()
                .provider(TlsProvider::NativeTls)
                .root_certs(RootCerts::PlatformVerifier)
                .build(),
        )
        .build();
    #[cfg(any(target_os="macos",target_os="linux"))]
    { config.new_agent() }
    #[cfg(windows)] {
    use ureq::unversioned::transport::{Connector, NativeTlsConnector, TcpConnector};
    let connector =
        ().chain(direct::Direct)
            .chain(TcpConnector::default())
            .chain(NativeTlsConnector::default());
    ureq::Agent::with_parts(config, connector, direct::Resolver)
    }
}

fn parse_news(response: &Value) -> Result<&Vec<Value>> {
    if response["success"] != true {
        bail!("Сервер не подтвердил загрузку новостей")
    }
    response["news"]
        .as_array()
        .ok_or_else(|| anyhow::anyhow!("Неверный формат новостей"))
}
#[test]
fn news_format() {
    assert!(parse_news(&json!({"success":true,"news":[{"title":"Новости"}]})).is_ok());
    assert!(parse_news(&json!({"success":false,"news":[]})).is_err());
}
