use crate::models::Event;
use tao::{event_loop::EventLoopProxy, window::Window};
#[cfg(windows)]
use wry::WebViewBuilderExtWindows;
use wry::{WebContext, WebView, WebViewBuilder, http::Response};
include!(concat!(env!("OUT_DIR"), "/assets.rs"));
pub fn create(
    window: &Window,
    proxy: EventLoopProxy<Event>,
    ctx: &mut WebContext,
) -> wry::Result<WebView> {
    let builder=WebViewBuilder::new_with_web_context(ctx).with_devtools(false);
    #[cfg(all(target_os="macos",target_arch="x86_64"))]
    let builder=builder.with_initialization_script("window.exampleCanvasOnly=true;");
    #[cfg(windows)]
    let builder=builder.with_browser_accelerator_keys(false).with_default_context_menus(false);
    let builder=builder
        .with_custom_protocol("local".into(), |_, req| {
            let path = req.uri().path();
            let (mime, bytes) = asset(if path.is_empty() || path == "/" { "/index.html" } else { path });
            let mut response = Response::new(std::borrow::Cow::Borrowed(bytes));
            response
                .headers_mut()
                .insert("content-type", wry::http::HeaderValue::from_static(mime));
            response
        })
        .with_ipc_handler(move |req| {
            let _ = proxy.send_event(Event::Input(req.into_body()));
        })
        .with_navigation_handler(|url| {
            url.starts_with("http://local.localhost/") || url.starts_with("local://localhost/")
        })
        .with_url("local://localhost/index.html");
    #[cfg(target_os="linux")]
    {
        use tao::platform::unix::WindowExtUnix;
        use wry::WebViewBuilderExtUnix;
        builder.build_gtk(window.default_vbox().expect("GTK container"))
    }
    #[cfg(not(target_os="linux"))]
    { builder.build(window) }
}
