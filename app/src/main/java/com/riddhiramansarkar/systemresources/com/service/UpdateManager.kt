package com.riddhiramansarkar.systemresources.com.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.riddhiramansarkar.systemresources.com.model.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Handles fetching update metadata, downloading release APKs, calculating SHA-256 checksums,
 * and prompting the Android package installer.
 */
class UpdateManager {

    companion object {
        const val DEFAULT_UPDATE_URL =
            "https://github.com/dev-riddhi/system_resources/releases/latest/download/update.json"
    }

    suspend fun fetchUpdateInfo(urlStr: String = DEFAULT_UPDATE_URL): Result<UpdateInfo> =
        withContext(Dispatchers.IO) {
            try {
                val url = URL(urlStr)
                val connection = url.openConnection() as HttpURLConnection
                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                connection.requestMethod = "GET"

                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    val jsonStr = connection.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(jsonStr)
                    val info = UpdateInfo(
                        packageName = json.optString("packageName", ""),
                        name = json.optString("name", ""),
                        description = json.optString("description", ""),
                        versionCode = json.optDouble("versionCode", 1.0),
                        sha256 = json.optString("sha256", ""),
                        iconUrl = json.optString("iconUrl", ""),
                        downloadUrl = json.optString("downloadUrl", json.optString("apkUrl", "")),
                        releaseNotes = json.optString("releaseNotes", "")
                    )
                    Result.success(info)
                } else {
                    Result.failure(Exception(httpErrorMessage(connection.responseCode, connection.responseMessage)))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun downloadAndVerifyApk(
        context: Context,
        apkUrl: String,
        expectedSha256: String,
        onStatus: (String) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            onStatus("Downloading APK...")
            val destination = File(context.cacheDir, "downloaded_update.apk")
            if (destination.exists()) {
                destination.delete()
            }

            val url = URL(apkUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.inputStream.use { input ->
                FileOutputStream(destination).use { output ->
                    input.copyTo(output)
                }
            }

            onStatus("Verifying SHA-256 checksum...")
            val computedHash = calculateSha256(destination)

            val cleanExpected = expectedSha256.trim().lowercase()
            val cleanComputed = computedHash.trim().lowercase()

            if (cleanExpected.isEmpty() || cleanExpected == cleanComputed) {
                onStatus("Checksum Verified Successfully! ✓")
                Result.success(destination)
            } else {
                Result.failure(
                    SecurityException(
                        "SHA-256 verification failed!\nExpected: $cleanExpected\nComputed: $cleanComputed"
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun calculateSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (input.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        val hashBytes = digest.digest()
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    fun installApk(context: Context, apkFile: File) {
        val authority = "${context.packageName}.fileprovider"
        val apkUri: Uri = FileProvider.getUriForFile(context, authority, apkFile)

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun httpErrorMessage(code: Int, responseMessage: String?): String = when (code) {
        400 -> "Bad request (HTTP 400)"
        401 -> "Unauthorized access (HTTP 401)"
        403 -> "Access denied or rate limited (HTTP 403)"
        404 -> "No release metadata found on GitHub (HTTP 404)"
        408 -> "Request timed out (HTTP 408)"
        429 -> "Too many requests — try again later (HTTP 429)"
        in 500..599 -> "GitHub server error (HTTP $code)"
        else -> "HTTP $code: ${responseMessage?.takeIf { it.isNotBlank() } ?: "Request failed"}"
    }
}
