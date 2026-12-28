package app.zoes.stores

import app.zoes.client.Credentials
import app.zoes.client.FakeDaemon
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonElement
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/** One chat against a scripted machine, through the timeline being cleared and the link dropping. */
class ChatStoreTest {
    private val daemon = FakeDaemon()
    private val thread = Dispatchers.Default.limitedParallelism(1)
    private val scope = CoroutineScope(thread)
    private val host = HostModel(Credentials(daemon.host, "tok", "d1", "studio", "android-test"), scope, OkHttpClient())

    @After
    fun tearDown() {
        scope.cancel()
        daemon.close()
    }

    private fun timed(block: suspend CoroutineScope.() -> Unit) = runBlocking { withTimeout(10.seconds, block) }

    private fun agent(resets: Int) =
        """{"id":"a1","terminalId":"t1","title":"x","cwd":"/w","provider":"claude","status":"idle","attached":true,"epoch":1,"maxSeq":9,"createdAt":1,"updatedAt":2,"resets":$resets}"""

    private fun user(seq: Int, text: String) = """{"kind":"user","id":"i$seq","seq":$seq,"ts":$seq,"text":"$text"}"""

    private fun page(id: JsonElement?, items: String, hasOlder: Boolean = false) =
        """{"type":"agent.timeline","id":$id,"agentId":"a1","epoch":1,"items":[$items],"hasOlder":$hasOlder,"maxSeq":9}"""

    private fun prompts(chat: ChatStore) = chat.state.value.transcript.turns.map { it.prompt?.text }

    /** The chat open with `items` as its first page. */
    private suspend fun open(items: String, hasOlder: Boolean = false): Pair<FakeDaemon.Peer, ChatStore> {
        withContext(thread) { host.start() }
        val peer = daemon.acceptHello()
        peer.send("""{"type":"agent.list","agents":[${agent(0)}]}""")
        host.state.first { it.loaded }
        val chat = withContext(thread) { host.chat("a1") }
        peer.send(page(peer.next()["id"], items, hasOlder))
        chat.state.first { it.loaded }
        return peer to chat
    }

    @Test
    fun `a prompt delivered just before the link dropped settles by its echo`() = timed {
        val (peer, chat) = open("")
        withContext(thread) { chat.send("deploy") }
        peer.next()
        peer.socket.close(1001, "")
        chat.state.first { it.outgoing.singleOrNull()?.failure != null }
        val again = daemon.acceptHello()
        again.send(page(again.next()["id"], user(1, "deploy")))
        assertEquals(emptyList<Outgoing>(), chat.state.first { it.transcript.turns.size == 1 }.outgoing)
    }

    @Test
    fun `a timeline cleared while an older page loads is asked for again, and the stale page is dropped`() = timed {
        val (peer, chat) = open(user(8, "old8"), hasOlder = true)
        withContext(thread) { chat.loadOlder() }
        val older = peer.next()
        peer.send("""{"type":"agent.update","agent":${agent(1)}}""")
        val fresh = peer.next()
        peer.send(page(older["id"], user(7, "old7")))
        peer.send(page(fresh["id"], user(1, "new")))
        chat.state.first { it.loaded && it.transcript.turns.isNotEmpty() }
        assertEquals(listOf<String?>("new"), prompts(chat))
    }

    @Test
    fun `a timeline cleared while the phone was away is loaded afresh`() = timed {
        val (peer, chat) = open(user(8, "old8"))
        peer.socket.close(1001, "")
        val again = daemon.acceptHello()
        val stale = again.next()
        again.send("""{"type":"agent.list","agents":[${agent(1)}]}""")
        val fresh = again.next()
        again.send(page(stale["id"], user(8, "old8")))
        again.send(page(fresh["id"], user(1, "new")))
        chat.state.first { state -> state.loaded && state.transcript.turns.any { it.prompt?.text == "new" } }
        assertEquals(listOf<String?>("new"), prompts(chat))
    }

    @Test
    fun `an echo seen before the link dropped, come again in the next page, settles no second send`() = timed {
        val (peer, chat) = open(user(4, "hello"))
        withContext(thread) { chat.send("yes") }
        peer.next()
        withContext(thread) { chat.send("yes") }
        peer.next()
        peer.send("""{"type":"agent.stream","agentId":"a1","epoch":1,"item":${user(5, "yes")}}""")
        chat.state.first { it.outgoing.size == 1 }
        peer.socket.close(1001, "")
        chat.state.first { it.outgoing.single().failure != null }
        val again = daemon.acceptHello()
        again.send(page(again.next()["id"], user(4, "hello") + "," + user(5, "yes") + "," + user(6, "later")))
        assertEquals(1, chat.state.first { it.transcript.turns.size == 3 }.outgoing.size)
    }

    @Test
    fun `a slash command, which echoes nothing, settles when the machine takes it`() = timed {
        val (peer, chat) = open("")
        withContext(thread) { chat.send("/clear") }
        val sent = chat.state.first { it.outgoing.size == 1 }
        assertEquals(true, sent.outgoing.single().sending)
        peer.send("""{"type":"ack","id":${peer.next()["id"]}}""")
        assertEquals(emptyList<Outgoing>(), chat.state.first { it.outgoing.isEmpty() }.outgoing)
    }

    @Test
    fun `a timeline cleared after a load failed no longer shows that failure`() = timed {
        val (peer, chat) = open(user(8, "old8"))
        withContext(thread) { chat.load() }
        peer.send("""{"type":"error","id":${peer.next()["id"]},"message":"boom"}""")
        chat.state.first { it.problem != null }
        peer.send("""{"type":"agent.update","agent":${agent(1)}}""")
        peer.next()
        assertEquals(null, chat.state.first { !it.loaded }.problem)
    }

    @Test
    fun `an echo that comes in a page after a newer item streamed still settles its send`() = timed {
        val (peer, chat) = open("")
        withContext(thread) { chat.send("deploy") }
        peer.next()
        peer.socket.close(1001, "")
        chat.state.first { it.outgoing.singleOrNull()?.failure != null }
        val again = daemon.acceptHello()
        val asked = again.next()
        val reply = """{"kind":"assistant","id":"i2","seq":2,"ts":2,"text":"on it"}"""
        again.send("""{"type":"agent.stream","agentId":"a1","epoch":1,"item":$reply}""")
        chat.state.first { it.transcript.turns.isNotEmpty() }
        again.send(page(asked["id"], user(1, "deploy") + "," + reply))
        assertEquals(emptyList<Outgoing>(), chat.state.first { state -> state.transcript.turns.any { it.prompt?.text == "deploy" } }.outgoing)
    }
}
