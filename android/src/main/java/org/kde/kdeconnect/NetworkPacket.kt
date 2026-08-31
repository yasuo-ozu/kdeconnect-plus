/*
 * Minimal stub of KDE Connect's NetworkPacket for standalone plugin builds.
 * In the full kdeconnect-android tree, this file is not used — the real
 * NetworkPacket class takes precedence.
 */
package org.kde.kdeconnect

import org.json.JSONObject

class NetworkPacket(val type: String) {
    private val body = JSONObject()
    private var _payload: Payload? = null

    val payload: Payload
        get() = _payload ?: throw IllegalStateException("No payload attached")

    fun hasPayload(): Boolean = _payload != null

    fun setPayload(payload: Payload) {
        _payload = payload
    }

    operator fun set(key: String, value: String) {
        body.put(key, value)
    }

    operator fun set(key: String, value: Boolean) {
        body.put(key, value)
    }

    operator fun set(key: String, value: Int) {
        body.put(key, value)
    }

    operator fun set(key: String, value: Long) {
        body.put(key, value)
    }

    fun getString(key: String, default: String = ""): String =
        if (body.has(key)) body.getString(key) else default

    fun getBoolean(key: String, default: Boolean = false): Boolean =
        if (body.has(key)) body.getBoolean(key) else default

    fun getInt(key: String, default: Int = 0): Int =
        if (body.has(key)) body.getInt(key) else default

    fun getLong(key: String, default: Long = 0): Long =
        if (body.has(key)) body.getLong(key) else default

    fun has(key: String): Boolean = body.has(key)

    fun serialize(): String {
        val root = JSONObject()
        root.put("id", System.currentTimeMillis())
        root.put("type", type)
        root.put("body", body)
        return root.toString()
    }

    class Payload(val inputStream: java.io.InputStream, val payloadSize: Long = -1)

    companion object {
        fun unserialize(json: String): NetworkPacket {
            val root = JSONObject(json)
            val np = NetworkPacket(root.getString("type"))
            val bodyObj = root.getJSONObject("body")
            for (key in bodyObj.keys()) {
                when (val v = bodyObj.get(key)) {
                    is String -> np[key] = v
                    is Boolean -> np[key] = v
                    is Int -> np[key] = v
                    is Long -> np[key] = v
                }
            }
            return np
        }
    }
}
