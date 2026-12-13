package com.hyperisland.redminote13proplus

import com.hyperisland.redminote13proplus.biometric.BiometricCapabilities
import com.hyperisland.redminote13proplus.biometric.UnlockMethodResolver
import com.hyperisland.redminote13proplus.config.UnlockAnimStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Objetivo 2: animación de desbloqueo **sin falsear el método**.
 *
 * Android no expone qué biometría desbloqueó el equipo, así que la única política honesta es
 * mapear capacidades declaradas por el sistema y nunca animar algo imposible en el hardware.
 */
class UnlockMethodResolverTest {

    private val withFingerprint = BiometricCapabilities(hasFingerprint = true, deviceSecure = true)
    private val faceOnly = BiometricCapabilities(hasFace = true, deviceSecure = true)
    private val noBiometrics = BiometricCapabilities(deviceSecure = true)
    private val insecureDevice = BiometricCapabilities()

    @Test
    fun autoPrefersFingerprintWhenBothExist() {
        val both = BiometricCapabilities(hasFingerprint = true, hasFace = true, deviceSecure = true)
        assertEquals(UnlockAnimStyle.FINGERPRINT, UnlockMethodResolver.resolve(UnlockAnimStyle.AUTO, both))
    }

    @Test
    fun autoUsesFaceWhenThereIsNoFingerprint() {
        assertEquals(UnlockAnimStyle.FACE_ID, UnlockMethodResolver.resolve(UnlockAnimStyle.AUTO, faceOnly))
    }

    @Test
    fun autoDisablesAnimationWithoutBiometricHardware() {
        assertEquals(UnlockAnimStyle.OFF, UnlockMethodResolver.resolve(UnlockAnimStyle.AUTO, noBiometrics))
        assertEquals(UnlockAnimStyle.OFF, UnlockMethodResolver.resolve(UnlockAnimStyle.AUTO, insecureDevice))
    }

    @Test
    fun explicitFaceWithoutFaceSensorDoesNotAnimateFace() {
        assertEquals(
            UnlockAnimStyle.FINGERPRINT,
            UnlockMethodResolver.resolve(UnlockAnimStyle.FACE_ID, withFingerprint),
        )
        assertEquals(
            UnlockAnimStyle.OFF,
            UnlockMethodResolver.resolve(UnlockAnimStyle.FACE_ID, noBiometrics),
        )
    }

    @Test
    fun explicitFingerprintWithoutSensorDoesNotAnimateFingerprint() {
        assertEquals(
            UnlockAnimStyle.FACE_ID,
            UnlockMethodResolver.resolve(UnlockAnimStyle.FINGERPRINT, faceOnly),
        )
    }

    @Test
    fun disabledNeverAnimates() {
        assertEquals(UnlockAnimStyle.OFF, UnlockMethodResolver.resolve(UnlockAnimStyle.OFF, withFingerprint))
    }

    @Test
    fun descriptionMatchesTheRealCapability() {
        assertTrue(
            UnlockMethodResolver.describe(UnlockAnimStyle.AUTO, withFingerprint).contains("huella"),
        )
        assertTrue(
            UnlockMethodResolver.describe(UnlockAnimStyle.AUTO, noBiometrics).contains("desactivada"),
        )
        assertTrue(
            UnlockMethodResolver.describe(UnlockAnimStyle.AUTO, insecureDevice)
                .contains("bloqueo de pantalla"),
        )
    }
}
