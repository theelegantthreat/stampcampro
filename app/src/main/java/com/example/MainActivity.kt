package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppDestination
import com.example.model.ThemePreference
import com.example.ui.CameraViewModel
import com.example.ui.UiEvent
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.PreviewEditScreen
import com.example.ui.theme.TimestampCamTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CameraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (uiState.themePreference) {
                ThemePreference.SYSTEM -> systemDark
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }
            val isOnCamera = uiState.destination is AppDestination.Camera

            TimestampCamTheme(
                darkTheme = useDarkTheme,
                forceDarkStatusIcons = isOnCamera,
            ) {
                TimestampCamApp(
                    viewModel = viewModel,
                )
            }
        }
    }
}

@Composable
private fun TimestampCamApp(viewModel: CameraViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val saveSuccessMessage = stringResource(R.string.save_success_message)
    val shareActionLabel = stringResource(R.string.action_share)
    val shareChooserTitle = stringResource(R.string.share_chooser_title)
    val storageDeniedMessage = stringResource(R.string.permission_storage_denied)

    val launchShare: (android.net.Uri) -> Unit = { uri ->
        val intent = viewModel.galleryRepository.createShareIntent(uri, shareChooserTitle)
        context.startActivity(intent)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowSaveSuccess -> {
                    val result = snackbarHostState.showSnackbar(
                        message = saveSuccessMessage,
                        actionLabel = shareActionLabel,
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        launchShare(event.uri)
                    }
                }
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = uiState.destination,
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
            },
            label = "screen_transition",
        ) { destination ->
            when (destination) {
                AppDestination.Camera -> {
                    CameraScreen(
                        uiState = uiState,
                        onPhotoCaptured = viewModel::onPhotoCaptured,
                        onCaptureStarted = { viewModel.setCapturing(true) },
                        onCaptureFailed = viewModel::onCaptureFailed,
                        onToggleCamera = viewModel::toggleCameraLens,
                        onCycleFlash = viewModel::cycleFlashOption,
                        onRefreshLocation = viewModel::refreshLocation,
                        onLocationPermissionResult = viewModel::onLocationPermissionChanged,
                        onOpenGallery = viewModel::openGallery,
                        onCycleTheme = viewModel::cycleThemePreference,
                    )
                }
                AppDestination.Preview -> {
                    PreviewEditScreen(
                        uiState = uiState,
                        onBack = viewModel::returnToCameraFromPreview,
                        onMemoChange = viewModel::updateMemo,
                        onToggleDateTime = viewModel::toggleDateTime,
                        onToggleLocation = viewModel::toggleLocation,
                        onToggleCoordinates = viewModel::toggleCoordinates,
                        onToggleMemo = viewModel::toggleMemo,
                        onStyleChange = viewModel::setStampStyle,
                        onSave = viewModel::saveStampedPhoto,
                        onShareLastSaved = {
                            uiState.lastSavedUri?.let(launchShare)
                        },
                        onCycleTheme = viewModel::cycleThemePreference,
                        onStoragePermissionDenied = {
                            viewModel.onCaptureFailed(storageDeniedMessage)
                        },
                    )
                }
                AppDestination.Gallery -> {
                    GalleryScreen(
                        photos = uiState.savedPhotos,
                        isLoading = uiState.isLoadingGallery,
                        repository = viewModel.galleryRepository,
                        onBack = viewModel::closeGallery,
                        onShareUri = launchShare,
                        onDeletePhoto = viewModel::deleteSavedPhoto,
                    )
                }
            }
        }

        // Floating Snackbar with immediate Share action
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = if (uiState.destination is AppDestination.Preview) 84.dp else 18.dp),
        ) { data ->
            Snackbar(
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                action = data.visuals.actionLabel?.let { label ->
                    {
                        TextButton(onClick = { data.performAction() }) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                },
            ) {
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
