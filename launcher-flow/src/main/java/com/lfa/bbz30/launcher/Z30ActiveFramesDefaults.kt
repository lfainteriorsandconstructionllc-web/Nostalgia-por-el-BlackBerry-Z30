package com.lfa.bbz30.launcher

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lfa.bbz30.designsystem.InstalledDeviceApp
import com.lfa.bbz30.designsystem.Z30ActiveFrame
import com.lfa.bbz30.designsystem.Z30AppId
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class Z30ClockReadout(
    val hourText: String,
    val minuteText: String,
    val amPm: String,
    val dateUpper: String,
    val watermarkDate: String,
    val shortDayNum: String,
    val shortMonthUpper: String
)

@Composable
internal fun rememberLiveClockReadout(): Z30ClockReadout {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val millisToNextSecond = 1000L - (nowMillis % 1000L)
            delay(millisToNextSecond.coerceIn(250L, 1000L))
        }
    }

    return remember(nowMillis / 15_000L) {
        val date = Date(nowMillis)
        val esLocale = Locale("es", "ES")
        val rawWatermark = SimpleDateFormat("EEE, MMM d", esLocale)
            .format(date)
            .replace(".", "")
            .lowercase(esLocale)
        Z30ClockReadout(
            hourText = SimpleDateFormat("HH", esLocale).format(date),
            minuteText = SimpleDateFormat("mm", esLocale).format(date),
            amPm = SimpleDateFormat("a", esLocale).format(date).uppercase(esLocale),
            dateUpper = SimpleDateFormat("EEEE, d MMM", esLocale).format(date).uppercase(esLocale),
            watermarkDate = rawWatermark,
            shortDayNum = SimpleDateFormat("d", esLocale).format(date),
            shortMonthUpper = SimpleDateFormat("MMM", esLocale).format(date).replace(".", "").uppercase(esLocale)
        )
    }
}

internal fun defaultZ30ActiveFrames(): List<Z30ActiveFrame> = listOf(
    Z30ActiveFrame(
        appId = Z30AppId.CALCULATOR,
        primaryLine = "Ans^(2)",
        secondaryLine = "65×2 = 130 • Cinta PlayBook"
    ),
    Z30ActiveFrame(
        appId = Z30AppId.REMEMBER,
        primaryLine = "Notas Z30 • Bienvenida",
        secondaryLine = "GroovyNotes • Espiral"
    ),
    Z30ActiveFrame(
        appId = Z30AppId.BROWSER,
        primaryLine = "PlayBook Portal",
        secondaryLine = "HTML5 WebKit • Speed Dial"
    ),
    Z30ActiveFrame(
        appId = Z30AppId.CALENDAR,
        primaryLine = "14:30 Revisión PlayBook",
        secondaryLine = "Agenda • Hoy"
    )
)

internal fun createLiveFrameFor(appId: Z30AppId, unreadHubCount: Int = 3): Z30ActiveFrame = when (appId) {
    Z30AppId.HUB -> Z30ActiveFrame(
        appId = Z30AppId.HUB,
        primaryLine = "$unreadHubCount mensajes nuevos",
        secondaryLine = "BlackBerry Hub • BBM • Correo",
        badgeCount = unreadHubCount
    )
    Z30AppId.BROWSER -> Z30ActiveFrame(
        appId = Z30AppId.BROWSER,
        primaryLine = "PlayBook Portal",
        secondaryLine = "WebKit HTML5 • Speed Dial"
    )
    Z30AppId.CALCULATOR -> Z30ActiveFrame(
        appId = Z30AppId.CALCULATOR,
        primaryLine = "Ans^(2)",
        secondaryLine = "65×2 = 130 • Cinta PlayBook"
    )
    Z30AppId.CLOCK -> Z30ActiveFrame(
        appId = Z30AppId.CLOCK,
        primaryLine = "10:08",
        secondaryLine = "Modo Noche • Alarma 07:00"
    )
    Z30AppId.CALENDAR -> Z30ActiveFrame(
        appId = Z30AppId.CALENDAR,
        primaryLine = "14:30 Revisión PlayBook",
        secondaryLine = "Sala QNX • Hoy"
    )
    Z30AppId.REMEMBER -> Z30ActiveFrame(
        appId = Z30AppId.REMEMBER,
        primaryLine = "Notas Z30 • Bienvenida",
        secondaryLine = "GroovyNotes • 6 notas"
    )
    Z30AppId.VOICE_NOTES -> Z30ActiveFrame(
        appId = Z30AppId.VOICE_NOTES,
        primaryLine = "REC 00:18 Estudio",
        secondaryLine = "Notas de Voz PlayBook"
    )
    Z30AppId.FILE_MANAGER -> Z30ActiveFrame(
        appId = Z30AppId.FILE_MANAGER,
        primaryLine = "42.8 GB Libres",
        secondaryLine = "/accounts/1000/shared"
    )
    Z30AppId.DOCS_TO_GO -> Z30ActiveFrame(
        appId = Z30AppId.DOCS_TO_GO,
        primaryLine = "Word & Sheet To Go",
        secondaryLine = "Propuesta_PlayBook.docx"
    )
    Z30AppId.PRINT_TO_GO -> Z30ActiveFrame(
        appId = Z30AppId.PRINT_TO_GO,
        primaryLine = "Factura_PlayBook.pdf",
        secondaryLine = "2 páginas • Wi-Fi Direct"
    )
    Z30AppId.CONTACTS_PHONE -> Z30ActiveFrame(
        appId = Z30AppId.CONTACTS_PHONE,
        primaryLine = "Alex Chen",
        secondaryLine = "BBM PIN: 28F9C410"
    )
    Z30AppId.PHONE -> Z30ActiveFrame(
        appId = Z30AppId.PHONE,
        primaryLine = "Marcador Directo HD",
        secondaryLine = "4G LTE Voz • Z30"
    )
    Z30AppId.PICTURES -> Z30ActiveFrame(
        appId = Z30AppId.PICTURES,
        primaryLine = "Álbum PlayBook HD",
        secondaryLine = "Fotografías • 1080p"
    )
    Z30AppId.MUSIC -> Z30ActiveFrame(
        appId = Z30AppId.MUSIC,
        primaryLine = "Midnight Skyline",
        secondaryLine = "Stereo • 02:14 / 04:08"
    )
    Z30AppId.VIDEOS -> Z30ActiveFrame(
        appId = Z30AppId.VIDEOS,
        primaryLine = "Stereo Playback 1080p",
        secondaryLine = "Cine PlayBook • HDMI"
    )
    Z30AppId.VIDEO_CAMERA -> Z30ActiveFrame(
        appId = Z30AppId.VIDEO_CAMERA,
        primaryLine = "1080p HD Camcorder",
        secondaryLine = "16:9 Estéreo • Listo"
    )
    Z30AppId.BLACKBERRY_WORLD -> Z30ActiveFrame(
        appId = Z30AppId.BLACKBERRY_WORLD,
        primaryLine = "19 Apps PlayBook",
        secondaryLine = "Catálogo Oficial Activo"
    )
    Z30AppId.WEATHER -> Z30ActiveFrame(
        appId = Z30AppId.WEATHER,
        primaryLine = "18°C Despejado",
        secondaryLine = "Waterloo • Pronóstico 5 días"
    )
    Z30AppId.BB_BRIDGE -> Z30ActiveFrame(
        appId = Z30AppId.BB_BRIDGE,
        primaryLine = "PlayBook ↔ BlackBerry Z30",
        secondaryLine = "Enlace Bluetooth Activo"
    )
    Z30AppId.SETTINGS -> Z30ActiveFrame(
        appId = Z30AppId.SETTINGS,
        primaryLine = "Acristalado PlayBook",
        secondaryLine = "Wi-Fi & BT • OS 2.1"
    )
}

internal fun createExternalLiveFrame(app: InstalledDeviceApp): Z30ActiveFrame {
    val timeNow = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    val categoryTag = when {
        app.isGoogle -> "Google • En ventana"
        app.isSamsung -> "Sistema • En ventana"
        else -> "Android • Activa $timeNow"
    }
    return Z30ActiveFrame(
        appId = Z30AppId.SETTINGS,
        primaryLine = app.label,
        secondaryLine = categoryTag,
        externalPackageName = app.packageName,
        externalActivityName = app.activityName,
        externalLabel = app.label
    )
}
