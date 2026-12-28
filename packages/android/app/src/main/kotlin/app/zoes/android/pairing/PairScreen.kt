package app.zoes.android.pairing

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.zoes.android.R
import app.zoes.android.design.CircleButton
import app.zoes.android.design.GroupCard
import app.zoes.android.design.Hairline
import app.zoes.android.design.PrimaryButton
import app.zoes.android.design.TextInput
import app.zoes.android.design.ZIcon
import app.zoes.android.design.Zoes
import app.zoes.client.PairingFailure
import app.zoes.client.PairingLink
import app.zoes.client.PairingResult
import app.zoes.stores.AppModel
import kotlinx.coroutines.launch

/**
 * Pairs with a machine: paste its link, see what this phone will be able to do there, confirm. `link` skips the paste:
 * the camera or a tap on the link already brought it.
 */
@Composable
fun PairScreen(app: AppModel, link: String?, onDone: () -> Unit, onBack: (() -> Unit)?) {
    val pasted = rememberTextFieldState(link.orEmpty())
    var confirming by remember { mutableStateOf(link?.let(PairingLink::find)) }
    var problem by remember { mutableStateOf(if (link != null && confirming == null) NO_CODE else null) }
    var failure by remember { mutableStateOf<PairingFailure?>(null) }
    var pairing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().background(Zoes.colors.bg).systemBarsPadding().imePadding()) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(44.dp)) {
            if (onBack != null) CircleButton(R.drawable.ic_x, "Close", onBack)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val target = confirming
            val failed = failure
            Image(painterResource(if (failed != null) R.drawable.mascot_stuck else R.drawable.mascot), contentDescription = null, modifier = Modifier.size(132.dp))
            Spacer(Modifier.height(16.dp))
            when {
                failed != null -> {
                    val copy = failed.copy(target?.name ?: "your machine")
                    Heading(copy.title, copy.message)
                }
                target != null -> {
                    Heading("Pair with ${target.name}?", target.host)
                    Spacer(Modifier.height(24.dp))
                    Grants()
                }
                else -> {
                    Heading("Pair a machine", "On your machine, open Zoes → Settings → Phone → Pair a phone. Scan its QR code with your camera, or paste the pairing link here.")
                    Spacer(Modifier.height(24.dp))
                    LaunchedEffect(pasted.text) { problem = null }
                    LinkField(pasted, problem)
                }
            }
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val target = confirming
            when {
                failure != null -> PrimaryButton("Try again", onClick = {
                    failure = null
                    confirming = null
                })
                target != null -> {
                    PrimaryButton("Pair", busy = pairing, onClick = {
                        pairing = true
                        scope.launch {
                            when (val result = app.pair(target)) {
                                is PairingResult.Paired -> onDone()
                                is PairingResult.Refused -> failure = result.why
                            }
                            pairing = false
                        }
                    })
                    PrimaryButton("Go Back", quiet = true, enabled = !pairing, onClick = { confirming = null })
                }
                else -> PrimaryButton("Continue", enabled = pasted.text.isNotBlank(), onClick = {
                    confirming = PairingLink.find(pasted.text.toString())
                    if (confirming == null) problem = NO_CODE
                })
            }
        }
    }
}

private const val NO_CODE = "There's no pairing code in what you pasted."

@Composable
private fun Heading(title: String, message: String) {
    Text(title, style = Zoes.title, color = Zoes.colors.text, textAlign = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    Text(message, style = Zoes.callout, color = Zoes.colors.text2, textAlign = TextAlign.Center)
}

@Composable
private fun LinkField(state: TextFieldState, problem: String?) {
    val colors = Zoes.colors
    val shape = RoundedCornerShape(16.dp)
    TextInput(
        state,
        hint = "zoes://pair?…",
        label = "Pairing link",
        modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp).clip(shape).background(colors.surface)
            .border(1.dp, if (problem != null) colors.red else colors.line2, shape).padding(14.dp),
        style = Zoes.callout.copy(fontFamily = FontFamily.Monospace),
        keyboard = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
    )
    if (problem != null) {
        Spacer(Modifier.height(8.dp))
        Text(problem, style = Zoes.meta, color = colors.red, modifier = Modifier.fillMaxWidth())
    }
}

/** What a paired phone may be let do; the machine's owner picks which, there. */
@Composable
private fun Grants() {
    val grants = listOf(
        R.drawable.ic_layers to "See sessions and changes",
        R.drawable.ic_arrow_up to "Send prompts and type",
        R.drawable.ic_shield_check to "Answer permissions",
        R.drawable.ic_plus to "Start sessions and worktrees",
    )
    GroupCard {
        grants.forEachIndexed { i, (icon, text) ->
            if (i > 0) Hairline()
            Row(Modifier.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                ZIcon(icon, tint = Zoes.colors.text2, size = 18.dp)
                Spacer(Modifier.width(12.dp))
                Text(text, style = Zoes.callout, color = Zoes.colors.text)
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text("The machine decides these in Zoes → Settings → Phone.", style = Zoes.meta, color = Zoes.colors.text3, textAlign = TextAlign.Center)
}
