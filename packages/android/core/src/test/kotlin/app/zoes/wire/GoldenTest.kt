package app.zoes.wire

import java.io.File
import kotlinx.serialization.json.JsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** pocketd's own golden frames, so the two sides can't drift apart. */
class GoldenTest {
    private val golden = File("../../pocketd/internal/proto/testdata/golden")

    private fun server(name: String) = ServerFrame.decode(File(golden, "server/$name.json").readText())

    private fun client(name: String): JsonElement = WireJson.parseToJsonElement(File(golden, "client/$name.json").readText())

    private fun sent(id: String, message: ClientMessage): JsonElement = WireJson.parseToJsonElement(ClientFrame(id, message).encoded())

    @Test
    fun `every server golden decodes, known or not`() {
        val files = File(golden, "server").listFiles { f -> f.extension == "json" }!!
        assertTrue(files.size > 100)
        val known = files.count { ServerFrame.decode(it.readText()).message !is ServerMessage.Unknown }
        assertTrue("only $known frames were read as known", known >= 60)
    }

    @Test
    fun `hello ok carries the host and the scopes`() {
        val ok = server("hello_ok_host").message as HelloOk
        assertEquals("mac", ok.hostname)
        assertEquals(HostState(tailnet = true, keepingAwake = false, terminals = true), ok.host)
        val scoped = server("hello_ok_scopes").message as HelloOk
        assertFalse(scoped.scopes.isNullOrEmpty())
    }

    @Test
    fun `an agent list holds summaries with their project and branch`() {
        val frame = server("agent_list")
        assertEquals("l1", frame.id)
        val agent = (frame.message as AgentList).agents.single()
        assertEquals("fix tests", agent.title)
        assertEquals(AgentStatus.IDLE, agent.status)
        assertEquals("pocket", agent.project)
        assertEquals("main", agent.branch)
    }

    @Test
    fun `a timeline's items decode by kind`() {
        val timeline = server("timeline").message as AgentTimeline
        assertTrue(timeline.items.isNotEmpty())
        assertTrue(timeline.items.none { it.body is TimelineBody.Unknown })
    }

    @Test
    fun `a permission request names its tool, its command and its options`() {
        val request = (server("permission_request").message as PermissionAsk).request
        assertEquals("Bash", request.toolName)
        assertEquals(ToolDetail.Shell("rm x", "remove"), request.detail)
        assertEquals(listOf(PermissionOption("always", "Yes, and always allow access to /w")), request.options)
        assertEquals(true, request.feedback)
    }

    @Test
    fun `an error keeps its code`() {
        val error = server("error_scope_denied").message as ServerError
        assertEquals(ErrorCode.SCOPE_DENIED, error.code)
    }

    @Test
    fun `launch replies are interim until the agent is created`() {
        assertTrue(server("agent_creating").message.isInterim)
        assertTrue(server("agent_progress").message.isInterim)
        val created = server("agent_created").message
        assertFalse(created.isInterim)
        assertEquals(AgentCreated("r1", "a1", "t1"), created)
    }

    @Test
    fun `a type this build doesn't know is kept as unknown`() {
        assertEquals(ServerMessage.Unknown("from.the.future"), ServerFrame.decode("""{"type":"from.the.future","x":1}""").message)
    }

    @Test
    fun `hello is written as pocketd reads it`() {
        assertEquals(client("hello_caps"), sent("h1", ClientMessage.Hello("t", "phone", caps = listOf("pair.v1"))))
    }

    @Test
    fun `pair names the platform`() {
        val golden = client("pair")
        val name = golden.toString().substringAfter("\"name\":\"").substringBefore('"')
        val code = golden.toString().substringAfter("\"code\":\"").substringBefore('"')
        val platform = golden.toString().substringAfter("\"platform\":\"").substringBefore('"')
        assertEquals(golden, sent("p1", ClientMessage.Pair(code, name, platform)))
    }

    @Test
    fun `chat verbs are written as pocketd reads them`() {
        assertEquals(client("agent_prompt"), sent("p1", ClientMessage.Prompt("a1", "hi")))
        assertEquals(client("permission_resolve"), sent("r1", ClientMessage.Resolve("q1", Decision.DENY)))
    }

    @Test
    fun `a new session in an existing worktree is written as pocketd reads it`() {
        val spec = LaunchSpec(
            project = "/Users/me/pocket", checkout = Checkout(worktree = "/Users/me/.worktrees/pocket/fix"), provider = "claude",
            access = Access.ASK, plan = false, prompt = "fix the flaky test", chat = true,
        )
        assertEquals(client("agent_create_chat"), sent("c9", ClientMessage.Create("r9", spec)))
    }
}
