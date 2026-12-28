package app.zoes.android.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.zoes.android.R
import app.zoes.android.design.GroupCard
import app.zoes.android.design.Hairline
import app.zoes.android.design.TopBar
import app.zoes.android.design.ZIcon
import app.zoes.android.design.Zoes
import app.zoes.android.home.linkStatus
import app.zoes.stores.AppModel
import app.zoes.stores.HostModel
import app.zoes.stores.Link

@Composable
fun SettingsScreen(app: AppModel, onBack: () -> Unit, onPair: () -> Unit, onForgot: (String) -> Unit) {
    val colors = Zoes.colors
    val hosts by app.hosts.collectAsState()
    var forgetting by remember { mutableStateOf<HostModel?>(null) }
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }

    Column(Modifier.fillMaxSize().background(colors.bg).systemBarsPadding()) {
        TopBar("Settings", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            GroupLabel("Paired Machines")
            GroupCard {
                hosts.forEachIndexed { i, host ->
                    if (i > 0) Hairline()
                    MachineRow(host, onForget = { forgetting = host })
                }
                if (hosts.isNotEmpty()) Hairline()
                Row(Modifier.fillMaxWidth().clickable(onClick = onPair).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    ZIcon(R.drawable.ic_plus, tint = colors.accent, size = 18.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Pair another machine", style = Zoes.body, color = colors.accent)
                }
            }
            GroupLabel("About")
            GroupCard {
                Row(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Version", style = Zoes.body, color = colors.text, modifier = Modifier.weight(1f))
                    Text(version, style = Zoes.body, color = colors.text2)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    forgetting?.let { host ->
        AlertDialog(
            onDismissRequest = { forgetting = null },
            containerColor = colors.surface,
            title = { Text("Forget ${host.credentials.machineName}?", color = colors.text) },
            text = { Text("This device stops connecting to it. Pair again to bring it back.", color = colors.text2) },
            confirmButton = {
                TextButton(onClick = {
                    forgetting = null
                    app.forget(host.id)
                    onForgot(host.id)
                }) { Text("Forget this machine", color = colors.red) }
            },
            dismissButton = { TextButton(onClick = { forgetting = null }) { Text("Cancel", color = colors.text) } },
        )
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(text, style = Zoes.meta, color = Zoes.colors.text2, modifier = Modifier.padding(start = 16.dp, top = 22.dp, bottom = 8.dp))
}

@Composable
private fun MachineRow(host: HostModel, onForget: () -> Unit) {
    val colors = Zoes.colors
    val state by host.state.collectAsState()
    val status = listOfNotNull(linkStatus(state.link), state.hello?.version?.takeIf { state.online }).joinToString(" · ")
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        ZIcon(R.drawable.ic_laptop, tint = colors.text2, size = 22.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(host.credentials.machineName, style = Zoes.headline, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$status · ${host.credentials.host}", style = Zoes.meta, color = if (state.link is Link.Online) colors.green else colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("Forget", style = Zoes.callout, color = colors.red, modifier = Modifier.clickable(onClick = onForget).padding(horizontal = 12.dp, vertical = 10.dp))
    }
}
