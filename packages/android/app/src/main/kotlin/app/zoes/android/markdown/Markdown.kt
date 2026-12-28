package app.zoes.android.markdown

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zoes.markdown.MdBlock

@Immutable
data class MarkdownColors(
    val text: Color,
    val secondary: Color,
    val link: Color,
    val line: Color,
    val codeBackground: Color,
    val codeChip: Color,
    val codeChipText: Color,
    val quoteBar: Color,
)

internal val BodySize = 16.sp
internal val BodyLine = 25.sp
internal val BlockGap = 16.dp
internal val TightGap = 6.dp

/** What every block needs from above; [done] is set inside a ticked task. */
@Immutable
internal data class Ink(val colors: MarkdownColors, val open: (String) -> Unit, val done: Boolean = false)

@Composable
fun Markdown(blocks: List<MdBlock>, colors: MarkdownColors, modifier: Modifier = Modifier, onLink: (String) -> Unit = {}) {
    val latest by rememberUpdatedState(onLink)
    val open = remember { { destination: String -> latest(destination) } }
    SelectionContainer(modifier) {
        Blocks(blocks, Ink(colors, open))
    }
}

@Composable
internal fun Blocks(blocks: List<MdBlock>, ink: Ink, modifier: Modifier = Modifier, gap: Dp = BlockGap) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        blocks.forEach { Block(it, ink) }
    }
}

@Composable
private fun Block(block: MdBlock, ink: Ink) {
    when (block) {
        is MdBlock.Paragraph -> InlineText(block.content, ink)
        is MdBlock.Heading -> {
            val (size, line) = when (block.level) {
                1 -> 20.sp to 28.sp
                2 -> 18.sp to 26.sp
                else -> BodySize to BodyLine
            }
            InlineText(
                block.content,
                ink,
                Modifier.semantics { heading() },
                size = size,
                lineHeight = line,
                weight = FontWeight.SemiBold,
            )
        }
        is MdBlock.ItemList -> ListBlock(block, ink)
        is MdBlock.Quote -> QuoteBlock(block, ink)
        is MdBlock.Alert -> AlertBlock(block, ink)
        is MdBlock.Code -> CodeBlock(block, ink.colors)
        is MdBlock.Table -> TableBlock(block, ink)
        MdBlock.Rule -> HorizontalDivider(Modifier.padding(vertical = 4.dp), color = ink.colors.line)
    }
}
