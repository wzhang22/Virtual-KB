package com.pocketkb.keyboard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pocketkb.keyboard.R
import com.pocketkb.keyboard.hid.BluetoothHidController
import com.pocketkb.keyboard.hid.HidDiagnostics

/**
 * The settings of the keyboard.
 *
 * The most important entry is the Bluetooth name of the phone: the tablet
 * shows that name in its list of available devices, not the name of the HID
 * service.
 */
@Composable
fun SettingsDialog(
    diagnostics: HidDiagnostics,
    phoneRenamed: Boolean,
    onAdvertisedNameChange: (String) -> Unit,
    onRenamePhone: (String) -> Unit,
    onRestorePhoneName: () -> Unit,
    onKeepAliveChange: (Boolean) -> Unit,
    onReRegister: () -> Unit,
    onStopKeyboard: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    var phoneName by remember(diagnostics.phoneBluetoothName) {
        mutableStateOf(diagnostics.phoneBluetoothName.orEmpty())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )

                HorizontalDivider()
                SectionTitle(stringResource(R.string.settings_section_name))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NameChip(
                        label = BluetoothHidController.DEVICE_NAME,
                        selected = diagnostics.advertisedName == BluetoothHidController.DEVICE_NAME,
                        onClick = { onAdvertisedNameChange(BluetoothHidController.DEVICE_NAME) },
                    )
                    NameChip(
                        label = BluetoothHidController.DEVICE_NAME_ASCII,
                        selected = diagnostics.advertisedName ==
                            BluetoothHidController.DEVICE_NAME_ASCII,
                        onClick = { onAdvertisedNameChange(BluetoothHidController.DEVICE_NAME_ASCII) },
                    )
                }
                Hint(stringResource(R.string.settings_name_description))

                HorizontalDivider()
                SectionTitle(stringResource(R.string.settings_section_phone))
                Hint(stringResource(R.string.settings_phone_hint))
                OutlinedTextField(
                    value = phoneName,
                    onValueChange = { phoneName = it },
                    label = { Text(text = stringResource(R.string.settings_phone_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { onRenamePhone(phoneName) },
                        enabled = phoneName.isNotBlank(),
                    ) {
                        Text(text = stringResource(R.string.action_rename_phone))
                    }
                    if (phoneRenamed) {
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(onClick = onRestorePhoneName) {
                            Text(text = stringResource(R.string.action_restore_name))
                        }
                    }
                }
                Hint(stringResource(R.string.settings_phone_warning))

                HorizontalDivider()
                SectionTitle(stringResource(R.string.settings_section_diagnostics))
                DiagnosticRow(
                    label = stringResource(R.string.settings_diag_permission),
                    value = yesNo(diagnostics.permissionGranted),
                )
                DiagnosticRow(
                    label = stringResource(R.string.settings_diag_adapter),
                    value = when {
                        !diagnostics.adapterPresent ->
                            stringResource(R.string.diag_absent)
                        diagnostics.adapterEnabled -> stringResource(R.string.diag_on)
                        else -> stringResource(R.string.diag_off)
                    },
                )
                DiagnosticRow(
                    label = stringResource(R.string.settings_diag_profile),
                    value = yesNo(diagnostics.profileConnected),
                )
                DiagnosticRow(
                    label = stringResource(R.string.settings_diag_registration),
                    value = yesNo(diagnostics.registered),
                )
                DiagnosticRow(
                    label = stringResource(R.string.settings_diag_keep_alive),
                    value = if (diagnostics.keepAliveRunning) {
                        stringResource(R.string.diag_running)
                    } else {
                        stringResource(R.string.diag_stopped)
                    },
                )
                DiagnosticRow(
                    label = stringResource(R.string.settings_diag_paired),
                    value = stringResource(R.string.diag_count, diagnostics.pairedHostCount),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_keep_alive),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Hint(stringResource(R.string.settings_keep_alive_description))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = diagnostics.keepAliveEnabled,
                        onCheckedChange = onKeepAliveChange,
                    )
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = onReRegister, modifier = Modifier.weight(1f)) {
                        Text(text = stringResource(R.string.action_reregister))
                    }
                    OutlinedButton(onClick = onStopKeyboard, modifier = Modifier.weight(1f)) {
                        Text(text = stringResource(R.string.action_unregister))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = onOpenBluetoothSettings,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(R.string.action_bluetooth_settings))
                    }
                    TextButton(
                        onClick = onOpenAppSettings,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(R.string.action_open_app_settings))
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.action_close))
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun NameChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = label) },
    )
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun yesNo(value: Boolean): String = stringResource(
    if (value) R.string.diag_yes else R.string.diag_no,
)
