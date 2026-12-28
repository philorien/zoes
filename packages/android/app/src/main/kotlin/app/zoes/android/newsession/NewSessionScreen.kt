package app.zoes.android.newsession

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.zoes.android.R
import app.zoes.android.design.GroupCard
import app.zoes.android.design.Hairline
import app.zoes.android.design.PrimaryButton
import app.zoes.android.design.TextInput
import app.zoes.android.design.TopBar
import app.zoes.android.design.ZIcon
import app.zoes.android.design.Zoes
import app.zoes.android.home.StateView
import app.zoes.client.DaemonError
import app.zoes.domain.AgentName
import app.zoes.domain.NewSession
import app.zoes.stores.HostModel
import app.zoes.wire.AgentProviders
import app.zoes.wire.LaunchSpec
import app.zoes.wire.Scope
import app.zoes.wire.Worktree
import kotlinx.coroutines.launch

@Composable
fun NewSessionScreen(host: HostModel, onBack: () -> Unit, onStarted: (agentId: String) -> Unit) {
    val colors = Zoes.colors
    val state by host.state.collectAsState()
    val scope = rememberCoroutineScope()
    var offered by remember { mutableStateOf<AgentProviders?>(null) }
    var asked by remember { mutableIntStateOf(0) }
    var problem by remember { mutableStateOf<String?>(null) }
    var starting by remember { mutableStateOf(false) }
    var projectPath by rememberSaveable { mutableStateOf<String?>(null) }
    var checkoutPath by rememberSaveable { mutableStateOf<String?>(null) }
    var providerId by rememberSaveable { mutableStateOf<String?>(null) }
    val prompt = rememberTextFieldState()

    LaunchedEffect(state.online, asked) {
        if (!state.online || offered != null) return@LaunchedEffect
        try {
            offered = host.providers()
            problem = null
        } catch (e: DaemonError) {
            problem = e.message ?: "The machine didn't say which agents it has"
        }
    }

    val project = state.projects.firstOrNull { it.path == projectPath } ?: state.projects.firstOrNull()
    val agents = offered?.providers.orEmpty().filter { it.available }
    val provider = agents.firstOrNull { it.id == providerId } ?: agents.firstOrNull()
    val checkout = project?.let { p -> p.worktrees.firstOrNull { it.path == checkoutPath }?.path ?: NewSession.home(p) }

    Column(Modifier.fillMaxSize().background(colors.bg).systemBarsPadding().imePadding()) {
        TopBar("New session", onBack, close = true)
        when {
            !state.may(Scope.SPAWN) && state.hello != null ->
                StateView(R.drawable.mascot_stuck, "This phone can't start sessions", "Pair it again from the machine with permission to start them.")
            !state.online -> StateView(R.drawable.mascot_stuck, "No connection", "A session starts on the machine, which this phone can't reach right now.", action = "Retry connection", actionIcon = R.drawable.ic_reload, onAction = host::reconnectNow)
            project == null -> StateView(R.drawable.mascot, "No projects yet", "Add a project in Zoes on the machine, and it shows up here.")
            else -> {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                    Spacer(Modifier.height(8.dp))
                    GroupCard {
                        Pick("Project", project.name, state.projects.map { it.path to it.name }) {
                            projectPath = it
                            checkoutPath = null
                        }
                        Hairline()
                        Pick("Checkout", project.worktrees.firstOrNull { it.path == checkout }?.let(::treeLabel) ?: project.name, project.worktrees.map { it.path to treeLabel(it) }) { checkoutPath = it }
                        Hairline()
                        Pick("Agent", provider?.let { AgentName.label(it.id) } ?: if (offered == null) "Loading" else "None installed", agents.map { it.id to AgentName.label(it.id) }) { providerId = it }
                    }
                    Spacer(Modifier.height(16.dp))
                    TextInput(
                        prompt,
                        hint = "What should it do?",
                        label = "First message",
                        modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp).clip(RoundedCornerShape(18.dp)).background(colors.surface)
                            .border(1.dp, colors.line, RoundedCornerShape(18.dp)).padding(16.dp),
                        keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                    problem?.let {
                        Spacer(Modifier.height(12.dp))
                        Text(it, style = Zoes.callout, color = colors.red)
                        if (offered == null) {
                            Text("Try again", style = Zoes.callout, color = colors.accent, modifier = Modifier.clickable { asked++ }.padding(vertical = 8.dp))
                        }
                    }
                }
                PrimaryButton(
                    "Start session",
                    onClick = {
                        val launch = offered ?: return@PrimaryButton
                        val agent = provider ?: return@PrimaryButton
                        val spec = LaunchSpec(
                            project = project.path,
                            checkout = NewSession.checkout(checkout ?: project.path),
                            provider = agent.id,
                            access = NewSession.access(launch.defaultAccess, launch.phoneMaxAccess),
                            plan = false,
                            prompt = prompt.text.toString().trim().ifEmpty { null },
                            chat = true,
                        )
                        starting = true
                        problem = null
                        scope.launch {
                            try {
                                onStarted(host.create(spec))
                            } catch (e: DaemonError) {
                                problem = e.message ?: "The session didn't start"
                                starting = false
                            }
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    enabled = provider != null,
                    busy = starting,
                )
            }
        }
    }
}

private fun treeLabel(tree: Worktree): String = when {
    tree.branch.isEmpty() || tree.branch == tree.name -> tree.name
    else -> "${tree.name} · ${tree.branch}"
}

@Composable
private fun Pick(label: String, value: String, options: List<Pair<String, String>>, onPick: (String) -> Unit) {
    val colors = Zoes.colors
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().clickable(enabled = options.size > 1) { open = true }.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = Zoes.body, color = colors.text2)
            Spacer(Modifier.width(16.dp))
            Text(value, style = Zoes.body, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            if (options.size > 1) {
                Spacer(Modifier.width(6.dp))
                ZIcon(R.drawable.ic_chevron_down, tint = colors.text3, size = 16.dp)
            }
        }
        DropdownMenu(open, onDismissRequest = { open = false }, containerColor = colors.surface) {
            options.forEach { (id, name) ->
                DropdownMenuItem(text = { Text(name, style = Zoes.body, color = colors.text) }, onClick = {
                    open = false
                    onPick(id)
                })
            }
        }
    }
}
