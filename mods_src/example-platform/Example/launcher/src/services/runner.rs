use super::Worker;
use crate::config::{self, Settings};
use anyhow::{Context, Result, ensure};
use serde_json::json;
use std::{
    fs::OpenOptions,

    process::Command,
    sync::atomic::{AtomicBool, Ordering},
    thread,
    time::Duration,
};
#[cfg(windows)]
use std::os::windows::process::CommandExt;
fn command(path: impl AsRef<std::ffi::OsStr>)->Command{
    let mut cmd=Command::new(path);
    #[cfg(windows)]
    cmd.creation_flags(0x08000000);
    cmd
}
fn expand(arg: &str, s: &Settings) -> String {
    arg.replace("{username}", &s.username)
        .replace("{language}", &s.language)
        .replace("{server}", &s.server)
        .replace("{port}", &s.port.to_string())
        .replace("{version}", &s.version)
}
pub fn start(w: &Worker, s: Settings, stop: &AtomicBool) -> Result<()> {
    launch(
        &config::home()?,
        s,
        stop,
        |m| w.send(m),
        || super::version::check(w),
    )
}
fn launch(
    root: &std::path::Path,
    s: Settings,
    stop: &AtomicBool,
    emit: impl Fn(serde_json::Value),
    ensure_current: impl Fn() -> Result<()>,
) -> Result<()> {
    let path = root.join("client").join(&s.program);
    ensure!(
        path.is_file(),
        "Файл не найден — {}. Укажите клиент в настройках загрузки.",
        path.display()
    );
    let path = std::path::absolute(path)?;
    if s.program == "files.json" {
        emit(json!({"phase":"Загрузка компонентов","status":"Проверяем компоненты запуска…"}));
        let helper = super::setup::ensure_setup().context(
            "Не удалось загрузить компонент запуска. Проверьте подключение и повторите попытку",
        )?;
        let log = OpenOptions::new()
            .create(true)
            .append(true)
            .open(root.join("client.log"))?;
        let offset = log.metadata()?.len();
        emit(
            json!({"phase":"Установка Java и Forge","status":"Подготовка Java 17, Forge и модов. Первый запуск может занять несколько минут."}),
        );
        let mut setup = command(helper)
            .current_dir(root)
            .arg(root)
            .arg(&s.username)
            .arg(config::heap(&s).to_string())
            .stdout(log.try_clone()?)
            .stderr(log.try_clone()?)
            .spawn()
            .context("Не удалось запустить GameSetup")?;
        loop {
            if let Some(result) = setup.try_wait()? {
                if !result.success() {
                    let detail = diagnostic(&root.join("client.log"), offset);
                    anyhow::bail!("Ошибка подготовки Forge ({result}). {detail}");
                }
                break;
            }
            if super::version::blocked() || stop.load(Ordering::Relaxed) {
                setup.kill()?;
                setup.wait()?;
                anyhow::bail!("Подготовка отменена")
            }
            thread::sleep(Duration::from_millis(300));
        }
        let java: String = serde_json::from_slice(&std::fs::read(root.join("java.json"))?)?;
        let exe = std::path::PathBuf::from(java).canonicalize()?;
        ensure!(
            exe.starts_with(root.join("runtime").canonicalize()?) && exe.ends_with(if cfg!(windows) {"java.exe"} else {"java"}),
            "Неверный путь к Java"
        );
        let mut cmd = command(exe);
        cmd.current_dir(root.join("game")).arg("@../launch.args");
        if s.fullscreen {
            cmd.arg("--fullscreen");
        }
        if s.connect && !s.server.is_empty() {
            cmd.arg("--server")
                .arg(&s.server)
                .arg("--port")
                .arg(s.port.to_string());
        }
        emit(
            json!({"phase":"Запуск Minecraft","status":"Запускаем Minecraft 1.20.1 • Forge 47.4.28"}),
        );
        ensure_current()?;
        ensure!(
            !super::version::blocked() && !stop.load(Ordering::Relaxed),
            "Запуск отменён"
        );
        return supervise(cmd, log, stop, emit);
    }
    let dir = path.parent().context("Нет рабочего каталога")?;
    let ext = path
        .extension()
        .and_then(|v| v.to_str())
        .unwrap_or_default()
        .to_ascii_lowercase();
    ensure!(
        matches!(ext.as_str(), "exe" | "jar"),
        "Укажите EXE или исполняемый JAR"
    );
    let heap = config::heap(&s);
    let mut cmd = if ext == "jar" {
        let bundled = root.join("client").join(&s.java);
        let mut java = if bundled.is_file() {
            command(bundled)
        } else {
            Command::new(&s.java)
        };
        java.arg(format!("-Xmx{heap}M"))
            .args(s.jvm.iter().map(|arg| expand(arg, &s)));
        if s.main_class.trim().is_empty() {
            java.arg("-jar").arg(&path);
        } else {
            let cp = std::env::join_paths(
                std::iter::once(path.as_path()).chain(s.classpath.iter().map(std::path::Path::new)),
            )?;
            java.arg("-cp").arg(cp).arg(&s.main_class);
        }
        java
    } else {
        Command::new(&path)
    };
    cmd.current_dir(dir)
        .args(s.args.iter().map(|arg| expand(arg, &s)));
    cmd.env("GAME_LANGUAGE", &s.language)
        .env("GAME_USERNAME", &s.username)
        .env("GAME_RAM_MB", heap.to_string());
    if s.fullscreen {
        cmd.arg("--fullscreen");
    }
    if s.connect && !s.server.trim().is_empty() {
        cmd.arg("--server")
            .arg(&s.server)
            .arg("--port")
            .arg(s.port.to_string());
    }
    let log = OpenOptions::new()
        .create(true)
        .append(true)
        .open(root.join("client.log"))?;
    supervise(cmd, log, stop, emit)
}
fn supervise(
    mut cmd: Command,
    log: std::fs::File,
    stop: &AtomicBool,
    emit: impl Fn(serde_json::Value),
) -> Result<()> {
    let offset = log.metadata()?.len();
    let started = std::time::Instant::now();
    #[cfg(windows)]
    cmd.creation_flags(0x08000000);
    let mut child = cmd
        .stdout(log.try_clone()?)
        .stderr(log)
        .spawn()
        .context("Не удалось запустить клиент. Проверьте путь к Java или EXE")?;
    emit(json!({"running":true}));
    loop {
        if let Some(result) = child.try_wait()? {
            if !result.success() || (started.elapsed().as_secs() < 8 && !cfg!(test)) {
                let detail = diagnostic(&config::home()?.join("client.log"), offset);
                anyhow::bail!(
                    "Игра завершилась через {} с ({result}). {detail}",
                    started.elapsed().as_secs()
                );
            }
            emit(json!({"status":"Игра закрыта"}));
            break;
        }
        if stop.load(Ordering::Relaxed) {
            child.kill()?;
            child.wait()?;
            emit(json!({"status":"Игра остановлена"}));
            break;
        }
        thread::sleep(Duration::from_millis(250))
    }
    Ok(())
}
// Include only an exception from this attempt, never the whole game log.
fn diagnostic(path: &std::path::Path, offset: u64) -> String {
    use std::io::{Read, Seek, SeekFrom};
    let read = || -> std::io::Result<String> {
        let mut f = std::fs::File::open(path)?;
        let start = offset.max(f.metadata()?.len().saturating_sub(65536));
        f.seek(SeekFrom::Start(start))?;
        let mut data = Vec::new();
        f.take(65536).read_to_end(&mut data)?;
        Ok(String::from_utf8_lossy(&data).into_owned())
    };
    let text = read().unwrap_or_default();
    for line in text.lines().rev() {
        let lower = line.to_ascii_lowercase();
        if [
            "token",
            "password",
            "secret",
            "session",
            "authorization",
            "cookie",
            "bearer",
            "username",
            "@",
            "--",
            "http://",
            "https://",
        ]
        .iter()
        .any(|k| lower.contains(k))
        {
            continue;
        }
        if [
            "error:",
            "exception:",
            "caused by:",
            "could not reserve",
            "outofmemoryerror",
            "fatal error",
        ]
        .iter()
        .any(|k| lower.contains(k))
        {
            return line.trim().chars().take(360).collect();
        }
    }
    "Подробности в журнале client.log.".into()
}
#[test]
fn arguments() {
    let s = Settings::default();
    assert_eq!(
        expand("{username} {version} {language} {port}", &s),
        "Player 1.20.1 ru_ru 25565"
    );
}
#[test]
#[ignore = "requires PROBE_JAVA and PROBE_DIR pointing at the local Java fixture"]
fn java_client() -> Result<()> {
    let root = std::path::PathBuf::from(std::env::var("PROBE_DIR")?);
    let mut settings = Settings {
        java: std::env::var("PROBE_JAVA")?,
        program: root.join("client.jar").to_string_lossy().to_string(),
        server: "localhost".into(),
        args: vec!["{username}".into()],
        fullscreen: true,
        auto: false,
        ram: 2048,
        ..Default::default()
    };
    for mode in ["", "Probe"] {
        settings.main_class = mode.into();
        launch(
            &root,
            settings.clone(),
            &AtomicBool::new(false),
            |_| {},
            || Ok(()),
        )?;
    }
    let log = std::fs::read_to_string(root.join("client.log"))?;
    assert!(
        log.matches("OK Player ru_ru Player --fullscreen --server localhost --port 25565")
            .count()
            >= 2
    );
    Ok(())
}
