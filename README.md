# Nostalgia por el BlackBerry Z30

Recreación *clean-room* nativa para Android (**Kotlin + Jetpack Compose**) inspirada en el mítico **BlackBerry Z30 (BlackBerry 10 OS)** fusionada con el acabado acristalado, iconos 3D skeuomórficos y paleta clásica de **BlackBerry PlayBook (Tablet OS 2.1)**.

Todo el código fuente, los **20 iconos nativos 3D**, los fondos de fibra de carbono con medallón cromado, las ventanas activas de cristal ahumado, el Hub unificado, la calculadora clásica con cinta de papel y el motor de animaciones a 120 Hz están desarrollados 100 % desde cero en Jetpack Compose, sin binarios propietarios, sin telemetría y sin datos ni aplicaciones preinstaladas de terceros.

---

## Características Principales

- **Launcher Multitarea de Ventanas Activas (*Active Frames*):**
  - Vista de ventanas abiertas en cristal ahumado tanto para las 20 aplicaciones integradas de la suite como para cualquier aplicación Android instalada en el dispositivo del usuario (con soporte para vista flotante multi-ventana en teléfonos plegables y tablets).
  - Barra rápida de multitarea (`● X ventanas abiertas` y `Cerrar todas`) y persistencia local de sesiones.
- **Animaciones Frontales Suaves a 120 Hz (0 Recomposiciones por Fotograma):**
  - Apertura frontal progresiva con zoom orgánico desde el centro y cierre suave encogiendo la ventana redondeada (`Modifier.graphicsLayer` en GPU), acompañado de respuesta táctil elástica en iconos y tarjetas.
  - Deslizamiento horizontal fluido con física amortiguada y caché `LruCache` de fondos e iconos en VRAM.
- **Cajón Vertical Fijo + Escritorio Lateral Personalizable:**
  - **Cajón de Aplicaciones Vertical:** Se despliega deslizando desde el borde inferior hacia arriba y se recoge deslizando hacia abajo en cualquier parte de la pantalla; incluye buscador instantáneo y barra alfabética rápida `★ A–Z` con respuesta háptica.
  - **Escritorio Lateral Configurable:** Permite quitar, añadir y reordenar accesos directos libremente sin desinstalar aplicaciones.
- **BlackBerry Hub Completo (Modo Oscuro y Modo Claro):**
  - Bandeja unificada con gesto *Hub Peek* desde el borde izquierdo, filtros por cuenta, búsqueda, redacción, acciones rápidas, integración opcional con `NotificationListenerService` y selector instantáneo entre **Modo Oscuro** y **Modo Claro**.
- **Google Discover Integrado:**
  - Panel lateral izquierdo con noticias en tiempo real, buscador rápido, clima y cotizaciones con lector integrado.
- **20 Aplicaciones Clásicas Integradas con Estética Acristalada PlayBook / Z30:**
  - `BlackBerry Hub (Mensajes)`, `Teléfono & Marcador T9`, `Contactos`, `Calculadora 3D con Cinta de Papel`, `Calendario`, `Reloj (Modo Noche, Alarmas, Cronómetro, Temporizador)`, `GroovyNotes`, `Notas de Voz`, `Navegador Web`, `Archivos`, `Imágenes`, `Música`, `Videos`, `Video Camera`, `Docs To Go`, `Print To Go`, `Clima`, `BlackBerry World`, `BB Bridge` y `Configuración / Ajustes Rápidos`.
- **Adaptación Automática a Teléfonos Estándar, Plegables (Fold) y Tablets:**
  - Rejilla densa autoajustable y modo apaisado automático en pantallas anchas o desplegadas.

---

## Arquitectura Modular

- **`:app`** — Actividad principal en modo inmersivo de barra única, solicitud de 120 Hz y enlace de módulos.
- **`:design-system`** — Paleta dual Oscuro/Claro, 20 iconos 3D vectoriales horneados en caché GPU, fondos de fibra de carbono y utilidades del launcher.
- **`:launcher-flow`** — Motor `Z30ShellHost` sin recomposiciones por fotograma, `Ventanas Activas`, páginas de escritorio configurables, cajón vertical `★ A–Z` y `Google Discover`.
- **`:app-hub`** — BlackBerry Hub completo + servicio opcional de escucha de notificaciones locales.
- **`:app-calculator`** — Calculadora 3D estilo PlayBook con rollo de papel de historial, modo científico y conversor.
- **`:app-contacts-phone`** — Teléfono con marcador T9, registro de llamadas y libreta de contactos.
- **`:app-calendar`** — Calendario con vistas Mensual, Semanal y Agenda.
- **`:app-clock`** — Reloj analógico/digital, modo mesita de noche (*Bedside Mode*), alarmas, cronómetro y temporizador.
- **`:app-remember`** — Cuaderno de espiral *GroovyNotes* y grabadora de notas de voz.
- **`:app-file-manager`** — Explorador de archivos local con rutas y vista previa segura.
- **`:app-media`** — Suite multimedia de fotografías, música con ecualizador visual y reproductor de video.
- **`:app-browser-shell`** — Navegador web con pestañas, *Docs To Go*, *Print To Go*, *Clima*, *BB Bridge* y *BlackBerry World*.
- **`:app-settings-panel`** — Panel desplegable de ajustes rápidos y configuración del sistema.

---

## Privacidad

- **Cero datos personales ni apps de terceros incluidas:** El repositorio contiene únicamente código fuente Kotlin/Compose y recursos XML propios. Al ejecutarse en un dispositivo Android, el launcher consulta localmente mediante `PackageManager` las apps instaladas en ese teléfono sin enviar datos a ningún servidor externo.

---

## Requisitos y Compilación

- **Android SDK:** `minSdk 26` · `targetSdk 35` · `compileSdk 35`
- **Kotlin:** `2.1.0` · **AGP:** `8.7.3` · **JDK:** 17+

```bash
./gradlew assembleDebug
```

El APK compilado se genera en `app/build/outputs/apk/debug/app-debug.apk`.
