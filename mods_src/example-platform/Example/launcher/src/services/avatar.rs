use super::{NAME, Worker, api, catalog, direct, version};
use anyhow::{Result, ensure};
use serde_json::json;
use std::time::{Duration, Instant};

// Compose the face and the transparent hat from the same RGBA atlas as the game.
fn face(data: &[u8]) -> Result<Vec<u8>> {
    ensure!(data.len() == 64 * 64 * 4, "Некорректный размер скина");
    let mut result = Vec::with_capacity(256);
    for y in 8..16 {
        for x in 8..16 {
            let i = (y * 64 + x) * 4;
            let layer = i + 32 * 4;
            let alpha = data[layer + 3] as u32;
            for k in 0..3 {
                result.push(
                    ((data[i + k] as u32 * (255 - alpha) + data[layer + k] as u32 * alpha + 127)
                        / 255) as u8,
                );
            }
            result.push(255);
        }
    }
    Ok(result)
}
fn refresh(w: &Worker, player: &str, etag: &mut Option<String>) -> Result<()> {
    ensure!(
        (3..=20).contains(&player.len())
            && player
                .bytes()
                .all(|c| c.is_ascii_alphanumeric() || c == b'_'),
        "Неверное имя игрока"
    );
    let url = format!("{}/api/skins/{player}", catalog::BASE.trim());
    let response = direct::request(|| {
        let mut req = api(10).get(&url);
        if let Some(tag) = etag.as_ref() {
            req = req.header("If-None-Match", tag);
        }
        req.call()
    });
    let (avatar, next) = match response {
        Ok(r) if r.status() == 304 => return Ok(()),
        Ok(mut r) => {
            ensure!(r.status() == 200, "Ошибка получения скина");
            let tag = r
                .headers()
                .get("etag")
                .and_then(|v| v.to_str().ok())
                .map(str::to_string);
            let pixels = r.body_mut().with_config().limit(16385).read_to_vec()?;
            (Some(face(&pixels)?), tag)
        }
        Err(ureq::Error::StatusCode(404)) => (None, None),
        Err(e) => return Err(e.into()),
    };
    if NAME.lock().unwrap().as_str() == player && !version::blocked() {
        w.send(json!({"avatar":avatar,"avatarOwner":player}));
        *etag = next;
    }
    Ok(())
}
pub fn monitor(w: Worker) {
    std::thread::spawn(move || {
        let mut previous = String::new();
        let mut etag = None;
        let mut next = Instant::now();
        while !version::blocked() {
            let name = NAME.lock().unwrap().clone();
            if name != previous {
                previous = name.clone();
                etag = None;
                next = Instant::now();
            }
            if !name.is_empty() && Instant::now() >= next {
                if let Err(e) = refresh(&w, &name, &mut etag) {
                    crate::log(&format!("avatar refresh: {e}"));
                }
                next = Instant::now() + Duration::from_secs(15);
            }
            std::thread::sleep(Duration::from_millis(500));
        }
    });
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn two_layers_with_alpha() -> Result<()> {
        let mut bytes = vec![0; 16384];
        let i = (8 * 64 + 8) * 4;
        bytes[i..i + 4].copy_from_slice(&[200, 30, 70, 255]);
        bytes[i + 128..i + 132].copy_from_slice(&[0, 130, 70, 128]);
        bytes[i + 132..i + 136].copy_from_slice(&[1, 2, 3, 255]);
        bytes[i + 8..i + 12].copy_from_slice(&[9, 8, 7, 255]);
        assert_eq!(
            &face(&bytes)?[..12],
            &[100, 80, 70, 255, 1, 2, 3, 255, 9, 8, 7, 255]
        );
        assert!(face(&bytes[..100]).is_err());
        Ok(())
    }
}
