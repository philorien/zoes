package app.zoes.android.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.zoes.android.design.AgentTile
import app.zoes.android.design.Zoes
import app.zoes.domain.HomeRow
import app.zoes.domain.SessionLine

@Composable
fun SessionRow(row: HomeRow, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Zoes.colors
    Row(
        modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AgentTile(row.provider)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(row.title, style = Zoes.headline, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!row.line.isEmpty) {
                val line = buildAnnotatedString {
                    row.line.parts.forEachIndexed { i, part ->
                        if (i > 0) append(" · ")
                        val tone = (part as? SessionLine.Part.State)?.tone
                        val ink = when (tone) {
                            SessionLine.Tone.AMBER -> colors.amber
                            SessionLine.Tone.RED -> colors.red
                            SessionLine.Tone.GREEN -> colors.green
                            null -> colors.text2
                        }
                        withStyle(SpanStyle(color = ink)) { append(part.text) }
                    }
                }
                Text(line, style = Zoes.meta, color = colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(10.dp))
        if (row.working) {
            CircularProgressIndicator(Modifier.size(16.dp), color = colors.accent, strokeWidth = 2.dp, trackColor = colors.accentBackground)
        } else {
            Text(row.time, style = Zoes.caption, color = colors.text3)
        }
    }
}
