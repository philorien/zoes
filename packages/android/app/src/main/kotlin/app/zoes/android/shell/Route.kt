package app.zoes.android.shell

/** A screen and what it shows. The first of the stack is always `Home`. */
sealed interface Route {
    data object Home : Route
    data class Chat(val hostId: String, val agentId: String) : Route
    data class NewSession(val hostId: String) : Route
    data object Settings : Route

    /** `link` is a pairing link already in hand, from a scan or a tap. */
    data class Pair(val link: String? = null) : Route

    fun encoded(): String = when (this) {
        Home -> "home"
        is Chat -> "chat\n$hostId\n$agentId"
        is NewSession -> "new\n$hostId"
        Settings -> "settings"
        is Pair -> "pair\n${link.orEmpty()}"
    }

    companion object {
        fun decode(text: String): Route? {
            val parts = text.split("\n")
            return when (parts[0]) {
                "home" -> Home
                "chat" -> parts.takeIf { it.size == 3 }?.let { Chat(it[1], it[2]) }
                "new" -> parts.takeIf { it.size == 2 }?.let { NewSession(it[1]) }
                "settings" -> Settings
                "pair" -> Pair(parts.getOrNull(1)?.ifEmpty { null })
                else -> null
            }
        }
    }
}
