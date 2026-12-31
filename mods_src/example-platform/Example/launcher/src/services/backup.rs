//! GitHub receives only anonymous requests for immutable encrypted objects.
//! Session credentials and the content key never go to GitHub or the webview.
use aes_gcm::{Aes256Gcm, KeyInit, Nonce, aead::Aead};
use anyhow::{Context, Result, ensure};
use serde::Deserialize;
use sha2::{Digest, Sha256};
use std::{
    collections::HashMap,
    io::{self, Read},
    sync::Mutex,
};

const BASE: &str = "https://raw.githubusercontent.com/SegNN/jkdgshlgshhsjsdgsa/main/objects";
#[derive(Deserialize, Clone)]
struct Grant {
    key: String,
    index: String,
    release: String,
}
static GRANT: Mutex<Option<Grant>> = Mutex::new(None);
pub fn configure(value: Option<serde_json::Value>) {
    *GRANT.lock().unwrap() = value.and_then(|v| serde_json::from_value(v).ok());
}
type Span = (String, usize, usize);
type Index = HashMap<String, Vec<Span>>;
struct Objects {
    cipher: Aes256Gcm,
    agent: ureq::Agent,
    last: String,
    data: Vec<u8>,
}
fn unpack(cipher: &Aes256Gcm, id: &str, b: &[u8]) -> Result<Vec<u8>> {
    ensure!(
        b.len() >= 28 && hex::encode(Sha256::digest(b)) == id,
        "Неверная сумма блока GitHub"
    );
    cipher
        .decrypt(Nonce::from_slice(&b[..12]), &b[12..])
        .map_err(|_| anyhow::anyhow!("Проверка блока GitHub не прошла"))
}
impl Objects {
    fn get(&mut self, id: &str) -> Result<&[u8]> {
        if self.last != id || id.is_empty() {
            ensure!(
                id.len() == 64 && id.bytes().all(|c| c.is_ascii_hexdigit()),
                "Неверный адрес блока"
            );
            let bytes = super::direct::request(|| {
                self.agent
                    .get(format!("{BASE}/{id}"))
                    .call()?
                    .body_mut()
                    .with_config()
                    .limit(10 * 1024 * 1024)
                    .read_to_vec()
            })?;
            self.data = unpack(&self.cipher, id, &bytes)?;
            self.last = id.to_string();
        }
        Ok(&self.data)
    }
}
pub struct Source {
    objects: Objects,
    index: Index,
}
impl Source {
    pub fn open() -> Result<Self> {
        let grant = GRANT
            .lock()
            .unwrap()
            .clone()
            .context("Нет доступа к резервной загрузке")?;
        let cipher = Aes256Gcm::new_from_slice(&hex::decode(grant.key)?)
            .map_err(|_| anyhow::anyhow!("Ошибка доступа к сборке"))?;
        let mut objects = Objects {
            cipher,
            agent: super::agent(120),
            last: String::new(),
            data: vec![],
        };
        let index: Index = serde_json::from_slice(objects.get(&grant.index)?)?;
        ensure!(
            index.contains_key(&grant.release),
            "Неверное описание резервной сборки"
        );
        Ok(Self { objects, index })
    }
    pub fn reader(&mut self, id: &str, mut skip: u64) -> Result<Parts<'_>> {
        let mut spans = self
            .index
            .get(id)
            .context("Этой версии файла пока нет на GitHub")?
            .iter();
        while let Some((_, _, len)) = spans.as_slice().first() {
            if skip < *len as u64 {
                break;
            }
            skip -= *len as u64;
            spans.next();
        }
        ensure!(
            skip == 0 || !spans.as_slice().is_empty(),
            "Смещение вне файла"
        );
        Ok(Parts {
            objects: &mut self.objects,
            spans,
            pos: skip as usize,
        })
    }
}
pub struct Parts<'a> {
    objects: &'a mut Objects,
    spans: std::slice::Iter<'a, Span>,
    pos: usize,
}
impl Read for Parts<'_> {
    fn read(&mut self, out: &mut [u8]) -> io::Result<usize> {
        let Some((id, start, len)) = self.spans.as_slice().first() else {
            return Ok(0);
        };
        let bytes = self.objects.get(id).map_err(io::Error::other)?;
        let slice = bytes
            .get(*start..start.saturating_add(*len))
            .ok_or_else(|| io::Error::other("Неверная граница блока"))?;
        let n = out.len().min(len - self.pos);
        out[..n].copy_from_slice(&slice[self.pos..self.pos + n]);
        self.pos += n;
        if self.pos == *len {
            self.pos = 0;
            self.spans.next();
        }
        Ok(n)
    }
}
pub fn small(id: &str) -> Result<Vec<u8>> {
    let mut bytes = Vec::new();
    Source::open()?
        .reader(id, 0)?
        .take(32 * 1024 * 1024)
        .read_to_end(&mut bytes)?;
    ensure!(
        hex::encode(Sha256::digest(&bytes)) == id,
        "Неверная сумма файла GitHub"
    );
    Ok(bytes)
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn rejects_damaged_object() {
        let cipher = Aes256Gcm::new_from_slice(&[42; 32]).unwrap();
        let mut b = vec![0; 12];
        b.extend(
            cipher
                .encrypt(Nonce::from_slice(&[0; 12]), &b"ok"[..])
                .unwrap(),
        );
        let hash = hex::encode(Sha256::digest(&b));
        assert_eq!(unpack(&cipher, &hash, &b).unwrap(), b"ok");
        b[15] ^= 1;
        assert!(unpack(&cipher, &hash, &b).is_err());
        assert!(unpack(&cipher, &hex::encode(Sha256::digest(&b)), &b).is_err());
    }
    #[test]
    #[ignore = "requires local release metadata and live GitHub"]
    fn github_release() -> Result<()> {
        let grant: serde_json::Value =
            serde_json::from_slice(&std::fs::read(std::env::var("EXAMPLE_TEST_GRANT")?)?)?;
        let sha = grant["release"].as_str().unwrap().to_string();
        configure(Some(grant));
        assert!(small(&sha)?.starts_with(b"PK"));
        Ok(())
    }
}
