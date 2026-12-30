package com.mystify.mobile.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mystify.mobile.data.DjVoiceEngine
import com.mystify.mobile.data.MystifyNative
import com.mystify.mobile.data.MystifyUiState
import com.mystify.mobile.ui.theme.LocalAccentColor
import com.mystify.mobile.ui.theme.MystifyColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private data class DjMessage(
    val text: String,
    val fromUser: Boolean,
    val suggestedPlaylist: String? = null
)

/**
 * Custom AI DJ & Playlist Builder powered by Gemini Web Browser Auth (free Google account,
 * NO API key, NO credits) + Edge-TTS realistic neural voice (`es-MX-DaliaNeural`).
 * Opens like a playlist with live DJ transcript, chat input, and one-tap Gemini Web auth tab.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GeminiDjScreen(
    state: MystifyUiState,
    onBack: () -> Unit,
    onPlayCollectionByTitle: (String) -> Unit,
    onCreateSpotifyPlaylist: (String, List<String>) -> Unit,
    onPlaySearchQuery: (String) -> Unit
) {
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val voiceEngine = remember { DjVoiceEngine(context) }

    var showBrowserTab by remember { mutableStateOf(false) }
    var voiceEnabled by remember { mutableStateOf(true) }
    var inputText by remember { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isThinking by remember { mutableStateOf(false) }

    val initialGreeting = remember(state.stats, state.collections) {
        val fav = state.collections.firstOrNull()?.title ?: "Liked Songs"
        val topArtist = state.stats.topArtists.firstOrNull()?.first
        if (topArtist != null) {
            "Hey! Soy tu DJ. Vi que has escuchado mucho a $topArtist. ¿Quieres que ponga \"$fav\" o armamos una playlist nueva usando tu sesión de Gemini Web?"
        } else {
            "Hey! Soy tu DJ con Gemini Web (gratis, sin API key). Escríbeme qué vibe quieres, arma una playlist basada en tus favoritas, o toca 'Gemini Auth' arriba para iniciar sesión con tu cuenta de Google."
        }
    }

    var messages by remember {
        mutableStateOf(listOf(DjMessage(text = initialGreeting, fromUser = false)))
    }

    DisposableEffect(Unit) {
        onDispose { voiceEngine.release() }
    }

    BackHandler {
        if (showBrowserTab) showBrowserTab = false else onBack()
    }

    fun speakIfOn(text: String) {
        if (voiceEnabled) {
            scope.launch { voiceEngine.speak(text) }
        }
    }

    fun buildDjPrompt(userMsg: String): String {
        val topArtists = state.stats.topArtists.take(5).joinToString(", ") { it.first }.ifBlank { "variados" }
        val topTracks = state.stats.topTracks.take(5).joinToString(", ") { it.first }.ifBlank { "variadas" }
        val playlists = state.collections.take(8).joinToString(", ") { it.title }.ifBlank { "Liked Songs" }
        return "Actúa como un DJ de radio musical carismático y breve en español (máx 2 oraciones). " +
            "Stats del usuario -> Artistas top: $topArtists. Canciones top: $topTracks. " +
            "Playlists: $playlists. " +
            "Si pide poner música, menciona el nombre exacto de una canción/artista o playlist. " +
            "Usuario dice: $userMsg"
    }

    fun sendToGeminiOrLocalDj(userMsg: String) {
        val trimmed = userMsg.trim()
        if (trimmed.isEmpty()) return
        messages = messages + DjMessage(text = trimmed, fromUser = true)
        inputText = ""
        isThinking = true

        val wv = webViewRef
        if (wv != null && !state.isOffline) {
            val prompt = buildDjPrompt(trimmed)
                .replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\n", " ")
            // Inject prompt into signed-in gemini.google.com WebView
            val js = """
                (function() {
                    const box = document.querySelector('div[contenteditable="true"], textarea, rich-textarea p');
                    if (!box) return 'NO_BOX';
                    box.focus();
                    document.execCommand('insertText', false, '$prompt');
                    const btn = document.querySelector('button[aria-label*="Send"], button[aria-label*="Enviar"], button.send-button');
                    if (btn) { btn.click(); return 'SENT'; }
                    return 'TYPED';
                })();
            """.trimIndent()
            wv.evaluateJavascript(js) { res ->
                if (res != null && (res.contains("SENT") || res.contains("TYPED"))) {
                    scope.launch {
                        delay(4500L)
                        wv.evaluateJavascript(
                            "(function(){ const els = document.querySelectorAll('message-content, .model-response-text'); return els.length ? els[els.length-1].innerText : ''; })()"
                        ) { replyRaw ->
                            val reply = replyRaw
                                ?.trim('"')
                                ?.replace("\\n", "\n")
                                ?.replace("\\\"", "\"")
                                .orEmpty()
                                .ifBlank { "Listo, ahí te va una de tus playlists favoritas." }
                            isThinking = false
                            messages = messages + DjMessage(text = reply, fromUser = false)
                            speakIfOn(reply)
                        }
                    }
                } else {
                    // Graceful local DJ fallback when Gemini browser isn't signed in yet
                    scope.launch {
                        val reply = handleLocalDjAction(trimmed, state, onPlayCollectionByTitle, onCreateSpotifyPlaylist, onPlaySearchQuery)
                        isThinking = false
                        messages = messages + DjMessage(text = reply, fromUser = false)
                        speakIfOn(reply)
                    }
                }
            }
        } else {
            scope.launch {
                val reply = handleLocalDjAction(trimmed, state, onPlayCollectionByTitle, onCreateSpotifyPlaylist, onPlaySearchQuery)
                isThinking = false
                messages = messages + DjMessage(text = reply, fromUser = false)
                speakIfOn(reply)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1F3B5E), MystifyColors.Background, MystifyColors.Background),
                    endY = 700f
                )
            )
            .safeDrawingPadding()
    ) {
        // Header styled like a playlist
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2E7DF6), Color(0xFF8B5CF6)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("AI DJ • Gemini", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Free Web OAuth + Edge-TTS", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
            }
            IconButton(onClick = {
                voiceEnabled = !voiceEnabled
                if (!voiceEnabled) voiceEngine.stop()
            }) {
                Icon(
                    imageVector = if (voiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = "Toggle DJ Voice",
                    tint = if (voiceEnabled) accent else Color.White.copy(alpha = 0.5f)
                )
            }
            OutlinedButton(
                onClick = { showBrowserTab = !showBrowserTab },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Filled.Public, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (showBrowserTab) "DJ" else "Auth", color = Color.White, fontSize = 12.sp)
            }
        }

        // Hidden-or-visible persistent Gemini WebView (keeps Google OAuth cookies!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (showBrowserTab) 1f else 0.001f)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.userAgentString = settings.userAgentString.replace("; wv", "")
                        webViewClient = WebViewClient()
                        webChromeClient = WebChromeClient()
                        loadUrl("https://gemini.google.com/app")
                        webViewRef = this
                    }
                }
            )
        }

        if (!showBrowserTab) {
            // Quick DJ action chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MystifyColors.SurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable { sendToGeminiOrLocalDj("Pon una de mis playlists favoritas") }
                ) {
                    Text("🎵 Favorita", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                }
                Surface(
                    color = MystifyColors.SurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable { sendToGeminiOrLocalDj("Arma una playlist nueva basada en mis stats") }
                ) {
                    Text("✨ Crear playlist", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                }
                Surface(
                    color = MystifyColors.SurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable {
                        val lastDj = messages.lastOrNull { !it.fromUser }?.text ?: initialGreeting
                        speakIfOn(lastDj)
                    }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.RecordVoiceOver, null, tint = accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hablar", color = Color.White, fontSize = 12.sp)
                    }
                }
            }

            // Live DJ transcript chat
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { msg ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (msg.fromUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            color = if (msg.fromUser) accent else Color(0xFF1F2A3A),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(0.86f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                if (!msg.fromUser) {
                                    Text("DJ GEMINI", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                                    Spacer(Modifier.height(3.dp))
                                }
                                Text(
                                    text = msg.text,
                                    color = if (msg.fromUser) Color.Black else Color.White,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
                if (isThinking) {
                    item {
                        Text("DJ pensando…", color = MystifyColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(6.dp))
                    }
                }
            }

            // DJ Chat input bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Háblale al DJ (pide vibe, canción o playlist)…") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF1E2228),
                        unfocusedContainerColor = Color(0xFF1E2228),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .clickable { sendToGeminiOrLocalDj(inputText) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.Black)
                }
            }
        }
    }
}

private suspend fun handleLocalDjAction(
    userMsg: String,
    state: MystifyUiState,
    onPlayCollectionByTitle: (String) -> Unit,
    onCreateSpotifyPlaylist: (String, List<String>) -> Unit,
    onPlaySearchQuery: (String) -> Unit
): String {
    val q = userMsg.lowercase()
    return when {
        q.contains("crea") || q.contains("arma") || q.contains("playlist nueva") -> {
            val topUris = state.tracks.values.take(10).map { it.uri }
            val name = "DJ Mix • ${state.stats.topArtists.firstOrNull()?.first ?: "Vibes"}"
            if (topUris.isNotEmpty() && state.auth.loggedIn) {
                withContext(Dispatchers.IO) {
                    onCreateSpotifyPlaylist(name, topUris)
                }
                "¡Listo! Ya creé la playlist \"$name\" con ${topUris.size} rolas basadas en tus gustos."
            } else {
                "Necesito que inicies sesión en Spotify y abras alguna playlist para armar tu mezcla."
            }
        }
        q.contains("favorit") || q.contains("playlist") -> {
            val fav = state.recentFourCollections.firstOrNull() ?: state.collections.firstOrNull()
            if (fav != null) {
                withContext(Dispatchers.Main) { onPlayCollectionByTitle(fav.title) }
                "Ahora vamos con una de tus playlists favoritas: ${fav.title}. ¡Súbele!"
            } else {
                "Aún no veo playlists cargadas en tu biblioteca."
            }
        }
        else -> {
            withContext(Dispatchers.IO) {
                val raw = MystifyNative.search(userMsg)
                val obj = runCatching { JSONObject(raw) }.getOrNull()
                val tracks = obj?.optJSONArray("tracks")
                if (tracks != null && tracks.length() > 0) {
                    val first = tracks.getJSONObject(0)
                    val title = first.optString("title")
                    val artist = first.optString("artist_names")
                    withContext(Dispatchers.Main) { onPlaySearchQuery(userMsg) }
                    "Me late esa vibe. Ahí te va \"$title\" de $artist."
                } else {
                    "Te escucho. Inicia sesión en la pestaña 'Auth' con tu cuenta gratis de Google para respuestas completas de Gemini."
                }
            }
        }
    }
}
