use crate::config::{self, Settings};
use anyhow::{Context, Result, ensure};
use ed25519_dalek::{Signature, VerifyingKey};
use serde::Deserialize;
use sha2::{Digest, Sha256};
use std::{
    fs,
    path::{Component, Path},
    time::{SystemTime, UNIX_EPOCH},
};
pub const BASE: &str = include_str!("../../backend.txt");
#[derive(Deserialize)]
struct Envelope {
    payload: String,
    signature: String,
}
#[derive(Deserialize)]
pub struct Release {
    pub name: String,
    pub server: String,
    pub port: u16,
    pub version: String,
    pub loader: String,
    pub accent: String,
    pub program: String,
    pub url: String,
    pub hash: String,
    pub manifest: String,
    expires: u64,
}
pub(super) fn verified(bytes: &[u8]) -> Result<String> {
    let signed: Envelope = serde_json::from_slice(bytes)?;
    let public: [u8; 32] = hex::decode(include_str!("../../vds-public-key.txt").trim())?
        .try_into()
        .map_err(|_| anyhow::anyhow!("Неверная длина ключа"))?;
    VerifyingKey::from_bytes(&public)?
        .verify_strict(
            signed.payload.as_bytes(),
            &Signature::from_slice(&hex::decode(signed.signature)?)?,
        )
        .context("Подпись настроек недействительна")?;
    Ok(signed.payload)
}
fn decode(bytes: &[u8]) -> Result<Release> {
    let release: Release = serde_json::from_str(&verified(bytes)?)?;
    ensure!(
        release.expires >= SystemTime::now().duration_since(UNIX_EPOCH)?.as_secs(),
        "Истёк срок действия настроек"
    );
    if !release.url.is_empty() {
        ensure!(
            release.url.starts_with("https://")
                && release.hash.len() == 64
                && release.manifest.len() == 64,
            "Некорректное описание релиза"
        );
        ensure!(
            Path::new(&release.program)
                .components()
                .all(|x| matches!(x, Component::Normal(_)))
                && !release.program.contains(':'),
            "Неверное имя программы"
        );
    }
    Ok(release)
}
pub fn fetch() -> Result<Release> {
    let path = config::home()?.join("catalog.json");
    if super::auth::offline() {
        return decode(&fs::read(path).context("Для первого запуска нужен каталог Example")?);
    }
    let addr = BASE.trim();
    let result =
        super::direct::request(|| super::api(12).get(format!("{addr}/api/launcher")).call());
    match result {
        Ok(mut response) => {
            let bytes = response
                .body_mut()
                .with_config()
                .limit(64000)
                .read_to_vec()?;
            let release = decode(&bytes)?;
            fs::write(path, bytes)?;
            Ok(release)
        }
        Err(e) => {
            if path.exists() {
                decode(&fs::read(path)?)
            } else {
                Err(e.into())
            }
        }
    }
}
impl Release {
    pub fn apply(&self, s: &mut Settings) {
        s.name = self.name.clone();
        s.version = self.version.clone();
        s.loader = self.loader.clone();
        if !self.server.is_empty() {
            s.server = self.server.clone();
            s.port = self.port;
        }
        s.news = format!("{}/api/news", BASE.trim());
        if !self.url.is_empty() {
            s.program = self.program.clone();
            s.hash = self.hash.clone();
            s.url = self.url.clone();
        }
    }
    pub fn installed(&self, root: &Path) -> bool {
        if self.url.is_empty() {
            return true;
        }
        self.check_manifest(root).is_ok()
    }
    pub fn check_manifest(&self, root: &Path) -> Result<()> {
        let raw = fs::read(root.join("manifest.json")).context("Отсутствует манифест сборки")?;
        ensure!(
            hex::encode(Sha256::digest(&raw)).eq_ignore_ascii_case(&self.manifest),
            "Изменён манифест. Переустановите сборку"
        );
        let doc: serde_json::Value = serde_json::from_slice(&raw)?;
        ensure!(
            doc["files"].get(&self.program).is_some(),
            "В манифесте нет клиента"
        );
        Ok(())
    }
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn invalid_signature() {
        assert!(decode(br#"{"payload":"{}","signature":"00"}"#).is_err())
    }
    #[test]
    #[ignore = "requires local server"]
    fn live_release() -> Result<()> {
        let mut response = super::super::api(5)
            .get(format!("{}/api/launcher", BASE.trim()))
            .call()?;
        let bytes = response.body_mut().read_to_vec()?;
        let _: Release = decode(&bytes)?;
        let mut altered: serde_json::Value = serde_json::from_slice(&bytes)?;
        altered["payload"] = serde_json::Value::String(format!(
            "{} ",
            altered["payload"].as_str().context("payload")?
        ));
        assert!(decode(&serde_json::to_vec(&altered)?).is_err());
        Ok(())
    }
}
