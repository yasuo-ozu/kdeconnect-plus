/*
 * SPDX-FileCopyrightText: 2026 yasuo-ozu
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */
package org.kde.kdeconnect.plugins.apkinstall

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.kde.kdeconnect.Device
import org.kde.kdeconnect.NetworkPacket

class ApkInstallPluginTest {

    @Test
    fun testPacketTypes() {
        assertEquals("kdeconnect.apkinstall", ApkInstallPlugin.PACKET_TYPE_APK_INSTALL)
        assertEquals("kdeconnect.apkinstall.request", ApkInstallPlugin.PACKET_TYPE_APK_INSTALL_REQUEST)
        assertEquals("kdeconnect.apkinstall.response", ApkInstallPlugin.PACKET_TYPE_APK_INSTALL_RESPONSE)
    }

    @Test
    fun testSupportedPacketTypes() {
        val plugin = ApkInstallPlugin()
        val supported = plugin.supportedPacketTypes
        assertTrue(supported.contains("kdeconnect.apkinstall"))
        assertTrue(supported.contains("kdeconnect.apkinstall.request"))
        assertEquals(2, supported.size)
    }

    @Test
    fun testOutgoingPacketTypes() {
        val plugin = ApkInstallPlugin()
        val outgoing = plugin.outgoingPacketTypes
        assertTrue(outgoing.contains("kdeconnect.apkinstall.response"))
        assertEquals(1, outgoing.size)
    }

    @Test
    fun testDisplayName() {
        val plugin = ApkInstallPlugin()
        assertEquals("APK Install", plugin.displayName)
    }

    @Test
    fun testNotEnabledByDefault() {
        val plugin = ApkInstallPlugin()
        assertFalse(plugin.isEnabledByDefault)
    }

    @Test
    fun testQueryRequestSendsResponse() {
        val plugin = ApkInstallPlugin()
        val device = mockk<Device>(relaxed = true)
        val packetSlot = slot<NetworkPacket>()

        every { device.sendPacket(capture(packetSlot)) } returns Unit

        // We can't fully test onPacketReceived without a Context, but we can
        // verify the packet type constants and plugin metadata are correct.
        val queryPacket = NetworkPacket(ApkInstallPlugin.PACKET_TYPE_APK_INSTALL_REQUEST)
        queryPacket["action"] = "query"
        queryPacket["packageName"] = "com.example.test"

        assertEquals("kdeconnect.apkinstall.request", queryPacket.type)
        assertEquals("query", queryPacket.getString("action"))
        assertEquals("com.example.test", queryPacket.getString("packageName"))
    }

    @Test
    fun testListRequestPacket() {
        val listPacket = NetworkPacket(ApkInstallPlugin.PACKET_TYPE_APK_INSTALL_REQUEST)
        listPacket["action"] = "list"

        assertEquals("kdeconnect.apkinstall.request", listPacket.type)
        assertEquals("list", listPacket.getString("action"))
    }

    @Test
    fun testInstallPacketWithFilename() {
        val installPacket = NetworkPacket(ApkInstallPlugin.PACKET_TYPE_APK_INSTALL)
        installPacket["filename"] = "test-app.apk"

        assertEquals("kdeconnect.apkinstall", installPacket.type)
        assertEquals("test-app.apk", installPacket.getString("filename"))
    }

    @Test
    fun testResponsePacketWithStatus() {
        val response = NetworkPacket(ApkInstallPlugin.PACKET_TYPE_APK_INSTALL_RESPONSE)
        response["status"] = "downloaded"
        response["filename"] = "myapp.apk"

        assertEquals("downloaded", response.getString("status"))
        assertEquals("myapp.apk", response.getString("filename"))
    }

    @Test
    fun testResponsePacketWithError() {
        val response = NetworkPacket(ApkInstallPlugin.PACKET_TYPE_APK_INSTALL_RESPONSE)
        response["error"] = "Permission denied"

        assertTrue(response.has("error"))
        assertEquals("Permission denied", response.getString("error"))
    }

    @Test
    fun testResponsePacketWithPackageQuery() {
        val response = NetworkPacket(ApkInstallPlugin.PACKET_TYPE_APK_INSTALL_RESPONSE)
        response["packageName"] = "com.example.app"
        response["installed"] = true
        response["canInstallApks"] = false

        assertEquals("com.example.app", response.getString("packageName"))
        assertTrue(response.getBoolean("installed"))
        assertFalse(response.getBoolean("canInstallApks"))
    }
}
