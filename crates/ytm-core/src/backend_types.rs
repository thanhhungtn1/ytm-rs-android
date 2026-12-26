//! Shared plain data types referenced by `ytm.rs` (extracted from `src/backend.rs`).

use std::collections::HashSet;
use std::time::Duration;

use crate::model::{self, Card, Target, Thumb, Track};

pub const LIKE_GAP: Duration = Duration::from_millis(250);

pub struct Collection {
    pub id: String,
    pub is_album: bool,
    pub save_id: Option<String>,
    pub mix: Option<String>,
    pub title: String,
    pub subtitle: String,
    pub artists: Vec<model::Link>,
    pub description: Option<String>,
    pub thumbs: Vec<Thumb>,
    pub tracks: Vec<Track>,
    /// By row, the music video an album row stood for before its song took its place
    /// (`None`: the row wasn't swapped). Its credits link artists the album only names.
    pub album_credit_videos: Vec<Option<String>>,
    pub set_ids: Vec<Option<String>>,
    pub count: Option<u64>,
    pub owned: bool,
    pub sorts: Vec<PlaylistSort>,
    pub suggestions_token: Option<String>,
}

impl Collection {
    /// The video whose credits row `row` (playing `playback_id`) links its artists by: the
    /// music video it stood for, else the song itself. By row, as two rows can play one song.
    pub fn artist_credit_video<'a>(&'a self, row: usize, playback_id: &'a str) -> &'a str {
        self.album_credit_videos.get(row).and_then(Option::as_deref).unwrap_or(playback_id)
    }

    pub fn is_show(&self) -> bool {
        crate::ytm::list_id(&self.id) != self.id
    }

    /// The show this page is of, as an episode names it where a song names its artist.
    pub fn show(&self) -> Option<model::Link> {
        self.is_show().then(|| model::Link { name: self.title.clone(), id: Some(self.id.clone()) })
    }

    pub fn item_count(&self, count: u64) -> String {
        if self.is_show() {
            format!("{count} episodes")
        } else {
            format!("{count} songs")
        }
    }

    pub fn byline(&self) -> String {
        match self.count {
            Some(n) if self.subtitle.is_empty() => self.item_count(n),
            Some(n) => format!("{} • {}", self.subtitle, self.item_count(n)),
            None => self.subtitle.clone(),
        }
    }
}

pub struct PlaylistSort {
    pub name: String,
    pub on: bool,
    pub manual: bool,
    pub actions: serde_json::Value,
}

#[derive(Clone, Debug, PartialEq, Eq)]
pub struct ArtistReleaseSource {
    pub browse_id: String,
    pub params: String,
    pub continuation: Option<String>,
    pub single: bool,
}

pub type ArtistReleasePage = (Vec<Card>, Option<String>);

pub enum ArtistReleaseLoad {
    Ready(ArtistReleaseSource),
    Loading(ArtistReleaseSource),
    Failed(ArtistReleaseSource),
    Exhausted,
}

pub struct ArtistReleaseShelf {
    pub title: String,
    pub cards: Vec<Card>,
    pub load: ArtistReleaseLoad,
}

impl ArtistReleaseShelf {
    pub fn start(&mut self) -> Option<ArtistReleaseSource> {
        let source = match &self.load {
            ArtistReleaseLoad::Ready(source) | ArtistReleaseLoad::Failed(source) => source.clone(),
            _ => return None,
        };
        self.load = ArtistReleaseLoad::Loading(source.clone());
        Some(source)
    }

    pub fn finish(&mut self, page: Option<ArtistReleasePage>, artist: &model::Link) {
        let ArtistReleaseLoad::Loading(source) = &self.load else { return };
        let Some((cards, next)) = page else {
            self.load = ArtistReleaseLoad::Failed(source.clone());
            return;
        };
        let mut seen: HashSet<String> = self
            .cards
            .iter()
            .filter_map(|c| match &c.target {
                Target::Album(id) => Some(id.clone()),
                _ => None,
            })
            .collect();
        self.cards.extend(
            cards
                .into_iter()
                .filter(|c| matches!(&c.target, Target::Album(id) if seen.insert(id.clone())))
                .map(|c| crate::ytm::artist_release_card(c, artist, source.single)),
        );
        self.load = match next {
            Some(next) => ArtistReleaseLoad::Ready(ArtistReleaseSource {
                continuation: Some(next),
                ..source.clone()
            }),
            None => ArtistReleaseLoad::Exhausted,
        };
    }
}

pub struct ArtistPage {
    pub id: String,
    pub name: String,
    pub banner: Vec<Thumb>,
    pub subscribers: Option<u64>,
    pub monthly_audience: Option<u64>,
    pub subscribed: bool,
    pub channel_id: Option<String>,
    pub mix: Option<String>,
    pub asked: std::time::Instant,
    pub description: Option<String>,
    pub top: Vec<Track>,
    pub top_playlist: Option<String>,
    pub releases: Vec<ArtistReleaseShelf>,
    pub videos: Vec<Card>,
    pub library: Vec<Card>,
    pub library_list: Option<String>,
    pub playlists: Vec<Card>,
    pub similar: Vec<Card>,
}
