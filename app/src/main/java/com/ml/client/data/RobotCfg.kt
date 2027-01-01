package com.ml.client.data

import android.content.Context
import com.google.gson.Gson
import java.util.Calendar

/** AI + 防封 配置（整体 JSON 存一个 key，读写简单） */
data class RobotCfg(
    // ── AI ──
    var enabled: Boolean = false,
    var apiBase: String = "https://api.openai.com/v1",
    var apiKey: String = "",
    var model: String = "gpt-4o-mini",
    var persona: String = "",
    var tone: String = "默认",
    var temperature: Float = 0.85f,
    var maxTokens: Int = 160,
    var memTurns: Int = 12,          // 短期记忆：带最近多少轮对话
    var profOn: Boolean = true,      // 长期画像：每个聊天对象一份
    var profEvery: Int = 10,         // 每 N 轮提炼一次画像

    // ── 节奏（拟人化核心）──
    var delayMin: Int = 1500,        // 回复前最小等待 ms
    var delayMax: Int = 4500,        // 最大等待 ms
    var perCharMs: Int = 55,         // 每字打字时长 ms（叠加在延迟上）
    var readDelayMin: Int = 700,     // "看消息"的最小延迟
    var readDelayMax: Int = 2600,
    var splitChance: Int = 25,       // 分段发送概率 %

    // ── 频控 ──
    var hourlyLimit: Int = 12,       // 每小时最多回几条
    var dailyLimit: Int = 80,        // 每天最多回几条
    var peerCoolMin: Int = 3,        // 同一个人冷却（分钟）
    var skipChance: Int = 8,         // 随机不回概率 %

    // ── 时段 ──
    var nightOn: Boolean = true,
    var nightStart: String = "23:30",
    var nightEnd: String = "07:30",

    // ── 失败保护 ──
    var failLimit: Int = 3,          // 连续失败几次后进入冷却
    var failCoolMin: Int = 10,

    // ── 内容安全 ──
    var keywords: String = "加微信,加V,加QQ,加q,加我,多少钱,约,包养,转账,红包,私聊,微信号",
    var dupThreshold: Int = 80,      // 与最近说的话相似度≥N% 时改写/跳过

    // ── 自动捞瓶 ──
    var autoPick: Boolean = false,
    var pickMin: Int = 8,            // 间隔下限（分钟）
    var pickMax: Int = 20,           // 间隔上限（分钟）
    var autoLove: Int = 2,           // 每轮最多喜欢几个
    var loveDaily: Int = 60,         // 每日喜欢上限
    var pickGreet: Boolean = false,  // 捞到后自动打招呼
    var greetMax: Int = 1,           // 每轮最多打招呼几个
    var greetDaily: Int = 10         // 每日打招呼上限
)

class RobotStore(ctx: Context) {
    private val sp = ctx.getSharedPreferences("robot", Context.MODE_PRIVATE)
    private val gson = Gson()

    var cfg: RobotCfg = load()
        private set

    private fun load(): RobotCfg = try {
        val s = sp.getString("cfg", null)
        if (s.isNullOrBlank()) RobotCfg() else gson.fromJson(s, RobotCfg::class.java)
    } catch (e: Exception) { RobotCfg() }

    fun save(c: RobotCfg = cfg) {
        cfg = c
        sp.edit().putString("cfg", gson.toJson(c)).apply()
    }

    fun update(block: (RobotCfg) -> Unit) {
        val c = cfg.copy()
        block(c)
        save(c)
    }

    /** 今日已回条数（按日期重置） */
    var today: Int
        get() = if (sp.getString("day", "") == todayKey()) sp.getInt("today", 0) else 0
        set(v) = sp.edit().putString("day", todayKey()).putInt("today", v).apply()

    /** 本小时已回条数（按小时重置） */
    var hourCount: Int
        get() = if (sp.getString("hk", "") == hourKey()) sp.getInt("hc", 0) else 0
        set(v) = sp.edit().putString("hk", hourKey()).putInt("hc", v).apply()

    fun todayKey(): String {
        val c = Calendar.getInstance()
        return "${c.get(Calendar.YEAR)}-${c.get(Calendar.DAY_OF_YEAR)}"
    }

    fun hourKey(): String {
        val c = Calendar.getInstance()
        return "${c.get(Calendar.DAY_OF_YEAR)}-${c.get(Calendar.HOUR_OF_DAY)}"
    }
}
