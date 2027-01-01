package com.ml.client.data

import android.content.Context

/** 每个聊天对象的长期画像（永不过期，除非手动清） */
class ProfileStore(ctx: Context) {
    private val sp = ctx.getSharedPreferences("profiles", Context.MODE_PRIVATE)

    fun get(peer: String): String = sp.getString(peer, "") ?: ""

    fun put(peer: String, text: String) {
        sp.edit().putString(peer, text.take(500)).apply()
    }

    fun clear(peer: String) = sp.edit().remove(peer).apply()

    /** 记录轮数，用于「每 N 轮提炼一次」 */
    fun bumpTurns(peer: String): Int {
        val n = (sp.getInt("turns_" + peer, 0)) + 1
        sp.edit().putInt("turns_" + peer, n).apply()
        return n
    }

    fun turns(peer: String): Int = sp.getInt("turns_" + peer, 0)
}
