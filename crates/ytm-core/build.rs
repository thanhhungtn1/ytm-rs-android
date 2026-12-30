fn main() {
    println!("cargo:rerun-if-env-changed=LYRICS_PROXY_KEY");
    println!("cargo:rerun-if-env-changed=YTM_RELEASE_BUILD");
    let key = std::env::var_os("LYRICS_PROXY_KEY").unwrap_or_default().to_string_lossy().trim().to_owned();
    // The hosted proxy only accepts keys of this shape. The value stays out of the build log.
    let valid = (32..=128).contains(&key.len()) && key.bytes().all(|b| b.is_ascii_alphanumeric() || b == b'_' || b == b'-');
    assert!(key.is_empty() || valid, "LYRICS_PROXY_KEY isn't a key: it takes 32 to 128 letters, digits, - and _");
    let out = if key.is_empty() { "None".to_owned() } else { masked(&key) };
    let out_dir = std::env::var("OUT_DIR").expect("OUT_DIR is set for build scripts");
    std::fs::write(std::path::Path::new(&out_dir).join("lyrics_key.rs"), out).expect("write lyrics_key.rs");
}

/// `text` XORed with random bytes made for this build, as `Some((masked, pad))`, so the key
/// isn't a plain string in the binary. `RandomState` is seeded from the OS.
fn masked(text: &str) -> String {
    use std::hash::{BuildHasher, RandomState};
    let seed = RandomState::new();
    let pad: Vec<u8> = (0..text.len()).map(|i| seed.hash_one(i) as u8).collect();
    let masked: Vec<u8> = text.bytes().zip(&pad).map(|(a, b)| a ^ b).collect();
    format!("Some((&{masked:?}, &{pad:?}))")
}
