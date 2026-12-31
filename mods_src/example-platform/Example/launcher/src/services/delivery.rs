use super::Worker;
use crate::config::{Settings, home};
use anyhow::{Context, Result, ensure};
use serde_json::json;
use sha2::{Digest, Sha256};
use std::{
    fs::{self, File},
    io::{Read, Write},
    path::Path,
    sync::atomic::{AtomicBool, Ordering},
};
fn check(stop: &AtomicBool) -> Result<()> {
    ensure!(!super::version::blocked(), "Лаунчер устарел");
    ensure!(!stop.load(Ordering::Relaxed), "Загрузка отменена");
    Ok(())
}
fn unpack(file: File, dir: &Path, stop: &AtomicBool, notify: impl Fn(String)) -> Result<()> {
    let mut zip = zip::ZipArchive::new(file)?;
    ensure!(
        !zip.is_empty() && zip.len() <= 100000,
        "Недопустимое число файлов"
    );
    let mut left = 16u64 << 30;
    let mut buf = vec![0; 131072];
    for i in 0..zip.len() {
        check(stop)?;
        let mut item = zip.by_index(i)?;
        let relative = item.enclosed_name().context("Недопустимый путь ZIP")?;
        ensure!(
            !item.is_symlink()
                && !item.name().contains(':')
                && relative
                    .components()
                    .all(|c| matches!(c, std::path::Component::Normal(_))),
            "Недопустимая запись ZIP"
        );
        let path = dir.join(&relative);
        if item.is_dir() {
            fs::create_dir_all(path)?;
            continue;
        }
        if i % 50 == 0 {
            notify(format!("Распаковка · {}", relative.display()))
        }
        fs::create_dir_all(path.parent().context("Пустой путь")?)?;
        let mut out = File::create_new(path)?;
        loop {
            check(stop)?;
            let n = item.read(&mut buf)?;
            if n == 0 {
                break;
            }
            left = left
                .checked_sub(n as u64)
                .context("Распакованный размер больше 16 ГиБ")?;
            out.write_all(&buf[..n])?
        }
    }
    Ok(())
}
pub fn install(
    w: &Worker,
    s: Settings,
    stop: &AtomicBool,
    release: &super::catalog::Release,
) -> Result<()> {
    ensure!(
        s.url.starts_with("https://")
            && s.hash.len() == 64
            && s.hash.bytes().all(|b| b.is_ascii_hexdigit()),
        "Нужны HTTPS-ссылка на ZIP и 64 символа SHA-256"
    );
    w.send(json!({"phase":"Загрузка списка файлов"}));
    let root = home()?;
    let tmp = root.join("package.part");
    let stage = root.join("unpacking");
    let current = root.join("client");
    let old = root.join("previous");
    ensure!(
        !old.exists() || current.exists(),
        "Восстановите папку previous как client"
    );
    if stage.exists() {
        fs::remove_dir_all(&stage)?
    }
    fs::create_dir(&stage)?;
    let result = (|| -> Result<()> {
        ensure!(
            s.url == format!("{}/api/build", super::catalog::BASE.trim()),
            "Адрес сборки не подтверждён"
        );
        let token = super::session()?;
        let data = if super::auth::offline() {
            w.status("Загрузка списка файлов через GitHub");
            super::backup::small(&s.hash)?
        } else {
            match super::direct::request(|| {
                super::api(60)
                    .get(&s.url)
                    .header("X-Example-Launcher", super::version::id())
                    .header("Authorization", format!("Bearer {token}"))
                    .call()?
                    .body_mut()
                    .with_config()
                    .limit(32 * 1024 * 1024)
                    .read_to_vec()
            }) {
                Ok(data) => data,
                Err(ureq::Error::StatusCode(426)) => return Err(super::version::reject(w)),
                Err(ureq::Error::StatusCode(401 | 403)) => {
                    super::auth::expired(w)?;
                    unreachable!()
                }
                Err(e) => {
                    crate::log(&format!("manifest failed: {e}; GitHub"));
                    w.status("Загрузка списка файлов через GitHub");
                    super::backup::small(&s.hash)?
                }
            }
        };
        check(stop)?;
        ensure!(
            hex::encode(Sha256::digest(&data)) == s.hash,
            "SHA-256 не совпадает. Установка прервана"
        );
        fs::write(&tmp, data)?;
        w.send(json!({"phase":"Чтение списка файлов"}));
        unpack(File::open(&tmp)?, &stage, stop, |text| w.status(text))?;
        check(stop)?;
        if !release.url.is_empty() {
            release.check_manifest(&stage)?;
        }
        if stage.join("manifest.json").is_file() {
            w.send(json!({"phase":"Проверка файлов"}));
            super::verify::run(&stage, w, stop)?;
        }
        ensure!(
            !Path::new(&s.program).is_absolute()
                && Path::new(&s.program)
                    .components()
                    .all(|c| matches!(c, std::path::Component::Normal(_)))
                && stage.join(&s.program).is_file(),
            "Укажите относительный путь к клиенту внутри ZIP. Текущая установка сохранена."
        );
        check(stop)?;
        if old.exists() {
            fs::remove_dir_all(&old)?
        }
        if current.exists() {
            fs::rename(&current, &old)?
        }
        if let Err(e) = fs::rename(&stage, &current) {
            if old.exists() {
                fs::rename(old, current)?
            }
            return Err(e.into());
        }
        w.status("Сборка проверена и установлена");
        Ok(())
    })();
    let _ = fs::remove_file(tmp);
    if result.is_err() {
        let _ = fs::remove_dir_all(stage);
    }
    result
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn archive_and_cancel() -> Result<()> {
        let root = std::env::temp_dir().join(format!("fpl-test-{}", std::process::id()));
        fs::create_dir(&root)?;
        let archive = root.join("package.zip");
        let write = |name: &str| -> Result<File> {
            let mut zip = zip::ZipWriter::new(File::create(&archive)?);
            zip.start_file(name, zip::write::SimpleFileOptions::default())?;
            zip.write_all(b"sample")?;
            zip.finish()?;
            Ok(File::open(&archive)?)
        };
        let stop = AtomicBool::new(false);
        unpack(write("bin/sample.txt")?, &root, &stop, |_| {})?;
        assert_eq!(fs::read(root.join("bin/sample.txt"))?, b"sample");
        assert!(unpack(write("../outside.txt")?, &root, &stop, |_| {}).is_err());
        stop.store(true, Ordering::Relaxed);
        assert!(unpack(write("skip.txt")?, &root, &stop, |_| {}).is_err());
        assert!(!root.join("skip.txt").exists());
        fs::remove_dir_all(root)?;
        Ok(())
    }
}
