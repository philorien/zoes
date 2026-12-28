package app.zoes.stores

import app.zoes.client.Credentials
import app.zoes.client.DaemonConnection
import app.zoes.client.DaemonError
import app.zoes.wire.AgentCreated
import app.zoes.wire.AgentProviders
import app.zoes.wire.ClientMessage
import app.zoes.wire.LaunchSpec
import java.util.UUID
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/** One paired machine: its connection, what it last said, and the chats the phone has open on it. Used from `scope`'s thread only. */
class HostModel(val credentials: Credentials, private val scope: CoroutineScope, http: OkHttpClient) {
    private val connection = DaemonConnection(
        DaemonConnection.Config(credentials.host, credentials.deviceToken, credentials.clientId),
        scope,
        http,
    )
    private val _state = MutableStateFlow(HostState())
    private val chats = mutableMapOf<String, ChatStore>()

    val id get() = credentials.deviceId
    val state: StateFlow<HostState> = _state.asStateFlow()

    fun start() {
        scope.launch {
            connection.events.collect { event ->
                _state.update { it.on(event) }
                chats.values.forEach { it.on(event) }
            }
        }
        connection.start()
    }

    fun stop() = connection.stop()

    fun reconnectNow() = connection.reconnectNow()

    fun chat(agentId: String): ChatStore = chats.getOrPut(agentId) {
        ChatStore(agentId, connection, scope, resets = state.value.agent(agentId)?.resets ?: 0).also { if (state.value.online) it.load() }
    }

    /** Tells the machine which chats are on screen and whether the app is in front, so it knows what the user has seen. */
    fun viewing(agentIds: List<String>, front: Boolean) {
        scope.launch {
            try {
                connection.send(ClientMessage.View(agentIds, front))
            } catch (_: DaemonError) {
                // Offline: the next hello starts from nothing on screen, and the open chat says so again.
            }
        }
    }

    /** @throws DaemonError */
    suspend fun resolve(requestId: String, decision: String, option: String? = null) {
        connection.request(ClientMessage.Resolve(requestId, decision, option))
    }

    /** @throws DaemonError */
    suspend fun providers(): AgentProviders = connection.request(ClientMessage.ListProviders) as AgentProviders

    /**
     * Starts a session and returns its agent's id. Making a worktree and running its setup can take minutes.
     * @throws DaemonError
     */
    suspend fun create(spec: LaunchSpec): String {
        val created = connection.request(ClientMessage.Create(UUID.randomUUID().toString(), spec), timeout = 10.minutes)
        return (created as AgentCreated).agentId
    }
}
