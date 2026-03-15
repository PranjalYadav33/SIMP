package org.simpmusic.crashlytics

import android.content.Context
import com.maxrave.domain.data.player.PlayerError
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import io.sentry.Sentry
import io.sentry.android.core.SentryAndroid
import io.sentry.android.core.SentryAndroidOptions
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class CrashlyticsTest {

    @Before
    fun setUp() {
        mockkStatic(Sentry::class)
        mockkStatic(SentryAndroid::class)
        mockkStatic(android.util.Log::class)

        every { android.util.Log.d(any(), any()) } returns 0
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun testReportCrash() {
        val throwable = Throwable("Test Exception")

        every { Sentry.captureException(any()) } returns io.sentry.protocol.SentryId()

        reportCrash(throwable)

        verify { Sentry.captureException(throwable) }
    }

    @Test
    fun testConfigCrashlytics() {
        val context = mockk<Context>()
        val dsn = "https://example.com@sentry.io/12345"
        val optionsSlot = slot<Sentry.OptionsConfiguration<SentryAndroidOptions>>()

        every { SentryAndroid.init(eq(context), capture(optionsSlot)) } answers {
            val options = SentryAndroidOptions()
            optionsSlot.captured.configure(options)
        }

        configCrashlytics(context, dsn)

        verify { SentryAndroid.init(context, any<Sentry.OptionsConfiguration<SentryAndroidOptions>>()) }

        val options = SentryAndroidOptions()
        optionsSlot.captured.configure(options)
        assertEquals(dsn, options.dsn)
    }

    @Test
    fun testPushPlayerError() {
        val playerError = PlayerError(message = "Playback failed", errorCode = 101, errorCodeName = "ERROR_NETWORK")

        every { Sentry.withScope(any()) } answers {
            val callback = firstArg<io.sentry.ScopeCallback>()
            callback.run(mockk())
        }
        every { Sentry.captureMessage(any()) } returns io.sentry.protocol.SentryId()

        pushPlayerError(playerError)

        verify { Sentry.withScope(any()) }
        verify { Sentry.captureMessage("Player Error: Playback failed, code: 101, code name: ERROR_NETWORK") }
    }
}
