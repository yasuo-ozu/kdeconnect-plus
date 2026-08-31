/*
 * SPDX-FileCopyrightText: 2026 yasuo-ozu
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */
package org.kde.kdeconnect.plugins.apkinstall

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ApkInstallInstrumentedTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
    }

    @Test
    fun testPluginPacketTypeConstants() {
        assertEquals("kdeconnect.apkinstall", ApkInstallPlugin.PACKET_TYPE_APK_INSTALL)
        assertEquals("kdeconnect.apkinstall.request", ApkInstallPlugin.PACKET_TYPE_APK_INSTALL_REQUEST)
        assertEquals("kdeconnect.apkinstall.response", ApkInstallPlugin.PACKET_TYPE_APK_INSTALL_RESPONSE)
    }

    @Test
    fun testApkStorageDirectoryCreation() {
        val apkDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
            "kdeconnect-apks"
        )
        if (apkDir.exists()) {
            apkDir.deleteRecursively()
        }
        assertFalse(apkDir.exists())

        assertTrue(apkDir.mkdirs())
        assertTrue(apkDir.exists())
        assertTrue(apkDir.isDirectory)

        apkDir.deleteRecursively()
    }

    @Test
    fun testPackageInstalledCheck() {
        val pm = context.packageManager

        // The test app itself should be installed
        val testPackage = context.packageName
        var found = true
        try {
            pm.getPackageInfo(testPackage, 0)
        } catch (e: PackageManager.NameNotFoundException) {
            found = false
        }
        assertTrue("Test app package should be installed", found)

        // A non-existent package should not be found
        var notFound = false
        try {
            pm.getPackageInfo("com.nonexistent.fake.package.xyz", 0)
        } catch (e: PackageManager.NameNotFoundException) {
            notFound = true
        }
        assertTrue("Non-existent package should not be found", notFound)
    }

    @Test
    fun testFilenameSanitization() {
        val dangerous = "../../../etc/passwd"
        val sanitized = dangerous.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        assertFalse(sanitized.contains("/"))
        assertFalse(sanitized.contains(".."))
        assertEquals("______etc_passwd", sanitized)
    }

    @Test
    fun testFilenameSanitizationPreservesValidNames() {
        val valid = "my-app_v1.2.3.apk"
        val sanitized = valid.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        assertEquals(valid, sanitized)
    }

    @Test
    fun testApkFileWriteAndCleanup() {
        val apkDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
            "kdeconnect-apks"
        )
        apkDir.mkdirs()

        val testFile = File(apkDir, "test-dummy.apk")
        testFile.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04)) // ZIP magic
        assertTrue(testFile.exists())
        assertEquals(4, testFile.length())

        // Cleanup: files older than threshold should be removed
        testFile.setLastModified(System.currentTimeMillis() - 25 * 60 * 60 * 1000) // 25h ago
        val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000
        apkDir.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }
        assertFalse("Old APK should be cleaned up", testFile.exists())

        apkDir.deleteRecursively()
    }

    @Test
    fun testRecentApkNotCleaned() {
        val apkDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
            "kdeconnect-apks"
        )
        apkDir.mkdirs()

        val testFile = File(apkDir, "recent.apk")
        testFile.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04))
        // lastModified is now (recent) — should NOT be cleaned
        val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000
        apkDir.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }
        assertTrue("Recent APK should not be cleaned up", testFile.exists())

        testFile.delete()
        apkDir.deleteRecursively()
    }

    @Test
    fun testUnknownSourcesPermissionQueryable() {
        // On API 26+ (O), canRequestPackageInstalls() should be callable
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Just verify it doesn't throw — on emulator, it returns false
            val canInstall = context.packageManager.canRequestPackageInstalls()
            assertNotNull(canInstall)
        }
    }

    @Test
    fun testInstalledPackagesList() {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        assertTrue("Should have at least some installed apps", apps.isNotEmpty())

        val launchable = apps.filter { pm.getLaunchIntentForPackage(it.packageName) != null }
        // Emulator always has at least Settings
        assertTrue("Emulator should have launchable apps", launchable.isNotEmpty())
    }
}
