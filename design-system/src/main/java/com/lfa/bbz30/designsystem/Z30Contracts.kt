package com.lfa.bbz30.designsystem

import androidx.compose.ui.graphics.Color

/**
 * Complete unified Native Application Catalog bringing ALL 19 BlackBerry PlayBook
 * native applications (plus direct Z30 Phone Dialer) with PlayBook's exact vibrant
 * colors and 3D sculpted icon identities into the Launcher, Active Frames, and Universal Search.
 */
enum class Z30AppId(
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val inOfficesFolder: Boolean = false
) {
    HUB("Mensajes", "BlackBerry Hub & Correo", Color(0xFF00A8E8)),
    BROWSER("Navegador", "PlayBook WebKit & Portal", Color(0xFF1E7CC8)),
    CALENDAR("Calendario", "Agenda, Semana y Mes", Color(0xFF66B821)),
    CONTACTS_PHONE("Contactos", "Directorio y BBM", Color(0xFF1E7CC8)),
    PHONE("Teléfono", "Marcador y Llamadas", Color(0xFF239B56)),
    CALCULATOR("Calculadora", "Cinta PlayBook y Científica", Color(0xFF0C72A3), inOfficesFolder = true),
    CLOCK("Reloj", "Cronógrafo y Modo Noche", Color(0xFF00A8E8)),
    REMEMBER("GroovyNotes", "Cuaderno de Espiral", Color(0xFFF05A1A), inOfficesFolder = true),
    PICTURES("Imágenes", "Galería Fotográfica HD", Color(0xFF28B5F5)),
    MUSIC("Música", "Reproductor Estéreo", Color(0xFF00A8E8)),
    VIDEOS("Videos", "Cine y Clips 1080p", Color(0xFF1E7CC8)),
    VIDEO_CAMERA("Video Camera", "Grabadora HD PlayBook", Color(0xFF2ECC71)),
    BLACKBERRY_WORLD("BlackBerry World", "Catálogo PlayBook & Apps", Color(0xFF009CEB)),
    DOCS_TO_GO("Docs To Go", "Word, Sheet & Slideshow", Color(0xFFEB831C), inOfficesFolder = true),
    PRINT_TO_GO("Print To Go", "Impresión Inalámbrica PDF", Color(0xFF1CB5F5), inOfficesFolder = true),
    VOICE_NOTES("Notas de Voz", "Grabadora de Estudio", Color(0xFF7B8FA6)),
    WEATHER("Clima", "Pronóstico y Radar", Color(0xFFFFB81C)),
    BB_BRIDGE("BB Bridge", "Enlace PlayBook ↔ Z30", Color(0xFF1E7CC8)),
    FILE_MANAGER("Archivos", "Almacenamiento Local", Color(0xFF2497E3), inOfficesFolder = true),
    SETTINGS("Configuración", "Controles Acristalados", Color(0xFF8C9AA8))
}

data class Z30ActiveFrame(
    val appId: Z30AppId,
    val primaryLine: String,
    val secondaryLine: String,
    val badgeCount: Int = 0,
    val externalPackageName: String? = null,
    val externalActivityName: String? = null,
    val externalLabel: String? = null
) {
    val isExternalApp: Boolean
        get() = !externalPackageName.isNullOrBlank()

    val frameKey: String
        get() = if (isExternalApp) {
            "ext_${externalPackageName}_${externalActivityName.orEmpty()}"
        } else {
            "bb_${appId.name}"
        }

    val displayTitle: String
        get() = externalLabel?.takeIf { it.isNotBlank() } ?: appId.title
}

data class Z30HubPreviewItem(
    val id: String,
    val sender: String,
    val subject: String,
    val time: String,
    val unread: Boolean,
    val source: String
)
