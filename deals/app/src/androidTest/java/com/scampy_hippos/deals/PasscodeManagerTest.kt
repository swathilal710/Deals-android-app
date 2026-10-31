package com.scampy_hippos.deals

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.scampy_hippos.deals.data.local.PasscodeManager
import com.scampy_hippos.deals.data.local.PasscodeManager.VerificationResult
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.seconds

/**
 * The passcode that guards the secure side of the app.
 *
 * Runs on a device/emulator because PasscodeManager uses the Android Keystore and DataStore.
 * Note: this uses the app's real passcode storage, so running it clears any passcode set
 * in the app on that emulator.
 */
@RunWith(AndroidJUnit4::class)
class PasscodeManagerTest {

    private companion object {
        const val PASSCODE = "123456"
        const val WRONG = "654321"
        const val NEW_PASSCODE = "111222"
        const val MAX_ATTEMPTS = 5
        const val LOCKOUT_MS = 30_000L
    }

    // A clock the tests control, so the 30 second lockout can be skipped instead of waited out
    private var now = 1_000_000L
    private lateinit var manager: PasscodeManager

    private fun newManager() = PasscodeManager(
        InstrumentationRegistry.getInstrumentation().targetContext,
        clock = { now }
    )

    // BCrypt is deliberately slow (~0.3s+ per check on an emulator), so allow more than the default
    private fun test(body: suspend () -> Unit): TestResult = runTest(timeout = 60.seconds) { body() }

    private suspend fun failTimes(count: Int) = repeat(count) { manager.verifyPasscode(WRONG) }

    @Before
    fun setUp() = test {
        manager = newManager()
        manager.clearPasscode()
    }

    // ---------------------------------------------------------------- setting a passcode

    @Test
    fun noPasscodeIsSetAtFirst() = test {
        assertFalse(manager.isPasscodeSet())
        assertEquals(VerificationResult.NoPasscodeSet, manager.verifyPasscode(PASSCODE))
    }

    @Test
    fun aSixDigitPasscodeIsSaved() = test {
        assertTrue(manager.savePasscode(PASSCODE))
        assertTrue(manager.isPasscodeSet())
    }

    @Test
    fun passcodesThatAreNotSixDigitsAreRejected() = test {
        listOf("", "12345", "1234567", "12345a", "12 456", "abcdef").forEach { bad ->
            assertFalse("\"$bad\" should be rejected", manager.savePasscode(bad))
        }
        assertFalse(manager.isPasscodeSet())
    }

    // ---------------------------------------------------------------- checking a passcode

    @Test
    fun theCorrectPasscodeUnlocks() = test {
        manager.savePasscode(PASSCODE)
        assertEquals(VerificationResult.Success(previousFailedAttempts = 0), manager.verifyPasscode(PASSCODE))
    }

    @Test
    fun aWrongPasscodeIsRejectedAndCountsDown() = test {
        manager.savePasscode(PASSCODE)
        assertEquals(VerificationResult.InvalidPasscode(remainingAttempts = 4), manager.verifyPasscode(WRONG))
        assertEquals(VerificationResult.InvalidPasscode(remainingAttempts = 3), manager.verifyPasscode(WRONG))
        assertEquals(2, manager.getFailedAttemptsCount())
    }

    @Test
    fun unlockingReportsEarlierWrongAttemptsThenResetsTheCount() = test {
        manager.savePasscode(PASSCODE)
        failTimes(2)

        // The secure screen uses this to warn the owner that someone tried to get in
        assertEquals(VerificationResult.Success(previousFailedAttempts = 2), manager.verifyPasscode(PASSCODE))
        assertEquals(0, manager.getFailedAttemptsCount())
        assertEquals(VerificationResult.InvalidPasscode(remainingAttempts = 4), manager.verifyPasscode(WRONG))
    }

    // ---------------------------------------------------------------- lockout

    @Test
    fun fiveWrongAttemptsLockTheUserOut() = test {
        manager.savePasscode(PASSCODE)
        failTimes(MAX_ATTEMPTS - 1)

        assertEquals(VerificationResult.LockedOut(LOCKOUT_MS), manager.verifyPasscode(WRONG))
        assertEquals(LOCKOUT_MS, manager.getRemainingLockoutTime())
    }

    @Test
    fun evenTheCorrectPasscodeIsRefusedDuringALockout() = test {
        manager.savePasscode(PASSCODE)
        failTimes(MAX_ATTEMPTS)

        now += 10_000L
        assertEquals(VerificationResult.LockedOut(LOCKOUT_MS - 10_000L), manager.verifyPasscode(PASSCODE))
        assertEquals(LOCKOUT_MS - 10_000L, manager.getRemainingLockoutTime())
    }

    @Test
    fun theCorrectPasscodeWorksOnceTheLockoutEnds() = test {
        manager.savePasscode(PASSCODE)
        failTimes(MAX_ATTEMPTS)

        now += LOCKOUT_MS
        assertEquals(0L, manager.getRemainingLockoutTime())
        assertEquals(VerificationResult.Success(previousFailedAttempts = MAX_ATTEMPTS), manager.verifyPasscode(PASSCODE))
    }

    @Test
    fun aWrongPasscodeRightAfterALockoutLocksAgainStraightAway() = test {
        // Current behaviour: the count isn't reset by the lockout, only by a correct passcode
        manager.savePasscode(PASSCODE)
        failTimes(MAX_ATTEMPTS)

        now += LOCKOUT_MS
        assertEquals(VerificationResult.LockedOut(LOCKOUT_MS), manager.verifyPasscode(WRONG))
    }

    @Test
    fun wrongAttemptsAndLockoutSurviveAnAppRestart() = test {
        manager.savePasscode(PASSCODE)
        failTimes(MAX_ATTEMPTS)

        // A fresh manager reads the same saved state, like reopening the app
        manager = newManager()
        assertEquals(MAX_ATTEMPTS, manager.getFailedAttemptsCount())
        assertEquals(VerificationResult.LockedOut(LOCKOUT_MS), manager.verifyPasscode(PASSCODE))
    }

    @Test
    fun settingANewPasscodeClearsTheLockout() = test {
        manager.savePasscode(PASSCODE)
        failTimes(MAX_ATTEMPTS)

        manager.savePasscode(NEW_PASSCODE)
        assertEquals(0L, manager.getRemainingLockoutTime())
        assertEquals(0, manager.getFailedAttemptsCount())
        assertEquals(VerificationResult.Success(previousFailedAttempts = 0), manager.verifyPasscode(NEW_PASSCODE))
        assertEquals(VerificationResult.InvalidPasscode(remainingAttempts = 4), manager.verifyPasscode(PASSCODE))
    }

    // ---------------------------------------------------------------- logout / skip

    @Test
    fun clearingRemovesThePasscodeAndLockout() = test {
        manager.savePasscode(PASSCODE)
        failTimes(MAX_ATTEMPTS)
        manager.setSkippedPasscode(true)

        manager.clearPasscode()

        assertFalse(manager.isPasscodeSet())
        assertEquals(0, manager.getFailedAttemptsCount())
        assertEquals(0L, manager.getRemainingLockoutTime())
        assertFalse(manager.hasSkippedPasscode())
    }

    @Test
    fun skippingThePasscodeIsRemembered() = test {
        assertFalse(manager.hasSkippedPasscode())
        manager.setSkippedPasscode(true)
        assertTrue(newManager().hasSkippedPasscode())
    }
}
