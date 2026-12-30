package com.meowtify.mobile.ui.screens.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meowtify.mobile.data.ConnectDevice
import com.meowtify.mobile.ui.theme.LocalAccentColor
import com.meowtify.mobile.ui.theme.LocalUiEnv
import com.meowtify.mobile.ui.theme.MeowtifyColors

/**
 * Clean Modal Bottom Sheet for the Sleep Timer.
 * Lets the user pick exact minutes, end of track, or turn the timer off.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerModal(
    currentMinutes: Int,
    sleepEndOfTrack: Boolean,
    onSelectMinutes: (Int) -> Unit,
    onSelectEndOfTrack: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalAccentColor.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1A1E),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                Icon(Icons.Outlined.Timer, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text("Sleep Timer", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            listOf(5, 10, 15, 30, 45, 60).forEach { mins ->
                val selected = !sleepEndOfTrack && currentMinutes == mins
                TimerRow(label = "$mins minutes", selected = selected, accent = accent) {
                    onSelectMinutes(mins)
                    onDismiss()
                }
            }
            TimerRow(label = "End of track", selected = sleepEndOfTrack, accent = accent) {
                onSelectEndOfTrack()
                onDismiss()
            }

            if (currentMinutes != 0 || sleepEndOfTrack) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MeowtifyColors.Danger.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectMinutes(0)
                            onDismiss()
                        }
                ) {
                    Text(
                        text = "Turn off timer",
                        color = MeowtifyColors.Danger,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 13.dp, horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerRow(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (selected) accent else Color.White,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * Spotify Connect Devices Modal Bottom Sheet.
 * Lists this phone + live Spotify Connect devices and transfers playback when tapped.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectDevicesModal(
    devices: List<ConnectDevice>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onSelectDevice: (ConnectDevice) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalAccentColor.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1A1E),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Connect to a device", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Active presence syncs to Spotify & Discord", color = Color(0xFF9A9AA2), fontSize = 11.5.sp)
                }
                IconButton(onClick = onRefresh) {
                    if (isLoading) {
                        CircularProgressIndicator(color = accent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh devices", tint = Color.White)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Spacer(Modifier.height(8.dp))

            val env = LocalUiEnv.current
            val phoneLabel = if (env.showMeowtifyExtras) "This phone (Meowtify)" else "This phone"
            val list = devices.ifEmpty {
                listOf(ConnectDevice("this_phone", phoneLabel, "Smartphone", isActive = true, isThisPhone = true))
            }
            list.forEach { dev ->
                val icon = when (dev.type.lowercase()) {
                    "computer" -> Icons.Filled.Computer
                    "tv" -> Icons.Filled.Tv
                    "smartphone" -> Icons.Filled.Smartphone
                    else -> Icons.Filled.Speaker
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (dev.isActive) accent.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable {
                            onSelectDevice(dev)
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (dev.isActive) accent else Color(0xFF28282E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = if (dev.isActive) Color.Black else Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val displayName = if (dev.isThisPhone && !env.showMeowtifyExtras) "This phone" else dev.name
                        Text(displayName, color = if (dev.isActive) accent else Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        Text(if (dev.isActive) "Active • ${dev.type}" else dev.type, color = Color(0xFF9A9AA2), fontSize = 12.sp)
                    }
                    if (dev.isActive) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
