package com.pocketkb.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketkb.keyboard.R
import com.pocketkb.keyboard.hid.DiscoveredHost
import com.pocketkb.keyboard.hid.HostScanState

/**
 * The dialog that starts the pairing from the phone.
 *
 * The user taps the tablet in the list of the nearby devices. The tablet then
 * shows its own pairing dialog, where the code only has to be confirmed. This
 * is the shortest path to a working keyboard, because the user never has to
 * look for the phone in the list of the tablet.
 */
@Composable
fun QuickPairDialog(
    devices: List<DiscoveredHost>,
    scanState: HostScanState,
    onSelect: (DiscoveredHost) -> Unit,
    onRescan: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.quick_pair_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.quick_pair_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ScanStatus(scanState = scanState)
                if (devices.isEmpty()) {
                    Text(
                        text = stringResource(R.string.quick_pair_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    devices.forEach { host ->
                        DiscoveredHostRow(host = host, onClick = { onSelect(host) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onRescan) {
                Text(text = stringResource(R.string.quick_pair_rescan))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onOpenBluetoothSettings) {
                    Text(text = stringResource(R.string.action_bluetooth_settings))
                }
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.action_close))
                }
            }
        },
    )
}

/** The line that shows what the scan is doing right now. */
@Composable
private fun ScanStatus(scanState: HostScanState) {
    when (scanState) {
        is HostScanState.Scanning -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.quick_pair_scanning),
                style = MaterialTheme.typography.labelMedium,
            )
        }

        is HostScanState.Failed -> Text(
            text = stringResource(scanState.messageRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )

        else -> Unit
    }
}

/** One device of the scan result. */
@Composable
private fun DiscoveredHostRow(host: DiscoveredHost, onClick: () -> Unit) {
    val actionable = !host.isBonded && !host.isBonding
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(enabled = actionable, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_link),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = host.displayName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = host.address,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(hostStatusLabel(host)),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = if (host.isBonded) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

/** The label that describes what the next tap on [host] will do. */
private fun hostStatusLabel(host: DiscoveredHost): Int = when {
    host.isBonded -> R.string.quick_pair_state_bonded
    host.isBonding -> R.string.quick_pair_state_bonding
    host.bondFailed -> R.string.quick_pair_state_failed
    else -> R.string.quick_pair_state_pair
}
