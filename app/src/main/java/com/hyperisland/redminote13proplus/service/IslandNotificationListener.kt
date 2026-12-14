package com.hyperisland.redminote13proplus.service

import android.app.Notification
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.hyperisland.redminote13proplus.config.IslandPreferences
import com.hyperisland.redminote13proplus.icons.AppIcons
import com.hyperisland.redminote13proplus.icons.NotificationArt
import com.hyperisland.redminote13proplus.config.IslandSettings
import com.hyperisland.redminote13proplus.state.ActivitySlot
import com.hyperisland.redminote13proplus.state.IslandAction
import com.hyperisland.redminote13proplus.state.IslandMode
import com.hyperisland.redminote13proplus.state.IslandStateHolder
import com.hyperisland.redminote13proplus.state.LiveActivityKind
import com.hyperisland.redminote13proplus.state.PrivacySource
import java.util.Locale

/**
 * Convierte las notificaciones reales del sistema en Actividades en Vivo de la Isla Dinámica.
 * Todo el procesamiento se realiza localmente en el dispositivo sin tráfico de red.
 *
 * Prioridad de clasificación:
 * 1. Llamadas (`CATEGORY_CALL`)
 * 2. Música (`MediaSession` / `MediaStyle` / `CATEGORY_TRANSPORT`)
 * 3. Grabación de voz o pantalla (activa indicador de privacidad de micrófono y controles)
 * 4. Navegación (Google Maps, Waze, `CATEGORY_NAVIGATION`)
 * 5. Temporizador y cronómetro (con `chronometerBaseMs` real cuando está presente)
 * 6. Mensajes (WhatsApp, Telegram, SMS, correo, redes sociales — aviso transitorio)
 */
class IslandNotificationListener : NotificationListenerService() {

    companion object {
        private const val TAG = "HyperIslandNotif"

        @Volatile
        var isConnected: Boolean = false
            private set

        private val MESSAGING_PACKAGES = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "org.telegram.messenger",
            "com.instagram.android",
            "com.facebook.orca",
            "com.google.android.apps.messaging",
            "com.discord",
            "com.snapchat.android",
            "org.thoughtcrime.securesms",
        )
        private val NAVIGATION_PACKAGES = setOf(
            "com.google.android.apps.maps",
            "com.waze",
            "com.here.app.maps",
            "com.sygic.aura",
        )
        private val CLOCK_PACKAGE_HINTS = listOf("deskclock", "clock", "alarm", "timer")
        private val RECORDER_PACKAGE_HINTS = listOf("soundrecorder", "recorder", "voice", "screenrecorder")
        private val RECORDER_TEXT_HINTS = listOf("grabando", "recording", "micrófono", "microphone")

        private val PRIMARY_ACTION_HINTS = listOf("contestar", "responder", "aceptar", "answer", "accept", "play", "reproducir")
        private val DESTRUCTIVE_ACTION_HINTS = listOf("colgar", "rechazar", "finalizar", "detener", "parar", "decline", "reject", "hang", "end", "stop")
    }

    /** Notificaciones de grabación activas (dueñas de la fuente MIC_NOTIFICATION). */
    private val activeMicNotificationKeys = mutableSetOf<String>()

    /** Llamadas activas (dueñas de la fuente CALL). */
    private val activeCallKeys = mutableSetOf<String>()

    override fun onListenerConnected() {
        // Arranque limpio de las cachés de imagen: entre reconnects puede haber apps actualizadas.
        AppIcons.clearAll()
        NotificationArt.clearAll()
        super.onListenerConnected()
        isConnected = true
        IslandPreferences.load(this)
        activeMicNotificationKeys.clear()
        activeCallKeys.clear()
        val active = runCatching { activeNotifications?.toList() }.getOrNull().orEmpty()
        active.sortedBy { it.postTime }.forEach(::handleNotification)
        syncMicPrivacyIndicator()
        Log.i(TAG, "Oyente conectado (${active.size} notificaciones activas)")
    }

    override fun onListenerDisconnected() {
        isConnected = false
        activeMicNotificationKeys.clear()
        activeCallKeys.clear()
        IslandStateHolder.setPrivacySource(PrivacySource.MIC_NOTIFICATION, false)
        IslandStateHolder.setPrivacySource(PrivacySource.CALL, false)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        handleNotification(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        val wasMic = activeMicNotificationKeys.remove(sbn.key)
        val wasCall = activeCallKeys.remove(sbn.key)
        if (wasMic || wasCall) {
            syncMicPrivacyIndicator()
        }
        NotificationArt.forget(sbn.key)
        IslandStateHolder.clearActivity(notificationKey = sbn.key, packageName = sbn.packageName)
    }

    // ------------------------------------------------------------------ clasificación

    private fun handleNotification(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val notification = sbn.notification ?: return
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val cfg = IslandPreferences.settings.value
        val extras = notification.extras ?: Bundle.EMPTY
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawText = (
            extras.getCharSequence(Notification.EXTRA_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)
            )?.toString()?.trim().orEmpty()

        val pkg = sbn.packageName
        val appLabel = resolveAppLabel(pkg)
        val category = notification.category
        val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        val mediaToken = extractMediaToken(extras)
        val isMedia = mediaToken != null ||
            template.contains("MediaStyle") ||
            category == Notification.CATEGORY_TRANSPORT
        val isOngoing = notification.flags and Notification.FLAG_ONGOING_EVENT != 0
        val actions = extractActions(notification)
        // Icono de estado (monocromo) como último recurso si el paquete no se puede resolver, y
        // icono grande / foto de contacto que sí trae la propia notificación.
        AppIcons.rememberNotificationIcon(pkg, notificationSmallIcon(notification))
        val largeIcon = notificationLargeIcon(extras)
        // Icono grande / foto de contacto: la portada de la actividad, sea cual sea su tipo.
        NotificationArt.put(sbn.key, largeIcon)

        val isCall = category == Notification.CATEGORY_CALL || template.contains("CallStyle")
        val isRecording = isOngoing && isRecordingNotification(pkg, rawTitle, rawText, actions)

        // Cada tipo alimenta SU fuente de privacidad; ninguna pisa a la otra (defecto 5.1).
        var privacyChanged = false
        if (isCall) {
            privacyChanged = activeCallKeys.add(sbn.key) || privacyChanged
        } else {
            privacyChanged = activeCallKeys.remove(sbn.key) || privacyChanged
        }
        if (isRecording) {
            privacyChanged = activeMicNotificationKeys.add(sbn.key) || privacyChanged
        } else {
            privacyChanged = activeMicNotificationKeys.remove(sbn.key) || privacyChanged
        }
        if (privacyChanged) syncMicPrivacyIndicator()

        if (rawTitle.isBlank() && rawText.isBlank() && !isMedia && !isCall) return

        when {
            cfg.enableCalls && isCall -> IslandStateHolder.showActivity(
                slot = ActivitySlot(
                    kind = LiveActivityKind.CALL,
                    title = rawTitle.ifBlank { appLabel },
                    subtitle = rawText.ifBlank { "Llamada activa" },
                    appLabel = appLabel,
                    packageName = pkg,
                    notificationKey = sbn.key,
                    contentIntent = notification.contentIntent,
                    actions = actions,
                    chronometerBaseMs = extractChronometerBase(notification, extras),
                    isCountDown = false,
                ),
                preferredMode = IslandMode.EXPANDED,
                allowDualSplit = false,
            )

            cfg.enableMediaSession && isMedia -> {
                val mediaInfo = resolveMediaInfo(mediaToken, rawTitle, rawText, actions)
                NotificationArt.put(sbn.key, mediaInfo.art ?: largeIcon)
                if (mediaInfo.title.isBlank() && mediaInfo.subtitle.isBlank()) return
                IslandStateHolder.showActivity(
                    slot = ActivitySlot(
                        kind = LiveActivityKind.MUSIC,
                        title = mediaInfo.title.ifBlank { appLabel },
                        subtitle = mediaInfo.subtitle,
                        appLabel = appLabel,
                        packageName = pkg,
                        notificationKey = sbn.key,
                        contentIntent = notification.contentIntent,
                        actions = actions,
                        isPlaying = mediaInfo.isPlaying,
                    ),
                    preferredMode = IslandMode.COMPACT,
                    allowDualSplit = cfg.enableDualSplitPill,
                )
            }

            cfg.enablePrivacyDots && isRecording -> IslandStateHolder.showActivity(
                slot = ActivitySlot(
                    kind = LiveActivityKind.RECORDING,
                    title = rawTitle.ifBlank { "Grabando" },
                    subtitle = rawText.ifBlank { appLabel },
                    appLabel = appLabel,
                    packageName = pkg,
                    notificationKey = sbn.key,
                    contentIntent = notification.contentIntent,
                    actions = actions,
                    chronometerBaseMs = extractChronometerBase(notification, extras),
                    isCountDown = false,
                ),
                preferredMode = IslandMode.COMPACT,
                allowDualSplit = cfg.enableDualSplitPill,
            )

            cfg.enableNavigation && isNavigation(pkg, category) -> IslandStateHolder.showActivity(
                slot = ActivitySlot(
                    kind = LiveActivityKind.NAVIGATION,
                    title = rawTitle.ifBlank { "Navegación" },
                    subtitle = rawText,
                    appLabel = appLabel,
                    packageName = pkg,
                    notificationKey = sbn.key,
                    contentIntent = notification.contentIntent,
                    actions = actions,
                ),
                preferredMode = IslandMode.COMPACT,
                allowDualSplit = cfg.enableDualSplitPill,
            )

            cfg.enableTimer && isTimer(pkg, extras, category) -> IslandStateHolder.showActivity(
                slot = ActivitySlot(
                    kind = LiveActivityKind.TIMER,
                    title = rawTitle.ifBlank { "Temporizador" },
                    subtitle = rawText,
                    appLabel = appLabel,
                    packageName = pkg,
                    notificationKey = sbn.key,
                    contentIntent = notification.contentIntent,
                    actions = actions,
                    chronometerBaseMs = extractChronometerBase(notification, extras),
                    isCountDown = extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false),
                ),
                preferredMode = IslandMode.COMPACT,
                allowDualSplit = cfg.enableDualSplitPill,
            )

            cfg.enableNotifications && !isOngoing && isMessage(pkg, category, cfg) ->
                IslandStateHolder.showTransientActivity(
                    slot = ActivitySlot(
                        kind = LiveActivityKind.NOTIFICATION,
                        title = rawTitle.ifBlank { appLabel },
                        subtitle = rawText,
                        appLabel = appLabel,
                        packageName = pkg,
                        notificationKey = sbn.key,
                        contentIntent = notification.contentIntent,
                        actions = actions,
                    ),
                    durationMs = IslandStateHolder.TRANSIENT_NOTIFICATION_MS,
                    expanded = true,
                )
        }
    }

    private fun syncMicPrivacyIndicator() {
        val enabled = IslandPreferences.settings.value.enablePrivacyDots
        IslandStateHolder.setPrivacySource(
            PrivacySource.MIC_NOTIFICATION,
            enabled && activeMicNotificationKeys.isNotEmpty(),
        )
        IslandStateHolder.setPrivacySource(
            PrivacySource.CALL,
            enabled && activeCallKeys.isNotEmpty(),
        )
    }

    private data class ResolvedMedia(
        val title: String,
        val subtitle: String,
        val isPlaying: Boolean,
        val art: Bitmap? = null,
    )

    private fun extractMediaToken(extras: Bundle): MediaSession.Token? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION)
        }
    }.getOrNull()

    /**
     * Lee el estado real de reproducción (`PlaybackState`) y metadatos desde `MediaController`
     * cuando hay un `MediaSession.Token` válido, con degradación segura a las acciones de la notificación.
     */
    private fun resolveMediaInfo(
        token: MediaSession.Token?,
        fallbackTitle: String,
        fallbackSubtitle: String,
        actions: List<IslandAction>,
    ): ResolvedMedia {
        if (token != null) {
            val fromController = runCatching {
                val controller = MediaController(this, token)
                val pbState = controller.playbackState?.state
                val isPlaying = when (pbState) {
                    PlaybackState.STATE_PLAYING, PlaybackState.STATE_BUFFERING -> true
                    PlaybackState.STATE_PAUSED, PlaybackState.STATE_STOPPED, PlaybackState.STATE_NONE -> false
                    else -> inferPlayingFromActions(actions)
                }
                val meta = controller.metadata
                val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
                    ?: fallbackTitle
                val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
                    ?: fallbackSubtitle
                ResolvedMedia(
                    title = title,
                    subtitle = artist,
                    isPlaying = isPlaying,
                    art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                        ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART),
                )
            }.getOrNull()
            if (fromController != null) return fromController
        }
        return ResolvedMedia(
            title = fallbackTitle,
            subtitle = fallbackSubtitle,
            isPlaying = inferPlayingFromActions(actions),
        )
    }

    private fun inferPlayingFromActions(actions: List<IslandAction>): Boolean {
        val titles = actions.map { it.title.lowercase(Locale.ROOT) }
        val hasPause = titles.any { it.contains("paus") }
        val hasPlay = titles.any { it.contains("play") || it.contains("reproduc") }
        return when {
            hasPause && !hasPlay -> true
            hasPlay && !hasPause -> false
            else -> true
        }
    }

    private fun extractChronometerBase(notification: Notification, extras: Bundle): Long? {
        val showChrono = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        return if (showChrono && notification.`when` > 0L) notification.`when` else null
    }

    private fun isNavigation(pkg: String, category: String?): Boolean =
        category == Notification.CATEGORY_NAVIGATION || pkg in NAVIGATION_PACKAGES || pkg.contains("maps")

    private fun isTimer(pkg: String, extras: Bundle, category: String?): Boolean {
        val chronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        val clockApp = CLOCK_PACKAGE_HINTS.any { pkg.lowercase(Locale.ROOT).contains(it) }
        return category == Notification.CATEGORY_STOPWATCH ||
            (clockApp && (chronometer || category == Notification.CATEGORY_ALARM || category == null))
    }

    /**
     * Detección de grabación deliberadamente estricta.
     *
     * Antes bastaba con que el texto mencionara "microphone"/"voz" para encender el punto naranja y
     * mostrar "Grabando" (falsos positivos, defecto 5.3). Ahora se exige paquete de grabador
     * conocido **o** (texto compatible **y** una acción de detener en la propia notificación).
     */
    private fun isRecordingNotification(
        pkg: String,
        title: String,
        text: String,
        actions: List<IslandAction>,
    ): Boolean {
        val lowerPkg = pkg.lowercase(Locale.ROOT)
        val lowerCombined = "$title $text".lowercase(Locale.ROOT)
        val pkgHint = RECORDER_PACKAGE_HINTS.any { lowerPkg.contains(it) }
        val textHint = RECORDER_TEXT_HINTS.any { lowerCombined.contains(it) }
        val stopActionHint = actions.any { action ->
            val label = action.title.lowercase(Locale.ROOT)
            label.contains("detener") || label.contains("parar") || label.contains("stop")
        }
        return pkgHint || (textHint && stopActionHint)
    }

    private fun isMessage(pkg: String, category: String?, cfg: IslandSettings): Boolean =
        cfg.enableNotifications && (
            category == Notification.CATEGORY_MESSAGE ||
                category == Notification.CATEGORY_EMAIL ||
                category == Notification.CATEGORY_SOCIAL ||
                pkg in MESSAGING_PACKAGES
            )

    /** Botones reales de la notificación sin entrada de texto (play/pausa, siguiente, contestar, colgar, detener…). */
    private fun extractActions(notification: Notification): List<IslandAction> =
        notification.actions.orEmpty()
            .filter { it.remoteInputs.isNullOrEmpty() && it.actionIntent != null }
            .take(4)
            .map { action ->
                val label = action.title?.toString()?.trim().orEmpty().ifBlank { "Acción" }
                val lower = label.lowercase(Locale.ROOT)
                IslandAction(
                    title = label,
                    intent = action.actionIntent,
                    isPrimary = PRIMARY_ACTION_HINTS.any { lower.contains(it) },
                    isDestructive = DESTRUCTIVE_ACTION_HINTS.any { lower.contains(it) },
                )
            }

    /** Icono grande de la notificación: portada de música o foto del contacto, según el caso. */
    private fun notificationLargeIcon(extras: Bundle): Bitmap? =
        bitmapExtra(extras, Notification.EXTRA_LARGE_ICON_BIG)
            ?: bitmapExtra(extras, Notification.EXTRA_LARGE_ICON)

    private fun bitmapExtra(extras: Bundle, key: String): Bitmap? {
        // getParcelable(String) es genérico y obsoleto desde API 33; el tipo real se decide abajo,
        // por eso se lee como Parcelable genérico y no se filtra aquí.
        @Suppress("DEPRECATION")
        val raw: Any? = runCatching { extras.getParcelable<android.os.Parcelable>(key) }.getOrNull()
        return when (raw) {
            is Bitmap -> raw
            // Algunas apps entregan un Icon en lugar de un Bitmap; se dibuja al tamaño del tile.
            is android.graphics.drawable.Icon -> runCatching {
                raw.loadDrawable(this)?.let { drawable ->
                    val side = AppIcons.TILE_PX
                    Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).also { target ->
                        drawable.setBounds(0, 0, side, side)
                        drawable.draw(android.graphics.Canvas(target))
                    }
                }
            }.getOrNull()
            else -> null
        }
    }

    /** Icono pequeño (de estado) de la notificación, ya rasterizado, como último recurso. */
    private fun notificationSmallIcon(notification: Notification): Bitmap? = runCatching {
        val icon = notification.smallIcon ?: return null
        val drawable = icon.loadDrawable(this) ?: return null
        val side = AppIcons.TILE_PX
        Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).also { target ->
            drawable.setBounds(0, 0, side, side)
            drawable.draw(android.graphics.Canvas(target))
        }
    }.getOrNull()

    private fun resolveAppLabel(pkg: String): String = runCatching {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
        } else {
            // API 31–32 (minSdk 31): ApplicationInfoFlags no existe antes de API 33.
            @Suppress("DEPRECATION")
            packageManager.getApplicationInfo(pkg, 0)
        }
        packageManager.getApplicationLabel(info).toString()
    }.getOrDefault(pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() })
}
