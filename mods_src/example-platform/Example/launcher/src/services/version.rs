use super::{Worker, api, catalog, direct};
use anyhow::{Result, ensure};
use serde::Deserialize;
use serde_json::json;
use sha2::{Digest, Sha256};
use std::sync::{
    OnceLock,
    atomic::{AtomicBool, Ordering},
};

static BLOCKED: AtomicBool = AtomicBool::new(false);
static PACKAGE: OnceLock<String> = OnceLock::new();
#[derive(Deserialize)]
struct Version {
    sha256: String,
}

pub fn initialize() -> Result<()> {
    let path = std::env::var_os("EXAMPLE_PACKAGE")
        .map(std::path::PathBuf::from)
        .unwrap_or(std::env::current_exe()?);
    let hash = hex::encode(Sha256::digest(std::fs::read(path)?));
    crate::log(&format!("launcher build {hash}"));
    let _ = PACKAGE.set(hash);
    Ok(())
}
pub fn id() -> &'static str {
    PACKAGE.get().map(String::as_str).unwrap_or("")
}
pub fn blocked() -> bool {
    BLOCKED.load(Ordering::Acquire)
}
pub fn reject(w: &Worker) -> anyhow::Error {
    BLOCKED.store(true, Ordering::Release);
    if let Ok(root) = crate::config::home() {
        let _ = std::fs::write(root.join("obsolete.txt"), id());
    }
    crate::log("launcher update required");
    w.send(json!({"outdated":true}));
    anyhow::anyhow!("Лаунчер устарел")
}
pub fn check(w: &Worker) -> Result<()> {
    ensure!(!blocked(), "Лаунчер устарел");
    let url = format!("{}/api/launcher-version?platform={}&arch={}", catalog::BASE.trim(), std::env::consts::OS, std::env::consts::ARCH);
    match direct::request(|| api(8).get(&url).call()?.body_mut().read_json::<Version>()) {
        Ok(info) if info.sha256 != id() => return Err(reject(w)),
        Ok(_) => {
            if let Ok(root) = crate::config::home() {
                let _ = std::fs::remove_file(root.join("obsolete.txt"));
            }
        }
        Err(e) => {
            if std::fs::read_to_string(crate::config::home()?.join("obsolete.txt"))
                .is_ok_and(|hash| hash == id())
            {
                return Err(reject(w));
            }
            crate::log(&format!(
                "version service unavailable: {e}; checking session entitlement"
            ));
        }
    }
    Ok(())
}
pub fn monitor(w: Worker) {
    std::thread::spawn(move || {
        while !blocked() {
            std::thread::sleep(std::time::Duration::from_secs(60));
            if let Err(e) = check(&w) {
                crate::log(&e.to_string());
            }
        }
    });
}
