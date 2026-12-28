package app.zoes.android.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.zoes.markdown.MdBlock

@Composable
internal fun AlertBlock(alert: MdBlock.Alert, ink: Ink) {
    val accent = Color(0xFF000000.toInt() or alert.kind.rgb)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(ink.colors.codeBackground)
            .drawBehind { drawRect(accent, size = Size(4.dp.toPx(), size.height)) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(BlockGap / 2),
    ) {
        InlineText(alert.title, ink, weight = FontWeight.SemiBold, color = accent)
        if (alert.body.isNotEmpty()) Blocks(alert.body, ink, gap = BlockGap / 2)
    }
}
