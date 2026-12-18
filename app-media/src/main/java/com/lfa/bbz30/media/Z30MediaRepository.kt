package com.lfa.bbz30.media

import android.content.ContentUris
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Z30MediaRepository {

    private const val MAX_LOCAL_ITEMS_PER_TYPE = 24

    suspend fun scanLibrary(context: Context): Z30MediaLibrary = withContext(Dispatchers.IO) {
        val localAudio = runCatching { scanLocalAudio(context) }.getOrDefault(emptyList())
        val localPhotos = runCatching { scanLocalPhotos(context) }.getOrDefault(emptyList())
        val localVideos = runCatching { scanLocalVideos(context) }.getOrDefault(emptyList())

        Z30MediaLibrary(
            tracks = localAudio + demoTracks(),
            photos = localPhotos + demoPhotos(),
            videos = localVideos + demoVideos(),
            localAudioCount = localAudio.size,
            localPhotoCount = localPhotos.size,
            localVideoCount = localVideos.size
        )
    }

    fun initialDemoLibrary(): Z30MediaLibrary = Z30MediaLibrary(
        tracks = demoTracks(),
        photos = demoPhotos(),
        videos = demoVideos()
    )

    suspend fun loadSafeImageBitmap(
        context: Context,
        uri: Uri,
        targetSizePx: Int
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                return@withContext null
            }

            var sampleSize = 1
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxDim / sampleSize > targetSizePx * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
            bitmap?.asImageBitmap()
        } catch (_: SecurityException) {
            null
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun scanLocalAudio(context: Context): List<MusicTrack> {
        val results = mutableListOf<MusicTrack>()
        val styles = AlbumArtStyle.entries
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

                while (cursor.moveToNext() && results.size < MAX_LOCAL_ITEMS_PER_TYPE) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Audio Track"
                    val rawArtist = cursor.getString(artistCol)
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Local Artist" else rawArtist
                    val rawAlbum = cursor.getString(albumCol)
                    val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") "Device Storage" else rawAlbum
                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(1000L)
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

                    results += MusicTrack(
                        id = "local_audio_$id",
                        title = title,
                        artist = artist,
                        album = album,
                        durationSec = (durationMs / 1000L).toInt().coerceAtLeast(1),
                        formatBadge = "LOCAL",
                        artStyle = styles[results.size % styles.size],
                        contentUri = uri,
                        isLocal = true
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }

        return results
    }

    private fun scanLocalPhotos(context: Context): List<PhotoItem> {
        val results = mutableListOf<PhotoItem>()
        val scenes = PhotoSceneStyle.entries
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME
        )
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.US)

        try {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val widthCol = cursor.getColumnIndex(MediaStore.Images.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Images.Media.HEIGHT)
                val dateCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                val bucketCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)

                while (cursor.moveToNext() && results.size < MAX_LOCAL_ITEMS_PER_TYPE) {
                    val id = cursor.getLong(idCol)
                    val rawName = cursor.getString(nameCol)?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                        ?: "IMG_$id"
                    val width = if (widthCol >= 0) cursor.getInt(widthCol) else 0
                    val height = if (heightCol >= 0) cursor.getInt(heightCol) else 0
                    val res = if (width > 0 && height > 0) "${width}×${height}" else "Device Image"
                    val dateSec = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                    val dateStr = if (dateSec > 0L) dateFormat.format(Date(dateSec * 1000L)) else "Device"
                    val bucket = if (bucketCol >= 0) cursor.getString(bucketCol).orEmpty() else ""
                    val album = if (bucket.contains("arch", ignoreCase = true)) {
                        PhotoAlbumFilter.ARCHITECTURE
                    } else {
                        PhotoAlbumFilter.CAMERA
                    }
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)

                    results += PhotoItem(
                        id = "local_photo_$id",
                        title = rawName,
                        album = album,
                        resolution = res,
                        dateLabel = dateStr,
                        cameraSpec = if (bucket.isNotBlank()) "Folder: $bucket" else "Local MediaStore",
                        location = "Device Storage",
                        sceneStyle = scenes[results.size % scenes.size],
                        defaultFavorite = false,
                        contentUri = uri,
                        isLocal = true
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }

        return results
    }

    private fun scanLocalVideos(context: Context): List<VideoItem> {
        val results = mutableListOf<VideoItem>()
        val scenes = VideoSceneStyle.entries
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.US)

        try {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)

                while (cursor.moveToNext() && results.size < MAX_LOCAL_ITEMS_PER_TYPE) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Video Clip"
                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(1000L)
                    val height = if (heightCol >= 0) cursor.getInt(heightCol) else 0
                    val width = if (widthCol >= 0) cursor.getInt(widthCol) else 0
                    val shortEdge = minOf(width, height).takeIf { it > 0 } ?: maxOf(width, height)
                    val resTag = when {
                        shortEdge >= 1080 -> "1080p HD"
                        shortEdge >= 720 -> "720p"
                        else -> "720p"
                    }
                    val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                    val sizeMb = if (sizeBytes > 0L) String.format(Locale.US, "%.1f MB", sizeBytes / (1024f * 1024f)) else "Local"
                    val dateSec = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                    val dateStr = if (dateSec > 0L) dateFormat.format(Date(dateSec * 1000L)) else "Device"
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)

                    results += VideoItem(
                        id = "local_video_$id",
                        title = title,
                        subtitle = "Local MediaStore Video",
                        durationSec = (durationMs / 1000L).toInt().coerceAtLeast(1),
                        resolutionTag = resTag,
                        fpsLabel = "30fps",
                        sizeLabel = sizeMb,
                        dateLabel = dateStr,
                        sceneStyle = scenes[results.size % scenes.size],
                        contentUri = uri,
                        isLocal = true
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }

        return results
    }

    private fun demoTracks(): List<MusicTrack> = listOf(
        MusicTrack(
            id = "demo_track_1",
            title = "Midnight Telemetry",
            artist = "Kestrel Audio",
            album = "AMOLED Sessions",
            durationSec = 248,
            formatBadge = "FLAC 24-bit",
            artStyle = AlbumArtStyle.SYNTH_HORIZON
        ),
        MusicTrack(
            id = "demo_track_2",
            title = "Waterloo Rain (Club Mix)",
            artist = "Northline Collective",
            album = "Glass & Graphite",
            durationSec = 214,
            formatBadge = "320 kbps",
            artStyle = AlbumArtStyle.WATERLOO_NOCTURNE
        ),
        MusicTrack(
            id = "demo_track_3",
            title = "Refraction Protocol",
            artist = "Vektor Nine",
            album = "Prismatic Shift",
            durationSec = 197,
            formatBadge = "FLAC 16-bit",
            artStyle = AlbumArtStyle.AMOLED_PRISM
        ),
        MusicTrack(
            id = "demo_track_4",
            title = "Cobalt Groove 10.3",
            artist = "Elias Mercer",
            album = "Analog Precision",
            durationSec = 263,
            formatBadge = "320 kbps",
            artStyle = AlbumArtStyle.COBALT_VINYL
        ),
        MusicTrack(
            id = "demo_track_5",
            title = "Brutalist Echoes",
            artist = "Monolith Acoustic",
            album = "Concrete Acoustics",
            durationSec = 231,
            formatBadge = "FLAC 24-bit",
            artStyle = AlbumArtStyle.MONO_ARCHITECTURE
        ),
        MusicTrack(
            id = "demo_track_6",
            title = "Substation Pulse",
            artist = "Sora & Kade",
            album = "Industrial Grid",
            durationSec = 186,
            formatBadge = "AAC 256",
            artStyle = AlbumArtStyle.INDUSTRIAL_GRID
        ),
        MusicTrack(
            id = "demo_track_7",
            title = "Corona Drift",
            artist = "Helios Transit",
            album = "Solar Eclipse EP",
            durationSec = 279,
            formatBadge = "FLAC 16-bit",
            artStyle = AlbumArtStyle.SOLAR_ECLIPSE
        ),
        MusicTrack(
            id = "demo_track_8",
            title = "Carrier Signal",
            artist = "Oscillator Lab",
            album = "Stereo Bus",
            durationSec = 205,
            formatBadge = "320 kbps",
            artStyle = AlbumArtStyle.CYAN_WAVEFORM
        )
    )

    private fun demoPhotos(): List<PhotoItem> = listOf(
        PhotoItem(
            id = "demo_photo_1",
            title = "Glass Curtain Tower",
            album = PhotoAlbumFilter.ARCHITECTURE,
            resolution = "3264×2448",
            dateLabel = "Oct 18, 2026",
            cameraSpec = "8MP f/2.0 • ISO 100 • 1/240s",
            location = "Toronto Financial District",
            sceneStyle = PhotoSceneStyle.GLASS_TOWER_DUSK,
            defaultFavorite = true
        ),
        PhotoItem(
            id = "demo_photo_2",
            title = "Harbor Span in Fog",
            album = PhotoAlbumFilter.CAMERA,
            resolution = "3264×2448",
            dateLabel = "Oct 16, 2026",
            cameraSpec = "8MP f/2.0 • ISO 200 • 1/120s",
            location = "Pacific Strait",
            sceneStyle = PhotoSceneStyle.SUSPENSION_BRIDGE_FOG,
            defaultFavorite = true
        ),
        PhotoItem(
            id = "demo_photo_3",
            title = "Blue Ridge Dawn",
            album = PhotoAlbumFilter.CAMERA,
            resolution = "3264×2448",
            dateLabel = "Oct 14, 2026",
            cameraSpec = "8MP f/2.0 • ISO 80 • 1/500s",
            location = "Cascade Pass",
            sceneStyle = PhotoSceneStyle.MOUNTAIN_RIDGE_BLUE,
            defaultFavorite = false
        ),
        PhotoItem(
            id = "demo_photo_4",
            title = "Concrete Vault Atrium",
            album = PhotoAlbumFilter.ARCHITECTURE,
            resolution = "3264×2448",
            dateLabel = "Oct 12, 2026",
            cameraSpec = "8MP f/2.0 • ISO 160 • 1/60s",
            location = "Zurich Kunsthalle",
            sceneStyle = PhotoSceneStyle.BRUTALIST_ATRIUM,
            defaultFavorite = true
        ),
        PhotoItem(
            id = "demo_photo_5",
            title = "Rainy Transit Avenue",
            album = PhotoAlbumFilter.CAMERA,
            resolution = "3264×2448",
            dateLabel = "Oct 11, 2026",
            cameraSpec = "8MP f/2.0 • ISO 640 • 1/30s",
            location = "Shinjuku West",
            sceneStyle = PhotoSceneStyle.NEON_RAIN_STREET,
            defaultFavorite = false
        ),
        PhotoItem(
            id = "demo_photo_6",
            title = "Twilight Erg Ridges",
            album = PhotoAlbumFilter.CAMERA,
            resolution = "3264×2448",
            dateLabel = "Oct 09, 2026",
            cameraSpec = "8MP f/2.0 • ISO 100 • 1/320s",
            location = "Atacama High Plateau",
            sceneStyle = PhotoSceneStyle.DESERT_DUNES_TWILIGHT,
            defaultFavorite = false
        ),
        PhotoItem(
            id = "demo_photo_7",
            title = "North Point Beacon",
            album = PhotoAlbumFilter.CAMERA,
            resolution = "3264×2448",
            dateLabel = "Oct 07, 2026",
            cameraSpec = "8MP f/2.0 • ISO 400 • 1/45s",
            location = "Nova Scotia Coast",
            sceneStyle = PhotoSceneStyle.COASTAL_LIGHTHOUSE,
            defaultFavorite = true
        ),
        PhotoItem(
            id = "demo_photo_8",
            title = "Metro Tunnel Symmetry",
            album = PhotoAlbumFilter.ARCHITECTURE,
            resolution = "3264×2448",
            dateLabel = "Oct 05, 2026",
            cameraSpec = "8MP f/2.0 • ISO 320 • 1/50s",
            location = "Stockholm Line 11",
            sceneStyle = PhotoSceneStyle.SUBWAY_SYMMETRY,
            defaultFavorite = false
        ),
        PhotoItem(
            id = "demo_photo_9",
            title = "Boreal Fjord Curtain",
            album = PhotoAlbumFilter.CAMERA,
            resolution = "3264×2448",
            dateLabel = "Oct 03, 2026",
            cameraSpec = "8MP f/2.0 • ISO 800 • 1/15s",
            location = "Tromsø Basin",
            sceneStyle = PhotoSceneStyle.AURORA_FJORD,
            defaultFavorite = true
        ),
        PhotoItem(
            id = "demo_photo_10",
            title = "Helix Cantilever",
            album = PhotoAlbumFilter.ARCHITECTURE,
            resolution = "3264×2448",
            dateLabel = "Oct 01, 2026",
            cameraSpec = "8MP f/2.0 • ISO 125 • 1/100s",
            location = "Copenhagen Pavilion",
            sceneStyle = PhotoSceneStyle.SPIRAL_STAIRCASE,
            defaultFavorite = false
        ),
        PhotoItem(
            id = "demo_photo_11",
            title = "AMOLED Skyline Reflection",
            album = PhotoAlbumFilter.ARCHITECTURE,
            resolution = "3264×2448",
            dateLabel = "Sep 28, 2026",
            cameraSpec = "8MP f/2.0 • ISO 500 • 1/25s",
            location = "Lake Ontario Waterfront",
            sceneStyle = PhotoSceneStyle.CITY_SKYLINE_NIGHT,
            defaultFavorite = false
        ),
        PhotoItem(
            id = "demo_photo_12",
            title = "Geodesic Dome Deck",
            album = PhotoAlbumFilter.ARCHITECTURE,
            resolution = "3264×2448",
            dateLabel = "Sep 25, 2026",
            cameraSpec = "8MP f/2.0 • ISO 100 • 1/400s",
            location = "Mauna Kea Ridge",
            sceneStyle = PhotoSceneStyle.SOLAR_OBSERVATORY,
            defaultFavorite = false
        )
    )

    private fun demoVideos(): List<VideoItem> = listOf(
        VideoItem(
            id = "demo_video_1",
            title = "Midnight Expressway Run",
            subtitle = "Low-light 1080p urban drive capture",
            durationSec = 164,
            resolutionTag = "1080p HD",
            fpsLabel = "60fps",
            sizeLabel = "142 MB",
            dateLabel = "Oct 19, 2026",
            sceneStyle = VideoSceneStyle.NIGHT_DRIVE_EXPRESSWAY
        ),
        VideoItem(
            id = "demo_video_2",
            title = "Atrium Steel & Light Study",
            subtitle = "Architectural gimbal walkthrough",
            durationSec = 118,
            resolutionTag = "1080p HD",
            fpsLabel = "30fps",
            sizeLabel = "96 MB",
            dateLabel = "Oct 15, 2026",
            sceneStyle = VideoSceneStyle.ARCHITECTURAL_WALKTHROUGH
        ),
        VideoItem(
            id = "demo_video_3",
            title = "Glacier Ridge Aerial Sweep",
            subtitle = "High-contrast AMOLED color test reel",
            durationSec = 205,
            resolutionTag = "1080p HD",
            fpsLabel = "60fps",
            sizeLabel = "188 MB",
            dateLabel = "Oct 11, 2026",
            sceneStyle = VideoSceneStyle.ALPINE_DRONE_SWEEP
        ),
        VideoItem(
            id = "demo_video_4",
            title = "Modular Synth Live Take",
            subtitle = "Stereo audio bus & oscilloscope capture",
            durationSec = 242,
            resolutionTag = "720p",
            fpsLabel = "30fps",
            sizeLabel = "74 MB",
            dateLabel = "Oct 08, 2026",
            sceneStyle = VideoSceneStyle.STUDIO_SYNTH_SESSION
        ),
        VideoItem(
            id = "demo_video_5",
            title = "Container Port Dusk Timelapse",
            subtitle = "Interval 4s • Waterfront crane sweep",
            durationSec = 94,
            resolutionTag = "1080p HD",
            fpsLabel = "30fps",
            sizeLabel = "68 MB",
            dateLabel = "Oct 04, 2026",
            sceneStyle = VideoSceneStyle.HARBOR_TIMELAPSE
        ),
        VideoItem(
            id = "demo_video_6",
            title = "Industrial Design Briefing",
            subtitle = "Keynote stage lighting & showcase",
            durationSec = 312,
            resolutionTag = "720p",
            fpsLabel = "30fps",
            sizeLabel = "112 MB",
            dateLabel = "Sep 29, 2026",
            sceneStyle = VideoSceneStyle.TECH_KEYNOTE_STAGE
        )
    )
}
