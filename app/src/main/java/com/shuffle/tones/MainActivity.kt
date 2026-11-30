@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.shuffle.tones

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ---------- palette ----------
val Bg = Color(0xFF0E0B1A)
val Panel = Color(0xFF1A1530)
val Panel2 = Color(0xFF241D40)
val Pink = Color(0xFFFF3D8B)
val Purple = Color(0xFF8A4FFF)
val Cyan = Color(0xFF27E1E8)
val Lime = Color(0xFFB6FF3B)
val Orange = Color(0xFFFF9F1C)
val Blue = Color(0xFF4D7CFF)
val Muted = Color(0xFFA59BC8)
val Wedges = listOf(Pink, Purple, Cyan, Lime, Orange, Blue)

private val Scheme = darkColorScheme(
    primary = Pink, onPrimary = Color.White,
    secondary = Cyan, onSecondary = Bg,
    tertiary = Purple,
    background = Bg, onBackground = Color.White,
    surface = Panel, onSurface = Color.White,
    surfaceVariant = Panel2, onSurfaceVariant = Muted,
    secondaryContainer = Panel2, onSecondaryContainer = Color.White,
)

class MainActivity : ComponentActivity() {
    private val vm: ToneVM by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = Scheme) { App(vm) }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }
}

private data class Tab(val label: String, val icon: ImageVector)

@Composable
fun App(vm: ToneVM) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snack = remember { SnackbarHostState() }
    val msg = vm.toast
    LaunchedEffect(msg) {
        if (msg != null) {
            snack.showSnackbar(msg)
            vm.toast = null
        }
    }
    val tabs = listOf(Tab("Spin", Icons.Filled.Refresh), Tab("Discover", Icons.Filled.Search), Tab("Pools", Icons.Filled.List))
    Scaffold(
        containerColor = Bg,
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                tabs.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Pink,
                            indicatorColor = Pink.copy(alpha = 0.35f),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            when (tab) {
                0 -> SpinScreen(vm, goDiscover = { tab = 1 })
                1 -> DiscoverScreen(vm)
                else -> PoolsScreen(vm)
            }
        }
    }
}

// =====================================================================
// SPIN
// =====================================================================

@Composable
fun SpinScreen(vm: ToneVM, goDiscover: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val rot = remember { Animatable(0f) }
    var revealed by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("ToneRoulette", fontSize = 34.sp, fontWeight = FontWeight.Black, color = Color.White)
        Text(
            if (vm.spins == 0) "Your phone, never the same twice" else "${vm.spins} spins and counting",
            color = Muted, fontSize = 14.sp,
        )
        Spacer(Modifier.height(14.dp))

        if (!vm.canWrite) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Pink.copy(alpha = 0.18f)),
                modifier = Modifier.fillMaxWidth().border(1.dp, Pink, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("One-time setup", fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        "Android needs you to allow ToneRoulette to \"modify system settings\" so it can swap your tones.",
                        color = Muted, fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    GlowButton("Grant permission") {
                        ctx.startActivity(
                            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + ctx.packageName))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // The wheel
        Pointer()
        Wheel(rotation = rot.value, spinning = vm.spinning) {
            if (!vm.spinning && vm.canWrite) {
                revealed = false
                scope.launch {
                    rot.animateTo(
                        rot.value + 1440f + Random.nextInt(0, 360),
                        tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                    )
                }
            }
            vm.spin()
        }
        Spacer(Modifier.height(18.dp))

        // Now playing
        val hide = vm.mystery && !revealed
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            NowCard("📞 RINGTONE", if (hide) "🤫 ???" else vm.nowRing, Pink, Modifier.weight(1f))
            NowCard("💬 MESSAGES", if (hide) "🤫 ???" else vm.nowMsg, Cyan, Modifier.weight(1f))
        }
        if (hide) {
            Text(
                "Tap to peek", color = Muted, fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp).clickable { revealed = true },
            )
        }

        if (vm.pool.isEmpty()) {
            Spacer(Modifier.height(14.dp))
            PanelBox {
                Text("Your pools are empty", fontWeight = FontWeight.Bold, color = Color.White)
                Text("Add some sounds and the wheel has something to land on.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlowButton(if (vm.busy != null) "Working…" else "🎲 Feeling lucky") { vm.lucky() }
                    GhostButton("Browse sounds", onClick = goDiscover)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionLabel("MOOD DIAL")
        Text("The wheel only picks from the moods you light up.", color = Muted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Mood.entries.forEach { m ->
                val n = vm.pool.count { it.mood == m }
                Chip("${m.emoji} ${m.label} · $n", m in vm.moods) { vm.toggleMood(m) }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionLabel("AUTO-SPIN")
        PanelBox {
            ToggleRow("Spin automatically", "Fresh tones on a timer, even when the app is closed", vm.autoOn) { vm.setAuto(it) }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15L to "15 min", 60L to "1 hr", 180L to "3 hrs", 360L to "6 hrs", 720L to "12 hrs", 1440L to "Daily")
                    .forEach { (m, label) -> Chip(label, vm.interval == m) { vm.setEvery(m) } }
            }
        }
        Spacer(Modifier.height(12.dp))
        PanelBox {
            ToggleRow("🌙 Night Mode", "10pm–7am it only picks Chill sounds. No 3am air horns.", vm.nightMode) { vm.setNight(it) }
            Spacer(Modifier.height(12.dp))
            ToggleRow("🤫 Mystery Mode", "Hide what got picked. Find out when it rings.", vm.mystery) { vm.setMysteryMode(it) }
        }
        Spacer(Modifier.height(12.dp))
        PanelBox {
            Text("⚡ Pro move", fontWeight = FontWeight.Bold, color = Lime)
            Text(
                "Swipe down twice, tap the pencil (edit tiles) and drag the \"Spin tones\" tile into your Quick Settings. One tap = new tones from anywhere.",
                color = Muted, fontSize = 13.sp,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun Pointer() {
    Canvas(Modifier.size(30.dp, 22.dp)) {
        val p = Path().apply {
            moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2f, size.height); close()
        }
        drawPath(p, Color.White)
    }
}

@Composable
fun Wheel(rotation: Float, spinning: Boolean, onClick: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val glow by pulse.animateFloat(
        initialValue = 0.35f, targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow",
    )
    Box(Modifier.size(270.dp), contentAlignment = Alignment.Center) {
        // outer glow ring
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(listOf(Pink.copy(alpha = glow * 0.5f), Color.Transparent)),
                radius = size.minDimension / 2f,
            )
        }
        Box(
            Modifier.size(240.dp).clip(CircleShape).clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = rotation }) {
                val n = 12
                val sweep = 360f / n
                for (i in 0 until n) {
                    drawArc(color = Wedges[i % Wedges.size], startAngle = i * sweep, sweepAngle = sweep, useCenter = true)
                }
                // little dots on the rim like a real wheel
                val r = size.minDimension / 2f - 10.dp.toPx()
                for (i in 0 until n) {
                    val a = Math.toRadians((i * sweep + sweep / 2f).toDouble())
                    drawCircle(
                        Color.White.copy(alpha = 0.85f), radius = 3.dp.toPx(),
                        center = Offset(center.x + (r * cos(a)).toFloat(), center.y + (r * sin(a)).toFloat()),
                    )
                }
                drawCircle(Color.Black.copy(alpha = 0.25f), radius = size.minDimension / 2f, style = Stroke(width = 6.dp.toPx()))
            }
            Box(
                Modifier.size(112.dp).clip(CircleShape).background(Bg).border(3.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (spinning) "…" else "SPIN",
                    fontWeight = FontWeight.Black, fontSize = 28.sp, color = Color.White,
                )
            }
        }
    }
}

@Composable
fun NowCard(label: String, title: String, accent: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.28f), Panel)))
            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column {
            Text(label, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

// =====================================================================
// DISCOVER
// =====================================================================

val DiscoverVibes = listOf(
    "chime", "marimba", "kalimba", "harp", "bell", "birds", "8-bit", "retro game", "coin", "arcade",
    "synth", "funk", "guitar riff", "laser", "boing", "bubble", "quack", "robot", "whistle", "cartoon",
)

@Composable
fun DiscoverScreen(vm: ToneVM) {
    var text by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
            Text("Discover", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text("Free Creative Commons sounds from around the internet", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                placeholder = { Text("Search any sound… (cat, sci-fi, doorbell)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    IconButton(onClick = { vm.search(text) }) { Icon(Icons.Filled.Search, contentDescription = "Search") }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.search(text) }),
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DiscoverVibes.forEach { v -> Chip(v, vm.query == v) { text = ""; vm.search(v) } }
            }
            Spacer(Modifier.height(10.dp))
            GlowButton(
                vm.busy ?: "🎲 Feeling lucky: fill both pools for me",
                modifier = Modifier.fillMaxWidth(),
            ) { vm.lucky() }
            Spacer(Modifier.height(8.dp))
        }
        if (vm.searching) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Pink, trackColor = Panel2)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Text(
                    "Vibe: \"${vm.query}\" → files as ${Mood.forQuery(vm.query).emoji} ${Mood.forQuery(vm.query).label}",
                    color = Muted, fontSize = 12.sp,
                )
            }
            items(vm.results, key = { it.id }) { hit -> HitCard(vm, hit) }
            item {
                Text(
                    "Sounds via Openverse (Freesound & Wikimedia Commons). Short = great message tone. 5–60s = great ringtone.",
                    color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(8.dp),
                )
            }
        }
    }
}

@Composable
fun HitCard(vm: ToneVM, hit: SoundHit) {
    val playing = vm.playingKey == "hit-" + hit.id
    val d = hit.durationMs
    val tag = when {
        d == null -> null
        d <= 6000 -> "💬 msg size" to Cyan
        d <= 60000 -> "📞 ring size" to Pink
        else -> null
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayBubble(playing) { vm.preview("hit-" + hit.id, hit.url) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(hit.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${hit.creator} · ${fmt(d)}", color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (tag != null) Text(tag.first, color = tag.second, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AddPill("Ring", Pink, vm.has(hit, Kind.RING), "${hit.id}-RING" in vm.installing) { vm.add(hit, Kind.RING) }
            AddPill("Msg", Cyan, vm.has(hit, Kind.MSG), "${hit.id}-MSG" in vm.installing) { vm.add(hit, Kind.MSG) }
        }
    }
}

@Composable
fun AddPill(label: String, color: Color, added: Boolean, loading: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .width(76.dp).height(32.dp)
            .clip(RoundedCornerShape(50))
            .background(if (added) color else color.copy(alpha = 0.18f))
            .border(1.dp, color, RoundedCornerShape(50))
            .clickable(enabled = !added && !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            loading -> CircularProgressIndicator(Modifier.size(16.dp), color = color, strokeWidth = 2.dp)
            added -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Bg, modifier = Modifier.size(14.dp))
                Text(label, color = Bg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            else -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                Text(label, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// =====================================================================
// POOLS
// =====================================================================

@Composable
fun PoolsScreen(vm: ToneVM) {
    val pickRing = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.addLocal(uri, Kind.RING)
    }
    val pickMsg = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.addLocal(uri, Kind.MSG)
    }
    val rings = vm.pool.filter { it.kind == Kind.RING }
    val msgs = vm.pool.filter { it.kind == Kind.MSG }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Text("Your pools", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text("❤️ = shows up 3× more often   ✓ = set it right now   🗑 = banish forever", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("+ Ringtone from phone", Modifier.weight(1f)) { pickRing.launch(arrayOf("audio/*")) }
                GhostButton("+ Msg tone from phone", Modifier.weight(1f)) { pickMsg.launch(arrayOf("audio/*")) }
            }
            vm.busy?.let { Text(it, color = Lime, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) }
        }
        item { PoolHeader("📞 Ringtones", rings.size, Pink) }
        if (rings.isEmpty()) item { EmptyNote() }
        items(rings, key = { it.id }) { t -> ToneRow(vm, t, Pink) }
        item { PoolHeader("💬 Message tones", msgs.size, Cyan) }
        if (msgs.isEmpty()) item { EmptyNote() }
        items(msgs, key = { it.id }) { t -> ToneRow(vm, t, Cyan) }
    }
}

@Composable
fun PoolHeader(title: String, n: Int, color: Color) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = color, fontWeight = FontWeight.Black, fontSize = 18.sp, modifier = Modifier.weight(1f))
        Text("$n", color = Muted, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun EmptyNote() {
    Text("Nothing here yet. Hit Discover or add a file from your phone.", color = Muted, fontSize = 13.sp)
}

@Composable
fun ToneRow(vm: ToneVM, t: Tone, accent: Color) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayBubble(vm.playingKey == t.id) { vm.preview(t.id, t.uri) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(t.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${t.mood.emoji} ${t.creator} · ${t.license}", color = Muted, fontSize = 11.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = { vm.toggleFav(t) }) {
            Icon(
                if (t.fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = "Heart", tint = if (t.fav) Pink else Muted,
            )
        }
        IconButton(onClick = { vm.setNow(t) }) { Icon(Icons.Filled.Check, contentDescription = "Set now", tint = accent) }
        IconButton(onClick = { vm.remove(t) }) { Icon(Icons.Filled.Delete, contentDescription = "Banish", tint = Muted) }
    }
}

// =====================================================================
// shared bits
// =====================================================================

@Composable
fun PlayBubble(playing: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(CircleShape)
            .background(if (playing) Brush.linearGradient(listOf(Pink, Purple)) else Brush.linearGradient(listOf(Panel2, Panel2)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (playing) Icons.Filled.Close else Icons.Filled.PlayArrow,
            contentDescription = if (playing) "Stop" else "Play", tint = Color.White,
        )
    }
}

@Composable
fun GlowButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(Pink, Purple)))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Purple, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Panel,
            labelColor = Muted,
            selectedContainerColor = Pink.copy(alpha = 0.3f),
            selectedLabelColor = Color.White,
        ),
    )
}

@Composable
fun PanelBox(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text, color = Lime, fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 2.sp,
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
    )
}

@Composable
fun ToggleRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold)
            Text(sub, color = Muted, fontSize = 12.sp)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Pink, checkedThumbColor = Color.White),
        )
    }
}

fun fmt(ms: Long?): String {
    if (ms == null) return "?:??"
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}
