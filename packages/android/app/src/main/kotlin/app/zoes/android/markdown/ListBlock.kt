package app.zoes.android.markdown

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.zoes.markdown.MdBlock
import kotlin.math.roundToInt

private val BoxSize = 14.dp

@Composable
internal fun ListBlock(list: MdBlock.ItemList, ink: Ink) {
    val digits = (list.start + list.items.lastIndex).toString().length
    val ems = if (list.ordered) maxOf(1.6f, digits * 0.65f + 0.9f) else 1.6f
    val indent = with(LocalDensity.current) { BodySize.toDp() } * ems
    Column(verticalArrangement = Arrangement.spacedBy(if (list.tight) TightGap else BlockGap)) {
        list.items.forEachIndexed { index, item ->
            Row {
                val checked = item.checked
                val marker = Modifier.width(indent)
                DisableSelection {
                    when {
                        checked != null -> TaskBox(
                            checked,
                            ink.colors,
                            Modifier
                                .alignBy { (it.measuredHeight * 0.85f).roundToInt() }
                                .padding(end = (indent - BoxSize).coerceAtLeast(6.dp))
                                .size(BoxSize),
                        )
                        list.ordered -> Text(
                            "${list.start + index}.",
                            marker.padding(end = 6.dp).alignByBaseline(),
                            color = ink.colors.text,
                            style = TextStyle(fontSize = BodySize, lineHeight = BodyLine, fontFeatureSettings = "tnum"),
                            textAlign = TextAlign.End,
                        )
                        else -> Text(
                            "•",
                            marker.padding(start = 8.dp).alignByBaseline(),
                            color = ink.colors.text,
                            fontSize = BodySize,
                            lineHeight = BodyLine,
                        )
                    }
                }
                Blocks(
                    item.blocks,
                    if (checked == true) ink.copy(done = true) else ink,
                    Modifier.weight(1f).alignByBaseline(),
                    gap = TightGap,
                )
            }
        }
    }
}

@Composable
private fun TaskBox(checked: Boolean, colors: MarkdownColors, modifier: Modifier) {
    Canvas(modifier.semantics { contentDescription = if (checked) "Done" else "To do" }) {
        val radius = CornerRadius(size.width * 0.25f)
        val stroke = 1.5.dp.toPx()
        if (checked) {
            drawRoundRect(colors.link, cornerRadius = radius)
            val check = Path().apply {
                moveTo(size.width * 0.24f, size.height * 0.52f)
                lineTo(size.width * 0.43f, size.height * 0.70f)
                lineTo(size.width * 0.76f, size.height * 0.32f)
            }
            drawPath(check, Color.White, style = Stroke(stroke))
        } else {
            drawRoundRect(
                colors.secondary,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = radius,
                style = Stroke(stroke),
            )
        }
    }
}
