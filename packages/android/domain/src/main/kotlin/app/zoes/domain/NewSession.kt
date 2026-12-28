package app.zoes.domain

import app.zoes.wire.Access
import app.zoes.wire.Checkout
import app.zoes.wire.Project

object NewSession {
    private val narrowestFirst = listOf(Access.ASK, Access.EDITS, Access.AUTO, Access.FULL)

    /**
     * The access a session started from the phone gets: the machine's own default, else Auto. Never Full, which a
     * phone picks only on purpose, and never past [phoneMax], what the machine lets a phone have.
     */
    fun access(machine: String?, phoneMax: String): String {
        val wanted = machine?.takeIf { it in narrowestFirst && it != Access.FULL } ?: Access.AUTO
        val cap = narrowestFirst.indexOf(phoneMax).coerceAtLeast(0)
        return narrowestFirst[minOf(narrowestFirst.indexOf(wanted), cap)]
    }

    /** Where a session starts until another checkout is picked: the project's own. */
    fun home(project: Project): String = (project.worktrees.firstOrNull { it.isMain } ?: project.worktrees.firstOrNull())?.path ?: project.path

    fun checkout(path: String) = Checkout(worktree = path)
}
