package app.zoes.chat

import org.junit.Assert.assertEquals
import org.junit.Test

private fun msg(text: String) = Message("m", 0, text)
private fun tool(kind: ToolKind, status: CallStatus = CallStatus.Ok, name: String = "") = Block.Tool(Call("t", name, kind, status))

class StepTextTest {
    @Test
    fun `a finished step says what was done, and a running one what is being done`() {
        assertEquals("Ran ls", stepLabel(tool(ToolKind.Shell("ls"))))
        assertEquals("Running ls", stepLabel(tool(ToolKind.Shell("ls"), CallStatus.Running)))
    }

    @Test
    fun `a step that failed says it was tried, not that it was done`() {
        assertEquals("Tried pwd", stepLabel(tool(ToolKind.Shell("pwd"), CallStatus.Failed)))
        assertEquals("Couldn't read main.kt", stepLabel(tool(ToolKind.Read("src/main.kt"), CallStatus.Failed)))
    }

    @Test
    fun `a file step names the file, not its folders`() {
        assertEquals("Read main.kt", stepLabel(tool(ToolKind.Read("/repo/src/main.kt"))))
        assertEquals("Edited main.kt", stepLabel(tool(ToolKind.Edit("src\\main.kt"))))
    }

    @Test
    fun `a command of several lines shows its first`() {
        assertEquals("Ran cd repo", stepLabel(tool(ToolKind.Shell("cd repo\nmake test"))))
    }

    @Test
    fun `a tool the app doesn't know goes by its description, else its name`() {
        assertEquals("Look up the docs", stepLabel(tool(ToolKind.Other("{}", "Look up the docs"), name = "mcp__docs")))
        assertEquals("mcp__docs", stepLabel(tool(ToolKind.Other("{}", ""), name = "mcp__docs")))
    }

    @Test
    fun `the live line stays out while a step runs, and shows between steps`() {
        val running = Transcript(listOf(Turn("u1", msg("go"), listOf(tool(ToolKind.Shell("make"), CallStatus.Running)))))
        val between = Transcript(listOf(Turn("u1", msg("go"), listOf(tool(ToolKind.Shell("make"))))))
        assertEquals(true, onRunningStep(running))
        assertEquals(false, onRunningStep(between))
        assertEquals(false, onRunningStep(Transcript()))
    }

    @Test
    fun `a reply copies as its words without its work`() {
        val t = Transcript(listOf(Turn("u1", msg("go"), listOf(Block.Text(msg("First.")), tool(ToolKind.Shell("ls")), Block.Text(msg("Done."))), End.Done(1))))
        assertEquals("First.\n\nDone.", replyText(t, 0..0))
    }
}
