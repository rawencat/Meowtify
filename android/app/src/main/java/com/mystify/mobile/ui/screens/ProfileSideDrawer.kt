package com.mystify.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mystify.mobile.data.ChatThread
import com.mystify.mobile.data.MystifyUiState
import com.mystify.mobile.ui.components.ArtworkBox
import com.mystify.mobile.ui.components.ProfileAvatar
import com.mystify.mobile.ui.theme.LocalAccentColor
import com.mystify.mobile.ui.theme.LocalUiEnv
import com.mystify.mobile.ui.theme.MystifyColors

/**
 * Spotify-style Profile Side Menu matching Image 1:
 * PFP + username, Listening stats, Recents, Your Updates, Settings & privacy,
 * Friend Activity horizontal avatars with mini album covers, and Messages / Chats.
 */
@Composable
fun ProfileSideDrawer(
    state: MystifyUiState,
    onDismiss: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenRecents: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDownloads: () -> Unit = {},
    onOpenLogin: () -> Unit,
    onSendChatMessage: (String, String) -> Unit
) {
    val accent = LocalAccentColor.current
    val env = LocalUiEnv.current
    var activeChatId by remember { mutableStateOf<String?>(null) }
    val activeChat = activeChatId?.let { id -> state.chats.find { it.id == id } }

    BackHandler {
        if (activeChat != null) activeChatId = null else onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .pointerInput(Unit) {
                detectTapGestures { onDismiss() }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, _ -> }
            }
    ) {
        Surface(
            color = env.panelColor(Color(0xFF1F1F1F)),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .fillMaxHeight()
                .pointerInput(Unit) { detectTapGestures { } }
        ) {
            if (activeChat != null) {
                ChatDetailView(
                    thread = activeChat,
                    onBack = { activeChatId = null },
                    onSend = { msg -> onSendChatMessage(activeChat.id, msg) }
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    // Profile Header (PFP + Name + View profile)
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (!state.auth.loggedIn) onOpenLogin() }
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProfileAvatar(
                                avatarUrl = state.auth.avatarUrl,
                                name = state.auth.displayName ?: state.auth.username ?: "M",
                                size = 54.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.auth.displayName ?: state.auth.username ?: "Guest",
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (state.auth.loggedIn) "View profile" else "Tap to sign in with Spotify",
                                    color = MystifyColors.TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    // Add account row
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenLogin() }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2D2D2D)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = MystifyColors.TextSecondary)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text("Add account", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Text("Connect or switch Spotify account", color = MystifyColors.TextSecondary, fontSize = 12.sp)
                            }
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 6.dp))
                    }

                    // Menu entries
                    item {
                        DrawerMenuItem(Icons.AutoMirrored.Filled.ShowChart, "Listening stats", onOpenStats)
                        DrawerMenuItem(Icons.Filled.History, "Recents", onOpenRecents)
                        DrawerMenuItem(Icons.Filled.Campaign, "Downloads & Offline", onOpenDownloads)
                        DrawerMenuItem(Icons.Filled.Settings, "Settings and privacy", onOpenSettings)
                    }

                    // Friend Activity Row (matching Image 1)
                    item {
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(68.dp)
                                ) {
                                    Box(modifier = Modifier.size(58.dp)) {
                                        ProfileAvatar(
                                            avatarUrl = state.auth.avatarUrl,
                                            name = state.auth.displayName ?: "You",
                                            size = 54.dp,
                                            modifier = Modifier.align(Alignment.Center)
                                        )
                                        if (state.currentTrack() != null) {
                                            ArtworkBox(
                                                colorStart = state.currentTrack()!!.artColorStart,
                                                colorEnd = state.currentTrack()!!.artColorEnd,
                                                size = 24.dp,
                                                cornerRadius = 4.dp,
                                                artUrl = state.currentTrack()!!.artUrl,
                                                modifier = Modifier.align(Alignment.BottomEnd)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text("Activity", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        if (state.auth.loggedIn) "On" else "Off",
                                        color = MystifyColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            items(state.friends) { fr ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(74.dp)
                                ) {
                                    Box(modifier = Modifier.size(58.dp)) {
                                        ProfileAvatar(
                                            avatarUrl = fr.userAvatar,
                                            name = fr.userName,
                                            size = 54.dp,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .then(
                                                    if (fr.playing) Modifier.border(2.dp, accent, CircleShape) else Modifier
                                                )
                                        )
                                        ArtworkBox(
                                            colorStart = 0xFF2E2E2E,
                                            colorEnd = 0xFF141414,
                                            size = 24.dp,
                                            cornerRadius = 4.dp,
                                            artUrl = fr.artUrl,
                                            modifier = Modifier.align(Alignment.BottomEnd)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        fr.userName,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        fr.trackTitle,
                                        color = if (fr.playing) accent else MystifyColors.TextSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Messages / Chats Header
                    item {
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Messages",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Filled.EditNote, contentDescription = "New message", tint = MystifyColors.TextSecondary)
                        }
                    }

                    if (state.chats.isEmpty()) {
                        item {
                            Text(
                                text = "No conversations yet. Connect Spotify to see friends & share songs.",
                                color = MystifyColors.TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    } else {
                        items(state.chats, key = { it.id }) { thread ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeChatId = thread.id }
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProfileAvatar(
                                    avatarUrl = thread.avatarUrl,
                                    name = thread.name,
                                    size = 46.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = thread.name,
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = thread.lastMessage,
                                        color = MystifyColors.TextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = thread.dateLabel,
                                    color = MystifyColors.TextMuted,
                                    fontSize = 11.sp
                                )
                                if (thread.unreadCount > 0) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF2D7EF7)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${thread.unreadCount}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerMenuItem(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(23.dp))
        Spacer(Modifier.width(16.dp))
        Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ChatDetailView(
    thread: ChatThread,
    onBack: () -> Unit,
    onSend: (String) -> Unit
) {
    val accent = LocalAccentColor.current
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            ProfileAvatar(avatarUrl = thread.avatarUrl, name = thread.name, size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Text(thread.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (thread.sharedTrack != null) {
                item {
                    Surface(
                        color = MystifyColors.SurfaceElevated,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Shared track: ${thread.sharedTrack}",
                            color = MystifyColors.TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            items(thread.messages) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.fromMe) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Surface(
                        color = if (msg.fromMe) accent else MystifyColors.SurfaceElevated,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = if (msg.fromMe) Color.Black else Color.White,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Message ${thread.name}...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF2B2B2B),
                    unfocusedContainerColor = Color(0xFF2B2B2B),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                if (draft.isNotBlank()) {
                    onSend(draft)
                    draft = ""
                }
            }) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = accent)
            }
        }
    }
}
