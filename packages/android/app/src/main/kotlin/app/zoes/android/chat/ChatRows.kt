package app.zoes.android.chat

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.zoes.android.R
import app.zoes.android.design.AgentTile
import app.zoes.android.design.ZIcon
import app.zoes.android.design.Zoes
import app.zoes.android.markdown.Markdown
import app.zoes.android.markdown.MarkdownColors
import app.zoes.chat.Block
import app.zoes.chat.CallStatus
import app.zoes.chat.End
import app.zoes.chat.Phase
import app.zoes.chat.Row as ChatRowModel
import app.zoes.chat.Todo
import app.zoes.chat.ToolKind
import app.zoes.chat.Transcript
import app.zoes.chat.call
import app.zoes.chat.onRunningStep
import app.zoes.chat.reply
import app.zoes.chat.replyText
import app.zoes.chat.reported
import app.zoes.chat.stepLabel
import app.zoes.chat.worked
import app.zoes.domain.AgentName
import app.zoes.domain.TimeText
import app.zoes.markdown.parseMarkdown
import app.zoes.stores.ChatState
import app.zoes.stores.Outgoing
import kotlinx.coroutines.launch

/** A phase longer than this folds to its count until it is opened. */
private const val STEPS_SHOWN = 4

@Composable
fun ChatRow(row: ChatRowModel, chat: ChatState, provider: String, onStep: (Block) -> Unit, onRetry: (Int) -> Unit, onDiscard: (Int) -> Unit) {
    val t = chat.transcript
    val colors = Zoes.colors
    when (row) {
        is ChatRowModel.Prompt -> Bubble(t.turns[row.turn].prompt?.text.orEmpty())
        is ChatRowModel.Fold -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            AgentTile(provider, size = 24.dp)
            Spacer(Modifier.width(8.dp))
            Text(AgentName.label(provider), style = Zoes.callout.copy(fontWeight = FontWeight.SemiBold), color = colors.text)
        }
        is ChatRowModel.Phase -> Steps(Phase.steps(t.turns[row.turn].blocks.slice(row.blocks)).map { it.value }, row.id(t), onStep)
        is ChatRowModel.Notice -> Quiet(reported(t, row.turn).size.let { if (it == 1) "A background task finished" else "$it background tasks finished" })
        is ChatRowModel.Note -> (t.turns[row.turn].blocks[row.block] as? Block.Notice)?.let { Quiet(it.message.text, error = it.error) }
        is ChatRowModel.Tasks -> (t.turns[row.turn].blocks[row.block] as? Block.Todos)?.let { Todos(it.todos) }
        is ChatRowModel.Text -> when (val block = t.turns[row.turn].blocks[row.block]) {
            is Block.Plan -> Card { Reply(block.message.text) }
            is Block.Text -> Reply(block.message.text)
            else -> Unit
        }
        is ChatRowModel.Question -> ((t.turns[row.turn].blocks[row.block].call?.kind) as? ToolKind.Questions)?.let { asked ->
            Card {
                asked.questions.forEach { q ->
                    Text(q.question, style = Zoes.callout.copy(fontWeight = FontWeight.SemiBold), color = colors.text)
                    q.options.forEach { Text("•  ${it.label}", style = Zoes.callout, color = colors.text2) }
                }
            }
        }
        is ChatRowModel.Page -> t.turns[row.turn].blocks[row.block].call?.let { call ->
            Card {
                Text(stepLabel(Block.Tool(call)), style = Zoes.callout.copy(fontWeight = FontWeight.SemiBold), color = colors.text)
                Text("Open it on the machine to see the page.", style = Zoes.meta, color = colors.text2)
            }
        }
        is ChatRowModel.Compacted -> Quiet("Conversation compacted")
        is ChatRowModel.End -> Ended(t, row.turn)
        is ChatRowModel.Live -> if (!onRunningStep(t)) Busy("Working")
        ChatRowModel.Working -> Busy("Sending")
        is ChatRowModel.Pending -> chat.outgoing.getOrNull(row.index)?.let { Unsent(it, onRetry, onDiscard) }
    }
}

@Composable
private fun Bubble(text: String, modifier: Modifier = Modifier) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Text(
            text,
            style = Zoes.body,
            color = Zoes.colors.text,
            modifier = modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(20.dp)).background(Zoes.colors.fill).padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun Unsent(sent: Outgoing, onRetry: (Int) -> Unit, onDiscard: (Int) -> Unit) {
    val colors = Zoes.colors
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Bubble(sent.text)
        sent.failure?.let { why ->
            Spacer(Modifier.height(4.dp))
            Text("Not sent: $why", style = Zoes.meta, color = colors.red)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Send again", style = Zoes.meta.copy(fontWeight = FontWeight.SemiBold), color = colors.text, modifier = Modifier.clickable { onRetry(sent.key) }.padding(vertical = 6.dp))
                Text("Discard", style = Zoes.meta, color = colors.text2, modifier = Modifier.clickable { onDiscard(sent.key) }.padding(vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun Reply(text: String) {
    val colors = Zoes.colors
    val uris = LocalUriHandler.current
    val blocks = remember(text) { parseMarkdown(text) }
    val ink = remember(colors) {
        MarkdownColors(colors.text, colors.text2, colors.accent, colors.line, colors.codeBackground, colors.codeChip, colors.codeChipText, colors.line2)
    }
    Markdown(blocks, ink, Modifier.fillMaxWidth(), onLink = { link ->
        // A link no app on the phone opens throws; the tap then does nothing.
        try {
            uris.openUri(link)
        } catch (_: IllegalArgumentException) {
        }
    })
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Zoes.colors.surface).border(1.dp, Zoes.colors.line, shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) { content() }
}

@Composable
private fun Quiet(text: String, error: Boolean = false) {
    Text(text, style = Zoes.meta, color = if (error) Zoes.colors.red else Zoes.colors.text2)
}

@Composable
private fun Steps(steps: List<Block>, id: String, onStep: (Block) -> Unit) {
    val colors = Zoes.colors
    var open by rememberSaveable(id) { mutableStateOf(false) }
    val running = steps.any { it.call?.status == CallStatus.Running }
    val folds = steps.size > STEPS_SHOWN && !running
    Column(Modifier.fillMaxWidth().padding(start = 11.dp)) {
        if (folds) {
            Row(Modifier.clickable { open = !open }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${steps.size} steps", style = Zoes.meta, color = colors.text2)
                Spacer(Modifier.width(4.dp))
                ZIcon(if (open) R.drawable.ic_chevron_down else R.drawable.ic_chevron_right, tint = colors.text3, size = 14.dp)
            }
        }
        if (!folds || open) steps.forEach { Step(it, onStep) }
    }
}

@Composable
private fun Step(block: Block, onStep: (Block) -> Unit) {
    val colors = Zoes.colors
    val status = block.call?.status
    Row(Modifier.fillMaxWidth().clickable { onStep(block) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        when (status) {
            CallStatus.Running -> CircularProgressIndicator(Modifier.size(14.dp), color = colors.text3, strokeWidth = 1.5.dp)
            CallStatus.Failed -> ZIcon(R.drawable.ic_circle_x, tint = colors.red, size = 14.dp)
            else -> ZIcon(stepIcon(block), tint = colors.text3, size = 14.dp)
        }
        Spacer(Modifier.width(8.dp))
        Text(stepLabel(block), style = Zoes.meta, color = if (status == CallStatus.Failed) colors.red else colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun stepIcon(block: Block): Int = when (block.call?.kind) {
    is ToolKind.Shell -> R.drawable.ic_terminal
    is ToolKind.Edit, is ToolKind.Write -> R.drawable.ic_pencil
    is ToolKind.Search, is ToolKind.Read, is ToolKind.Fetch -> R.drawable.ic_search
    is ToolKind.Agent -> R.drawable.ic_agent
    else -> R.drawable.ic_sparkle
}

@Composable
private fun Todos(todos: List<Todo>) {
    val colors = Zoes.colors
    Card {
        todos.forEach { todo ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (todo.status) {
                    Todo.Status.Done -> ZIcon(R.drawable.ic_circle_check, tint = colors.green, size = 16.dp)
                    Todo.Status.Active -> CircularProgressIndicator(Modifier.size(16.dp), color = colors.text2, strokeWidth = 1.5.dp)
                    Todo.Status.Pending -> Box(Modifier.size(16.dp).padding(1.dp).border(1.5.dp, colors.text3, RoundedCornerShape(8.dp)))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    todo.text,
                    style = Zoes.callout.copy(textDecoration = if (todo.status == Todo.Status.Done) TextDecoration.LineThrough else null),
                    color = if (todo.status == Todo.Status.Done) colors.text3 else colors.text,
                )
            }
        }
    }
}

@Composable
private fun Busy(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        CircularProgressIndicator(Modifier.size(14.dp), color = Zoes.colors.text2, strokeWidth = 1.5.dp)
        Spacer(Modifier.width(8.dp))
        Text(text, style = Zoes.meta, color = Zoes.colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** How a turn ended: its error, or under a whole reply how long it took and a way to copy what it said. */
@Composable
private fun Ended(t: Transcript, turn: Int) {
    val colors = Zoes.colors
    (t.turns[turn].end as? End.Failed)?.let {
        Text(it.error.ifEmpty { "Stopped" }, style = Zoes.callout, color = colors.red)
        return
    }
    val turns = reply(t, turn) ?: return
    val said = replyText(t, turns)
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copied by remember(said) { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        worked(t, turns)?.let { Text("Worked for ${TimeText.took(it / 1000.0)}", style = Zoes.meta, color = colors.text3) }
        if (said.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable {
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Reply", said)))
                        copied = true
                    }
                },
                contentAlignment = Alignment.Center,
            ) {
                ZIcon(if (copied) R.drawable.ic_check else R.drawable.ic_copy, tint = colors.text3, size = 16.dp, label = if (copied) "Copied" else "Copy reply")
            }
        }
    }
}
