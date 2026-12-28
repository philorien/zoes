package app.zoes.android.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable

/** The stack of screens, kept through a rotation and the process being put away. */
class Navigator(routes: List<Route> = listOf(Route.Home)) {
    val stack = mutableStateListOf<Route>().apply { addAll(routes.ifEmpty { listOf(Route.Home) }) }

    val top: Route get() = stack.last()

    fun push(route: Route) {
        if (top != route) stack += route
    }

    /** Back to the screen below; false at the root. */
    fun pop(): Boolean {
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    /** Puts `route` in place of the screen on top: a new session becomes its chat. */
    fun replace(route: Route) {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
        push(route)
    }

    fun forget(hostId: String) {
        stack.removeAll { it is Route.Chat && it.hostId == hostId || it is Route.NewSession && it.hostId == hostId }
    }
}

@Composable
fun rememberNavigator(): Navigator = rememberSaveable(
    saver = Saver<Navigator, List<String>>(
        save = { it.stack.map(Route::encoded) },
        restore = { saved -> Navigator(saved.mapNotNull(Route::decode)) },
    ),
) { Navigator() }
