package app.zoes.android.markdown

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import app.zoes.markdown.MdInline

/** A run of inlines as one `Text`, so it wraps and selects as one. */
@Composable
internal fun InlineText(
    inlines: List<MdInline>,
    ink: Ink,
    modifier: Modifier = Modifier,
    size: TextUnit = BodySize,
    lineHeight: TextUnit = BodyLine,
    weight: FontWeight? = null,
    color: Color = ink.colors.text,
    align: TextAlign = TextAlign.Start,
) {
    val text = remember(inlines, ink) { buildAnnotatedString { add(inlines, ink, linked = false) } }
    Text(
        text,
        modifier,
        color = if (ink.done) ink.colors.secondary else color,
        fontSize = size,
        lineHeight = lineHeight,
        fontWeight = weight,
        textAlign = align,
        textDecoration = if (ink.done) TextDecoration.LineThrough else null,
    )
}

private fun AnnotatedString.Builder.add(inlines: List<MdInline>, ink: Ink, linked: Boolean) {
    for (inline in inlines) {
        when (inline) {
            is MdInline.Text -> append(inline.text)
            MdInline.SoftBreak -> append(' ')
            MdInline.HardBreak -> append('\n')
            is MdInline.Code -> withStyle(
                SpanStyle(
                    color = ink.colors.codeChipText,
                    background = ink.colors.codeChip,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 0.85.em,
                ),
            ) { append(inline.code) }
            is MdInline.Emphasis -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { add(inline.content, ink, linked) }
            is MdInline.Strong -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { add(inline.content, ink, linked) }
            is MdInline.Strikethrough -> withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                add(inline.content, ink, linked)
            }
            is MdInline.Link -> withLink(link(inline.destination, ink)) { add(inline.content, ink, linked = true) }
            is MdInline.Image -> {
                val alt = inline.alt.ifEmpty { "image" }
                // A link nested in a link would take the tap from the outer one.
                if (linked) append(alt) else withLink(link(inline.source, ink)) { append(alt) }
            }
        }
    }
}

private fun link(destination: String, ink: Ink) = LinkAnnotation.Clickable(
    tag = destination,
    styles = TextLinkStyles(SpanStyle(color = ink.colors.link, textDecoration = TextDecoration.Underline)),
) { ink.open(destination) }
