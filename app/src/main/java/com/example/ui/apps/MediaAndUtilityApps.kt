package com.example.ui.apps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WasmdroidPalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ClockVirtualApp() {
    var nowText by remember { mutableStateOf(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())) }
    var stopwatchRunning by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            nowText = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            delay(500L)
        }
    }

    LaunchedEffect(stopwatchRunning) {
        while (stopwatchRunning) {
            delay(100L)
            elapsedMs += 100L
        }
    }

    val secs = (elapsedMs / 1000L) % 60
    val mins = (elapsedMs / 60000L)
    val tenths = (elapsedMs % 1000L) / 100L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1D1F24))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("CLOCK", style = MaterialTheme.typography.labelMedium, color = WasmdroidPalette.GateMutedText)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = nowText,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 44.sp,
                color = Color.White
            )
        }

        Surface(
            color = Color(0xFF282B32),
            shape = CircleShape,
            modifier = Modifier.size(210.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "%02d:%02d.%d".format(mins, secs, tenths),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 32.sp,
                    color = Color(0xFFE7B65A)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { stopwatchRunning = !stopwatchRunning }) {
                Text(if (stopwatchRunning) "Pause" else "Start Stopwatch")
            }
            OutlinedButton(onClick = {
                stopwatchRunning = false
                elapsedMs = 0L
            }) {
                Text("Reset")
            }
        }
    }
}

@Composable
fun EtarCalendarApp() {
    var monthOffset by remember { mutableIntStateOf(0) }
    val cal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthTitle = remember(cal) { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time) }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val leadingBlanks = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7
    var selectedDay by remember(monthOffset) { mutableIntStateOf(6) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { monthOffset-- }) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
            }
            Text(monthTitle, style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { monthOffset++ }) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                Text(
                    text = d,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        val cells = List(leadingBlanks) { 0 } + (1..daysInMonth).toList()
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(cells) { day ->
                if (day == 0) {
                    Spacer(modifier = Modifier.height(40.dp))
                } else {
                    val isSelected = day == selectedDay
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) Color(0xFF8ABAB3) else Color.Transparent)
                            .clickable { selectedDay = day },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = day.toString(),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color(0xFF162020) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                Text("$monthTitle • Day $selectedDay", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (selectedDay == 6) "Wasmdroid snapshot baseline (Sun, Dec 6)" else "No scheduled events",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun AudioFxApp() {
    var enabled by remember { mutableStateOf(true) }
    var bassBoost by remember { mutableFloatStateOf(0.45f) }
    val bands = remember { mutableStateListOf(0.6f, 0.55f, 0.5f, 0.65f, 0.72f) }
    val labels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF231820))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("AudioFX", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Switch(checked = enabled, onCheckedChange = { enabled = it })
        }
        Text(
            "5-Band Virtual Audio DSP",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFD8B8C7)
        )
        bands.forEachIndexed { idx, value ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(labels[idx], color = Color.White, modifier = Modifier.width(58.dp), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = value,
                    onValueChange = { bands[idx] = it },
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Bass", color = Color.White, modifier = Modifier.width(58.dp), style = MaterialTheme.typography.labelMedium)
            Slider(
                value = bassBoost,
                onValueChange = { bassBoost = it },
                enabled = enabled,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedButton(onClick = {
            for (i in bands.indices) bands[i] = 0.5f
            bassBoost = 0.35f
        }) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Flat Preset", color = Color.White)
        }
    }
}

@Composable
fun MusicApp() {
    val tracks = remember {
        listOf(
            "unkernel boot chime" to "LineageOS 24 • 0:42",
            "virglrenderer gl2 loop" to "Mesa WebGL2 • 2:18",
            "wisp packet stream" to "wasmdroid.dev • 3:05"
        )
    }
    var trackIdx by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0.24f) }

    LaunchedEffect(isPlaying, trackIdx) {
        while (isPlaying) {
            delay(200L)
            progress = (progress + 0.01f).let { if (it >= 1f) 0f else it }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Music", style = MaterialTheme.typography.headlineMedium)

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(tracks[trackIdx].first, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    tracks[trackIdx].second,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { trackIdx = (trackIdx - 1 + tracks.size) % tracks.size; progress = 0f }) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous track")
                    }
                    Surface(
                        color = Color(0xFFB34C7B),
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp).clickable { isPlaying = !isPlaying }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(onClick = { trackIdx = (trackIdx + 1) % tracks.size; progress = 0f }) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next track")
                    }
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(tracks) { idx, item ->
                Card(
                    onClick = { trackIdx = idx; progress = 0f; isPlaying = true },
                    colors = CardDefaults.cardColors(
                        containerColor = if (idx == trackIdx) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.first, style = MaterialTheme.typography.titleMedium)
                        Text(item.second, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun GalleryApp() {
    val images = remember {
        listOf(
            R.drawable.img_snap_captcha to "1. Turnstile Gate & Download",
            R.drawable.img_snap_start to "2. Cached Start Screen",
            R.drawable.img_snap_home to "3. LineageOS 24 Home",
            R.drawable.img_snap_apps to "4. F-Droid & System Apps"
        )
    }
    var selected by remember { mutableStateOf<Pair<Int, String>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Gallery", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Wasmdroid snapshot captures",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (selected != null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(selected!!.first),
                    contentDescription = selected!!.second,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(selected!!.second, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = { selected = null }) {
                    Text("Back to grid")
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(images) { item ->
                    Card(onClick = { selected = item }) {
                        Column {
                            Image(
                                painter = painterResource(item.first),
                                contentDescription = item.second,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.65f)
                            )
                            Text(
                                text = item.second,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
