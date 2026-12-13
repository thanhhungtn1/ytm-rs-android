//! Lightweight HTTP client singleton (rustls-tls) matching desktop `crate::proxy`.

use std::sync::OnceLock;
use std::time::Duration;

pub const CONNECT: Duration = Duration::from_secs(10);

static HTTP: OnceLock<reqwest::Client> = OnceLock::new();
/// The proxy URL chosen at startup (Settings › Proxy on Android), set once before the
/// first client is built; `None` is a direct connection. Restarting applies a change.
static PROXY_URL: OnceLock<Option<String>> = OnceLock::new();

/// Choose the proxy (e.g. `http://host:8080`, `socks5://host:1080`) before any client
/// exists. Later calls are ignored: the client singleton is already built.
pub fn set_proxy_url(url: Option<String>) {
    let _ = PROXY_URL.set(url.filter(|u| !u.trim().is_empty()));
}

fn proxy_url() -> Option<&'static str> {
    PROXY_URL.get().and_then(|u| u.as_deref())
}

#[derive(Clone, Copy, Default)]
pub struct ActiveProxy;

impl ActiveProxy {
    pub fn resolve(&self) -> Option<&'static str> {
        proxy_url()
    }
}

pub fn active() -> ActiveProxy {
    ActiveProxy
}

pub fn can_switch_exit() -> bool {
    false
}

pub async fn new_circuit(_available: impl AsyncFn(&reqwest::Client) -> bool) -> bool {
    false
}

pub fn http() -> reqwest::Client {
    HTTP.get_or_init(|| {
        let mut builder = reqwest::Client::builder()
            .connect_timeout(Duration::from_secs(10))
            .timeout(Duration::from_secs(30));
        if let Some(url) = proxy_url() {
            match reqwest::Proxy::all(url) {
                Ok(proxy) => builder = builder.proxy(proxy),
                Err(e) => log::warn!("proxy {url} not usable, connecting directly: {e:#}"),
            }
        }
        builder.build().expect("rustls reqwest client")
    })
    .clone()
}
