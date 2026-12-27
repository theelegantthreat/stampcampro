package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.Surface
import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.model.FlashOption
import com.example.model.LocationState
import com.example.model.ThemePreference
import com.example.model.TimestampFormatter
import com.example.ui.TimestampUiState
import com.example.ui.components.StampOverlay
import com.example.ui.theme.StampAccentSky
import com.example.ui.theme.StampAccentViolet
import com.example.ui.theme.StampAccentYellow
import com.example.ui.theme.ViewfinderChipDark
import com.example.ui.theme.ViewfinderScrim
import com.example.ui.theme.ViewfinderTextPrimary
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import java.io.File

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraScreen(
    uiState: TimestampUiState,
    onPhotoCaptured: (String) -> Unit,
    onCaptureStarted: () -> Unit,
    onCaptureFailed: (String) -> Unit,
    onToggleCamera: () -> Unit,
    onCycleFlash: () -> Unit,
    onRefreshLocation: () -> Unit,
    onLocationPermissionResult: (Boolean) -> Unit,
    onOpenGallery: () -> Unit,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    val locationPermissionState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ),
    )

    val anyLocationGranted = locationPermissionState.permissions.any { it.status.isGranted }
    LaunchedEffect(anyLocationGranted) {
        onLocationPermissionResult(anyLocationGranted)
    }

    var requestedInitialPermissions by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!requestedInitialPermissions) {
            requestedInitialPermissions = true
            if (!cameraPermissionState.status.isGranted) {
                cameraPermissionState.launchPermissionRequest()
            }
        }
    }

    if (!cameraPermissionState.status.isGranted) {
        CameraPermissionGate(
            shouldShowRationale = cameraPermissionState.status.shouldShowRationale,
            onRequestPermission = { cameraPermissionState.launchPermissionRequest() },
            onOpenSettings = { openAppSettings(context) },
            onOpenGallery = onOpenGallery,
            onCycleTheme = onCycleTheme,
            themePreference = uiState.themePreference,
            modifier = modifier,
        )
    } else {
        CameraViewfinderContent(
            uiState = uiState,
            anyLocationGranted = anyLocationGranted,
            onRequestLocation = { locationPermissionState.launchMultiplePermissionRequest() },
            onPhotoCaptured = onPhotoCaptured,
            onCaptureStarted = onCaptureStarted,
            onCaptureFailed = onCaptureFailed,
            onToggleCamera = onToggleCamera,
            onCycleFlash = onCycleFlash,
            onRefreshLocation = onRefreshLocation,
            onOpenGallery = onOpenGallery,
            onCycleTheme = onCycleTheme,
            modifier = modifier,
        )
    }
}

@Composable
private fun CameraViewfinderContent(
    uiState: TimestampUiState,
    anyLocationGranted: Boolean,
    onRequestLocation: () -> Unit,
    onPhotoCaptured: (String) -> Unit,
    onCaptureStarted: () -> Unit,
    onCaptureFailed: (String) -> Unit,
    onToggleCamera: () -> Unit,
    onCycleFlash: () -> Unit,
    onRefreshLocation: () -> Unit,
    onOpenGallery: () -> Unit,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentView = LocalView.current

    var cameraUnavailable by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var showShutterFlash by remember { mutableStateOf(false) }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
    }

    LaunchedEffect(uiState.flashOption) {
        imageCapture?.flashMode = uiState.flashOption.cameraXMode
    }

    DisposableEffect(uiState.isFrontCamera, lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var activeProvider: ProcessCameraProvider? = null

        providerFuture.addListener(
            {
                try {
                    val cameraProvider = providerFuture.get()
                    activeProvider = cameraProvider
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val rotation = currentView.display?.rotation ?: Surface.ROTATION_0
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setFlashMode(uiState.flashOption.cameraXMode)
                        .setTargetRotation(rotation)
                        .build()

                    val preferredSelector = if (uiState.isFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }

                    val selector = when {
                        cameraProvider.hasCamera(preferredSelector) -> preferredSelector
                        cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                            CameraSelector.DEFAULT_BACK_CAMERA
                        cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        else -> {
                            cameraUnavailable = true
                            return@addListener
                        }
                    }

                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        capture,
                    )
                    imageCapture = capture
                    cameraUnavailable = false
                } catch (_: Exception) {
                    cameraUnavailable = true
                }
            },
            executor,
        )

        onDispose {
            activeProvider?.unbindAll()
        }
    }

    LaunchedEffect(showShutterFlash) {
        if (showShutterFlash) {
            kotlinx.coroutines.delay(130L)
            showShutterFlash = false
        }
    }

    val captureErrorText = stringResource(R.string.camera_error_capture)
    val liveStamp = remember(uiState.currentTimeMillis, uiState.locationState, uiState.stampConfig) {
        TimestampFormatter.buildStampContent(
            timestampMillis = uiState.currentTimeMillis,
            locationState = uiState.locationState,
            memo = "",
            config = uiState.stampConfig.copy(showMemo = false),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ViewfinderScrim),
    ) {
        if (cameraUnavailable) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = null,
                    tint = StampAccentSky,
                    modifier = Modifier.size(56.dp),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.camera_unavailable),
                    style = MaterialTheme.typography.titleMedium,
                    color = ViewfinderTextPrimary,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Top readability scrim for floating camera controls
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(ViewfinderScrim.copy(alpha = 0.72f), Color.Transparent),
                    ),
                ),
        )

        // Top Floating Control Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Live Location Status Pill (tap to grant or refresh)
            LocationStatusPill(
                locationState = uiState.locationState,
                onClick = {
                    if (!anyLocationGranted) {
                        onRequestLocation()
                    } else {
                        onRefreshLocation()
                    }
                },
                modifier = Modifier.weight(1f, fill = false),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Theme switcher (System / Light / Dark)
                IconButton(
                    onClick = onCycleTheme,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ViewfinderChipDark)
                        .testTag("theme_toggle_button"),
                ) {
                    val themeIcon = when (uiState.themePreference) {
                        ThemePreference.SYSTEM -> Icons.Rounded.AutoMode
                        ThemePreference.LIGHT -> Icons.Rounded.LightMode
                        ThemePreference.DARK -> Icons.Rounded.DarkMode
                    }
                    Icon(
                        imageVector = themeIcon,
                        contentDescription = stringResource(R.string.cd_toggle_theme),
                        tint = StampAccentViolet,
                        modifier = Modifier.size(21.dp),
                    )
                }

                // Flash toggle
                IconButton(
                    onClick = onCycleFlash,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ViewfinderChipDark)
                        .testTag("flash_toggle_button"),
                ) {
                    val (flashIcon, flashTint) = when (uiState.flashOption) {
                        FlashOption.OFF -> Icons.Rounded.FlashOff to ViewfinderTextPrimary
                        FlashOption.ON -> Icons.Rounded.FlashOn to StampAccentYellow
                        FlashOption.AUTO -> Icons.Rounded.FlashAuto to StampAccentSky
                    }
                    Icon(
                        imageVector = flashIcon,
                        contentDescription = stringResource(R.string.cd_toggle_flash),
                        tint = flashTint,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Bottom Camera Deck + Live Stamp Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.32f to ViewfinderScrim.copy(alpha = 0.72f),
                        1f to ViewfinderScrim.copy(alpha = 0.94f),
                    ),
                ),
        ) {
            // Subtle non-blocking location prompt if camera works without location permission
            AnimatedVisibility(
                visible = !anyLocationGranted,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    onClick = onRequestLocation,
                    color = ViewfinderChipDark,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StampAccentSky.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("enable_location_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = StampAccentSky,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.location_permission_needed),
                            style = MaterialTheme.typography.bodySmall,
                            color = ViewfinderTextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(R.string.permission_location_banner_action),
                            style = MaterialTheme.typography.labelLarge,
                            color = StampAccentYellow,
                        )
                    }
                }
            }

            // Live Timestamp & Location Overlay Preview
            StampOverlay(
                stamp = liveStamp,
                compact = true,
                showBrandMark = false,
                modifier = Modifier.fillMaxWidth(),
            )

            // Shutter Control Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 32.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Gallery Thumbnail / Button
                Surface(
                    onClick = onOpenGallery,
                    shape = RoundedCornerShape(16.dp),
                    color = ViewfinderChipDark,
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("open_gallery_button"),
                ) {
                    val thumb = uiState.latestThumbnail
                    if (thumb != null) {
                        Image(
                            bitmap = thumb.asImageBitmap(),
                            contentDescription = stringResource(R.string.cd_open_gallery),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = stringResource(R.string.cd_open_gallery),
                                tint = ViewfinderTextPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                // Tactile Concentric Shutter Button
                ShutterButton(
                    isCapturing = uiState.isCapturing,
                    enabled = !cameraUnavailable && imageCapture != null && !uiState.isCapturing,
                    onClick = {
                        val captureUseCase = imageCapture ?: return@ShutterButton
                        onCaptureStarted()
                        showShutterFlash = true

                        val tempFile = File(
                            context.cacheDir,
                            "capture_${System.currentTimeMillis()}.jpg",
                        )
                        val metadata = ImageCapture.Metadata().apply {
                            isReversedHorizontal = uiState.isFrontCamera
                        }
                        val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile)
                            .setMetadata(metadata)
                            .build()
                        val rotation = currentView.display?.rotation ?: Surface.ROTATION_0
                        captureUseCase.targetRotation = rotation

                        captureUseCase.takePicture(
                            outputOptions,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(
                                    outputFileResults: ImageCapture.OutputFileResults,
                                ) {
                                    onPhotoCaptured(tempFile.absolutePath)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    tempFile.delete()
                                    onCaptureFailed(exception.message ?: captureErrorText)
                                }
                            },
                        )
                    },
                    modifier = Modifier.testTag("shutter_button"),
                )

                // Front / Back Camera Toggle
                IconButton(
                    onClick = onToggleCamera,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(ViewfinderChipDark)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        .testTag("switch_camera_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cameraswitch,
                        contentDescription = stringResource(R.string.cd_switch_camera),
                        tint = ViewfinderTextPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }

        // Brief shutter flash feedback overlay
        AnimatedVisibility(
            visible = showShutterFlash,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.65f)),
            )
        }
    }
}

@Composable
private fun LocationStatusPill(
    locationState: LocationState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (label, dotColor, icon) = when (locationState) {
        is LocationState.Resolved -> Triple(
            if (locationState.isOfflineFallback) "GPS LOCK" else "LOCATION READY",
            if (locationState.isOfflineFallback) StampAccentSky else StampAccentYellow,
            Icons.Rounded.MyLocation,
        )
        LocationState.Detecting -> Triple(
            "LOCATING…",
            StampAccentSky,
            Icons.Rounded.MyLocation,
        )
        LocationState.PermissionRequired -> Triple(
            "GPS OFF",
            StampAccentViolet,
            Icons.Rounded.LocationOff,
        )
        is LocationState.Unavailable -> Triple(
            "NO SIGNAL",
            Color(0xFFFF8A80),
            Icons.Rounded.LocationOff,
        )
        LocationState.Idle -> Triple(
            "STANDBY",
            StampAccentViolet,
            Icons.Rounded.LocationOn,
        )
    }

    Surface(
        onClick = onClick,
        color = ViewfinderChipDark,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("location_status_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (locationState is LocationState.Detecting) {
                CircularProgressIndicator(
                    color = dotColor,
                    strokeWidth = 1.8.dp,
                    modifier = Modifier.size(13.dp),
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(R.string.cd_refresh_location),
                    tint = dotColor,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                ),
                color = ViewfinderTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ShutterButton(
    isCapturing: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.89f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "shutter_scale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(80.dp)
            .scale(scale)
            .clip(CircleShape)
            .border(
                width = 3.5.dp,
                brush = Brush.sweepGradient(
                    listOf(StampAccentYellow, StampAccentSky, StampAccentViolet, StampAccentYellow),
                ),
                shape = CircleShape,
            )
            .padding(6.dp)
            .clip(CircleShape)
            .background(if (enabled) Color.White else Color.White.copy(alpha = 0.45f))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        if (isCapturing) {
            CircularProgressIndicator(
                color = ViewfinderScrim,
                strokeWidth = 3.dp,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun CameraPermissionGate(
    shouldShowRationale: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGallery: () -> Unit,
    onCycleTheme: () -> Unit,
    themePreference: ThemePreference,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    ),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Subtle top controls even before camera permission is granted
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary),
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Row {
                IconButton(
                    onClick = onOpenGallery,
                    modifier = Modifier.testTag("permission_gallery_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = stringResource(R.string.cd_open_gallery),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(
                    onClick = onCycleTheme,
                    modifier = Modifier.testTag("permission_theme_button"),
                ) {
                    val icon = when (themePreference) {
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

        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .align(Alignment.Center)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.secondaryContainer,
                                        MaterialTheme.colorScheme.tertiaryContainer,
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = stringResource(R.string.permission_camera_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(
                            if (shouldShowRationale) {
                                R.string.permission_camera_rationale
                            } else {
                                R.string.permission_camera_body
                            },
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = onRequestPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("grant_camera_permission_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.action_grant_permission),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    if (shouldShowRationale) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_settings_button"),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.action_open_settings),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}
