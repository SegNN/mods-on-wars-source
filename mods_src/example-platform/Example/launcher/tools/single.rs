#![windows_subsystem = "windows"]
use std::{fs,io,env,path::Path,process::Command};

fn install(root:&Path, name:&str, data:&[u8])->io::Result<()> {
    let path=root.join(name);
    if fs::read(&path).is_ok_and(|bytes| bytes==data) {return Ok(())}
    let tmp=root.join(format!("{name}.{}.tmp",std::process::id()));
    fs::write(&tmp,data)?;
    if let Err(e)=fs::rename(&tmp,&path) {
        let _=fs::remove_file(tmp);
        if fs::read(&path)?!=data {return Err(e)}
    }
    Ok(())
}
fn run()->io::Result<()> {
    let root=env::var_os("LOCALAPPDATA").ok_or(io::ErrorKind::NotFound)?;
    let dir=Path::new(&root).join("Example").join("Launcher").join(env!("EXAMPLE_BUILD"));
    fs::create_dir_all(&dir)?;
    install(&dir,"WebView2Loader.dll",include_bytes!("../runtime/WebView2Loader.dll"))?;
    install(&dir,"ExampleLaucnher.exe",include_bytes!("../../dist/Example.exe"))?;
    let status=Command::new(dir.join("ExampleLaucnher.exe")).current_dir(dir).env("EXAMPLE_PACKAGE",env::current_exe()?).args(env::args_os().skip(1)).status()?;
    if !status.success(){return Err(io::Error::other("Проверьте, не открыт ли уже ExampleLaucnher, и наличие Microsoft Edge WebView2 Runtime."))}
    Ok(())
}
#[link(name="user32")]
unsafe extern "system" {fn MessageBoxW(hwnd:usize,text:*const u16,title:*const u16,flags:u32)->i32;}
fn main(){
    if let Err(e)=run(){
        let msg:Vec<u16>=format!("Не удалось открыть Example. {e}\0").encode_utf16().collect();
        let title:Vec<u16>="Example\0".encode_utf16().collect();
        unsafe{MessageBoxW(0,msg.as_ptr(),title.as_ptr(),16);}
        std::process::exit(1)
    }
}
