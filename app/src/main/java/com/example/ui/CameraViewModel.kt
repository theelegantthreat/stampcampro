package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GalleryRepository
import com.example.data.LocationTracker
import com.example.data.PhotoWatermarkEngine
import com.example.model.AppDestination
import com.example.model.CapturedPhoto
import com.example.model.FlashOption
import com.example.model.LocationState
import com.example.model.MAX_MEMO_LENGTH
import com.example.model.SavedPhotoItem
import com.example.model.StampConfig
import com.example.model.StampStyle
import com.example.model.ThemePreference
import com.example.model.TimestampFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class TimestampUiState(
    val destination: AppDestination = AppDestination.Camera,
    val currentTimeMillis: Long = System.currentTimeMillis(),
    val locationState: LocationState = LocationState.Idle,
    val isFrontCamera: Boolean = false,
    val flashOption: FlashOption = FlashOption.OFF,
    val isCapturing: Boolean = false,
    val capturedPhoto: CapturedPhoto? = null,
    val previewBitmap: Bitmap? = null,
    val memoText: String = "",
    val stampConfig: StampConfig = StampConfig(),
    val isSaving: Boolean = false,
    val lastSavedUri: Uri? = null,
    val savedPhotos: List<SavedPhotoItem> = emptyList(),
    val latestThumbnail: Bitmap? = null,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val isLoadingGallery: Boolean = false,
)

sealed interface UiEvent {
    data class ShowSaveSuccess(val uri: Uri) : UiEvent
    data class ShowMessage(val message: String) : UiEvent
}

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("timestampcam_prefs", Context.MODE_PRIVATE)
    private val locationTracker = LocationTracker(application)
    private val watermarkEngine = PhotoWatermarkEngine(application)
    val galleryRepository = GalleryRepository(application)

    private val _uiState = MutableStateFlow(
        TimestampUiState(
            themePreference = loadSavedThemePreference(),
        ),
    )
    val uiState: StateFlow<TimestampUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var locationJob: Job? = null

    init {
        startClockTicker()
        refreshSavedPhotos()
        if (locationTracker.hasLocationPermission()) {
            refreshLocation()
        } else {
            _uiState.update { it.copy(locationState = LocationState.PermissionRequired) }
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (true) {
                _uiState.update { it.copy(currentTimeMillis = System.currentTimeMillis()) }
                delay(1_000L)
            }
        }
    }

    private fun loadSavedThemePreference(): ThemePreference {
        val savedName = prefs.getString("theme_preference", ThemePreference.SYSTEM.name)
        return ThemePreference.entries.firstOrNull { it.name == savedName } ?: ThemePreference.SYSTEM
    }

    fun cycleThemePreference() {
        val next = _uiState.value.themePreference.next()
        prefs.edit().putString("theme_preference", next.name).apply()
        _uiState.update { it.copy(themePreference = next) }
    }

    fun onLocationPermissionChanged(granted: Boolean) {
        if (granted) {
            refreshLocation()
        } else {
            _uiState.update { it.copy(locationState = LocationState.PermissionRequired) }
        }
    }

    fun refreshLocation() {
        if (!locationTracker.hasLocationPermission()) {
            _uiState.update { it.copy(locationState = LocationState.PermissionRequired) }
            return
        }
        locationJob?.cancel()
        locationJob = viewModelScope.launch {
            _uiState.update { it.copy(locationState = LocationState.Detecting) }
            val result = locationTracker.fetchCurrentLocation()
            _uiState.update { it.copy(locationState = result) }
        }
    }

    fun toggleCameraLens() {
        _uiState.update { it.copy(isFrontCamera = !it.isFrontCamera) }
    }

    fun cycleFlashOption() {
        _uiState.update { it.copy(flashOption = it.flashOption.next()) }
    }

    fun setCapturing(capturing: Boolean) {
        _uiState.update { it.copy(isCapturing = capturing) }
    }

    fun onPhotoCaptured(tempFilePath: String) {
        val currentState = _uiState.value
        val capture = CapturedPhoto(
            tempFilePath = tempFilePath,
            timestampMillis = System.currentTimeMillis(),
            locationSnapshot = currentState.locationState,
            isFrontCamera = currentState.isFrontCamera,
        )
        _uiState.update {
            it.copy(
                isCapturing = false,
                capturedPhoto = capture,
                previewBitmap = null,
                memoText = "",
                lastSavedUri = null,
                destination = AppDestination.Preview,
            )
        }
        viewModelScope.launch {
            val preview = watermarkEngine.decodePreviewBitmap(tempFilePath)
            _uiState.update { state ->
                if (state.capturedPhoto?.tempFilePath == tempFilePath) {
                    state.copy(previewBitmap = preview)
                } else {
                    preview?.recycle()
                    state
                }
            }
        }
    }

    fun onCaptureFailed(message: String) {
        _uiState.update { it.copy(isCapturing = false) }
        _events.tryEmit(UiEvent.ShowMessage(message))
    }

    fun updateMemo(text: String) {
        val clamped = text.take(MAX_MEMO_LENGTH)
        _uiState.update { it.copy(memoText = clamped) }
    }

    fun toggleDateTime() {
        _uiState.update {
            it.copy(stampConfig = it.stampConfig.copy(showDateTime = !it.stampConfig.showDateTime))
        }
    }

    fun toggleLocation() {
        _uiState.update {
            it.copy(stampConfig = it.stampConfig.copy(showLocation = !it.stampConfig.showLocation))
        }
    }

    fun toggleCoordinates() {
        _uiState.update {
            it.copy(
                stampConfig = it.stampConfig.copy(showCoordinates = !it.stampConfig.showCoordinates),
            )
        }
    }

    fun toggleMemo() {
        _uiState.update {
            it.copy(stampConfig = it.stampConfig.copy(showMemo = !it.stampConfig.showMemo))
        }
    }

    fun setStampStyle(style: StampStyle) {
        _uiState.update {
            it.copy(stampConfig = it.stampConfig.copy(style = style))
        }
    }

    fun saveStampedPhoto() {
        val state = _uiState.value
        val capture = state.capturedPhoto ?: return
        if (state.isSaving) return

        val stampContent = TimestampFormatter.buildStampContent(
            timestampMillis = capture.timestampMillis,
            locationState = capture.locationSnapshot,
            memo = state.memoText,
            config = state.stampConfig,
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            var rendered: Bitmap? = null
            try {
                rendered = watermarkEngine.renderStampedBitmap(capture.tempFilePath, stampContent)
                if (rendered == null) {
                    _events.tryEmit(UiEvent.ShowMessage("Unable to process captured photo"))
                    return@launch
                }

                val result = galleryRepository.saveStampedPhoto(rendered, capture.timestampMillis)
                result.fold(
                    onSuccess = { uri ->
                        _uiState.update { it.copy(lastSavedUri = uri) }
                        _events.tryEmit(UiEvent.ShowSaveSuccess(uri))
                        refreshSavedPhotos()
                    },
                    onFailure = { error ->
                        _events.tryEmit(
                            UiEvent.ShowMessage(error.message ?: "Failed to save photo"),
                        )
                    },
                )
            } finally {
                rendered?.recycle()
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun returnToCameraFromPreview() {
        val previous = _uiState.value.capturedPhoto
        _uiState.update {
            it.copy(
                destination = AppDestination.Camera,
                capturedPhoto = null,
                previewBitmap = null,
                memoText = "",
                isSaving = false,
            )
        }
        if (previous != null) {
            viewModelScope.launch {
                runCatching { File(previous.tempFilePath).delete() }
            }
        }
    }

    fun openGallery() {
        _uiState.update { it.copy(destination = AppDestination.Gallery) }
        refreshSavedPhotos()
    }

    fun closeGallery() {
        _uiState.update { it.copy(destination = AppDestination.Camera) }
    }

    fun refreshSavedPhotos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingGallery = true) }
            val photos = galleryRepository.loadSavedPhotos()
            val thumb = photos.firstOrNull()?.let { galleryRepository.loadThumbnail(it.uri, 180) }
            _uiState.update {
                it.copy(
                    savedPhotos = photos,
                    latestThumbnail = thumb,
                    isLoadingGallery = false,
                )
            }
        }
    }

    fun deleteSavedPhoto(item: SavedPhotoItem) {
        viewModelScope.launch {
            val deleted = galleryRepository.deletePhoto(item.uri)
            if (deleted) {
                refreshSavedPhotos()
                _events.tryEmit(UiEvent.ShowMessage("Photo removed from gallery"))
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        _uiState.value.capturedPhoto?.let {
            runCatching { File(it.tempFilePath).delete() }
        }
    }
}
