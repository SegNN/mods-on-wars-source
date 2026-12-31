use std::{env, fs, path::Path};
fn embed(dir: &Path, code: &mut String) -> std::io::Result<()> {
    for file in fs::read_dir(dir)? {
        let path = file?.path();
        if path.is_dir() {
            embed(&path, code)?;
            continue;
        }
        let mime = match path.extension().and_then(|v| v.to_str()) {
            Some("html") => "text/html; charset=utf-8",
            Some("js") => "text/javascript",
            Some("css") => "text/css",
            Some("png") => "image/png",
            Some("woff2") => "font/woff2",
            _ => continue,
        };
        let url = path.to_string_lossy().replace('\\', "/");
        let key = url
            .trim_start_matches("assets")
            .trim_start_matches("src/ui");
        code.push_str(&format!(
            "{key:?} => ({mime:?},include_bytes!({:?})),\n",
            path.canonicalize()?
        ));
    }
    Ok(())
}
fn main() -> Result<(), Box<dyn std::error::Error>> {
    println!("cargo:rerun-if-env-changed=EXAMPLE_RESOURCES");
    if let Ok(resource)=env::var("EXAMPLE_RESOURCES"){
        println!("cargo:rerun-if-changed={resource}");
        println!("cargo:rustc-link-arg={resource}");
    }
    let mut code = String::from("fn asset(path:&str)->(&'static str,&'static [u8]){match path {");
    for dir in ["assets", "src/ui"] {
        println!("cargo:rerun-if-changed={dir}");
        embed(Path::new(dir), &mut code)?;
    }
    code.push_str("_=>(\"text/plain\",b\"\"),}}");
    fs::write(Path::new(&env::var("OUT_DIR")?).join("assets.rs"), code)?;
    if env::var("TARGET")? == "x86_64-pc-windows-gnu" {
        println!("cargo:rerun-if-changed=runtime/WebView2Loader.dll");
        let out = std::path::PathBuf::from(env::var("OUT_DIR")?);
        let bin = out.ancestors().nth(3).ok_or("missing build directory")?;
        fs::copy("runtime/WebView2Loader.dll", bin.join("WebView2Loader.dll"))?;
    }
    Ok(())
}
