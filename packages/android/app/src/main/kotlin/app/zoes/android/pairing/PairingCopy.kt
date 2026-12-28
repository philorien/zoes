package app.zoes.android.pairing

import app.zoes.client.PairingFailure

/** What the phone says when pairing fails, and what to do next. */
data class PairingCopy(val title: String, val message: String)

fun PairingFailure.copy(machine: String): PairingCopy = when (this) {
    PairingFailure.Expired -> PairingCopy("This code expired", "Codes last 5 minutes. Make a new one on your machine and try again.")
    PairingFailure.Used -> PairingCopy("This code was already used", "Make a new one on your machine and try again.")
    PairingFailure.Invalid -> PairingCopy("This code doesn't match", "Make a new one on your machine and try again.")
    PairingFailure.Locked -> PairingCopy("Too many wrong codes", "$machine stopped pairing for a minute. Make a new code then.")
    PairingFailure.RateLimited -> PairingCopy("Too many tries", "Wait a minute, then try again.")
    PairingFailure.Unreachable -> PairingCopy("Can't reach $machine", "Check that your machine is awake and Tailscale is connected on both devices.")
    PairingFailure.UpdateMachine -> PairingCopy("Update Zoes on $machine", "It's older than this app. Update it on the machine, then pair again.")
    PairingFailure.UpdateApp -> PairingCopy("Update this app", "$machine runs a newer Zoes than this app speaks.")
    is PairingFailure.Failed -> PairingCopy("Pairing failed", message)
}
