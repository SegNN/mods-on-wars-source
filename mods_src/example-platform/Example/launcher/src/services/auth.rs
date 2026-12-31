use super::{DEVICE, NAME, Worker, api, backup, catalog, config, direct, session};
use anyhow::{Context, Result, bail, ensure};
use serde_json::{Value, json};
use std::{fs, ptr, sync::atomic::Ordering};
#[cfg(windows)]
use windows_sys::Win32::{Foundation::LocalFree, Security::Cryptography::*};

#[cfg(target_os="macos")]
fn protect(bytes:&[u8],encrypt:bool)->Result<Vec<u8>> {
    use aes_gcm::{Aes256Gcm,KeyInit,Nonce,aead::{Aead,OsRng,AeadCore}};
    use security_framework::passwords::{get_generic_password,set_generic_password};
    const SERVICE:&str="io.example.launcher";
    const ACCOUNT:&str="login-encryption";
    let key=match get_generic_password(SERVICE,ACCOUNT){
        Ok(k)=>k,
        Err(e) if encrypt && e.code()==-25300=>{
            let k=Aes256Gcm::generate_key(&mut OsRng);
            set_generic_password(SERVICE,ACCOUNT,&k)?;
            k.to_vec()
        }
        Err(e)=>return Err(e.into())
    };
    let cipher=Aes256Gcm::new_from_slice(&key).map_err(|_|anyhow::anyhow!("Ошибка ключа входа"))?;
    if encrypt {
        let nonce=Aes256Gcm::generate_nonce(&mut OsRng);
        let mut data=nonce.to_vec();
        data.extend(cipher.encrypt(&nonce,bytes).map_err(|_|anyhow::anyhow!("Не удалось сохранить вход"))?);
        Ok(data)
    }else{
        ensure!(bytes.len()>=28,"Повреждён файл входа");
        cipher.decrypt(Nonce::from_slice(&bytes[..12]),&bytes[12..]).map_err(|_|anyhow::anyhow!("Войдите заново"))
    }
}
#[cfg(target_os="linux")]
fn protect(bytes:&[u8],encrypt:bool)->Result<Vec<u8>> {
    use aes_gcm::{Aes256Gcm,KeyInit,Nonce,aead::{Aead,OsRng,AeadCore}};
    use std::{process::{Command,Stdio},io::Write};
    let lookup=Command::new("secret-tool").args(["lookup","service","io.example.launcher","account","login-encryption"])
        .output().context("Для сохранения входа установите libsecret-tools и включите хранилище паролей рабочего стола")?;
    let text=String::from_utf8_lossy(&lookup.stdout);
    let key=if lookup.status.success() && text.trim().len()==64 {
        hex::decode(text.trim()).context("Неверный ключ сохранённого входа")?
    }else if encrypt {
        let key=Aes256Gcm::generate_key(&mut OsRng).to_vec();
        let mut child=Command::new("secret-tool").args(["store","--label=ExampleLaucnher","service","io.example.launcher","account","login-encryption"])
            .stdin(Stdio::piped()).stdout(Stdio::null()).stderr(Stdio::null()).spawn()?;
        child.stdin.take().context("Не удалось открыть хранилище паролей")?.write_all(hex::encode(&key).as_bytes())?;
        ensure!(child.wait()?.success(),"Разблокируйте хранилище паролей или войдите без запоминания");
        key
    }else{bail!("Не найден сохранённый вход. Войдите заново");};
    let cipher=Aes256Gcm::new_from_slice(&key).map_err(|_|anyhow::anyhow!("Неверный ключ входа"))?;
    if encrypt {
        let nonce=Aes256Gcm::generate_nonce(&mut OsRng);
        let mut out=nonce.to_vec();
        out.extend(cipher.encrypt(&nonce,bytes).map_err(|_|anyhow::anyhow!("Не удалось сохранить вход"))?);
        Ok(out)
    }else{
        ensure!(bytes.len()>=28,"Повреждён файл входа");
        cipher.decrypt(Nonce::from_slice(&bytes[..12]),&bytes[12..]).map_err(|_|anyhow::anyhow!("Войдите заново"))
    }
}

#[cfg(windows)]
fn protect(bytes: &[u8], encrypt: bool) -> Result<Vec<u8>> {
    ensure!(
        !bytes.is_empty() && bytes.len() <= 16384,
        "Повреждён файл входа"
    );
    let input = CRYPT_INTEGER_BLOB {
        cbData: bytes.len() as u32,
        pbData: bytes.as_ptr() as *mut _,
    };
    let mut output = CRYPT_INTEGER_BLOB::default();
    // DPAPI scopes this secret to the current Windows user. No UI, no machine key.
    unsafe {
        let ok = if encrypt {
            CryptProtectData(
                &input,
                ptr::null(),
                ptr::null(),
                ptr::null(),
                ptr::null(),
                CRYPTPROTECT_UI_FORBIDDEN,
                &mut output,
            )
        } else {
            CryptUnprotectData(
                &input,
                ptr::null_mut(),
                ptr::null(),
                ptr::null(),
                ptr::null(),
                CRYPTPROTECT_UI_FORBIDDEN,
                &mut output,
            )
        };
        if ok == 0 {
            return Err(std::io::Error::last_os_error().into());
        }
        let data = std::slice::from_raw_parts(output.pbData, output.cbData as usize).to_vec();
        LocalFree(output.pbData.cast());
        Ok(data)
    }
}
static OFFLINE: std::sync::atomic::AtomicBool = std::sync::atomic::AtomicBool::new(false);
static TICKET: std::sync::Mutex<Option<Value>> = std::sync::Mutex::new(None);
pub fn offline() -> bool {
    OFFLINE.load(Ordering::Relaxed)
}
fn store(token: &str, ticket: &Value) -> Result<()> {
    let path = file()?;
    let tmp = path.with_extension("tmp");
    let payload = serde_json::to_vec(&json!({"token":token,"ticket":ticket}))?;
    fs::write(&tmp, protect(&payload, true)?)?;
    fs::rename(tmp, path)?;
    Ok(())
}
fn cached() -> Result<Value> {
    let ticket = TICKET
        .lock()
        .unwrap()
        .clone()
        .context("Нет подтверждения входа")?;
    let data: Value = serde_json::from_str(&catalog::verified(&serde_json::to_vec(&ticket)?)?)?;
    let now = std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)?
        .as_millis();
    ensure!(
        data["kind"] == "example-download"
            && data["launcher"] == super::version::id()
            && data["expires"].as_u64().unwrap_or(0) as u128 > now,
        "Войдите при доступном сервере Example"
    );
    Ok(data)
}
fn file() -> Result<std::path::PathBuf> {
    Ok(config::home()?.join("login.dat"))
}
fn clear(w: &Worker) -> Result<()> {
    *DEVICE.lock().unwrap() = None;
    NAME.lock().unwrap().clear();
    backup::configure(None);
    *TICKET.lock().unwrap() = None;
    OFFLINE.store(false, Ordering::Relaxed);
    w.send(json!({"user":""}));
    let path = file()?;
    if path.try_exists()? {
        fs::remove_file(path)?;
    }
    Ok(())
}
pub fn logout(w: &Worker) -> Result<()> {
    let old = session();
    clear(w)?;
    if let Ok(token) = old {
        direct::request(|| {
            api(12)
                .post(format!("{}/api/device/logout", catalog::BASE.trim()))
                .header("Authorization", format!("Bearer {token}"))
                .send_empty()
        })
        .context("Вы вышли на этом ПК. Сервер не подтвердил завершение сессии")?;
    }
    Ok(())
}
fn accept(w: &Worker, user: Value, token: String) -> Result<()> {
    let name = user["name"]
        .as_str()
        .context("Нет имени игрока")?
        .to_owned();
    if let Some(ticket) = user.get("ticket") {
        *TICKET.lock().unwrap() = Some(ticket.clone());
    }
    backup::configure(user.get("backup").cloned());
    *DEVICE.lock().unwrap() = Some(token);
    *NAME.lock().unwrap() = name.clone();
    w.send(json!({"user":name}));
    Ok(())
}
pub fn expired(w: &Worker) -> Result<()> {
    clear(w)?;
    bail!("Сессия истекла или пароль изменён. Войди заново.")
}
pub fn validate(w: &Worker) -> Result<()> {
    let token = session()?;
    match direct::request(|| {
        api(15)
            .get(format!("{}/api/device", catalog::BASE.trim()))
            .header("X-Example-Launcher", super::version::id())
            .header("Authorization", format!("Bearer {token}"))
            .call()?
            .body_mut()
            .read_json::<Value>()
    }) {
        Ok(user) => {
            OFFLINE.store(false, Ordering::Relaxed);
            if file()?.is_file() {
                store(&token, &user["ticket"])?;
            }
            accept(w, user, token)
        }
        Err(ureq::Error::StatusCode(426)) => return Err(super::version::reject(w)),
        Err(ureq::Error::StatusCode(401 | 403)) => {
            clear(w)?;
            bail!("Сессия истекла или пароль изменён. Войди заново.")
        }
        Err(ureq::Error::StatusCode(code)) if code < 500 => {
            bail!("Ошибка проверки входа HTTP {code}")
        }
        Err(e) => {
            let user = cached()
                .with_context(|| format!("Не удалось проверить вход. Сессия сохранена. {e}"))?;
            OFFLINE.store(true, Ordering::Relaxed);
            crate::log(&format!(
                "Example unavailable: {e}; using signed download ticket"
            ));
            accept(w, user, token)?;
            w.status("Example недоступен. Продолжаем загрузку через GitHub.");
            Ok(())
        }
    }
}
pub fn restore(w: &Worker) -> Result<()> {
    let p = file()?;
    if !p.try_exists()? {
        return Ok(());
    }
    let data: Value = serde_json::from_slice(&protect(&fs::read(p)?, false)?)?;
    let token = data["token"]
        .as_str()
        .context("Нужно войти заново")?
        .to_owned();
    *TICKET.lock().unwrap() = data.get("ticket").cloned();
    ensure!(
        token.len() == 64 && token.bytes().all(|c| c.is_ascii_hexdigit()),
        "Нужно войти заново"
    );
    *DEVICE.lock().unwrap() = Some(token);
    validate(w)
}
pub fn login(w: &Worker, name: String, password: String, remember: bool) -> Result<()> {
    let mut s = config::load()?;
    s.direct = true;
    config::save(&s)?;
    direct::ENABLED.store(true, Ordering::Relaxed);
    ensure!(!name.trim().is_empty(), "Введи ник или почту.");
    ensure!(!password.is_empty(), "Введи пароль.");
    let addr = catalog::BASE.trim();
    ensure!(addr.starts_with("https://"), "Вход требует HTTPS");
    let data = json!({"name":name.trim(),"password":password,"remember":remember});
    let user = direct::request(|| {
        api(18)
            .post(format!("{addr}/api/account/launcher-login"))
            .header("X-Example-Launcher", super::version::id())
            .header("Origin", addr)
            .send_json(&data)?
            .body_mut()
            .read_json::<Value>()
    })
    .map_err(|e| match e {
        ureq::Error::StatusCode(426) => super::version::reject(w),
        ureq::Error::StatusCode(400 | 401) => anyhow::anyhow!("Неверный ник, почта или пароль."),
        ureq::Error::StatusCode(429) => {
            anyhow::anyhow!("Слишком много попыток. Повтори через минуту.")
        }
        _ => anyhow::anyhow!("Не удалось войти в Example. {e}"),
    })?;
    let token = user["token"].as_str().context("Ошибка входа")?.to_owned();
    let path = file()?;
    OFFLINE.store(false, Ordering::Relaxed);
    *TICKET.lock().unwrap() = None;
    if remember {
        store(&token, &user["ticket"])?;
    } else if path.try_exists()? {
        fs::remove_file(path)?
    }
    accept(w, user, token)
}
#[test]
fn remember_is_protected() -> Result<()> {
    let data = protect(b"example test", true)?;
    assert_ne!(data, b"example test");
    assert_eq!(protect(&data, false)?, b"example test");
    Ok(())
}
