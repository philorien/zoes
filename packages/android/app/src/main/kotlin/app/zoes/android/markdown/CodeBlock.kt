package app.zoes.android.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zoes.markdown.MdBlock

@Composable
internal fun CodeBlock(code: MdBlock.Code, colors: MarkdownColors) {
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(colors.codeBackground).border(1.dp, colors.line, shape)) {
        DisableSelection {
            Text(
                code.label,
                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                color = colors.secondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
            )
        }
        HorizontalDivider(color = colors.line)
        Text(
            code.code,
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp),
            color = colors.text,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            fontFamily = FontFamily.Monospace,
            softWrap = false,
        )
    }
}
