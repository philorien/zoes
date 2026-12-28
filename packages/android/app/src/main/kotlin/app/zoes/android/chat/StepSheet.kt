package app.zoes.android.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import app.zoes.android.design.Zoes
import app.zoes.chat.Block
import app.zoes.chat.ToolKind
import app.zoes.chat.stepLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepSheet(block: Block, onClose: () -> Unit) {
    val colors = Zoes.colors
    ModalBottomSheet(onDismissRequest = onClose, containerColor = colors.bg) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp)) {
            Text(stepLabel(block), style = Zoes.section, color = colors.text)
            Spacer(Modifier.height(12.dp))
            when (block) {
                is Block.Thinking -> SelectionContainer { Text(block.message.text, style = Zoes.callout, color = colors.text2) }
                is Block.Tool -> {
                    Mono(input(block.call.kind))
                    block.call.output?.takeIf { it.isNotEmpty() }?.let {
                        Spacer(Modifier.height(10.dp))
                        Mono(it)
                    }
                }
                else -> Unit
            }
        }
    }
}

private fun input(kind: ToolKind): String = when (kind) {
    is ToolKind.Shell -> kind.command
    is ToolKind.Read -> kind.path
    is ToolKind.Edit -> kind.path
    is ToolKind.Write -> kind.path
    is ToolKind.Search -> kind.query
    is ToolKind.Fetch -> kind.url
    is ToolKind.Questions -> kind.questions.joinToString("\n") { it.question }
    is ToolKind.Agent -> kind.sub.description
    is ToolKind.Page -> kind.path.ifEmpty { kind.title }
    is ToolKind.Other -> kind.input
}

@Composable
private fun Mono(text: String) {
    if (text.isEmpty()) return
    SelectionContainer {
        Text(
            text,
            style = Zoes.meta.copy(fontFamily = FontFamily.Monospace),
            color = Zoes.colors.text,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Zoes.colors.codeBackground).horizontalScroll(rememberScrollState()).padding(12.dp),
        )
    }
}
