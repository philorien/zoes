package app.zoes.android.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.zoes.android.design.PrimaryButton
import app.zoes.android.design.Zoes

/** A whole-screen state: the mascot, what happened, what to do, and at most one action. */
@Composable
fun StateView(
    @DrawableRes art: Int,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    @DrawableRes actionIcon: Int? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier.fillMaxSize().padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(art), contentDescription = null, modifier = Modifier.size(148.dp))
        Spacer(Modifier.height(20.dp))
        Text(title, style = Zoes.title, color = Zoes.colors.text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(message, style = Zoes.callout, color = Zoes.colors.text2, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(28.dp))
            PrimaryButton(action, onAction, icon = actionIcon)
        }
        Spacer(Modifier.height(48.dp))
    }
}
