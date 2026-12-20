package dev.krishnasali.aster

import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

val white = Color.White
val dim = Color(0xFFB9BBC9)
val glass = white.copy(.105f)
val capsule = RoundedCornerShape(50)
val panel = RoundedCornerShape(28.dp)
enum class Page { HOME, APPS, STYLE }

@Composable
fun Launcher(host: MainActivity, prefs: SharedPreferences) {
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var space by remember { mutableStateOf(Space.entries[prefs.getInt("space", 0)]) }
    var sky by remember { mutableStateOf(Sky.entries[prefs.getInt("sky", 0)]) }
    var labels by remember { mutableStateOf(prefs.getBoolean("labels", true)) }
    var columns by remember { mutableIntStateOf(prefs.getInt("columns", 4)) }
    var end by remember { mutableLongStateOf(prefs.getLong("end", 0L)) }
    var selected by remember { mutableStateOf<Entry?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var askKeyboard by rememberSaveable { mutableStateOf(false) }
    val apps = host.apps.orEmpty()
    val dockKey = "dock-${space.name}"
    var pins by remember(dockKey, apps) {
        mutableStateOf(prefs.getString(dockKey, null)?.split('|') ?: suggestions(apps, space))
    }
    val pinned = remember(pins, apps) { dock(pins, apps) }
    val ids = pinned.map { it.id }
    fun savePins(next: List<String>) {
        pins = next
        prefs.edit().putString(dockKey, next.joinToString("|")).apply()
        selected = null
    }
    fun home() {
        selected = null
        page = Page.HOME
        query = ""
    }
    fun drawer(keyboard: Boolean) {
        askKeyboard = keyboard
        query = ""
        page = Page.APPS
    }
    val events = host.homeEvent
    LaunchedEffect(events) { if (events > 0) home() }
    BackHandler(enabled = page != Page.HOME) { home() }
    BackHandler(enabled = page == Page.HOME && host.defaultHome) { }
    val colors = darkColorScheme(primary = sky.glow, onPrimary = Color(0xFF17151D),
        surface = Color(0xFF16161F), onSurface = white, surfaceVariant = Color(0xFF272733))
    MaterialTheme(colorScheme = colors) {
        Box(Modifier.fillMaxSize().background(Color(0xFF11111C)), contentAlignment = Alignment.Center) {
            Landscape(sky)
            if (page == Page.HOME) {
                Home(host, space, sky, pinned, labels, end,
                    onSpace = {
                        space = it
                        prefs.edit().putInt("space", it.ordinal).apply()
                    },
                    onTime = {
                        end = it
                        prefs.edit().putLong("end", it).apply()
                    },
                    style = { page = Page.STYLE }, apps = ::drawer,
                    select = { selected = it })
            }
            AnimatedVisibility(page == Page.APPS, enter = slideInVertically { it / 3 } + fadeIn(),
                exit = fadeOut()) {
                Drawer(host, query, { query = it }, askKeyboard, columns, ids, ::home,
                    launch = { host.open(it); home() }, select = { selected = it })
            }
            AnimatedVisibility(page == Page.STYLE, enter = fadeIn(), exit = fadeOut()) {
                Appearance(host, sky, columns, labels, ::home,
                    onSky = { sky = it; prefs.edit().putInt("sky", it.ordinal).apply() },
                    onLabels = { labels = it; prefs.edit().putBoolean("labels", it).apply() },
                    onColumns = { columns = it; prefs.edit().putInt("columns", it).apply() },
                    reset = { prefs.edit().remove(dockKey).apply()
                        pins = suggestions(apps, space)
                        host.toast("${space.title} dock reset")
                    })
            }
        }
        selected?.let { app ->
            Actions(host, app, space, pinned, ::savePins, dismiss = { selected = null })
        }
    }
}

@Composable
private fun Home(
    host: MainActivity, space: Space, sky: Sky, pinned: List<Entry>, labels: Boolean,
    end: Long, onSpace: (Space) -> Unit, onTime: (Long) -> Unit,
    style: () -> Unit, apps: (Boolean) -> Unit, select: (Entry) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val tall = maxHeight >= 510.dp
        val swipe = if (tall) Modifier.pointerInput(Unit) {
            var y = 0f
            detectVerticalDragGestures(onDragStart = { y = 0f },
                onDragEnd = { if (y < -54.dp.toPx()) apps(false) }) { _, dy -> y += dy }
        } else Modifier.verticalScroll(rememberScrollState())
        Column(Modifier.align(Alignment.TopCenter).widthIn(max = 550.dp).fillMaxWidth()
            .then(swipe).heightIn(min = maxHeight).padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.clip(capsule).background(glass).padding(4.dp)) {
                    Space.entries.forEach { item ->
                        val active = item == space
                        Row(Modifier.clip(capsule).background(if (active) white else Color.Transparent)
                            .clickable { onSpace(item) }.height(44.dp).padding(horizontal = 15.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            if (active) {
                                Star(sky.ink, Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                                color = if (active) sky.ink else white, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = style, modifier = Modifier.background(glass, capsule)) {
                    Icon(Icons.Default.Settings, "Customize", tint = white)
                }
            }
            Spacer(Modifier.height(if (tall) 30.dp else 8.dp))
            Clock(space, sky, end, onTime)
            if (tall) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(40.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${space.title} dock", color = white, fontWeight = FontWeight.Medium, fontSize = 16.sp)
                TextButton(onClick = { apps(false) }) {
                    Text("All apps")
                    Icon(Icons.Default.KeyboardArrowUp, null)
                }
            }
            Row(Modifier.fillMaxWidth().background(glass, panel)
                .border(1.dp, white.copy(.12f), panel).padding(horizontal = 5.dp, vertical = 15.dp),
                horizontalArrangement = Arrangement.SpaceEvenly) {
                repeat(CAPACITY) { i ->
                    val app = pinned.getOrNull(i)
                    if (app != null) {
                        AppTile(host, app, Modifier.weight(1f), labels, false,
                            { host.open(app) }, { select(app) })
                    } else Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        IconButton(onClick = { apps(false) }, modifier = Modifier.background(glass, capsule)) {
                            Icon(Icons.Default.Add, "Choose app to pin", tint = white)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().height(56.dp).clip(capsule).background(glass)
                .clickable { apps(true) }.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Search, null, tint = white)
                Spacer(Modifier.width(12.dp))
                Text("Search apps", color = white, fontSize = 16.sp)
                Spacer(Modifier.weight(1f))
                Star(sky.glow, Modifier.size(21.dp))
            }
        }
    }
}

@Composable
private fun Clock(space: Space, sky: Sky, end: Long, onTime: (Long) -> Unit) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(space, end) {
        while (true) {
            now = System.currentTimeMillis()
            delay(if (space == Space.FOCUS && end > now) 500 else 10000)
        }
    }
    val date = Date(now)
    val locale = Locale.getDefault()
    val time = if (android.text.format.DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"
    val left = (remaining(end, now) + 999) / 1000
    val active = space == Space.FOCUS && left > 0
    val value = if (active) "%02d:%02d".format(left / 60, left % 60)
        else SimpleDateFormat(time, locale).format(date)
    Text(SimpleDateFormat("EEEE, d MMMM", locale).format(date), color = white, fontSize = 18.sp)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(value, color = white, fontSize = 84.sp, letterSpacing = (-4).sp,
            fontWeight = FontWeight.Light, maxLines = 1, softWrap = false, lineHeight = 94.sp)
        if (!active && time == "h:mm") {
            Text(SimpleDateFormat("a", locale).format(date), Modifier.padding(start = 10.dp), color = sky.glow)
        }
    }
    if (space == Space.FOCUS) {
        FilledTonalButton(onClick = { onTime(if (active) 0L else System.currentTimeMillis() + SESSION_MS) },
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = sky.glow, contentColor = sky.ink)) {
            Text(when {
                active -> "End session"
                end > 0 -> "Done  ·  Start another 25 min"
                else -> "Start 25 min"
            })
        }
    }
}
