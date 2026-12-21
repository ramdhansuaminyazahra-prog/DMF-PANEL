package com.dancemusick.app

import android.annotation.SuppressLint
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.dancemusick.app.data.MusicRepository
import com.dancemusick.app.data.PreferencesStore
import com.dancemusick.app.data.Track
import com.dancemusick.app.data.demoTracks
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Ink = Color(0xFF090A0F)
private val Panel = Color(0xFF151720)
private val Glass = Color(0xB31D2029)
private val Green = Color(0xFF1ED760)
private val Purple = Color(0xFF9A6BFF)
private val Pink = Color(0xFFFF5DA2)
private val Muted = Color(0xFF9A9DAA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(9, 10, 15)
        window.navigationBarColor = android.graphics.Color.rgb(9, 10, 15)
        setContent { DanceMusickApp() }
    }
}

@Composable
private fun DanceMusickApp() {
    val context = LocalContext.current
    val store = remember { PreferencesStore(context.applicationContext) }
    val storedKey by store.apiKey.collectAsStateWithLifecycle(initialValue = "")
    val effectiveApiKey = storedKey.ifBlank { BuildConfig.YOUTUBE_API_KEY }
    val favoriteTracks by store.favoriteTracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val favorites = remember(favoriteTracks) { favoriteTracks.map { it.id }.toSet() }
    val scope = rememberCoroutineScope()
    var page by remember { mutableIntStateOf(0) }
    var currentTrack by remember { mutableStateOf<Track?>(null) }
    var queue by remember { mutableStateOf(demoTracks) }
    var playing by remember { mutableStateOf(false) }
    var showPlayer by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Track>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf("") }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Ink, surface = Panel, primary = Green,
            onPrimary = Ink, onBackground = Color.White, onSurface = Color.White
        )
    ) {
        var splash by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) { delay(1700); splash = false }
        Box(Modifier.fillMaxSize().background(Ink).windowInsetsPadding(WindowInsets.safeDrawing)) {
            AnimatedVisibility(visible = !splash, enter = fadeIn(tween(450))) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when {
                            showSettings -> SettingsScreen(
                                currentKey = effectiveApiKey,
                                onBack = { showSettings = false },
                                onSave = { scope.launch { store.setApiKey(it); showSettings = false } }
                            )
                            showPlayer && currentTrack != null -> FullPlayerScreen(
                                track = currentTrack!!,
                                queue = queue,
                                playing = playing,
                                isFavorite = currentTrack!!.id in favorites,
                                onBack = { showPlayer = false },
                                onTogglePlay = { playing = !playing },
                                onFavorite = { scope.launch { store.toggleFavorite(currentTrack!!) } },
                                onNext = { track -> currentTrack = track },
                                onSettings = { showPlayer = false; showSettings = true }
                            )
                            page == 0 -> HomeScreen(
                                favorites = favorites,
                                track = currentTrack,
                                playing = playing,
                                onSettings = { showSettings = true },
                                onOpenSearch = { page = 1 },
                                onFavorite = { track -> scope.launch { store.toggleFavorite(track) } },
                                onTrack = { queue = demoTracks; currentTrack = it; playing = true; showPlayer = true },
                                onPlay = { queue = demoTracks; currentTrack = it; playing = true; showPlayer = true }
                            )
                            page == 1 -> SearchScreen(
                                query = searchText,
                                onQuery = { searchText = it },
                                results = searchResults,
                                loading = searching,
                                error = searchError,
                                favorites = favorites,
                                hasKey = effectiveApiKey.isNotBlank(),
                                onSearch = { term ->
                                    if (term.isNotBlank() && effectiveApiKey.isNotBlank()) {
                                        searching = true; searchResults = emptyList(); searchError = ""
                                        scope.launch {
                                            runCatching { MusicRepository(effectiveApiKey).search(term) }
                                                .onSuccess { searchResults = it }
                                                .onFailure { searchError = it.message ?: "Gagal memuat hasil." }
                                            searching = false
                                        }
                                    } else searchError = "Masukkan API key YouTube di Settings untuk mencari."
                                },
                                onOpenSettings = { showSettings = true },
                                onFavorite = { track -> scope.launch { store.toggleFavorite(track) } },
                                onTrack = {
                                    queue = searchResults.ifEmpty { demoTracks }
                                    currentTrack = it; playing = true; showPlayer = true
                                }
                            )
                            else -> LibraryScreen(
                                favorites = favorites,
                                favoriteTracks = favoriteTracks,
                                activeTrack = currentTrack,
                                onSettings = { showSettings = true },
                                onFavorite = { track -> scope.launch { store.toggleFavorite(track) } },
                                onTrack = { selectedTrack ->
                                    queue = (listOf(selectedTrack) + favoriteTracks.filterNot { it.id == selectedTrack.id })
                                        .ifEmpty { demoTracks }
                                    currentTrack = selectedTrack; playing = true; showPlayer = true
                                }
                            )
                        }
                    }
                    if (!showPlayer && !showSettings) {
                        AnimatedVisibility(
                            visible = currentTrack != null,
                            enter = fadeIn(tween(300)) + scaleIn(initialScale = .96f),
                            exit = fadeOut(tween(220))
                        ) {
                            currentTrack?.let { track ->
                                MiniPlayer(track, playing, onClick = { showPlayer = true }, onPlay = { playing = !playing })
                            }
                        }
                        BottomBar(page, onSelect = { page = it; showSettings = false })
                    }
                }
            }
            AnimatedVisibility(visible = splash, exit = fadeOut(tween(450))) {
                SplashScreen()
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    val infinite = rememberInfiniteTransition(label = "splash")
    val pulse by infinite.animateFloat(0.90f, 1.08f, infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    val rotation by infinite.animateFloat(0f, 360f, infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing)), label = "rotation")
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101526), Ink, Ink))), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(118.dp).scale(pulse).graphicsLayer { rotationZ = rotation }.clip(RoundedCornerShape(36.dp)).background(Brush.linearGradient(listOf(Green, Color(0xFF00A86B), Purple))), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.GraphicEq, null, tint = Color.White, modifier = Modifier.size(68.dp))
            }
            Spacer(Modifier.height(25.dp))
            Text("DANCE", fontWeight = FontWeight.Black, fontSize = 31.sp, letterSpacing = 5.sp)
            Text("MUSICK", fontWeight = FontWeight.Black, fontSize = 31.sp, letterSpacing = 5.sp, color = Green)
            Spacer(Modifier.height(12.dp))
            Text("FEEL THE BEAT", fontSize = 10.sp, letterSpacing = 4.sp, color = Muted)
            Spacer(Modifier.height(28.dp))
            LinearProgressIndicator(Modifier.width(98.dp).height(3.dp).clip(CircleShape), color = Green, trackColor = Color(0x33FFFFFF))
        }
    }
}

@Composable
private fun HomeScreen(
    favorites: Set<String>, track: Track?, playing: Boolean,
    onSettings: () -> Unit, onOpenSearch: () -> Unit,
    onFavorite: (Track) -> Unit, onTrack: (Track) -> Unit, onPlay: (Track) -> Unit
) {
    val scroll = rememberScrollState()
    val hour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val greeting = when (hour) { in 5..11 -> "Good morning"; in 12..17 -> "Good afternoon"; else -> "Good evening" }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(bottom = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 18.dp, top = 20.dp, bottom = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(greeting, fontSize = 13.sp, color = Muted)
                Text("Your rhythm, your world.", fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            GlassIcon(Icons.Default.Settings, onSettings)
        }
        SearchPill(onOpenSearch)
        Spacer(Modifier.height(20.dp))
        HeroCard(onClick = { onPlay(demoTracks.first()) })
        Spacer(Modifier.height(27.dp))
        SectionTitle("Made for your mood", "Mix it up", onOpenSearch)
        Spacer(Modifier.height(13.dp))
        MoodTiles(onClick = onOpenSearch)
        Spacer(Modifier.height(26.dp))
        SectionTitle("Trending now", "See all", onOpenSearch)
        Spacer(Modifier.height(10.dp))
        demoTracks.take(5).forEachIndexed { index, item ->
            TrackRow(item, index + 1, item.id in favorites, onClick = { onTrack(item) }, onFavorite = { onFavorite(item) })
        }
        Spacer(Modifier.height(18.dp))
        SectionTitle("Your quick picks", "For you", onOpenSearch)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 20.dp, end = 12.dp)) {
            demoTracks.drop(1).take(4).forEach { item -> AlbumTile(item, onClick = { onTrack(item) }) }
        }
        if (track != null && playing) Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun SearchPill(onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(RoundedCornerShape(18.dp)).background(Glass).border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Search, null, tint = Muted)
        Spacer(Modifier.width(10.dp))
        Text("What do you want to play?", color = Muted, fontSize = 14.sp)
    }
}

@Composable
private fun HeroCard(onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(214.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF3A2868), Color(0xFF171B34), Color(0xFF0B6B54)))).clickable(onClick = onClick)) {
        Box(Modifier.align(Alignment.TopEnd).offset(x = 38.dp, y = (-42).dp).size(190.dp).clip(CircleShape).background(Color(0x279C71FF)))
        Box(Modifier.align(Alignment.BottomEnd).offset(x = 28.dp, y = 45.dp).size(160.dp).clip(CircleShape).background(Color(0x331ED760)))
        Column(Modifier.align(Alignment.CenterStart).padding(start = 22.dp, end = 105.dp)) {
            Text("YOUR DAILY MIX", fontSize = 10.sp, letterSpacing = 2.sp, color = Color(0xFFB5F5D0), fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(9.dp))
            Text("Let the music\nmove you.", fontSize = 27.sp, lineHeight = 31.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(15.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("PLAY MIX", fontSize = 10.sp, letterSpacing = 1.7.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(12.dp))
                Box(Modifier.size(36.dp).clip(CircleShape).background(Green), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PlayArrow, null, tint = Ink, modifier = Modifier.size(25.dp))
                }
            }
        }
        Column(Modifier.align(Alignment.CenterEnd).padding(end = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.GraphicEq, null, tint = Color.White.copy(alpha = .86f), modifier = Modifier.size(76.dp))
            Text("DM", fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp, color = Color.White.copy(alpha = .85f))
        }
    }
}

@Composable
private fun MoodTiles(onClick: () -> Unit) {
    val moods = listOf("Chill", Purple, "Focus", Color(0xFF168DC5), "Energy", Pink, "Dance", Color(0xFFDE852E))
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 20.dp, end = 6.dp)) {
        moods.chunked(2).forEach { pair ->
            Column(Modifier.padding(end = 10.dp)) {
                pair.chunked(2).forEach { mood ->
                    val label = mood[0] as String; val color = mood[1] as Color
                    Row(Modifier.padding(bottom = 9.dp).width(154.dp).height(58.dp).clip(RoundedCornerShape(14.dp)).background(Brush.horizontalGradient(listOf(color.copy(alpha = .8f), color.copy(alpha = .43f)))).clickable(onClick = onClick).padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Default.GraphicEq, null, tint = Color.White.copy(alpha = .85f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 21.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text(action, modifier = Modifier.clickable(onClick = onAction).padding(vertical = 6.dp, horizontal = 4.dp), fontSize = 11.sp, color = Muted)
    }
}

@Composable
private fun AlbumTile(track: Track, onClick: () -> Unit) {
    Column(Modifier.width(138.dp).padding(end = 13.dp).clickable(onClick = onClick)) {
        Box(Modifier.size(125.dp).clip(RoundedCornerShape(19.dp)).background(Panel)) {
            AsyncImage(track.thumbnail, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.align(Alignment.BottomEnd).padding(7.dp).size(34.dp).clip(CircleShape).background(Color(0xCC101116)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.PlayArrow, null, tint = Green, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp, color = Muted)
    }
}

@Composable
private fun TrackRow(track: Track, number: Int?, favorite: Boolean, onClick: () -> Unit, onFavorite: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (number != null) Text(number.toString().padStart(2, '0'), widthModifier(), color = Muted, fontSize = 12.sp)
        AsyncImage(track.thumbnail, null, Modifier.size(51.dp).clip(RoundedCornerShape(12.dp)).background(Panel), contentScale = ContentScale.Crop)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp, color = Muted)
        }
        IconButton(onClick = onFavorite, modifier = Modifier.size(40.dp)) {
            Icon(
                if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (favorite) "Unlike ${track.title}" else "Like ${track.title}",
                tint = if (favorite) Green else Muted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun widthModifier() = Modifier.width(31.dp)

@Composable
private fun MiniPlayer(track: Track, playing: Boolean, onClick: () -> Unit, onPlay: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp).clip(RoundedCornerShape(17.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF242637), Color(0xFF171922)))).border(1.dp, Color(0x30FFFFFF), RoundedCornerShape(17.dp)).clickable(onClick = onClick).padding(start = 9.dp, end = 13.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(track.thumbnail, null, Modifier.size(43.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(track.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, fontSize = 10.sp, color = Muted, maxLines = 1)
        }
        Icon(Icons.Default.Favorite, null, tint = Green, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(15.dp))
        Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(26.dp).clickable(onClick = onPlay))
    }
}

@Composable
private fun BottomBar(selected: Int, onSelect: (Int) -> Unit) {
    val items = listOf("Home", "Search", "Library")
    val icons = listOf(Icons.Default.Home, Icons.Default.Search, Icons.Default.LibraryMusic)
    NavigationBar(containerColor = Ink, contentColor = Green, tonalElevation = 0.dp, modifier = Modifier.height(72.dp)) {
        items.forEachIndexed { index, label ->
            NavigationBarItem(
                selected = selected == index,
                onClick = { onSelect(index) },
                icon = { Icon(icons[index], null, modifier = Modifier.size(22.dp)) },
                label = { Text(label, fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(selectedIconColor = Green, selectedTextColor = Green, unselectedIconColor = Muted, unselectedTextColor = Muted, indicatorColor = Color(0x3321D769))
            )
        }
    }
}

@Composable
private fun SearchScreen(
    query: String, onQuery: (String) -> Unit, results: List<Track>, loading: Boolean,
    error: String, hasKey: Boolean, favorites: Set<String>, onSearch: (String) -> Unit, onOpenSettings: () -> Unit,
    onFavorite: (Track) -> Unit, onTrack: (Track) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 23.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column { Text("Explore", fontSize = 12.sp, color = Muted); Text("Find your sound", fontSize = 25.sp, fontWeight = FontWeight.Bold) }
            GlassIcon(Icons.Default.Tune, onOpenSettings)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Panel).border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(17.dp)).padding(start = 13.dp, end = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, null, tint = Green)
            TextField(value = query, onValueChange = onQuery, modifier = Modifier.weight(1f), placeholder = { Text("Songs, artists, moods…", color = Muted, fontSize = 14.sp) }, singleLine = true, colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, cursorColor = Green))
            IconButton(onClick = { onSearch(query) }, enabled = !loading) { if (loading) CircularProgressIndicator(Modifier.size(19.dp), color = Green, strokeWidth = 2.dp) else Icon(Icons.Default.ArrowForward, null, tint = Green) }
        }
        if (!hasKey) {
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Color(0x2224D96A)).clickable(onClick = onOpenSettings).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Key, null, tint = Green, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp))
                Text("Add YouTube API key to search live music", fontSize = 12.sp, color = Color(0xFFDDF8E8), modifier = Modifier.weight(1f)); Icon(Icons.Default.ChevronRight, null, tint = Green)
            }
        }
        Spacer(Modifier.height(17.dp))
        if (error.isNotBlank()) Text(error, color = Pink, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
        if (results.isEmpty()) {
            Text(if (hasKey) "TRENDING SEARCHES" else "POPULAR RIGHT NOW", fontSize = 10.sp, letterSpacing = 2.sp, color = Muted, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            listOf("lofi chill beats", "pop hits 2025", "deep house mix", "indonesian indie", "workout energy").forEach { term ->
                Row(Modifier.fillMaxWidth().clickable { onQuery(term); onSearch(term) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.TrendingUp, null, tint = Muted, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(12.dp)); Text(term, fontSize = 14.sp); Spacer(Modifier.weight(1f)); Icon(Icons.Default.NorthWest, null, tint = Muted, modifier = Modifier.size(16.dp))
                }
            }
            if (!hasKey) {
                Spacer(Modifier.height(12.dp)); Text("Try Dance Musick picks", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                demoTracks.take(3).forEachIndexed { i, item -> TrackRow(item, i + 1, item.id in favorites, { onTrack(item) }, { onFavorite(item) }) }
            }
        } else {
            Text("${results.size} tracks found", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 13.dp))
            LazyColumn { items(results) { item -> TrackRow(item, null, item.id in favorites, { onTrack(item) }, { onFavorite(item) }) } }
        }
    }
}

@Composable
private fun LibraryScreen(
    favorites: Set<String>,
    favoriteTracks: List<Track>,
    activeTrack: Track?,
    onSettings: () -> Unit,
    onFavorite: (Track) -> Unit,
    onTrack: (Track) -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 23.dp, bottom = 21.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column { Text("Your collection", fontSize = 12.sp, color = Muted); Text("Library", fontSize = 28.sp, fontWeight = FontWeight.Bold) }
            GlassIcon(Icons.Default.Settings, onSettings)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Color(0xFF3C2058), Color(0xFF173C37)))).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(Pink, Purple))), contentAlignment = Alignment.Center) { Icon(Icons.Default.Favorite, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
            Column(Modifier.padding(start = 14.dp).weight(1f)) { Text("Liked Songs", fontSize = 17.sp, fontWeight = FontWeight.Bold); Text("${favorites.size} tracks", color = Color(0xFFCEC5DA), fontSize = 12.sp) }
            Icon(Icons.Default.ChevronRight, null, tint = Color.White)
        }
        Spacer(Modifier.height(25.dp))
        Text("RECENTLY PLAYED", fontSize = 10.sp, color = Muted, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        activeTrack?.let { TrackRow(it, null, it.id in favorites, { onTrack(it) }, { onFavorite(it) }) }
        if (favoriteTracks.isEmpty()) {
            Spacer(Modifier.height(22.dp))
            Box(Modifier.fillMaxWidth().padding(vertical = 35.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FavoriteBorder, null, tint = Muted, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp)); Text("Your likes live here", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Save tracks while listening to find them here.", color = Muted, fontSize = 12.sp)
                }
            }
        } else {
            Spacer(Modifier.height(14.dp)); Text("LIKED TRACKS", fontSize = 10.sp, color = Muted, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            favoriteTracks.forEachIndexed { index, item -> TrackRow(item, index + 1, true, { onTrack(item) }, { onFavorite(item) }) }
        }
    }
}

@Composable
private fun SettingsScreen(currentKey: String, onBack: () -> Unit, onSave: (String) -> Unit) {
    var key by remember(currentKey) { mutableStateOf(currentKey) }
    var visible by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 19.dp, bottom = 25.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassIcon(Icons.Default.ArrowBack, onBack); Spacer(Modifier.width(15.dp)); Text("Settings", fontSize = 23.sp, fontWeight = FontWeight.Bold)
        }
        Text("MAKE IT YOURS", fontSize = 10.sp, letterSpacing = 2.sp, color = Green, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp)); Text("Connect YouTube Music", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp)); Text("Tambahkan API key YouTube Data API v3 untuk mencari dan menampilkan musik live.", fontSize = 13.sp, color = Muted, lineHeight = 20.sp)
        Spacer(Modifier.height(23.dp))
        Text("YOUTUBE DATA API KEY", fontSize = 10.sp, letterSpacing = 1.2.sp, color = Muted, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = key, onValueChange = { key = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("AIza…", color = Muted) }, singleLine = true, visualTransformation = if (visible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(), trailingIcon = { IconButton(onClick = { visible = !visible }) { Icon(if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility, null, tint = Muted) } }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Green, unfocusedBorderColor = Color(0x334D5260), cursorColor = Green, focusedTextColor = Color.White, unfocusedTextColor = Color.White))
        Spacer(Modifier.height(12.dp))
        Button(onClick = { onSave(key) }, modifier = Modifier.fillMaxWidth().height(51.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Ink)) { Text("Save API Key", fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(20.dp))
        GlassInfoCard("How to get an API key", "1. Buka Google Cloud Console dan buat project.\n2. Aktifkan YouTube Data API v3.\n3. Buat API key di Credentials.\n4. Tempel key di atas.")
        Spacer(Modifier.height(14.dp))
        GlassInfoCard("About playback", "Dance Musick menggunakan YouTube Data API v3 untuk pencarian dan YouTube embedded player untuk pemutaran sesuai kebijakan YouTube. API key disimpan lokal di perangkat.")
        Spacer(Modifier.height(23.dp))
        Text("DANCE MUSICK  •  VERSION 1.0.0", modifier = Modifier.align(Alignment.CenterHorizontally), fontSize = 9.sp, letterSpacing = 1.2.sp, color = Muted)
    }
}

@Composable
private fun GlassInfoCard(title: String, body: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Glass).border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(18.dp)).padding(16.dp)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp)); Text(body, color = Muted, fontSize = 12.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun GlassIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(Modifier.size(42.dp).clip(CircleShape).background(Glass).border(1.dp, Color(0x27FFFFFF), CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun FullPlayerScreen(
    track: Track, queue: List<Track>, playing: Boolean, isFavorite: Boolean,
    onBack: () -> Unit, onTogglePlay: () -> Unit,
    onFavorite: () -> Unit, onNext: (Track) -> Unit, onSettings: () -> Unit
) {
    var currentSeconds by remember(track.id) { mutableIntStateOf(0) }
    var playerDuration by remember(track.id) { mutableIntStateOf(track.durationSec) }
    var playerView by remember(track.id) { mutableStateOf<WebView?>(null) }
    var isSeeking by remember(track.id) { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    val playQueue = queue.ifEmpty { listOf(track) }
    val currentQueueIndex = playQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
    val scale by animateFloatAsState(if (playing) 1f else .96f, tween(500, easing = FastOutSlowInEasing), label = "coverScale")
    val pulse = rememberInfiniteTransition(label = "pulse")
    val glow by pulse.animateFloat(.12f, .33f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "glow")
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF18372C), Ink, Ink))).padding(horizontal = 22.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 13.dp, bottom = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            GlassIcon(Icons.Default.KeyboardArrowDown, onBack)
            Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("NOW PLAYING", fontSize = 9.sp, letterSpacing = 2.sp, color = Muted); Text("DANCE MUSICK", fontSize = 11.sp, letterSpacing = 1.3.sp, fontWeight = FontWeight.Bold) }
            GlassIcon(Icons.Default.MoreHoriz, onSettings)
        }
        Spacer(Modifier.height(14.dp))
        // Standard YouTube embedded player, not direct stream extraction.
        Box(Modifier.fillMaxWidth().weight(.88f).clip(RoundedCornerShape(28.dp)).background(Color(0xFF161821)).border(1.dp, Color(0x24FFFFFF), RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
            AsyncImage(track.thumbnail, null, Modifier.fillMaxSize().scale(scale).graphicsLayer { shadowElevation = 40f; ambientShadowColor = Green.copy(alpha = glow); spotShadowColor = Purple.copy(alpha = glow) }.clip(RoundedCornerShape(28.dp)), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x33000000), Color(0xCC000000)))))
            YouTubeEmbed(
                videoId = track.id,
                autoplay = playing,
                onWebView = { playerView = it },
                onPlayerProgress = { seconds, duration ->
                    if (!isSeeking) currentSeconds = seconds.coerceAtLeast(0)
                    if (duration > 0) playerDuration = duration
                }
            )
            Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                Text("NOW STREAMING ON YOUTUBE", fontSize = 9.sp, color = Color.White.copy(alpha = .7f), letterSpacing = 1.5.sp)
            }
        }
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(track.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(5.dp)); Text(track.artist, fontSize = 14.sp, color = Muted)
            }
            IconButton(onClick = onFavorite) { Icon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (isFavorite) Green else Muted, modifier = Modifier.size(25.dp)) }
        }
        Spacer(Modifier.height(16.dp))
        val duration = playerDuration.coerceAtLeast(0)
        val progress = if (duration > 0) (currentSeconds.toFloat() / duration).coerceIn(0f, 1f) else 0f
        Slider(
            value = progress,
            onValueChange = { fraction ->
                if (duration > 0) {
                    isSeeking = true
                    currentSeconds = (fraction * duration).toInt()
                }
            },
            onValueChangeFinished = {
                if (duration > 0) {
                    playerView?.evaluateJavascript("window.dmSeekTo($currentSeconds)", null)
                    isSeeking = false
                }
            },
            enabled = duration > 0,
            modifier = Modifier.height(22.dp),
            colors = SliderDefaults.colors(
                thumbColor = Green,
                activeTrackColor = Green,
                inactiveTrackColor = Color(0xFF3B3D45),
                disabledThumbColor = Muted,
                disabledActiveTrackColor = Muted
            )
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (duration > 0) com.dancemusick.app.data.formatDuration(currentSeconds) else "LIVE", color = Muted, fontSize = 10.sp)
            Text(if (duration > 0) com.dancemusick.app.data.formatDuration(duration) else "YOUTUBE", color = Muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().padding(bottom = 23.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
            IconButton(onClick = {
                val options = playQueue.filterNot { it.id == track.id }
                onNext(options.randomOrNull() ?: track)
            }) { Icon(Icons.Default.Shuffle, null, tint = Muted, modifier = Modifier.size(21.dp)) }
            IconButton(onClick = { onNext(playQueue[(currentQueueIndex - 1).mod(playQueue.size)]) }) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(34.dp)) }
            Box(Modifier.size(66.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Green, Color(0xFF00B465)))).clickable(onClick = onTogglePlay), contentAlignment = Alignment.Center) {
                Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Ink, modifier = Modifier.size(37.dp))
            }
            IconButton(onClick = { onNext(playQueue[(currentQueueIndex + 1).mod(playQueue.size)]) }) { Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(34.dp)) }
            IconButton(onClick = { showQueue = true }) { Icon(Icons.Default.QueueMusic, null, tint = Muted, modifier = Modifier.size(21.dp)) }
        }
    }
    if (showQueue) {
        AlertDialog(
            onDismissRequest = { showQueue = false },
            title = { Text("Up next", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    playQueue.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (item.id == track.id) Color(0x3321D769) else Color.Transparent)
                                .clickable { onNext(item); showQueue = false }
                                .padding(horizontal = 9.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(item.thumbnail, null, Modifier.size(42.dp).clip(RoundedCornerShape(9.dp)), contentScale = ContentScale.Crop)
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                                Text(item.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Muted, fontSize = 10.sp)
                            }
                            if (item.id == track.id) Icon(Icons.Default.GraphicEq, null, tint = Green, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showQueue = false }) { Text("Done", color = Green) } },
            containerColor = Panel
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeEmbed(
    videoId: String,
    autoplay: Boolean,
    onWebView: (WebView) -> Unit,
    onPlayerProgress: (seconds: Int, duration: Int) -> Unit
) {
    val html = remember(videoId, autoplay) {
        """<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1"><style>*{margin:0;padding:0}html,body,#player{width:100%;height:100%;background:#101116;overflow:hidden;border:0}</style></head><body><div id="player"></div><script>
            var dmPlayer=null, dmShouldPlay=$autoplay;
            function onYouTubeIframeAPIReady(){
              dmPlayer=new YT.Player('player',{videoId:'$videoId',playerVars:{autoplay:${if (autoplay) 1 else 0},playsinline:1,controls:1,rel:0,modestbranding:1},events:{onReady:function(){if(dmShouldPlay)dmPlayer.playVideo();}}});
              setInterval(function(){if(dmPlayer&&dmPlayer.getCurrentTime){DanceMusick.onProgress(dmPlayer.getCurrentTime()||0,dmPlayer.getDuration()||0);}},500);
            }
            function dmPlay(){dmShouldPlay=true;if(dmPlayer)dmPlayer.playVideo();}
            function dmPause(){dmShouldPlay=false;if(dmPlayer)dmPlayer.pauseVideo();}
            function dmSeekTo(seconds){if(dmPlayer&&dmPlayer.seekTo)dmPlayer.seekTo(seconds,true);}
            var ytApi=document.createElement('script');
            ytApi.src='https://www.youtube.com/iframe_api';
            document.head.appendChild(ytApi);
          </script></body></html>"""
    }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    key(videoId) {
        AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.allowFileAccess = false
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                addJavascriptInterface(object {
                    @JavascriptInterface
                    fun onProgress(seconds: Double, duration: Double) {
                        mainHandler.post {
                            onPlayerProgress(seconds.toInt(), duration.toInt())
                        }
                    }
                }, "DanceMusick")
                tag = videoId to autoplay
                onWebView(this)
                loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            val previous = webView.tag as? Pair<*, *>
            if (previous?.first != videoId) {
                webView.tag = videoId to autoplay
                webView.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
            } else if (previous != null && previous.second != autoplay) {
                val command = if (autoplay) "dmPlay()" else "dmPause()"
                webView.evaluateJavascript("window.$command", null)
                webView.tag = videoId to autoplay
            }
        }
        )
    }
}
