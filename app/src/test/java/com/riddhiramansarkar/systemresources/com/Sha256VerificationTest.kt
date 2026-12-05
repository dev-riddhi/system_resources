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
}
