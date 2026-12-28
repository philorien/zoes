package app.zoes.domain

/** The desktop sidebar's naming rules (`pocket/src/sidebar*.rs`), as the phone's home list uses them. */
object Sidebar {
    data class Card(
        val id: String,
        val title: String,
        val status: Status,
        /** Unix milliseconds. */
        val createdAt: Long,
        /** Unix milliseconds of its last status step. */
        val updatedAt: Long,
        val pinned: Boolean = false,
    )

    /** A worktree's place: its branch, or its folder when detached. */
    fun treePlace(path: String, branch: String): String =
        if (branch.isEmpty() || branch == "detached") basename(path) else branch

    /** The project's own Local: the name it was given, else "Local". */
    fun ownLocalName(given: String?): String = given?.takeIf { it.isNotEmpty() } ?: "Local"

    private fun basename(path: String) = path.split('/').lastOrNull { it.isNotEmpty() } ?: path
}
