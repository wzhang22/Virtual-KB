package com.pocketkb.keyboard.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketkb.keyboard.R
import com.pocketkb.keyboard.hid.ConnectionState
import com.pocketkb.keyboard.hid.HidUsage
import com.pocketkb.keyboard.hid.PairedHost
import com.pocketkb.keyboard.layout.KeyAction
import com.pocketkb.keyboard.layout.KeySpec
import com.pocketkb.keyboard.layout.KeyboardLayout

/**
 * The on screen keyboard.
 *
 * Every key press is forwarded to the Bluetooth HID controller, which sends it
 * to the paired tablet as a standard boot keyboard report.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyboardScreen(
    viewModel: KeyboardViewModel,
    onRequestPermission: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onRequestScanPermission: () -> Unit,
) {
    val state by viewModel.connectionState.collectAsStateWithLifecycle()
    val layout = viewModel.currentLayout()
    var showGuide by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showHostPicker by remember { mutableStateOf(false) }
    var showQuickPair by remember { mutableStateOf(false) }
    var pickerHosts by remember { mutableStateOf<List<PairedHost>>(emptyList()) }
    var hosts by remember { mutableStateOf<List<PairedHost>>(emptyList()) }
    var diagnostics by remember { mutableStateOf(viewModel.diagnostics()) }
    var deviceName by remember { mutableStateOf("") }
    val discoveredHosts by viewModel.discoveredHosts.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()

    // The list of paired devices changes with every state transition, so it is
    // re-read whenever the connection state moves.
    LaunchedEffect(state) {
        hosts = viewModel.pairedHosts()
        deviceName = viewModel.phoneBluetoothName() ?: viewModel.advertisedName()
        diagnostics = viewModel.diagnostics()
    }

    // On a short screen the status card collapses into a single row so that
    // the keyboard keeps as much of the height as possible.
    val compact = LocalConfiguration.current.screenHeightDp < 430

    fun openHostPicker() {
        pickerHosts = viewModel.pairedHosts()
        showHostPicker = true
    }

    fun openSettings() {
        diagnostics = viewModel.diagnostics()
        showSettings = true
    }

    fun openQuickPair() {
        showQuickPair = true
        onRequestScanPermission()
    }

    val onPrimaryAction: () -> Unit = when (state) {
        ConnectionState.NeedsPermission -> onRequestPermission
        ConnectionState.BluetoothOff -> onEnableBluetooth
        ConnectionState.Idle -> ({ viewModel.startKeyboard() })
        is ConnectionState.Error -> ({ viewModel.reRegister() })
        is ConnectionState.Registered -> ({ openHostPicker() })
        is ConnectionState.Connecting, is ConnectionState.Connected -> ({})
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                actions = {
                    IconButton(onClick = onOpenBluetoothSettings) {
                        Icon(
                            painter = painterResource(R.drawable.ic_bluetooth),
                            contentDescription = stringResource(R.string.action_bluetooth_settings),
                        )
                    }
                    IconButton(onClick = { openSettings() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = stringResource(R.string.action_settings),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 10.dp),
        ) {
            StatusCard(
                state = state,
                compact = compact,
                deviceName = deviceName,
                keepAliveOn = diagnostics.keepAliveEnabled,
                onEnableKeepAlive = {
                    viewModel.setKeepAliveEnabled(true)
                    diagnostics = viewModel.diagnostics()
                },
                onPrimaryAction = onPrimaryAction,
                onReRegister = { viewModel.reRegister() },
                onGuide = { showGuide = true },
                onQuickPair = { openQuickPair() },
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (!compact) {
                Box(modifier = Modifier.weight(1f)) {
                    PairedDevicesCard(
                        hosts = hosts,
                        onSelect = { viewModel.connectToHost(it.address) },
                        onRefresh = { hosts = viewModel.pairedHosts() },
                        onPairInstructions = { showGuide = true },
                        onQuickPair = { openQuickPair() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            // The box keeps the keyboard inside the space that is left over, so
            // that the keys never run past the bottom of the screen.
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                KeyboardGrid(
                    layout = layout,
                    isPressed = viewModel::isPressed,
                    isModifierActive = viewModel::isModifierActive,
                    onKeyDown = viewModel::onKeyDown,
                    onKeyUp = viewModel::onKeyUp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = KEYBOARD_MAX_HEIGHT),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showGuide) {
        GuideDialog(
            deviceName = deviceName,
            advertisedName = viewModel.advertisedName(),
            onDismiss = { showGuide = false },
        )
    }

    if (showHostPicker) {
        HostPickerDialog(
            hosts = pickerHosts,
            deviceName = deviceName,
            onSelect = { host ->
                showHostPicker = false
                viewModel.connectToHost(host.address)
            },
            onOpenBluetoothSettings = {
                showHostPicker = false
                onOpenBluetoothSettings()
            },
            onDismiss = { showHostPicker = false },
        )
    }

    if (showQuickPair) {
        QuickPairDialog(
            devices = discoveredHosts,
            scanState = scanState,
            onSelect = { host -> viewModel.bondWithHost(host.address) },
            onRescan = { viewModel.startQuickPair() },
            onOpenBluetoothSettings = {
                showQuickPair = false
                viewModel.stopQuickPair()
                onOpenBluetoothSettings()
            },
            onDismiss = {
                showQuickPair = false
                viewModel.stopQuickPair()
            },
        )
    }

    if (showSettings) {
        SettingsDialog(
            diagnostics = diagnostics,
            phoneRenamed = viewModel.isPhoneNameRenamed(),
            onAdvertisedNameChange = { name ->
                viewModel.setAdvertisedName(name)
                diagnostics = viewModel.diagnostics()
            },
            onRenamePhone = { name ->
                viewModel.renamePhoneBluetooth(name)
                deviceName = viewModel.phoneBluetoothName() ?: deviceName
                diagnostics = viewModel.diagnostics()
            },
            onRestorePhoneName = {
                viewModel.restorePhoneBluetoothName()
                deviceName = viewModel.phoneBluetoothName() ?: deviceName
                diagnostics = viewModel.diagnostics()
            },
            onKeepAliveChange = { enabled ->
                viewModel.setKeepAliveEnabled(enabled)
                diagnostics = viewModel.diagnostics()
            },
            onReRegister = {
                viewModel.reRegister()
                diagnostics = viewModel.diagnostics()
            },
            onStopKeyboard = {
                viewModel.stopKeyboard()
                diagnostics = viewModel.diagnostics()
            },
            onOpenAppSettings = { onOpenAppSettings() },
            onOpenBluetoothSettings = { onOpenBluetoothSettings() },
            onDismiss = { showSettings = false },
        )
    }
}

/**
 * The card that shows the state of the Bluetooth HID link and offers the
 * action that fits the current state.
 */
@Composable
private fun DeviceNameRow(deviceName: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_bluetooth),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.status_name_hint, deviceName),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The warning that is shown when the foreground service is switched off.
 *
 * Without the service Android drops the registration as soon as the app
 * leaves the foreground, and the tablet stops listing the keyboard.
 */
@Composable
private fun KeepAliveWarning(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_warning),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.status_keep_alive_off),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/**
 * The card that shows the state of the Bluetooth HID link and offers the
 * action that fits the current state.
 */
@Composable
private fun StatusCard(
    state: ConnectionState,
    compact: Boolean,
    deviceName: String,
    keepAliveOn: Boolean,
    onEnableKeepAlive: () -> Unit,
    onPrimaryAction: () -> Unit,
    onReRegister: () -> Unit,
    onGuide: () -> Unit,
    onQuickPair: () -> Unit,
) {
    val ui = statusUi(state)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        if (compact) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusIcon(ui = ui, size = 34.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ui.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = ui.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (ui.actionLabel != null) {
                        Button(
                            onClick = onPrimaryAction,
                            enabled = ui.actionEnabled,
                            contentPadding = PaddingValues(horizontal = 14.dp),
                        ) {
                            Text(text = ui.actionLabel, maxLines = 1)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                DeviceNameRow(deviceName = deviceName)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onQuickPair) {
                        Icon(
                            painter = painterResource(R.drawable.ic_link),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.quick_pair))
                    }
                    TextButton(onClick = onGuide) {
                        Text(text = stringResource(R.string.action_guide))
                    }
                }
                if (!keepAliveOn) {
                    Spacer(modifier = Modifier.height(4.dp))
                    KeepAliveWarning(onClick = onEnableKeepAlive)
                }
            }
        } else {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusIcon(ui = ui)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ui.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = ui.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                DeviceNameRow(deviceName = deviceName)
                if (!keepAliveOn) {
                    Spacer(modifier = Modifier.height(6.dp))
                    KeepAliveWarning(onClick = onEnableKeepAlive)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (ui.actionLabel != null) {
                        Button(onClick = onPrimaryAction, enabled = ui.actionEnabled) {
                            Text(text = ui.actionLabel)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    if (state !is ConnectionState.Connecting && state !is ConnectionState.Connected) {
                        OutlinedButton(onClick = onReRegister) {
                            Icon(
                                painter = painterResource(R.drawable.ic_refresh),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.action_reregister))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    IconButton(onClick = onGuide) {
                        Icon(
                            painter = painterResource(R.drawable.ic_info),
                            contentDescription = stringResource(R.string.action_guide),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The list of hosts this phone is paired with.
 *
 * Tapping an entry opens the HID connection to that device, which is the
 * quickest way back to a working link.
 */
@Composable
private fun PairedDevicesCard(
    hosts: List<PairedHost>,
    onSelect: (PairedHost) -> Unit,
    onRefresh: () -> Unit,
    onPairInstructions: () -> Unit,
    onQuickPair: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.paired_devices_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(onClick = onQuickPair) {
                    Icon(
                        painter = painterResource(R.drawable.ic_link),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.quick_pair))
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onRefresh) {
                    Icon(
                        painter = painterResource(R.drawable.ic_refresh),
                        contentDescription = stringResource(R.string.action_refresh_devices),
                    )
                }
            }
            if (hosts.isEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.paired_devices_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onPairInstructions) {
                    Text(text = stringResource(R.string.action_how_to_pair))
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    hosts.forEach { host ->
                        HostRow(host = host, onClick = { onSelect(host) })
                    }
                }
            }
        }
    }
}

@Composable
private fun HostRow(host: PairedHost, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_keyboard),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = host.name,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            painter = painterResource(R.drawable.ic_bluetooth),
            contentDescription = stringResource(R.string.action_connect),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The coloured badge that shows the state of the link. */
@Composable
private fun StatusIcon(ui: StatusUi, size: Dp = 44.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(ui.tint.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(ui.iconRes),
            contentDescription = null,
            tint = ui.tint,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

/** How the current state is presented in the status card. */
private data class StatusUi(
    val title: String,
    val detail: String,
    val iconRes: Int,
    val tint: Color,
    val actionLabel: String?,
    val actionEnabled: Boolean = true,
)

@Composable
private fun statusUi(state: ConnectionState): StatusUi = when (state) {
    ConnectionState.Idle -> StatusUi(
        title = stringResource(R.string.status_idle),
        detail = stringResource(R.string.status_idle_detail),
        iconRes = R.drawable.ic_keyboard,
        tint = MaterialTheme.colorScheme.outline,
        actionLabel = stringResource(R.string.action_register),
    )

    ConnectionState.NeedsPermission -> StatusUi(
        title = stringResource(R.string.status_needs_permission),
        detail = stringResource(R.string.status_needs_permission_detail),
        iconRes = R.drawable.ic_warning,
        tint = MaterialTheme.colorScheme.error,
        actionLabel = stringResource(R.string.action_grant),
    )

    ConnectionState.BluetoothOff -> StatusUi(
        title = stringResource(R.string.status_bluetooth_off),
        detail = stringResource(R.string.status_bluetooth_off_detail),
        iconRes = R.drawable.ic_bluetooth,
        tint = MaterialTheme.colorScheme.error,
        actionLabel = stringResource(R.string.action_enable_bluetooth),
    )

    is ConnectionState.Registered -> {
        val title = if (state.bondedDeviceName == null) {
            stringResource(R.string.status_registered)
        } else {
            stringResource(R.string.status_registered_named, state.bondedDeviceName)
        }
        StatusUi(
            title = title,
            detail = stringResource(R.string.status_registered_detail),
            iconRes = R.drawable.ic_bluetooth,
            tint = MaterialTheme.colorScheme.tertiary,
            actionLabel = stringResource(R.string.action_connect),
        )
    }

    is ConnectionState.Connecting -> StatusUi(
        title = stringResource(R.string.status_connecting, state.deviceName),
        detail = stringResource(R.string.status_connecting_detail),
        iconRes = R.drawable.ic_bluetooth,
        tint = MaterialTheme.colorScheme.primary,
        actionLabel = stringResource(R.string.action_connecting),
        actionEnabled = false,
    )

    is ConnectionState.Connected -> StatusUi(
        title = stringResource(R.string.status_connected, state.deviceName),
        detail = stringResource(R.string.status_connected_detail),
        iconRes = R.drawable.ic_check_circle,
        tint = Color(0xFF5BD07E),
        actionLabel = null,
    )

    is ConnectionState.Error -> StatusUi(
        title = stringResource(R.string.status_error, state.message),
        detail = stringResource(R.string.status_error_detail),
        iconRes = R.drawable.ic_warning,
        tint = MaterialTheme.colorScheme.error,
        actionLabel = stringResource(R.string.action_retry),
    )
}

@Composable
private fun KeyboardGrid(
    layout: KeyboardLayout,
    isPressed: (String) -> Boolean,
    isModifierActive: (Int) -> Boolean,
    onKeyDown: (KeySpec) -> Unit,
    onKeyUp: (KeySpec) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        layout.rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                row.keys.forEach { key ->
                    val modifierAction = key.action as? KeyAction.Modifier
                    KeyButton(
                        key = key,
                        pressed = isPressed(key.id),
                        modifierActive = modifierAction != null && isModifierActive(modifierAction.bit),
                        onPress = { onKeyDown(key) },
                        onRelease = { onKeyUp(key) },
                        modifier = Modifier
                            .weight(key.weight)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

/** The visual role of a key; it decides the colours of the key. */
private enum class KeyTone { Letter, Modifier, Layer, Function, Space }

private fun toneOf(key: KeySpec): KeyTone = when (val action = key.action) {
    is KeyAction.Modifier -> KeyTone.Modifier
    is KeyAction.Layer -> KeyTone.Layer
    is KeyAction.Press -> when {
        action.usage == HidUsage.SPACE -> KeyTone.Space
        key.label.length > 2 -> KeyTone.Function
        else -> KeyTone.Letter
    }

    KeyAction.None -> KeyTone.Letter
}

private fun KeyTone.container(scheme: ColorScheme): Color = when (this) {
    KeyTone.Letter -> scheme.surfaceContainerHighest
    KeyTone.Modifier -> scheme.tertiaryContainer
    KeyTone.Layer -> scheme.secondaryContainer
    KeyTone.Function -> scheme.surfaceContainerHigh
    KeyTone.Space -> scheme.surfaceContainerHigh
}

private fun KeyTone.content(scheme: ColorScheme): Color = when (this) {
    KeyTone.Letter -> scheme.onSurface
    KeyTone.Modifier -> scheme.onTertiaryContainer
    KeyTone.Layer -> scheme.onSecondaryContainer
    KeyTone.Function -> scheme.onSurfaceVariant
    KeyTone.Space -> scheme.onSurfaceVariant
}

@Composable
private fun KeyButton(
    key: KeySpec,
    pressed: Boolean,
    modifierActive: Boolean,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (key.action is KeyAction.None) {
        Spacer(modifier = modifier)
        return
    }
    val scheme = MaterialTheme.colorScheme
    val tone = toneOf(key)
    val container = when {
        modifierActive -> scheme.tertiary
        pressed -> scheme.primary
        else -> tone.container(scheme)
    }
    val content = when {
        modifierActive -> scheme.onTertiary
        pressed -> scheme.onPrimary
        else -> tone.content(scheme)
    }
    val animatedContainer by animateColorAsState(
        targetValue = container,
        label = "keyContainer",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        label = "keyScale",
    )
    val label = if (key.id == "common_space") {
        stringResource(R.string.key_space)
    } else {
        key.label
    }
    val isCaption = label.length > 2

    Surface(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = RoundedCornerShape(10.dp),
        color = animatedContainer,
        tonalElevation = if (pressed) 8.dp else 3.dp,
        shadowElevation = if (pressed) 0.dp else 2.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(key.id) {
                    detectTapGestures(
                        onPress = {
                            onPress()
                            tryAwaitRelease()
                            onRelease()
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = content,
                fontSize = if (isCaption) 11.sp else 18.sp,
                fontWeight = if (isCaption) FontWeight.Normal else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

/** Lets the user pick the tablet that the keyboard should connect to. */
@Composable
private fun HostPickerDialog(
    hosts: List<PairedHost>,
    deviceName: String,
    onSelect: (PairedHost) -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.host_picker_title)) },
        text = {
            if (hosts.isEmpty()) {
                Text(
                    text = stringResource(
                        R.string.host_picker_empty,
                        deviceName,
                    ),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.host_picker_message),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    hosts.forEach { host ->
                        HostRow(host = host, onClick = { onSelect(host) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_close))
            }
        },
        dismissButton = if (hosts.isEmpty()) {
            {
                TextButton(onClick = onOpenBluetoothSettings) {
                    Text(text = stringResource(R.string.action_bluetooth_settings))
                }
            }
        } else {
            null
        },
    )
}

@Composable
private fun GuideDialog(
    deviceName: String,
    advertisedName: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.guide_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = stringResource(R.string.guide_step_0))
                Text(text = stringResource(R.string.guide_step_1))
                Text(text = stringResource(R.string.guide_step_2))
                Text(text = stringResource(R.string.guide_step_3, deviceName))
                Text(text = stringResource(R.string.guide_name_note, advertisedName, deviceName))
                Text(text = stringResource(R.string.guide_step_4))
                Text(text = stringResource(R.string.guide_step_5))
                Text(
                    text = stringResource(R.string.guide_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.guide_troubleshoot_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(text = stringResource(R.string.guide_troubleshoot_1))
                Text(text = stringResource(R.string.guide_troubleshoot_2))
                Text(text = stringResource(R.string.guide_troubleshoot_3))
                Text(text = stringResource(R.string.guide_troubleshoot_4))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_close))
            }
        },
    )
}

/**
 * The largest height the keyboard may take.
 *
 * Without it the keys would stretch to fill a tall screen and lose the
 * proportions of a real keyboard.
 */
private val KEYBOARD_MAX_HEIGHT = 320.dp
