package app.zoes.chat

/** One line for a step of the agent's work: "Ran ls", or "Running ls" while it is. */
fun stepLabel(block: Block): String = when (block) {
    is Block.Thinking -> "Thought"
    is Block.Tool -> callLabel(block.call)
    is Block.Text, is Block.Plan, is Block.Notice, is Block.Todos, is Block.Compacted -> ""
}

/** A step that failed says it was tried: a command denied never ran, and one that ran may have exited badly. */
fun callLabel(call: Call): String {
    fun say(doing: String, did: String, failed: String, what: String): String {
        val verb = when (call.status) {
            CallStatus.Running -> doing
            CallStatus.Ok -> did
            CallStatus.Failed -> failed
        }
        return "$verb ${firstLine(what)}".trimEnd()
    }
    return when (val kind = call.kind) {
        is ToolKind.Shell -> say("Running", "Ran", "Tried", kind.command)
        is ToolKind.Read -> say("Reading", "Read", "Couldn't read", fileName(kind.path))
        is ToolKind.Edit -> say("Editing", "Edited", "Couldn't edit", fileName(kind.path))
        is ToolKind.Write -> say("Writing", "Wrote", "Couldn't write", fileName(kind.path))
        is ToolKind.Search -> say("Searching", "Searched", "Couldn't search", kind.query)
        is ToolKind.Fetch -> say("Fetching", "Fetched", "Couldn't fetch", kind.url)
        is ToolKind.Questions -> if (call.status == CallStatus.Running) "Asking you" else "Asked you"
        is ToolKind.Agent -> say("Agent at work:", "Agent:", "Agent stopped:", kind.sub.description)
        is ToolKind.Page -> say("Making", "Showed", "Couldn't show", kind.title.ifEmpty { "a page" })
        is ToolKind.Other -> kind.description.ifEmpty { call.name }
    }
}

/** Whether the agent's newest move is a step still running: its phase shows it at work, so the live line stays out. */
fun onRunningStep(t: Transcript): Boolean {
    val last = t.turns.lastOrNull()?.blocks?.lastOrNull() ?: return false
    return isWork(last) && last.call?.status == CallStatus.Running
}

/** A reply's own words, for the clipboard: its text and plans, without the work between them. */
fun replyText(t: Transcript, turns: IntRange): String = turns
    .flatMap { t.turns[it].blocks }
    .mapNotNull {
        when (it) {
            is Block.Text -> it.message.text
            is Block.Plan -> it.message.text
            else -> null
        }
    }
    .joinToString("\n\n")

private fun firstLine(text: String) = text.trim().lineSequence().firstOrNull().orEmpty()

private fun fileName(path: String) = path.split('/', '\\').lastOrNull { it.isNotEmpty() } ?: path
