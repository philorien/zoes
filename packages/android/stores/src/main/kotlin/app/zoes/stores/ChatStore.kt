package app.zoes.stores

import app.zoes.chat.Held
import app.zoes.chat.Row
import app.zoes.chat.Session
import app.zoes.chat.Transcript
import app.zoes.client.ConnectionEvent
import app.zoes.client.DaemonConnection
import app.zoes.client.DaemonError
import app.zoes.wire.AgentList
import app.zoes.wire.AgentStream
import app.zoes.wire.AgentSummary
import app.zoes.wire.AgentTimeline
import app.zoes.wire.AgentUpdate
import app.zoes.wire.ClientMessage
import app.zoes.wire.Limits
import app.zoes.wire.TimelineItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** One chat as its screen draws it. */
data class ChatState(
    /** The first page came; until then an empty transcript says nothing. */
    val loaded: Boolean = false,
    val transcript: Transcript = Transcript(),
    val rows: List<Row> = emptyList(),
    /** Each row's stable id, alongside `rows`. */
    val ids: List<String> = emptyList(),
    val hasOlder: Boolean = false,
    /** `Row.Pending(i)` draws `outgoing[i]`. */
    val outgoing: List<Outgoing> = emptyList(),
    /** Why the timeline didn't load. */
    val problem: String? = null,
)

/** One agent's timeline, folded into rows, and the prompts sent into it. Used from `scope`'s thread only. */
class ChatStore(
    val agentId: String,
    private val connection: DaemonConnection,
    private val scope: CoroutineScope,
    /** The agent's timeline clears so far; when it moves, held items are stale. */
    private var resets: Int = 0,
) {
    private var held = Held()
    private val session = Session()
    private var outgoing = emptyList<Outgoing>()
    private var nextKey = 0
    private var loading = false

    /** Moves when the timeline is cleared, so a page asked for before then is dropped when it comes. */
    private var cleared = 0
    private var problem: String? = null
    private val _state = MutableStateFlow(ChatState())

    val state: StateFlow<ChatState> = _state.asStateFlow()

    fun on(event: ConnectionEvent) {
        when (event) {
            is ConnectionEvent.Connected -> load()
            is ConnectionEvent.Message -> when (val message = event.message) {
                is AgentStream -> if (message.agentId == agentId) take(held.stream(message.item), listOf(message.item))
                is AgentUpdate -> sync(message.agent)
                // What an update said while the phone was away comes only in the list after hello.
                is AgentList -> message.agents.forEach(::sync)
                else -> Unit
            }
            is ConnectionEvent.Closed -> Unit
        }
    }

    private fun sync(agent: AgentSummary) {
        val now = agent.resets ?: 0
        if (agent.id != agentId || now == resets) return
        resets = now
        cleared++
        held = Held()
        loading = false
        problem = null
        publish()
        load()
    }

    /** Asks for the newest page; what's held stays on screen meanwhile. */
    fun load() {
        if (loading) return
        loading = true
        val asked = cleared
        scope.launch {
            try {
                val after = held.items.lastOrNull()?.seq
                val page = connection.request(ClientMessage.Timeline(agentId, limit = Limits.TIMELINE_PAGE)) as AgentTimeline
                if (asked != cleared) return@launch
                problem = null
                take(held.page(page, older = false, after = after), page.items)
            } catch (e: DaemonError) {
                if (asked != cleared) return@launch
                problem = e.message
                publish()
            } finally {
                if (asked == cleared) loading = false
            }
        }
    }

    /** Asks for the page before the oldest item held, when the top of the list is reached. */
    fun loadOlder() {
        val oldest = held.items.firstOrNull()?.seq
        if (loading || !held.hasOlder || oldest == null) return
        loading = true
        val asked = cleared
        scope.launch {
            try {
                val page = connection.request(ClientMessage.Timeline(agentId, beforeSeq = oldest, limit = Limits.TIMELINE_PAGE)) as AgentTimeline
                if (asked == cleared) take(held.page(page, older = true), emptyList())
            } catch (_: DaemonError) {
                // The top row asks again the next time it comes on screen.
            } finally {
                if (asked == cleared) loading = false
            }
        }
    }

    /** Sends a prompt; it shows under the transcript at once. False for an empty one. */
    fun send(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        val sent = Outgoing(nextKey++, trimmed, afterSeq = held.items.lastOrNull()?.seq ?: -1)
        outgoing += sent
        publish()
        scope.launch {
            val failure = try {
                connection.request(ClientMessage.Prompt(agentId, trimmed))
                null
            } catch (e: DaemonError) {
                e.message ?: "It wasn't sent"
            }
            // A command may echo nothing, so the machine taking it is all there is to wait for.
            outgoing = if (failure == null && isCommand(trimmed)) outgoing.filter { it.key != sent.key }
            else outgoing.map { if (it.key == sent.key) it.copy(acked = failure == null, failure = failure) else it }
            publish()
        }
        return true
    }

    fun retry(key: Int) {
        val failed = outgoing.firstOrNull { it.key == key && it.failure != null } ?: return
        outgoing -= failed
        send(failed.text)
    }

    fun discard(key: Int) {
        outgoing = outgoing.filter { it.key != key }
        publish()
    }

    fun interrupt() {
        scope.launch {
            try {
                connection.request(ClientMessage.Interrupt(agentId))
            } catch (_: DaemonError) {
                // The agent's status says whether it stopped; there's nothing to undo here.
            }
        }
    }

    private fun take(next: Held, arrived: List<TimelineItem>) {
        if (outgoing.isNotEmpty()) {
            // A page after a reconnect repeats items already held, and an echo settles a send once.
            val known = held.items.mapTo(HashSet()) { it.id }
            outgoing = arrived.filter { it.id !in known }.fold(outgoing, ::settle)
        }
        held = next
        publish()
    }

    private fun publish() {
        session.update(held.items, pending = outgoing.size, sending = outgoing.any { it.sending })
        _state.value = ChatState(held.loaded, session.transcript, session.rows, session.ids, held.hasOlder, outgoing, problem)
    }
}
