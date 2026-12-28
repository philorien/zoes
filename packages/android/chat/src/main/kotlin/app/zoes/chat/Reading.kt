package app.zoes.chat

object Phase {
    /** The phase's steps: its thinking and tool calls, without the todos updated among them. A page written counts, though the chat shows it apart. */
    fun steps(blocks: List<Block>): List<IndexedValue<Block>> = blocks.withIndex().filter { isWork(it.value) || edits(it.value) }
}

fun blockAt(b: Block): Long? = when (b) {
    is Block.Text -> b.message.at
    is Block.Thinking -> b.message.at
    is Block.Plan -> b.message.at
    is Block.Notice -> b.message.at
    is Block.Tool -> b.call.at
    is Block.Todos, is Block.Compacted -> null
}

private fun edits(block: Block): Boolean {
    val call = block.call ?: return false
    return call.status == CallStatus.Ok && (call.kind is ToolKind.Edit || call.kind is ToolKind.Write)
}
