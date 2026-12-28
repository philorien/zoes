package app.zoes.wire

/** Protocol versions and the optional features a hello negotiates, named `<area>.v<n>`. */
object Caps {
    const val PROTOCOL_MIN = 3
    const val PROTOCOL_MAX = 3

    const val PAIR = "pair.v1"
    const val SCOPES = "scopes.v1"
    const val HOST = "host.v1"
    const val SUMMARY_V2 = "summary.v2"
    const val LAUNCH = "launch.v1"
    const val WORKSPACE = "workspace.v1"
    const val FRONT = "front.v1"

    /** Everything this app speaks, sent in every hello. A cap it can't read the replies of stays out. */
    val phone = listOf(PAIR, SCOPES, HOST, SUMMARY_V2, LAUNCH, WORKSPACE, FRONT)
}

object Limits {
    const val TIMELINE_PAGE = 500
}

/** The WebSocket close codes pocketd ends a socket with. */
object CloseCode {
    const val UNPAIRED = 4401
    const val VERSION_MISMATCH = 4426
}
