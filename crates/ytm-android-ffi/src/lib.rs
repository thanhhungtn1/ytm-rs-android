//! UniFFI bindings bridging `ytm-core` to the Kotlin/Compose Android shell.

use std::fmt;
use std::path::PathBuf;
use std::sync::OnceLock;

use ytm_core::lyrics::SyncKind;
use ytm_core::model::{self, Card, Shelf, ShelfKind, Target, Track};
use ytm_core::{CoreEngine, CorePaths};

uniffi::setup_scaffolding!();

static CORE: OnceLock<CoreEngine> = OnceLock::new();

#[derive(Debug, uniffi::Error)]
pub enum AndroidCoreError {
    InitFailed { reason: String },
    NotInitialized,
    RequestFailed { reason: String },
}

impl fmt::Display for AndroidCoreError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            Self::InitFailed { reason } => write!(f, "init failed: {reason}"),
            Self::NotInitialized => write!(f, "ytm-core is not initialized"),
            Self::RequestFailed { reason } => write!(f, "{reason}"),
        }
    }
}

impl std::error::Error for AndroidCoreError {}

#[derive(Clone, Debug, uniffi::Record)]
pub struct AndroidCoreInfo {
    pub core_version: String,
    pub target_arch: String,
    pub data_dir: String,
    pub cache_dir: String,
    pub tokio_ready: bool,
    pub rustls_ready: bool,
}

impl From<ytm_core::CoreInfo> for AndroidCoreInfo {
    fn from(info: ytm_core::CoreInfo) -> Self {
        Self {
            core_version: info.core_version,
            target_arch: info.target_arch,
            data_dir: info.data_dir,
            cache_dir: info.cache_dir,
            tokio_ready: info.tokio_ready,
            rustls_ready: info.rustls_ready,
        }
    }
}

/// Settings › Song info, as the codes YouTube was actually asked with.
#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiContentLocale {
    pub hl: String,
    pub gl: String,
}

impl From<ytm_core::locale::Locale> for FfiContentLocale {
    fn from(locale: ytm_core::locale::Locale) -> Self {
        Self {
            hl: locale.hl.to_owned(),
            gl: locale.gl.to_owned(),
        }
    }
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiContentLanguage {
    pub code: String,
    pub label: String,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiContentCountry {
    pub code: String,
    pub label: String,
}

#[derive(Clone, Debug, uniffi::Enum)]
pub enum FfiTargetKind {
    Song,
    Album,
    Playlist,
    Artist,
    Mood,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiLink {
    pub name: String,
    pub id: Option<String>,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiTrack {
    pub id: String,
    pub title: String,
    pub artists: String,
    /// Every credited artist with its profile when linked; `artists` is the joined line.
    pub artists_detail: Vec<FfiLink>,
    pub artist_id: Option<String>,
    pub album: Option<String>,
    pub album_id: Option<String>,
    pub duration_secs: Option<u32>,
    pub thumb_url: Option<String>,
    pub explicit: bool,
    pub liked: bool,
    pub has_video: bool,
    pub music_video: bool,
    pub stands_for: Option<String>,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiMusicVideo {
    pub video: FfiTrack,
    pub offset_ms: i64,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiCard {
    pub title: String,
    pub subtitle: String,
    pub thumb_url: Option<String>,
    pub target_kind: FfiTargetKind,
    pub target_id: String,
    pub explicit: bool,
    pub is_round: bool,
    pub song_track: Option<FfiTrack>,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiChip {
    pub title: String,
    pub params: Option<String>,
    pub selected: bool,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiShelf {
    pub title: String,
    pub cards: Vec<FfiCard>,
    pub tracks: Vec<FfiTrack>,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiHomeFeed {
    pub chips: Vec<FfiChip>,
    pub shelves: Vec<FfiShelf>,
    pub continuation: Option<String>,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiExploreFeed {
    pub new_releases: Vec<FfiCard>,
    pub charts_songs: Vec<FfiTrack>,
    pub charts_playlists: Vec<FfiCard>,
    pub moods: Vec<FfiChip>,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiSearchResults {
    /// YouTube Music's own Top result for the search, when it answered with one.
    pub top: Option<FfiCard>,
    /// The results are for these words instead (the answer corrected the query).
    pub showing_for: Option<String>,
    /// The results are for the words typed; these may have been meant.
    pub did_you_mean: Option<String>,
    pub songs: Vec<FfiTrack>,
    pub videos: Vec<FfiTrack>,
    pub albums: Vec<FfiCard>,
    pub artists: Vec<FfiCard>,
    pub playlists: Vec<FfiCard>,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiSearchSuggestions {
    pub terms: Vec<String>,
    pub hits: Vec<FfiCard>,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiCollection {
    pub id: String,
    pub is_album: bool,
    pub title: String,
    pub subtitle: String,
    pub description: Option<String>,
    pub thumb_url: Option<String>,
    pub mix_id: Option<String>,
    pub tracks: Vec<FfiTrack>,
    /// By track row, the music video its credits link through (album rows swapped for
    /// their song); empty/`None` means the track itself.
    pub artist_credit_videos: Vec<Option<String>>,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiArtistPage {
    pub id: String,
    pub name: String,
    pub subscribers: Option<u64>,
    pub monthly_audience: Option<u64>,
    pub description: Option<String>,
    pub thumb_url: Option<String>,
    pub mix_id: Option<String>,
    pub top_songs: Vec<FfiTrack>,
    pub shelves: Vec<FfiShelf>,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiLibrary {
    pub playlists: Vec<FfiCard>,
    pub albums: Vec<FfiCard>,
    pub artists: Vec<FfiCard>,
    pub history: Vec<FfiTrack>,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiResolvedStream {
    pub url: String,
    pub user_agent: String,
    pub is_hls: bool,
    pub duration_ms: u64,
    pub loudness_db: Option<f32>,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiResolvedVideoStream {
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

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiLyricsPart {
    pub text: String,
    pub start_ms: i32,
    pub end_ms: i32,
    pub bg: bool,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiLyricsLine {
    pub start_ms: i32,
    pub end_ms: i32,
    pub text: String,
    pub parts: Vec<FfiLyricsPart>,
    pub romanized: Option<String>,
    pub translated: Option<String>,
    pub instrumental: bool,
    pub agent: Option<String>,
}

/// One lyrics source in a manual-search result, ready to save as custom lyrics.
#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiLyricsSourceResult {
    pub provider_key: String,
    pub source_name: String,
    pub sync_kind: String,
    pub lines: Vec<FfiLyricsLine>,
    /// The first sung line, for the picker's preview.
    pub preview: String,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiLyricsResult {
    pub source_name: String,
    pub sync_kind: String,
    pub lines: Vec<FfiLyricsLine>,
    /// A lyrics source failed to answer, so a later look may find more.
    pub incomplete: bool,
    /// These are the user's saved custom lyrics, not an automatic source's.
    pub custom: bool,
    pub provider_key: String,
    /// Every source found, best first (the first is also `lines` above).
    pub sources: Vec<FfiLyricsSourceResult>,
}

#[derive(Clone, Copy, Debug, uniffi::Enum)]
pub enum FfiSongRating {
    Like,
    Dislike,
    Indifferent,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiPlaylistExport {
    pub title: String,
    pub contents: String,
    pub extension: String,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiArtResult {
    pub rgba64x64: Vec<u8>,
    pub accent_argb: u32,
    pub brightness: f32,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiAccountInfo {
    pub name: String,
    pub avatar_url: Option<String>,
    pub signed_in: bool,
}

/// Why Shazam couldn't answer.
#[derive(Clone, Copy, Debug, uniffi::Enum)]
pub enum FfiRecognizeProblem {
    Offline,
    NoAnswer,
    RateLimited,
}

#[derive(Clone, Debug, uniffi::Record)]
pub struct FfiRecognizedSong {
    /// What Shazam heard, when it heard anything.
    pub heard_title: Option<String>,
    pub heard_artist: Option<String>,
    /// A sure YouTube Music match, or else the top search hit, if any.
    pub track: Option<FfiTrack>,
    pub sure: bool,
    pub problem: Option<FfiRecognizeProblem>,
    /// Set with [`FfiRecognizeProblem::RateLimited`].
    pub rate_limited_seconds: Option<u64>,
}

fn core() -> Result<&'static CoreEngine, AndroidCoreError> {
    CORE.get().ok_or(AndroidCoreError::NotInitialized)
}

fn err(e: anyhow::Error) -> AndroidCoreError {
    AndroidCoreError::RequestFailed {
        reason: format!("{e:#}"),
    }
}

fn best_thumb(thumbs: &[model::Thumb], px: u32) -> Option<String> {
    model::pick(thumbs, px).map(|u| model::sized(u, px))
}

fn map_track(t: &Track) -> FfiTrack {
    FfiTrack {
        id: t.id.clone(),
        title: t.title.clone(),
        artists: t.artist_line(),
        artists_detail: t.artists.iter().map(|a| FfiLink { name: a.name.clone(), id: a.id.clone() }).collect(),
        artist_id: t.first_artist_id().map(str::to_owned),
        album: t.album.as_ref().map(|a| a.name.clone()),
        album_id: t.album.as_ref().and_then(|a| a.id.clone()),
        duration_secs: t.duration,
        thumb_url: best_thumb(&t.thumbs, 544),
        explicit: t.explicit,
        liked: false,
        has_video: t.has_video(),
        music_video: t.music_video,
        stands_for: t.stands_for.clone(),
    }
}

fn to_core_track(t: &FfiTrack) -> Track {
    let artists = if t.artists_detail.is_empty() {
        t.artists
            .split(", ")
            .map(str::trim)
            .filter(|name| !name.is_empty())
            .enumerate()
            .map(|(idx, name)| model::Link {
                name: name.to_owned(),
                id: if idx == 0 { t.artist_id.clone() } else { None },
            })
            .collect()
    } else {
        t.artists_detail.iter().map(|a| model::Link { name: a.name.clone(), id: a.id.clone() }).collect()
    };
    let album = t.album.as_ref().map(|name| model::Link {
        name: name.clone(),
        id: t.album_id.clone(),
    });
    let thumbs = t
        .thumb_url
        .as_ref()
        .map(|url| {
            vec![model::Thumb {
                url: url.clone(),
                width: 544,
                height: 544,
            }]
        })
        .unwrap_or_default();
    Track {
        id: t.id.clone(),
        title: t.title.clone(),
        artists,
        album,
        duration: t.duration_secs,
        thumbs,
        explicit: t.explicit,
        music_video: t.music_video,
        video: t.has_video && !t.music_video,
        stands_for: t.stands_for.clone(),
        ..Track::default()
    }
}

fn map_card(c: &Card) -> FfiCard {
    let (target_kind, target_id, song_track, explicit) = match &c.target {
        Target::Song(t) => (FfiTargetKind::Song, t.id.clone(), Some(map_track(t)), t.explicit),
        Target::Album(id) => (FfiTargetKind::Album, id.clone(), None, false),
        Target::Playlist(id) => (FfiTargetKind::Playlist, id.clone(), None, false),
        Target::Artist(id) => (FfiTargetKind::Artist, id.clone(), None, false),
    };
    FfiCard {
        title: c.title.clone(),
        subtitle: c.subtitle.clone(),
        thumb_url: best_thumb(&c.thumbs, 544),
        target_kind,
        target_id,
        explicit,
        is_round: c.round,
        song_track,
    }
}

fn map_shelf(s: &Shelf) -> FfiShelf {
    match &s.kind {
        ShelfKind::Cards(cards) => FfiShelf {
            title: s.title.clone(),
            cards: cards.iter().map(map_card).collect(),
            tracks: Vec::new(),
        },
        ShelfKind::Songs { tracks, .. } => FfiShelf {
            title: s.title.clone(),
            cards: Vec::new(),
            tracks: tracks.iter().map(map_track).collect(),
        },
    }
}

fn init_logging() {
    #[cfg(target_os = "android")]
    {
        static LOG_INIT: std::sync::Once = std::sync::Once::new();
        LOG_INIT.call_once(|| {
            android_logger::init_once(
                android_logger::Config::default()
                    .with_max_level(log::LevelFilter::Info)
                    .with_tag("ytm-rs"),
            );
        });
    }
}

#[uniffi::export]
pub fn init_core(data_dir: String, cache_dir: String) -> Result<AndroidCoreInfo, AndroidCoreError> {
    init_logging();
    if let Some(engine) = CORE.get() {
        return Ok(engine.info().into());
    }
    let paths = CorePaths {
        data_dir: PathBuf::from(data_dir),
        cache_dir: PathBuf::from(cache_dir),
    };
    let engine = CoreEngine::new(paths).map_err(|e| AndroidCoreError::InitFailed {
        reason: format!("{e:#}"),
    })?;
    let engine = CORE.get_or_init(|| engine);
    Ok(engine.info().into())
}

#[uniffi::export]
pub fn core_ping() -> String {
    match CORE.get() {
        Some(engine) => {
            let info = engine.info();
            format!("pong (ytm-core {} / {})", info.core_version, info.target_arch)
        }
        None => "pong (core not initialized)".to_owned(),
    }
}

/// Settings › Song info: pick the language and country by hand. Codes YouTube
/// doesn't list fall back as on desktop; what was applied is returned, so the
/// caller saves and shows the codes actually in use.
#[uniffi::export]
pub fn set_content_locale(hl: Option<String>, gl: Option<String>) -> Result<FfiContentLocale, AndroidCoreError> {
    let c = core()?;
    c.set_locale(ytm_core::locale::Locale::from_codes(hl.as_deref(), gl.as_deref()));
    Ok(c.locale().into())
}

/// Settings › Song info, automatic: the device's language tag and region (its
/// system locale settings, no location permission) instead of always en/US.
#[uniffi::export]
pub fn set_device_content_locale(language_tag: String, country: String) -> Result<FfiContentLocale, AndroidCoreError> {
    let c = core()?;
    c.set_locale(ytm_core::locale::Locale::from_device(Some(&language_tag), Some(&country)));
    Ok(c.locale().into())
}

#[uniffi::export]
pub fn get_content_locale() -> Result<FfiContentLocale, AndroidCoreError> {
    Ok(core()?.locale().into())
}

/// The languages the Song info picker offers, in desktop's order.
#[uniffi::export]
pub fn content_languages() -> Vec<FfiContentLanguage> {
    ytm_core::locale::LANGUAGES
        .iter()
        .map(|l| FfiContentLanguage {
            code: l.0.to_owned(),
            label: ytm_core::locale::language_label(l),
        })
        .collect()
}

/// The countries the Song info picker offers, in desktop's order.
#[uniffi::export]
pub fn content_countries() -> Vec<FfiContentCountry> {
    ytm_core::locale::COUNTRIES
        .iter()
        .map(|c| FfiContentCountry {
            code: c.0.to_owned(),
            label: c.1.to_owned(),
        })
        .collect()
}

#[uniffi::export]
pub fn fetch_home(mood_params: Option<String>) -> Result<FfiHomeFeed, AndroidCoreError> {
    let c = core()?;
    let page = c.runtime().block_on(c.home(mood_params.as_deref())).map_err(err)?;
    Ok(FfiHomeFeed {
        chips: page
            .chips
            .into_iter()
            .map(|ch| FfiChip {
                title: ch.title,
                params: ch.params,
                selected: ch.selected,
            })
            .collect(),
        shelves: page.shelves.iter().map(map_shelf).collect(),
        continuation: page.continuation,
    })
}

#[uniffi::export]
pub fn fetch_home_more(token: String) -> Result<FfiHomeFeed, AndroidCoreError> {
    let c = core()?;
    let page = c.runtime().block_on(c.home_more(&token)).map_err(err)?;
    Ok(FfiHomeFeed {
        chips: Vec::new(),
        shelves: page.shelves.iter().map(map_shelf).collect(),
        continuation: page.continuation,
    })
}

#[uniffi::export]
pub fn fetch_explore() -> Result<FfiExploreFeed, AndroidCoreError> {
    let c = core()?;
    let feed = c.runtime().block_on(c.explore()).map_err(err)?;
    let moods = feed
        .moods
        .into_iter()
        .flat_map(|g| g.moods.into_iter())
        .map(|m| FfiChip {
            title: m.title,
            params: Some(m.params),
            selected: false,
        })
        .collect();
    Ok(FfiExploreFeed {
        new_releases: feed.new_albums.iter().map(map_card).collect(),
        charts_songs: feed.charts_top.iter().map(map_track).collect(),
        charts_playlists: feed.charts_playlists.iter().map(map_card).collect(),
        moods,
    })
}

#[uniffi::export]
pub fn fetch_mood(params: String) -> Result<Vec<FfiShelf>, AndroidCoreError> {
    let c = core()?;
    let page = c.runtime().block_on(c.mood(&params)).map_err(err)?;
    Ok(page.shelves.iter().map(map_shelf).collect())
}

#[uniffi::export]
pub fn search(query: String) -> Result<FfiSearchResults, AndroidCoreError> {
    let c = core()?;
    let res = c.runtime().block_on(c.search(&query)).map_err(err)?;
    let mut playlists: Vec<FfiCard> = res.playlists.iter().map(map_card).collect();
    playlists.extend(res.community.iter().map(map_card));
    let (showing_for, did_you_mean) = match &res.spelling {
        Some(ytm_core::ytm::Spelling::ShowingFor(q)) => (Some(q.clone()), None),
        Some(ytm_core::ytm::Spelling::DidYouMean(q)) => (None, Some(q.clone())),
        None => (None, None),
    };
    Ok(FfiSearchResults {
        top: res.top.as_ref().map(map_card),
        showing_for,
        did_you_mean,
        songs: res.songs.iter().map(map_track).collect(),
        videos: res.videos.iter().map(map_track).collect(),
        albums: res.albums.iter().map(map_card).collect(),
        artists: res.artists.iter().map(map_card).collect(),
        playlists,
    })
}

#[uniffi::export]
pub fn search_suggestions(query: String) -> Result<FfiSearchSuggestions, AndroidCoreError> {
    let c = core()?;
    let (terms, hits) = c.runtime().block_on(c.suggestions(&query)).map_err(err)?;
    Ok(FfiSearchSuggestions {
        terms: terms.into_iter().take(8).map(|s| s.text).collect(),
        hits: hits.iter().map(map_card).collect(),
    })
}

/// Identify a song from little-endian 16-bit mono PCM. Records nothing itself: the caller
/// captures the clip, since Android's microphone needs a runtime permission and a recording
/// API the UI already owns.
#[uniffi::export]
pub fn recognize_song(pcm: Vec<u8>, sample_rate: u32) -> Result<FfiRecognizedSong, AndroidCoreError> {
    let c = core()?;
    let samples: Vec<f32> = pcm.as_chunks::<2>().0.iter().map(|b| i16::from_le_bytes(*b) as f32 / 32768.0).collect();
    let result = c.runtime().block_on(c.recognize_song(&samples, sample_rate)).map_err(err)?;
    let problem = result.problem.map(|p| match p {
        ytm_core::recognize::Problem::Offline => FfiRecognizeProblem::Offline,
        ytm_core::recognize::Problem::NoAnswer => FfiRecognizeProblem::NoAnswer,
        ytm_core::recognize::Problem::RateLimited(_) => FfiRecognizeProblem::RateLimited,
    });
    let rate_limited_seconds = match result.problem {
        Some(ytm_core::recognize::Problem::RateLimited(wait)) => Some(wait.as_secs().max(1)),
        _ => None,
    };
    Ok(FfiRecognizedSong {
        heard_title: result.heard.as_ref().map(|h| h.title.clone()),
        heard_artist: result.heard.as_ref().map(|h| h.artist.clone()),
        track: result.track.as_ref().map(map_track),
        sure: result.sure,
        problem,
        rate_limited_seconds,
    })
}

#[uniffi::export]
pub fn fetch_collection(id: String, is_album: bool) -> Result<FfiCollection, AndroidCoreError> {
    let c = core()?;
    let col = c.runtime().block_on(c.collection(&id, is_album)).map_err(err)?;
    let subtitle = col.byline();
    let artist_credit_videos: Vec<Option<String>> = (0..col.tracks.len()).map(|i| Some(col.artist_credit_video(i, &col.tracks[i].id).to_owned())).collect();
    Ok(FfiCollection {
        id: col.id,
        is_album: col.is_album,
        title: col.title,
        subtitle,
        description: col.description,
        thumb_url: best_thumb(&col.thumbs, 720),
        mix_id: col.mix,
        tracks: col.tracks.iter().map(map_track).collect(),
        artist_credit_videos,
    })
}

#[uniffi::export]
pub fn fetch_artist(id: String) -> Result<FfiArtistPage, AndroidCoreError> {
    let c = core()?;
    let page = c.runtime().block_on(c.artist(&id)).map_err(err)?;
    let mut shelves = Vec::new();
    for rel in &page.releases {
        if !rel.cards.is_empty() {
            shelves.push(FfiShelf {
                title: rel.title.clone(),
                cards: rel.cards.iter().map(map_card).collect(),
                tracks: Vec::new(),
            });
        }
    }
    if !page.playlists.is_empty() {
        shelves.push(FfiShelf {
            title: "Playlists".to_owned(),
            cards: page.playlists.iter().map(map_card).collect(),
            tracks: Vec::new(),
        });
    }
    if !page.similar.is_empty() {
        shelves.push(FfiShelf {
            title: "Fans might also like".to_owned(),
            cards: page.similar.iter().map(map_card).collect(),
            tracks: Vec::new(),
        });
    }
    Ok(FfiArtistPage {
        id: page.id,
        name: page.name,
        subscribers: page.subscribers,
        monthly_audience: page.monthly_audience,
        description: page.description,
        thumb_url: best_thumb(&page.banner, 1080),
        mix_id: page.mix,
        top_songs: page.top.iter().map(map_track).collect(),
        shelves,
    })
}

#[uniffi::export]
pub fn fetch_library() -> Result<FfiLibrary, AndroidCoreError> {
    let c = core()?;
    let lib = c.runtime().block_on(c.library()).map_err(err)?;
    Ok(FfiLibrary {
        playlists: lib.playlists.iter().map(map_card).collect(),
        albums: lib.albums.iter().map(map_card).collect(),
        artists: lib.artists.iter().map(map_card).collect(),
        history: lib.history.iter().map(map_track).collect(),
    })
}

#[uniffi::export]
pub fn fetch_radio(video_id: String, mix_id: Option<String>) -> Result<Vec<FfiTrack>, AndroidCoreError> {
    let c = core()?;
    let tracks = c
        .runtime()
        .block_on(c.radio(&video_id, mix_id.as_deref()))
        .map_err(err)?;
    Ok(tracks.iter().map(map_track).collect())
}

#[uniffi::export]
pub fn resolve_stream(video_id: String) -> Result<FfiResolvedStream, AndroidCoreError> {
    let c = core()?;
    let s = c.runtime().block_on(c.resolve_stream(&video_id)).map_err(err)?;
    Ok(FfiResolvedStream {
        url: s.url,
        user_agent: s.user_agent,
        is_hls: s.is_hls,
        duration_ms: s.duration_ms,
        loudness_db: s.loudness_db,
    })
}

#[uniffi::export]
pub fn resolve_video_stream(video_id: String, max_height: u32) -> Result<FfiResolvedVideoStream, AndroidCoreError> {
    let c = core()?;
    let s = c
        .runtime()
        .block_on(c.resolve_video_stream(&video_id, max_height))
        .map_err(err)?;
    Ok(FfiResolvedVideoStream {
        video_url: s.video_url,
        video_user_agent: s.video_user_agent,
        audio_url: s.audio_url,
        audio_user_agent: s.audio_user_agent,
        is_hls: s.is_hls,
        width: s.width,
        height: s.height,
        duration_ms: s.duration_ms,
        loudness_db: s.loudness_db,
        available_heights: s.available_heights,
    })
}

#[uniffi::export]
pub fn find_music_video(song: FfiTrack) -> Result<Option<FfiMusicVideo>, AndroidCoreError> {
    let c = core()?;
    let core_track = to_core_track(&song);
    let mv = c
        .runtime()
        .block_on(c.find_music_video(&core_track))
        .map_err(err)?;
    Ok(mv.map(|m| FfiMusicVideo {
        video: map_track(&m.video),
        offset_ms: m.offset_ms,
    }))
}

#[uniffi::export]
pub fn find_song_version(video: FfiTrack) -> Result<Option<FfiTrack>, AndroidCoreError> {
    let c = core()?;
    let core_track = to_core_track(&video);
    let song = c
        .runtime()
        .block_on(c.find_song_version(&core_track))
        .map_err(err)?;
    Ok(song.as_ref().map(map_track))
}

fn sync_kind_name(provider: ytm_core::lyrics::Provider) -> String {
    match provider.sync() {
        SyncKind::Syllable => "syllable",
        SyncKind::Word => "word",
        SyncKind::Line => "line",
        SyncKind::Unsynced => "plain",
    }
    .to_owned()
}

fn map_lyrics_lines(lyrics: &ytm_core::lyrics::Lyrics) -> Vec<FfiLyricsLine> {
    lyrics
        .lines
        .iter()
        .map(|l| FfiLyricsLine {
            start_ms: l.start,
            end_ms: l.end(),
            text: l.text.clone(),
            parts: l
                .parts
                .iter()
                .map(|p| FfiLyricsPart {
                    text: p.text.clone(),
                    start_ms: p.start,
                    end_ms: p.start + p.dur,
                    bg: p.bg,
                })
                .collect(),
            romanized: l.romanization.clone(),
            translated: l.translations.first().map(|(_, t)| t.clone()),
            instrumental: l.instrumental,
            agent: l.agent.clone(),
        })
        .collect()
}

fn map_lyrics_source(lyrics: &ytm_core::lyrics::Lyrics) -> FfiLyricsSourceResult {
    FfiLyricsSourceResult {
        provider_key: lyrics.provider.key().to_owned(),
        source_name: lyrics.provider.name().to_owned(),
        sync_kind: sync_kind_name(lyrics.provider),
        preview: lyrics
            .lines
            .iter()
            .find(|l| !l.instrumental && !l.text.trim().is_empty())
            .map(|l| l.text.clone())
            .unwrap_or_default(),
        lines: map_lyrics_lines(lyrics),
    }
}

fn map_lyrics_result(set: &ytm_core::lyrics::LyricsSet, custom: bool) -> Option<FfiLyricsResult> {
    let best = set.sources.first()?;
    Some(FfiLyricsResult {
        source_name: best.provider.name().to_owned(),
        sync_kind: sync_kind_name(best.provider),
        lines: map_lyrics_lines(best),
        incomplete: set.incomplete,
        custom,
        provider_key: best.provider.key().to_owned(),
        sources: set.sources.iter().map(map_lyrics_source).collect(),
    })
}

/// Rebuild a chosen source's lyrics (from a search result or an import) to save as custom.
fn lyrics_from_source(source: &FfiLyricsSourceResult) -> Result<ytm_core::lyrics::Lyrics, AndroidCoreError> {
    let provider = ytm_core::lyrics::Provider::from_pin_key(&source.provider_key)
        .ok_or_else(|| AndroidCoreError::RequestFailed { reason: format!("unknown lyrics source: {}", source.provider_key) })?;
    let lines = source
        .lines
        .iter()
        .map(|l| ytm_core::lyrics::Line {
            start: l.start_ms,
            dur: l.end_ms.saturating_sub(l.start_ms),
            text: l.text.clone(),
            parts: l
                .parts
                .iter()
                .map(|p| ytm_core::lyrics::Part {
                    start: p.start_ms,
                    dur: p.end_ms.saturating_sub(p.start_ms),
                    text: p.text.clone(),
                    bg: p.bg,
                })
                .collect(),
            agent: l.agent.clone(),
            instrumental: l.instrumental,
            translations: l.translated.as_ref().map(|t| (String::new(), t.clone())).into_iter().collect(),
            romanization: l.romanized.clone(),
            timed_roman: vec![],
        })
        .collect();
    ytm_core::lyrics::Lyrics::assembled(provider, lines)
        .ok_or_else(|| AndroidCoreError::RequestFailed { reason: "the chosen lyrics have no lines".to_owned() })
}

#[uniffi::export]
pub fn fetch_lyrics(track: FfiTrack) -> Result<Option<FfiLyricsResult>, AndroidCoreError> {
    let c = core()?;
    let core_track = to_core_track(&track);
    let (set, custom) = c.runtime().block_on(c.fetch_lyrics(&core_track)).map_err(err)?;
    Ok(map_lyrics_result(&set, custom))
}

/// Search every lyrics source with the listener's own metadata (wrong automatic match,
/// or none). Nothing is saved: pick a result with `save_custom_lyrics`.
#[uniffi::export]
pub fn search_manual_lyrics(video_id: String, title: String, artist: String, album: Option<String>, duration_secs: Option<u32>) -> Result<Vec<FfiLyricsSourceResult>, AndroidCoreError> {
    let c = core()?;
    let set = c
        .runtime()
        .block_on(c.search_manual_lyrics(&video_id, &title, &artist, album.as_deref(), duration_secs))
        .map_err(err)?;
    Ok(set.sources.iter().map(map_lyrics_source).collect())
}

/// Save a chosen lyrics source (or an imported file's) as this song's custom lyrics.
#[uniffi::export]
pub fn save_custom_lyrics(video_id: String, source: FfiLyricsSourceResult) -> Result<FfiLyricsResult, AndroidCoreError> {
    let c = core()?;
    let chosen = lyrics_from_source(&source)?;
    let set = c.runtime().block_on(c.save_custom_lyrics(&video_id, chosen)).map_err(err)?;
    map_lyrics_result(&set, true).ok_or_else(|| AndroidCoreError::RequestFailed { reason: "no lyrics to save".to_owned() })
}

/// Parse a user-picked `.lrc`/plain-text file and save it as this song's custom lyrics.
#[uniffi::export]
pub fn import_custom_lyrics(video_id: String, text: String, duration_secs: Option<u32>) -> Result<FfiLyricsResult, AndroidCoreError> {
    // A lyrics file is text, not a payload: refuse anything absurd before parsing.
    const MAX_IMPORT_BYTES: usize = 512 * 1024;
    if text.len() > MAX_IMPORT_BYTES {
        return Err(AndroidCoreError::RequestFailed { reason: "lyrics file is too large".to_owned() });
    }
    let c = core()?;
    let parsed = CoreEngine::import_local_lyrics(&text, duration_secs)
        .ok_or_else(|| AndroidCoreError::RequestFailed { reason: "no lyrics found in that file".to_owned() })?;
    let set = c.runtime().block_on(c.save_custom_lyrics(&video_id, parsed)).map_err(err)?;
    map_lyrics_result(&set, true).ok_or_else(|| AndroidCoreError::RequestFailed { reason: "no lyrics to save".to_owned() })
}

/// Forget this song's custom lyrics and fetch the automatic ones again.
#[uniffi::export]
pub fn clear_custom_lyrics(track: FfiTrack) -> Result<Option<FfiLyricsResult>, AndroidCoreError> {
    let c = core()?;
    let core_track = to_core_track(&track);
    let (set, custom) = c.runtime().block_on(c.clear_custom_lyrics(&core_track)).map_err(err)?;
    Ok(map_lyrics_result(&set, custom))
}

/// Parse a user-typed duration (`mm:ss`, `h:mm:ss`, or seconds); `None` when invalid.
#[uniffi::export]
pub fn parse_lyrics_duration(input: String) -> Option<u32> {
    ytm_core::lyrics::parse_duration_input(&input)
}

/// Make a playlist, optionally starting with these songs. Returns its id.
#[uniffi::export]
pub fn create_playlist(title: String, video_ids: Vec<String>) -> Result<String, AndroidCoreError> {
    let c = core()?;
    c.runtime().block_on(c.create_playlist(&title, &video_ids)).map_err(err)
}

/// The profile an unlinked album credit names, from the song's own credits.
#[uniffi::export]
pub fn resolve_song_artist(video_id: String, name: String) -> Result<Option<String>, AndroidCoreError> {
    let c = core()?;
    c.runtime().block_on(c.song_artist(&video_id, &name)).map_err(err)
}

#[uniffi::export]
pub fn process_cover_art(url: String) -> Result<FfiArtResult, AndroidCoreError> {
    let c = core()?;
    let art = c.runtime().block_on(c.process_cover_art(&url)).map_err(err)?;
    Ok(FfiArtResult {
        rgba64x64: art.rgba,
        accent_argb: art.accent_argb,
        brightness: art.brightness,
    })
}

#[uniffi::export]
pub fn sign_in_with_cookie(cookie: String) -> Result<FfiAccountInfo, AndroidCoreError> {
    let c = core()?;
    let info = c.runtime().block_on(c.sign_in_with_cookie(cookie)).map_err(err)?;
    Ok(FfiAccountInfo {
        name: info.name,
        avatar_url: info.avatar_url,
        signed_in: info.signed_in,
    })
}

#[uniffi::export]
pub fn sign_out() -> Result<(), AndroidCoreError> {
    core()?.sign_out();
    Ok(())
}

#[uniffi::export]
pub fn get_account_info() -> Result<FfiAccountInfo, AndroidCoreError> {
    let c = core()?;
    let info = c.runtime().block_on(c.account_info()).map_err(err)?;
    Ok(FfiAccountInfo {
        name: info.name,
        avatar_url: info.avatar_url,
        signed_in: info.signed_in,
    })
}

#[uniffi::export]
pub fn rate_track(video_id: String, liked: bool) -> Result<(), AndroidCoreError> {
    let c = core()?;
    c.runtime().block_on(c.rate_track(&video_id, liked)).map_err(err)
}

/// The signed-in account's current rating of a song (`None`: signed out or none read).
#[uniffi::export]
pub fn fetch_song_rating(video_id: String) -> Result<Option<FfiSongRating>, AndroidCoreError> {
    let c = core()?;
    let rating = c.runtime().block_on(c.song_rating(&video_id)).map_err(err)?;
    Ok(rating.map(|r| match r {
        ytm_core::ytm::SongRating::Like => FfiSongRating::Like,
        ytm_core::ytm::SongRating::Dislike => FfiSongRating::Dislike,
        ytm_core::ytm::SongRating::Indifferent => FfiSongRating::Indifferent,
    }))
}

/// A playlist's track list rendered as CSV (`csv`) or JSON, whole and in order.
#[uniffi::export]
pub fn export_playlist(id: String, csv: bool) -> Result<FfiPlaylistExport, AndroidCoreError> {
    let c = core()?;
    let format = if csv { ytm_core::playlist_export::Format::Csv } else { ytm_core::playlist_export::Format::Json };
    let (title, contents) = c.runtime().block_on(c.export_playlist(&id, format)).map_err(err)?;
    Ok(FfiPlaylistExport { title, contents, extension: format.extension().to_owned() })
}
