package app.zoes.stores

import app.zoes.client.CloseOutcome
import app.zoes.client.ConnectionEvent
import app.zoes.wire.AgentList
import app.zoes.wire.AgentStatus
import app.zoes.wire.AgentSummary
import app.zoes.wire.AgentUpdate
import app.zoes.wire.HelloOk
import app.zoes.wire.HostChanged
import app.zoes.wire.PermissionAsk
import app.zoes.wire.PermissionRequest
import app.zoes.wire.PermissionResolved
import app.zoes.wire.Project
import app.zoes.wire.ProjectList

/** How the link to a machine stands. */
sealed interface Link {
    /** The first dial since the app opened the machine. */
    data object Connecting : Link
    data object Online : Link

    /** It dropped, or a dial failed; the connection is dialing again. */
    data object Offline : Link

    /** The machine refused this phone for good: pair again, or update a side. */
    data class Ended(val outcome: CloseOutcome) : Link
}

/** Everything the phone holds of one machine, apart from its open chats. */
data class HostState(
    val link: Link = Link.Connecting,
    val hello: HelloOk? = null,
    /** Every agent that isn't closed, as pocketd lists them. */
    val agents: List<AgentSummary> = emptyList(),
    /** The asks agents wait on, oldest first. */
    val requests: List<PermissionRequest> = emptyList(),
    val projects: List<Project> = emptyList(),
    /** An agent list has come since the app opened the machine, so an empty one means no sessions. */
    val loaded: Boolean = false,
) {
    val online get() = link is Link.Online

    fun may(scope: String) = hello?.may(scope) ?: false

    fun agent(id: String) = agents.firstOrNull { it.id == id }

    fun on(event: ConnectionEvent): HostState = when (event) {
        // pocketd re-sends every open ask after hello, so held ones may have been answered meanwhile.
        is ConnectionEvent.Connected -> copy(link = Link.Online, hello = event.hello, requests = emptyList())
        is ConnectionEvent.Closed -> when (val outcome = event.outcome) {
            is CloseOutcome.Retrying -> copy(link = Link.Offline)
            CloseOutcome.Stopped -> this
            else -> copy(link = Link.Ended(outcome))
        }
        is ConnectionEvent.Message -> when (val message = event.message) {
            is AgentList -> withAgents(message.agents.filter { it.status != AgentStatus.CLOSED }).copy(loaded = true)
            is AgentUpdate -> withAgents(upsert(message.agent))
            is PermissionAsk -> copy(requests = requests.filter { it.requestId != message.request.requestId } + message.request)
            is PermissionResolved -> copy(requests = requests.filter { it.requestId != message.requestId })
            is ProjectList -> copy(projects = message.projects)
            is HostChanged -> copy(hello = hello?.copy(host = message.host))
            else -> this
        }
    }

    private fun upsert(agent: AgentSummary): List<AgentSummary> = when {
        agent.status == AgentStatus.CLOSED -> agents.filter { it.id != agent.id }
        agents.any { it.id == agent.id } -> agents.map { if (it.id == agent.id) agent else it }
        else -> agents + agent
    }

    /** An ask whose agent is gone can never be answered. */
    private fun withAgents(next: List<AgentSummary>): HostState {
        val ids = next.mapTo(HashSet()) { it.id }
        return copy(agents = next, requests = requests.filter { it.agentId in ids })
    }
}
