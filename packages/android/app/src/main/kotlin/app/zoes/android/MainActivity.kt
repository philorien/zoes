package app.zoes.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.zoes.android.design.ZoesTheme
import app.zoes.android.shell.RootView

class MainActivity : ComponentActivity() {
    /** A pairing link the camera or a tap opened the app with, until the pairing screen has taken it. */
    private var incoming by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) incoming = intent.pairingLink()
        val model = (application as ZoesApplication).model
        setContent {
            ZoesTheme { RootView(model, incoming, onIncomingShown = { incoming = null }) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        incoming = intent.pairingLink()
    }

    override fun onStart() {
        super.onStart()
        (application as ZoesApplication).model.foregrounded()
    }

    private fun Intent.pairingLink(): String? = dataString?.takeIf { action == Intent.ACTION_VIEW }
}
