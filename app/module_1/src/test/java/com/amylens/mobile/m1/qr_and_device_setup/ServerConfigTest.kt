package com.amylens.mobile.m1.qr_and_device_setup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ServerConfigTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `invalid host string fails validation`() {
        val invalidUrls = listOf("", "not_a_url", "ftp://wrong.com", "http://")
        for (url in invalidUrls) {
            assertFalse("Expected '$url' to fail validation", ServerConfigRepository.isValidHostUrl(url))
        }
    }

    @Test
    fun `valid host string passes validation and writes to SharedPreferences`() {
        val validUrl = "https://amylens.example.com"
        assertTrue(ServerConfigRepository.isValidHostUrl(validUrl))
        ServerConfigRepository.saveHostUrl(context, validUrl)
        val retrieved = ServerConfigRepository.getHostUrl(context)
        assertEquals(validUrl, retrieved)
    }
}