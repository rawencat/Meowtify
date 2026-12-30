//! Real Spotify Connect State publisher + protobuf presence/history reporter for Android.
//! Opens a persistent TLS WebSocket to `dealer.g2.spotify.com:443`, obtains `Spotify-Connection-Id`,
//! keeps the session alive with heartbeats, and pushes protobuf `PutStateRequest` updates to
//! `PUT /connect-state/v1/devices/{id}` so official Spotify (`/v1/me/player`) and Discord Rich
//! Presence display the live track, album art, artist, and progress bar in real time.

use futures_util::{SinkExt, StreamExt};
use meowtify_core::{user_data, AuthSession};
use reqwest::header::HeaderValue;
use std::sync::{Mutex, OnceLock};
use std::time::{Duration, SystemTime, UNIX_EPOCH};
use tokio::sync::mpsc;
use tokio_tungstenite::{
    tungstenite::{
        handshake::{client::generate_key, derive_accept_key},
        protocol::Role,
        Message as Frame,
    },
    WebSocketStream,
};

const CONNECT_BASE: &str = "https://spclient.wg.spotify.com/connect-state/v1";
const PRESENCE_BASE: &str = "https://spclient.wg.spotify.com/presence2/publish/user/";
const RESUME_URL: &str = "https://spclient.wg.spotify.com/herodotus/spotify.resumption.v1.ResumePointRevisionService/CreateResumePointRevision";

#[derive(Clone, Debug)]
pub struct PresenceSnapshot {
    pub track_uri: String,
    pub context_uri: String,
    pub title: String,
    pub artist: String,
    pub album: String,
    pub art_url: String,
    pub duration_ms: i64,
    pub position_ms: i64,
    pub is_playing: bool,
    pub volume: f32,
}

enum Cmd {
    Publish(PresenceSnapshot),
    Disconnect,
}

struct ConnectHandle {
    tx: mpsc::UnboundedSender<Cmd>,
}

static HANDLE: OnceLock<Mutex<Option<ConnectHandle>>> = OnceLock::new();

fn handle_slot() -> &'static Mutex<Option<ConnectHandle>> {
    HANDLE.get_or_init(|| Mutex::new(None))
}

fn now_ms() -> u64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_millis() as u64)
        .unwrap_or(0)
}

pub fn publish(session: AuthSession, snap: PresenceSnapshot) {
    let tx = {
        let mut guard = handle_slot().lock().unwrap_or_else(|e| e.into_inner());
        if let Some(h) = guard.as_ref() {
            h.tx.clone()
        } else {
            let (tx, rx) = mpsc::unbounded_channel();
            let dev_id = user_data::stable_device_id();
            let sess_clone = session.clone();
            crate::rt().spawn(async move {
                run_loop(sess_clone, dev_id, rx).await;
            });
            *guard = Some(ConnectHandle { tx: tx.clone() });
            tx
        }
    };
    let _ = tx.send(Cmd::Publish(snap));
}

pub fn disconnect() {
    let maybe_tx = handle_slot()
        .lock()
        .unwrap_or_else(|e| e.into_inner())
        .take()
        .map(|h| h.tx);
    if let Some(tx) = maybe_tx {
        let _ = tx.send(Cmd::Disconnect);
    }
}

type Socket = WebSocketStream<reqwest::Upgraded>;

async fn open_dealer(session: &AuthSession) -> Result<(Socket, String), String> {
    let token = session.token().await.map_err(|e| format!("token: {e}"))?;
    let mut url = reqwest::Url::parse("https://dealer.g2.spotify.com:443/")
        .map_err(|e| format!("url: {e}"))?;
    url.query_pairs_mut().append_pair("access_token", &token);
    let ws_http = meowtify_core::proxy::client_builder()
        .http1_only()
        .redirect(reqwest::redirect::Policy::none())
        .build()
        .map_err(|e| format!("ws http: {e}"))?;

    let key = generate_key();
    let resp = ws_http
        .get(url)
        .header("Connection", "Upgrade")
        .header("Upgrade", "websocket")
        .header("Sec-WebSocket-Version", "13")
        .header("Sec-WebSocket-Key", &key)
        .header("User-Agent", meowtify_core::client::SPOTIFY_USER_AGENT)
        .header("App-Platform", "Win32")
        .header("Spotify-App-Version", meowtify_core::client::SPOTIFY_DESKTOP_VERSION)
        .send()
        .await
        .map_err(|_| "dealer handshake failed".to_string())?;
    let accept = resp.headers().get("Sec-WebSocket-Accept");
    if resp.status() != reqwest::StatusCode::SWITCHING_PROTOCOLS
        || accept.is_none_or(|a| a.as_bytes() != derive_accept_key(key.as_bytes()).as_bytes())
    {
        return Err(format!("dealer status {}", resp.status().as_u16()));
    }
    let upgraded = resp
        .upgrade()
        .await
        .map_err(|_| "dealer upgrade failed".to_string())?;
    let mut socket = WebSocketStream::from_raw_socket(upgraded, Role::Client, None).await;

    // Wait up to 8s for hello message carrying Spotify-Connection-Id
    let hello = tokio::time::timeout(Duration::from_secs(8), async {
        loop {
            match socket.next().await {
                Some(Ok(Frame::Text(txt))) => {
                    if let Ok(v) = serde_json::from_str::<serde_json::Value>(&txt) {
                        if let Some(id) = v["headers"]["Spotify-Connection-Id"]
                            .as_str()
                            .filter(|s| !s.is_empty())
                        {
                            return Ok(id.to_string());
                        }
                    }
                }
                Some(Ok(Frame::Close(_))) | None => return Err("dealer closed before hello".to_string()),
                _ => continue,
            }
        }
    })
    .await
    .map_err(|_| "dealer hello timeout".to_string())??;

    crate::log_android(4, &format!("Connect dealer connected (conn_id len={})", hello.len()));
    Ok((socket, hello))
}

fn build_http() -> Result<reqwest::Client, String> {
    let mut headers = reqwest::header::HeaderMap::new();
    headers.insert("app-platform", HeaderValue::from_static("Win32"));
    meowtify_core::proxy::client_builder()
        .timeout(Duration::from_secs(10))
        .redirect(reqwest::redirect::Policy::none())
        .default_headers(headers)
        .user_agent(meowtify_core::client::SPOTIFY_USER_AGENT)
        .build()
        .map_err(|e| format!("http: {e}"))
}

async fn run_loop(
    session: AuthSession,
    device_id: String,
    mut rx: mpsc::UnboundedReceiver<Cmd>,
) {
    let Ok(http) = build_http() else { return };
    let mut msg_id: u32 = 1;
    let mut last_snap: Option<PresenceSnapshot> = None;
    let mut last_track_uri = String::new();
    let mut socket_opt: Option<(Socket, String)> = None;
    let mut ping_interval = tokio::time::interval(Duration::from_secs(25));
    ping_interval.set_missed_tick_behavior(tokio::time::MissedTickBehavior::Delay);
    let mut reconnect_backoff_secs = 2u64;

    loop {
        if socket_opt.is_none() {
            match open_dealer(&session).await {
                Ok(pair) => {
                    socket_opt = Some(pair);
                    reconnect_backoff_secs = 2;
                    // Register device immediately with NEW_DEVICE (3)
                    if let Some((_, conn_id)) = socket_opt.as_ref() {
                        let body = encode_put_state(&device_id, last_snap.as_ref(), msg_id, 3, now_ms());
                        msg_id = msg_id.wrapping_add(1);
                        let _ = put_connect_state(&session, &http, &device_id, conn_id, body).await;
                    }
                }
                Err(e) => {
                    crate::log_android(5, &format!("Connect dealer retry in {reconnect_backoff_secs}s: {e}"));
                    tokio::select! {
                        cmd = rx.recv() => match cmd {
                            Some(Cmd::Publish(s)) => last_snap = Some(s),
                            Some(Cmd::Disconnect) | None => break,
                        },
                        _ = tokio::time::sleep(Duration::from_secs(reconnect_backoff_secs)) => {
                            reconnect_backoff_secs = (reconnect_backoff_secs * 2).min(30);
                        }
                    }
                    continue;
                }
            }
        }

        let Some((ref mut socket, ref conn_id)) = socket_opt else { continue };
        let conn_id = conn_id.clone();

        tokio::select! {
            cmd = rx.recv() => {
                match cmd {
                    Some(Cmd::Publish(snap)) => {
                        let track_changed = snap.track_uri != last_track_uri;
                        if track_changed {
                            last_track_uri = snap.track_uri.clone();
                        }
                        last_snap = Some(snap.clone());
                        let ts = now_ms();
                        let body = encode_put_state(&device_id, Some(&snap), msg_id, 4, ts);
                        msg_id = msg_id.wrapping_add(1);
                        let ok = put_connect_state(&session, &http, &device_id, &conn_id, body).await;
                        if !ok {
                            // Force dealer reconnect on next iteration if rejected
                            socket_opt = None;
                        }
                        if track_changed || snap.is_playing {
                            let _ = put_presence_proto(&session, &http, &snap, ts).await;
                        }
                    }
                    Some(Cmd::Disconnect) | None => {
                        let _ = delete_connect_device(&session, &http, &device_id, &conn_id).await;
                        let _ = socket.close(None).await;
                        break;
                    }
                }
            }
            _ = ping_interval.tick() => {
                if socket.send(Frame::Text("{\"type\":\"ping\"}".into())).await.is_err() {
                    crate::log_android(5, "Connect dealer ping failed, reconnecting");
                    socket_opt = None;
                }
            }
            frame = socket.next() => {
                match frame {
                    Some(Ok(Frame::Ping(p))) => {
                        if socket.send(Frame::Pong(p)).await.is_err() {
                            socket_opt = None;
                        }
                    }
                    Some(Ok(Frame::Close(_))) | Some(Err(_)) | None => {
                        crate::log_android(5, "Connect dealer disconnected, will reconnect");
                        socket_opt = None;
                    }
                    _ => {}
                }
            }
        }
    }
}

async fn put_connect_state(
    session: &AuthSession,
    http: &reqwest::Client,
    device_id: &str,
    conn_id: &str,
    body: Vec<u8>,
) -> bool {
    let Ok(token) = session.token().await else { return false };
    let url = format!("{CONNECT_BASE}/devices/{device_id}");
    match http
        .put(&url)
        .bearer_auth(&token)
        .header("X-Spotify-Connection-Id", conn_id)
        .header("Content-Type", "application/x-protobuf")
        .header("Accept", "application/x-protobuf")
        .header(reqwest::header::CONTENT_LENGTH, body.len())
        .body(body)
        .send()
        .await
    {
        Ok(resp) if resp.status().is_success() => {
            crate::log_android(4, &format!("Connect PUT state OK ({})", resp.status().as_u16()));
            true
        }
        Ok(resp) => {
            let code = resp.status().as_u16();
            crate::log_android(5, &format!("Connect PUT state HTTP {code}"));
            if code == 401 {
                let _ = session.refresh_after_unauthorized(&token).await;
            }
            false
        }
        Err(e) => {
            crate::log_android(5, &format!("Connect PUT state err: {e}"));
            false
        }
    }
}

async fn delete_connect_device(
    session: &AuthSession,
    http: &reqwest::Client,
    device_id: &str,
    conn_id: &str,
) -> bool {
    let Ok(token) = session.token().await else { return false };
    http.delete(format!("{CONNECT_BASE}/devices/{device_id}"))
        .bearer_auth(&token)
        .header("X-Spotify-Connection-Id", conn_id)
        .send()
        .await
        .is_ok_and(|r| r.status().is_success())
}

async fn put_presence_proto(
    session: &AuthSession,
    http: &reqwest::Client,
    snap: &PresenceSnapshot,
    ts_ms: u64,
) -> bool {
    let Ok(token) = session.token().await else { return false };
    let Some(user) = session.username().filter(|u| !u.is_empty()) else { return false };
    let ctx = if snap.context_uri.starts_with("spotify:") {
        snap.context_uri.as_str()
    } else {
        snap.track_uri.as_str()
    };

    // Exact wire format from crates/meowtify/src/connect/event_sender.rs
    let mut track = Vec::new();
    put_str(&mut track, 1, &snap.track_uri);
    put_str(&mut track, 2, ctx);
    put_varint_field(&mut track, 5, 0);
    let mut presence_payload = Vec::new();
    put_bytes(&mut presence_payload, 6, &track);

    let p_resp = http
        .put(format!("{PRESENCE_BASE}{user}"))
        .bearer_auth(&token)
        .header("Content-Type", "application/x-protobuf")
        .header("Accept", "application/x-protobuf")
        .body(presence_payload)
        .send()
        .await;
    if let Ok(ref r) = p_resp {
        if !r.status().is_success() {
            crate::log_android(5, &format!("Presence PUT HTTP {}", r.status().as_u16()));
        }
    }

    // Resume point revision (keeps Spotify Recently Played / Stats accurate)
    let mut snapshot = Vec::new();
    put_str(&mut snapshot, 6, &snap.track_uri);
    let mut revision = Vec::new();
    put_bytes(&mut revision, 2, &snapshot);
    let mut created = Vec::new();
    put_varint_field(&mut created, 1, ts_ms / 1000);
    put_varint_field(&mut created, 2, (ts_ms % 1000) * 1_000_000);
    put_bytes(&mut revision, 3, &created);
    let mut resume_payload = Vec::new();
    put_str(&mut resume_payload, 2, "spotify:list:play-history:v1");
    put_bytes(&mut resume_payload, 4, &revision);

    let _ = http
        .post(RESUME_URL)
        .bearer_auth(&token)
        .header("Content-Type", "application/x-protobuf")
        .header("Accept", "application/x-protobuf")
        .body(resume_payload)
        .send()
        .await;

    p_resp.is_ok_and(|r| r.status().is_success())
}

// ---------------------------------------------------------------------------
// Minimal zero-dependency protobuf wire encoder (verified against wire.proto)
// ---------------------------------------------------------------------------

fn put_varint(out: &mut Vec<u8>, mut v: u64) {
    loop {
        let b = (v & 0x7f) as u8;
        v >>= 7;
        if v == 0 {
            out.push(b);
            break;
        }
        out.push(b | 0x80);
    }
}

fn put_tag(out: &mut Vec<u8>, field: u32, wire: u8) {
    put_varint(out, ((field as u64) << 3) | (wire as u64));
}

fn put_varint_field(out: &mut Vec<u8>, field: u32, v: u64) {
    put_tag(out, field, 0);
    put_varint(out, v);
}

fn put_bool(out: &mut Vec<u8>, field: u32, v: bool) {
    if v {
        put_varint_field(out, field, 1);
    }
}

fn put_double(out: &mut Vec<u8>, field: u32, v: f64) {
    put_tag(out, field, 1);
    out.extend_from_slice(&v.to_le_bytes());
}

fn put_bytes(out: &mut Vec<u8>, field: u32, bytes: &[u8]) {
    put_tag(out, field, 2);
    put_varint(out, bytes.len() as u64);
    out.extend_from_slice(bytes);
}

fn put_str(out: &mut Vec<u8>, field: u32, s: &str) {
    if !s.is_empty() {
        put_bytes(out, field, s.as_bytes());
    }
}

fn put_map_entry(out: &mut Vec<u8>, field: u32, key: &str, val: &str) {
    if val.is_empty() {
        return;
    }
    let mut entry = Vec::new();
    put_str(&mut entry, 1, key);
    put_str(&mut entry, 2, val);
    put_bytes(out, field, &entry);
}

fn encode_capabilities() -> Vec<u8> {
    let mut c = Vec::new();
    put_bool(&mut c, 2, true); // can_be_player
    put_bool(&mut c, 7, true); // is_observable
    put_varint_field(&mut c, 8, 100); // volume_steps
    put_str(&mut c, 9, "audio/track");
    put_str(&mut c, 9, "audio/episode");
    put_bool(&mut c, 10, true); // command_acks
    put_bool(&mut c, 15, true); // supports_playlist_v2
    put_bool(&mut c, 16, true); // is_controllable
    put_bool(&mut c, 19, true); // supports_transfer_command
    put_bool(&mut c, 20, true); // supports_command_request
    put_bool(&mut c, 22, true); // needs_full_player_state
    put_bool(&mut c, 23, true); // supports_gzip_pushes
    put_bool(&mut c, 25, true); // supports_set_options_command
    put_bool(&mut c, 35, true); // supports_ping_request
    c
}

fn encode_device_info(device_id: &str, volume: f32) -> Vec<u8> {
    let mut d = Vec::new();
    put_bool(&mut d, 1, true); // can_play
    let vol_raw = (volume.clamp(0.0, 1.0) * 65535.0).round() as u64;
    put_varint_field(&mut d, 2, vol_raw);
    put_str(&mut d, 3, "Android");
    put_bytes(&mut d, 4, &encode_capabilities());
    put_str(&mut d, 6, meowtify_core::client::SPOTIFY_DESKTOP_VERSION);
    put_varint_field(&mut d, 7, 3); // DeviceType::SMARTPHONE
    put_str(&mut d, 9, "3.2.6");
    put_str(&mut d, 10, device_id);
    put_str(&mut d, 13, "65b708073fc0480ea92a077233ca87bd");
    put_str(&mut d, 14, "spotify");
    put_str(&mut d, 15, "Android phone");
    put_str(&mut d, 23, "premium");
    d
}

fn encode_provided_track(snap: &PresenceSnapshot) -> Vec<u8> {
    let mut t = Vec::new();
    put_str(&mut t, 1, &snap.track_uri);
    put_str(&mut t, 2, "context:0");
    put_map_entry(&mut t, 3, "title", &snap.title);
    put_map_entry(&mut t, 3, "artist_name", &snap.artist);
    put_map_entry(&mut t, 3, "album_title", &snap.album);
    if snap.duration_ms > 0 {
        put_map_entry(&mut t, 3, "duration", &snap.duration_ms.to_string());
    }
    if let Some(id) = snap.art_url.strip_prefix("https://i.scdn.co/image/") {
        put_map_entry(&mut t, 3, "image_url", &format!("spotify:image:{id}"));
    }
    put_str(&mut t, 6, "context");
    t
}

fn encode_remote_state(snap: &PresenceSnapshot, ts_ms: u64) -> Vec<u8> {
    let mut s = Vec::new();
    let ctx = if snap.context_uri.starts_with("spotify:") {
        snap.context_uri.as_str()
    } else {
        snap.track_uri.as_str()
    };
    put_varint_field(&mut s, 1, ts_ms); // timestamp
    put_str(&mut s, 2, ctx); // context_uri
    let track_bytes = encode_provided_track(snap);
    put_bytes(&mut s, 7, &track_bytes); // track
    put_double(&mut s, 9, if snap.is_playing { 1.0 } else { 0.0 }); // playback_speed
    put_varint_field(&mut s, 10, snap.position_ms.max(0) as u64); // position_as_of_timestamp
    if snap.duration_ms > 0 {
        put_varint_field(&mut s, 11, snap.duration_ms as u64); // duration
    }
    put_bool(&mut s, 12, true); // is_playing (track is active on device)
    put_bool(&mut s, 13, !snap.is_playing); // is_paused
    put_bool(&mut s, 14, false); // is_buffering
    put_str(&mut s, 23, "meowtify-android-session"); // session_id
    s
}

fn encode_put_state(
    device_id: &str,
    snap: Option<&PresenceSnapshot>,
    msg_id: u32,
    reason: u64,
    ts_ms: u64,
) -> Vec<u8> {
    let vol = snap.map_or(1.0, |s| s.volume);
    let mut dev = Vec::new();
    put_bytes(&mut dev, 1, &encode_device_info(device_id, vol));
    if let Some(s) = snap {
        if s.track_uri.starts_with("spotify:track:") || s.track_uri.starts_with("spotify:episode:") {
            put_bytes(&mut dev, 2, &encode_remote_state(s, ts_ms));
        }
    }

    let is_active = snap.is_some_and(|s| s.track_uri.starts_with("spotify:track:") || s.track_uri.starts_with("spotify:episode:"));

    let mut req = Vec::new();
    put_bytes(&mut req, 2, &dev); // device
    put_varint_field(&mut req, 3, 2); // MemberType::CONNECT_STATE
    put_bool(&mut req, 4, is_active); // is_active
    put_varint_field(&mut req, 5, reason); // put_state_reason
    put_varint_field(&mut req, 6, msg_id as u64); // message_id
    if is_active && snap.is_some_and(|s| s.is_playing) {
        put_varint_field(&mut req, 9, ts_ms); // started_playing_at
    }
    put_varint_field(&mut req, 12, ts_ms); // client_side_timestamp
    req
}
