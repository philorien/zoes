package app.zoes.android.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.zoes.android.R

/** A provider's mark and the colour it is drawn in; null for the text colour. */
data class AgentMark(val icon: Int, val tint: Color?)

fun agentMark(provider: String): AgentMark = when (provider) {
    "claude" -> AgentMark(R.drawable.ic_claude, Color(0xFFD97757))
    "codex" -> AgentMark(R.drawable.ic_openai, null)
    "cursor" -> AgentMark(R.drawable.ic_cursor, null)
    "grok" -> AgentMark(R.drawable.ic_grok, null)
    "opencode" -> AgentMark(R.drawable.ic_opencode, null)
    "pi" -> AgentMark(R.drawable.ic_pi, null)
    "omp" -> AgentMark(R.drawable.ic_omp, Color(0xFF9362F4))
    "fx" -> AgentMark(R.drawable.ic_fx, null)
    "hermes" -> AgentMark(R.drawable.ic_hermes, null)
    "antigravity" -> AgentMark(R.drawable.ic_antigravity, Color(0xFF3186FF))
    "copilot" -> AgentMark(R.drawable.ic_copilot, null)
    "kimi" -> AgentMark(R.drawable.ic_kimi, null)
    "cline" -> AgentMark(R.drawable.ic_cline, null)
    "vibe" -> AgentMark(R.drawable.ic_vibe, null)
    else -> AgentMark(R.drawable.ic_sparkle, null)
}

/** The square a session row leads with: its agent's mark on a wash of its colour. */
@Composable
fun AgentTile(provider: String, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    val mark = agentMark(provider)
    val ink = mark.tint ?: Zoes.colors.text
    Box(
        modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(if (mark.tint != null) ink.copy(alpha = 0.14f) else Zoes.colors.fill),
        contentAlignment = Alignment.Center,
    ) {
        ZIcon(mark.icon, tint = ink, size = size * 0.55f)
    }
}
