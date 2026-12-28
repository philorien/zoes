package app.zoes.domain

import app.zoes.wire.Project
import app.zoes.wire.Worktree
import org.junit.Assert.assertEquals
import org.junit.Test

class NewSessionTest {
    @Test
    fun `a new session takes the machine's default access`() {
        assertEquals("edits", NewSession.access(machine = "edits", phoneMax = "full"))
    }

    @Test
    fun `with no default it starts on auto`() {
        assertEquals("auto", NewSession.access(machine = null, phoneMax = "full"))
        assertEquals("auto", NewSession.access(machine = "nonsense", phoneMax = "auto"))
    }

    @Test
    fun `it never starts on full by default`() {
        assertEquals("auto", NewSession.access(machine = "full", phoneMax = "full"))
    }

    @Test
    fun `it never passes what the machine lets a phone have`() {
        assertEquals("ask", NewSession.access(machine = "auto", phoneMax = "ask"))
        assertEquals("edits", NewSession.access(machine = null, phoneMax = "edits"))
        assertEquals("ask", NewSession.access(machine = "auto", phoneMax = "nonsense"))
    }

    @Test
    fun `it starts in the project's own checkout, else its first, else its folder`() {
        val tree = Worktree("fix", "/repo-fix", "fix", isMain = false)
        val main = Worktree("repo", "/repo", "main", isMain = true)
        assertEquals("/repo", NewSession.home(Project("/repo", "repo", listOf(tree, main))))
        assertEquals("/repo-fix", NewSession.home(Project("/repo", "repo", listOf(tree))))
        assertEquals("/repo", NewSession.home(Project("/repo", "repo", emptyList())))
    }
}
