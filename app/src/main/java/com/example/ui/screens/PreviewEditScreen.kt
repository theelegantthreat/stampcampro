package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MAX_MEMO_LENGTH
import com.example.model.StampStyle
import com.example.model.ThemePreference
import com.example.model.TimestampFormatter
import com.example.ui.TimestampUiState
import com.example.ui.components.StampOverlay
import com.example.ui.theme.ViewfinderScrim
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun PreviewEditScreen(
    uiState: TimestampUiState,
    onBack: () -> Unit,
    onMemoChange: (String) -> Unit,
    onToggleDateTime: () -> Unit,
    onToggleLocation: () -> Unit,
    onToggleCoordinates: () -> Unit,
    onToggleMemo: () -> Unit,
    onStyleChange: (StampStyle) -> Unit,
    onSave: () -> Unit,
    onShareLastSaved: () -> Unit,
    onCycleTheme: () -> Unit,
    onStoragePermissionDenied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val capture = uiState.capturedPhoto
    val legacyStoragePermission = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
        rememberPermissionState(Manifest.permission.WRITE_EXTERNAL_STORAGE) { granted ->
            if (granted) {
                onSave()
            } else {
                onStoragePermissionDenied()
            }
        }
    } else {
        null
    }

    val liveStamp = remember(
        capture?.timestampMillis,
        capture?.locationSnapshot,
        uiState.memoText,
        uiState.stampConfig,
    ) {
        if (capture == null) {
            null
        } else {
            TimestampFormatter.buildStampContent(
                timestampMillis = capture.timestampMillis,
                locationState = capture.locationSnapshot,
                memo = uiState.memoText,
                config = uiState.stampConfig,
            )
        }
    }

    val previewBitmap = uiState.previewBitmap
    val previewAspectRatio = remember(previewBitmap) {
        if (previewBitmap != null && previewBitmap.height > 0) {
            (previewBitmap.width.toFloat() / previewBitmap.height.toFloat())
                .coerceIn(0.68f, 1.4f)
        } else {
            3f / 4f
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding(),
    ) {
        // Top Editorial Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("preview_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_to_camera),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.preview_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (uiState.lastSavedUri != null) {
                    IconButton(
                        onClick = onShareLastSaved,
                        modifier = Modifier.testTag("preview_share_icon_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.cd_share_photo),
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                IconButton(
                    onClick = onCycleTheme,
                    modifier = Modifier.testTag("preview_theme_button"),
                ) {
                    val icon = when (uiState.themePreference) {
                        ThemePreference.SYSTEM -> Icons.Rounded.AutoMode
                        ThemePreference.LIGHT -> Icons.Rounded.LightMode
                        ThemePreference.DARK -> Icons.Rounded.DarkMode
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = stringResource(R.string.cd_toggle_theme),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Scrollable Preview & Stamp Controls
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                // Live WYSIWYG Watermarked Photo Preview Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ViewfinderScrim,
                    shadowElevation = 6.dp,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(previewAspectRatio),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.preview_title),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }

                        if (liveStamp != null) {
                            StampOverlay(
                                stamp = liveStamp,
                                compact = false,
                                showBrandMark = true,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Readability Style Switcher (Banner vs Drop Shadow)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.stamp_style_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.width(204.dp),
                    ) {
                        SegmentedButton(
                            selected = uiState.stampConfig.style == StampStyle.BANNER,
                            onClick = { onStyleChange(StampStyle.BANNER) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Gradient,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("style_banner_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.stamp_style_banner),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                        SegmentedButton(
                            selected = uiState.stampConfig.style == StampStyle.SHADOW,
                            onClick = { onStyleChange(StampStyle.SHADOW) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.TextFields,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("style_shadow_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.stamp_style_shadow),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Stamp Element Toggles (48dp touch targets)
                Text(
                    text = stringResource(R.string.stamp_elements_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StampToggleChip(
                        label = stringResource(R.string.toggle_datetime),
                        selected = uiState.stampConfig.showDateTime,
                        icon = Icons.Rounded.Schedule,
                        selectedContainer = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedContent = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = onToggleDateTime,
                        testTag = "toggle_datetime_chip",
                    )
                    StampToggleChip(
                        label = stringResource(R.string.toggle_location),
                        selected = uiState.stampConfig.showLocation,
                        icon = Icons.Rounded.LocationOn,
                        selectedContainer = MaterialTheme.colorScheme.primaryContainer,
                        selectedContent = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onToggleLocation,
                        testTag = "toggle_location_chip",
                    )
                    StampToggleChip(
                        label = stringResource(R.string.toggle_coordinates),
                        selected = uiState.stampConfig.showCoordinates,
                        icon = Icons.Rounded.GpsFixed,
                        selectedContainer = MaterialTheme.colorScheme.secondaryContainer,
                        selectedContent = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = onToggleCoordinates,
                        testTag = "toggle_coords_chip",
                    )
                    StampToggleChip(
                        label = stringResource(R.string.toggle_memo),
                        selected = uiState.stampConfig.showMemo,
                        icon = Icons.Rounded.EditNote,
                        selectedContainer = MaterialTheme.colorScheme.primaryContainer,
                        selectedContent = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onToggleMemo,
                        testTag = "toggle_memo_chip",
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Custom Memo Input Field (up to 150 chars)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.memo_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(
                                    R.string.memo_counter,
                                    uiState.memoText.length,
                                    MAX_MEMO_LENGTH,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.memoText.length >= MAX_MEMO_LENGTH) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = uiState.memoText,
                            onValueChange = onMemoChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.memo_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            trailingIcon = if (uiState.memoText.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { onMemoChange("") },
                                        modifier = Modifier.testTag("clear_memo_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear memo",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            maxLines = 3,
                            minLines = 2,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("memo_input_field"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        // Sticky Bottom Action Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 4.dp,
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onBack,
                    enabled = !uiState.isSaving,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("retake_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_retake),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Button(
                    onClick = {
                        if (legacyStoragePermission != null && !legacyStoragePermission.status.isGranted) {
                            legacyStoragePermission.launchPermissionRequest()
                        } else {
                            onSave()
                        }
                    },
                    enabled = !uiState.isSaving && previewBitmap != null,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.65f)
                        .height(52.dp)
                        .testTag("save_photo_button"),
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_saving),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_save_photo),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StampToggleChip(
    label: String,
    selected: Boolean,
    icon: ImageVector,
    selectedContainer: Color,
    selectedContent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = if (selected) Icons.Rounded.Check else icon,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
            )
        },
        shape = RoundedCornerShape(14.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = selectedContainer,
            selectedLabelColor = selectedContent,
            selectedLeadingIconColor = selectedContent,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = selectedContent.copy(alpha = 0.35f),
        ),
        modifier = Modifier.testTag(testTag),
    )
}
