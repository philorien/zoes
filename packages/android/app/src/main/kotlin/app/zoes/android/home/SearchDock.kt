package app.zoes.android.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.zoes.android.R
import app.zoes.android.design.CircleButton
import app.zoes.android.design.TextInput
import app.zoes.android.design.ZIcon
import app.zoes.android.design.Zoes

@Composable
fun SearchDock(query: TextFieldState, canStart: Boolean, onNew: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Zoes.colors
    val shape = RoundedCornerShape(24.dp)
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).height(48.dp)
                .shadow(8.dp, shape, ambientColor = colors.text.copy(alpha = 0.08f), spotColor = colors.text.copy(alpha = 0.12f))
                .clip(shape).background(colors.surface).border(1.dp, colors.line, shape).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ZIcon(R.drawable.ic_search, tint = colors.text3, size = 18.dp)
            Spacer(Modifier.width(10.dp))
            TextInput(query, "Search sessions", "Search sessions", Modifier.weight(1f), singleLine = true, keyboard = KeyboardOptions(imeAction = ImeAction.Search))
            if (query.text.isNotEmpty()) {
                CircleButton(R.drawable.ic_x, "Clear search", { query.clearText() }, Modifier.size(28.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        CircleButton(R.drawable.ic_compose, "New session", onNew, Modifier.size(48.dp), filled = true, enabled = canStart)
    }
}
