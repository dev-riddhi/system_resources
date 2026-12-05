package com.riddhiramansarkar.systemresources.com

import com.riddhiramansarkar.systemresources.com.service.UpdateManager
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class Sha256VerificationTest {

    @Test
    fun testSha256Calculation() {
        val updateManager = UpdateManager()
        val tempFile = File.createTempFile("sha_test", ".tmp")
        tempFile.writeText("Hello System Resources SHA256 Test")

        val hash = updateManager.calculateSha256(tempFile)
        tempFile.delete()

        // Verify SHA-256 is 64 hex characters long
        assertEquals(64, hash.length)
    }

    @Test
    fun testKnownSha256Hash() {
        val updateManager = UpdateManager()
        val tempFile = File.createTempFile("sha_known", ".tmp")
        tempFile.writeText("hello")

        val hash = updateManager.calculateSha256(tempFile)
        tempFile.delete()

        assertEquals(
            "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
            hash
        )
    }

    @Test
    fun testEmptyFileSha256Hash() {
        val updateManager = UpdateManager()
        val tempFile = File.createTempFile("sha_empty", ".tmp")

        val hash = updateManager.calculateSha256(tempFile)
        tempFile.delete()

        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            hash
        )
    }

    @Test
    fun testDefaultUpdateUrl() {
        assertEquals(
            "https://github.com/dev-riddhi/system_resources/releases/latest/download/update.json",
            UpdateManager.DEFAULT_UPDATE_URL
        )
    }
}
