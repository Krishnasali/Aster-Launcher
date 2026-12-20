package dev.krishnasali.aster

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(host: MainActivity, app: Entry, modifier: Modifier, labels: Boolean, pinned: Boolean,
            open: () -> Unit, select: () -> Unit) {
    val rev = host.iconRevision
    val icon by produceState<android.graphics.Bitmap?>(null, app.id, rev) {
        value = host.icon(app.id, rev)
    }
    Column(modifier.clip(RoundedCornerShape(16.dp)).combinedClickable(role = Role.Button,
        onClick = open, onLongClick = select, onLongClickLabel = "Dock options and app info")
        .padding(vertical = 4.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            val image = icon
            if (image == null) {
                Box(Modifier.size(51.dp).background(glass, capsule), contentAlignment = Alignment.Center) {
                    Text(app.name.take(1), color = white)
                }
            } else Image(image.asImageBitmap(), if (labels) null else app.name, Modifier.size(51.dp))
            if (pinned) Star(MaterialTheme.colorScheme.primary,
                Modifier.align(Alignment.BottomEnd).background(Color(0xFF16161F), capsule).padding(2.dp).size(12.dp))
        }
        if (labels) Text(app.name, Modifier.padding(top = 7.dp), color = white, maxLines = 1,
            fontSize = 12.sp, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Panel(title: String, close: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(Color(0xFA101019)).safeDrawingPadding().imePadding()
        .padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), color = white, fontSize = 30.sp, fontWeight = FontWeight.Medium)
            IconButton(onClick = close, modifier = Modifier.background(glass, capsule)) {
                Icon(Icons.Default.Close, "Close", tint = white)
            }
        }
        content()
    }
}

@Composable
fun Drawer(host: MainActivity, query: String, edit: (String) -> Unit, keyboard: Boolean,
           columns: Int, pins: List<String>, close: () -> Unit, launch: (Entry) -> Unit,
           select: (Entry) -> Unit) {
    val apps = host.apps.orEmpty()
    val matches = remember(apps, query) { search(apps, query) }
    val focus = remember { FocusRequester() }
    val state = rememberLazyGridState()
    LaunchedEffect(keyboard) { if (keyboard) focus.requestFocus() }
    LaunchedEffect(query) { state.scrollToItem(0) }
    Panel("All apps", close) {
        OutlinedTextField(value = query, onValueChange = edit,
            modifier = Modifier.fillMaxWidth().focusRequester(focus), singleLine = true, shape = capsule,
            leadingIcon = { Icon(Icons.Default.Search, null) }, placeholder = { Text("Search apps") },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { edit("") }) {
                    Icon(Icons.Default.Clear, "Clear search")
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { matches.firstOrNull()?.let(launch) }))
        Text(when {
            host.apps == null -> "Loading apps…"
            matches.isEmpty() -> "No matching apps"
            else -> "${matches.size} apps   ·   Hold an icon to edit your dock"
        }, Modifier.padding(vertical = 18.dp), color = dim, fontSize = 13.sp)
        LazyVerticalGrid(GridCells.Fixed(columns), state = state, verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 20.dp)) {
            items(matches, key = { it.id }) { app ->
                AppTile(host, app, Modifier, true, app.id in pins, { launch(app) }, { select(app) })
            }
        }
    }
}

@Composable
fun Actions(host: MainActivity, app: Entry, space: Space, pinned: List<Entry>,
            save: (List<String>) -> Unit, dismiss: () -> Unit) {
    val ids = pinned.map { it.id }
    val pos = ids.indexOf(app.id)
    AlertDialog(onDismissRequest = dismiss, title = { Text(app.name) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("${space.title} dock", color = dim)
            Spacer(Modifier.height(10.dp))
            if (pos >= 0) {
                Row {
                    TextButton(enabled = pos > 0, onClick = { save(movePin(ids, app.id, -1)) }) { Text("Earlier") }
                    TextButton(enabled = pos < ids.lastIndex, onClick = { save(movePin(ids, app.id, 1)) }) { Text("Later") }
                }
                Button(onClick = { save(ids - app.id) }) { Text("Unpin from dock") }
            } else if (pinned.size < CAPACITY) {
                Button(onClick = { save(ids + app.id) }) { Text("Pin to dock") }
            } else {
                Text("Choose an app to replace", color = white)
                pinned.forEachIndexed { index, other ->
                    TextButton(onClick = { save(ids.toMutableList().apply { set(index, app.id) }) }) {
                        Text("Replace ${other.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = dismiss) { Text("Close") } },
        dismissButton = { TextButton(onClick = { dismiss(); host.info(app) }) { Text("App info") } })
}

@Composable
fun Appearance(host: MainActivity, sky: Sky, columns: Int, labels: Boolean, close: () -> Unit,
               onSky: (Sky) -> Unit, onLabels: (Boolean) -> Unit, onColumns: (Int) -> Unit, reset: () -> Unit) {
    Panel("Customize", close) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)) {
            Text("Landscape", color = white, fontSize = 20.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Sky.entries.forEach { option ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .clickable { onSky(option) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().height(106.dp).clip(RoundedCornerShape(16.dp))
                            .border(2.dp, if (option == sky) option.glow else glass, RoundedCornerShape(16.dp))) {
                            Landscape(option)
                            if (option == sky) Icon(Icons.Default.Check, "Selected",
                                Modifier.padding(8.dp), tint = white)
                        }
                        Text(option.title, Modifier.padding(top = 6.dp), color = white, fontSize = 13.sp)
                    }
                }
            }
            HorizontalDivider(color = glass)
            Text("App drawer columns", color = white)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (count in 3..5) FilterChip(selected = count == columns, onClick = { onColumns(count) },
                    label = { Text("$count columns") })
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Dock labels", Modifier.weight(1f), color = white)
                Switch(checked = labels, onCheckedChange = onLabels)
            }
            OutlinedButton(onClick = reset) { Text("Reset current dock") }
            HorizontalDivider(color = glass)
            Text("Home app", color = white, fontSize = 20.sp)
            Text("Try Aster before choosing a default. To switch back, select your previous launcher in Android’s Home app settings.",
                color = dim)
            Button(onClick = host::chooseHome, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(if (host.defaultHome) "Change home app" else "Set as home app")
            }
            Text("Aster  /  0.1.0     ·     Offline, on this device", color = dim, fontSize = 13.sp)
        }
    }
}
