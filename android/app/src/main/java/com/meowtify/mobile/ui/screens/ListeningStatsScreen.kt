package com.meowtify.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meowtify.mobile.data.ListeningStats
import com.meowtify.mobile.ui.theme.LocalAccentColor
import com.meowtify.mobile.ui.theme.LocalUiEnv
import com.meowtify.mobile.ui.theme.MeowtifyColors

@Composable
fun ListeningStatsScreen(
    stats: ListeningStats,
    onBack: () -> Unit
) {
    val accent = LocalAccentColor.current
    val env = LocalUiEnv.current
    BackHandler { onBack() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(env.screenBackground(MeowtifyColors.Background))
            .safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(4.dp))
                Text("Listening Stats", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(label = "Plays", value = "${stats.totalPlays}", accent = accent, modifier = Modifier.weight(1f))
                StatCard(label = "Minutes", value = "${stats.totalMinutes}", accent = accent, modifier = Modifier.weight(1f))
            }
        }

        item {
            Text("Top Tracks", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        }
        if (stats.topTracks.isEmpty()) {
            item {
                Text("Play some music to build your listening stats.", color = MeowtifyColors.TextSecondary, fontSize = 13.sp)
            }
        } else {
            itemsIndexed(stats.topTracks) { idx, (name, count) ->
                Surface(color = env.panelColor(MeowtifyColors.Surface), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${idx + 1}", color = accent, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(28.dp))
                        Text(name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Text("$count plays", color = MeowtifyColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            Text("Top Artists", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        }
        itemsIndexed(stats.topArtists) { idx, (name, count) ->
            Surface(color = MeowtifyColors.Surface, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${idx + 1}", color = accent, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(28.dp))
                    Text(name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Text("$count plays", color = MeowtifyColors.TextSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    val env = LocalUiEnv.current
    Surface(color = env.panelColor(MeowtifyColors.Surface), shape = RoundedCornerShape(14.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(value, color = accent, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(2.dp))
            Text(label, color = MeowtifyColors.TextSecondary, fontSize = 13.sp)
        }
    }
}
