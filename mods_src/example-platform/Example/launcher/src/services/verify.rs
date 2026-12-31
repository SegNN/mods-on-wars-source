use super::Worker;
use anyhow::{Context, Result, ensure};
use serde::Deserialize;
use serde_json::json;
use sha2::{Digest, Sha256};
use std::{
    collections::BTreeMap,
    fs::{self, File},
    io::Read,
    path::{Component, Path},
    sync::atomic::{AtomicBool, Ordering},
    time::Instant,
};
#[derive(Deserialize)]
struct Entry {
    size: u64,
    sha256: String,
}
#[derive(Deserialize)]
struct Manifest {
    files: BTreeMap<String, Entry>,
}
pub fn verify(
    root: &Path,
    stop: &AtomicBool,
    mut progress: impl FnMut(usize, usize, &str),
) -> Result<()> {
    let root = root.canonicalize().context("Папка сборки не найдена")?;
    let manifest: Manifest = serde_json::from_slice(
        &fs::read(root.join("manifest.json")).context("Добавьте manifest.json в корень сборки")?,
    )?;
    let count = manifest.files.len();
    ensure!(count > 0, "Пустой манифест");
    let mut buf = vec![0; 262144];
    let mut last = Instant::now();
    for (i, (name, entry)) in manifest.files.iter().enumerate() {
        let rel = Path::new(name);
        ensure!(
            !name.contains(':') && rel.components().all(|c| matches!(c, Component::Normal(_))),
            "Недопустимый путь — {name}"
        );
        let path = root
            .join(rel)
            .canonicalize()
            .with_context(|| format!("Отсутствует {name}"))?;
        ensure!(path.starts_with(&root), "Файл вне папки сборки");
        let mut file = File::open(&path)?;
        ensure!(
            file.metadata()?.len() == entry.size,
            "Изменён размер — {name}"
        );
        let mut hash = Sha256::new();
        loop {
            ensure!(!stop.load(Ordering::Relaxed), "Проверка отменена");
            let n = file.read(&mut buf)?;
            if n == 0 {
                break;
            }
            hash.update(&buf[..n])
        }
        ensure!(
            format!("{:x}", hash.finalize()).eq_ignore_ascii_case(&entry.sha256),
            "Не совпадает SHA-256 — {name}"
        );
        if last.elapsed().as_millis() > 100 || i + 1 == count {
            progress(i + 1, count, name);
            last = Instant::now()
        }
    }
    Ok(())
}
pub fn run(root: &Path, w: &Worker, stop: &AtomicBool) -> Result<()> {
    verify(root, stop, |done, total, name| {
        w.send(json!({"checked":done,"count":total,"file":name}))
    })?;
    w.status("Проверка завершена. Все файлы совпадают с манифестом");
    Ok(())
}
#[test]
fn verify_changes() -> Result<()> {
    let path = std::env::temp_dir().join(format!("fpl-check-{}", std::process::id()));
    fs::create_dir(&path)?;
    fs::write(path.join("manifest.json"),br#"{"files":{"demo":{"size":3,"sha256":"ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"}}}"#)?;
    let check = || verify(&path, &AtomicBool::new(false), |_, _, _| {});
    assert!(check().is_err());
    fs::write(path.join("demo"), b"abc")?;
    check()?;
    fs::write(path.join("demo"), b"def")?;
    assert!(check().is_err());
    fs::remove_dir_all(path)?;
    Ok(())
}
