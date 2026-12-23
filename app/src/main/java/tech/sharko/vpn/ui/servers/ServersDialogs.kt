package tech.sharko.vpn.ui.servers

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import tech.sharko.vpn.R
import tech.sharko.vpn.domain.model.ServerProfile
import tech.sharko.vpn.ui.components.GridTextField
import tech.sharko.vpn.ui.components.SharkoOutlineButton
import tech.sharko.vpn.ui.components.SharkoPrimaryButton
import tech.sharko.vpn.ui.components.SwissDialog
import tech.sharko.vpn.ui.theme.SharkoTheme
import tech.sharko.vpn.ui.theme.SharkoType

@Composable
fun ImportTextDialog(
    title: String,
    hint: String,
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    var text by remember(title) { mutableStateOf("") }
    SwissDialog(
        title = title,
        onDismiss = onDismiss,
        actions = {
            SharkoOutlineButton(
                label = stringResource(R.string.cancel),
                icon = Icons.Rounded.Close,
                onClick = onDismiss
            )
            Box(Modifier.weight(1f)) {
                SharkoPrimaryButton(
                    label = stringResource(R.string.servers_import_action),
                    icon = Icons.Rounded.ContentPaste,
                    onClick = { onImport(text.trim()) }
                )
            }
        }
    ) {
        GridTextField(
            value = text,
            onValueChange = { text = it },
            label = title,
            placeholder = hint,
            keyboardType = KeyboardType.Text,
            singleLine = false
        )
    }
}

@Composable
fun EditServerDialog(
    profile: ServerProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember(profile.id) { mutableStateOf(profile.name) }
    var address by remember(profile.id) { mutableStateOf(profile.address) }
    var port by remember(profile.id) { mutableStateOf(profile.port.toString()) }
    var sni by remember(profile.id) { mutableStateOf(profile.sni.orEmpty()) }
    var path by remember(profile.id) { mutableStateOf(profile.path ?: profile.serviceName.orEmpty()) }

    SwissDialog(
        title = stringResource(R.string.edit_title),
        onDismiss = onDismiss,
        actions = {
            SharkoOutlineButton(
                label = stringResource(R.string.cancel),
                icon = Icons.Rounded.Close,
                onClick = onDismiss
            )
            Box(Modifier.weight(1f)) {
                SharkoPrimaryButton(
                    label = stringResource(R.string.save),
                    icon = Icons.Rounded.Check,
                    onClick = { onSave(name, address, port, sni, path) }
                )
            }
        }
    ) {
        GridTextField(value = name, onValueChange = { name = it }, label = stringResource(R.string.field_name))
        Spacer(Modifier.height(12.dp))
        GridTextField(value = address, onValueChange = { address = it }, label = stringResource(R.string.field_address))
        Spacer(Modifier.height(12.dp))
        GridTextField(
            value = port,
            onValueChange = { port = it.filter(Char::isDigit).take(5) },
            label = stringResource(R.string.field_port),
            keyboardType = KeyboardType.Number
        )
        Spacer(Modifier.height(12.dp))
        GridTextField(value = sni, onValueChange = { sni = it }, label = stringResource(R.string.field_sni))
        Spacer(Modifier.height(12.dp))
        GridTextField(value = path, onValueChange = { path = it }, label = stringResource(R.string.field_path))
    }
}

@Composable
fun QrExportDialog(
    profile: ServerProfile,
    link: String,
    onDismiss: () -> Unit,
    onCopy: () -> Unit
) {
    val bitmap = remember(link) { QrCodec.encode(link) }
    SwissDialog(
        title = stringResource(R.string.qr_export_title),
        onDismiss = onDismiss,
        actions = {
            SharkoOutlineButton(
                label = stringResource(R.string.copy_link),
                icon = Icons.Rounded.ContentCopy,
                onClick = onCopy
            )
            Box(Modifier.weight(1f)) {
                SharkoPrimaryButton(
                    label = stringResource(R.string.close),
                    icon = Icons.Rounded.Close,
                    onClick = onDismiss
                )
            }
        }
    ) {
        Text(
            text = "${profile.name.uppercase()} · ${profile.protocol.display}",
            style = SharkoType.bodyStrong,
            color = SharkoTheme.colors.ink
        )
        Spacer(Modifier.height(12.dp))
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.qr_export_title),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(SharkoTheme.colors.canvas)
                    .border(2.dp, SharkoTheme.colors.lineStrong)
                    .padding(12.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = link,
            style = SharkoType.mono,
            color = SharkoTheme.colors.inkSecondary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.qr_export_body),
            style = SharkoType.caption,
            color = SharkoTheme.colors.signal
        )
    }
}

@Composable
fun DeleteServerDialog(
    profile: ServerProfile,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    SwissDialog(
        title = stringResource(R.string.delete_title),
        onDismiss = onDismiss,
        actions = {
            SharkoOutlineButton(
                label = stringResource(R.string.cancel),
                icon = Icons.Rounded.Close,
                onClick = onDismiss
            )
            Box(Modifier.weight(1f)) {
                SharkoPrimaryButton(
                    label = stringResource(R.string.confirm_delete),
                    icon = Icons.Rounded.Delete,
                    onClick = onConfirm,
                    destructive = true
                )
            }
        }
    ) {
        Text(text = profile.name.uppercase(), style = SharkoType.bodyStrong, color = SharkoTheme.colors.ink)
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.delete_body),
            style = SharkoType.body,
            color = SharkoTheme.colors.inkSecondary
        )
    }
}

@Composable
fun MessageDialog(message: String, onDismiss: () -> Unit) {
    SwissDialog(
        title = stringResource(R.string.app_name),
        onDismiss = onDismiss,
        actions = {
            Box(Modifier.weight(1f)) {
                SharkoPrimaryButton(
                    label = stringResource(R.string.ok),
                    icon = Icons.Rounded.Check,
                    onClick = onDismiss
                )
            }
        }
    ) {
        Text(text = message, style = SharkoType.monoStrong, color = SharkoTheme.colors.ink)
    }
}
