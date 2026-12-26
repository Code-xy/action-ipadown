package com.ml.client.core

import com.ml.client.data.RobotCfg
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

/**
 * 防封引擎：所有"像不像真人"的判断都在这里。
 * 依据实测结论 —— 服务端看的是节奏、频次、在线时段、内容重复度。
 */
object AntiBan {

    private data class PeerState(
        var lastReplyAt: Long = 0L,
        var lastTexts: MutableList<String> = mutableListOf(),
        var failStreak: Int = 0,
        var coolUntil: Long = 0L
    )

    private val states = ConcurrentHashMap<String, PeerState>()

    private fun state(peer: String) = states.getOrPut(peer) { PeerState() }

    /** 能否回复；返回 null 表示可以，否则返回原因 */
    fun blockReason(cfg: RobotCfg, peer: String, hourly: Int, daily: Int): String? {
        if (!cfg.enabled) return "总开关关闭"
        if (cfg.dailyLimit > 0 && daily >= cfg.dailyLimit) return "已达每日上限 ${cfg.dailyLimit}"
        if (cfg.hourlyLimit > 0 && hourly >= cfg.hourlyLimit) return "已达每小时上限 ${cfg.hourlyLimit}"
        if (cfg.nightOn && inNight(cfg.nightStart, cfg.nightEnd)) return "夜间静默 ${cfg.nightStart}-${cfg.nightEnd}"
        val st = state(peer)
        val now = System.currentTimeMillis()
        if (st.coolUntil > now) return "冷却中 ${(st.coolUntil - now) / 1000}s"
        if (st.lastReplyAt > 0 && now - st.lastReplyAt < cfg.peerCoolMin * 60_000L)
            return "同一人 ${cfg.peerCoolMin} 分钟内已回过"
        if (cfg.skipChance > 0 && Random.nextInt(100) < cfg.skipChance) return "拟人化随机不回"
        return null
    }

    fun readDelay(cfg: RobotCfg): Long =
        Random.nextLong(cfg.readDelayMin.toLong(), cfg.readDelayMax.toLong() + 1)

    fun typingDelay(cfg: RobotCfg, text: String): Long {
        val base = Random.nextLong(cfg.delayMin.toLong(), cfg.delayMax.toLong() + 1)
        return base + text.length.toLong() * cfg.perCharMs
    }

    fun split(cfg: RobotCfg, text: String): List<String> {
        if (text.length < 8 || Random.nextInt(100) >= cfg.splitChance) return listOf(text)
        val marks = listOf("，", "。", "！", "？", "~", "…")
        val idx = text.indices.filter { text[it] in marks && it >= 4 && it < text.length - 3 }
        if (idx.isEmpty()) return listOf(text)
        val cut = idx[Random.nextInt(idx.size)]
        val a = text.substring(0, cut + 1).trim()
        val b = text.substring(cut + 1).trim()
        return if (a.isNotEmpty() && b.isNotEmpty()) listOf(a, b) else listOf(text)
    }

    fun risky(cfg: RobotCfg, text: String): String? {
        val words = cfg.keywords.split(",", "，").map { it.trim() }.filter { it.isNotEmpty() }
        for (w in words) {
            if (text.contains(w, ignoreCase = true)) return w
        }
        if (Regex("(?i)(wx|vx|v信|qq)\\s*[:：]?\\s*[a-z0-9_]{5,}").containsMatchIn(text)) return "联系方式样式"
        if (Regex("1[3-9]\\d{9}").containsMatchIn(text)) return "手机号"
        return null
    }

    fun similarity(peer: String, text: String): Int {
        val st = state(peer)
        if (st.lastTexts.isEmpty()) return 0
        return st.lastTexts.maxOf { sim(it, text) }
    }

    fun remember(peer: String, text: String) {
        val st = state(peer)
        st.lastTexts.add(text)
        st.lastReplyAt = System.currentTimeMillis()
        if (st.lastTexts.size > 8) st.lastTexts.removeAt(0)
    }

    fun onFail(peer: String, cfg: RobotCfg) {
        val st = state(peer)
        st.failStreak += 1
        if (st.failStreak >= cfg.failLimit) {
            st.coolUntil = System.currentTimeMillis() + cfg.failCoolMin * 60_000L
            st.failStreak = 0
        }
    }

    fun onSuccess(peer: String) {
        state(peer).failStreak = 0
    }

    private fun sim(a: String, b: String): Int {
        if (a == b) return 100
        if (a.length < 2 || b.length < 2) return 0
        fun grams(s: String): Set<String> {
            val set = HashSet<String>()
            for (i in 0 until s.length - 1) set.add(s.substring(i, i + 2))
            return set
        }
        val ga = grams(a); val gb = grams(b)
        val inter = ga.count { gb.contains(it) }
        val union = ga.size + gb.size - inter
        return if (union == 0) 0 else inter * 100 / union
    }

    fun inNight(start: String, end: String): Boolean {
        val now = Calendar.getInstance()
        val cur = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val s = parse(start) ?: return false
        val e = parse(end) ?: return false
        return if (s <= e) cur in s until e else (cur >= s || cur < e)
    }

    private fun parse(t: String): Int? {
        val p = t.split(":")
        if (p.size != 2) return null
        val h = p[0].toIntOrNull() ?: return null
        val m = p[1].toIntOrNull() ?: return null
        return h * 60 + m
    }
}
