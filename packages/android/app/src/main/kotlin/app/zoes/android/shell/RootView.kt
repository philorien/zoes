package app.zoes.android.shell

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import app.zoes.android.chat.ChatScreen
import app.zoes.android.home.HomeScreen
import app.zoes.android.newsession.NewSessionScreen
import app.zoes.android.pairing.PairScreen
import app.zoes.android.settings.SettingsScreen
import app.zoes.stores.AppModel

/**
 * The one place a `Route` meets a screen. With no machine paired the app is its pairing screen; `incoming` is a
 * pairing link the system handed over, shown once.
 */
@Composable
fun RootView(app: AppModel, incoming: String?, onIncomingShown: () -> Unit) {
    val nav = rememberNavigator()
    val hosts by app.hosts.collectAsState()
    val selected by app.selected.collectAsState()
    val saved = rememberSaveableStateHolder()

    LaunchedEffect(incoming) {
        if (incoming != null) {
            nav.push(Route.Pair(incoming))
            onIncomingShown()
        }
    }
    BackHandler(enabled = nav.stack.size > 1) { nav.pop() }
    // A screen that left the stack starts over the next time it opens, rather than with what was typed in it before.
    val open = nav.stack.map(Route::encoded)
    val held = remember { mutableSetOf<String>() }
    LaunchedEffect(open) {
        (held - open.toSet()).forEach(saved::removeState)
        held.clear()
        held += open
    }

    val route = nav.top
    val host = app.host(selected)
    saved.SaveableStateProvider(route.encoded()) {
        when {
            route is Route.Pair -> PairScreen(app, route.link, onDone = { nav.pop() }, onBack = { nav.pop() })
            host == null -> PairScreen(app, link = null, onDone = {}, onBack = null)
            route is Route.Chat -> when (val on = app.host(route.hostId)) {
                null -> LaunchedEffect(route) { nav.pop() }
                else -> ChatScreen(on, route.agentId, onBack = { nav.pop() })
            }
            route is Route.NewSession -> when (val on = app.host(route.hostId)) {
                null -> LaunchedEffect(route) { nav.pop() }
                else -> NewSessionScreen(on, onBack = { nav.pop() }, onStarted = { nav.replace(Route.Chat(on.id, it)) })
            }
            route is Route.Settings -> SettingsScreen(app, onBack = { nav.pop() }, onPair = { nav.push(Route.Pair()) }, onForgot = nav::forget)
            else -> HomeScreen(
                host, hosts,
                onSelect = app::select,
                onOpen = { nav.push(Route.Chat(host.id, it)) },
                onNew = { nav.push(Route.NewSession(host.id)) },
                onPair = { nav.push(Route.Pair()) },
                onSettings = { nav.push(Route.Settings) },
            )
        }
    }
}
