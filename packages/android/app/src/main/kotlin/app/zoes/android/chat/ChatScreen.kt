package app.zoes.android.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.zoes.android.design.TopBar
import app.zoes.android.design.Zoes
import app.zoes.chat.Block
import app.zoes.chat.atWork
import app.zoes.chat.topGap
import app.zoes.domain.AgentName
import app.zoes.domain.SessionPlaces
import app.zoes.domain.SessionText
import app.zoes.stores.HostModel
import app.zoes.wire.Scope

/** A scroll offset past any row's height; the list stops at its end. */
private const val PAST_THE_END = 1_000_000

@Composable
fun ChatScreen(host: HostModel, agentId: String, onBack: () -> Unit) {
    val colors = Zoes.colors
    val hostState by host.state.collectAsState()
    val store = remember(host, agentId) { host.chat(agentId) }
    val chat by store.state.collectAsState()
    val agent = hostState.agent(agentId)
    val asks = hostState.requests.filter { it.agentId == agentId }
    val provider = agent?.provider.orEmpty()
    var detail by remember { mutableStateOf<Block?>(null) }
    val draft = rememberTextFieldState()

    Watching(host, agentId, hostState.online)

    val list = rememberLazyListState()
    // The list stays on its newest row as rows come, grow, or lose room to the keyboard or an ask, until the user
    // scrolls away from it; scrolling back to the end follows again.
    var follow by remember { mutableStateOf(true) }
    LaunchedEffect(list) {
        snapshotFlow { list.isScrollInProgress to list.canScrollForward }.collect { (scrolling, behind) ->
            if (scrolling) follow = !behind
            else if (behind && follow) list.scrollToItem(list.layoutInfo.totalItemsCount - 1, PAST_THE_END)
        }
    }
    LaunchedEffect(list, store) {
        snapshotFlow { list.firstVisibleItemIndex == 0 && list.layoutInfo.totalItemsCount > 0 }.collect { atTop -> if (atTop) store.loadOlder() }
    }

    Column(Modifier.fillMaxSize().background(colors.bg).systemBarsPadding().imePadding()) {
        TopBar(agent?.let(SessionText::title) ?: "Session", onBack, subtitle = agent?.let(SessionPlaces::place)?.let { place -> listOfNotNull(place.project, place.branch).joinToString(" · ") })
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                !chat.loaded && chat.problem != null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(chat.problem.orEmpty(), style = Zoes.callout, color = colors.text2, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp))
                    Text("Try again", style = Zoes.callout, color = colors.accent, modifier = Modifier.clickable(onClick = store::load).padding(12.dp))
                }
                !chat.loaded -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = colors.text3, strokeWidth = 2.dp)
                chat.rows.isEmpty() -> Hint("Nothing here yet. Say what you want done.")
                else -> LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                    itemsIndexed(chat.rows, key = { index, _ -> chat.ids[index] }) { index, row ->
                        Column {
                            Spacer(Modifier.height(topGap(chat.rows.getOrNull(index - 1), row).dp))
                            ChatRow(row, chat, provider, onStep = { detail = it }, onRetry = store::retry, onDiscard = store::discard)
                        }
                    }
                }
            }
        }
        asks.firstOrNull()?.let { ask ->
            PermissionCard(ask, more = asks.size - 1, mayAnswer = hostState.online && hostState.may(Scope.APPROVE), resolve = host::resolve)
        }
        Composer(
            draft,
            hint = when {
                !hostState.online -> "No connection"
                !hostState.may(Scope.DRIVE) -> "This phone can only watch"
                else -> "Message ${AgentName.who(provider)}"
            },
            enabled = hostState.online && hostState.may(Scope.DRIVE),
            working = atWork(chat.transcript),
            onSend = { if (store.send(draft.text.toString())) draft.clearText() },
            onStop = store::interrupt,
        )
    }
    detail?.let { StepSheet(it, onClose = { detail = null }) }
}

@Composable
private fun Hint(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, style = Zoes.callout, color = Zoes.colors.text2, textAlign = TextAlign.Center)
    }
}

/** Tells the machine this chat is on screen, and whether the app is in front, for as long as both hold. */
@Composable
private fun Watching(host: HostModel, agentId: String, online: Boolean) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(host, agentId, lifecycle, online) {
        if (!online) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> host.viewing(listOf(agentId), front = true)
                // Nothing is on screen in the background, so the machine tells the phone what ends meanwhile.
                Lifecycle.Event.ON_STOP -> host.viewing(emptyList(), front = false)
                else -> Unit
            }
        }
        // A started lifecycle replays ON_START to a new observer, which is the first send.
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            host.viewing(emptyList(), front = true)
        }
    }
}
