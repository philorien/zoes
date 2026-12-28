package app.zoes.android.home

import app.zoes.client.CloseOutcome
import app.zoes.stores.Link

/** A machine's link in a word or two, for its header and its Settings row. */
fun linkStatus(link: Link): String = when (link) {
    Link.Connecting -> "Connecting"
    Link.Online -> "Connected"
    Link.Offline -> "No connection"
    is Link.Ended -> when (link.outcome) {
        CloseOutcome.UpdateApp -> "Update this app"
        CloseOutcome.UpdateMachine -> "Update Zoes on the machine"
        else -> "Not paired"
    }
}
