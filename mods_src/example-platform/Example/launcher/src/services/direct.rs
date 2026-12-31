use std::{
    io::{self, Read, Write},
    net::{Ipv4Addr, SocketAddr, TcpStream},
    os::windows::process::CommandExt,
    process::Command,
    sync::{Arc, Mutex},
    time::{Duration, Instant},
};
use ureq::{
    Error,
    unversioned::transport::{
        Buffers, ConnectionDetails, Connector, LazyBuffers, NextTimeout, ShutdownHandle, Transport,
    },
};
#[derive(Clone, Copy, Debug)]
struct Adapter {
    index: u32,
    ip: Ipv4Addr,
}
static CACHE: Mutex<Option<(Instant, Adapter)>> = Mutex::new(None);
fn adapter() -> io::Result<Adapter> {
    let mut cache = CACHE.lock().unwrap();
    if let Some((at, a)) = *cache {
        if at.elapsed() < Duration::from_secs(30) {
            return Ok(a);
        }
    }
    let code = r#"$ErrorActionPreference='Stop'
$p=@(Get-NetAdapter -Physical | Where-Object Status -eq 'Up' | ForEach-Object ifIndex)
$r=Get-NetRoute -AddressFamily IPv4 -DestinationPrefix '0.0.0.0/0' -PolicyStore ActiveStore | Where-Object {$_.InterfaceIndex -in $p -and $_.NextHop -ne '0.0.0.0'} | Sort-Object @{Expression={$_.RouteMetric+(Get-NetIPInterface -AddressFamily IPv4 -InterfaceIndex $_.InterfaceIndex).InterfaceMetric}} | Select-Object -First 1
if(!$r){throw 'No physical IPv4 gateway'}
$a=Get-NetIPAddress -AddressFamily IPv4 -InterfaceIndex $r.InterfaceIndex | Where-Object {$_.AddressState -eq 'Preferred' -and !$_.SkipAsSource -and !$_.IPAddress.StartsWith('169.254.')} | Select-Object -First 1
if(!$a){throw 'No physical IPv4 address'}
@{index=$r.InterfaceIndex;ip=$a.IPAddress}|ConvertTo-Json -Compress"#;
    let out = Command::new("powershell.exe")
        .args(["-NoProfile", "-NonInteractive", "-Command", code])
        .creation_flags(0x08000000)
        .output()?;
    if !out.status.success() {
        return Err(io::Error::other(
            "Не найден обычный сетевой адаптер с доступом в Интернет",
        ));
    }
    let v: serde_json::Value = serde_json::from_slice(&out.stdout).map_err(io::Error::other)?;
    let a = Adapter {
        index: v["index"]
            .as_u64()
            .ok_or_else(|| io::Error::other("Нет номера адаптера"))? as u32,
        ip: v["ip"]
            .as_str()
            .unwrap_or("")
            .parse()
            .map_err(io::Error::other)?,
    };
    *cache = Some((Instant::now(), a));
    Ok(a)
}
use std::sync::atomic::{AtomicBool, Ordering};
pub static ENABLED: AtomicBool = AtomicBool::new(false);
static SYSTEM_UNTIL: Mutex<Option<Instant>> = Mutex::new(None);
pub fn prefer_direct() -> bool {
    ENABLED.load(Ordering::Relaxed)
        && SYSTEM_UNTIL
            .lock()
            .unwrap()
            .is_none_or(|t| Instant::now() >= t)
}
pub fn fallback() {
    *SYSTEM_UNTIL.lock().unwrap() = Some(Instant::now() + Duration::from_secs(90));
    crate::log("network: retry via system route");
}
pub fn request<T>(mut f: impl FnMut() -> Result<T, ureq::Error>) -> Result<T, ureq::Error> {
    match f() {
        Err(e) if prefer_direct() && !matches!(e, ureq::Error::StatusCode(_)) => {
            crate::log(&format!("direct request failed: {e}"));
            fallback();
            f()
        }
        r => r,
    }
}
#[derive(Debug, Default)]
pub struct Direct;
impl Connector<()> for Direct {
    type Out = Wire;
    fn connect(&self, d: &ConnectionDetails, _: Option<()>) -> Result<Option<Wire>, Error> {
        if !prefer_direct()
            || !matches!(
                d.uri.host(),
                Some("31-77-120-180.sslip.io" | "raw.githubusercontent.com")
            )
        {
            return Ok(None);
        }
        let Some(target) = d.addrs.iter().find(|a| a.is_ipv4()).copied() else {
            return Ok(None);
        };
        match connect_direct(d, target) {
            Ok(wire) => Ok(wire),
            Err(err) => {
                crate::log(&format!("direct connection failed: {err}"));
                fallback();
                Ok(None)
            }
        }
    }
}
fn connect_direct(d: &ConnectionDetails, target: SocketAddr) -> Result<Option<Wire>, Error> {
    let a = adapter()?;
    crate::log(&format!(
        "direct: host={} interface={}",
        d.uri.host().unwrap_or("-"),
        a.index
    ));
    let socket = socket2::Socket::new(
        socket2::Domain::IPV4,
        socket2::Type::STREAM,
        Some(socket2::Protocol::TCP),
    )?;
    {
        use std::os::windows::io::AsRawSocket;
        let index = a.index.to_be();
        let status = unsafe {
            setsockopt(
                socket.as_raw_socket() as usize,
                0,
                31,
                (&index as *const u32).cast(),
                4,
            )
        };
        if status != 0 {
            return Err(io::Error::from_raw_os_error(unsafe { WSAGetLastError() }).into());
        }
    }
    socket.bind(&SocketAddr::from((a.ip, 0)).into())?;
    let timeout = d
        .timeout
        .not_zero()
        .map(|t| *t)
        .unwrap_or(Duration::from_secs(30))
        .min(Duration::from_secs(6));
    socket.connect_timeout(&target.into(), timeout)?;
    let stream: TcpStream = socket.into();
    stream.set_nodelay(true)?;
    let stream = Arc::new(stream);
    let handle: Arc<dyn ShutdownHandle> = stream.clone();
    (d.register_shutdown)(Arc::downgrade(&handle))?;
    Ok(Some(Wire {
        stream,
        buffers: LazyBuffers::new(d.config.input_buffer_size(), d.config.output_buffer_size()),
    }))
}
#[derive(Debug)]
pub struct Wire {
    stream: Arc<TcpStream>,
    buffers: LazyBuffers,
}
fn convert(e: io::Error, t: NextTimeout) -> Error {
    if matches!(
        e.kind(),
        io::ErrorKind::TimedOut | io::ErrorKind::WouldBlock
    ) {
        Error::Timeout(t.reason)
    } else {
        e.into()
    }
}
impl Transport for Wire {
    fn buffers(&mut self) -> &mut dyn Buffers {
        &mut self.buffers
    }
    fn transmit_output(&mut self, n: usize, t: NextTimeout) -> Result<(), Error> {
        let t = checked(t.for_write())?;
        self.stream.set_write_timeout(t.not_zero().map(|t| *t))?;
        (&*self.stream)
            .write_all(&self.buffers.output()[..n])
            .map_err(|e| convert(e, t))
    }
    fn await_input(&mut self, t: NextTimeout) -> Result<bool, Error> {
        let t = checked(t.for_read())?;
        self.stream.set_read_timeout(t.not_zero().map(|t| *t))?;
        loop {
            match (&*self.stream).read(self.buffers.input_append_buf()) {
                Ok(n) => {
                    self.buffers.input_appended(n);
                    return Ok(n > 0);
                }
                Err(e) if e.kind() == io::ErrorKind::Interrupted => continue,
                Err(e) => return Err(convert(e, t)),
            }
        }
    }
    fn is_open(&mut self) -> bool {
        if self.stream.set_nonblocking(true).is_err() {
            return false;
        }
        let result =
            matches!(self.stream.peek(&mut [0u8]),Err(e) if e.kind()==io::ErrorKind::WouldBlock);
        self.stream.set_nonblocking(false).is_ok() && result
    }
}

#[link(name = "ws2_32")]
unsafe extern "system" {
    fn setsockopt(socket: usize, level: i32, name: i32, value: *const i8, len: i32) -> i32;
    fn WSAGetLastError() -> i32;
}
fn checked(t: NextTimeout) -> Result<NextTimeout, Error> {
    if t.after.is_zero() {
        Err(Error::Timeout(t.reason))
    } else {
        Ok(t)
    }
}
#[derive(Debug, Default)]
pub struct Resolver;
impl ureq::unversioned::resolver::Resolver for Resolver {
    fn resolve(
        &self,
        uri: &ureq::http::Uri,
        config: &ureq::config::Config,
        t: NextTimeout,
    ) -> Result<ureq::unversioned::resolver::ResolvedSocketAddrs, Error> {
        use ureq::unversioned::resolver::DefaultResolver;
        if uri.host() != Some("31-77-120-180.sslip.io") {
            return DefaultResolver::default().resolve(uri, config, t);
        }
        let mut out = ureq::unversioned::resolver::ResolvedSocketAddrs::from_fn(|_| {
            SocketAddr::from(([0, 0, 0, 0], 0))
        });
        out.push(SocketAddr::from((
            [31, 77, 120, 180],
            uri.port_u16().unwrap_or(443),
        )));
        Ok(out)
    }
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    #[ignore = "requires an active physical Internet connection"]
    fn live_direct_https() -> anyhow::Result<()> {
        ENABLED.store(true, Ordering::Relaxed);
        use ureq::unversioned::transport::NativeTlsConnector;
        let config = ureq::Agent::config_builder()
            .proxy(None)
            .timeout_global(Some(Duration::from_secs(20)))
            .tls_config(
                ureq::tls::TlsConfig::builder()
                    .provider(ureq::tls::TlsProvider::NativeTls)
                    .root_certs(ureq::tls::RootCerts::PlatformVerifier)
                    .build(),
            )
            .build();
        let a = ureq::Agent::with_parts(
            config,
            ().chain(Direct).chain(NativeTlsConnector::default()),
            Resolver,
        );
        let mut r = a.get("https://31-77-120-180.sslip.io/api/status").call()?;
        let data: serde_json::Value = r.body_mut().read_json()?;
        anyhow::ensure!(data["available"] == true);
        let hash = include_str!("../../setup.sha256").trim();
        let mut response = a
            .get(format!(
                "https://31-77-120-180.sslip.io/components/{hash}.exe"
            ))
            .call()?;
        use sha2::{Digest, Sha256};
        let mut digest = Sha256::new();
        let mut bytes = 0;
        let mut buf = [0; 65536];
        let mut input = response.body_mut().as_reader();
        loop {
            let n = input.read(&mut buf)?;
            if n == 0 {
                break;
            }
            digest.update(&buf[..n]);
            bytes += n;
        }
        anyhow::ensure!(hex::encode(digest.finalize()) == hash);
        println!(
            "Direct HTTPS and {bytes} bytes verified via physical adapter {}",
            adapter()?.index
        );
        Ok(())
    }
}
