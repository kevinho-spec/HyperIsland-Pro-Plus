package com.hyperisland.redminote13proplus

import com.hyperisland.redminote13proplus.config.IslandDefaults
import com.hyperisland.redminote13proplus.config.UnlockAnimStyle
import com.hyperisland.redminote13proplus.state.ActivitySlot
import com.hyperisland.redminote13proplus.state.ChargingEstimator
import com.hyperisland.redminote13proplus.state.DelayedScheduler
import com.hyperisland.redminote13proplus.state.IslandMode
import com.hyperisland.redminote13proplus.state.IslandStateHolder
import com.hyperisland.redminote13proplus.state.LiveActivityKind
import com.hyperisland.redminote13proplus.state.UnlockPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class IslandStateHolderTest {

    private class FakeScheduler : DelayedScheduler {
        data class Task(val token: Any, val delayMs: Long, val action: () -> Unit)
        val tasks = mutableListOf<Task>()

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

    @Test
    fun centeredCalibrationDefaultsMatchRedmiNote13ProPlus() {
        assertEquals(0f, IslandDefaults.OFFSET_X_DP, 0.001f)
        assertTrue(IslandDefaults.ALWAYS_VISIBLE_PERMANENT)
        assertTrue(IslandDefaults.ENABLE_DUAL_SPLIT_PILL)
        assertTrue(IslandDefaults.ENABLE_BLUETOOTH_BUDS)
        assertTrue(IslandDefaults.ENABLE_PRIVACY_DOTS)
    }

    @Test
    fun tapExpandsAndOutsideTapCollapsesWithoutButton() {
        IslandStateHolder.showActivity(
            ActivitySlot(
                kind = LiveActivityKind.MUSIC,
                title = "Track A",
                subtitle = "Artist A",
                appLabel = "Spotify",
                packageName = "com.spotify.music",
                notificationKey = "k-music",
                isPlaying = true,
            ),
        )
        assertEquals(IslandMode.COMPACT, IslandStateHolder.state.value.mode)

        IslandStateHolder.expandOrToggle()
        assertEquals(IslandMode.EXPANDED, IslandStateHolder.state.value.mode)

        IslandStateHolder.collapseIfExpanded()
        assertEquals(IslandMode.COMPACT, IslandStateHolder.state.value.mode)
    }

    @Test
    fun dualSplitPillPreservesFullMetadataOnSwapAndDismissal() {
        val music = ActivitySlot(
            kind = LiveActivityKind.MUSIC,
            title = "Midnight City",
            subtitle = "M83",
            appLabel = "Spotify",
            packageName = "com.spotify.music",
            notificationKey = "k-music",
            isPlaying = true,
        )
        val timer = ActivitySlot(
            kind = LiveActivityKind.TIMER,
            title = "Pasta",
            subtitle = "04:12",
            appLabel = "Reloj",
            packageName = "com.android.deskclock",
            notificationKey = "k-timer",
        )

        IslandStateHolder.showActivity(music, allowDualSplit = true)
        IslandStateHolder.showActivity(timer, allowDualSplit = true)

        // Timer tiene mayor prioridad que música -> Timer primario, Música secundario
        assertEquals(LiveActivityKind.TIMER, IslandStateHolder.state.value.primaryKind)
        assertEquals("Pasta", IslandStateHolder.state.value.title)
        assertEquals(LiveActivityKind.MUSIC, IslandStateHolder.state.value.secondaryKind)

        // Intercambiar debe conservar todos los metadatos de ambas actividades
        IslandStateHolder.swapDual()
        assertEquals(LiveActivityKind.MUSIC, IslandStateHolder.state.value.primaryKind)
        assertEquals("Midnight City", IslandStateHolder.state.value.title)
        assertEquals("com.spotify.music", IslandStateHolder.state.value.packageName)
        assertEquals(LiveActivityKind.TIMER, IslandStateHolder.state.value.secondaryKind)

        // Al cerrar música, el temporizador se promueve con todos sus datos intactos
        IslandStateHolder.clearActivity(notificationKey = "k-music", packageName = "com.spotify.music")
        assertEquals(LiveActivityKind.TIMER, IslandStateHolder.state.value.primaryKind)
        assertEquals("Pasta", IslandStateHolder.state.value.title)
        assertEquals("com.android.deskclock", IslandStateHolder.state.value.packageName)
        assertNull(IslandStateHolder.state.value.secondary)
    }

    @Test
    fun transientNotificationRestoresPreviousActivityAndHonorsRemoval() {
        val nav = ActivitySlot(
            kind = LiveActivityKind.NAVIGATION,
            title = "Gira a la derecha",
            subtitle = "200 m",
            appLabel = "Maps",
            packageName = "com.google.android.apps.maps",
            notificationKey = "k-nav",
        )
        val msg = ActivitySlot(
            kind = LiveActivityKind.NOTIFICATION,
            title = "Ana",
            subtitle = "Ya voy llegando",
            appLabel = "WhatsApp",
            packageName = "com.whatsapp",
            notificationKey = "k-msg",
        )

        IslandStateHolder.showActivity(nav)
        IslandStateHolder.showTransientActivity(msg)
        assertEquals(LiveActivityKind.NOTIFICATION, IslandStateHolder.state.value.primaryKind)
        assertEquals(IslandMode.EXPANDED, IslandStateHolder.state.value.mode)

        // Si se cierra navegación mientras se muestra el mensaje, no debe reaparecer después
        IslandStateHolder.clearActivity("k-nav", "com.google.android.apps.maps")
        scheduler.runAll()
        assertEquals(IslandMode.IDLE, IslandStateHolder.state.value.mode)
        assertEquals(LiveActivityKind.NONE, IslandStateHolder.state.value.primaryKind)
    }

    @Test
    fun chargingEstimatorNormalizesUnitsAndLabelsEstimateExplicitly() {
        // Caso Xiaomi mA (~15000 mA a 4000 mV -> ~60 W estimados)
        val wattsMa = ChargingEstimator.estimateWatts(rawCurrent = -15_000, voltageMv = 4000)
        assertEquals(60f, wattsMa, 0.5f)
        assertTrue(ChargingEstimator.formatTitle(wattsMa, 50).contains("est."))
        assertTrue(ChargingEstimator.formatSubtitle(50, wattsMa).contains("(est.)"))

        // Caso AOSP µA (2_000_000 µA a 4000 mV -> 8 W estimados)
        val wattsUa = ChargingEstimator.estimateWatts(rawCurrent = 2_000_000, voltageMv = 4000)
        assertEquals(8f, wattsUa, 0.2f)

        // Caso sin lectura disponible -> no inventa telemetría
        val unavailable = ChargingEstimator.estimateWatts(rawCurrent = Int.MIN_VALUE, voltageMv = 4000)
        assertEquals(0f, unavailable, 0.001f)
        assertTrue(ChargingEstimator.formatSubtitle(42, unavailable).contains("no disponible"))
    }

    @Test
    fun unlockAnimationRespectsUserPreference() {
        IslandStateHolder.playUnlockAnimation(UnlockAnimStyle.OFF)
        assertEquals(UnlockPhase.NONE, IslandStateHolder.state.value.unlockPhase)

        IslandStateHolder.playUnlockAnimation(UnlockAnimStyle.FINGERPRINT)
        assertEquals(UnlockAnimStyle.FINGERPRINT, IslandStateHolder.state.value.unlockStyleActive)
        assertEquals(UnlockPhase.SCANNING, IslandStateHolder.state.value.unlockPhase)

        scheduler.runAll()
        assertEquals(UnlockPhase.NONE, IslandStateHolder.state.value.unlockPhase)
        assertEquals(UnlockAnimStyle.OFF, IslandStateHolder.state.value.unlockStyleActive)
    }

    @Test
    fun privacyIndicatorsToggleIndependently() {
        assertFalse(IslandStateHolder.state.value.hasPrivacyIndicator)
        IslandStateHolder.setPrivacyCamera(true)
        assertTrue(IslandStateHolder.state.value.privacyCameraActive)
        assertTrue(IslandStateHolder.state.value.hasPrivacyIndicator)
        IslandStateHolder.setPrivacyMic(true)
        assertTrue(IslandStateHolder.state.value.privacyMicActive)
        IslandStateHolder.setPrivacyCamera(false)
        assertTrue(IslandStateHolder.state.value.hasPrivacyIndicator)
        IslandStateHolder.setPrivacyMic(false)
        assertFalse(IslandStateHolder.state.value.hasPrivacyIndicator)
    }
}
