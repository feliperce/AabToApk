package feature.extractor.view

import aabtoapk.composeapp.generated.resources.Res
import aabtoapk.composeapp.generated.resources.device_offline
import aabtoapk.composeapp.generated.resources.device_ready
import aabtoapk.composeapp.generated.resources.device_unauthorized
import aabtoapk.composeapp.generated.resources.device_unknown
import aabtoapk.composeapp.generated.resources.no_device_connected
import aabtoapk.composeapp.generated.resources.refresh_devices
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.feliperce.aabtoapk.utils.extractor.AdbDevice
import io.github.feliperce.aabtoapk.utils.extractor.AdbDeviceState
import org.jetbrains.compose.resources.stringResource
import ui.theme.AabToApkTheme
import ui.theme.LocalSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdbDeviceSelector(
    devices: List<AdbDevice>,
    selectedDeviceId: String?,
    isRefreshing: Boolean,
    enabled: Boolean,
    onSelectDevice: (String) -> Unit,
    onRefreshDevices: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val semantic = LocalSemanticColors.current
    val selectedDevice = devices.firstOrNull { it.serial == selectedDeviceId }

    val statusDotColor = when {
        selectedDevice?.isReady == true -> semantic.successAccent
        devices.isNotEmpty() -> semantic.warningAccent
        else -> MaterialTheme.colorScheme.outline
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box {
            Surface(
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled) { expanded = true },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        modifier = Modifier.widthIn(max = 180.dp),
                        text = selectedDevice?.displayName ?: stringResource(Res.string.no_device_connected),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selectedDevice != null) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = RoundedCornerShape(14.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.widthIn(min = 250.dp)
            ) {
                if (devices.isEmpty()) {
                    DropdownMenuItem(
                        enabled = false,
                        text = {
                            Text(
                                text = stringResource(Res.string.no_device_connected),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = {}
                    )
                } else {
                    devices.forEach { device ->
                        val isSelected = device.serial == selectedDeviceId
                        val stateLabel = when (device.state) {
                            AdbDeviceState.DEVICE -> stringResource(Res.string.device_ready)
                            AdbDeviceState.UNAUTHORIZED -> stringResource(Res.string.device_unauthorized)
                            AdbDeviceState.OFFLINE -> stringResource(Res.string.device_offline)
                            AdbDeviceState.UNKNOWN -> stringResource(Res.string.device_unknown)
                        }
                        val stateBg = if (device.isReady) {
                            semantic.successContainer
                        } else {
                            semantic.warningContainer
                        }
                        val stateFg = if (device.isReady) {
                            semantic.onSuccessContainer
                        } else {
                            semantic.onWarningContainer
                        }

                        DropdownMenuItem(
                            enabled = device.isReady,
                            leadingIcon = {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.PhoneAndroid,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = device.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (device.displayName != device.serial) {
                                        Text(
                                            text = device.serial,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            },
                            trailingIcon = {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = stateBg
                                ) {
                                    Text(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        text = stateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = stateFg
                                    )
                                }
                            },
                            onClick = {
                                onSelectDevice(device.serial)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }

        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                positioning = TooltipAnchorPosition.Below,
                spacingBetweenTooltipAndAnchor = 6.dp
            ),
            tooltip = {
                PlainTooltip {
                    Text(stringResource(Res.string.refresh_devices))
                }
            },
            state = rememberTooltipState()
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                IconButton(
                    modifier = Modifier.size(40.dp),
                    enabled = enabled && !isRefreshing,
                    onClick = onRefreshDevices
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(Res.string.refresh_devices),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun AdbDeviceSelectorPreview() {
    AabToApkTheme {
        AdbDeviceSelector(
            devices = listOf(
                AdbDevice(
                    serial = "emulator-5554",
                    state = AdbDeviceState.DEVICE,
                    model = "Pixel_8_API_35"
                )
            ),
            selectedDeviceId = "emulator-5554",
            isRefreshing = false,
            enabled = true,
            onSelectDevice = {},
            onRefreshDevices = {}
        )
    }
}

@Preview
@Composable
private fun AdbDeviceSelectorEmptyPreview() {
    AabToApkTheme {
        AdbDeviceSelector(
            devices = emptyList(),
            selectedDeviceId = null,
            isRefreshing = false,
            enabled = true,
            onSelectDevice = {},
            onRefreshDevices = {}
        )
    }
}
