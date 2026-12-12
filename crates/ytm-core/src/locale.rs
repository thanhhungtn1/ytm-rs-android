//! The language (`hl`) and country (`gl`) YouTube is asked to answer in: the titles,
//! names and labels of songs, artists and albums. Not the app's own text (`i18n`).

/// What every request carrying a context asks for. Copy, so it's read without a lock held.
#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub struct Locale {
    pub hl: &'static str,
    pub gl: &'static str,
}

/// The default, and what the requests whose answers are matched as English text keep.
pub const ENGLISH: Locale = Locale { hl: "en", gl: "US" };

impl Default for Locale {
    fn default() -> Self {
        ENGLISH
    }
}

impl Locale {
    /// From saved codes; one YouTube doesn't list falls back to the default.
    pub fn from_codes(hl: Option<&str>, gl: Option<&str>) -> Self {
        Self {
            hl: hl.and_then(language).map_or(ENGLISH.hl, |l| l.0),
            gl: gl.and_then(country).map_or(ENGLISH.gl, |c| c.0),
        }
    }

    /// From a device's language tag and region (Android's default locale), for the
    /// first run before anything is picked by hand: the variant YouTube lists for
    /// that tag (`en-GB`, `fr-CA`, `es-419`), else its base language (`vi-VN` asks
    /// in `vi`), else English. The region is one YouTube lists, else the tag's,
    /// else the US. Each side falls back on its own, so an unsupported language
    /// still gets its country and the other way round.
    pub fn from_device(language_tag: Option<&str>, country_code: Option<&str>) -> Self {
        let mut parts = language_tag.unwrap_or_default().split(['-', '_']).filter(|p| !p.is_empty());
        let lang = parts.next().unwrap_or_default().to_ascii_lowercase();
        let (mut region, mut script) = (String::new(), String::new());
        for part in parts {
            if part.len() == 4 && part.chars().all(|c| c.is_ascii_alphabetic()) {
                script = part.to_ascii_lowercase();
            } else if region.is_empty() {
                region = part.to_ascii_uppercase();
            }
        }
        // Legacy ISO codes Java/Android still reports for Hebrew and Indonesian.
        let alias = match lang.as_str() {
            "he" => "iw",
            "in" => "id",
            other => other,
        };
        let listed = |code: &str| language(code).map(|l| l.0);
        let script_label = script.chars().next().map_or_else(String::new, |c| {
            c.to_ascii_uppercase().to_string() + &script[1..]
        });
        let hl = (!region.is_empty())
            .then(|| listed(&format!("{alias}-{region}")))
            .flatten()
            .or_else(|| (!script.is_empty()).then(|| listed(&format!("{alias}-{script_label}"))).flatten())
            .or_else(|| match (alias, script.as_str()) {
                ("zh", "hans") => listed("zh-CN"),
                ("zh", "hant") => listed("zh-TW"),
                _ => None,
            })
            .or_else(|| listed(alias))
            .unwrap_or(ENGLISH.hl);
        let gl = country_code
            .and_then(country)
            .or_else(|| country(&region))
            .map_or(ENGLISH.gl, |c| c.0);
        Self { hl, gl }
    }
}

/// How a language is listed: its localized name, then its own when that differs.
pub fn language_label(l: &(&str, &str, &str)) -> String {
    let name = l.1.to_owned();
    if l.2.is_empty() || name == l.2 { name } else { format!("{name} ({})", l.2) }
}

pub fn language(hl: &str) -> Option<&'static (&'static str, &'static str, &'static str)> {
    LANGUAGES.iter().find(|l| l.0 == hl)
}

pub fn country(gl: &str) -> Option<&'static (&'static str, &'static str)> {
    COUNTRIES.iter().find(|c| c.0 == gl)
}

/// The languages YouTube offers: code, English name, own name.
pub const LANGUAGES: &[(&str, &str, &str)] = &[
    ("af", "Afrikaans", "Afrikaans"),
    ("am", "Amharic", "አማርኛ"),
    ("ar", "Arabic", "العربية"),
    ("as", "Assamese", "অসমীয়া"),
    ("az", "Azerbaijani", "Azərbaycan"),
    ("be", "Belarusian", "Беларуская"),
    ("bg", "Bulgarian", "Български"),
    ("bn", "Bangla", "বাংলা"),
    ("bs", "Bosnian", "Bosanski"),
    ("ca", "Catalan", "Català"),
    ("cs", "Czech", "Čeština"),
    ("da", "Danish", "Dansk"),
    ("de", "German", "Deutsch"),
    ("el", "Greek", "Ελληνικά"),
    ("en", "English (US)", ""),
    ("en-GB", "English (UK)", ""),
    ("en-IN", "English (India)", ""),
    ("es", "Spanish (Spain)", "Español (España)"),
    ("es-419", "Spanish (Latin America)", "Español (Latinoamérica)"),
    ("es-US", "Spanish (US)", "Español (US)"),
    ("et", "Estonian", "Eesti"),
    ("eu", "Basque", "Euskara"),
    ("fa", "Persian", "فارسی"),
    ("fi", "Finnish", "Suomi"),
    ("fil", "Filipino", "Filipino"),
    ("fr", "French", "Français"),
    ("fr-CA", "French (Canada)", "Français (Canada)"),
    ("gl", "Galician", "Galego"),
    ("gu", "Gujarati", "ગુજરાતી"),
    ("hi", "Hindi", "हिन्दी"),
    ("hr", "Croatian", "Hrvatski"),
    ("hu", "Hungarian", "Magyar"),
    ("hy", "Armenian", "Հայերեն"),
    ("id", "Indonesian", "Bahasa Indonesia"),
    ("is", "Icelandic", "Íslenska"),
    ("it", "Italian", "Italiano"),
    ("iw", "Hebrew", "עברית"),
    ("ja", "Japanese", "日本語"),
    ("ka", "Georgian", "ქართული"),
    ("kk", "Kazakh", "Қазақ тілі"),
    ("km", "Khmer", "ខ្មែរ"),
    ("kn", "Kannada", "ಕನ್ನಡ"),
    ("ko", "Korean", "한국어"),
    ("ky", "Kyrgyz", "Кыргызча"),
    ("lo", "Lao", "ລາວ"),
    ("lt", "Lithuanian", "Lietuvių"),
    ("lv", "Latvian", "Latviešu"),
    ("mk", "Macedonian", "Македонски"),
    ("ml", "Malayalam", "മലയാളം"),
    ("mn", "Mongolian", "Монгол"),
    ("mr", "Marathi", "मराठी"),
    ("ms", "Malay", "Bahasa Malaysia"),
    ("my", "Burmese", "ဗမာ"),
    ("ne", "Nepali", "नेपाली"),
    ("nl", "Dutch", "Nederlands"),
    ("no", "Norwegian", "Norsk"),
    ("or", "Odia", "ଓଡ଼ିଆ"),
    ("pa", "Punjabi", "ਪੰਜਾਬੀ"),
    ("pl", "Polish", "Polski"),
    ("pt", "Portuguese (Brazil)", "Português (Brasil)"),
    ("pt-PT", "Portuguese (Portugal)", "Português"),
    ("ro", "Romanian", "Română"),
    ("ru", "Russian", "Русский"),
    ("si", "Sinhala", "සිංහල"),
    ("sk", "Slovak", "Slovenčina"),
    ("sl", "Slovenian", "Slovenščina"),
    ("sq", "Albanian", "Shqip"),
    ("sr", "Serbian", "Српски"),
    ("sr-Latn", "Serbian (Latin)", "Srpski"),
    ("sv", "Swedish", "Svenska"),
    ("sw", "Swahili", "Kiswahili"),
    ("ta", "Tamil", "தமிழ்"),
    ("te", "Telugu", "తెలుగు"),
    ("th", "Thai", "ไทย"),
    ("tr", "Turkish", "Türkçe"),
    ("uk", "Ukrainian", "Українська"),
    ("ur", "Urdu", "اردو"),
    ("uz", "Uzbek", "O‘zbek"),
    ("vi", "Vietnamese", "Tiếng Việt"),
    ("zh-CN", "Chinese (Simplified)", "中文 (简体)"),
    ("zh-HK", "Chinese (Hong Kong)", "中文 (香港)"),
    ("zh-TW", "Chinese (Traditional)", "中文 (繁體)"),
    ("zu", "Zulu", "isiZulu"),
];

/// The countries YouTube offers: code, English name.
pub const COUNTRIES: &[(&str, &str)] = &[
    ("AE", "United Arab Emirates"),
    ("AR", "Argentina"),
    ("AT", "Austria"),
    ("AU", "Australia"),
    ("AZ", "Azerbaijan"),
    ("BA", "Bosnia and Herzegovina"),
    ("BD", "Bangladesh"),
    ("BE", "Belgium"),
    ("BG", "Bulgaria"),
    ("BH", "Bahrain"),
    ("BO", "Bolivia"),
    ("BR", "Brazil"),
    ("BY", "Belarus"),
    ("CA", "Canada"),
    ("CH", "Switzerland"),
    ("CL", "Chile"),
    ("CO", "Colombia"),
    ("CR", "Costa Rica"),
    ("CY", "Cyprus"),
    ("CZ", "Czechia"),
    ("DE", "Germany"),
    ("DK", "Denmark"),
    ("DO", "Dominican Republic"),
    ("DZ", "Algeria"),
    ("EC", "Ecuador"),
    ("EE", "Estonia"),
    ("EG", "Egypt"),
    ("ES", "Spain"),
    ("FI", "Finland"),
    ("FR", "France"),
    ("GB", "United Kingdom"),
    ("GE", "Georgia"),
    ("GH", "Ghana"),
    ("GR", "Greece"),
    ("GT", "Guatemala"),
    ("HK", "Hong Kong"),
    ("HN", "Honduras"),
    ("HR", "Croatia"),
    ("HU", "Hungary"),
    ("ID", "Indonesia"),
    ("IE", "Ireland"),
    ("IL", "Israel"),
    ("IN", "India"),
    ("IQ", "Iraq"),
    ("IS", "Iceland"),
    ("IT", "Italy"),
    ("JM", "Jamaica"),
    ("JO", "Jordan"),
    ("JP", "Japan"),
    ("KE", "Kenya"),
    ("KH", "Cambodia"),
    ("KR", "South Korea"),
    ("KW", "Kuwait"),
    ("KZ", "Kazakhstan"),
    ("LA", "Laos"),
    ("LB", "Lebanon"),
    ("LI", "Liechtenstein"),
    ("LK", "Sri Lanka"),
    ("LT", "Lithuania"),
    ("LU", "Luxembourg"),
    ("LV", "Latvia"),
    ("LY", "Libya"),
    ("MA", "Morocco"),
    ("ME", "Montenegro"),
    ("MK", "North Macedonia"),
    ("MT", "Malta"),
    ("MX", "Mexico"),
    ("MY", "Malaysia"),
    ("NG", "Nigeria"),
    ("NI", "Nicaragua"),
    ("NL", "Netherlands"),
    ("NO", "Norway"),
    ("NP", "Nepal"),
    ("NZ", "New Zealand"),
    ("OM", "Oman"),
    ("PA", "Panama"),
    ("PE", "Peru"),
    ("PG", "Papua New Guinea"),
    ("PH", "Philippines"),
    ("PK", "Pakistan"),
    ("PL", "Poland"),
    ("PR", "Puerto Rico"),
    ("PT", "Portugal"),
    ("PY", "Paraguay"),
    ("QA", "Qatar"),
    ("RO", "Romania"),
    ("RS", "Serbia"),
    ("RU", "Russia"),
    ("SA", "Saudi Arabia"),
    ("SE", "Sweden"),
    ("SG", "Singapore"),
    ("SI", "Slovenia"),
    ("SK", "Slovakia"),
    ("SN", "Senegal"),
    ("SV", "El Salvador"),
    ("TH", "Thailand"),
    ("TN", "Tunisia"),
    ("TR", "Turkey"),
    ("TW", "Taiwan"),
    ("TZ", "Tanzania"),
    ("UA", "Ukraine"),
    ("UG", "Uganda"),
    ("US", "United States"),
    ("UY", "Uruguay"),
    ("VE", "Venezuela"),
    ("VN", "Vietnam"),
    ("YE", "Yemen"),
    ("ZA", "South Africa"),
    ("ZW", "Zimbabwe"),
];

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn saved_codes_are_read_and_unknown_ones_fall_back_to_english() {
        assert_eq!(Locale::from_codes(Some("ja"), Some("JP")), Locale { hl: "ja", gl: "JP" });
        assert_eq!(Locale::from_codes(Some("klingon"), None), ENGLISH);
        assert_eq!(Locale::from_codes(None, Some("XX")), ENGLISH);
    }

    #[test]
    fn device_locale_takes_the_listed_variant_then_the_base_language() {
        let device = |tag: &str, gl: &str| Locale::from_device(Some(tag), Some(gl));
        assert_eq!(device("vi-VN", "VN"), Locale { hl: "vi", gl: "VN" });
        assert_eq!(device("en-GB", "GB"), Locale { hl: "en-GB", gl: "GB" });
        assert_eq!(device("en-US", "US"), ENGLISH);
        assert_eq!(device("fr-CA", "CA"), Locale { hl: "fr-CA", gl: "CA" });
        assert_eq!(device("pt-BR", "BR"), Locale { hl: "pt", gl: "BR" });
        assert_eq!(device("ja-JP", "JP"), Locale { hl: "ja", gl: "JP" });
        // Latin American Spanish carries no region of its own.
        assert_eq!(Locale::from_device(Some("es-419"), None), Locale { hl: "es-419", gl: "US" });
        assert_eq!(device("sr-Latn-RS", "RS"), Locale { hl: "sr-Latn", gl: "RS" });
    }

    #[test]
    fn device_locale_reads_scripts_and_legacy_language_codes() {
        let device = |tag: &str, gl: &str| Locale::from_device(Some(tag), Some(gl));
        // China isn't a country YouTube lists, so its region falls back to the US.
        assert_eq!(device("zh-Hans-CN", "CN"), Locale { hl: "zh-CN", gl: "US" });
        assert_eq!(device("zh-Hant-TW", "TW"), Locale { hl: "zh-TW", gl: "TW" });
        assert_eq!(device("zh-HK", "HK"), Locale { hl: "zh-HK", gl: "HK" });
        assert_eq!(device("he-IL", "IL"), Locale { hl: "iw", gl: "IL" });
        assert_eq!(device("in-ID", "ID"), Locale { hl: "id", gl: "ID" });
    }

    #[test]
    fn device_locale_falls_back_per_side_to_english_and_the_us() {
        // The tag's own region rescues a country code YouTube doesn't list.
        assert_eq!(Locale::from_device(Some("vi-VN"), Some("XX")), Locale { hl: "vi", gl: "VN" });
        assert_eq!(Locale::from_device(Some("vi"), Some("XX")), Locale { hl: "vi", gl: "US" });
        assert_eq!(Locale::from_device(Some("xx-YY"), Some("JP")), Locale { hl: "en", gl: "JP" });
        assert_eq!(Locale::from_device(Some("xx-YY"), Some("XX")), ENGLISH);
        assert_eq!(Locale::from_device(None, None), ENGLISH);
        assert_eq!(Locale::from_device(Some("VI_vn"), Some("vn")), Locale { hl: "vi", gl: "VN" });
    }

    #[test]
    fn languages_and_countries_are_listed_once_each() {
        let unique = |mut codes: Vec<&str>| {
            let n = codes.len();
            codes.sort_unstable();
            codes.dedup();
            codes.len() == n
        };
        assert!(unique(LANGUAGES.iter().map(|l| l.0).collect()));
        assert!(unique(COUNTRIES.iter().map(|c| c.0).collect()));
        assert_eq!(language_label(language("ja").unwrap()), "Japanese (日本語)");
        assert_eq!(language_label(language("en").unwrap()), "English (US)");
    }
}
