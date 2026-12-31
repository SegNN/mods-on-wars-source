use super::Worker;
use anyhow::{Context, Result, ensure};
use serde::Deserialize;
use serde_json::json;
use sha2::{Digest, Sha256};
use std::{
    collections::BTreeMap,
    fs::{self, File},
    io::{Read, Write},
    path::{Path, PathBuf},
    sync::atomic::{AtomicBool, Ordering},
    time::Instant,
};

#[derive(Deserialize)]
struct Entry {
    size: u64,
    sha256: String,
}
type Index = BTreeMap<String, Entry>;

fn check(stop: &AtomicBool) -> Result<()> {
    ensure!(!super::version::blocked(), "Лаунчер устарел");
    ensure!(!stop.load(Ordering::Relaxed), "Обновление отменено");
    Ok(())
}
fn target(game: &Path, name: &str) -> Result<PathBuf> {
    ensure!(
        matches!(
            name.split('/').next(),
            Some(
                "mods"
                    | "config"
                    | "emotes"
                    | "shaderpacks"
                    | "tacz"
                    | "defaultconfigs"
                    | "datapacks"
                    | "resourcepacks"
            )
        ) && name.contains('/')
            && !name.contains([':', '\\'])
            && name
                .split('/')
                .all(|c| !c.is_empty() && !c.ends_with(['.', ' '])),
        "Недопустимый путь {name}"
    );
    let dest = game.join(name);
    let mut parent = dest.parent().context("Нет каталога")?;
    while !parent.exists() {
        parent = parent.parent().context("Нет каталога")?;
    }
    ensure!(
        parent.canonicalize()?.starts_with(game)
            && (!dest.exists() || dest.canonicalize()?.starts_with(game)),
        "Файл вне игры"
    );
    Ok(dest)
}
fn matches_file(path: &Path, e: &Entry, stop: &AtomicBool) -> Result<bool> {
    if !path.is_file() || path.metadata()?.len() != e.size {
        return Ok(false);
    }
    let mut f = File::open(path)?;
    let mut h = Sha256::new();
    let mut buf = [0; 65536];
    loop {
        check(stop)?;
        let n = f.read(&mut buf)?;
        if n == 0 {
            break;
        }
        h.update(&buf[..n]);
    }
    Ok(hex::encode(h.finalize()) == e.sha256)
}
fn partial(path: &Path, e: &Entry) -> Result<(PathBuf, u64)> {
    let mut tmp = path.as_os_str().to_os_string();
    tmp.push(format!(".{}.part", &e.sha256[..16]));
    let tmp = PathBuf::from(tmp);
    let offset = if let Ok(meta) = tmp.symlink_metadata() {
        ensure!(meta.is_file(), "Недопустимый временный файл");
        if meta.len() >= e.size {
            fs::remove_file(&tmp)?;
            0
        } else {
            meta.len()
        }
    } else {
        0
    };
    Ok((tmp, offset))
}
fn receive(
    reader: &mut impl Read,
    path: &Path,
    e: &Entry,
    stop: &AtomicBool,
    mut progress: impl FnMut(u64),
) -> Result<()> {
    fs::create_dir_all(path.parent().context("Нет каталога")?)?;
    let (temp, offset) = partial(path, e)?;
    let mut out = fs::OpenOptions::new()
        .create(true)
        .append(true)
        .open(&temp)?;
    let mut remaining = e.size - offset;
    let mut buf = [0; 65536];
    while remaining > 0 {
        check(stop)?;
        let len = remaining.min(buf.len() as u64) as usize;
        let n = reader.read(&mut buf[..len])?;
        ensure!(n > 0, "Соединение прервано");
        out.write_all(&buf[..n])?;
        remaining -= n as u64;
        progress(n as u64);
    }
    drop(out);
    if !matches_file(&temp, e, stop)? {
        fs::remove_file(&temp)?;
        anyhow::bail!("Не совпадает SHA-256");
    }
    fs::rename(temp, path)?;
    Ok(())
}
pub fn sync(w: &Worker, stop: &AtomicBool, full_check: bool) -> Result<()> {
    let root = crate::config::home()?;
    fs::create_dir_all(root.join("game"))?;
    let game = root.join("game").canonicalize()?;
    let raw = fs::read(root.join("client/files.json"))?;
    let files: Index = serde_json::from_slice(&raw)?;
    let state = root.join("deployment.json");
    let previous: BTreeMap<String, serde_json::Value> = if state.exists() {
        serde_json::from_slice(&fs::read(&state)?).unwrap_or_default()
    } else {
        BTreeMap::new()
    };
    let label = if previous.is_empty() {
        "Скачивание сборки"
    } else if full_check {
        "Восстановление сборки"
    } else {
        "Обновление сборки"
    };
    let backup_dir = root.join("backup-config").join(
        std::time::SystemTime::now()
            .duration_since(std::time::UNIX_EPOCH)?
            .as_millis()
            .to_string(),
    );
    let mut pending = Vec::new();
    let mut total = 0u64;
    w.send(json!({"phase":"Проверка файлов игры","bytes":0,"total":0}));
    for (i, (name, e)) in files.iter().enumerate() {
        if i % 100 == 0 {
            w.send(json!({"checked":i+1,"count":files.len(),"file":"Проверка целостности сборки"}));
        }
        check(stop)?;
        ensure!(
            e.sha256.len() == 64 && e.sha256.bytes().all(|c| c.is_ascii_hexdigit()),
            "Неверная сумма файла"
        );
        let path = target(&game, name)?;
        if !full_check
            && path.is_file()
            && name.starts_with("config/")
            && name != "config/fpsvo/menu.json"
            && previous
                .get(name)
                .and_then(|v| v.get("sha256"))
                .and_then(|v| v.as_str())
                .is_none_or(|h| h == e.sha256)
        {
            continue;
        }
        if !matches_file(&path, e, stop).with_context(|| format!("Проверка {name}"))? {
            total = total.checked_add(e.size).context("Слишком большой объём")?;
            if full_check && path.is_file() && name.starts_with("config/") {
                let saved = backup_dir.join(name);
                fs::create_dir_all(saved.parent().context("Нет папки резервной копии")?)?;
                fs::copy(&path, saved)?;
            }
            pending.push((name, path, e));
        }
    }
    if !pending.is_empty() {
        let token = super::session()?;
        let agent = super::api(3600);
        let mut bytes = 0u64;
        let start = Instant::now();
        let mut last = start;
        w.send(json!({"phase":label,"transfer":label,"total":total,"bytes":0}));
        let mut next = 0;
        let mut failures = 0;
        let mut github = super::auth::offline();
        let mut source = None;
        let mut transferred = 0u64;
        while next < pending.len() {
            check(stop)?;
            let (name, path, entry) = &pending[next];
            let (_, offset) = partial(path, entry)?;
            let end = if github || offset > 0 || failures > 0 {
                next + 1
            } else {
                (next + 1..(next + 48).min(pending.len()))
                    .find(|&n| {
                        let (_, p, e) = &pending[n];
                        !matches!(partial(p, e), Ok((_, 0)))
                    })
                    .unwrap_or((next + 48).min(pending.len()))
            };
            let mut committed = bytes;
            let source_name = if github { "GitHub" } else { "Example" };
            crate::log(&format!(
                "download {source_name} {name} offset={offset} count={} attempt={}",
                end - next,
                failures + 1
            ));
            let result = (|| -> Result<()> {
                let mut response;
                let mut input: Box<dyn Read + '_> = if github {
                    if source.is_none() {
                        source = Some(super::backup::Source::open()?);
                    }
                    Box::new(source.as_mut().unwrap().reader(&entry.sha256, offset)?)
                } else {
                    let hashes = pending[next..end]
                        .iter()
                        .map(|(_, _, e)| e.sha256.as_str())
                        .collect::<Vec<_>>()
                        .join(",");
                    response = super::direct::request(|| {
                        let req = agent
                            .get(format!(
                                "{}/api/files/{hashes}",
                                super::catalog::BASE.trim()
                            ))
                            .header("X-Example-Launcher", super::version::id())
                            .header("Authorization", format!("Bearer {token}"));
                        if offset > 0 {
                            req.header("Range", format!("bytes={offset}-")).call()
                        } else {
                            req.call()
                        }
                    })?;
                    if offset > 0 {
                        let range = format!("bytes {}-{}/{}", offset, entry.size - 1, entry.size);
                        ensure!(
                            response.status() == 206
                                && response
                                    .headers()
                                    .get("content-range")
                                    .is_some_and(|v| v == range.as_str()),
                            "Сервер не подтвердил докачку"
                        );
                    }
                    Box::new(response.body_mut().as_reader())
                };
                bytes += offset;
                while next < end {
                    let (name, path, e) = &pending[next];
                    receive(&mut input, path, e, stop, |n| {
                        bytes += n;
                        transferred += n;
                        if last.elapsed().as_millis() > 150 || bytes == total {
                            w.send(json!({"bytes":bytes,"total":total,"speed":transferred as f64/start.elapsed().as_secs_f64(),"status":format!("{source_name} · {name}")}));
                            last = Instant::now();
                        }
                    })?;
                    next += 1;
                    failures = 0;
                    committed = bytes;
                }
                Ok(())
            })();
            if let Err(err) = result {
                check(stop)?;
                let name = pending[next].0;
                crate::log(&format!(
                    "{source_name} failed {name} after {bytes} bytes: {err:#}"
                ));
                if !github
                    && matches!(
                        err.downcast_ref::<ureq::Error>(),
                        Some(ureq::Error::StatusCode(426))
                    )
                {
                    return Err(super::version::reject(w));
                }
                if !github
                    && matches!(
                        err.downcast_ref::<ureq::Error>(),
                        Some(ureq::Error::StatusCode(401 | 403))
                    )
                {
                    super::auth::expired(w)?;
                }
                if failures >= 4
                    || err.downcast_ref::<std::io::Error>().is_some_and(|e| {
                        matches!(
                            e.kind(),
                            std::io::ErrorKind::PermissionDenied | std::io::ErrorKind::StorageFull
                        )
                    })
                {
                    return Err(err).with_context(|| format!("Загрузка {name} · {source_name}"));
                }
                bytes = committed;
                failures += 1;
                if super::direct::prefer_direct() && err.downcast_ref::<std::io::Error>().is_some()
                {
                    super::direct::fallback();
                }
                github = super::auth::offline() || !github;
                let target = if github { "GitHub" } else { "Example" };
                w.send(json!({"bytes":bytes,"total":total,"status":format!("Продолжаем через {target} · {name}")}));
                for _ in 0..(3 << (failures - 1)) {
                    check(stop)?;
                    std::thread::sleep(std::time::Duration::from_millis(100));
                }
            }
        }
    }
    for old in previous.keys() {
        if old.starts_with("mods/") && old.ends_with(".jar") && !files.contains_key(old) {
            let path = target(&game, old)?;
            if path.is_file() {
                let retired = root.join("retired");
                fs::create_dir_all(&retired)?;
                fs::rename(&path, retired.join(path.file_name().context("Имя файла")?))?;
            }
        }
    }
    let tmp = state.with_extension("next");
    fs::write(&tmp, raw)?;
    fs::rename(tmp, state)?;
    w.status("Файлы игры проверены");
    Ok(())
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    #[ignore = "requires disposable QA credentials for the deployed Example release"]
    fn live_cross_source() -> Result<()> {
        use super::super::{api, backup, catalog};
        let base = catalog::BASE.trim();
        let data = json!({"name":std::env::var("EXAMPLE_QA_NAME")?,
            "password":std::env::var("EXAMPLE_QA_PASSWORD")?,"remember":true});
        let agent = api(45);
        let package = std::fs::read("../Example.exe")?;
        let hash = hex::encode(Sha256::digest(package));
        let user: serde_json::Value = agent
            .post(format!("{base}/api/account/launcher-login"))
            .header("X-Example-Launcher", &hash)
            .header("Origin", base)
            .send_json(&data)?
            .body_mut()
            .read_json()?;
        let bearer = format!(
            "Bearer {}",
            user["token"].as_str().context("missing token")?
        );
        let result = (|| -> Result<()> {
            let ticket = catalog::verified(&serde_json::to_vec(&user["ticket"])?)?;
            let ticket: serde_json::Value = serde_json::from_str(&ticket)?;
            ensure!(ticket["name"] == user["name"] && ticket["kind"] == "example-download");
            let info: serde_json::Value = agent
                .get(format!("{base}/api/device"))
                .header("X-Example-Launcher", &hash)
                .header("Authorization", &bearer)
                .call()?
                .body_mut()
                .read_json()?;
            ensure!(info["expires"] == user["expires"]);
            backup::configure(Some(ticket["backup"].clone()));
            let pack = agent
                .get(format!("{base}/api/build"))
                .header("X-Example-Launcher", &hash)
                .header("Authorization", &bearer)
                .call()?
                .body_mut()
                .with_config()
                .limit(2_000_000)
                .read_to_vec()?;
            ensure!(hex::encode(Sha256::digest(&pack)) == ticket["backup"]["release"]);
            let mut zip = zip::ZipArchive::new(std::io::Cursor::new(pack))?;
            let entries: Index = serde_json::from_reader(zip.by_name("files.json")?)?;
            let (name, e) = entries
                .iter()
                .find(|(k, e)| k.starts_with("mods/") && (9_000_000..15_000_000).contains(&e.size))
                .context("missing QA asset")?;
            let url = format!("{base}/api/files/{}", e.sha256);
            let stop = AtomicBool::new(false);
            let dir =
                std::env::temp_dir().join(format!("example-resume-test-{}", std::process::id()));
            fs::create_dir(&dir)?;
            let path = dir.join("asset.bin");
            let mut response = agent
                .get(&url)
                .header("X-Example-Launcher", &hash)
                .header("Authorization", &bearer)
                .call()?;
            let mut prefix = response.body_mut().as_reader().take(1_234_567);
            assert!(receive(&mut prefix, &path, e, &stop, |_| {}).is_err());
            let (_, offset) = partial(&path, e)?;
            assert_eq!(offset, 1_234_567);
            let mut github = backup::Source::open()?;
            let mut suffix = github.reader(&e.sha256, offset)?;
            receive(&mut suffix, &path, e, &stop, |_| {})?;
            ensure!(matches_file(&path, e, &stop)?);
            let mut ranged = agent
                .get(&url)
                .header("X-Example-Launcher", &hash)
                .header("Authorization", &bearer)
                .header("Range", format!("bytes={}-", e.size - 100))
                .call()?;
            ensure!(ranged.status() == 206);
            assert_eq!(
                ranged.body_mut().read_to_vec()?,
                fs::read(&path)?[e.size as usize - 100..]
            );
            fs::remove_dir_all(dir)?;
            println!("Verified {name}, {} bytes, resumed at {offset}", e.size);
            Ok(())
        })();
        agent
            .post(format!("{base}/api/device/logout"))
            .header("X-Example-Launcher", &hash)
            .header("Authorization", &bearer)
            .send_empty()?;
        ensure!(matches!(
            agent
                .get(format!("{base}/api/device"))
                .header("X-Example-Launcher", &hash)
                .header("Authorization", &bearer)
                .call(),
            Err(ureq::Error::StatusCode(401))
        ));
        result
    }
    #[test]
    fn delta_reuse_and_repair() -> Result<()> {
        let dir = std::env::temp_dir().join(format!("example-delta-{}", std::process::id()));
        fs::create_dir_all(&dir)?;
        let game = dir.canonicalize()?;
        assert!(target(&game, "mods/../outside").is_err());
        let p = target(&game, "mods/test.jar")?;
        let e = Entry {
            size: 3,
            sha256: hex::encode(Sha256::digest(b"abc")),
        };
        let stop = AtomicBool::new(false);
        assert!(receive(&mut &b"ab"[..], &p, &e, &stop, |_| {}).is_err());
        assert_eq!(partial(&p, &e)?.1, 2);
        receive(&mut &b"c"[..], &p, &e, &stop, |_| {})?;
        assert!(matches_file(&p, &e, &stop)?);
        assert!(receive(&mut &b"xyz"[..], &p, &e, &stop, |_| {}).is_err());
        assert_eq!(fs::read(&p)?, b"abc");
        fs::write(&p, b"bad")?;
        assert!(!matches_file(&p, &e, &stop)?);
        fs::remove_dir_all(dir)?;
        Ok(())
    }
}
