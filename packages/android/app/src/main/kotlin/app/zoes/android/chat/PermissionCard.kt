package app.zoes.android.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zoes.android.R
import app.zoes.android.design.PrimaryButton
import app.zoes.android.design.ZIcon
import app.zoes.android.design.Zoes
import app.zoes.client.DaemonError
import app.zoes.domain.SessionText
import app.zoes.wire.Decision
import app.zoes.wire.PermissionRequest
import kotlinx.coroutines.launch

/**
 * What the agent waits to be allowed, over the composer: the oldest ask, and how many wait behind it. An answer
 * that didn't reach the machine says so and leaves the ask up.
 */
@Composable
fun PermissionCard(
    ask: PermissionRequest,
    more: Int,
    mayAnswer: Boolean,
    resolve: suspend (requestId: String, decision: String, option: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Zoes.colors
    val scope = rememberCoroutineScope()
    var sending by remember(ask.requestId) { mutableStateOf<String?>(null) }
    var problem by remember(ask.requestId) { mutableStateOf<String?>(null) }
    fun answer(key: String, decision: String, option: String? = null) {
        sending = key
        problem = null
        scope.launch {
            try {
                resolve(ask.requestId, decision, option)
            } catch (e: DaemonError) {
                problem = e.message ?: "The answer didn't reach the machine"
            }
            sending = null
        }
    }
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(shape).background(colors.amberBackground).border(1.dp, colors.line, shape).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ZIcon(R.drawable.ic_shield_check, tint = colors.amber, size = 18.dp)
            Spacer(Modifier.width(8.dp))
            Text(SessionText.want(ask), style = Zoes.headline, color = colors.text, modifier = Modifier.weight(1f))
            if (more > 0) Text("+$more more", style = Zoes.meta, color = colors.text2)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            SessionText.subject(ask),
            style = Zoes.meta.copy(fontFamily = FontFamily.Monospace, lineHeight = 19.sp),
            color = colors.text,
            modifier = Modifier.fillMaxWidth().heightIn(max = 132.dp).clip(RoundedCornerShape(12.dp)).background(colors.surface)
                .verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(12.dp),
        )
        problem?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = Zoes.meta, color = colors.red)
        }
        Spacer(Modifier.height(12.dp))
        if (!mayAnswer) {
            Text("This phone can't answer it. Answer on the machine.", style = Zoes.meta, color = colors.text2)
            return@Column
        }
        ask.options.orEmpty().forEach { option ->
            PrimaryButton(option.label, { answer("option ${option.id}", Decision.ALLOW, option.id) }, quiet = true, busy = sending == "option ${option.id}", enabled = sending == null || sending == "option ${option.id}")
            Spacer(Modifier.height(8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("Deny", { answer(Decision.DENY, Decision.DENY) }, Modifier.weight(1f), quiet = true, busy = sending == Decision.DENY, enabled = sending == null || sending == Decision.DENY)
            PrimaryButton("Allow once", { answer(Decision.ALLOW, Decision.ALLOW) }, Modifier.weight(1f), busy = sending == Decision.ALLOW, enabled = sending == null || sending == Decision.ALLOW)
        }
    }
}
