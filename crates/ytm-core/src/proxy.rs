//! Lightweight HTTP client singleton (rustls-tls) matching desktop `crate::proxy`.

use std::sync::OnceLock;
use std::time::Duration;

pub const CONNECT: Duration = Duration::from_secs(10);

static HTTP: OnceLock<reqwest::Client> = OnceLock::new();
static HTTP_NO_REDIRECTS: OnceLock<reqwest::Client> = OnceLock::new();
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

pub fn in_use() -> bool {
    proxy_url().is_some()
}

pub fn apply(mut builder: reqwest::ClientBuilder) -> reqwest::ClientBuilder {
    if let Some(url) = proxy_url() {
        match reqwest::Proxy::all(url) {
            Ok(proxy) => builder = builder.proxy(proxy),
            Err(e) => log::warn!("proxy {url} not usable, connecting directly: {e:#}"),
        }
    }
    builder
}

pub fn can_switch_exit() -> bool {
    false
}

pub async fn new_circuit(_available: impl AsyncFn(&reqwest::Client) -> bool) -> bool {
    false
}

/// Google's "unusual traffic" check (`google.com/sorry/…`), where it sends an address it
/// flags. Followed without its cookies, it only redirects back and forth until the
/// redirect limit (#1100), so the client stops there and says what it is.
#[derive(Debug)]
pub struct BotCheck;

impl std::fmt::Display for BotCheck {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        f.write_str(crate::tr!("backend-bot-check"))
    }
}

impl std::error::Error for BotCheck {}

/// Whether `u` is Google's bot check (see [`BotCheck`]), on google.com or a country's
/// own Google (google.de, google.co.jp, www.google.com.hk), which some connections get.
fn is_bot_check(u: &url::Url) -> bool {
    let labels: Vec<&str> = u.host_str().unwrap_or_default().split('.').collect();
    let country = |l: &str| l.len() == 2 && l.bytes().all(|b| b.is_ascii_lowercase());
    let google = |suffix: usize| labels.len() > suffix && labels[labels.len() - 1 - suffix] == "google";
    let on_google = match labels.as_slice() {
        [.., "com"] => google(1),
        [.., "com" | "co", cc] if country(cc) && google(2) => true,
        [.., cc] => country(cc) && google(1),
        [] => false,
    };
    on_google && (u.path() == "/sorry" || u.path().starts_with("/sorry/"))
}

/// Whether a request failed at Google's bot check: `e` or what it came from is [`BotCheck`].
pub fn hit_bot_check(e: &(dyn std::error::Error + 'static)) -> bool {
    std::iter::successors(Some(e), |e| e.source()).any(|e| e.is::<BotCheck>())
}

/// reqwest's own redirects (up to 10), except into the bot check.
fn redirects() -> reqwest::redirect::Policy {
    reqwest::redirect::Policy::custom(|a| if is_bot_check(a.url()) { a.error(BotCheck) } else { reqwest::redirect::Policy::default().redirect(a) })
}

pub fn http() -> reqwest::Client {
    HTTP.get_or_init(|| {
        let mut builder = reqwest::Client::builder()
            .connect_timeout(Duration::from_secs(10))
            .timeout(Duration::from_secs(30))
            .redirect(redirects());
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

/// A client that never follows redirects, for the hosted lyrics proxy: the access key is
/// for its own address alone, so it must not be forwarded to wherever a redirect points.
pub fn http_no_redirects() -> reqwest::Client {
    HTTP_NO_REDIRECTS
        .get_or_init(|| {
            let mut builder = reqwest::Client::builder()
                .connect_timeout(Duration::from_secs(10))
                .timeout(Duration::from_secs(30))
                .redirect(reqwest::redirect::Policy::none());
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

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn knows_googles_bot_check() {
        let check = |u: &str| is_bot_check(&url::Url::parse(u).unwrap());
        assert!(check("https://www.google.com/sorry/index?continue=https://music.youtube.com/&q=x"));
        assert!(check("https://google.com/sorry"));
        assert!(check("https://ipv4.google.com/sorry/index"));
        assert!(check("https://www.google.com.hk/sorry/index?continue=https://music.youtube.com/"));
        assert!(check("https://www.google.de/sorry/index"));
        assert!(check("https://www.google.co.jp/sorry/index"));
        assert!(check("https://google.co.uk/sorry"));
        assert!(!check("https://www.google.de/search?q=sorry"));
        assert!(!check("https://google.com.evil.net/sorry/index"));
        assert!(!check("https://google.evil.com/sorry/index"));
        assert!(!check("https://www.google.co.evil/sorry/index"));
        assert!(!check("https://google.example/sorry/index"));
        assert!(!check("https://notgoogle.de/sorry/index"));
        assert!(!check("https://google.de.evil.net/sorry/index"));
        assert!(!check("https://www.google.com/search?q=sorry"));
        assert!(!check("https://www.google.com/sorrynotsorry"));
        assert!(!check("https://music.youtube.com/sorry/index"));
        assert!(!check("https://google.com.example.org/sorry/index"));
        assert!(!check("https://notgoogle.com/sorry/index"));
    }

    async fn serve_once(response: &'static str) -> std::net::SocketAddr {
        use tokio::io::{AsyncReadExt, AsyncWriteExt};
        let listener = tokio::net::TcpListener::bind("127.0.0.1:0").await.unwrap();
        let addr = listener.local_addr().unwrap();
        tokio::spawn(async move {
            let (mut s, _) = listener.accept().await.unwrap();
            let mut buf = [0; 4096];
            let _ = s.read(&mut buf).await;
            let _ = s.write_all(response.as_bytes()).await;
        });
        addr
    }

    #[tokio::test]
    async fn stops_at_the_bot_check() {
        let client = || reqwest::Client::builder().no_proxy().redirect(redirects()).build().unwrap();
        let addr = serve_once("HTTP/1.1 302 Found\r\nLocation: https://www.google.com/sorry/index?continue=https://music.youtube.com/&q=token\r\nContent-Length: 0\r\n\r\n").await;
        let e = client().get(format!("http://{addr}/")).send().await.unwrap_err();
        assert!(hit_bot_check(&e), "{e:?}");

        let end = serve_once("HTTP/1.1 200 OK\r\nContent-Length: 2\r\n\r\nok").await;
        let to_end: &'static str = format!("HTTP/1.1 302 Found\r\nLocation: http://{end}/\r\nContent-Length: 0\r\n\r\n").leak();
        let addr = serve_once(to_end).await;
        let resp = client().get(format!("http://{addr}/")).send().await.unwrap();
        assert_eq!(resp.text().await.unwrap(), "ok");
    }
}
