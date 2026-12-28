package app.zoes.android.markdown

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import app.zoes.markdown.MdBlock

@Composable
internal fun QuoteBlock(quote: MdBlock.Quote, ink: Ink) {
    val bar = ink.colors.quoteBar
    Blocks(
        quote.blocks,
        ink,
        Modifier
            .fillMaxWidth()
            .drawBehind {
                val radius = CornerRadius(6.dp.toPx())
                val wash = Path().apply { addRoundRect(RoundRect(size.toRect(), topRight = radius, bottomRight = radius)) }
                drawPath(wash, bar.copy(alpha = 0.05f))
                drawRect(bar, size = Size(2.dp.toPx(), size.height))
            }
            .padding(start = 12.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        gap = BlockGap / 2,
    )
}
