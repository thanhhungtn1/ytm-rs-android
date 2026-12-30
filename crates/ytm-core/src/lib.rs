//! Shared pure-Rust YouTube Music core engine for `ytm-rs` Android targets
//! (Phone, Android TV, and Car Box).

pub mod art;
#[path = "backend_types.rs"]
pub mod backend;
pub mod cache;
pub mod canvas;
pub mod elsewhere;
pub mod heatmap;
pub mod sponsorblock;
pub mod translate;
pub mod innertube;
pub mod japanese;
pub mod jsc;
pub mod link;
pub mod locale;
pub mod lyrics;
pub mod lyrics_cache;
pub mod match_song;
pub mod model;
pub mod playlist_export;
pub mod proxy;
pub mod recognize;
pub mod sources;
pub mod vault;
pub mod webmusic;
pub mod ytm;
pub mod ytmapi;

use std::path::PathBuf;
use std::sync::{Arc, RwLock};
use std::time::{SystemTime, UNIX_EPOCH};

use anyhow::Context;

/// Minimal translation shim for core error messages.
#[macro_export]
macro_rules! tr {
    ("backend-proxy-region") => {
        "YouTube Music is not available in this network region"
    };
    ("backend-region") => {
        "YouTube Music isn't available in this region"
    };
    ("backend-bot-check") => {
        "Google asked for a bot check on this network"
    };
    ("nav-from-library") => {
        "From your library"
    };
    ("backend-channel-account-changed") => {
        "Account changed before channel switch completed"
    };
    ("backend-channel-not-saved") => {
        "Could not save selected channel"
    };
    ("player-lyrics-original-retimed") => {
        "Original (retimed)"
    };
    ($key:expr) => {
        $key
    };
    ($key:expr, $($rest:tt)*) => {
        $key
    };
}

pub(crate) fn unix_ms() -> u64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map_or(0, |d| d.as_millis() as u64)
}

pub(crate) fn unix_secs() -> u64 {
    unix_ms() / 1000
}

#[derive(Clone, Debug, PartialEq, Eq)]
pub struct CorePaths {
    pub data_dir: PathBuf,
    pub cache_dir: PathBuf,
}

#[derive(Clone, Debug, PartialEq, Eq, serde::Serialize, serde::Deserialize)]
pub struct CoreInfo {
    pub core_version: String,
    pub target_arch: String,
    pub data_dir: String,
    pub cache_dir: String,
    pub tokio_ready: bool,
    pub rustls_ready: bool,
}

pub struct ExploreFeed {
    pub new_albums: Vec<model::Card>,
    pub charts_playlists: Vec<model::Card>,
    pub charts_top: Vec<model::Track>,
    pub moods: Vec<ytm::MoodGroup>,
}

#[derive(Clone, Debug)]
pub struct SearchAll {
    /// YouTube Music's own Top result for the search, when it answered with one.
    pub top: Option<model::Card>,
    /// The spelling the search's own answer went by, or offers.
    pub spelling: Option<ytm::Spelling>,
    pub songs: Vec<model::Track>,
    pub videos: Vec<model::Track>,
    pub albums: Vec<model::Card>,
    pub artists: Vec<model::Card>,
    pub playlists: Vec<model::Card>,
    pub community: Vec<model::Card>,
}

#[derive(Clone, Debug)]
pub struct LibraryData {
    pub playlists: Vec<model::Card>,
    pub albums: Vec<model::Card>,
    pub artists: Vec<model::Card>,
    pub history: Vec<model::Track>,
}

#[derive(Clone, Debug)]
pub struct ResolvedStream {
    pub url: String,
    pub user_agent: String,
    pub is_hls: bool,
    pub is_dash: bool,
    pub duration_ms: u64,
    pub loudness_db: Option<f32>,
    pub format_label: Option<String>,
    pub source_name: Option<String>,
}

#[derive(Clone, Debug)]
pub enum LinkResolution {
    Target(model::Target),
    Search(String),
}

#[derive(Clone, Debug)]
pub struct ResolvedVideoStream {
    pub video_url: String,
    pub video_user_agent: String,
    pub audio_url: Option<String>,
    pub audio_user_agent: Option<String>,
    pub is_hls: bool,
    pub width: u32,
    pub height: u32,
    pub duration_ms: u64,
    pub loudness_db: Option<f32>,
    pub available_heights: Vec<u32>,
}

#[derive(Clone, Debug)]
pub struct AccountInfo {
    pub name: String,
    pub avatar_url: Option<String>,
    pub signed_in: bool,
}

/// What "recognize song" made of a clip.
#[derive(Clone, Debug)]
pub struct RecognizedSong {
    /// What Shazam heard, when it heard anything.
    pub heard: Option<recognize::Heard>,
    /// A sure YouTube Music match, or else the top search hit, if any.
    pub track: Option<model::Track>,
    /// Whether `track` is a sure match rather than just the top hit.
    pub sure: bool,
    /// Why Shazam couldn't answer. `None` when it did.
    pub problem: Option<recognize::Problem>,
}

/// One song's play reporting, mirroring desktop `spawn_report_play`: the not-yet-reported
/// stretch (`from`..`at`), the play's start, and the web player's flush schedule.
struct ReportState {
    video_id: String,
    watchtime: ytm::Watchtime,
    from: f64,
    at: f64,
    started: std::time::Instant,
    due: u64,
    flush_at: std::vec::IntoIter<u64>,
    epoch: u64,
}

pub struct CoreEngine {
    paths: CorePaths,
    runtime: tokio::runtime::Runtime,
    http: reqwest::Client,
    api: Arc<ytmapi::Api>,
    solver: Arc<jsc::Solver>,
    lyrics: Arc<lyrics::Client>,
    translate: Arc<translate::Client>,
    premium: RwLock<Option<(u64, bool)>>,
    premium_override: std::sync::atomic::AtomicBool,
    report: std::sync::Mutex<Option<ReportState>>,
}

impl CoreEngine {
    pub fn new(paths: CorePaths) -> anyhow::Result<Self> {
        std::fs::create_dir_all(&paths.data_dir)
            .with_context(|| format!("failed to create data_dir at {}", paths.data_dir.display()))?;
        std::fs::create_dir_all(&paths.cache_dir)
            .with_context(|| format!("failed to create cache_dir at {}", paths.cache_dir.display()))?;

        let runtime = tokio::runtime::Builder::new_multi_thread()
            .worker_threads(2)
            .enable_all()
            .thread_name("ytm-core-tokio")
            .build()
            .context("failed to build tokio runtime")?;

        let http = proxy::http();
        let api = Arc::new(ytmapi::Api::new(&paths.data_dir));
        let solver = Arc::new(jsc::Solver::new(&paths.data_dir));
        let lyrics = Arc::new(lyrics::Client::new(http.clone(), &paths.data_dir));
        let translate = Arc::new(translate::Client::new(http.clone(), &paths.data_dir));

        Ok(Self {
            paths,
            runtime,
            http,
            api,
            solver,
            lyrics,
            translate,
            premium: RwLock::new(None),
            premium_override: std::sync::atomic::AtomicBool::new(false),
            report: std::sync::Mutex::new(None),
        })
    }

    pub fn info(&self) -> CoreInfo {
        let tokio_ready = self.runtime.block_on(async { true });
        CoreInfo {
            core_version: env!("CARGO_PKG_VERSION").to_owned(),
            target_arch: std::env::consts::ARCH.to_owned(),
            data_dir: self.paths.data_dir.to_string_lossy().into_owned(),
            cache_dir: self.paths.cache_dir.to_string_lossy().into_owned(),
            tokio_ready,
            rustls_ready: true,
        }
    }

    pub fn runtime(&self) -> &tokio::runtime::Runtime {
        &self.runtime
    }

    fn signed_in(&self) -> bool {
        self.api.account().is_some()
    }

    pub async fn home(&self, params: Option<&str>) -> anyhow::Result<ytm::HomePage> {
        ytm::home(&self.api, params, self.signed_in(), true).await
    }

    pub async fn home_more(&self, token: &str) -> anyhow::Result<ytm::HomePage> {
        ytm::home_more(&self.api, token, self.signed_in(), true).await
    }

    pub async fn explore(&self) -> anyhow::Result<ExploreFeed> {
        let auth = self.signed_in();
        let (charts, new, moods, preferred) = tokio::join!(
            ytm::charts(&self.api),
            ytm::new_albums(&self.api, auth),
            ytm::moods(&self.api, auth),
            self.preferred_artist_ids(auth),
        );
        let charts = charts.unwrap_or(ytm::Charts {
            top: Vec::new(),
            playlists: Vec::new(),
            artists: Vec::new(),
        });
        Ok(ExploreFeed {
            // New albums by charting or preferred artists, deduped (desktop `popular_new_albums`).
            new_albums: popular_new_albums(&new.unwrap_or_default(), &charts.artists, &preferred),
            charts_playlists: charts.playlists,
            charts_top: charts.top,
            moods: moods.unwrap_or_default(),
        })
    }

    /// Artists the listener's Home suggests (desktop `preferred_artist_ids`): every
    /// linked artist on the account's own shelves and all but Quick picks.
    async fn preferred_artist_ids(&self, auth: bool) -> Vec<String> {
        let mut ids = std::collections::HashSet::new();
        let Ok(home) = ytm::home(&self.api, None, auth, true).await else { return Vec::new() };
        let picks = model::quick_picks(&home.shelves, self.api.locale().hl);
        for (i, shelf) in home.shelves.iter().enumerate() {
            if !shelf.own && picks != Some(i) {
                continue;
            }
            match &shelf.kind {
                model::ShelfKind::Cards(cards) => {
                    for card in cards {
                        ids.extend(card.links.iter().filter_map(|link| link.id.clone()));
                        if let model::Target::Song(track) = &card.target {
                            ids.extend(track.artists.iter().filter_map(|artist| artist.id.clone()));
                        }
                    }
                }
                model::ShelfKind::Songs { tracks, .. } => {
                    for track in tracks {
                        ids.extend(track.artists.iter().filter_map(|artist| artist.id.clone()));
                    }
                }
            }
        }
        ids.into_iter().collect()
    }

    pub async fn mood(&self, params: &str) -> anyhow::Result<ytm::MoodPage> {
        ytm::mood(&self.api, params, self.signed_in()).await
    }

    pub async fn search(&self, query: &str) -> anyhow::Result<SearchAll> {
        let auth = self.signed_in();
        let (lead, songs, videos, albums, artists, playlists, community) = tokio::join!(
            ytm::search_lead(&self.api, query, auth),
            ytm::search_songs(&self.api, query, auth),
            ytm::search_videos(&self.api, query, auth),
            ytm::search_cards(&self.api, query, ytm::Filter::Albums, auth),
            ytm::search_cards(&self.api, query, ytm::Filter::Artists, auth),
            ytm::search_cards(&self.api, query, ytm::Filter::Playlists, auth),
            ytm::search_cards(&self.api, query, ytm::Filter::Community, auth),
        );
        // The search's own answer didn't load: the page is what the searches of each
        // kind found, as it was before the answer led it.
        let lead = lead.inspect_err(|e| log::warn!("the search's own answer didn't load: {e:#}")).unwrap_or_default();
        let top = lead.top;
        let spelling = lead.spelling;
        // A shelf is what the search's own answer ranked of its kind. Where the answer
        // ranked none, the shelf is that kind's own search.
        let albums = if lead.albums.is_empty() { albums.unwrap_or_default() } else { lead.albums };
        let artists = if lead.artists.is_empty() { artists.unwrap_or_default() } else { lead.artists };
        let (playlists, community) = if lead.playlists.is_empty() {
            (playlists.unwrap_or_default(), community.unwrap_or_default())
        } else {
            (lead.playlists, Vec::new())
        };
        Ok(SearchAll {
            top,
            spelling,
            songs: songs?,
            videos: videos.unwrap_or_default(),
            albums,
            artists,
            playlists,
            community,
        })
    }

    pub async fn suggestions(&self, query: &str) -> anyhow::Result<(Vec<ytm::Suggestion>, Vec<model::Card>)> {
        ytm::suggestions(&self.api, query, self.signed_in()).await
    }

    /// Fingerprint `samples` (mono PCM in -1..1) and ask Shazam what it is. A match is then
    /// looked up on YouTube Music by a signed-out search, so it doesn't land in the
    /// account's search history.
    pub async fn recognize_song(&self, samples: &[f32], sample_rate: u32) -> anyhow::Result<RecognizedSong> {
        let heard = match recognize::identify(&self.http, samples, sample_rate).await {
            Ok(heard) => heard,
            Err(problem) => {
                return Ok(RecognizedSong {
                    heard: None,
                    track: None,
                    sure: false,
                    problem: Some(problem),
                });
            }
        };
        let Some(heard) = heard else {
            return Ok(RecognizedSong {
                heard: None,
                track: None,
                sure: false,
                problem: None,
            });
        };
        let (track, sure) = match ytm::recognized_song(&self.api, &heard.title, &heard.artist).await {
            Ok(Ok(track)) => (Some(track), true),
            Ok(Err(top)) => (top, false),
            Err(e) => {
                log::warn!("recognize: YouTube Music search: {e:#}");
                (None, false)
            }
        };
        Ok(RecognizedSong {
            heard: Some(heard),
            track,
            sure,
            problem: None,
        })
    }

    pub async fn collection(&self, id: &str, is_album: bool) -> anyhow::Result<backend::Collection> {
        if is_album {
            ytm::album(&self.api, id).await
        } else {
            ytm::playlist(&self.api, id, self.signed_in(), None).await
        }
    }

    pub async fn artist(&self, id: &str) -> anyhow::Result<backend::ArtistPage> {
        ytm::artist(&self.api, id, self.signed_in()).await
    }

    pub async fn library(&self) -> anyhow::Result<LibraryData> {
        if !self.signed_in() {
            return Ok(LibraryData {
                playlists: Vec::new(),
                albums: Vec::new(),
                artists: Vec::new(),
                history: Vec::new(),
            });
        }
        let (playlists, albums, artists, history) = tokio::join!(
            ytm::saved_playlists(&self.api),
            ytm::saved_albums(&self.api),
            ytm::subscribed_artists(&self.api),
            ytm::history(&self.api),
        );
        Ok(LibraryData {
            playlists: playlists.unwrap_or_default(),
            albums: albums.unwrap_or_default(),
            artists: artists.unwrap_or_default(),
            history: history.unwrap_or_default(),
        })
    }

    pub async fn radio(&self, video_id: &str, mix: Option<&str>) -> anyhow::Result<Vec<model::Track>> {
        ytm::radio(&self.api, video_id, mix, self.signed_in(), 25).await
    }

    pub async fn related(&self, video_id: &str) -> anyhow::Result<Vec<model::Shelf>> {
        ytm::related(&self.api, video_id, self.signed_in()).await
    }

    pub fn set_premium_override(&self, on: bool) {
        self.premium_override
            .store(on, std::sync::atomic::Ordering::Relaxed);
        *self.premium.write().unwrap() = None;
    }

    async fn has_premium(&self, session: &webmusic::Session) -> bool {
        if self.premium_override.load(std::sync::atomic::Ordering::Relaxed) {
            return true;
        }
        let epoch = self.api.epoch();
        if let Some((e, is_prem)) = *self.premium.read().unwrap()
            && e == epoch
        {
            return is_prem;
        }
        let is_prem = match session.premium(&self.http).await {
            Ok(Some(from)) => {
                log::info!("account has Premium (detected via {from:?})");
                true
            }
            Ok(None) => false,
            Err(e) => {
                log::warn!("Premium check failed: {e:#}");
                false
            }
        };
        *self.premium.write().unwrap() = Some((epoch, is_prem));
        is_prem
    }

    pub async fn resolve_stream(&self, video_id: &str) -> anyhow::Result<ResolvedStream> {
        let mut signed_in_not_premium = false;
        let mut errs: Vec<anyhow::Error> = Vec::new();

        // 1. Signed-in webmusic path (Premium 256kbps / RSS feeds / age-restricted)
        if let Some(session) = self.api.account() {
            if self.has_premium(&session).await {
                match session
                    .audio_stream(&self.http, &self.solver, video_id, innertube::Want::Play)
                    .await
                {
                    Ok(webmusic::Audio::YouTube(s)) => {
                        return Ok(ResolvedStream {
                            url: s.url,
                            user_agent: webmusic::UA.to_owned(),
                            is_hls: false,
                            is_dash: false,
                            duration_ms: s.duration_ms,
                            loudness_db: s.loudness_db,
                            format_label: Some(format_stream_label(s.opus, s.bitrate, s.size, s.duration_ms, true)),
                            source_name: None,
                        });
                    }
                    Ok(webmusic::Audio::Feed(f)) => {
                        return Ok(ResolvedStream {
                            url: f.url,
                            user_agent: webmusic::UA.to_owned(),
                            is_hls: false,
                            is_dash: false,
                            duration_ms: f.duration_ms,
                            loudness_db: None,
                            format_label: Some("Podcast".to_owned()),
                            source_name: None,
                        });
                    }
                    Err(e) => {
                        log::warn!("webmusic stream failed for {video_id}, falling back: {e:#}");
                        errs.push(e);
                    }
                }
            } else {
                signed_in_not_premium = true;
            }
        }

        // 2. visionOS direct AAC/Opus
        let vd = self.api.visitor_data(false).await?;
        match innertube::audio_stream(&self.http, video_id, &vd, innertube::Want::Play).await {
            Ok(s) => {
                return Ok(ResolvedStream {
                    url: s.url,
                    user_agent: innertube::UA.to_owned(),
                    is_hls: false,
                    is_dash: false,
                    duration_ms: s.duration_ms,
                    loudness_db: s.loudness_db,
                    format_label: Some(format_stream_label(s.opus, s.bitrate, s.size, s.duration_ms, false)),
                    source_name: None,
                });
            }
            Err(e) => errs.push(e),
        }

        // 3. iOS Producer fallback
        match innertube::ios_producer_audio_stream(&self.http, video_id, &vd).await {
            Ok(s) => {
                return Ok(ResolvedStream {
                    url: s.url,
                    user_agent: innertube::IOS_PRODUCER_UA.to_owned(),
                    is_hls: false,
                    is_dash: false,
                    duration_ms: s.duration_ms,
                    loudness_db: s.loudness_db,
                    format_label: Some(format_stream_label(s.opus, s.bitrate, s.size, s.duration_ms, false)),
                    source_name: None,
                });
            }
            Err(e) => errs.push(e),
        }

        // 4. HLS manifest fallback (fresh visitor data if needed)
        match self.hls_stream(video_id, Some(&vd)).await {
            Ok(stream) => return Ok(stream),
            Err(e) => errs.push(e),
        }

        if signed_in_not_premium
            && ytm::upload_entity(video_id).is_some()
            && errs.iter().any(stream_unavailable)
        {
            anyhow::bail!("Uploaded songs require YouTube Music Premium");
        }
        Err(errs.pop().unwrap_or_else(|| anyhow::anyhow!("no playable audio stream for {video_id}")))
    }

    /// The song's AAC stream as HLS segments, which keep playing where YouTube cuts
    /// a progressive URL off after its first MiB (a PO token experiment on some
    /// networks). `vd`: visitor data already fetched for this resolution, if any.
    async fn hls_stream(&self, video_id: &str, vd: Option<&str>) -> anyhow::Result<ResolvedStream> {
        let vd = match vd {
            Some(vd) => vd.to_owned(),
            None => self.api.visitor_data(false).await?,
        };
        let (url, duration_ms, loudness_db) = match innertube::hls_manifest(&self.http, video_id, &vd).await {
            Ok(found) => found,
            Err(_) => {
                let fresh_vd = self.api.visitor_data(true).await?;
                innertube::hls_manifest(&self.http, video_id, &fresh_vd).await?
            }
        };
        Ok(ResolvedStream {
            url,
            user_agent: innertube::UA.to_owned(),
            is_hls: true,
            is_dash: false,
            duration_ms,
            loudness_db,
            format_label: Some("AAC · HLS · YouTube Music".to_owned()),
            source_name: None,
        })
    }

    /// Force the HLS audio rendition for `video_id`, used when a progressive stream
    /// URL is refused partway through playback.
    pub async fn resolve_hls_stream(&self, video_id: &str) -> anyhow::Result<ResolvedStream> {
        self.hls_stream(video_id, None).await
    }

    pub fn set_audio_sources(&self, list: Vec<sources::UserSource>, allow_downloads: bool) {
        sources::set_list(list);
        sources::set_downloads(allow_downloads);
    }

    pub async fn check_audio_source(&self, pasted: &str) -> Result<sources::UserSource, sources::AddError> {
        sources::check(pasted).await
    }

    pub async fn test_audio_source(&self, url: &str) -> Result<(), sources::AddError> {
        sources::test(url).await
    }

    #[allow(clippy::too_many_arguments)]
    pub async fn resolve_stream_for_track(
        &self,
        video_id: &str,
        title: &str,
        artists: &[String],
        duration_secs: Option<u32>,
        has_video: bool,
        for_download: bool,
        skip_custom_sources: bool,
        prefer_hls: bool,
    ) -> anyhow::Result<ResolvedStream> {
        let artists_clean: Vec<String> = artists
            .iter()
            .map(|a| a.trim().to_owned())
            .filter(|a| !a.is_empty())
            .collect();
        let title_clean = title.trim();
        let uploaded_or_show = ytm::uploaded(video_id) || ytm::is_show(video_id);
        let use_custom = !skip_custom_sources
            && !has_video
            && !uploaded_or_show
            && !title_clean.is_empty()
            && !artists_clean.is_empty()
            && sources::enabled()
            && (!for_download || sources::downloads());
        if use_custom {
            let purpose = if for_download {
                sources::Purpose::Download
            } else {
                sources::Purpose::Play
            };
            if let Some(found) = sources::find_but(
                title_clean,
                &artists_clean,
                duration_secs.filter(|&d| d > 0),
                purpose,
                |_| false,
                Some(video_id),
            )
            .await
            {
                return Ok(ResolvedStream {
                    url: found.url.clone(),
                    user_agent: concat!("ytm-rs/", env!("CARGO_PKG_VERSION")).to_owned(),
                    is_hls: false,
                    is_dash: found.dash,
                    duration_ms: found.duration.map(|d| u64::from(d) * 1000).unwrap_or(0),
                    loudness_db: None,
                    format_label: Some(sources::format_found_label(&found)),
                    source_name: Some(found.source.clone()),
                });
            }
        }
        if prefer_hls {
            match self.resolve_hls_stream(video_id).await {
                Ok(stream) => return Ok(stream),
                // An age-restricted, Premium-only or upload song may have no anonymous
                // HLS rendition: the signed-in progressive path can still play it.
                Err(e) => log::warn!("HLS stream failed for {video_id}, falling back to progressive: {e:#}"),
            }
        }
        self.resolve_stream(video_id).await
    }

    pub async fn resolve_video_stream(&self, video_id: &str, max_height: u32) -> anyhow::Result<ResolvedVideoStream> {
        self.resolve_video_stream_inner(video_id, max_height, false).await
    }

    pub async fn resolve_video_hls_stream(&self, video_id: &str, max_height: u32) -> anyhow::Result<ResolvedVideoStream> {
        self.resolve_video_stream_inner(video_id, max_height, true).await
    }

    async fn resolve_video_stream_inner(&self, video_id: &str, max_height: u32, force_hls: bool) -> anyhow::Result<ResolvedVideoStream> {
        let vd = self.api.visitor_data(false).await?;
        let vf = match innertube::video_formats(&self.http, video_id, &vd).await {
            Ok(v) => v,
            Err(_) => {
                let fresh_vd = self.api.visitor_data(true).await?;
                innertube::video_formats(&self.http, video_id, &fresh_vd).await?
            }
        };

        let mut available_heights: Vec<u32> = vf
            .variants
            .iter()
            .map(|v| v.height)
            .chain(vf.hls_heights.iter().copied())
            .collect();
        available_heights.sort_unstable_by(|a, b| b.cmp(a));
        available_heights.dedup();

        let cap = if max_height == 0 { 1080 } else { max_height };
        let picked = vf
            .variants
            .iter()
            .find(|v| v.height <= cap)
            .or_else(|| vf.variants.last());
        let picked_h = picked.map_or(0, |v| v.height);

        let best_hls_h = vf
            .hls_heights
            .iter()
            .copied()
            .find(|&h| h <= cap)
            .or_else(|| vf.hls_heights.last().copied())
            .unwrap_or(0);

        // Prefer HLS when available for Auto or any height it covers (avoids googlevideo progressive
        // throttling/1 MiB cutoff and enables native ABR), unless an explicit higher adaptive variant is needed.
        let prefer_hls = force_hls || should_prefer_hls(max_height, vf.hls_master_url.is_some(), best_hls_h, picked_h);
        if !prefer_hls
            && let Some(vs) = picked
            && let Some(resolved) = self.build_adaptive_video_stream(video_id, vs, &vf, &available_heights).await
        {
            return Ok(resolved);
        }

        if let Some(hls_url) = vf.hls_master_url {
            let h = if best_hls_h > 0 { best_hls_h } else { 720 };
            return Ok(ResolvedVideoStream {
                video_url: hls_url,
                video_user_agent: innertube::UA.to_owned(),
                audio_url: None,
                audio_user_agent: None,
                is_hls: true,
                width: h * 16 / 9,
                height: h,
                duration_ms: vf.duration_ms,
                loudness_db: vf.loudness_db,
                available_heights,
            });
        }

        if force_hls {
            anyhow::bail!("no HLS video stream available for {video_id}");
        }

        if let Some(vs) = picked
            && let Some(resolved) = self.build_adaptive_video_stream(video_id, vs, &vf, &available_heights).await
        {
            return Ok(resolved);
        }

        anyhow::bail!("no playable video stream available for {video_id}")
    }

    async fn build_adaptive_video_stream(
        &self,
        video_id: &str,
        vs: &innertube::VideoVariant,
        vf: &innertube::VideoFormats,
        available_heights: &[u32],
    ) -> Option<ResolvedVideoStream> {
        let (audio_url, audio_user_agent, audio_duration_ms, audio_loudness_db) = match &vf.audio {
            Some(a) => (a.url.clone(), innertube::UA.to_owned(), a.duration_ms, a.loudness_db),
            None => match self.resolve_stream(video_id).await {
                Ok(a) if !a.is_hls => (a.url, a.user_agent, a.duration_ms, a.loudness_db),
                _ => return None,
            },
        };
        Some(ResolvedVideoStream {
            video_url: vs.url.clone(),
            video_user_agent: innertube::UA.to_owned(),
            audio_url: Some(audio_url),
            audio_user_agent: Some(audio_user_agent),
            is_hls: false,
            width: vs.width,
            height: vs.height,
            duration_ms: audio_duration_ms.max(vf.duration_ms),
            loudness_db: audio_loudness_db.or(vf.loudness_db),
            available_heights: available_heights.to_vec(),
        })
    }

    /// Resolve a song's official music video (YouTube's `stands_for` link, Premium pair, or strict search).
    pub async fn find_music_video(&self, song: &model::Track) -> anyhow::Result<Option<ytm::MusicVideo>> {
        if let Some(id) = &song.stands_for {
            let video = model::Track {
                id: id.clone(),
                video: true,
                stands_for: None,
                ..song.clone()
            };
            return Ok(Some(ytm::MusicVideo { video, offset_ms: 0 }));
        }
        let premium = match self.api.account() {
            Some(session) => self.has_premium(&session).await,
            None => false,
        };
        if premium && let Ok(found) = ytm::paired_video(&self.api, &song.id).await {
            return Ok(found);
        }
        let found = ytm::searched_video(&self.api, song).await?;
        Ok(found.map(|video| ytm::MusicVideo { video, offset_ms: 0 }))
    }

    /// Resolve the song version of a music video (Premium pair or searched song).
    pub async fn find_song_version(&self, video: &model::Track) -> anyhow::Result<Option<model::Track>> {
        let premium = match self.api.account() {
            Some(session) => self.has_premium(&session).await,
            None => false,
        };
        if premium && let Ok(found) = ytm::paired_song(&self.api, &video.id).await {
            return Ok(found);
        }
        ytm::searched_song(&self.api, video, false).await
    }

    /// A song's lyrics and whether they are user-saved custom lyrics: saved ones win
    /// over every automatic source.
    pub async fn fetch_lyrics(&self, track: &model::Track) -> anyhow::Result<(lyrics::LyricsSet, bool)> {
        let custom = tokio::task::spawn_blocking({
            let (store, id) = (self.lyrics.clone(), track.id.clone());
            move || store.load_custom(&id)
        })
        .await
        .ok()
        .flatten();
        if let Some(custom_set) = custom
            && !custom_set.sources.is_empty()
        {
            return Ok((custom_set, true));
        }
        let (bare_song, main_artist) = ytm::lyrics_names(track);
        let artist_line = track.artist_line();
        let query = lyrics::Query {
            video_id: &track.id,
            song: &track.title,
            artist: &artist_line,
            album: track.album.as_ref().map(|a| a.name.as_str()),
            duration: track.duration,
            bare_song: &bare_song,
            main_artist: &main_artist,
        };
        let api = self.api.clone();
        let vid = track.id.clone();
        let song_ms = track.duration.unwrap_or(0).saturating_mul(1000).min(i32::MAX as u32) as i32;
        let yt = async move { ytm::lyrics(&api, &vid, song_ms).await };
        Ok((self.lyrics.fetch(&query, yt).await?, false))
    }

    /// Lyrics from a manual search with user-supplied metadata (the Search lyrics dialog).
    pub async fn search_manual_lyrics(&self, video_id: &str, title: &str, artist: &str, album: Option<&str>, duration: Option<u32>) -> anyhow::Result<lyrics::LyricsSet> {
        self.lyrics.search_manual(video_id, title, artist, album, duration).await
    }

    /// Save user-chosen lyrics for a song.
    pub async fn save_custom_lyrics(&self, video_id: &str, chosen: lyrics::Lyrics) -> anyhow::Result<lyrics::LyricsSet> {
        let set = lyrics::LyricsSet { sources: vec![chosen], incomplete: false };
        let store = self.lyrics.clone();
        let id = video_id.to_owned();
        let saved = set.clone();
        tokio::task::spawn_blocking(move || store.save_custom(&id, &saved))
            .await
            .context("custom lyrics save task failed")??;
        self.lyrics.invalidate_recent(video_id);
        Ok(set)
    }

    /// Clear saved custom lyrics for a song and fetch automatic ones again.
    pub async fn clear_custom_lyrics(&self, track: &model::Track) -> anyhow::Result<(lyrics::LyricsSet, bool)> {
        let store = self.lyrics.clone();
        let id = track.id.clone();
        tokio::task::spawn_blocking(move || store.clear_custom(&id))
            .await
            .context("custom lyrics clear task failed")??;
        self.lyrics.invalidate_recent(&track.id);
        self.fetch_lyrics(track).await
    }

    /// Parse a user-supplied `.lrc`/plain-text file's contents into lyrics for a song.
    /// Pure parsing, bounded by the caller's size cap; nothing is saved yet.
    pub fn import_local_lyrics(text: &str, duration: Option<u32>) -> Option<lyrics::Lyrics> {
        let song_ms = duration.unwrap_or(0).saturating_mul(1000).min(i32::MAX as u32) as i32;
        lyrics::from_local_file(text, song_ms)
    }

    /// Make a playlist (from the New playlist dialog), optionally starting with songs.
    pub async fn create_playlist(&self, title: &str, video_ids: &[String]) -> anyhow::Result<String> {
        if video_ids.is_empty() {
            ytm::create_playlist(&self.api, title, None).await
        } else {
            ytm::create_playlist_with(&self.api, title, video_ids).await
        }
    }

    /// The profile an unlinked album credit names, from the song's own byline.
    pub async fn song_artist(&self, video_id: &str, name: &str) -> anyhow::Result<Option<String>> {
        ytm::song_artist(&self.api, video_id, name, self.signed_in()).await
    }

    pub async fn process_cover_art(&self, url: &str) -> anyhow::Result<art::ArtPayload> {
        art::fetch_and_process(&self.http, url).await
    }

    pub async fn sign_in_with_cookie(&self, cookie: String) -> anyhow::Result<AccountInfo> {
        let session = webmusic::Session::new(cookie, 0, None);
        session.save(&self.paths.data_dir);
        self.api.sign_in(session);
        *self.premium.write().unwrap() = None;
        // Library toggles and pins are the account's: another account's must not show.
        ytm::forget_library_toggles();
        ytm::forget_speed_dial();
        *self.report.lock().unwrap_or_else(|e| e.into_inner()) = None;
        self.account_info().await
    }

    pub fn sign_out(&self) {
        self.api.sign_out();
        webmusic::Session::remove(&self.paths.data_dir);
        *self.premium.write().unwrap() = None;
        ytm::forget_library_toggles();
        ytm::forget_speed_dial();
        *self.report.lock().unwrap_or_else(|e| e.into_inner()) = None;
    }

    /// Settings › Song info: the language and country titles and names come in.
    pub fn set_locale(&self, locale: locale::Locale) {
        self.api.set_locale(locale);
    }

    pub fn locale(&self) -> locale::Locale {
        self.api.locale()
    }

    pub async fn account_info(&self) -> anyhow::Result<AccountInfo> {
        if !self.signed_in() {
            return Ok(AccountInfo {
                name: String::new(),
                avatar_url: None,
                signed_in: false,
            });
        }
        match ytm::account(&self.api).await {
            Ok((name, avatar_url)) => Ok(AccountInfo {
                name: name.unwrap_or_else(|| "Signed in".to_owned()),
                avatar_url,
                signed_in: true,
            }),
            Err(e) => {
                if ytmapi::session_refused(&e) {
                    self.sign_out();
                    Ok(AccountInfo {
                        name: String::new(),
                        avatar_url: None,
                        signed_in: false,
                    })
                } else {
                    Err(e)
                }
            }
        }
    }

    pub async fn rate_track(&self, video_id: &str, liked: bool) -> anyhow::Result<()> {
        let epoch = self.api.epoch();
        ytm::set_like(&self.api, video_id, liked).await?;
        if !liked {
            // Its other half's like goes with it, as desktop's Unlike does.
            let _ = ytm::remove_other_half_like(&self.api, video_id, epoch, &std::collections::HashSet::new()).await;
        }
        Ok(())
    }

    /// Dislike a song (desktop `Req::Dislike`).
    pub async fn dislike_track(&self, video_id: &str) -> anyhow::Result<()> {
        ytm::dislike(&self.api, video_id).await
    }

    /// Take a rating away entirely (desktop `Req::RemoveRating`).
    pub async fn remove_rating(&self, video_id: &str) -> anyhow::Result<()> {
        ytm::set_like(&self.api, video_id, false).await
    }

    /// The signed-in account's current rating of a song (`None`: signed out, or the
    /// answer carried none). Lets a resumed song show its heart state from its fetched
    /// rating, as desktop #939 does, instead of always starting unliked.
    pub async fn song_rating(&self, video_id: &str) -> anyhow::Result<Option<ytm::SongRating>> {
        if !self.signed_in() {
            return Ok(None);
        }
        ytm::song_rating(&self.api, video_id).await
    }

    /// A playlist's track list rendered in the given format, whole and in order.
    /// Returns the playlist's title and the rendered contents.
    pub async fn export_playlist(&self, id: &str, format: playlist_export::Format) -> anyhow::Result<(String, String)> {
        let auth = self.signed_in();
        let epoch = self.api.epoch();
        let playlist = playlist_export::fetch(&self.api, id, auth, epoch).await?;
        let title = playlist.title.clone();
        let contents = match format {
            playlist_export::Format::Csv => String::from_utf8_lossy(&playlist_export::render_csv(&playlist)?).into_owned(),
            playlist_export::Format::Json => playlist_export::render_json(&playlist)?,
        };
        Ok((title, contents))
    }

    // ------------------------------------------------------------ play reporting

    /// Tell YouTube this song started playing, and arm watchtime reporting for it
    /// (desktop `spawn_report_play`). A previous song's reporting is flushed first.
    pub async fn begin_play_report(&self, video_id: &str) -> anyhow::Result<()> {
        self.end_play_report_inner(None).await;
        // The player request needs the current signatureTimestamp, or YouTube leaves
        // out the stats URL. Without a solver answer, try anyway as desktop does.
        let sts = self.solver.player(&self.http, jsc::Script::Web).await.map(|p| p.sts).ok();
        let watchtime = ytm::report_play(&self.api, video_id, sts).await?;
        let due = watchtime.flush_at.first().copied().unwrap_or(watchtime.flush_every);
        let flush_at: Vec<u64> = watchtime.flush_at.iter().skip(1).copied().collect();
        *self.report.lock().unwrap_or_else(|e| e.into_inner()) = Some(ReportState {
            video_id: video_id.to_owned(),
            watchtime,
            from: 0.0,
            at: 0.0,
            started: std::time::Instant::now(),
            due,
            flush_at: flush_at.into_iter(),
            epoch: self.api.epoch(),
        });
        Ok(())
    }

    /// One tick of the playing song's position (seconds): flushes the heard stretch on
    /// the web player's schedule (10/20/30 s, then every `flush_every`), as desktop does.
    pub async fn report_tick(&self, video_id: &str, position_secs: f64) {
        let mut state = {
            let mut guard = self.report.lock().unwrap_or_else(|e| e.into_inner());
            match guard.take() {
                Some(s) if s.video_id == video_id => Some(s),
                other => {
                    *guard = other;
                    None
                }
            }
        };
        let Some(s) = state.as_mut() else { return };
        // A seek starts a new stretch.
        if position_secs < s.at || position_secs > s.at + 5.0 {
            s.from = position_secs;
        }
        s.at = position_secs;
        let elapsed = s.started.elapsed().as_secs();
        if elapsed < s.due {
            return;
        }
        if self.api.epoch() != s.epoch {
            // The account or channel changed: stop reporting this play.
            return;
        }
        let (from, at, due_next) = (s.from, s.at, s.flush_at.next().unwrap_or(s.due + s.watchtime.flush_every));
        let w = &s.watchtime;
        if at > from {
            if let Err(e) = ytm::report_watchtime(&self.api, w, from, at, elapsed as f64, false).await {
                log::warn!("couldn't report listening time of {video_id}: {e:#}");
            }
            s.from = at;
        }
        s.due = due_next;
        let mut guard = self.report.lock().unwrap_or_else(|e| e.into_inner());
        if guard.is_none() {
            *guard = state.take();
        }
    }

    /// Flush the last stretch of a play (`last`), as desktop does when a song ends or
    /// is left. `video_id`: only that song's play, when given.
    pub async fn end_play_report(&self, video_id: &str) {
        self.end_play_report_inner(Some(video_id)).await;
    }

    async fn end_play_report_inner(&self, only: Option<&str>) {
        let state = {
            let mut guard = self.report.lock().unwrap_or_else(|e| e.into_inner());
            match guard.take() {
                Some(s) if only.is_none_or(|id| s.video_id == id) => Some(s),
                other => {
                    *guard = other;
                    None
                }
            }
        };
        let Some(s) = state else { return };
        if self.api.epoch() != s.epoch {
            return;
        }
        if s.at > s.from {
            let elapsed = s.started.elapsed().as_secs_f64();
            if let Err(e) = ytm::report_watchtime(&self.api, &s.watchtime, s.from, s.at, elapsed, true).await {
                log::warn!("couldn't report listening time of {}: {e:#}", s.video_id);
            }
        }
    }

    // ------------------------------------------------------------ library & account

    /// Subscribe or unsubscribe a channel (desktop `Req::Subscribe`).
    pub async fn set_subscribed(&self, channel_id: &str, on: bool) -> anyhow::Result<()> {
        ytm::set_subscribed(&self.api, channel_id, on).await
    }

    /// Save a playlist/album to the library, or take it back out (desktop `Req::SaveToLibrary`).
    pub async fn save_collection(&self, playlist_id: &str, save: bool) -> anyhow::Result<()> {
        ytm::save_collection(&self.api, playlist_id, save).await
    }

    /// Save a song to the library, or take it back out.
    pub async fn save_song(&self, video_id: &str, save: bool) -> anyhow::Result<()> {
        ytm::save_song(&self.api, video_id, save).await
    }

    /// Whether a song is saved to the library, as the last list that carried it said.
    pub fn song_saved(&self, video_id: &str) -> Option<bool> {
        ytm::in_library(video_id)
    }

    /// The channels the account can act as, its own first (desktop `Req::Channels`).
    pub async fn channels(&self) -> anyhow::Result<Vec<ytm::Channel>> {
        ytm::channels(&self.api).await
    }

    /// Act as another of the account's channels (`None`: its own), as desktop's switch does.
    pub fn switch_channel(&self, page_id: Option<String>) -> anyhow::Result<()> {
        let epoch = self.api.epoch();
        self.api.switch_channel(page_id, epoch)?;
        *self.premium.write().unwrap() = None;
        ytm::forget_library_toggles();
        ytm::forget_speed_dial();
        *self.report.lock().unwrap_or_else(|e| e.into_inner()) = None;
        Ok(())
    }

    /// The queue last played on another device (desktop `Req::ServerQueue`, Premium).
    pub async fn server_queue(&self) -> anyhow::Result<Option<ytm::ServerQueue>> {
        ytm::server_queue(&self.api).await
    }

    /// Whether `kind` (`song`/`album`/`playlist`/`artist`) item `id` is on the Speed dial.
    pub fn speed_dial_pinned(&self, kind: &str, id: &str) -> Option<bool> {
        ytm::speed_dial(&speed_dial_target(kind, id))
    }

    /// Pin or unpin an item on the Speed dial (desktop `Req::SpeedDial`).
    pub async fn set_speed_dial(&self, kind: &str, id: &str, pinned: bool) -> anyhow::Result<()> {
        ytm::set_speed_dial(&self.api, &speed_dial_target(kind, id), pinned).await
    }

    /// Restricted Mode: YouTube leaves out explicit songs and what else it finds mature.
    pub fn set_restricted(&self, on: bool) {
        self.api.set_restricted(on);
    }

    /// Podcast shows and episodes are offered at all (Settings › Show podcasts).
    pub fn set_podcasts(&self, on: bool) {
        ytm::set_podcasts(on);
    }

    pub fn podcasts_on(&self) -> bool {
        ytm::podcasts()
    }

    /// The podcast shows the account follows.
    pub async fn saved_podcasts(&self) -> anyhow::Result<Vec<model::Card>> {
        ytm::saved_podcasts(&self.api).await
    }

    /// The account's uploaded songs (Library › Uploads).
    pub async fn uploads(&self) -> anyhow::Result<Vec<model::Track>> {
        ytm::uploads(&self.api).await
    }

    pub async fn delete_upload(&self, entity: &str) -> anyhow::Result<()> {
        ytm::delete_upload(&self.api, entity).await
    }

    /// Upload an audio file to the account's uploads (Library › Uploads › Add).
    /// The caller copies the picked file somewhere the core can read it first.
    pub async fn upload_file(&self, path: &str) -> anyhow::Result<()> {
        let session = self.api.account().ok_or_else(|| anyhow::anyhow!("sign in to upload music"))?;
        session.upload(&self.http, std::path::Path::new(path)).await
    }

    // ------------------------------------------------------------ playlists

    /// Add songs to a playlist. `mode`: `skip` (only missing ones), `add` (all, even
    /// duplicates) or `ask` (nothing when any is already there). Returns whether they went in.
    pub async fn add_to_playlist(&self, playlist_id: &str, video_ids: &[String], mode: &str) -> anyhow::Result<bool> {
        let duplicates = match mode {
            "add" => ytm::Duplicates::Add,
            "ask" => ytm::Duplicates::Ask,
            _ => ytm::Duplicates::Skip,
        };
        ytm::add_videos(&self.api, playlist_id, video_ids, duplicates).await
    }

    /// The playlists (ids) that already contain this song.
    pub async fn playlists_with(&self, video_id: &str) -> anyhow::Result<Vec<String>> {
        Ok(ytm::playlists_with(&self.api, video_id).await?.into_iter().collect())
    }

    pub async fn edit_playlist(&self, id: &str, title: &str, description: &str, privacy: Option<&str>) -> anyhow::Result<()> {
        ytm::edit_playlist(&self.api, id, title, description, privacy).await
    }

    /// Upload a picture (already a square JPEG) and make it the playlist's cover.
    pub async fn set_playlist_cover_jpeg(&self, id: &str, jpeg: Vec<u8>) -> anyhow::Result<()> {
        let session = self.api.account().ok_or_else(|| anyhow::anyhow!("sign in to change the picture"))?;
        let blob = session.upload_playlist_cover(&self.http, id, jpeg).await?;
        ytm::set_playlist_cover(&self.api, id, &blob).await
    }

    pub async fn remove_playlist_cover(&self, id: &str) -> anyhow::Result<()> {
        ytm::remove_playlist_cover(&self.api, id).await
    }

    /// Take entries out: `(videoId, setVideoId)` pairs (empty set id: by video id).
    pub async fn remove_from_playlist(&self, playlist_id: &str, items: &[(String, String)]) -> anyhow::Result<()> {
        ytm::remove_videos(&self.api, playlist_id, items).await
    }

    /// Move an entry to just before `before` (or to the end when `None`).
    pub async fn move_in_playlist(&self, playlist_id: &str, set_id: &str, before: Option<&str>) -> anyhow::Result<()> {
        ytm::move_video(&self.api, playlist_id, set_id, before).await
    }

    /// Apply one of the playlist's own sort orders (its menu's `actions`, as JSON).
    pub async fn sort_playlist(&self, id: &str, actions_json: &str) -> anyhow::Result<()> {
        let actions: serde_json::Value = serde_json::from_str(actions_json).context("sort actions are not JSON")?;
        ytm::sort_playlist(&self.api, id, actions).await
    }

    pub async fn delete_playlist(&self, id: &str) -> anyhow::Result<()> {
        ytm::delete_playlist(&self.api, id).await
    }

    /// A playlist's collaboration state (desktop `Req::Collaboration`).
    pub async fn collaboration(&self, playlist_id: &str) -> anyhow::Result<ytm::Collaboration> {
        ytm::collaboration(&self.api, playlist_id).await
    }

    pub async fn set_collaboration_on(&self, playlist_id: &str, on: bool) -> anyhow::Result<()> {
        let c = ytm::collaboration(&self.api, playlist_id).await?;
        ytm::set_collaboration(&self.api, &c, ytm::CollabChange::Collaborate(on)).await
    }

    pub async fn set_collaboration_allow(&self, playlist_id: &str, allow: bool) -> anyhow::Result<()> {
        let c = ytm::collaboration(&self.api, playlist_id).await?;
        ytm::set_collaboration(&self.api, &c, ytm::CollabChange::AllowNew(allow)).await
    }

    // ------------------------------------------------------------ pages & search

    /// The page or search a shared/opened link stands for (YouTube Music + Spotify/Apple/Shazam/TikTok).
    pub async fn resolve_link(&self, url: &str) -> anyhow::Result<Option<LinkResolution>> {
        match link::parse(url) {
            Some(link::Link::Elsewhere(item)) => {
                let found = elsewhere::find(&self.api, &item, self.signed_in()).await?;
                Ok(found.map(|res| match res {
                    elsewhere::ResolvedLink::Song(track) => LinkResolution::Target(model::Target::Song(track)),
                    elsewhere::ResolvedLink::Page(target) => LinkResolution::Target(target),
                    elsewhere::ResolvedLink::Search(q) => LinkResolution::Search(q),
                    elsewhere::ResolvedLink::Transfer(id) => LinkResolution::Search(id),
                }))
            }
            Some(link::Link::Page(target)) => Ok(Some(LinkResolution::Target(target))),
            Some(link::Link::Song { id, .. }) => Ok(ytm::song(&self.api, &id, self.signed_in())
                .await?
                .map(|t| LinkResolution::Target(model::Target::Song(t)))),
            Some(link::Link::Resolve(u)) => Ok(ytm::resolve(&self.api, &u).await?.map(LinkResolution::Target)),
            Some(link::Link::SpotifyPlaylist(_)) => Ok(None),
            None => Ok(ytm::resolve(&self.api, url).await?.map(LinkResolution::Target)),
        }
    }

    pub async fn playlist_suggestions(&self, token: &str, refresh: bool) -> anyhow::Result<ytm::SuggestedSongs> {
        ytm::playlist_suggestions(&self.api, token, refresh).await
    }

    pub async fn public_like_count(&self, video_id: &str) -> anyhow::Result<Option<u64>> {
        heatmap::fetch(&self.http, video_id).await.map(|info| info.likes)
    }

    /// The day a video was uploaded, as days since 1970-01-01.
    pub async fn upload_date(&self, video_id: &str) -> anyhow::Result<Option<i64>> {
        innertube::upload_date(&self.http, video_id).await
    }

    /// How many times YouTube Music counts a song as played.
    pub async fn song_plays(&self, track: &model::Track) -> anyhow::Result<Option<u64>> {
        ytm::song_plays(&self.api, track).await
    }

    /// A song's credits, as "View song credits" shows them (empty for videos/uploads).
    pub async fn song_credits(&self, video_id: &str) -> anyhow::Result<Vec<ytm::Credit>> {
        ytm::credits(&self.api, video_id).await
    }

    /// A song's comments as raw JSON (the first page, with its continuation inside).
    pub async fn comments_json(&self, video_id: &str) -> anyhow::Result<Option<String>> {
        Ok(ytm::comments(&self.api, video_id, self.signed_in()).await?.map(|v| v.to_string()))
    }

    /// One more page of a song's comments, by its continuation token, as raw JSON
    /// (desktop `Req::CommentsPage`: the `next` continuation, as the web player asks).
    pub async fn comments_page_json(&self, token: &str) -> anyhow::Result<Option<String>> {
        let v = self.api.call("next", serde_json::json!({ "continuation": token }), self.signed_in()).await?;
        Ok(Some(v.to_string()))
    }

    /// Act on a comment (like, reply, post): the endpoint and body the comment carried.
    pub async fn comment_action(&self, endpoint: &str, body_json: &str) -> anyhow::Result<String> {
        let body: serde_json::Value = serde_json::from_str(body_json).context("comment action body is not JSON")?;
        Ok(self.api.call_signed_in(endpoint, body).await?.to_string())
    }

    /// The next page of a filtered song/video search, by its continuation token.
    pub async fn search_more(&self, token: &str) -> anyhow::Result<ytm::SearchPage> {
        ytm::search_more(&self.api, token, self.signed_in()).await
    }

    /// The first page of songs/videos for a filtered search, with its next token.
    pub async fn search_tracks_page(&self, query: &str, videos: bool) -> anyhow::Result<ytm::SearchPage> {
        if videos {
            ytm::search_videos_page(&self.api, query, self.signed_in()).await
        } else {
            ytm::search_songs_page(&self.api, query, self.signed_in()).await
        }
    }

    /// Every card of one kind a search for `query` finds (Show all for a card shelf).
    pub async fn search_cards_all(&self, query: &str, kind: &str) -> anyhow::Result<Vec<model::Card>> {
        let filter = match kind {
            "albums" => ytm::Filter::Albums,
            "artists" => ytm::Filter::Artists,
            "playlists" => ytm::Filter::Playlists,
            "podcasts" => ytm::Filter::Podcasts,
            _ => ytm::Filter::Community,
        };
        ytm::search_cards(&self.api, query, filter, self.signed_in()).await
    }

    /// Search only the library or only the uploads (`scope`: `library`/`uploads`).
    pub async fn search_in(&self, query: &str, scope: &str) -> anyhow::Result<ytm::ScopedResults> {
        let scope = match scope {
            "uploads" => ytm::Scope::Uploads,
            _ => ytm::Scope::Library,
        };
        ytm::search_in(&self.api, query, scope).await
    }

    /// The next page of an artist page's release shelf.
    pub async fn artist_releases(&self, source: &backend::ArtistReleaseSource) -> anyhow::Result<backend::ArtistReleasePage> {
        ytm::artist_releases(&self.api, source, self.signed_in()).await
    }

    // ------------------------------------------------------------ extras

    /// SponsorBlock's parts of a video to skip (music videos; album songs have none).
    pub async fn segments(&self, video_id: &str) -> anyhow::Result<Vec<sponsorblock::Segment>> {
        sponsorblock::segments(&self.http, video_id).await
    }

    /// The animated-cover clip for a song, when Apple Music has one (nothing asked
    /// unless the caller turned animated covers on).
    pub async fn canvas_clip(&self, track: &model::Track) -> Option<String> {
        canvas::find(&self.http, &self.paths.data_dir, track).await
    }

    /// Romanization and translation for lyric lines (desktop `Req::LyricsExtras`).
    /// `fallback_target`: used when the lyrics turn out to already be in `target` despite
    /// missing or wrong provider metadata. `detect`: the detected source language matters
    /// to the caller (the listener skips some languages).
    #[allow(clippy::too_many_arguments)]
    pub async fn lyrics_extras(&self, cache_key: &str, lines: Vec<String>, lang: Option<&str>, target: &str, fallback_target: Option<&str>, roman: bool, translate: bool, detect: bool) -> Option<(String, translate::Extras)> {
        self.translate.extras(cache_key, &lines, lang, target, fallback_target, roman, translate, detect).await
    }
}

fn format_stream_label(opus: bool, bitrate_bps: Option<u64>, size: u64, duration_ms: u64, premium: bool) -> String {
    let codec = if opus { "Opus" } else { "AAC" };
    let origin = if premium { "Premium" } else { "YouTube Music" };
    let kbps = bitrate_bps
        .map(|b| (b + 500) / 1000)
        .or_else(|| (size > 0 && duration_ms > 0).then(|| (size * 8) / duration_ms))
        .filter(|&k| k > 0);
    match kbps {
        Some(k) => format!("{codec} · {k} kbps · {origin}"),
        None => format!("{codec} · {origin}"),
    }
}

fn stream_unavailable(e: &anyhow::Error) -> bool {
    e.downcast_ref::<innertube::Refused>().is_some_and(|r| {
        matches!(r.status.as_str(), "UNPLAYABLE" | "ERROR")
            && (r.reason.contains("not available") || r.reason.contains("unavailable"))
    }) || e.chain().any(|c| {
        let m = c.to_string();
        m.contains("Video unavailable")
            || m.contains("This video is not available")
            || m.contains("This video is unavailable")
    })
}

/// New albums by charting or preferred artists, deduped, at most 16 (desktop
/// `popular_new_albums` in `src/backend.rs`).
fn popular_new_albums(albums: &[model::Card], ranked_artists: &[String], preferred_artists: &[String]) -> Vec<model::Card> {
    let chart_ids: std::collections::HashSet<&str> = ranked_artists.iter().chain(preferred_artists).map(String::as_str).collect();
    let mut seen = std::collections::HashSet::new();
    albums
        .iter()
        .filter(|album| album.links.iter().any(|a| a.id.as_deref().is_some_and(|id| chart_ids.contains(id))))
        .filter(|album| {
            seen.insert(match &album.target {
                model::Target::Album(id) => id.as_str(),
                _ => album.title.as_str(),
            })
        })
        .take(16)
        .cloned()
        .collect()
}

fn speed_dial_target(kind: &str, id: &str) -> model::Target {
    match kind {
        "album" => model::Target::Album(id.to_owned()),
        "playlist" => model::Target::Playlist(id.to_owned()),
        "artist" => model::Target::Artist(id.to_owned()),
        _ => model::Target::Song(model::Track { id: id.to_owned(), ..Default::default() }),
    }
}

/// Normalization gain in dB for a stream YouTube measured [loudness_db] dB from its
/// -14 LUFS target: Loud aims 3 dB above, Normal at target, Quiet 5 dB under, boosting at
/// most 6 dB (desktop `Normalize`, `src/audio.rs`).
pub fn normalization_gain_db(loudness_db: f32, level: &str) -> f32 {
    let offset = match level {
        "loud" => 3.0,
        "quiet" => -5.0,
        _ => 0.0,
    };
    (offset - loudness_db).min(6.0)
}

fn should_prefer_hls(max_height: u32, has_hls: bool, best_hls_h: u32, picked_h: u32) -> bool {
    has_hls && (max_height == 0 || picked_h == 0 || best_hls_h >= picked_h)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn core_engine_initializes_and_reports_info() {
        let base = std::env::temp_dir().join(format!("ytm-core-test-{}", std::process::id()));
        let paths = CorePaths {
            data_dir: base.join("data"),
            cache_dir: base.join("cache"),
        };
        let engine = CoreEngine::new(paths.clone()).expect("CoreEngine::new should succeed");
        let info = engine.info();
        assert_eq!(info.core_version, env!("CARGO_PKG_VERSION"));
        assert_eq!(info.target_arch, std::env::consts::ARCH);
        assert!(info.tokio_ready);
        assert!(info.rustls_ready);
        assert!(paths.data_dir.is_dir());
        assert!(paths.cache_dir.is_dir());
        let _ = std::fs::remove_dir_all(&base);
    }

    #[test]
    fn find_music_video_uses_stands_for_without_network() {
        let base = std::env::temp_dir().join(format!("ytm-core-mv-test-{}", std::process::id()));
        let paths = CorePaths {
            data_dir: base.join("data"),
            cache_dir: base.join("cache"),
        };
        let engine = CoreEngine::new(paths).expect("CoreEngine::new should succeed");
        let song = model::Track {
            id: "song123".to_owned(),
            title: "Test Song".to_owned(),
            stands_for: Some("vid999".to_owned()),
            ..model::Track::default()
        };
        let mv = engine
            .runtime()
            .block_on(engine.find_music_video(&song))
            .expect("find_music_video should succeed")
            .expect("stands_for should produce a MusicVideo");
        assert_eq!(mv.video.id, "vid999");
        assert!(mv.video.video);
        assert_eq!(mv.offset_ms, 0);
        let _ = std::fs::remove_dir_all(&base);
    }

    #[test]
    fn should_prefer_hls_picks_hls_for_auto_and_covered_heights() {
        // Auto (0) always prefers HLS when present
        assert!(should_prefer_hls(0, true, 720, 1080));
        assert!(should_prefer_hls(0, true, 0, 1080));
        // Explicit quality covered by HLS prefers HLS
        assert!(should_prefer_hls(720, true, 720, 720));
        assert!(should_prefer_hls(1080, true, 1080, 1080));
        // Explicit 2160p when HLS tops out at 1080p uses adaptive
        assert!(!should_prefer_hls(2160, true, 1080, 2160));
        // No HLS falls back to adaptive
        assert!(!should_prefer_hls(0, false, 0, 1080));
    }

    #[test]
    fn popular_new_albums_keeps_charting_and_preferred_deduped() {
        let album = |id: &str, artist: &str| model::Card {
            title: format!("Album {id}"),
            subtitle: String::new(),
            thumbs: vec![],
            target: model::Target::Album(id.into()),
            round: false,
            links: vec![model::Link { name: artist.into(), id: Some(artist.into()) }],
            album: None,
        };
        let albums = vec![
            album("b1", "charted"),
            album("b2", "stranger"),
            album("b1", "charted"), // duplicate id
            album("b3", "preferred"),
        ];
        let kept = popular_new_albums(&albums, &["charted".into()], &["preferred".into()]);
        assert_eq!(kept.iter().map(|c| c.title.as_str()).collect::<Vec<_>>(), ["Album b1", "Album b3"]);
        // Nobody ranked or preferred: nothing is "popular" (as desktop shows it).
        assert!(popular_new_albums(&albums, &[], &[]).is_empty());
    }

    #[test]
    fn normalization_gain_matches_desktop_levels() {
        // Loudness is dB from YouTube's -14 LUFS target; Loud +3, Normal 0, Quiet -5,
        // boosting at most 6 dB (desktop `Normalize` in src/audio.rs).
        assert!((normalization_gain_db(7.29, "normal") + 7.29).abs() < 1e-4);
        assert!((normalization_gain_db(-4.0, "normal") - 4.0).abs() < 1e-4);
        assert_eq!(normalization_gain_db(-15.0, "normal"), 6.0);
        assert!((normalization_gain_db(-4.0, "quiet") + 1.0).abs() < 1e-4);
        assert!((normalization_gain_db(7.29, "quiet") + 12.29).abs() < 1e-4);
        assert!((normalization_gain_db(6.5, "loud") + 3.5).abs() < 1e-4);
        assert!((normalization_gain_db(1.0, "loud") - 2.0).abs() < 1e-4);
        assert_eq!(normalization_gain_db(-5.0, "loud"), 6.0);
    }
}
