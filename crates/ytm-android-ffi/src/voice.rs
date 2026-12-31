use std::fs;
use std::sync::{LazyLock, Mutex};

use crate::AndroidCoreError;

const SAMPLE_RATES: [u32; 3] = [16_000, 44_100, 48_000];
const TARGET_SAMPLE_RATE: u32 = 16_000;
const MAX_CLIP_SECONDS: u64 = 10;

#[derive(Clone, Debug, uniffi::Record)]
pub struct VoiceLanguageGuess {
    pub language_code: String,
    pub probability: f32,
}

struct LoadedPack {
    pack_path: String,
    vad_path: String,
    models: tinyasr::Models,
}

struct LoadedLid {
    lid_path: String,
    vad_path: String,
    model: tinyasr::lid::Model,
}

#[derive(Default)]
struct VoiceCache {
    pack: Option<LoadedPack>,
    lid: Option<LoadedLid>,
}

static VOICE_CACHE: LazyLock<Mutex<VoiceCache>> =
    LazyLock::new(|| Mutex::new(VoiceCache::default()));

fn request_failed(reason: impl Into<String>) -> AndroidCoreError {
    AndroidCoreError::RequestFailed {
        reason: reason.into(),
    }
}

fn voice_threads() -> usize {
    std::thread::available_parallelism()
        .map(|n| n.get())
        .unwrap_or(1)
        .min(4)
}

fn load_pack(pack_path: &str, vad_path: &str) -> Result<tinyasr::Models, String> {
    let mut models = tinyasr::Models::load_file(pack_path, vad_path).map_err(str::to_owned)?;
    models.set_threads(voice_threads());
    Ok(models)
}

fn load_lid(lid_path: &str, vad_path: &str) -> Result<tinyasr::lid::Model, String> {
    let mut model = tinyasr::lid::Model::from_file(lid_path).map_err(str::to_owned)?;
    let vad = fs::read(vad_path).map_err(|e| format!("vad file: {e}"))?;
    model.set_vad(&vad).map_err(str::to_owned)?;
    model.set_threads(voice_threads());
    Ok(model)
}

fn with_pack<R>(
    pack_path: &str,
    vad_path: &str,
    f: impl FnOnce(&tinyasr::Models) -> Result<R, String>,
) -> Result<R, AndroidCoreError> {
    let mut cache = VOICE_CACHE
        .lock()
        .map_err(|_| request_failed("voice model cache is unavailable"))?;
    let reload = cache.pack.as_ref().is_none_or(|pack| {
        pack.pack_path != pack_path || pack.vad_path != vad_path
    });
    if reload {
        let models = load_pack(pack_path, vad_path).map_err(request_failed)?;
        cache.pack = Some(LoadedPack {
            pack_path: pack_path.to_owned(),
            vad_path: vad_path.to_owned(),
            models,
        });
    }
    let Some(pack) = cache.pack.as_ref() else {
        return Err(request_failed("voice model cache is missing the pack"));
    };
    f(&pack.models).map_err(request_failed)
}

fn with_lid<R>(
    lid_path: &str,
    vad_path: &str,
    f: impl FnOnce(&tinyasr::lid::Model) -> Result<R, String>,
) -> Result<R, AndroidCoreError> {
    let mut cache = VOICE_CACHE
        .lock()
        .map_err(|_| request_failed("voice model cache is unavailable"))?;
    let reload = cache
        .lid
        .as_ref()
        .is_none_or(|lid| lid.lid_path != lid_path || lid.vad_path != vad_path);
    if reload {
        let model = load_lid(lid_path, vad_path).map_err(request_failed)?;
        cache.lid = Some(LoadedLid {
            lid_path: lid_path.to_owned(),
            vad_path: vad_path.to_owned(),
            model,
        });
    }
    let Some(lid) = cache.lid.as_ref() else {
        return Err(request_failed("voice model cache is missing language detection"));
    };
    f(&lid.model).map_err(request_failed)
}

fn decode_pcm16_le(bytes: &[u8]) -> Result<Vec<f32>, &'static str> {
    if bytes.is_empty() || !bytes.len().is_multiple_of(2) {
        return Err("audio clip must be non-empty 16-bit PCM");
    }
    Ok(bytes
        .as_chunks::<2>()
        .0
        .iter()
        .map(|c| f32::from(i16::from_le_bytes(*c)) / 32768.0)
        .collect())
}

fn prepare_clip(pcm_le: &[u8], sample_rate: u32) -> Result<Vec<f32>, &'static str> {
    if !SAMPLE_RATES.contains(&sample_rate) {
        return Err("unsupported sample rate");
    }
    let samples = decode_pcm16_le(pcm_le)?;
    if samples.len() as u64 > u64::from(sample_rate) * MAX_CLIP_SECONDS {
        return Err("audio clip is longer than 10 seconds");
    }
    if sample_rate == TARGET_SAMPLE_RATE {
        return Ok(samples);
    }
    let audio = tinyasr::lid::resample(&samples, sample_rate, TARGET_SAMPLE_RATE);
    if audio.is_empty() {
        return Err("could not resample audio clip");
    }
    Ok(audio)
}

fn join_words(words: &[tinyasr::Word]) -> String {
    let mut out = String::new();
    for word in words {
        if !out.is_empty() && !word.join {
            out.push(' ');
        }
        out.push_str(&word.text);
    }
    out.trim_end().to_owned()
}

#[uniffi::export]
pub fn preload_voice_model(pack_path: String, vad_path: String) {
    let Ok(mut cache) = VOICE_CACHE.lock() else {
        return;
    };
    let reload = cache.pack.as_ref().is_none_or(|pack| {
        pack.pack_path != pack_path || pack.vad_path != vad_path
    });
    if reload && let Ok(models) = load_pack(&pack_path, &vad_path) {
        cache.pack = Some(LoadedPack {
            pack_path,
            vad_path,
            models,
        });
    }
}

#[uniffi::export]
pub fn preload_voice_language_id(lid_path: String, vad_path: String) {
    let Ok(mut cache) = VOICE_CACHE.lock() else {
        return;
    };
    let reload = cache
        .lid
        .as_ref()
        .is_none_or(|lid| lid.lid_path != lid_path || lid.vad_path != vad_path);
    if reload && let Ok(model) = load_lid(&lid_path, &vad_path) {
        cache.lid = Some(LoadedLid {
            lid_path,
            vad_path,
            model,
        });
    }
}

#[uniffi::export]
pub fn release_voice_models() {
    let Ok(mut cache) = VOICE_CACHE.lock() else {
        return;
    };
    cache.pack = None;
    cache.lid = None;
}

#[uniffi::export]
pub fn detect_voice_language(
    pcm_le: Vec<u8>,
    sample_rate: u32,
    lid_path: String,
    vad_path: String,
    candidates: Vec<String>,
) -> Result<Option<VoiceLanguageGuess>, AndroidCoreError> {
    if candidates.is_empty() {
        return Err(request_failed("no candidate languages"));
    }
    let audio = prepare_clip(pcm_le.as_slice(), sample_rate).map_err(request_failed)?;
    with_lid(&lid_path, &vad_path, |lid| {
        let refs: Vec<&str> = candidates.iter().map(String::as_str).collect();
        Ok(lid
            .detect(&audio, &refs)
            .map(|(language_code, probability)| VoiceLanguageGuess {
                language_code,
                probability,
            }))
    })
}

#[uniffi::export]
pub fn transcribe_voice_query(
    pcm_le: Vec<u8>,
    sample_rate: u32,
    pack_path: String,
    vad_path: String,
    language_code: String,
    beam: u32,
) -> Result<String, AndroidCoreError> {
    let audio = prepare_clip(pcm_le.as_slice(), sample_rate).map_err(request_failed)?;
    let beam = beam.max(1) as usize;
    with_pack(&pack_path, &vad_path, |models| {
        let mut transcription = tinyasr::Transcription::new(models, &language_code, beam)?;
        transcription.push(&audio);
        transcription.finish();
        let mut words = Vec::new();
        for piece in transcription {
            words.extend(piece);
        }
        Ok(join_words(&words))
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    fn word(text: &str, join: bool) -> tinyasr::Word {
        tinyasr::Word { text: text.into(), start: 0.0, end: 0.0, join }
    }

    #[test]
    fn decode_pcm16_le_rejects_empty_and_odd_lengths() {
        assert!(decode_pcm16_le(&[]).is_err());
        assert!(decode_pcm16_le(&[0, 0, 1]).is_err());
    }

    #[test]
    fn decode_pcm16_le_scales_signed_samples() {
        let v = decode_pcm16_le(&[0x00, 0x80, 0xff, 0x7f, 0x00, 0xc0]).unwrap();
        assert_eq!(v[0], -1.0);
        assert!((v[1] - 32767.0 / 32768.0).abs() < 1e-6);
        assert_eq!(v[2], -0.5);
    }

    #[test]
    fn prepare_clip_rejects_unsupported_rates_and_long_clips() {
        assert!(prepare_clip(&[0; 4], 8_000).is_err());
        let too_long = vec![0u8; 2 * 16_000 * 10 + 2];
        assert!(prepare_clip(&too_long, 16_000).is_err());
        let ten_seconds = vec![0u8; 2 * 16_000 * 10];
        assert_eq!(prepare_clip(&ten_seconds, 16_000).unwrap().len(), 16_000 * 10);
    }

    #[test]
    fn prepare_clip_resamples_48k_to_16k() {
        let three_seconds = vec![0u8; 2 * 48_000 * 3];
        let out = prepare_clip(&three_seconds, 48_000).unwrap();
        assert_eq!(out.len(), 16_000 * 3);
    }

    #[test]
    fn join_words_respects_the_join_flag() {
        assert_eq!(join_words(&[]), "");
        assert_eq!(join_words(&[word("Hello", false), word(",", true), word("world", false)]), "Hello, world");
        assert_eq!(join_words(&[word("你", false), word("好", true)]), "你好");
    }
}
