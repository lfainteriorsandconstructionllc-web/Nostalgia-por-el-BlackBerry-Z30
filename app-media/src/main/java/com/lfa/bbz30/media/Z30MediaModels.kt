package com.lfa.bbz30.media

import android.net.Uri

enum class MediaTab(val label: String) {
    MUSIC("Music"),
    PHOTOS("Photos"),
    VIDEOS("Videos")
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class AlbumArtStyle {
    SYNTH_HORIZON,
    WATERLOO_NOCTURNE,
    AMOLED_PRISM,
    COBALT_VINYL,
    INDUSTRIAL_GRID,
    SOLAR_ECLIPSE,
    CYAN_WAVEFORM,
    MONO_ARCHITECTURE
}

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Int,
    val formatBadge: String,
    val artStyle: AlbumArtStyle,
    val contentUri: Uri? = null,
    val isLocal: Boolean = false
)

enum class PhotoAlbumFilter(val label: String) {
    ALL("All"),
    CAMERA("Camera"),
    ARCHITECTURE("Architecture"),
    FAVORITES("Favorites")
}

enum class PhotoSceneStyle {
    GLASS_TOWER_DUSK,
    SUSPENSION_BRIDGE_FOG,
    MOUNTAIN_RIDGE_BLUE,
    BRUTALIST_ATRIUM,
    NEON_RAIN_STREET,
    DESERT_DUNES_TWILIGHT,
    COASTAL_LIGHTHOUSE,
    SUBWAY_SYMMETRY,
    AURORA_FJORD,
    SPIRAL_STAIRCASE,
    CITY_SKYLINE_NIGHT,
    SOLAR_OBSERVATORY
}

data class PhotoItem(
    val id: String,
    val title: String,
    val album: PhotoAlbumFilter,
    val resolution: String,
    val dateLabel: String,
    val cameraSpec: String,
    val location: String,
    val sceneStyle: PhotoSceneStyle,
    val defaultFavorite: Boolean = false,
    val contentUri: Uri? = null,
    val isLocal: Boolean = false
)

enum class VideoSceneStyle {
    NIGHT_DRIVE_EXPRESSWAY,
    ARCHITECTURAL_WALKTHROUGH,
    ALPINE_DRONE_SWEEP,
    STUDIO_SYNTH_SESSION,
    HARBOR_TIMELAPSE,
    TECH_KEYNOTE_STAGE
}

data class VideoItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val durationSec: Int,
    val resolutionTag: String,
    val fpsLabel: String,
    val sizeLabel: String,
    val dateLabel: String,
    val sceneStyle: VideoSceneStyle,
    val contentUri: Uri? = null,
    val isLocal: Boolean = false
)

data class Z30MediaLibrary(
    val tracks: List<MusicTrack>,
    val photos: List<PhotoItem>,
    val videos: List<VideoItem>,
    val localAudioCount: Int = 0,
    val localPhotoCount: Int = 0,
    val localVideoCount: Int = 0
) {
    val totalLocalCount: Int
        get() = localAudioCount + localPhotoCount + localVideoCount
}

fun formatDurationSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hrs = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (hrs > 0) {
        "%d:%02d:%02d".format(hrs, mins, secs)
    } else {
        "%02d:%02d".format(mins, secs)
    }
}
