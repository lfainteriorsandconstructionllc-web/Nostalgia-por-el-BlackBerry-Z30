package com.lfa.bbz30.browser

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbz30.designsystem.BB10Divider
import com.lfa.bbz30.designsystem.PlayBookColors
import com.lfa.bbz30.designsystem.PlayBookNativeIcon
import com.lfa.bbz30.designsystem.PlayBookNativeIconId
import com.lfa.bbz30.designsystem.Z30AppId
import com.lfa.bbz30.designsystem.Z30BespokeIcon
import com.lfa.bbz30.designsystem.Z30StockWallpaper
import com.lfa.bbz30.designsystem.Z30WallpaperStyle
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
private fun PlayBookGlassAppHeader(
    iconId: PlayBookNativeIconId,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xCC2C3748), Color(0xE0131922))
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.32f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x661C2532))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            PlayBookNativeIcon(iconId = iconId, size = 30.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = PlayBookColors.TextBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = PlayBookColors.TextSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailing != null) {
                trailing()
            }
        }
        BB10Divider(color = Color.White.copy(alpha = 0.22f))
    }
}

// =========================================================================
// 1. PLAYBOOK WEATHER (CLIMA ACRISTALADO)
// =========================================================================
private data class PlayBookCityForecast(
    val city: String,
    val country: String,
    val tempC: Int,
    val condition: String,
    val highC: Int,
    val lowC: Int,
    val humidity: String,
    val wind: String,
    val days: List<Triple<String, String, String>>
)

@Composable
fun PlayBookWeatherScreen(onBack: () -> Unit) {
    val cities = remember {
        listOf(
            PlayBookCityForecast(
                city = "Waterloo",
                country = "Ontario • Sede BlackBerry",
                tempC = 18,
                condition = "Cielo Claro y Fresco",
                highC = 21,
                lowC = 11,
                humidity = "52%",
                wind = "14 km/h NO",
                days = listOf(
                    Triple("VIE", "Claro", "21° / 11°"),
                    Triple("SÁB", "Nubes dispersas", "19° / 9°"),
                    Triple("DOM", "Soleado", "22° / 12°"),
                    Triple("LUN", "Fresco", "17° / 8°"),
                    Triple("MAR", "Despejado", "20° / 10°")
                )
            ),
            PlayBookCityForecast(
                city = "Toronto",
                country = "Canadá • Lago Ontario",
                tempC = 19,
                condition = "Soleado con Brisa",
                highC = 22,
                lowC = 12,
                humidity = "56%",
                wind = "16 km/h E",
                days = listOf(
                    Triple("VIE", "Soleado", "22° / 12°"),
                    Triple("SÁB", "Parcial Nublado", "20° / 11°"),
                    Triple("DOM", "Despejado", "23° / 13°"),
                    Triple("LUN", "Nubes altas", "18° / 10°"),
                    Triple("MAR", "Soleado", "21° / 12°")
                )
            ),
            PlayBookCityForecast(
                city = "Madrid",
                country = "España • Estación Central",
                tempC = 22,
                condition = "Despejado Luminoso",
                highC = 24,
                lowC = 12,
                humidity = "41%",
                wind = "11 km/h SO",
                days = listOf(
                    Triple("VIE", "Soleado", "24° / 12°"),
                    Triple("SÁB", "Despejado", "25° / 13°"),
                    Triple("DOM", "Nubes altas", "23° / 11°"),
                    Triple("LUN", "Soleado", "24° / 12°"),
                    Triple("MAR", "Cálido", "26° / 14°")
                )
            )
        )
    }
    var selectedIdx by remember { mutableIntStateOf(0) }
    val active = cities[selectedIdx]

    Box(modifier = Modifier.fillMaxSize()) {
        Z30StockWallpaper(style = Z30WallpaperStyle.PLAYBOOK_CLASSIC_BLUE)
        Column(modifier = Modifier.fillMaxSize()) {
            PlayBookGlassAppHeader(
                iconId = PlayBookNativeIconId.WEATHER,
                title = "PlayBook Clima",
                subtitle = "AccuWeather • Ventana Acristalada",
                onBack = onBack
            )

            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                val isWideHorizontal = maxWidth >= 580.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        cities.forEachIndexed { idx, item ->
                            val sel = idx == selectedIdx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (sel) Color(0x9900A8E8) else Color(0x8A172130)
                                    )
                                    .border(
                                        1.dp,
                                        if (sel) Color.White else Color.White.copy(alpha = 0.28f),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable { selectedIdx = idx }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = item.city,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    val heroCard: @Composable (Modifier) -> Unit = { mod ->
                        Column(
                            modifier = mod
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xA629384D), Color(0xC2111824))
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(10.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = active.city.uppercase(Locale.ROOT),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = active.country,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFFBDE6FF)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "${active.tempC}°C",
                                        fontSize = 52.sp,
                                        fontWeight = FontWeight.Light,
                                        color = Color.White
                                    )
                                    Text(
                                        text = active.condition,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFFFD56B)
                                    )
                                }
                                PlayBookNativeIcon(iconId = PlayBookNativeIconId.WEATHER, size = 84.dp)
                            }

                            BB10Divider(color = Color.White.copy(alpha = 0.20f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Máx/Mín: ${active.highC}° / ${active.lowC}°", fontSize = 12.sp, color = Color.White)
                                Text("Humedad: ${active.humidity}", fontSize = 12.sp, color = Color(0xFFD0E8FF))
                                Text("Viento: ${active.wind}", fontSize = 12.sp, color = Color(0xFFD0E8FF))
                            }
                        }
                    }

                    val forecastCard: @Composable (Modifier) -> Unit = { mod ->
                        Column(
                            modifier = mod
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xAD141C28))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "PRONÓSTICO EXTENDIDO DE 5 DÍAS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = PlayBookColors.PlayBookCyan
                            )
                            active.days.forEach { (day, desc, range) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0x55243144))
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(day, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.width(44.dp))
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (desc.contains("Nub", ignoreCase = true) || desc.contains("Chub", ignoreCase = true)) Icons.Filled.Cloud else Icons.Filled.WbSunny,
                                            contentDescription = null,
                                            tint = Color(0xFFFFCA4B),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(desc, fontSize = 12.5.sp, color = Color(0xFFE4EFFA))
                                    }
                                    Text(range, fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = PlayBookColors.PlayBookCyan)
                                }
                            }
                        }
                    }

                    if (isWideHorizontal) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            heroCard(Modifier.weight(0.46f))
                            forecastCard(Modifier.weight(0.54f))
                        }
                    } else {
                        heroCard(Modifier.fillMaxWidth())
                        forecastCard(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. PLAYBOOK DOCUMENTS TO GO (WORD / SHEET / SLIDESHOW TO GO)
// =========================================================================
private enum class DocsSuiteTab(val title: String, val accent: Color) {
    WORD("Word To Go", Color(0xFF1E7CC8)),
    SHEET("Sheet To Go", Color(0xFF2B9E28)),
    SLIDES("Slideshow To Go", Color(0xFFE0640E))
}

@Composable
fun PlayBookDocsToGoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(DocsSuiteTab.WORD) }
    var docTitle by remember { mutableStateOf("Propuesta_Ejecutiva_PlayBook.docx") }
    var docBody by remember {
        mutableStateOf(
            "BLACKBERRY PLAYBOOK SUITE — INFORME EJECUTIVO\n\n" +
                "1. Arquitectura unificada con acabado transparente acristalado y los 19 iconos 3D nativos de PlayBook.\n" +
                "2. Calculadora PlayBook de doble panel con cinta amarilla dentada y motor científico.\n" +
                "3. Sincronización instantánea con BlackBerry Hub, GroovyNotes y Navegador WebKit."
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperOffWhite)
    ) {
        PlayBookGlassAppHeader(
            iconId = PlayBookNativeIconId.DOCS_TO_GO,
            title = "Documents To Go",
            subtitle = activeTab.title,
            onBack = onBack,
            trailing = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(activeTab.accent)
                        .clickable {
                            Toast.makeText(context, "Guardado en Documentos PlayBook", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text("Guardar", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        )

        // Brushed Silver Suite Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom))
                )
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DocsSuiteTab.entries.forEach { tab ->
                val sel = tab == activeTab
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (sel) tab.accent else PlayBookColors.PaperWhite)
                        .border(1.dp, if (sel) tab.accent else PlayBookColors.LightBorder, RoundedCornerShape(5.dp))
                        .clickable { activeTab = tab }
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = when (tab) {
                            DocsSuiteTab.WORD -> Icons.Filled.Description
                            DocsSuiteTab.SHEET -> Icons.Filled.GridOn
                            DocsSuiteTab.SLIDES -> Icons.Filled.Slideshow
                        },
                        contentDescription = null,
                        tint = if (sel) Color.White else tab.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = tab.title.substringBefore(" "),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (sel) Color.White else PlayBookColors.InkPrimary,
                        maxLines = 1
                    )
                }
            }
        }
        BB10Divider(color = PlayBookColors.LightBorder)

        when (activeTab) {
            DocsSuiteTab.WORD -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(6.dp))
                        .padding(14.dp)
                ) {
                    BasicTextField(
                        value = docTitle,
                        onValueChange = { docTitle = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlayBookColors.PlayBookRoyalBlue
                        ),
                        cursorBrush = SolidColor(PlayBookColors.PlayBookRoyalBlue),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    BB10Divider(color = PlayBookColors.LightBorder)
                    Spacer(modifier = Modifier.height(10.dp))
                    BasicTextField(
                        value = docBody,
                        onValueChange = { docBody = it },
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = PlayBookColors.InkPrimary
                        ),
                        cursorBrush = SolidColor(PlayBookColors.PlayBookRoyalBlue),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            DocsSuiteTab.SHEET -> {
                val rows = listOf(
                    listOf("MÓDULO", "PLATAFORMA", "FPS", "ESTADO"),
                    listOf("Calculadora 2P", "PlayBook OS", "60", "Activo"),
                    listOf("GroovyNotes", "PlayBook OS", "60", "Activo"),
                    listOf("Navegador WebKit", "PlayBook OS", "60", "Activo"),
                    listOf("BlackBerry Hub", "Z30 + PlayBook", "60", "Sincronizado"),
                    listOf("Ventanas Acrist.", "Cascades QNX", "60", "Verificado")
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(6.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFEAF6EA))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("fx =SUM(C2:C6)  •  Presupuesto_QNX_2026.xlsx", fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, color = Color(0xFF1F7A1F))
                    }
                    BB10Divider(color = PlayBookColors.LightBorder)
                    rows.forEachIndexed { rIdx, cols ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (rIdx == 0) Color(0xFF2B9E28) else if (rIdx % 2 == 0) Color(0xFFF6FAF6) else Color.White)
                                .padding(vertical = 9.dp, horizontal = 8.dp)
                        ) {
                            cols.forEachIndexed { cIdx, cell ->
                                Text(
                                    text = cell,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (rIdx == 0 || cIdx == 0) FontWeight.Bold else FontWeight.Normal,
                                    color = if (rIdx == 0) Color.White else PlayBookColors.InkPrimary,
                                    modifier = Modifier.weight(if (cIdx == 0) 1.3f else 1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        BB10Divider(color = PlayBookColors.LightBorder)
                    }
                }
            }

            DocsSuiteTab.SLIDES -> {
                val slides = listOf(
                    "01 • Diseño Transparente Acristalado" to " Estética original BlackBerry PlayBook OS 2.1 con reflejos de cristal ahumado, biseles luminosos e iconos 3D.",
                    "02 • Calculadora & GroovyNotes" to "Cinta de papel amarillo con bordes de sierra sobre chasis azul petróleo + cuaderno de espiral con pestañas.",
                    "03 • Ecosistema Unificado" to "19 aplicaciones nativas de PlayBook conviviendo con BlackBerry Hub, Google Discover y Active Frames."
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(slides) { (head, body) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFF182436), Color(0xFF0E4B82)))
                                )
                                .border(1.5.dp, Color(0xFFE0640E), RoundedCornerShape(8.dp))
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("PLAYBOOK KEYNOTE DECK", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Color(0xFFFFB067))
                            Text(head, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(body.trim(), fontSize = 13.sp, color = Color(0xFFDCEEFF), lineHeight = 19.sp)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. PLAYBOOK PRINT TO GO
// =========================================================================
@Composable
fun PlayBookPrintToGoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val jobs = remember {
        listOf(
            Triple("Factura_PlayBook_2026.pdf", "2 páginas • Recibido por Wi-Fi Direct", "LISTO"),
            Triple("Plano_Arquitectura_QNX.pdf", "4 páginas • Impresora virtual PlayBook", "LISTO"),
            Triple("Cinta_Calculadora_130.txt", "1 página • Historial de cálculos", "ARCHIVADO")
        )
    }
    var selectedJob by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperOffWhite)
    ) {
        PlayBookGlassAppHeader(
            iconId = PlayBookNativeIconId.PRINT_TO_GO,
            title = "Print To Go",
            subtitle = "Impresión Inalámbrica PDF PlayBook",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            jobs.forEachIndexed { idx, (name, meta, badge) ->
                val sel = idx == selectedJob
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (sel) Color(0xFFD9EEFD) else Color.White)
                        .border(1.dp, if (sel) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.LightBorder, RoundedCornerShape(7.dp))
                        .clickable { selectedJob = idx }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, tint = PlayBookColors.PlayBookRoyalBlue, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.InkPrimary)
                        Text(meta, fontSize = 11.sp, color = PlayBookColors.InkSecondary)
                    }
                    Text(badge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.PlayBookEmerald)
                }
            }

            // Paper Sheet Live Preview
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(8.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("VISTA PREVIA DE IMPRESIÓN", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.PlayBookRoyalBlue)
                Text(jobs[selectedJob].first, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.InkPrimary)
                BB10Divider(color = PlayBookColors.LightBorder)
                Text(
                    text = "Documento transferido mediante BlackBerry Print To Go.\nFormato vectorial A4 listo para exportar o compartir por correo desde BlackBerry Hub.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = PlayBookColors.InkSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(PlayBookColors.PlayBookRoyalBlue)
                        .clickable {
                            runCatching {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, jobs[selectedJob].first)
                                    putExtra(Intent.EXTRA_TEXT, "Print To Go: ${jobs[selectedJob].first}")
                                }
                                context.startActivity(Intent.createChooser(send, "Compartir PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text("Compartir / Imprimir Documento", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

// =========================================================================
// 4. BLACKBERRY WORLD (PLAYBOOK STOREFRONT)
// =========================================================================
@Composable
fun PlayBookWorldScreen(
    onBack: () -> Unit,
    onOpenApp: (Z30AppId) -> Unit
) {
    val context = LocalContext.current
    val featured = remember {
        listOf(
            Triple(Z30AppId.CALCULATOR, "Calculadora PlayBook 2-Panel", "Instalada • Cinta dentada amarilla"),
            Triple(Z30AppId.REMEMBER, "GroovyNotes Spiral Edition", "Instalada • Cuaderno de espiral y voz"),
            Triple(Z30AppId.BROWSER, "PlayBook WebKit Portal", "Instalada • Navegación por pestañas"),
            Triple(Z30AppId.DOCS_TO_GO, "Documents To Go Premium", "Instalada • Word, Sheet & Slideshow"),
            Triple(Z30AppId.WEATHER, "AccuWeather Acristalado", "Instalada • Pronóstico multi-ciudad"),
            Triple(Z30AppId.BB_BRIDGE, "BlackBerry Bridge 2.1", "Instalada • Enlace PlayBook ↔ Z30")
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Z30StockWallpaper(style = Z30WallpaperStyle.PLAYBOOK_MEDALLION)
        Column(modifier = Modifier.fillMaxSize()) {
            PlayBookGlassAppHeader(
                iconId = PlayBookNativeIconId.BLACKBERRY_WORLD,
                title = "BlackBerry World",
                subtitle = "Colección Oficial PlayBook OS 2.1",
                onBack = onBack,
                trailing = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0x8000A8E8))
                            .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(5.dp))
                            .clickable {
                                runCatching {
                                    val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store")).apply {
                                        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(i)
                                }
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Google Play", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xCC0D4C85), Color(0xCC0088C6)))
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text("DESTACADOS BLACKBERRY PLAYBOOK", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Color(0xFFB9ECFF))
                        Text("Las 19 Aplicaciones Nativas de PlayBook Activas", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Todas las aplicaciones clásicas de tu tableta PlayBook están instaladas con sus iconos 3D y ventanas acristaladas.", fontSize = 12.sp, color = Color(0xFFE6F6FF))
                    }
                }

                items(featured) { (appId, name, desc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xB8141B26))
                            .border(1.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(8.dp))
                            .clickable { onOpenApp(appId) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Z30BespokeIcon(appId = appId, size = 46.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(desc, fontSize = 11.5.sp, color = PlayBookColors.TextSilver)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(PlayBookColors.PlayBookCyan)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("ABRIR", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 5. BLACKBERRY BRIDGE (PLAYBOOK <-> Z30 LINK)
// =========================================================================
@Composable
fun PlayBookBridgeScreen(
    onBack: () -> Unit,
    onOpenApp: (Z30AppId) -> Unit
) {
    var syncedPulse by remember { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize()) {
        Z30StockWallpaper(style = Z30WallpaperStyle.PLAYBOOK_MEDALLION)
        Column(modifier = Modifier.fillMaxSize()) {
            PlayBookGlassAppHeader(
                iconId = PlayBookNativeIconId.BB_BRIDGE,
                title = "BlackBerry Bridge",
                subtitle = "PlayBook OS 2.1 ↔ BlackBerry Z30 (STA100-5)",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xBF121A26))
                        .border(1.dp, PlayBookColors.PlayBookCyan.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.BluetoothConnected, contentDescription = null, tint = PlayBookColors.PlayBookCyan, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PUENTE ACTIVO Y SINCRONIZADO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.PlayBookCyan)
                            Text("BlackBerry Z30 + PlayBook 64GB", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF2ECC71), modifier = Modifier.size(22.dp))
                    }
                    Text(
                        text = "Mensajes del Hub, Calendario, Contactos, Navegador Bridge y Archivos están unificados bajo el entorno acristalado de PlayBook.",
                        fontSize = 12.5.sp,
                        color = Color(0xFFD5E4F2),
                        lineHeight = 18.sp
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x5500A8E8))
                            .border(1.dp, PlayBookColors.PlayBookCyan, RoundedCornerShape(6.dp))
                            .clickable { syncedPulse = !syncedPulse }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(if (syncedPulse) "Sincronización Instantánea Activa" else "Re-sincronizado ahora", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }

                val bridgeTargets = listOf(
                    Triple(Z30AppId.HUB, "Bridge Mensajes & Hub", "Bandeja unificada de correo, BBM y notificaciones"),
                    Triple(Z30AppId.BROWSER, "Bridge Browser", "Navegar usando el enlace seguro PlayBook WebKit"),
                    Triple(Z30AppId.CALENDAR, "Bridge Calendario", "Eventos y agenda sincronizados"),
                    Triple(Z30AppId.FILE_MANAGER, "Bridge Archivos", "Explorar fotos, videos y documentos locales")
                )
                bridgeTargets.forEach { (appId, title, sub) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xAD161E2B))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                            .clickable { onOpenApp(appId) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Z30BespokeIcon(appId = appId, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(sub, fontSize = 11.5.sp, color = PlayBookColors.TextSilver)
                        }
                        Icon(Icons.Filled.FolderShared, contentDescription = null, tint = PlayBookColors.PlayBookCyan, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

// =========================================================================
// 6. PLAYBOOK VIDEO CAMERA (1080p HD CAMCORDER STUDIO)
// =========================================================================
@Composable
fun PlayBookVideoCameraScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var isRecording by remember { mutableStateOf(false) }
    var recSeconds by remember { mutableIntStateOf(0) }
    var resolution by remember { mutableStateOf("1080p HD") }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recSeconds = 0
            while (isRecording) {
                delay(1000L)
                recSeconds++
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF080A0E))
    ) {
        PlayBookGlassAppHeader(
            iconId = PlayBookNativeIconId.VIDEO_CAMERA,
            title = "PlayBook Video Camera",
            subtitle = "$resolution • Estabilización Óptica",
            onBack = onBack
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.5.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(10.dp))
        ) {
            // Atmospheric studio lens viewfinder
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF1A3A58), Color(0xFF0E1D2D), Color(0xFF070B10))
                    )
                )
                val thirdW = size.width / 3f
                val thirdH = size.height / 3f
                val gridCol = Color.White.copy(alpha = 0.18f)
                drawLine(gridCol, Offset(thirdW, 0f), Offset(thirdW, size.height), 1f)
                drawLine(gridCol, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), 1f)
                drawLine(gridCol, Offset(0f, thirdH), Offset(size.width, thirdH), 1f)
                drawLine(gridCol, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), 1f)
                // Center AF reticle
                drawCircle(
                    color = if (isRecording) Color(0xFFFF4D4D) else Color(0xFF2ECC71),
                    radius = 28.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Top smoked-glass HUD overlay
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xAA0D1219))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FiberManualRecord,
                        contentDescription = null,
                        tint = if (isRecording) Color(0xFFFF3B30) else Color(0xFF2ECC71),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (isRecording) String.format(Locale.US, "REC 00:%02d", recSeconds) else "STBY 00:00",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xAA0D1219))
                        .border(1.dp, PlayBookColors.PlayBookCyan, RoundedCornerShape(5.dp))
                        .clickable {
                            resolution = if (resolution == "1080p HD") "720p 60fps" else "1080p HD"
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(resolution, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.PlayBookCyan)
                }
            }

            // Bottom smoked-glass shutter deck
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xB80E131B))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x66222D3D))
                        .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(6.dp))
                        .clickable {
                            runCatching {
                                val camIntent = Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA).apply {
                                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(camIntent)
                            }.onFailure {
                                Toast.makeText(context, "Visor PlayBook HD activo", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Cámara Android", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }

                // 3D Chrome + Red Shutter Ring
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(listOf(Color.White, Color(0xFF9EAAB8)))
                        )
                        .clickable { isRecording = !isRecording },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isRecording) 24.dp else 42.dp)
                            .clip(if (isRecording) RoundedCornerShape(5.dp) else CircleShape)
                            .background(Color(0xFFE52D27))
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Filled.Videocam, contentDescription = null, tint = PlayBookColors.PlayBookCyan, modifier = Modifier.size(18.dp))
                    Text("16:9 STEREO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.TextSilver)
                }
            }
        }
    }
}
