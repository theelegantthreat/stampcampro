package com.example.model

import android.net.Uri
import androidx.camera.core.ImageCapture
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val MAX_MEMO_LENGTH = 150
const val GALLERY_FOLDER_NAME = "TimestampCam"

enum class FlashOption(val cameraXMode: Int) {
    OFF(ImageCapture.FLASH_MODE_OFF),
    ON(ImageCapture.FLASH_MODE_ON),
    AUTO(ImageCapture.FLASH_MODE_AUTO);

    fun next(): FlashOption = when (this) {
        OFF -> ON
        ON -> AUTO
        AUTO -> OFF
    }
}

enum class StampStyle {
    BANNER,
    SHADOW,
}

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK;

    fun next(): ThemePreference = when (this) {
        SYSTEM -> LIGHT
        LIGHT -> DARK
        DARK -> SYSTEM
    }
}

data class StampConfig(
    val showDateTime: Boolean = true,
    val showLocation: Boolean = true,
    val showCoordinates: Boolean = true,
    val showMemo: Boolean = true,
    val style: StampStyle = StampStyle.BANNER,
)

sealed interface LocationState {
    data object Idle : LocationState
    data object PermissionRequired : LocationState
    data object Detecting : LocationState
    data class Resolved(
        val address: String?,
        val coordinatesFormatted: String,
        val latitude: Double,
        val longitude: Double,
        val isOfflineFallback: Boolean = false,
    ) : LocationState {
        val displayLocation: String
            get() = if (!address.isNullOrBlank()) address else coordinatesFormatted
    }
    data class Unavailable(val fallbackText: String = "Location unavailable") : LocationState
}

data class CapturedPhoto(
    val tempFilePath: String,
    val timestampMillis: Long,
    val locationSnapshot: LocationState,
    val isFrontCamera: Boolean,
)

data class StampContent(
    val dateLine: String,
    val timeLine: String,
    val locationLine: String?,
    val coordinatesLine: String?,
    val memoLine: String?,
    val style: StampStyle,
)

data class SavedPhotoItem(
    val uri: Uri,
    val displayName: String,
    val dateTakenMillis: Long,
)

sealed interface AppDestination {
    data object Camera : AppDestination
    data object Preview : AppDestination
    data object Gallery : AppDestination
}

object TimestampFormatter {
    fun formatDate(timestampMillis: Long): String {
        val formatter = SimpleDateFormat("EEE, MMM dd, yyyy", Locale.getDefault())
        return formatter.format(Date(timestampMillis))
    }

    fun formatTime(timestampMillis: Long): String {
        val formatter = SimpleDateFormat("HH:mm:ss z", Locale.getDefault())
        return formatter.format(Date(timestampMillis))
    }

    fun formatCompactDateTime(timestampMillis: Long): String {
        val formatter = SimpleDateFormat("MMM dd, yyyy  •  HH:mm", Locale.getDefault())
        return formatter.format(Date(timestampMillis))
    }

    fun formatCoordinates(latitude: Double, longitude: Double): String {
        val latDir = if (latitude >= 0) "N" else "S"
        val lonDir = if (longitude >= 0) "E" else "W"
        return String.format(
            Locale.US,
            "%.5f° %s, %.5f° %s",
            kotlin.math.abs(latitude),
            latDir,
            kotlin.math.abs(longitude),
            lonDir,
        )
    }

    fun buildStampContent(
        timestampMillis: Long,
        locationState: LocationState,
        memo: String,
        config: StampConfig,
    ): StampContent {
        val dateLine = if (config.showDateTime) formatDate(timestampMillis) else ""
        val timeLine = if (config.showDateTime) formatTime(timestampMillis) else ""

        val locationLine = if (config.showLocation) {
            when (locationState) {
                is LocationState.Resolved -> {
                    when {
                        !locationState.address.isNullOrBlank() -> locationState.address
                        !config.showCoordinates -> locationState.coordinatesFormatted
                        else -> "Offline · GPS signal acquired"
                    }
                }
                is LocationState.Unavailable -> locationState.fallbackText
                is LocationState.Detecting -> "Detecting location…"
                is LocationState.PermissionRequired -> null
                LocationState.Idle -> null
            }
        } else {
            null
        }

        val coordinatesLine = if (config.showCoordinates && locationState is LocationState.Resolved) {
            locationState.coordinatesFormatted
        } else {
            null
        }

        val trimmedMemo = memo.trim()
        val memoLine = if (config.showMemo && trimmedMemo.isNotEmpty()) trimmedMemo else null

        return StampContent(
            dateLine = dateLine,
            timeLine = timeLine,
            locationLine = locationLine,
            coordinatesLine = coordinatesLine,
            memoLine = memoLine,
            style = config.style,
        )
    }
}
