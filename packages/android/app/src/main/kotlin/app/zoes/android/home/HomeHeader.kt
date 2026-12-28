package app.zoes.android.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.zoes.android.R
import app.zoes.android.design.CircleButton
import app.zoes.android.design.ZIcon
import app.zoes.android.design.Zoes
import app.zoes.stores.HostModel
import app.zoes.stores.Link

@Composable
fun HomeHeader(
    host: HostModel,
    link: Link,
    hosts: List<HostModel>,
    onSelect: (String) -> Unit,
    onPair: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Zoes.colors
    var open by remember { mutableStateOf(false) }
    val status = linkStatus(link)
    Row(modifier.fillMaxWidth().padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box {
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).clickable { open = true }.padding(8.dp)
                    .semantics(mergeDescendants = true) { contentDescription = "${host.credentials.machineName}, $status. Switch machine" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    ZIcon(R.drawable.ic_laptop, size = 20.dp)
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(8.dp).clip(CircleShape)
                            .background(if (link is Link.Online) colors.greenBar else colors.amberDot),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(host.credentials.machineName, style = Zoes.headline, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(4.dp))
                ZIcon(R.drawable.ic_chevron_down, tint = colors.text3, size = 16.dp)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
                hosts.forEach { other ->
                    DropdownMenuItem(
                        text = { Text(other.credentials.machineName, color = colors.text) },
                        trailingIcon = { if (other.id == host.id) ZIcon(R.drawable.ic_check, size = 16.dp) },
                        onClick = {
                            open = false
                            onSelect(other.id)
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text("Pair another machine", color = colors.text) },
                    leadingIcon = { ZIcon(R.drawable.ic_plus, size = 16.dp) },
                    onClick = {
                        open = false
                        onPair()
                    },
                )
            }
        }
        Spacer(Modifier.weight(1f))
        CircleButton(R.drawable.ic_settings, "Settings", onSettings)
    }
}
