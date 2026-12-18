package com.lfa.bbz30.files

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.lfa.bbz30.designsystem.BB10Colors
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class FileManagerTab {
    BROWSE,
    SEARCH,
    INFO
}

enum class FileSortMode(val label: String) {
    NAME("Name"),
    SIZE("Size"),
    DATE("Date");

    fun next(): FileSortMode = when (this) {
        NAME -> SIZE
        SIZE -> DATE
        DATE -> NAME
    }
}

enum class FileNodeType(
    val displayName: String,
    val accentColor: Color
) {
    FOLDER("Directory", Color(0xFF00A8DF)),
    DOCUMENT("Document", Color(0xFF00A8DF)),
    IMAGE("Image", Color(0xFF2ECC71)),
    AUDIO("Audio", Color(0xFFF39C12)),
    VIDEO("Video", Color(0xFFE05A47)),
    ARCHIVE("Archive", Color(0xFF9B59B6)),
    CODE("Text / Code", Color(0xFF1ABC9C)),
    OTHER("File", Color(0xFF9AA3AB))
}

data class Z30FileNode(
    val id: String,
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val type: FileNodeType,
    val sizeBytes: Long,
    val modifiedAt: String,
    val modifiedEpochMs: Long,
    val children: List<Z30FileNode> = emptyList(),
    val textPreview: String? = null,
    val isRealLocalFile: Boolean = false,
    val realFile: File? = null
)

data class QuickCategoryTileData(
    val title: String,
    val targetPath: String,
    val icon: ImageVector,
    val accent: Color,
    val fileCount: Int,
    val totalBytes: Long,
    val capacityRatio: Float
)

data class SandboxStorageInfo(
    val filesDirPath: String,
    val usableBytes: Long,
    val totalBytes: Long,
    val realFileCount: Int,
    val readable: Boolean,
    val writable: Boolean = true
)

private val FileDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

fun inferFileType(name: String, isDir: Boolean): FileNodeType {
    if (isDir) return FileNodeType.FOLDER
    val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
    return when (ext) {
        "txt", "md", "pdf", "doc", "docx", "csv", "rtf", "xls", "xlsx" -> FileNodeType.DOCUMENT
        "png", "jpg", "jpeg", "webp", "bmp", "gif", "heic" -> FileNodeType.IMAGE
        "mp3", "flac", "ogg", "wav", "m4a", "aac" -> FileNodeType.AUDIO
        "mp4", "mkv", "mov", "avi", "webm" -> FileNodeType.VIDEO
        "zip", "tar", "gz", "7z", "rar", "bar", "apk" -> FileNodeType.ARCHIVE
        "json", "xml", "kt", "java", "py", "sh", "log", "ini", "yaml", "yml" -> FileNodeType.CODE
        else -> FileNodeType.OTHER
    }
}

fun Z30FileNode.iconVector(): ImageVector = when (type) {
    FileNodeType.FOLDER -> Icons.Filled.Folder
    FileNodeType.DOCUMENT -> Icons.Filled.Description
    FileNodeType.IMAGE -> Icons.Filled.Image
    FileNodeType.AUDIO -> Icons.Filled.MusicNote
    FileNodeType.VIDEO -> Icons.Filled.Movie
    FileNodeType.ARCHIVE -> Icons.Filled.FolderZip
    FileNodeType.CODE -> Icons.Filled.Code
    FileNodeType.OTHER -> Icons.AutoMirrored.Filled.InsertDriveFile
}

fun Z30FileNode.extensionLabel(): String {
    if (isDirectory) return "DIR"
    val ext = name.substringAfterLast('.', "")
    return if (ext.isBlank() || ext == name) "FILE" else ext.uppercase(Locale.US).take(5)
}

fun Z30FileNode.isTextPreviewable(): Boolean {
    if (isDirectory) return false
    val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
    return ext in setOf("txt", "md", "json", "csv", "log", "xml", "ini", "yaml", "yml", "kt", "sh")
}

fun readSafePreviewText(node: Z30FileNode): String? {
    if (node.textPreview != null) return node.textPreview
    val file = node.realFile ?: return null
    if (!node.isTextPreviewable()) return null
    return runCatching {
        if (!file.exists() || !file.canRead()) return@runCatching null
        val bytes = file.inputStream().use { input ->
            val buf = ByteArray(4096)
            val count = input.read(buf)
            if (count <= 0) ByteArray(0) else buf.copyOf(count)
        }
        val text = bytes.toString(Charsets.UTF_8)
        if (file.length() > 4096L) "$text\n\n--- [Preview truncated at 4 KB] ---" else text
    }.getOrNull()
}

fun formatFileSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

fun countFilesRecursive(node: Z30FileNode): Int {
    if (!node.isDirectory) return 1
    return node.children.sumOf { countFilesRecursive(it) }
}

fun sumSizeRecursive(node: Z30FileNode): Long {
    if (!node.isDirectory) return node.sizeBytes
    return node.children.sumOf { sumSizeRecursive(it) }
}

fun flattenFiles(node: Z30FileNode): List<Z30FileNode> {
    if (!node.isDirectory) return listOf(node)
    return node.children.flatMap { flattenFiles(it) }
}

fun findNodeByPath(root: Z30FileNode, targetPath: String): Z30FileNode? {
    if (root.path == targetPath) return root
    for (child in root.children) {
        if (child.isDirectory) {
            val found = findNodeByPath(child, targetPath)
            if (found != null) return found
        } else if (child.path == targetPath) {
            return child
        }
    }
    return null
}

fun parentPathOf(path: String): String? {
    val trimmed = path.trimEnd('/')
    if (trimmed == "/Device" || !trimmed.contains('/')) return null
    val idx = trimmed.lastIndexOf('/')
    if (idx <= 0) return null
    return trimmed.substring(0, idx)
}

fun buildQuickCategories(root: Z30FileNode): List<QuickCategoryTileData> {
    val totalUsed = sumSizeRecursive(root).coerceAtLeast(1L)

    fun tile(title: String, path: String, icon: ImageVector, accent: Color): QuickCategoryTileData {
        val node = findNodeByPath(root, path) ?: root
        val size = sumSizeRecursive(node)
        val count = countFilesRecursive(node)
        val ratio = (size.toFloat() / totalUsed.toFloat()).coerceIn(0.06f, 1f)
        return QuickCategoryTileData(
            title = title,
            targetPath = path,
            icon = icon,
            accent = accent,
            fileCount = count,
            totalBytes = size,
            capacityRatio = ratio
        )
    }

    return listOf(
        tile("Documents", "/Device/Documents", Icons.Filled.Description, BB10Colors.ElectricBlue),
        tile("Downloads", "/Device/Downloads", Icons.Filled.Download, Color(0xFF1ABC9C)),
        tile("Pictures", "/Device/Pictures", Icons.Filled.Image, BB10Colors.StatusGreen),
        tile("Music", "/Device/Music", Icons.Filled.MusicNote, BB10Colors.AmberAccent),
        tile("Videos", "/Device/Videos", Icons.Filled.Movie, Color(0xFFE05A47)),
        tile("Device Storage", "/Device", Icons.Filled.SdStorage, Color(0xFF8E99A8))
    )
}

fun inspectSandboxStorage(context: Context): SandboxStorageInfo {
    return runCatching {
        val dir = context.filesDir
        val files = dir.listFiles()?.size ?: 0
        SandboxStorageInfo(
            filesDirPath = dir.absolutePath,
            usableBytes = dir.usableSpace,
            totalBytes = dir.totalSpace.coerceAtLeast(1L),
            realFileCount = files,
            readable = dir.canRead(),
            writable = dir.canWrite()
        )
    }.getOrElse {
        SandboxStorageInfo(
            filesDirPath = "/data/user/0/app/files",
            usableBytes = 0L,
            totalBytes = 1L,
            realFileCount = 0,
            readable = false,
            writable = false
        )
    }
}

fun sanitizeLocalName(raw: String): String {
    return raw.trim()
        .replace("/", "_")
        .replace("\\", "_")
        .replace("..", "_")
        .filter { it >= ' ' }
        .trim()
}

private fun isInsideAppFilesDir(context: Context, file: File): Boolean = runCatching {
    val rootPath = context.filesDir.canonicalPath
    val targetPath = file.canonicalPath
    targetPath == rootPath || targetPath.startsWith("$rootPath${File.separator}")
}.getOrDefault(false)

fun createSandboxFolder(context: Context, parentDir: File, folderName: String): Result<File> = runCatching {
    val safeName = sanitizeLocalName(folderName)
    require(safeName.isNotEmpty()) { "Folder name cannot be empty" }
    require(isInsideAppFilesDir(context, parentDir)) { "Target directory outside App Sandbox" }
    val target = File(parentDir, safeName)
    require(isInsideAppFilesDir(context, target)) { "Invalid folder path" }
    if (target.exists()) throw IllegalStateException("A file or folder named \"$safeName\" already exists")
    if (!target.mkdirs()) throw IllegalStateException("Could not create folder \"$safeName\"")
    target
}

fun createSandboxTextFile(
    context: Context,
    parentDir: File,
    fileName: String,
    content: String
): Result<File> = runCatching {
    val cleaned = sanitizeLocalName(fileName)
    require(cleaned.isNotEmpty()) { "File name cannot be empty" }
    val finalName = if (cleaned.contains('.')) cleaned else "$cleaned.txt"
    require(isInsideAppFilesDir(context, parentDir)) { "Target directory outside App Sandbox" }
    val target = File(parentDir, finalName)
    require(isInsideAppFilesDir(context, target)) { "Invalid file path" }
    if (target.exists()) throw IllegalStateException("\"$finalName\" already exists")
    target.writeText(content, Charsets.UTF_8)
    target
}

fun updateSandboxTextFile(context: Context, file: File, content: String): Result<Unit> = runCatching {
    require(isInsideAppFilesDir(context, file) && file.isFile) { "Cannot write to this file" }
    file.writeText(content, Charsets.UTF_8)
}

fun renameSandboxNode(context: Context, target: File, newName: String): Result<File> = runCatching {
    val safeName = sanitizeLocalName(newName)
    require(safeName.isNotEmpty()) { "Name cannot be empty" }
    val rootCanonical = context.filesDir.canonicalPath
    require(isInsideAppFilesDir(context, target) && target.canonicalPath != rootCanonical) {
        "Cannot rename root sandbox directory"
    }
    val parent = target.parentFile ?: throw IllegalStateException("Missing parent folder")
    val destination = File(parent, safeName)
    require(isInsideAppFilesDir(context, destination)) { "Invalid destination path" }
    if (destination.exists() && destination.canonicalPath != target.canonicalPath) {
        throw IllegalStateException("\"$safeName\" already exists")
    }
    if (!target.renameTo(destination)) {
        throw IllegalStateException("Failed to rename to \"$safeName\"")
    }
    destination
}

fun deleteSandboxNode(context: Context, target: File): Result<Unit> = runCatching {
    val rootCanonical = context.filesDir.canonicalPath
    require(isInsideAppFilesDir(context, target) && target.canonicalPath != rootCanonical) {
        "Cannot delete root sandbox directory"
    }
    if (!target.deleteRecursively()) {
        throw IllegalStateException("Failed to delete \"${target.name}\"")
    }
}

private fun scanRealDirectorySafe(
    dir: File,
    virtualPath: String,
    depth: Int = 0
): List<Z30FileNode> {
    if (depth > 6) return emptyList()
    return runCatching {
        if (!dir.exists() || !dir.isDirectory || !dir.canRead()) return@runCatching emptyList()
        val entries = dir.listFiles()?.take(100) ?: return@runCatching emptyList()
        entries.map { file ->
            val childPath = "$virtualPath/${file.name}"
            val modMs = file.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis()
            val modStr = Instant.ofEpochMilli(modMs)
                .atZone(ZoneId.systemDefault())
                .format(FileDateFormatter)
            val isDir = file.isDirectory
            val children = if (isDir) scanRealDirectorySafe(file, childPath, depth + 1) else emptyList()
            Z30FileNode(
                id = "real-${file.absolutePath}",
                name = file.name,
                path = childPath,
                isDirectory = isDir,
                type = inferFileType(file.name, isDir),
                sizeBytes = if (isDir) children.sumOf { it.sizeBytes } else file.length().coerceAtLeast(0L),
                modifiedAt = modStr,
                modifiedEpochMs = modMs,
                children = children,
                isRealLocalFile = true,
                realFile = file
            )
        }
    }.getOrDefault(emptyList())
}

fun buildFileSystemRoot(context: Context): Z30FileNode {
    val nowMs = System.currentTimeMillis()
    val hourMs = 3_600_000L
    val dayMs = 86_400_000L

    fun vFile(
        parent: String,
        name: String,
        size: Long,
        hoursAgo: Long,
        preview: String? = null
    ): Z30FileNode {
        val epoch = nowMs - hoursAgo * hourMs
        val formatted = Instant.ofEpochMilli(epoch)
            .atZone(ZoneId.systemDefault())
            .format(FileDateFormatter)
        return Z30FileNode(
            id = "v-$parent/$name",
            name = name,
            path = "$parent/$name",
            isDirectory = false,
            type = inferFileType(name, false),
            sizeBytes = size,
            modifiedAt = formatted,
            modifiedEpochMs = epoch,
            textPreview = preview
        )
    }

    fun vDir(
        parent: String,
        name: String,
        hoursAgo: Long,
        children: List<Z30FileNode>
    ): Z30FileNode {
        val epoch = nowMs - hoursAgo * hourMs
        val formatted = Instant.ofEpochMilli(epoch)
            .atZone(ZoneId.systemDefault())
            .format(FileDateFormatter)
        return Z30FileNode(
            id = "d-$parent/$name",
            name = name,
            path = "$parent/$name",
            isDirectory = true,
            type = FileNodeType.FOLDER,
            sizeBytes = children.sumOf { it.sizeBytes },
            modifiedAt = formatted,
            modifiedEpochMs = epoch,
            children = children
        )
    }

    val workReports = vDir(
        parent = "/Device/Documents",
        name = "Work Reports",
        hoursAgo = 5,
        children = listOf(
            vFile(
                parent = "/Device/Documents/Work Reports",
                name = "Q4_Board_Brief.md",
                size = 18_420L,
                hoursAgo = 3,
                preview = """
                    # Q4 Executive Operations Brief
                    Date: December 2026
                    Author: Operations Architecture Team

                    ## Key Highlights
                    - Fleet uptime reached 99.94% across enterprise handsets.
                    - BB10 Hub unified latency cut by 31% after local cache tuning.
                    - Zero unplanned maintenance windows in Q4.

                    ## Action Items
                    1. Complete Q1 hardware procurement review by Friday.
                    2. Archive legacy audit logs to encrypted vault.
                    3. Finalize offline calendar sync regression suite.
                """.trimIndent()
            ),
            vFile(
                parent = "/Device/Documents/Work Reports",
                name = "Expense_Ledger_2026.csv",
                size = 94_110L,
                hoursAgo = 14,
                preview = """
                    date,department,vendor,amount_usd,status
                    2026-12-01,Engineering,AMOLED Lab Supplies,1240.00,APPROVED
                    2026-12-04,Operations,Cloud Archive Tier,485.50,APPROVED
                    2026-12-09,Travel,Regional Rail Pass,192.00,APPROVED
                    2026-12-14,Security,Hardware Key Tokens,860.00,PENDING
                """.trimIndent()
            ),
            vFile(
                parent = "/Device/Documents/Work Reports",
                name = "System_Architecture_v3.pdf",
                size = 2_480_120L,
                hoursAgo = 38
            )
        )
    )

    val documentsDir = vDir(
        parent = "/Device",
        name = "Documents",
        hoursAgo = 2,
        children = listOf(
            workReports,
            vFile(
                parent = "/Device/Documents",
                name = "BB10_Migration_Notes.txt",
                size = 6_240L,
                hoursAgo = 2,
                preview = """
                    BLACKBERRY Z30 — FIELD NOTES
                    ============================
                    - Display: 5.0" Super AMOLED (True Black #000000 canvas)
                    - Accent: Electric Blue #00A8DF
                    - Navigation: Bottom Cascades Action Bar + Swipe Flow

                    Checklist:
                    [x] Verify Calendar Month/Week/Agenda views
                    [x] Verify File Manager breadcrumb navigation
                    [x] Confirm safe read-only App Sandbox directory scan
                    [ ] Run full on-device thermal & battery trace
                """.trimIndent()
            ),
            vFile(
                parent = "/Device/Documents",
                name = "Server_Endpoints.json",
                size = 3_812L,
                hoursAgo = 9,
                preview = """
                    {
                      "environment": "enterprise-prod",
                      "imap": "imaps://mail.corp.local:993",
                      "smtp": "smtps://smtp.corp.local:465",
                      "caldav": "https://cal.corp.local/dav/v2",
                      "tls_min_version": "1.3"
                    }
                """.trimIndent()
            ),
            vFile(
                parent = "/Device/Documents",
                name = "NDA_Counterpart_Signed.pdf",
                size = 1_184_500L,
                hoursAgo = 52
            )
        )
    )

    val downloadsDir = vDir(
        parent = "/Device",
        name = "Downloads",
        hoursAgo = 6,
        children = listOf(
            vFile(
                parent = "/Device/Downloads",
                name = "Z30_Firmware_Changelog.txt",
                size = 12_910L,
                hoursAgo = 6,
                preview = """
                    BB10 OS 10.3.3 Industrial Build — Release Notes
                    -----------------------------------------------
                    * Improved AMOLED power efficiency in dark surfaces.
                    * Faster directory indexing in File Manager.
                    * Refined Cascades hairline dividers and touch targets.
                    * Security patch rollup included.
                """.trimIndent()
            ),
            vFile(
                parent = "/Device/Downloads",
                name = "Cascades_UI_Reference.pdf",
                size = 4_820_000L,
                hoursAgo = 22
            ),
            vFile(
                parent = "/Device/Downloads",
                name = "quarterly_assets_pack.zip",
                size = 38_420_000L,
                hoursAgo = 72
            ),
            vFile(
                parent = "/Device/Downloads",
                name = "release_checklist.md",
                size = 4_120L,
                hoursAgo = 18,
                preview = """
                    # Release Verification Checklist
                    - Zero Material 3 pastel surfaces
                    - Sharp 1dp dividers (#2A2A2F)
                    - Verified offline state persistence
                    - Passed Gradle assembleDebug with 0 errors
                """.trimIndent()
            )
        )
    )

    val cameraDir = vDir(
        parent = "/Device/Pictures",
        name = "Camera",
        hoursAgo = 10,
        children = listOf(
            vFile("/Device/Pictures/Camera", "IMG_20261215_091422.jpg", 3_640_000L, 10),
            vFile("/Device/Pictures/Camera", "IMG_20261214_174508.jpg", 4_120_000L, 31),
            vFile("/Device/Pictures/Camera", "IMG_20261211_120319.jpg", 2_980_000L, 96)
        )
    )

    val picturesDir = vDir(
        parent = "/Device",
        name = "Pictures",
        hoursAgo = 8,
        children = listOf(
            cameraDir,
            vFile("/Device/Pictures", "Z30_Carbon_Mesh_Wallpaper.png", 1_940_000L, 8),
            vFile("/Device/Pictures", "Waterloo_Skyline_AMOLED.png", 5_410_000L, 45),
            vFile("/Device/Pictures", "Whiteboard_Sprint_Notes.jpg", 2_260_000L, 64)
        )
    )

    val musicDir = vDir(
        parent = "/Device",
        name = "Music",
        hoursAgo = 20,
        children = listOf(
            vFile("/Device/Music", "Midnight_Analog_Session.flac", 32_500_000L, 20),
            vFile("/Device/Music", "Deep_Work_Focus_Mix.mp3", 14_800_000L, 40),
            vFile("/Device/Music", "BB10_Spirit_Alert.ogg", 412_000L, 110),
            vFile("/Device/Music", "Keynote_Recording_Dec.m4a", 19_200_000L, 80)
        )
    )

    val videosDir = vDir(
        parent = "/Device",
        name = "Videos",
        hoursAgo = 26,
        children = listOf(
            vFile("/Device/Videos", "BB10_Cascades_Demo_1080p.mp4", 184_500_000L, 26),
            vFile("/Device/Videos", "Z30_Gesture_Flow_Demo.mp4", 92_100_000L, 62),
            vFile("/Device/Videos", "Architecture_Walkthrough.mkv", 248_000_000L, 140)
        )
    )

    // Real writable app-internal files directory (My Files / App Sandbox)
    val sandboxChildren = scanRealDirectorySafe(context.filesDir, "/Device/App Sandbox")

    val appSandboxDir = Z30FileNode(
        id = "d-/Device/App Sandbox",
        name = "App Sandbox",
        path = "/Device/App Sandbox",
        isDirectory = true,
        type = FileNodeType.FOLDER,
        sizeBytes = sandboxChildren.sumOf { it.sizeBytes },
        modifiedAt = Instant.ofEpochMilli(
            context.filesDir.lastModified().takeIf { it > 0L } ?: (nowMs - hourMs)
        )
            .atZone(ZoneId.systemDefault())
            .format(FileDateFormatter),
        modifiedEpochMs = context.filesDir.lastModified().takeIf { it > 0L } ?: (nowMs - hourMs),
        children = sandboxChildren,
        isRealLocalFile = true,
        realFile = context.filesDir
    )

    val topLevel = listOf(
        documentsDir,
        downloadsDir,
        picturesDir,
        musicDir,
        videosDir,
        appSandboxDir
    )

    return Z30FileNode(
        id = "root-device",
        name = "Device",
        path = "/Device",
        isDirectory = true,
        type = FileNodeType.FOLDER,
        sizeBytes = topLevel.sumOf { it.sizeBytes },
        modifiedAt = Instant.ofEpochMilli(nowMs)
            .atZone(ZoneId.systemDefault())
            .format(FileDateFormatter),
        modifiedEpochMs = nowMs,
        children = topLevel
    )
}
