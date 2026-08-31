/*
 * Minimal stub of KDE Connect's Device for standalone plugin builds.
 */
package org.kde.kdeconnect

open class Device {
    open fun sendPacket(np: NetworkPacket) {}
    open fun onPluginsChanged() {}

    open val deviceId: String = ""
    open val name: String = ""
    open val isReachable: Boolean = false
}
