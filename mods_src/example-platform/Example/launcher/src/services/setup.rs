use anyhow::{Result, ensure};
use sha2::{Digest, Sha256};
use std::{fs, path::PathBuf, sync::Mutex};
static LOCK: Mutex<()> = Mutex::new(());
const SHA: &str = include_str!("../../setup.sha256");

#[cfg(any(target_os="macos",target_os="linux"))]
pub fn ensure_setup()->Result<PathBuf>{
    let path=std::env::current_exe()?.with_file_name("GameSetup");
    ensure!(path.is_file(),"В приложении отсутствует GameSetup");
    Ok(path)
}
#[cfg(windows)]
pub fn ensure_setup() -> Result<PathBuf> {
    let _guard = LOCK.lock().unwrap();
    let expected = SHA.trim();
    let dir = crate::config::home()?.join("tools").join(expected);
    let path = dir.join("GameSetup.exe");
    if fs::read(&path).is_ok_and(|b| hex::encode(Sha256::digest(&b)) == expected) {
        return Ok(path);
    }
    fs::create_dir_all(&dir)?;
    let url = format!("{}/components/{expected}.exe", super::catalog::BASE.trim());
    let bytes = if super::auth::offline() {
        super::backup::small(expected)?
    } else {
        super::direct::request(|| {
            super::api(90)
                .get(&url)
                .call()?
                .body_mut()
                .with_config()
                .limit(32 * 1024 * 1024)
                .read_to_vec()
        })
        .or_else(|e| {
            crate::log(&format!("setup failed: {e}; GitHub"));
            super::backup::small(expected)
        })?
    };
    ensure!(
        hex::encode(Sha256::digest(&bytes)) == expected,
        "Ошибка проверки компонента GameSetup"
    );
    let tmp = dir.join("setup.part");
    fs::write(&tmp, bytes)?;
    fs::rename(tmp, &path)?;
    Ok(path)
}
