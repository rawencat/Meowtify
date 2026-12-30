package com.meowtify.mobile.ui.screens.modals

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meowtify.mobile.data.AppReleaseInfo
import com.meowtify.mobile.ui.theme.LocalAccentColor

@Composable
fun UpdateDialog(
    release: AppReleaseInfo,
    isDownloading: Boolean,
    downloadedBytes: Long,
    totalBytes: Long,
    error: String?,
    needsPermission: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalAccentColor.current
    val frac = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        containerColor = Color(0xFF1A1A1E),
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = "Meowtify ${release.version} available",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (release.changelog.isNotBlank()) {
                    Text(
                        text = release.changelog,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(12.dp))
                }
                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { frac },
                        color = accent,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth().height(5.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    val mbDone = downloadedBytes / (1024f * 1024f)
                    val mbTot = if (totalBytes > 0) totalBytes / (1024f * 1024f) else 0f
                    Text(
                        text = if (mbTot > 0f) "%.1f / %.1f MB".format(mbDone, mbTot) else "%.1f MB".format(mbDone),
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp
                    )
                }
                if (needsPermission) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Allow installing unknown apps for Meowtify, then tap Install again.",
                        color = Color(0xFFFFD166),
                        fontSize = 12.5.sp
                    )
                }
                if (!error.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(text = error, color = Color(0xFFFF6B6B), fontSize = 12.5.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isDownloading,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = when {
                        isDownloading -> "Downloading..."
                        needsPermission -> "Open settings"
                        else -> "Download & Install"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isDownloading) {
                Text("Later", color = Color.White.copy(alpha = 0.72f))
            }
        }
    )
}
