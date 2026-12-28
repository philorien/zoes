package app.zoes.android.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.zoes.android.R
import app.zoes.android.design.CircleButton
import app.zoes.android.design.TextInput
import app.zoes.android.design.Zoes

/** The field a prompt is written in. Its button sends, or stops the agent while it works and nothing is typed. */
@Composable
fun Composer(
    draft: TextFieldState,
    hint: String,
    enabled: Boolean,
    working: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Zoes.colors
    val shape = RoundedCornerShape(24.dp)
    Row(modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.Bottom) {
        TextInput(
            draft,
            hint,
            label = "Message",
            modifier = Modifier.weight(1f).heightIn(min = 48.dp, max = 160.dp).clip(shape).background(colors.surface).border(1.dp, colors.line, shape)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            enabled = enabled,
            keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        Spacer(Modifier.width(10.dp))
        if (working && draft.text.isBlank()) {
            CircleButton(R.drawable.ic_stop, "Stop", onStop, Modifier.padding(bottom = 2.dp), filled = true, enabled = enabled)
        } else {
            CircleButton(R.drawable.ic_arrow_up, "Send", onSend, Modifier.padding(bottom = 2.dp), filled = true, enabled = enabled && draft.text.isNotBlank())
        }
    }
}
