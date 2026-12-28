package app.zoes.client

import app.zoes.wire.HelloOk
import app.zoes.wire.ServerError
import app.zoes.wire.ServerMessage

/** What a `DaemonConnection` reports, in the order it happened. */
sealed interface ConnectionEvent {
    /** The machine accepted the hello; its snapshot follows as messages. */
    data class Connected(val hello: HelloOk) : ConnectionEvent

    /** A push, an interim reply, or a reply nobody is awaiting. */
    data class Message(val message: ServerMessage) : ConnectionEvent

    data class Closed(val outcome: CloseOutcome) : ConnectionEvent
}

sealed class DaemonError(message: String) : Exception(message) {
    class Offline : DaemonError("Not connected")

    class TimedOut : DaemonError("The machine didn't answer in time")

    class Closed : DaemonError("The connection dropped")

    class Server(val error: ServerError) : DaemonError(error.message)
}
