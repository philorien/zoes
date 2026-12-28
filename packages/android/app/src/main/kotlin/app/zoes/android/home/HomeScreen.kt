package app.zoes.android.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.zoes.android.R
import app.zoes.android.design.ZIcon
import app.zoes.android.design.Zoes
import app.zoes.domain.HomeGroup
import app.zoes.domain.RECENT_SHOWN
import app.zoes.domain.homeGroups
import app.zoes.domain.projectsOf
import app.zoes.stores.HostModel
import app.zoes.stores.Link
import app.zoes.wire.Scope
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    host: HostModel,
    hosts: List<HostModel>,
    onSelect: (String) -> Unit,
    onOpen: (String) -> Unit,
    onNew: () -> Unit,
    onPair: () -> Unit,
    onSettings: () -> Unit,
) {
    val colors = Zoes.colors
    val state by host.state.collectAsState()
    val search = rememberTextFieldState()
    val query = search.text.toString()
    var project by rememberSaveable(host.id) { mutableStateOf<String?>(null) }
    var allRecent by rememberSaveable(host.id) { mutableStateOf(false) }
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }
    val projects = remember(state.agents) { projectsOf(state.agents) }
    val shown = project?.takeIf { it in projects }
    val groups = remember(state.agents, state.requests, query, shown, now) { homeGroups(state.agents, state.requests, query.trim(), shown, now) }
    val machine = host.credentials.machineName

    Column(
        Modifier.fillMaxSize().background(colors.bg)
            .background(Brush.verticalGradient(listOf(colors.wash, colors.wash.copy(alpha = 0f)), endY = 900f))
            .systemBarsPadding().imePadding(),
    ) {
        HomeHeader(host, state.link, hosts, onSelect, onPair, onSettings)
        Box(Modifier.weight(1f)) {
            when {
                !state.loaded || state.link is Link.Ended ->
                    LinkView(state.link, machine, onRetry = host::reconnectNow, onPairAgain = onPair)
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    item(key = "title") {
                        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Sessions", style = Zoes.largeTitle, color = colors.text, modifier = Modifier.weight(1f))
                            if (projects.isNotEmpty()) ProjectFilter(shown, projects) { project = it }
                        }
                    }
                    if (state.link is Link.Offline) {
                        item(key = "offline") { OfflineStrip(onRetry = host::reconnectNow) }
                    }
                    if (groups.isEmpty()) {
                        item(key = "empty") {
                            val text = when {
                                query.isNotBlank() -> "No sessions match “${query.trim()}”."
                                state.agents.isEmpty() -> "No sessions on $machine yet. Start one below."
                                else -> "No sessions in this project."
                            }
                            Text(text, style = Zoes.callout, color = colors.text2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(32.dp))
                        }
                    }
                    groups.forEach { group ->
                        val cut = group.kind == HomeGroup.Kind.RECENT && !allRecent && group.rows.size > RECENT_SHOWN
                        val rows = if (cut) group.rows.take(RECENT_SHOWN) else group.rows
                        item(key = "head-${group.kind}") {
                            Row(Modifier.padding(start = 20.dp, top = 18.dp, bottom = 4.dp), verticalAlignment = Alignment.Bottom) {
                                Text(group.kind.title, style = Zoes.section, color = colors.text)
                                Spacer(Modifier.width(8.dp))
                                Text("${group.rows.size}", style = Zoes.meta, color = colors.text3)
                            }
                        }
                        items(rows, key = { "${group.kind}-${it.id}" }) { row -> SessionRow(row, onOpen = { onOpen(row.id) }) }
                        if (cut) {
                            item(key = "more") {
                                Text(
                                    "Show ${group.rows.size - RECENT_SHOWN} more", style = Zoes.callout, color = colors.accent,
                                    modifier = Modifier.fillMaxWidth().clickable { allRecent = true }.padding(horizontal = 20.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                    item(key = "foot") { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
        if (state.loaded && state.link !is Link.Ended) {
            SearchDock(search, canStart = state.online && state.may(Scope.SPAWN), onNew = onNew)
        }
    }
}

@Composable
private fun ProjectFilter(shown: String?, projects: List<String>, onPick: (String?) -> Unit) {
    val colors = Zoes.colors
    var open by remember { mutableStateOf(false) }
    Box {
        Row(Modifier.clip(RoundedCornerShape(10.dp)).clickable { open = true }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(shown ?: "All projects", style = Zoes.meta, color = colors.text2)
            Spacer(Modifier.width(4.dp))
            ZIcon(R.drawable.ic_chevron_down, tint = colors.text3, size = 14.dp)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
            (listOf<String?>(null) + projects).forEach { name ->
                DropdownMenuItem(
                    text = { Text(name ?: "All projects", color = colors.text) },
                    trailingIcon = { if (name == shown) ZIcon(R.drawable.ic_check, size = 16.dp) },
                    onClick = {
                        open = false
                        onPick(name)
                    },
                )
            }
        }
    }
}

/** Over saved sessions while the machine is out of reach: they stay readable, and nothing can be sent. */
@Composable
private fun OfflineStrip(onRetry: () -> Unit) {
    val colors = Zoes.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(colors.amberBackground)
            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Reconnecting…", style = Zoes.callout, color = colors.amber, modifier = Modifier.weight(1f))
        Text("Retry", style = Zoes.callout, color = colors.amber, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onRetry).padding(horizontal = 10.dp, vertical = 8.dp))
    }
}
