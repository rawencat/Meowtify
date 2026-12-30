//! Full Android JNI bridge for Meowtify:
//! - Real Spotify OAuth 2.0 device login (`meowtify-core::login`)
//! - Real catalog / Home / Library / Search / Playlist / Album loading (`meowtify-core::catalog`)
//! - Real synced lyrics (`meowtify-core::lyrics`)
//! - Real decrypted audio download & offline pinning (`meowtify-core::SpClient` + `AudioCache` + `OfflineManifest`)
//! - Real playback engine (`meowtify-player::Player` + `meowtify-audio` via `cpal` on Android)

mod connect;

use meowtify_core::actions::{self, PlaylistPosition, RootlistPosition};
use meowtify_core::canvas;
use meowtify_core::catalog::{
    self, AlbumPage, LibraryItem, LibraryKind, PlaylistPage, Track, COLLECTION_TRACKS_URI,
};
use meowtify_core::downloads::{canonical_uri_str, export_file_base, OfflineManifest, OfflinePlaylist};
use meowtify_core::friends;
use meowtify_core::login::{self, DevicePoll};
use meowtify_core::lyrics;
use meowtify_core::spclient::{self, AudioQuality};
use meowtify_core::user_data;
use meowtify_core::{ApiClient, AudioCache, AuthSession, Pathfinder, SpClient};
use meowtify_player::{DspExtras, EqConfig, EqEffect, Player, PlayerCommand, BASIC, EQ_BANDS, EQ_MAX_DB};
use serde::{Deserialize, Serialize};
use serde_json::json;
use std::collections::{HashMap, HashSet};
use std::ffi::{CStr, CString};
use std::os::raw::{c_char, c_float, c_int, c_longlong, c_void};
use std::path::PathBuf;
use std::sync::atomic::{AtomicPtr, Ordering};
use std::sync::{Mutex, Once, OnceLock};
use tokio::runtime::Runtime;

static RUNTIME: OnceLock<Runtime> = OnceLock::new();
static SESSION: OnceLock<Mutex<Option<AuthSession>>> = OnceLock::new();
static PLAYER: OnceLock<Mutex<Option<Player>>> = OnceLock::new();
static JAVA_VM: AtomicPtr<c_void> = AtomicPtr::new(std::ptr::null_mut());
static INIT_NDK: Once = Once::new();
static INIT_PANIC_HOOK: Once = Once::new();

#[link(name = "log")]
extern "C" {
    fn __android_log_write(prio: c_int, tag: *const c_char, text: *const c_char) -> c_int;
}

fn log_android(prio: c_int, msg: &str) {
    if let Ok(c) = CString::new(msg.replace('\0', "")) {
        unsafe {
            __android_log_write(prio, b"MeowtifyRust\0".as_ptr().cast(), c.as_ptr());
        }
    }
}

fn install_panic_hook() {
    INIT_PANIC_HOOK.call_once(|| {
        std::panic::set_hook(Box::new(|info| {
            log_android(6, &format!("RUST PANIC: {info}"));
        }));
    });
}

#[no_mangle]
pub unsafe extern "C" fn JNI_OnLoad(vm: *mut c_void, _reserved: *mut c_void) -> c_int {
    install_panic_hook();
    JAVA_VM.store(vm, Ordering::SeqCst);
    log_android(4, "JNI_OnLoad initialized JavaVM");
    // JNI_VERSION_1_6
    0x0001_0006
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeInitAndroidContext(
    env: *mut JNIEnv,
    _class: *mut c_void,
    context: *mut c_void,
) {
    install_panic_hook();
    if context.is_null() {
        return;
    }
    INIT_NDK.call_once(|| {
        let mut vm_ptr = JAVA_VM.load(Ordering::SeqCst);
        let jni_env = env as *mut jni::sys::JNIEnv;
        if vm_ptr.is_null() && !jni_env.is_null() {
            let mut raw_vm: *mut jni::sys::JavaVM = std::ptr::null_mut();
            let get_vm = (**jni_env).v1_1.GetJavaVM;
            if get_vm(jni_env, &mut raw_vm) == jni::sys::JNI_OK {
                vm_ptr = raw_vm.cast();
                JAVA_VM.store(vm_ptr, Ordering::SeqCst);
            }
        }
        if vm_ptr.is_null() {
            log_android(6, "nativeInitAndroidContext: JavaVM is null!");
            return;
        }
        let new_global_ref = (**jni_env).v1_1.NewGlobalRef;
        let global_ctx = new_global_ref(jni_env, context as jni::sys::jobject);
        if global_ctx.is_null() {
            log_android(6, "nativeInitAndroidContext: NewGlobalRef returned null!");
            return;
        }
        ndk_context::initialize_android_context(vm_ptr, global_ctx.cast());
        log_android(4, "ndk_context initialized for cpal AAudio backend");
    });
}

fn rt() -> &'static Runtime {
    RUNTIME.get_or_init(|| {
        tokio::runtime::Builder::new_multi_thread()
            .worker_threads(2)
            .enable_all()
            .build()
            .expect("tokio runtime")
    })
}

fn session_slot() -> &'static Mutex<Option<AuthSession>> {
    SESSION.get_or_init(|| Mutex::new(None))
}

fn player_slot() -> &'static Mutex<Option<Player>> {
    PLAYER.get_or_init(|| Mutex::new(None))
}

fn current_session() -> Option<AuthSession> {
    session_slot().lock().ok()?.clone()
}

fn current_player() -> Option<Player> {
    player_slot().lock().ok()?.clone()
}

fn attach_session(session: AuthSession) {
    let player = Player::spawn_with(session.clone(), AudioCache::default_dir());
    if let Ok(mut guard) = session_slot().lock() {
        *guard = Some(session);
    }
    if let Ok(mut guard) = player_slot().lock() {
        *guard = Some(player);
    }
}

fn clear_session() {
    if let Ok(mut guard) = player_slot().lock() {
        if let Some(p) = guard.take() {
            p.send(PlayerCommand::Stop);
        }
    }
    if let Ok(mut guard) = session_slot().lock() {
        *guard = None;
    }
}

// Minimal raw JNI bindings (`jni.h` slots 167..=170).
#[repr(C)]
pub struct JNINativeInterface {
    _reserved: [*const c_void; 167],
    new_string_utf: unsafe extern "C" fn(*mut JNIEnv, *const c_char) -> *mut c_void,
    _get_string_utf_length: *const c_void,
    get_string_utf_chars: unsafe extern "C" fn(*mut JNIEnv, *mut c_void, *mut u8) -> *const c_char,
    release_string_utf_chars: unsafe extern "C" fn(*mut JNIEnv, *mut c_void, *const c_char),
}

pub type JNIEnv = *const JNINativeInterface;

unsafe fn jstring_to_string(env: *mut JNIEnv, jstr: *mut c_void) -> String {
    if jstr.is_null() {
        return String::new();
    }
    let mut is_copy = 0u8;
    let ptr = ((**env).get_string_utf_chars)(env, jstr, &mut is_copy);
    if ptr.is_null() {
        return String::new();
    }
    let s = CStr::from_ptr(ptr).to_string_lossy().into_owned();
    ((**env).release_string_utf_chars)(env, jstr, ptr);
    s
}

/// Encodes a Rust UTF-8 string into Android JNI Modified UTF-8 (MUTF-8).
/// Prevents ART CheckJNI crashes on 4-byte emojis / supplementary plane chars.
fn to_mutf8(s: &str) -> Vec<u8> {
    let mut out = Vec::with_capacity(s.len() + 1);
    for unit in s.encode_utf16() {
        if unit == 0x0000 {
            out.push(0xC0);
            out.push(0x80);
        } else if unit <= 0x007F {
            out.push(unit as u8);
        } else if unit <= 0x07FF {
            out.push(0xC0 | ((unit >> 6) as u8 & 0x1F));
            out.push(0x80 | (unit as u8 & 0x3F));
        } else {
            out.push(0xE0 | ((unit >> 12) as u8 & 0x0F));
            out.push(0x80 | ((unit >> 6) as u8 & 0x3F));
            out.push(0x80 | (unit as u8 & 0x3F));
        }
    }
    out.push(0);
    out
}

unsafe fn string_to_jstring(env: *mut JNIEnv, s: &str) -> *mut c_void {
    let buf = to_mutf8(s);
    ((**env).new_string_utf)(env, buf.as_ptr().cast())
}

fn pick_art_url(art: &meowtify_core::catalog::ImageSet) -> String {
    art.pick(300)
        .or_else(|| art.pick(640))
        .or_else(|| art.best_url())
        .unwrap_or_default()
}

fn json_err(msg: impl ToString) -> String {
    json!({ "error": msg.to_string() }).to_string()
}

fn serialize_track_dto(t: &Track, cache: &AudioCache) -> serde_json::Value {
    let art_url = pick_art_url(&t.art);
    let is_local = meowtify_core::local_files::is_local_uri(&t.uri);
    let downloaded = is_local || cache.is_pinned(&t.uri);
    let color = t.color.unwrap_or(0xFF1DB954);
    json!({
        "uri": t.uri,
        "title": t.title,
        "artist_names": t.artist_names,
        "album_name": t.album.as_ref().map(|a| a.name.as_str()).unwrap_or(""),
        "duration_ms": t.duration_ms,
        "art_url": art_url,
        "color": color,
        "explicit": t.explicit,
        "is_local": is_local,
        "downloaded": downloaded,
        "playable": t.playable,
        "raw": t
    })
}

fn serialize_playlist_page(page: &PlaylistPage, cache: &AudioCache) -> serde_json::Value {
    let tracks: Vec<_> = page.tracks.iter().map(|t| serialize_track_dto(t, cache)).collect();
    let dl_count = tracks.iter().filter(|v| v["downloaded"].as_bool() == Some(true)).count();
    json!({
        "uri": canonical_uri_str(&page.uri),
        "title": page.title,
        "subtitle": page.description,
        "owner": page.owner,
        "kind": if page.uri == COLLECTION_TRACKS_URI { "LIKED_SONGS" } else { "PLAYLIST" },
        "art_url": pick_art_url(&page.art),
        "color": page.color.unwrap_or(0xFF1DB954),
        "downloaded_count": dl_count,
        "total_count": tracks.len(),
        "tracks": tracks
    })
}

fn serialize_album_page(page: &AlbumPage, cache: &AudioCache) -> serde_json::Value {
    let tracks: Vec<_> = page.tracks.iter().map(|t| serialize_track_dto(t, cache)).collect();
    let dl_count = tracks.iter().filter(|v| v["downloaded"].as_bool() == Some(true)).count();
    json!({
        "uri": page.uri,
        "title": page.title,
        "subtitle": format!("Album • {}", page.artist_names),
        "owner": page.artist_names,
        "kind": "ALBUM",
        "art_url": pick_art_url(&page.art),
        "color": page.color.unwrap_or(0xFF7B61FF),
        "downloaded_count": dl_count,
        "total_count": tracks.len(),
        "tracks": tracks
    })
}

fn offline_library_fallback(cache: &AudioCache) -> String {
    let manifest = OfflineManifest::load_default();
    let mut items = Vec::new();
    for (uri, pl) in &manifest.playlists {
        let dl = pl
            .tracks
            .iter()
            .filter(|t| meowtify_core::local_files::is_local_uri(&t.uri) || cache.is_pinned(&t.uri))
            .count();
        items.push(json!({
            "uri": canonical_uri_str(uri),
            "title": pl.title,
            "subtitle": pl.description,
            "owner": pl.owner,
            "kind": if canonical_uri_str(uri) == COLLECTION_TRACKS_URI { "LIKED_SONGS" } else { "PLAYLIST" },
            "art_url": pick_art_url(&pl.art),
            "color": pl.color.unwrap_or(0xFF1DB954),
            "downloaded_count": dl,
            "total_count": pl.tracks.len(),
            "tracks": pl.tracks.iter().map(|t| serialize_track_dto(t, cache)).collect::<Vec<_>>()
        }));
    }
    json!({ "offline": true, "collections": items }).to_string()
}

// ---------------------------------------------------------------------------
// Initialization & Metadata
// ---------------------------------------------------------------------------

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeInitDataDir(
    env: *mut JNIEnv,
    _class: *mut c_void,
    dir: *mut c_void,
) {
    let path = jstring_to_string(env, dir);
    if !path.is_empty() {
        user_data::set_data_dir(PathBuf::from(path));
    }
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeEngineVersion(
    env: *mut JNIEnv,
    _class: *mut c_void,
) -> *mut c_void {
    let ver = format!(
        "meowtify-core {} + meowtify-audio + meowtify-player (rustls/cpal, arm64-v8a)",
        env!("CARGO_PKG_VERSION")
    );
    string_to_jstring(env, &ver)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeCanonicalUri(
    env: *mut JNIEnv,
    _class: *mut c_void,
    uri: *mut c_void,
) -> *mut c_void {
    let raw = jstring_to_string(env, uri);
    string_to_jstring(env, canonical_uri_str(&raw))
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeExportFileBase(
    env: *mut JNIEnv,
    _class: *mut c_void,
    artists: *mut c_void,
    title: *mut c_void,
) -> *mut c_void {
    let track = Track {
        artist_names: jstring_to_string(env, artists),
        title: jstring_to_string(env, title),
        ..Track::default()
    };
    string_to_jstring(env, &export_file_base(&track))
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeDeviceId(
    env: *mut JNIEnv,
    _class: *mut c_void,
) -> *mut c_void {
    string_to_jstring(env, &user_data::stable_device_id())
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeHasStoredSession(
    _env: *mut JNIEnv,
    _class: *mut c_void,
) -> u8 {
    u8::from(login::load_stored_session().is_some())
}

// ---------------------------------------------------------------------------
// Authentication (OAuth 2.0 Device Flow)
// ---------------------------------------------------------------------------

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeRestoreSession(
    env: *mut JNIEnv,
    _class: *mut c_void,
) -> *mut c_void {
    if let Some(session) = current_session() {
        return string_to_jstring(
            env,
            &json!({ "logged_in": true, "username": session.username() }).to_string(),
        );
    }
    if let Some(session) = AuthSession::saved() {
        let user = session.username();
        attach_session(session);
        return string_to_jstring(
            env,
            &json!({ "logged_in": true, "username": user }).to_string(),
        );
    }
    string_to_jstring(env, &json!({ "logged_in": false }).to_string())
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeStartDeviceLogin(
    env: *mut JNIEnv,
    _class: *mut c_void,
) -> *mut c_void {
    let res = rt().block_on(login::start_device_login(login::DEFAULT_SCOPES));
    let out = match res {
        Ok(dc) => json!({
            "device_code": dc.device_code,
            "user_code": dc.user_code,
            "verification_uri": dc.verification_uri,
            "verification_uri_complete": dc.verification_uri_complete,
            "expires_in": dc.expires_in,
            "interval": dc.interval
        })
        .to_string(),
        Err(e) => json_err(e),
    };
    string_to_jstring(env, &out)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativePollDeviceLogin(
    env: *mut JNIEnv,
    _class: *mut c_void,
    device_code: *mut c_void,
) -> *mut c_void {
    let code = jstring_to_string(env, device_code);
    let out = rt().block_on(async {
        match login::poll_device_token(&code).await {
            Ok(DevicePoll::Pending) => json!({ "status": "pending" }).to_string(),
            Ok(DevicePoll::SlowDown) => json!({ "status": "slow_down" }).to_string(),
            Ok(DevicePoll::Expired) => json!({ "status": "expired" }).to_string(),
            Ok(DevicePoll::Denied) => json!({ "status": "denied" }).to_string(),
            Ok(DevicePoll::Approved(mut stored)) => {
                let uname = login::fetch_current_username(&stored.access_token)
                    .await
                    .unwrap_or_else(|| "Spotify User".to_string());
                stored.username = Some(uname.clone());
                if let Err(e) = login::save_stored_session(&stored) {
                    return json!({ "status": "error", "error": e.to_string() }).to_string();
                }
                if let Some(session) = AuthSession::saved() {
                    attach_session(session);
                }
                json!({ "status": "approved", "username": uname }).to_string()
            }
            Err(e) if login::poll_retryable(&e) => {
                log_android(5, &format!("pollDeviceLogin transient error: {e} ({e:?})"));
                json!({ "status": "pending", "retrying": true, "detail": e.to_string() }).to_string()
            }
            Err(e) => {
                log_android(6, &format!("pollDeviceLogin fatal error: {e} ({e:?})"));
                json!({ "status": "error", "error": e.to_string() }).to_string()
            }
        }
    });
    string_to_jstring(env, &out)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeAttachDeviceSession(
    env: *mut JNIEnv,
    _class: *mut c_void,
    access_token: *mut c_void,
    refresh_token: *mut c_void,
    expires_in_secs: c_longlong,
    scope_str: *mut c_void,
) -> *mut c_void {
    let access = jstring_to_string(env, access_token);
    let refresh = jstring_to_string(env, refresh_token);
    let scope_val = jstring_to_string(env, scope_str);
    let expires_in = (expires_in_secs.max(60)) as u64;
    let now_ms = std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map(|d| d.as_millis() as u64)
        .unwrap_or(0);
    let out = rt().block_on(async {
        let uname = login::fetch_current_username(&access)
            .await
            .unwrap_or_else(|| "Spotify User".to_string());
        let stored = login::StoredSession {
            access_token: access,
            refresh_token: refresh,
            expires_at_ms: now_ms.saturating_add(expires_in.saturating_mul(1000)),
            scope: if scope_val.is_empty() { None } else { Some(scope_val) },
            username: Some(uname.clone()),
        };
        if let Err(e) = login::save_stored_session(&stored) {
            return json!({ "status": "error", "error": e.to_string() }).to_string();
        }
        if let Some(session) = AuthSession::saved() {
            attach_session(session);
        }
        log_android(4, &format!("nativeAttachDeviceSession OK for user={uname}"));
        json!({ "status": "approved", "username": uname }).to_string()
    });
    string_to_jstring(env, &out)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeLogout(
    env: *mut JNIEnv,
    _class: *mut c_void,
) -> *mut c_void {
    connect::disconnect();
    clear_session();
    let res = login::logout();
    let out = match res {
        Ok(()) => json!({ "ok": true }).to_string(),
        Err(e) => json_err(e),
    };
    string_to_jstring(env, &out)
}

// ---------------------------------------------------------------------------
// Catalog: Library, Home, Search, Playlist/Album Details, Lyrics
// ---------------------------------------------------------------------------

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeLoadLibrary(
    env: *mut JNIEnv,
    _class: *mut c_void,
) -> *mut c_void {
    let cache = AudioCache::default_dir();
    let Some(session) = current_session() else {
        return string_to_jstring(env, &offline_library_fallback(&cache));
    };

    let out = rt().block_on(async {
        let api = ApiClient::from_session(&session);
        let pf = Pathfinder::new(api);
        let viewer = session.username();
        match catalog::load_library_v3(&pf, viewer.as_deref()).await {
            Ok(lib) => {
                let manifest = OfflineManifest::load_default();
                let mut cols = Vec::new();
                for item in lib.items {
                    cols.push(serialize_library_item(item, &manifest, &cache));
                }
                json!({ "offline": false, "collections": cols }).to_string()
            }
            Err(_) => offline_library_fallback(&cache),
        }
    });
    string_to_jstring(env, &out)
}

fn serialize_library_item(
    item: LibraryItem,
    manifest: &OfflineManifest,
    cache: &AudioCache,
) -> serde_json::Value {
    let kind = match item.kind {
        LibraryKind::LikedSongs => "LIKED_SONGS",
        LibraryKind::Album => "ALBUM",
        _ => "PLAYLIST",
    };
    let canon = canonical_uri_str(&item.uri);
    let saved = manifest.get(canon);
    let total_count = saved.map(|p| p.tracks.len()).unwrap_or(0);
    let downloaded_count = saved
        .map(|p| {
            p.tracks
                .iter()
                .filter(|t| meowtify_core::local_files::is_local_uri(&t.uri) || cache.is_pinned(&t.uri))
                .count()
        })
        .unwrap_or(0);
    json!({
        "uri": canon,
        "title": item.name,
        "subtitle": item.subtitle,
        "owner": item.subtitle,
        "kind": kind,
        "art_url": pick_art_url(&item.art),
        "color": 0xFF1DB954u32,
        "downloaded_count": downloaded_count,
        "total_count": total_count
    })
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeLoadCollection(
    env: *mut JNIEnv,
    _class: *mut c_void,
    uri: *mut c_void,
) -> *mut c_void {
    let uri_s = jstring_to_string(env, uri);
    let canon = canonical_uri_str(&uri_s).to_string();
    let cache = AudioCache::default_dir();

    let Some(session) = current_session() else {
        let manifest = OfflineManifest::load_default();
        if let Some(saved) = manifest.get(&canon) {
            return string_to_jstring(env, &serialize_playlist_page(&saved.to_page(), &cache).to_string());
        }
        return string_to_jstring(env, &json_err("offline and not saved"));
    };

    let out = rt().block_on(async {
        let api = ApiClient::from_session(&session);
        let sp = SpClient::new(api.clone());
        let pf = Pathfinder::new(api.clone());
        let viewer = session.username();

        if canon == COLLECTION_TRACKS_URI {
            match catalog::load_liked_songs_for(&sp, &api, viewer.as_deref()).await {
                Ok(page) => return serialize_playlist_page(&page, &cache).to_string(),
                Err(e) => {
                    let manifest = OfflineManifest::load_default();
                    if let Some(saved) = manifest.get(&canon) {
                        return serialize_playlist_page(&saved.to_page(), &cache).to_string();
                    }
                    return json_err(e);
                }
            }
        }

        if canon.starts_with("spotify:album:") {
            match catalog::load_album(&pf, &canon).await {
                Ok(page) => return serialize_album_page(&page, &cache).to_string(),
                Err(e) => return json_err(e),
            }
        }

        match catalog::load_playlist_for(&sp, &api, &canon, viewer.as_deref()).await {
            Ok(page) => serialize_playlist_page(&page, &cache).to_string(),
            Err(e) => {
                let manifest = OfflineManifest::load_default();
                if let Some(saved) = manifest.get(&canon) {
                    return serialize_playlist_page(&saved.to_page(), &cache).to_string();
                }
                json_err(e)
            }
        }
    });
    string_to_jstring(env, &out)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeSearch(
    env: *mut JNIEnv,
    _class: *mut c_void,
    query: *mut c_void,
) -> *mut c_void {
    let q = jstring_to_string(env, query);
    let cache = AudioCache::default_dir();
    let Some(session) = current_session() else {
        return string_to_jstring(env, &json!({ "tracks": [], "offline": true }).to_string());
    };
    let out = rt().block_on(async {
        let api = ApiClient::from_session(&session);
        let pf = Pathfinder::new(api);
        match catalog::load_search(&pf, &q).await {
            Ok(data) => {
                let tracks: Vec<_> = data.tracks.iter().map(|t| serialize_track_dto(t, &cache)).collect();
                json!({ "tracks": tracks, "offline": false }).to_string()
            }
            Err(e) => json_err(e),
        }
    });
    string_to_jstring(env, &out)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeLoadLyrics(
    env: *mut JNIEnv,
    _class: *mut c_void,
    track_uri: *mut c_void,
) -> *mut c_void {
    let uri = jstring_to_string(env, track_uri);
    let Some(session) = current_session() else {
        return string_to_jstring(env, &json!({ "lines": [] }).to_string());
    };
    let out = rt().block_on(async {
        let api = ApiClient::from_session(&session);
        match lyrics::load_lyrics(&api, &uri).await {
            Ok(l) => serde_json::to_string(&l).unwrap_or_else(|_| json!({ "lines": [] }).to_string()),
            Err(e) => json_err(e),
        }
    });
    string_to_jstring(env, &out)
}

// ---------------------------------------------------------------------------
// Real Offline Downloads (`SpClient::fetch_decrypted_ogg` + `AudioCache`)
// ---------------------------------------------------------------------------

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeSetAudioQuality(
    _env: *mut JNIEnv,
    _class: *mut c_void,
    quality_index: c_int,
) {
    let q = match quality_index {
        0 => AudioQuality::Normal,
        1 => AudioQuality::High,
        2 => AudioQuality::VeryHigh,
        3 => AudioQuality::Lossless,
        _ => AudioQuality::Auto,
    };
    spclient::set_audio_quality(q);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeDownloadTrack(
    env: *mut JNIEnv,
    _class: *mut c_void,
    track_uri: *mut c_void,
) -> *mut c_void {
    let uri = jstring_to_string(env, track_uri);
    let cache = AudioCache::default_dir();
    if cache.is_pinned(&uri) {
        return string_to_jstring(env, &json!({ "ok": true, "already_pinned": true }).to_string());
    }
    let Some(session) = current_session() else {
        return string_to_jstring(env, &json_err("Not signed in to Spotify"));
    };
    let out = rt().block_on(async {
        let api = ApiClient::from_session(&session);
        let sp = SpClient::new(api);
        let resolved = sp.resolved_track_uri(&uri).await.unwrap_or_else(|| uri.clone());
        match sp.fetch_decrypted_ogg(&resolved).await {
            Ok((format, data)) => {
                let bytes = data.len();
                match cache.put_pinned(&uri, format, &data) {
                    Ok(()) => json!({ "ok": true, "bytes": bytes, "format": format }).to_string(),
                    Err(e) => json_err(e),
                }
            }
            Err(e) => json_err(e),
        }
    });
    string_to_jstring(env, &out)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeSaveOfflinePlaylist(
    env: *mut JNIEnv,
    _class: *mut c_void,
    collection_json: *mut c_void,
) -> u8 {
    let raw = jstring_to_string(env, collection_json);
    let Ok(pl) = serde_json::from_str::<OfflinePlaylist>(&raw) else {
        return 0;
    };
    let mut manifest = OfflineManifest::load_default();
    manifest.insert(pl);
    u8::from(manifest.save_default().is_ok())
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeRemoveTrackDownload(
    _env: *mut JNIEnv,
    _class: *mut c_void,
    track_uri: *mut c_void,
) {
    let uri = jstring_to_string(_env, track_uri);
    AudioCache::default_dir().remove_pin(&uri);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeIsTrackPinned(
    env: *mut JNIEnv,
    _class: *mut c_void,
    track_uri: *mut c_void,
) -> u8 {
    let uri = jstring_to_string(env, track_uri);
    u8::from(AudioCache::default_dir().is_pinned(&uri))
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeCountDownloaded(
    env: *mut JNIEnv,
    _class: *mut c_void,
    tracks_json: *mut c_void,
) -> c_int {
    #[derive(Deserialize)]
    struct Flag {
        uri: String,
        downloaded: bool,
    }
    let raw = jstring_to_string(env, tracks_json);
    let tracks: Vec<Flag> = serde_json::from_str(&raw).unwrap_or_default();
    let mut seen = HashSet::new();
    let mut count = 0i32;
    for t in &tracks {
        if t.downloaded && !t.uri.is_empty() && seen.insert(t.uri.as_str()) {
            count += 1;
        }
    }
    count
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeLoadOfflineManifest(
    env: *mut JNIEnv,
    _class: *mut c_void,
) -> *mut c_void {
    let manifest = OfflineManifest::load_default();
    let json = serde_json::to_string(&manifest).unwrap_or_else(|_| "{}".to_string());
    string_to_jstring(env, &json)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeBuildOfflineReport(
    env: *mut JNIEnv,
    _class: *mut c_void,
    manifest_json: *mut c_void,
) -> *mut c_void {
    #[derive(Deserialize)]
    struct Flag {
        uri: String,
        downloaded: bool,
    }
    #[derive(Serialize)]
    struct Summary {
        uri: String,
        downloaded_count: usize,
        total_count: usize,
    }
    #[derive(Serialize)]
    struct Report {
        total_playlists: usize,
        total_tracks: usize,
        downloaded_tracks: usize,
        playlists: Vec<Summary>,
    }

    let raw = jstring_to_string(env, manifest_json);
    let playlists: HashMap<String, Vec<Flag>> = serde_json::from_str(&raw).unwrap_or_default();
    let mut unique_total = HashSet::new();
    let mut unique_dl = HashSet::new();
    let mut summaries = Vec::with_capacity(playlists.len());

    for (uri, tracks) in &playlists {
        let mut dl_count = 0usize;
        for t in tracks {
            if !t.uri.is_empty() {
                unique_total.insert(t.uri.clone());
                if t.downloaded {
                    unique_dl.insert(t.uri.clone());
                    dl_count += 1;
                }
            }
        }
        summaries.push(Summary {
            uri: canonical_uri_str(uri).to_string(),
            downloaded_count: dl_count,
            total_count: tracks.len(),
        });
    }

    let report = Report {
        total_playlists: playlists.len(),
        total_tracks: unique_total.len(),
        downloaded_tracks: unique_dl.len(),
        playlists: summaries,
    };
    let json = serde_json::to_string(&report).unwrap_or_else(|_| "{}".to_string());
    string_to_jstring(env, &json)
}

// ---------------------------------------------------------------------------
// Real Playback Engine (`meowtify-player::Player` + `cpal` audio output)
// ---------------------------------------------------------------------------

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativePlayTrackJson(
    env: *mut JNIEnv,
    _class: *mut c_void,
    track_json: *mut c_void,
) -> u8 {
    let raw = jstring_to_string(env, track_json);
    let Ok(track) = serde_json::from_str::<Track>(&raw) else {
        return 0;
    };
    let Some(player) = current_player() else {
        return 0;
    };
    player.play_track(track);
    1
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativePlayContextJson(
    env: *mut JNIEnv,
    _class: *mut c_void,
    label: *mut c_void,
    uri: *mut c_void,
    tracks_json: *mut c_void,
    start: c_int,
) -> u8 {
    let lbl = jstring_to_string(env, label);
    let u = jstring_to_string(env, uri);
    let raw = jstring_to_string(env, tracks_json);
    let Ok(tracks) = serde_json::from_str::<Vec<Track>>(&raw) else {
        return 0;
    };
    let Some(player) = current_player() else {
        return 0;
    };
    player.play_context(lbl, u, tracks, start.max(0) as usize);
    1
}

#[no_mangle]
pub extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeTogglePause(
    _env: *mut JNIEnv,
    _class: *mut c_void,
) {
    if let Some(p) = current_player() {
        p.send(PlayerCommand::TogglePause);
    }
}

#[no_mangle]
pub extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeNext(
    _env: *mut JNIEnv,
    _class: *mut c_void,
) {
    if let Some(p) = current_player() {
        p.send(PlayerCommand::Next);
    }
}

#[no_mangle]
pub extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativePrevious(
    _env: *mut JNIEnv,
    _class: *mut c_void,
) {
    if let Some(p) = current_player() {
        p.send(PlayerCommand::Previous);
    }
}

#[no_mangle]
pub extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeSeekMs(
    _env: *mut JNIEnv,
    _class: *mut c_void,
    position_ms: c_longlong,
) {
    if let Some(p) = current_player() {
        p.send(PlayerCommand::SeekMs(position_ms.max(0) as u64));
    }
}

#[no_mangle]
pub extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeToggleShuffle(
    _env: *mut JNIEnv,
    _class: *mut c_void,
) {
    if let Some(p) = current_player() {
        p.send(PlayerCommand::ToggleShuffle);
    }
}

#[no_mangle]
pub extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeCycleRepeat(
    _env: *mut JNIEnv,
    _class: *mut c_void,
) {
    if let Some(p) = current_player() {
        p.send(PlayerCommand::CycleRepeat);
    }
}

#[no_mangle]
pub extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeSetVolume(
    _env: *mut JNIEnv,
    _class: *mut c_void,
    volume: c_float,
) {
    if let Some(p) = current_player() {
        p.send(PlayerCommand::SetVolume(volume.clamp(0.0, 1.0)));
    }
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativePlayerSnapshot(
    env: *mut JNIEnv,
    _class: *mut c_void,
) -> *mut c_void {
    let Some(p) = current_player() else {
        return string_to_jstring(env, &json!({ "active": false }).to_string());
    };
    let s = p.snapshot();
    let art_url = s
        .now_playing
        .as_ref()
        .map(|t| pick_art_url(&t.art))
        .unwrap_or_default();
    let album_name = s
        .now_playing
        .as_ref()
        .and_then(|t| t.album.as_ref().map(|a| a.name.as_str()))
        .unwrap_or("");
    let color = s
        .now_playing
        .as_ref()
        .and_then(|t| t.color)
        .unwrap_or(0xFF455A64);
    let out = json!({
        "active": true,
        "uri": s.now_playing.as_ref().map(|t| t.uri.as_str()).unwrap_or(""),
        "title": s.now_playing.as_ref().map(|t| t.title.as_str()).unwrap_or(""),
        "artist_names": s.now_playing.as_ref().map(|t| t.artist_names.as_str()).unwrap_or(""),
        "album_name": album_name,
        "art_url": art_url,
        "color": color,
        "context_label": s.context_label,
        "context_uri": s.context_uri,
        "playing": s.playing,
        "paused": s.paused,
        "audio_loading": s.audio_loading,
        "position_ms": s.position_ms,
        "duration_ms": s.duration_ms,
        "shuffle": s.shuffle,
        "repeat": format!("{:?}", s.repeat),
        "volume": s.volume,
        "format_label": s.format_label,
        "sample_rate": s.sample_rate,
        "error": s.error
    })
    .to_string();
    string_to_jstring(env, &out)
}

#[no_mangle]
pub extern "C" fn meowtify_android_keep_engine_symbols() -> usize {
    meowtify_player::EQ_BANDS
}

// ---------------------------------------------------------------------------
// Profile, Friends Activity, Canvas, Equalizer, Like & Playlist Creation
// ---------------------------------------------------------------------------

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeLoadProfile(
    env: *mut JNIEnv,
    _class: *mut c_void,
) -> *mut c_void {
    let Some(session) = current_session() else {
        return string_to_jstring(env, &json_err("Not signed in"));
    };
    let out = rt().block_on(async {
        let api = ApiClient::from_session(&session);
        match actions::load_profile(&api).await {
            Ok(p) => {
                let avatar_url = pick_art_url(&p.avatar);
                json!({
                    "uri": p.uri,
                    "username": p.username,
                    "display_name": if p.display_name.is_empty() { p.username } else { p.display_name },
                    "avatar_url": avatar_url,
                    "avatar_color": p.avatar_color.unwrap_or(0xFF1DB954)
                })
                .to_string()
            }
            Err(e) => json_err(e),
        }
    });
    string_to_jstring(env, &out)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeLoadFriends(
    env: *mut JNIEnv,
    _class: *mut c_void,
) -> *mut c_void {
    let Some(session) = current_session() else {
        return string_to_jstring(env, &json!({ "friends": [] }).to_string());
    };
    let out = rt().block_on(async {
        let api = ApiClient::from_session(&session);
        match friends::load_friend_activity(&api).await {
            Ok(list) => {
                let arr: Vec<_> = list
                    .into_iter()
                    .map(|f| {
                        json!({
                            "user_name": f.user.name,
                            "user_uri": f.user.uri,
                            "user_avatar": f.user.image_url,
                            "track_title": f.track.name,
                            "track_uri": f.track.uri,
                            "artist_names": f.track.artist_name,
                            "art_url": f.track.image_url,
                            "context_name": f.context.name,
                            "playing": f.playing,
                            "timestamp": f.timestamp
                        })
                    })
                    .collect();
                json!({ "friends": arr }).to_string()
            }
            Err(e) => json!({ "friends": [], "error": e.to_string() }).to_string(),
        }
    });
    string_to_jstring(env, &out)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeLoadCanvas(
    env: *mut JNIEnv,
    _class: *mut c_void,
    track_uri: *mut c_void,
) -> *mut c_void {
    let uri = jstring_to_string(env, track_uri);
    let Some(session) = current_session() else {
        return string_to_jstring(env, &json!({ "url": "" }).to_string());
    };
    let out = rt().block_on(async {
        let api = ApiClient::from_session(&session);
        let pf = Pathfinder::new(api);
        match canvas::load_canvas(&pf, &uri).await {
            Ok(Some(c)) => json!({
                "url": c.url.unwrap_or_default(),
                "kind": c.kind,
                "uri": c.uri
            })
            .to_string(),
            _ => json!({ "url": "" }).to_string(),
        }
    });
    string_to_jstring(env, &out)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeConfigureDspV2(
    env: *mut JNIEnv,
    _class: *mut c_void,
    enabled: u8,
    gains_json: *mut c_void,
    pitch_semitones: c_float,
    speed: c_float,
    link_pitch_speed: u8,
    effect_mask: c_int,
    reverb_mix: c_float,
    rotation_8d_secs: c_float,
) {
    let Some(p) = current_player() else {
        return;
    };
    let raw = jstring_to_string(env, gains_json);
    let parsed: Vec<f32> = serde_json::from_str(&raw).unwrap_or_default();
    let mut gains12 = [0.0f32; 12];
    if parsed.len() == 12 {
        for (i, v) in parsed.iter().enumerate() {
            gains12[i] = v.clamp(-EQ_MAX_DB, EQ_MAX_DB);
        }
    } else {
        for (i, band_idx) in BASIC.into_iter().enumerate() {
            if let Some(v) = parsed.get(i) {
                gains12[band_idx] = v.clamp(-EQ_MAX_DB, EQ_MAX_DB);
            }
        }
    }
    let cfg = EqConfig {
        enabled: enabled != 0,
        gains: gains12,
        preamp: Some(0.0),
        effect: EqEffect::None,
        pitch_semitones: pitch_semitones.clamp(-12.0, 12.0),
        pitch_current_only: false,
    };
    let extras = DspExtras {
        speed: speed.clamp(0.5, 2.0),
        link_pitch_speed: link_pitch_speed != 0,
        effect_mask: effect_mask.max(0) as u32,
        reverb_mix: reverb_mix.clamp(0.0, 0.75),
        rotation_8d_secs: rotation_8d_secs.clamp(4.0, 16.0),
    };
    p.equalizer().set_extras(extras);
    p.equalizer().configure(cfg);
    log_android(
        4,
        &format!(
            "DSPv2 enabled={} speed={:.2}x link={} pitch={:+.1} mask=0x{:x} rev={:.2} 8d={:.1}s",
            cfg.enabled, extras.speed, extras.link_pitch_speed, cfg.pitch_semitones, extras.effect_mask, extras.reverb_mix, extras.rotation_8d_secs
        ),
    );
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeConfigureDsp(
    env: *mut JNIEnv,
    _class: *mut c_void,
    enabled: u8,
    gains_json: *mut c_void,
    pitch_semitones: c_float,
    effect_index: c_int,
) {
    let Some(p) = current_player() else {
        return;
    };
    let raw = jstring_to_string(env, gains_json);
    let parsed: Vec<f32> = serde_json::from_str(&raw).unwrap_or_default();
    let mut gains12 = [0.0f32; 12];
    if parsed.len() == 12 {
        for (i, v) in parsed.iter().enumerate() {
            gains12[i] = v.clamp(-EQ_MAX_DB, EQ_MAX_DB);
        }
    } else {
        for (i, band_idx) in BASIC.into_iter().enumerate() {
            if let Some(v) = parsed.get(i) {
                gains12[band_idx] = v.clamp(-EQ_MAX_DB, EQ_MAX_DB);
            }
        }
    }
    let cfg = EqConfig {
        enabled: enabled != 0,
        gains: gains12,
        preamp: Some(0.0),
        effect: EqEffect::from_index(effect_index.max(0) as usize),
        pitch_semitones: pitch_semitones.clamp(-12.0, 12.0),
        pitch_current_only: false,
    };
    p.equalizer().configure(cfg);
    log_android(
        4,
        &format!(
            "DSP configured enabled={} pitch={} effect={:?}",
            cfg.enabled, cfg.pitch_semitones, cfg.effect
        ),
    );
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeSetEqualizer(
    env: *mut JNIEnv,
    _class: *mut c_void,
    enabled: u8,
    gains_json: *mut c_void,
) {
    let Some(p) = current_player() else {
        return;
    };
    let raw = jstring_to_string(env, gains_json);
    let parsed: Vec<f32> = serde_json::from_str(&raw).unwrap_or_default();
    let mut gains = [0.0f32; EQ_BANDS];
    for (i, v) in parsed.iter().take(EQ_BANDS).enumerate() {
        gains[i] = v.clamp(-EQ_MAX_DB, EQ_MAX_DB);
    }
    p.send(PlayerCommand::SetEqualizer {
        enabled: enabled != 0,
        gains,
    });
    log_android(4, &format!("EQ updated enabled={} gains={:?}", enabled != 0, gains));
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeSetTrackLiked(
    env: *mut JNIEnv,
    _class: *mut c_void,
    track_uri: *mut c_void,
    liked: u8,
) -> u8 {
    let uri = jstring_to_string(env, track_uri);
    let Some(session) = current_session() else {
        return 0;
    };
    let ok = rt().block_on(async {
        let api = ApiClient::from_session(&session);
        let uris = vec![uri];
        if liked != 0 {
            actions::like_tracks(&api, &uris).await.is_ok()
        } else {
            actions::unlike_tracks(&api, &uris).await.is_ok()
        }
    });
    u8::from(ok)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativePinnedSizeBytes(
    _env: *mut JNIEnv,
    _class: *mut c_void,
) -> c_longlong {
    let dir = AudioCache::default_dir().pinned_dir();
    let total: u64 = std::fs::read_dir(&dir)
        .ok()
        .into_iter()
        .flatten()
        .flatten()
        .filter_map(|e| e.metadata().ok())
        .filter(|m| m.is_file())
        .map(|m| m.len())
        .sum();
    total as c_longlong
}

#[no_mangle]
pub extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeRemoveAllPins(
    _env: *mut JNIEnv,
    _class: *mut c_void,
) {
    let cache = AudioCache::default_dir();
    let keep = HashSet::new();
    cache.remove_pins_not_in(&keep);
    let _ = std::fs::remove_file(OfflineManifest::default_path());
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeCreatePlaylist(
    env: *mut JNIEnv,
    _class: *mut c_void,
    name: *mut c_void,
    track_uris_json: *mut c_void,
) -> *mut c_void {
    let pl_name = jstring_to_string(env, name);
    let uris_raw = jstring_to_string(env, track_uris_json);
    let uris: Vec<String> = serde_json::from_str(&uris_raw).unwrap_or_default();
    let Some(session) = current_session() else {
        return string_to_jstring(env, &json_err("Not signed in"));
    };
    let username = session.username().unwrap_or_default();
    let out = rt().block_on(async {
        let api = ApiClient::from_session(&session);
        match actions::create_playlist(&api, &username, &pl_name, RootlistPosition::Top).await {
            Ok(uri) => {
                if !uris.is_empty() {
                    let _ = actions::add_to_playlist(&api, &uri, &uris, PlaylistPosition::Bottom, None).await;
                }
                json!({ "ok": true, "uri": uri, "added": uris.len() }).to_string()
            }
            Err(e) => json_err(e),
        }
    });
    string_to_jstring(env, &out)
}

// ---------------------------------------------------------------------------
// Spotify Connect Devices, Transfer & Real Presence Reporting (Discord/Stats)
// ---------------------------------------------------------------------------

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeListDevices(
    env: *mut JNIEnv,
    _class: *mut c_void,
) -> *mut c_void {
    let Some(session) = current_session() else {
        return string_to_jstring(env, &json!({ "devices": [] }).to_string());
    };
    let out = rt().block_on(async {
        let api = ApiClient::from_session(&session);
        match api.get_json("https://api.spotify.com/v1/me/player/devices").await {
            Ok(v) => {
                let arr = v
                    .get("devices")
                    .and_then(|d| d.as_array())
                    .cloned()
                    .unwrap_or_default();
                json!({ "devices": arr }).to_string()
            }
            Err(e) => json!({ "devices": [], "error": e.to_string() }).to_string(),
        }
    });
    string_to_jstring(env, &out)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeTransferPlayback(
    env: *mut JNIEnv,
    _class: *mut c_void,
    device_id: *mut c_void,
) -> *mut c_void {
    let id = jstring_to_string(env, device_id);
    let Some(session) = current_session() else {
        return string_to_jstring(env, &json_err("Not signed in"));
    };
    let out = rt().block_on(async {
        let api = ApiClient::from_session(&session);
        let token = match session.token().await {
            Ok(t) => t,
            Err(e) => return json_err(e),
        };
        let body = json!({
            "device_ids": [id],
            "play": true
        });
        let client = meowtify_core::proxy::client_builder().build();
        let Ok(client) = client else {
            return json_err("HTTP client failed");
        };
        match client
            .put("https://api.spotify.com/v1/me/player")
            .bearer_auth(token)
            .json(&body)
            .send()
            .await
        {
            Ok(resp) if resp.status().is_success() => {
                let _ = api;
                json!({ "ok": true }).to_string()
            }
            Ok(resp) => json_err(format!("Transfer failed (HTTP {})", resp.status().as_u16())),
            Err(e) => json_err(e),
        }
    });
    string_to_jstring(env, &out)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeReportPresenceV2(
    env: *mut JNIEnv,
    _class: *mut c_void,
    track_uri: *mut c_void,
    context_uri: *mut c_void,
    title: *mut c_void,
    artist: *mut c_void,
    album: *mut c_void,
    art_url: *mut c_void,
    duration_ms: c_longlong,
    position_ms: c_longlong,
    is_playing: u8,
) -> u8 {
    let Some(session) = current_session() else {
        return 0;
    };
    let snap = connect::PresenceSnapshot {
        track_uri: jstring_to_string(env, track_uri),
        context_uri: jstring_to_string(env, context_uri),
        title: jstring_to_string(env, title),
        artist: jstring_to_string(env, artist),
        album: jstring_to_string(env, album),
        art_url: jstring_to_string(env, art_url),
        duration_ms: duration_ms.max(0),
        position_ms: position_ms.max(0),
        is_playing: is_playing != 0,
        volume: 1.0,
    };
    connect::publish(session, snap);
    1
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_meowtify_mobile_data_MeowtifyNative_nativeReportPresence(
    env: *mut JNIEnv,
    _class: *mut c_void,
    track_uri: *mut c_void,
    context_uri: *mut c_void,
    position_ms: c_longlong,
    is_playing: u8,
) -> u8 {
    let Some(session) = current_session() else {
        return 0;
    };
    let snap = connect::PresenceSnapshot {
        track_uri: jstring_to_string(env, track_uri),
        context_uri: jstring_to_string(env, context_uri),
        title: String::new(),
        artist: String::new(),
        album: String::new(),
        art_url: String::new(),
        duration_ms: 0,
        position_ms: position_ms.max(0),
        is_playing: is_playing != 0,
        volume: 1.0,
    };
    connect::publish(session, snap);
    1
}
