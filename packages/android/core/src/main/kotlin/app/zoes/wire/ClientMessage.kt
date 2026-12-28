package app.zoes.wire

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Everything this app sends, keyed by `type`. */
@Serializable
sealed interface ClientMessage {
    @Serializable
    @SerialName("hello")
    data class Hello(
        val token: String?,
        val clientId: String,
        val protocolVersion: Int = Caps.PROTOCOL_MAX,
        val caps: List<String>? = Caps.phone,
        val protocol: VersionRange? = VersionRange.phone,
    ) : ClientMessage

    @Serializable
    @SerialName("pair")
    data class Pair(
        val code: String,
        val name: String,
        val platform: String = "android",
        val protocol: VersionRange? = VersionRange.phone,
    ) : ClientMessage

    @Serializable
    @SerialName("agent.prompt")
    data class Prompt(val agentId: String, val text: String) : ClientMessage

    @Serializable
    @SerialName("agent.interrupt")
    data class Interrupt(val agentId: String) : ClientMessage

    /** The chats on screen, and with front.v1 whether the app is in front. */
    @Serializable
    @SerialName("agent.view")
    data class View(val agentIds: List<String>, val front: Boolean? = null) : ClientMessage

    @Serializable
    @SerialName("agent.timeline")
    data class Timeline(val agentId: String, val beforeSeq: Int? = null, val limit: Int? = null) : ClientMessage

    @Serializable
    @SerialName("permission.resolve")
    data class Resolve(val requestId: String, val decision: String, val option: String? = null) : ClientMessage

    @Serializable
    @SerialName("agent.providers")
    data object ListProviders : ClientMessage

    /** The same `requestId` again joins the create in flight instead of starting a second agent. */
    @Serializable
    @SerialName("agent.create")
    data class Create(val requestId: String, val spec: LaunchSpec) : ClientMessage
}
