/*
 * SPDX-FileCopyrightText: 2026 yasuo-ozu
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */
package org.kde.kdeconnect.plugins.apkinstall

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import org.kde.kdeconnect.NetworkPacket
import org.kde.kdeconnect.plugins.Plugin
import org.kde.kdeconnect.plugins.PluginFactory.LoadablePlugin
import java.io.File
import java.io.FileOutputStream

@LoadablePlugin
class ApkInstallPlugin : Plugin() {

    override val displayName: String
        get() = "APK Install"

    override val description: String
        get() = "Receive and install APK files from your computer"

    override val isEnabledByDefault: Boolean = false

    override val supportedPacketTypes: Array<String> = arrayOf(
        PACKET_TYPE_APK_INSTALL,
        PACKET_TYPE_APK_INSTALL_REQUEST,
    )

    override val outgoingPacketTypes: Array<String> = arrayOf(
        PACKET_TYPE_APK_INSTALL_RESPONSE,
    )

    override val minSdk: Int = Build.VERSION_CODES.O

    override fun onCreate(): Boolean {
        val apkDir = getApkStorageDir()
        if (!apkDir.exists()) {
            apkDir.mkdirs()
        }
        return true
    }

    override fun onDestroy() {
        cleanupOldApks()
    }

    override fun onPacketReceived(np: NetworkPacket): Boolean {
        when (np.type) {
            PACKET_TYPE_APK_INSTALL -> return handleApkInstall(np)
            PACKET_TYPE_APK_INSTALL_REQUEST -> return handleInstallRequest(np)
        }
        return false
    }

    private fun handleInstallRequest(np: NetworkPacket): Boolean {
        val packageName = np.getString("packageName", "")
        val action = np.getString("action", "install")

        when (action) {
            "query" -> {
                val response = NetworkPacket(PACKET_TYPE_APK_INSTALL_RESPONSE)
                response["packageName"] = packageName
                response["installed"] = isPackageInstalled(packageName)
                response["canInstallApks"] = canInstallFromUnknownSources()
                device.sendPacket(response)
                return true
            }
            "list" -> {
                val response = NetworkPacket(PACKET_TYPE_APK_INSTALL_RESPONSE)
                response["action"] = "list"
                response["packages"] = getInstalledPackages()
                device.sendPacket(response)
                return true
            }
        }
        return false
    }

    private fun handleApkInstall(np: NetworkPacket): Boolean {
        val filename = np.getString("filename", "received.apk")

        if (!canInstallFromUnknownSources()) {
            sendError("Permission denied: enable 'Install unknown apps' for KDE Connect")
            promptUnknownSourcesPermission()
            return false
        }

        if (!np.hasPayload()) {
            sendError("No APK payload attached to packet")
            return false
        }

        val apkFile = File(getApkStorageDir(), sanitizeFilename(filename))

        try {
            np.payload.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    input.copyTo(output)
                }
            }

            sendStatus("downloaded", filename)
            triggerInstall(apkFile)
            sendStatus("install_prompted", filename)
            return true

        } catch (e: Exception) {
            Log.e(TAG, "Failed to receive APK", e)
            sendError("Failed to receive APK: ${e.message}")
            apkFile.delete()
            return false
        }
    }

    private fun triggerInstall(apkFile: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
        }

        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch installer", e)
            sendError("Failed to launch installer: ${e.message}")
        }
    }

    private fun promptUnknownSourcesPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Cannot open unknown sources settings", e)
            }
        }
    }

    private fun canInstallFromUnknownSources(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            @Suppress("DEPRECATION")
            Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.INSTALL_NON_MARKET_APPS, 0
            ) == 1
        }
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    private fun getInstalledPackages(): String {
        val pm = context.packageManager
        return pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
            .joinToString(",") { it.packageName }
    }

    private fun sendStatus(status: String, filename: String) {
        val np = NetworkPacket(PACKET_TYPE_APK_INSTALL_RESPONSE)
        np["status"] = status
        np["filename"] = filename
        device.sendPacket(np)
    }

    private fun sendError(message: String) {
        val np = NetworkPacket(PACKET_TYPE_APK_INSTALL_RESPONSE)
        np["error"] = message
        device.sendPacket(np)
    }

    private fun getApkStorageDir(): File {
        return File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "kdeconnect-apks")
    }

    private fun sanitizeFilename(name: String): String {
        return name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    }

    private fun cleanupOldApks() {
        val dir = getApkStorageDir()
        if (dir.exists()) {
            val cutoff = System.currentTimeMillis() - APK_RETENTION_MS
            dir.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }
        }
    }

    override fun getUiButtons(): List<PluginUiButton> = listOf(
        PluginUiButton("Check permissions", android.R.drawable.ic_dialog_info) { activity ->
            if (canInstallFromUnknownSources()) {
                Toast.makeText(activity, "APK install permission granted", Toast.LENGTH_SHORT).show()
            } else {
                promptUnknownSourcesPermission()
            }
        }
    )

    companion object {
        private const val TAG = "ApkInstallPlugin"
        const val PACKET_TYPE_APK_INSTALL = "kdeconnect.apkinstall"
        const val PACKET_TYPE_APK_INSTALL_REQUEST = "kdeconnect.apkinstall.request"
        const val PACKET_TYPE_APK_INSTALL_RESPONSE = "kdeconnect.apkinstall.response"
        private const val APK_RETENTION_MS = 24 * 60 * 60 * 1000L // 24h
    }
}
