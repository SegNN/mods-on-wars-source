use anyhow::{Context, Result};
use serde::{Deserialize, Serialize};
use std::{env, fs, path::PathBuf};
#[derive(Serialize, Deserialize, Clone)]
#[serde(default)]
pub struct Settings {
    pub name: String,
    pub version: String,
    pub loader: String,
    pub server: String,
    pub port: u16,
    pub news: String,
    pub program: String,
    pub java: String,
    pub main_class: String,
    pub classpath: Vec<String>,
    pub jvm: Vec<String>,
    pub args: Vec<String>,
    pub url: String,
    pub hash: String,
    pub direct: bool,
    pub reduced: bool,
    pub username: String,
    pub ram: u32,
    pub auto: bool,
    pub fullscreen: bool,
    pub connect: bool,
    pub language: String,
}
impl Settings {
    pub fn player_view(&self) -> serde_json::Value {
        serde_json::json!({"name":self.name,"version":self.version,"loader":self.loader,
            "auto":self.auto,"ram":self.ram,"fullscreen":self.fullscreen,"connect":self.connect,
            "language":self.language,"reduced":self.reduced,
            "available":!self.url.is_empty(),"hasNews":!self.news.is_empty()})
    }
    pub fn apply_preferences(&mut self, prefs: &Settings) {
        self.ram = prefs.ram.clamp(2048, 16384);
        self.auto = prefs.auto;
        self.fullscreen = prefs.fullscreen;
        self.connect = prefs.connect;
        self.language = prefs.language.clone();
        self.reduced = prefs.reduced;
    }
}
impl Default for Settings {
    fn default() -> Self {
        Self {
            name: "Example".into(),
            version: "1.20.1".into(),
            loader: "forge".into(),
            server: String::new(),
            port: 25565,
            news: String::new(),
            program: "client.jar".into(),
            java: "javaw.exe".into(),
            main_class: String::new(),
            classpath: Vec::new(),
            jvm: vec![],
            args: vec![],
            url: String::new(),
            hash: String::new(),
            direct: true,
            reduced: false,
            username: "Player".into(),
            ram: 4096,
            auto: true,
            fullscreen: false,
            connect: true,
            language: "ru_ru".into(),
        }
    }
}
pub fn home() -> Result<PathBuf> {
    #[cfg(target_os="linux")]
    let root=env::var_os("XDG_DATA_HOME").filter(|p|!p.is_empty())
        .map(PathBuf::from).filter(|p|p.is_absolute())
        .unwrap_or(PathBuf::from(env::var_os("HOME").context("Нет HOME")?).join(".local/share")).join("Example");
    #[cfg(target_os="macos")]
    let root=PathBuf::from(env::var_os("HOME").context("Нет HOME")?).join("Library/Application Support/Example");
    #[cfg(windows)]
    let root = PathBuf::from(env::var_os("APPDATA").context("Нет APPDATA")?).join("Example");
    fs::create_dir_all(&root)?;
    Ok(root)
}
pub fn load() -> Result<Settings> {
    let path = home()?.join("settings.json");
    if path.try_exists()? {
        return Ok(serde_json::from_slice(&fs::read(path)?)?);
    }
    let template = env::current_exe()?.with_file_name("server.json");
    if template.is_file() {
        return Ok(serde_json::from_slice(&fs::read(template)?)?);
    }
    Ok(serde_json::from_str(include_str!("../server.json"))?)
}
pub fn save(s: &Settings) -> Result<()> {
    let path = home()?.join("settings.json");
    let tmp = path.with_extension("tmp");
    fs::write(&tmp, serde_json::to_vec_pretty(s)?)?;
    fs::rename(tmp, path)?;
    Ok(())
}
pub fn program(s: &Settings) -> Result<PathBuf> {
    Ok(home()?.join("client").join(&s.program))
}
pub fn heap(s: &Settings) -> u32 {
    if !s.auto {
        return s.ram.clamp(2048, 65536);
    }
    #[cfg(windows)] {
    let mut memory = windows_sys::Win32::System::SystemInformation::MEMORYSTATUSEX::default();
    memory.dwLength = std::mem::size_of_val(&memory) as u32;
    // SAFETY: the initialized structure is writable and its size matches dwLength.
    if unsafe { windows_sys::Win32::System::SystemInformation::GlobalMemoryStatusEx(&mut memory) }
        != 0
    {
        return ((memory.ullAvailPhys / (2 * 1024 * 1024 * 512)) as u32 * 512).clamp(4096, 12288);
    }
    }
    #[cfg(target_os="macos")]
    if let Ok(out)=std::process::Command::new("/usr/sbin/sysctl").args(["-n","hw.memsize"]).output(){
        if let Ok(total)=String::from_utf8_lossy(&out.stdout).trim().parse::<u64>(){
            return ((total >> 30) as u32 * 512).clamp(3072,12288);
        }
    }
    #[cfg(target_os="linux")]
    if let Ok(info)=fs::read_to_string("/proc/meminfo"){
        if let Some(kb)=info.lines().find(|line|line.starts_with("MemAvailable:"))
            .and_then(|line|line.split_whitespace().nth(1)).and_then(|s|s.parse::<u64>().ok()){
            return ((kb/2048/512) as u32*512).clamp(3072,12288);
        }
    }
    4096
}
