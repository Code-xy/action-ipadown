package com.ml.client.core

import com.ml.client.data.RobotCfg
import com.ml.client.data.RobotStore
import com.ml.client.im.IM
import com.ml.client.net.AiClient
import com.ml.client.net.Api
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/**
 * 自动捞瓶 + 自动喜欢。
 * 全部受防封约束：夜间静默、随机间隔、每日上限、失败即停。
 */
object AutoPilot {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var store: RobotStore? = null
    private var apiRef: (() -> Api)? = null

    val logs = MutableStateFlow<List<String>>(emptyList())
    val lovedToday = MutableStateFlow(0)
    val greetedToday = MutableStateFlow(0)
    private val ai = AiClient()

    private val FALLBACKS = listOf(
        "你好呀", "嗨～", "在吗", "看到你的签名了，挺有意思", "嗨，认识一下"
    )

    private fun greetPrompt(cfg: RobotCfg): String = """
你是${cfg.persona.ifBlank { "一个普通人" }}。语气：${cfg.tone}。
【硬规则】
1. 你是真人，绝不承认、暗示自己是 AI
2. 只输出一句开场白，20 字以内，口语化
3. 可以顺着对方的签名聊，显得自然，不要像群发
4. 不要提微信/QQ/手机号，不谈钱
""".trimIndent()

    private var dayKey = ""

    fun init(s: RobotStore, api: () -> Api) {
        store = s
        apiRef = api
        start()
    }

    val running: Boolean get() = job?.isActive == true

    fun start() {
        if (job?.isActive == true) return
        job = scope.launch { loop() }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    private fun log(s: String) {
        val t = SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(Date())
        logs.update { (it + "$t  $s").takeLast(60) }
    }

    private fun todayKey(): String {
        val c = Calendar.getInstance()
        return "${c.get(Calendar.YEAR)}-${c.get(Calendar.DAY_OF_YEAR)}"
    }

    /** 手动立即执行一次（忽略开关/时段，仅用于测试） */
    fun runOnce() {
        scope.launch {
            log("手动触发：立即捞一次…")
            doPickOnce(force = true)
        }
    }

    private suspend fun doPickOnce(force: Boolean = false) {
        val s = store ?: return
        val api = apiRef ?: return
        val cfg = s.cfg
        if (!force) {
            if (!cfg.autoPick) return
            if (cfg.nightOn && AntiBan.inNight(cfg.nightStart, cfg.nightEnd)) return
        }
        if (!com.ml.client.App.store.isLogin) { log("未登录，跳过"); return }
        if (dayKey != todayKey()) { dayKey = todayKey(); lovedToday.value = 0; greetedToday.value = 0 }
        try {
            val r = api().flows(1)
            val list = r.data ?: emptyList()
            if (r.code == 200 && list.isNotEmpty()) {
                var done = 0
                if (cfg.autoLove > 0) {
                    val cands = list.filter { !it.isLove }.shuffled().take(cfg.autoLove.coerceIn(0, 5))
                    for (u in cands) {
                        if (lovedToday.value >= cfg.loveDaily) break
                        val lr = api().love(u.id)
                        if (lr.code == 200) { lovedToday.value += 1; done += 1; delay(Random.nextLong(4_000, 12_000)) }
                        else { log("喜欢失败（${u.nickname ?: u.id}）：${lr.msg}"); break }
                    }
                }
                // ★ 捞到后自动打招呼（对应插件的 pickReplyAi）
                var greeted = 0
                if (cfg.pickGreet && cfg.greetMax > 0 && greetedToday.value < cfg.greetDaily) {
                    val targets = list.shuffled().take(cfg.greetMax.coerceIn(0, 3))
                    for (u in targets) {
                        if (greetedToday.value >= cfg.greetDaily) break
                        val sign = u.sign.orEmpty()
                        val nick = u.nickname.orEmpty().ifBlank { u.id.toString() }
                        val ctx = if (sign.isBlank()) "昵称$nick" else "昵称$nick，签名：$sign"
                        val text = try {
                            ai.chat(
                                cfg.apiBase, cfg.apiKey, cfg.model,
                                listOf(
                                    "system" to greetPrompt(cfg),
                                    "user" to "（漂流瓶捞到的人，$ctx）跟他打个招呼"
                                ),
                                cfg.temperature, cfg.maxTokens
                            )
                        } catch (e: Exception) {
                            log("打招呼 AI 失败（$nick）：${e.message?.take(30)}")
                            FALLBACKS.random()
                        }
                        var out = text.replace("\n", " ").trim().trim('"', '“', '”')
                        if (out.isBlank()) out = FALLBACKS.random()
                        AntiBan.risky(cfg, out)?.let { out = FALLBACKS.random() }
                        val ok = IM.sendTextToAwait(u.id.toString(), out)
                        if (ok) {
                            greetedToday.value += 1
                            greeted += 1
                            log("打招呼 → $nick：$out")
                            delay(Random.nextLong(15_000, 40_000))
                        } else {
                            log("打招呼失败（$nick）：${IM.lastError.value}")
                            break
                        }
                    }
                }
                log("捞到 ${list.size} 人，喜欢 $done 个，打招呼 $greeted 个（今日赞${lovedToday.value}/招呼${greetedToday.value}）")
            } else log("捞瓶失败：${r.msg}")
        } catch (e: Exception) { log("捞瓶异常：${e.message?.take(40)}") }
    }

    private suspend fun loop() {
        while (scope.coroutineContext.isActive) {
            val s = store
            val api = apiRef
            if (s == null || api == null) { delay(30_000); continue }
            val cfg = s.cfg

            if (!cfg.autoPick) { delay(20_000); continue }
            if (!com.ml.client.App.store.isLogin) { delay(60_000); continue }

            if (cfg.nightOn && AntiBan.inNight(cfg.nightStart, cfg.nightEnd)) {
                log("夜间静默中，自动捞瓶暂停")
                delay(10 * 60_000L)
                continue
            }

            // 跨天重置
            if (dayKey != todayKey()) { dayKey = todayKey(); lovedToday.value = 0; greetedToday.value = 0 }

            doPickOnce()

            val wait = Random.nextLong(cfg.pickMin * 60_000L, (cfg.pickMax + 1) * 60_000L)
            log("下次捞瓶 ${wait / 60_000} 分钟后")
            delay(wait)
        }
    }

    fun clearLogs() { logs.value = emptyList() }
}
