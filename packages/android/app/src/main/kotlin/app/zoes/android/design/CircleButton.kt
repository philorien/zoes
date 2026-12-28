package app.zoes.android.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** A round floating control: back, settings, send. `filled` is the one action a screen is for. */
@Composable
fun CircleButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = Zoes.colors
    Box(
        modifier
            .size(44.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .shadow(if (filled) 0.dp else 6.dp, CircleShape, ambientColor = colors.text.copy(alpha = 0.08f), spotColor = colors.text.copy(alpha = 0.12f))
            .clip(CircleShape)
            .background(if (filled) colors.text else colors.surface)
            .border(1.dp, if (filled) colors.text else colors.line, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        ZIcon(icon, tint = if (filled) colors.textInverse else colors.text, label = label)
    }
}
