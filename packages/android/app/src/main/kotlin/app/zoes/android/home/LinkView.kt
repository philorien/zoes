package app.zoes.android.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.zoes.android.R
import app.zoes.client.CloseOutcome
import app.zoes.stores.Link

/** What stands in for a machine's sessions while there are none to show: it can't be reached, or it ended the link. */
@Composable
fun LinkView(link: Link, machine: String, onRetry: () -> Unit, onPairAgain: () -> Unit, modifier: Modifier = Modifier) {
    when (link) {
        Link.Online -> Unit
        Link.Connecting -> StateView(R.drawable.mascot, "Connecting…", "Reaching $machine.", modifier)
        Link.Offline -> StateView(
            R.drawable.mascot_stuck, "No connection", "Make sure $machine is awake and connected to Tailscale.", modifier,
            action = "Retry connection", actionIcon = R.drawable.ic_reload, onAction = onRetry,
        )
        is Link.Ended -> when (link.outcome) {
            CloseOutcome.UpdateMachine -> StateView(
                R.drawable.mascot_stuck, "Update Zoes on $machine", "The machine's Zoes is older than this app. Update it on the machine, then pair again.", modifier,
                action = "Pair again", onAction = onPairAgain,
            )
            CloseOutcome.UpdateApp -> StateView(R.drawable.mascot_stuck, "Update this app", "$machine runs a newer Zoes than this app speaks.", modifier)
            else -> StateView(
                R.drawable.mascot_stuck, "This device was removed", "It was removed in Zoes on $machine. Pair again with a new code to come back.", modifier,
                action = "Pair again", onAction = onPairAgain,
            )
        }
    }
}
