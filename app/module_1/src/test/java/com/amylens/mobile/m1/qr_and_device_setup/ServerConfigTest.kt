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

    @Test(expected = IllegalArgumentException::class)
    fun `saveConfig throws exception for blank API key`() {
        ServerConfigRepository.saveConfig(context, "https://valid.url", "")
    }

    @Test
    fun `saveConfig successfully persists URL and Key`() {
        val validUrl = "https://amylens.example.com"
        val validKey = "test_secret_123"
        
        ServerConfigRepository.saveConfig(context, validUrl, validKey)
        
        assertEquals(validUrl, ServerConfigRepository.getHostUrl(context))
        assertEquals(validKey, ServerConfigRepository.getApiKey(context))
        assertTrue(ServerConfigRepository.isConfigured(context))
    }

    @Test
    fun `isConfigured returns false if only URL is present`() {
        // Clear prefs first
        context.getSharedPreferences("amylens_config", Context.MODE_PRIVATE).edit().clear().commit()
        
        ServerConfigRepository.saveHostUrl(context, "https://valid.url")
        assertFalse("Should not be configured without API Key", ServerConfigRepository.isConfigured(context))
    }
}