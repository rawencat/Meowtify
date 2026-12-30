package com.meowtify.mobile.ui.screens.modals

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.meowtify.mobile.data.AuthInfo
import com.meowtify.mobile.ui.theme.LocalAccentColor
import com.meowtify.mobile.ui.theme.MeowtifyColors

/**
 * First-setup Spotify sign-in modal.
 * Requests a device pair code and launches the Spotify app directly (falling back to the browser
 * if Spotify is not installed).
 */
@Composable
fun FirstSetupLoginModal(
    auth: AuthInfo,
    onStartLogin: () -> Unit,
    onSkipOffline: () -> Unit
) {
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val device = auth.deviceAuth

    Dialog(
        onDismissRequest = onSkipOffline,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
    ) {
        Surface(
            color = Color(0xFF191919),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Welcome to Meowtify",
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Sign in with Spotify to load your real playlists, synced lyrics, downloads & profile.",
                    color = MeowtifyColors.TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(18.dp))

                if (device != null && device.userCode.isNotBlank()) {
                    Surface(
                        color = MeowtifyColors.SurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("PAIR CODE", color = MeowtifyColors.TextSecondary, fontSize = 11.sp, letterSpacing = 1.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = device.userCode,
                                color = accent,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 3.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Copied automatically when you open Spotify",
                                color = MeowtifyColors.TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            copyAndOpenSpotifyPairUrl(context, device.userCode, device.verificationUrl)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text("Open in Spotify App", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            openInBrowserOnly(context, device.userCode, device.verificationUrl)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open in Browser Instead", color = Color.White)
                    }
                    Spacer(Modifier.height(8.dp))
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Waiting for approval...", color = MeowtifyColors.TextSecondary, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                } else {
                    if (device?.error != null) {
                        Text(
                            text = device.error,
                            color = MeowtifyColors.Danger,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                    Button(
                        onClick = onStartLogin,
                        enabled = device?.isLoading != true,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        if (device?.isLoading == true) {
                            CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Sign in with Spotify", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onSkipOffline) {
                    Text("Continue offline", color = MeowtifyColors.TextSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}

private fun copyAndOpenSpotifyPairUrl(context: Context, userCode: String, rawUrl: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Spotify Pair Code", userCode))

    val uri = Uri.parse(rawUrl.ifBlank { "https://accounts.spotify.com/activate" })
    // Try opening directly in the installed Spotify app first
    val spotifyIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage("com.spotify.music")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val opened = runCatching {
        context.startActivity(spotifyIntent)
        true
    }.getOrDefault(false)

    if (!opened) {
        openInBrowserOnly(context, userCode, rawUrl)
    }
}

private fun openInBrowserOnly(context: Context, userCode: String, rawUrl: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Spotify Pair Code", userCode))
    val uri = Uri.parse(rawUrl.ifBlank { "https://accounts.spotify.com/activate" })
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
