package app.zoes.domain

import app.zoes.wire.AgentSummary
import app.zoes.wire.PermissionRequest

data class SessionGroups(val upNext: List<String>, val working: List<String>, val recent: List<String>) {
    companion object {
        operator fun invoke(upNext: List<String>, cards: List<Sidebar.Card>, ids: Set<String>): SessionGroups {
            val shown = cards.filter { it.id in ids }
            return SessionGroups(
                upNext = upNext.filter { it in ids },
                working = Workspaces.working(shown),
                recent = Workspaces.recent(shown, skipping = upNext.toSet()),
            )
        }
    }
}

data class HomeRow(
    val id: String,
    val title: String,
    val provider: String,
    val status: Status,
    val line: SessionLine,
    /** How long ago its status last moved. */
    val time: String,
) {
    val working: Boolean get() = status == Status.WORKING
}

data class HomeGroup(val kind: Kind, val rows: List<HomeRow>) {
    enum class Kind(val title: String) { UP_NEXT("Up next"), WORKING("Working"), RECENT("Recent") }
}

/** Recent shows this many rows until asked for all; its group holds them all. */
const val RECENT_SHOWN = 20

/** `requests` are the open asks in the order they came. A null `project` is every project and thread. */
fun homeGroups(
    agents: List<AgentSummary>,
    requests: List<PermissionRequest>,
    query: String,
    project: String?,
    nowMs: Long,
): List<HomeGroup> {
    val store = SessionsStore(agents)
    val places = places(store)
    val ids = places.filter { (id, place) ->
        val s = store.sessions.getValue(id)
        (project == null || place?.project == project) && Workspaces.matches(
            query,
            listOfNotNull(SessionText.title(s), place?.project, place?.name, place?.branch, s.branch, AgentName.full(s.provider)),
        )
    }.keys
    val groups = SessionGroups(store.upNext, ids.map { SessionModel.card(store.sessions.getValue(it)) }, ids)
    val asks = requests.groupBy { it.agentId }

    fun row(id: String): HomeRow {
        val s = store.sessions.getValue(id)
        val status = SessionModel.status(s)
        val state = SessionText.state(s, status, asks[id].orEmpty())
        return HomeRow(
            id = id,
            title = SessionText.title(s),
            provider = s.provider,
            status = status,
            line = SessionLine(s.pinned == true, SessionPlaces.parts(places[id], status, state, inProject = project != null)),
            time = TimeText.ago(s.updatedAt, nowMs),
        )
    }

    return listOf(
        HomeGroup.Kind.UP_NEXT to groups.upNext,
        HomeGroup.Kind.WORKING to groups.working,
        HomeGroup.Kind.RECENT to groups.recent,
    ).filter { it.second.isNotEmpty() }.map { (kind, shown) -> HomeGroup(kind, shown.map(::row)) }
}

fun projectsOf(agents: List<AgentSummary>): List<String> =
    places(SessionsStore(agents)).values.mapNotNull { it?.project }.distinct()
        .sortedWith(compareBy<String> { it.lowercase() }.thenBy { it })

private fun places(store: SessionsStore): Map<String, SessionPlace?> =
    (store.upNext + store.recent).distinct().associateWith { SessionPlaces.place(store.listedUnder(store.sessions.getValue(it))) }
