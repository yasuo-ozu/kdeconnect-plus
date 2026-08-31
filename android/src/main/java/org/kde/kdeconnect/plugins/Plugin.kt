/*
 * Minimal stub of KDE Connect's Plugin base class for standalone builds.
 * Mirrors the real Plugin API surface used by ApkInstallPlugin.
 */
package org.kde.kdeconnect.plugins

import android.app.Activity
import android.content.Context
import android.os.Build
import org.kde.kdeconnect.Device
import org.kde.kdeconnect.NetworkPacket

abstract class Plugin {
    protected lateinit var device: Device
    protected lateinit var context: Context

    fun setContext(context: Context, device: Device?) {
        this.context = context
        if (device != null) {
            this.device = device
        }
    }

    data class PluginUiButton(
        val name: String,
        val iconRes: Int,
        val onClick: (Activity) -> Unit
    )

    open fun getUiButtons(): List<PluginUiButton> = listOf()

    val pluginKey: String = this.javaClass.simpleName

    abstract val displayName: String
    abstract val description: String

    open val isEnabledByDefault: Boolean = true

    open fun onCreate(): Boolean = true
    open fun onDestroy() {}
    open fun onPacketReceived(np: NetworkPacket): Boolean = false

    abstract val supportedPacketTypes: Array<String>
    abstract val outgoingPacketTypes: Array<String>

    open val minSdk: Int = Build.VERSION_CODES.BASE
    open fun hasSettings(): Boolean = false
    open fun listensToUnpairedDevices(): Boolean = false

    companion object {
        @JvmStatic
        fun getPluginKey(p: Class<out Plugin>): String = p.simpleName
    }
}
