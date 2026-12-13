package com.hyperisland.redminote13proplus

import com.hyperisland.redminote13proplus.state.ActivitySlot
import com.hyperisland.redminote13proplus.state.DelayedScheduler
import com.hyperisland.redminote13proplus.state.IslandMode
import com.hyperisland.redminote13proplus.state.IslandStateHolder
import com.hyperisland.redminote13proplus.state.LiveActivityKind
import com.hyperisland.redminote13proplus.state.PrivacySignals
import com.hyperisland.redminote13proplus.state.PrivacySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Regresiones de la etapa E1.1 (ver `docs/PLAN-E1.md` §5):
 * 5.1 punto de micrófono que no se apagaba, 5.2 cámara trasera, 5.4 borrado por paquete,
 * 5.5 pérdida del modo expandido al restaurar un aviso transitorio.
 */
class PrivacySignalsTest {

    private class FakeScheduler : DelayedScheduler {
        private data class Task(val token: Any, val delayMs: Long, val action: () -> Unit)
        private val tasks = mutableListOf<Task>()

        override fun postDelayed(token: Any, delayMs: Long, action: () -> Unit) {
            tasks.add(Task(token, delayMs, action))
        }

        override fun cancel(token: Any) {
            tasks.removeAll { it.token === token }
        }

        fun runAll() {
            val copy = tasks.toList()
            tasks.clear()
            copy.forEach { it.action() }
        }
    }

    private lateinit var scheduler: FakeScheduler

    @Before
    fun setUp() {
        scheduler = FakeScheduler()
        IslandStateHolder.scheduler = scheduler
        IslandStateHolder.resetForTesting()
    }

    // ---------------------------------------------------------------- lógica pura

    @Test
    fun privacySignalsAreIndependentAndDerivedFromOwners() {
        var active = emptySet<PrivacySource>()

        active = PrivacySignals.apply(active, PrivacySource.CAMERA_FRONT, true)
        assertTrue(PrivacySignals.isCameraActive(active))
        assertFalse("la cámara no debe encender el micrófono", PrivacySignals.isMicActive(active))

        active = PrivacySignals.apply(active, PrivacySource.MIC_NOTIFICATION, true)
        assertTrue(PrivacySignals.isMicActive(active))
        assertTrue("el micrófono no debe apagar la cámara", PrivacySignals.isCameraActive(active))

        active = PrivacySignals.apply(active, PrivacySource.CAMERA_FRONT, false)
        assertFalse(PrivacySignals.isCameraActive(active))
        assertTrue(PrivacySignals.isMicActive(active))
    }

    // ---------------------------------------------------------------- 5.1 micrófono

    @Test
    fun micStaysOnWhileAnySourceIsActiveAndTurnsOffAtTheEnd() {
        IslandStateHolder.setPrivacySource(PrivacySource.MIC_AUDIO, true)
        assertTrue(IslandStateHolder.state.value.privacyMicActive)

        // Una llamada empieza mientras el audio del sistema ya estaba activo
        IslandStateHolder.setPrivacySource(PrivacySource.CALL, true)

        // El audio del sistema cesa: el punto debe seguir encendido por la llamada
        IslandStateHolder.setPrivacySource(PrivacySource.MIC_AUDIO, false)
        assertTrue(
            "el micrófono seguía en uso por la llamada",
            IslandStateHolder.state.value.privacyMicActive,
        )

        // La llamada termina: ahora sí se apaga (antes se quedaba fijo para siempre)
        IslandStateHolder.setPrivacySource(PrivacySource.CALL, false)
        assertFalse(IslandStateHolder.state.value.privacyMicActive)
        assertFalse(IslandStateHolder.state.value.hasPrivacyIndicator)
    }

    @Test
    fun clearingAllPrivacySourcesResetsBothIndicators() {
        IslandStateHolder.setPrivacySource(PrivacySource.CAMERA_FRONT, true)
        IslandStateHolder.setPrivacySource(PrivacySource.MIC_AUDIO, true)
        assertTrue(IslandStateHolder.state.value.hasPrivacyIndicator)

        IslandStateHolder.clearPrivacy()
        assertFalse(IslandStateHolder.state.value.privacyCameraActive)
        assertFalse(IslandStateHolder.state.value.privacyMicActive)
    }

    // ---------------------------------------------------------------- 5.4 borrado correcto

    @Test
    fun removingUnrelatedNotificationDoesNotKillChargingCard() {
        IslandStateHolder.onBatteryChanged(
            percent = 87,
            charging = true,
            estimatedWatts = 95f,
            enabled = true,
            allowDualSplit = true,
        )
        assertEquals(LiveActivityKind.HYPERCHARGE, IslandStateHolder.state.value.primaryKind)

        // Notificación cualquiera del mismo paquete que la tarjeta de carga, con otra clave
        IslandStateHolder.clearActivity(
            notificationKey = "otra-clave-de-securitycenter",
            packageName = "com.miui.securitycenter",
        )

        assertEquals(
            "la tarjeta de carga no proviene de esa notificación y no debe borrarse",
            LiveActivityKind.HYPERCHARGE,
            IslandStateHolder.state.value.primaryKind,
        )
    }

    @Test
    fun removingMatchingNotificationStillClearsItsActivity() {
        IslandStateHolder.showActivity(
            ActivitySlot(
                kind = LiveActivityKind.MUSIC,
                title = "Bohemian Rhapsody",
                appLabel = "Spotify",
                packageName = "com.spotify.music",
                notificationKey = "k-spotify",
            ),
        )
        assertEquals(LiveActivityKind.MUSIC, IslandStateHolder.state.value.primaryKind)

        IslandStateHolder.clearActivity("k-spotify", "com.spotify.music")
        assertEquals(IslandMode.IDLE, IslandStateHolder.state.value.mode)
        assertEquals(LiveActivityKind.NONE, IslandStateHolder.state.value.primaryKind)
    }

    // ---------------------------------------------------------------- 5.5 modo restaurado

    @Test
    fun transientNotificationRestoresExpandedMode() {
        IslandStateHolder.showActivity(
            ActivitySlot(
                kind = LiveActivityKind.NAVIGATION,
                title = "Gira a la derecha",
                appLabel = "Maps",
                packageName = "com.google.android.apps.maps",
                notificationKey = "k-nav",
            ),
        )
        assertEquals(IslandMode.COMPACT, IslandStateHolder.state.value.mode)

        IslandStateHolder.expandOrToggle()
        assertEquals(IslandMode.EXPANDED, IslandStateHolder.state.value.mode)

        IslandStateHolder.showTransientActivity(
            slot = ActivitySlot(
                kind = LiveActivityKind.NOTIFICATION,
                title = "Ana",
                subtitle = "Ya voy llegando",
                appLabel = "WhatsApp",
                packageName = "com.whatsapp",
                notificationKey = "k-msg",
            ),
            durationMs = 6000,
        )
        assertEquals(LiveActivityKind.NOTIFICATION, IslandStateHolder.state.value.primaryKind)

        scheduler.runAll()

        // Antes volvía siempre a COMPACT y se perdía la expansión del usuario
        assertEquals(IslandMode.EXPANDED, IslandStateHolder.state.value.mode)
        assertEquals(LiveActivityKind.NAVIGATION, IslandStateHolder.state.value.primaryKind)
    }
}
