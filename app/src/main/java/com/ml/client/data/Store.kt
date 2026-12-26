package com.ml.client.data

import android.content.Context
import android.content.SharedPreferences
import java.util.UUID

class Store(ctx: Context) {
    private val sp: SharedPreferences = ctx.getSharedPreferences("mlclient", Context.MODE_PRIVATE)

    var deviceId: String
        get() {
            val v = sp.getString("d", null)
            if (v.isNullOrBlank()) {
                val nd = genDeviceId()
                sp.edit().putString("d", nd).apply()
                return nd
            }
            return v
        }
        set(value) = sp.edit().putString("d", value).apply()

    var token: String
        get() = sp.getString("token", "") ?: ""
        set(v) = sp.edit().putString("token", v).apply()

    var sig: String
        get() = sp.getString("sig", "") ?: ""
        set(v) = sp.edit().putString("sig", v).apply()

    var userId: Int
        get() = sp.getInt("uid", 0)
        set(v) = sp.edit().putInt("uid", v).apply()

    var nickname: String
        get() = sp.getString("nick", "") ?: ""
        set(v) = sp.edit().putString("nick", v).apply()

    var avatar: String
        get() = sp.getString("avatar", "") ?: ""
        set(v) = sp.edit().putString("avatar", v).apply()

    var phone: String
        get() = sp.getString("phone", "") ?: ""
        set(v) = sp.edit().putString("phone", v).apply()

    val isLogin: Boolean get() = token.isNotBlank() && userId > 0

    fun saveLogin(d: LoginData, p: String) {
        token = d.token
        sig = d.sig
        userId = d.id
        nickname = d.nickname
        avatar = d.avatar
        phone = p
    }

    fun logout() {
        sp.edit().remove("token").remove("sig").remove("uid").remove("nick").remove("avatar").apply()
    }

    /** 重新生成设备指纹（等于换一台"新设备"） */
    fun rotateDevice(): String {
        val nd = genDeviceId()
        deviceId = nd
        return nd
    }

    companion object {
        fun genDeviceId(): String {
            val hex = "0123456789abcdef"
            val sb = StringBuilder()
            val r = java.security.SecureRandom()
            repeat(16) { sb.append(hex[r.nextInt(16)]) }
            return sb.toString()
        }
        fun newTrace(): String = UUID.randomUUID().toString().replace("-", "")
    }
}
