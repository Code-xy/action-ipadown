package com.ml.client.core

import com.ml.client.data.RobotCfg
import com.ml.client.data.ProfileStore
import com.ml.client.data.RobotStore
import com.ml.client.im.IM
import com.ml.client.net.AiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

object AutoReply {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val ai = AiClient()
    private val history = ConcurrentHashMap<String, MutableList<Pair<String, String>>>()

    lateinit var store: RobotStore
    lateinit var profiles: ProfileStore
    val logs = MutableStateFlow<List<String>>(emptyList())

    fun init(s: RobotStore, p: ProfileStore) { store = s; profiles = p }

    private fun log(s: String) {
        val t = SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(Date())
        logs.update { (it + "$t  $s").takeLast(80) }
    }

    private val TONES = mapOf(
        "默认" to "自然随和，像日常聊天",
        "灵动撩人" to "带一点暧昧和挑逗，但不过火",
        "温柔软萌" to "语气软软的，爱用呀/嘛/嘿嘿",
        "高冷知性" to "简短克制，不多话",
        "俏皮可爱" to "活泼，爱用颜文字",
        "成熟御姐" to "沉稳有分寸，偶尔调侃",
        "直球热情" to "直接、热情、主动",
        "清冷文艺" to "淡淡的，略带文艺感"
    )

    private fun systemPrompt(cfg: RobotCfg, peer: String): String {
        val persona = cfg.persona.ifBlank { "一个普通的年轻人，正在用漂流瓶聊天" }
        val tone = TONES[cfg.tone] ?: TONES["默认"]!!
        return """
你是$persona。语气：$tone。

【硬规则，必须遵守】
1. 你是真人，绝不承认、暗示自己是 AI/机器人/程序/助手
2. 每次只说一句话，20 字以内，口语化，可用语气词
3. 不用书面语、不列点、不用"首先/其次/另外"
4. 不主动提微信/QQ/手机号，不提转账、红包、钱
5. 不追问对方隐私，不发长段落
6. 偶尔可以用"嗯""哈哈""诶"这种真实反应
7. 不要每次都热情，偶尔冷一点、偶尔敷衍一句，像真人
""".trimIndent() + run {
        val prof = if (cfg.profOn) profiles.get(peer) else ""
        if (prof.isBlank()) "" else "\n\n【你对这个人的既有印象，务必延续】\n$prof"
    }
    }

    /** 收到一条消息 */
    fun onRecv(peer: String, name: String, text: String) {
        if (!this::store.isInitialized) return
        val cfg = store.cfg
        if (!cfg.enabled) return
        if (peer.isBlank() || text.isBlank()) return

        scope.launch {
            val reason = AntiBan.blockReason(cfg, peer, store.hourCount, store.today)
            if (reason != null) {
                log("${name.ifBlank { peer }} 不回：$reason")
                return@launch
            }

            // 1) 先"看见消息"
            delay(AntiBan.readDelay(cfg))

            val h = history.getOrPut(peer) { mutableListOf() }
            h.add("user" to text)
            if (h.size > cfg.memTurns * 2) {
                while (h.size > cfg.memTurns * 2) h.removeAt(0)
            }

            // 2) 调 AI
            val msgs = mutableListOf("system" to systemPrompt(cfg, peer))
            h.takeLast(cfg.memTurns * 2).forEach { msgs.add(it) }

            val reply = try {
                ai.chat(cfg.apiBase, cfg.apiKey, cfg.model, msgs, cfg.temperature, cfg.maxTokens)
            } catch (e: Exception) {
                AntiBan.onFail(peer, cfg)
                log("${name.ifBlank { peer }} AI 失败：${e.message?.take(60)}")
                return@launch
            }

            // 3) 内容安全检查
            var out = reply.replace("\n", " ").trim().trim('"', '“', '”')
            val risk = AntiBan.risky(cfg, out)
            if (risk != null) {
                log("${name.ifBlank { peer }} 命中风险词[$risk]，改为安全回复")
                out = safeFallback()
            }
            val dup = AntiBan.similarity(peer, out)
            if (dup >= cfg.dupThreshold) {
                log("${name.ifBlank { peer }} 与最近发言相似度 ${dup}%，改写")
                out = vary(out)
            }

            // 4) 分段 + 拟人化节奏发送
            val parts = AntiBan.split(cfg, out)
            for ((i, p) in parts.withIndex()) {
                delay(AntiBan.typingDelay(cfg, p))
                val ok = IM.sendTextToAwait(peer, p)
                if (ok) {
                    AntiBan.onSuccess(peer)
                } else {
                    AntiBan.onFail(peer, cfg)
                    log("${name.ifBlank { peer }} 发送失败：${IM.lastError.value}")
                    return@launch
                }
                if (i < parts.size - 1) delay(Random.nextLong(350, 1100))
            }

            AntiBan.remember(peer, out)
            h.add("assistant" to out)
            store.hourCount = store.hourCount + 1
            store.today = store.today + 1
            log("${name.ifBlank { peer }} 已回（${parts.size} 条，今日 ${store.today}）")
            // 每 N 轮提炼一次长期画像
            if (cfg.profOn) {
                val turns = profiles.bumpTurns(peer)
                if (cfg.profEvery > 0 && turns % cfg.profEvery == 0) {
                    refineProfile(peer, name.ifBlank { peer }, h)
                }
            }
        }
    }

    private fun safeFallback(): String = listOf(
        "哈哈 这个不好说", "嗯…让我想想", "你说得对", "哈哈哈 有点意思",
        "啊这", "是嘛", "真的假的", "我这边有点吵 等下说"
    ).random()

    private fun vary(text: String): String {
        val tails = listOf(" 哈哈", " 真的", " 嗯", " ~", " 你说呢", " 感觉还行")
        return text + tails.random()
    }

    fun clearLogs() { logs.value = emptyList() }

    /** 用最近对话提炼对方画像（长期记忆） */
    private suspend fun refineProfile(peer: String, name: String, history: List<Pair<String, String>>) {
        val cfg = store.cfg
        val convo = history.takeLast(30).joinToString("\n") { (r, c) ->
            (if (r == "user") name else "我") + ": " + c
        }
        val msgs = listOf(
            "system" to "你是对话分析助手。只输出画像正文，不要解释、不要客套。",
            "user" to "把下面这段聊天提炼成对方的画像，80 字以内，包含：年龄段、性格、喜好、说话风格、对我的态度。\n\n" + convo
        )
        try {
            val p = ai.chat(cfg.apiBase, cfg.apiKey, cfg.model, msgs, 0.3f, 220)
            if (p.isNotBlank()) {
                profiles.put(peer, p.trim())
                log("已更新画像（$name）：${p.trim().take(36)}…")
            }
        } catch (e: Exception) {
            log("画像提炼失败：${e.message?.take(30)}")
        }
    }
}
