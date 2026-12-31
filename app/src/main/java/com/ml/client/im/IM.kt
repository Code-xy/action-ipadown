package com.ml.client.im

import android.content.Context
import com.ml.client.data.ChatMsg
import com.ml.client.data.SessionItem
import com.tencent.imsdk.v2.V2TIMAdvancedMsgListener
import com.tencent.imsdk.v2.V2TIMCallback
import com.tencent.imsdk.v2.V2TIMConversation
import com.tencent.imsdk.v2.V2TIMConversationResult
import com.tencent.imsdk.v2.V2TIMManager
import com.tencent.imsdk.v2.V2TIMMessage
import com.tencent.imsdk.v2.V2TIMSDKConfig
import com.tencent.imsdk.v2.V2TIMSDKListener
import com.tencent.imsdk.v2.V2TIMImageElem
import com.tencent.imsdk.v2.V2TIMSendCallback
import com.tencent.imsdk.v2.V2TIMSimpleMsgListener
import com.tencent.imsdk.v2.V2TIMUserInfo
import com.tencent.imsdk.v2.V2TIMMessageReceipt
import com.tencent.imsdk.v2.V2TIMValueCallback
import com.ml.client.core.AutoReply
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

object IM {
    const val SDK_APP_ID = 1600093767

    private var inited = false
    private var listenerAdded = false

    /** 0=未登录 1=登录中 2=已登录 3=失败 */
    val loginState = MutableStateFlow(0)
    val lastError = MutableStateFlow("")
    val sessions = MutableStateFlow<List<SessionItem>>(emptyList())
    val messages = MutableStateFlow<List<ChatMsg>>(emptyList())
    val peerName = MutableStateFlow("")
    private var currentPeer = ""

    fun init(ctx: Context) {
        if (inited) return
        inited = true
        val cfg = V2TIMSDKConfig()
        cfg.setLogLevel(V2TIMSDKConfig.V2TIM_LOG_INFO)
        V2TIMManager.getInstance().initSDK(ctx.applicationContext, SDK_APP_ID, cfg,
            object : V2TIMSDKListener() {
                override fun onConnecting() { lastError.value = "正在连接…" }
                override fun onConnectSuccess() { lastError.value = "" }
                override fun onConnectFailed(code: Int, error: String?) {
                    lastError.value = "连接失败 $code ${error ?: ""}"
                }
                override fun onKickedOffline() {
                    loginState.value = 0
                    lastError.value = "已在其他设备登录"
                }
                override fun onUserSigExpired() {
                    loginState.value = 0
                    lastError.value = "登录已过期，请重新登录"
                }
            })
        if (!listenerAdded) {
            listenerAdded = true
            V2TIMManager.getMessageManager().addAdvancedMsgListener(
                object : V2TIMAdvancedMsgListener() {
                    override fun onRecvMessageReadReceipts(receipts: MutableList<V2TIMMessageReceipt>?) {
                        receipts ?: return
                        val ids = receipts.mapNotNull { it.msgID }.toSet()
                        if (ids.isEmpty()) return
                        messages.value = messages.value.map {
                            if (it.msgId in ids) it.copy(read = true) else it
                        }
                    }

                    override fun onRecvNewMessage(msg: V2TIMMessage?) {
                        msg ?: return
                        val uid = if (msg.isSelf) "" else (msg.userID ?: "")
                        val bean = parse(msg)
                        if (uid.isNotEmpty() && uid == currentPeer) {
                            messages.value = messages.value + bean
                        }
                        loadSessions()
                        // 告诉对方"我读了"
                        if (!msg.isSelf) {
                            try {
                                V2TIMManager.getMessageManager()
                                    .sendMessageReadReceipts(mutableListOf(msg), null)
                            } catch (_: Throwable) { }
                        }
                        if (bean.type == 0) {
                            try { AutoReply.onRecv(uid, uid, bean.text) } catch (_: Throwable) { }
                        }
                    }
                })
        }
    }

    /** 统一把 IM 消息转成界面模型 */
    private fun parse(m: V2TIMMessage): ChatMsg {
        val text = m.textElem?.text
        if (text != null) {
            return ChatMsg(m.msgID ?: "", m.isSelf, text, m.timestamp, m.status, 0)
        }
        val img = m.imageElem
        if (img != null) {
            val list = img.imageList
            val url = list?.firstOrNull { it.type == V2TIMImageElem.V2TIM_IMAGE_TYPE_THUMB }?.url
                ?: list?.firstOrNull()?.url ?: ""
            return ChatMsg(m.msgID ?: "", m.isSelf, "[图片]", m.timestamp, m.status, 1, url)
        }
        val snd = m.soundElem
        if (snd != null) {
            return ChatMsg(m.msgID ?: "", m.isSelf, "[语音] ${snd.duration}\"", m.timestamp, m.status, 2)
        }
        val custom = m.customElem
        if (custom != null) {
            val desc = custom.description?.trim().orEmpty()
            val data = try { custom.data?.toString(Charsets.UTF_8)?.trim().orEmpty() } catch (e: Throwable) { "" }
            val txt = desc.ifBlank { data.take(60) }
            return ChatMsg(m.msgID ?: "", m.isSelf, txt.ifBlank { "[互动消息]" }, m.timestamp, m.status, 3)
        }
        return ChatMsg(m.msgID ?: "", m.isSelf, "[消息]", m.timestamp, m.status, 3)
    }

    fun login(userId: String, sig: String) {
        loginState.value = 1
        lastError.value = ""
        V2TIMManager.getInstance().login(userId, sig, object : V2TIMCallback {
            override fun onSuccess() {
                loginState.value = 2
                lastError.value = ""
                loadSessions()
            }
            override fun onError(code: Int, desc: String?) {
                loginState.value = 3
                lastError.value = "IM 登录失败: $code ${desc ?: ""}"
            }
        })
    }

    fun logout() {
        V2TIMManager.getInstance().logout(object : V2TIMCallback {
            override fun onSuccess() { loginState.value = 0 }
            override fun onError(code: Int, desc: String?) { loginState.value = 0 }
        })
    }

    fun loadSessions() {
        V2TIMManager.getConversationManager()
            .getConversationList(0, 100, object : V2TIMValueCallback<V2TIMConversationResult> {
                override fun onSuccess(result: V2TIMConversationResult?) {
                    val list: List<V2TIMConversation> =
                        result?.conversationList ?: emptyList<V2TIMConversation>()
                    sessions.value = list.mapNotNull { c ->
                        val uid = c.userID ?: return@mapNotNull null
                        val last = c.lastMessage
                        val txt = when {
                            last == null -> ""
                            last.textElem?.text != null -> last.textElem.text
                            last.customElem?.description != null -> last.customElem.description.orEmpty()
                            last.imageElem != null -> "[图片]"
                            last.soundElem != null -> "[语音]"
                            else -> ""
                        }
                        SessionItem(
                            userId = uid,
                            name = c.showName ?: uid,
                            avatar = c.faceUrl ?: "",
                            lastMsg = txt,
                            time = (last?.timestamp ?: 0L),
                            unread = c.unreadCount
                        )
                    }.sortedByDescending { it.time }
                }
                override fun onError(code: Int, desc: String?) {
                    lastError.value = "拉会话失败 $code ${desc ?: ""}"
                }
            })
    }

    fun openChat(peer: String, name: String) {
        currentPeer = peer
        peerName.value = name
        messages.value = emptyList()
        // 清掉这个会话的未读（服务端 + 本地）
        sessions.value = sessions.value.map { if (it.userId == peer) it.copy(unread = 0) else it }
        try {
            V2TIMManager.getConversationManager().cleanConversationUnreadMessageCount(
                "c2c_" + peer, 0, 0,
                object : V2TIMCallback {
                    override fun onSuccess() { loadSessions() }
                    override fun onError(code: Int, desc: String?) { }
                })
        } catch (_: Throwable) { }
        V2TIMManager.getMessageManager()
            .getC2CHistoryMessageList(peer, 40, null,
                object : V2TIMValueCallback<MutableList<V2TIMMessage>> {
                    override fun onSuccess(msgs: MutableList<V2TIMMessage>?) {
                        // IM 历史消息是倒序（最新在前），必须反转
                        messages.value = (msgs ?: mutableListOf()).map { parse(it) }.reversed()
                    }
                    override fun onError(code: Int, desc: String?) {
                        lastError.value = "拉消息失败 $code ${desc ?: ""}"
                    }
                })
    }

    fun closeChat() { currentPeer = "" }

    fun sendText(text: String, onSent: ((String) -> Unit)? = null) {
        val peer = currentPeer
        if (peer.isEmpty() || text.isBlank()) return
        val msg = V2TIMManager.getMessageManager().createTextMessage(text)
        try { msg.setNeedReadReceipt(true) } catch (_: Throwable) { }
        V2TIMManager.getMessageManager().sendMessage(
            msg, peer, null, V2TIMMessage.V2TIM_PRIORITY_NORMAL, false, null,
            object : V2TIMSendCallback<V2TIMMessage> {
                override fun onProgress(progress: Int) {}
                override fun onSuccess(m: V2TIMMessage?) {
                    messages.value = messages.value + ChatMsg(
                        m?.msgID ?: System.currentTimeMillis().toString(),
                        true, text, System.currentTimeMillis() / 1000
                    )
                    onSent?.invoke(text)
                }
                override fun onError(code: Int, desc: String?) {
                    lastError.value = "发送失败 $code ${desc ?: ""}"
                }
            })
    }

    /** 同步发送（供自动回复用，等待结果最多 15s） */
    fun sendTextToAwait(peer: String, text: String): Boolean {
        if (peer.isEmpty() || text.isBlank()) return false
        val msg = V2TIMManager.getMessageManager().createTextMessage(text)
        val latch = CountDownLatch(1)
        var ok = false
        V2TIMManager.getMessageManager().sendMessage(
            msg, peer, null, V2TIMMessage.V2TIM_PRIORITY_NORMAL, false, null,
            object : V2TIMSendCallback<V2TIMMessage> {
                override fun onProgress(progress: Int) {}
                override fun onSuccess(m: V2TIMMessage?) { ok = true; latch.countDown() }
                override fun onError(code: Int, desc: String?) {
                    lastError.value = "发送失败 $code ${desc ?: ""}"
                    latch.countDown()
                }
            })
        latch.await(15, TimeUnit.SECONDS)
        return ok
    }

    /** 手动发图片 */
    fun sendImage(path: String, onResult: ((Boolean) -> Unit)? = null) {
        val peer = currentPeer
        if (peer.isEmpty() || path.isEmpty()) return
        val msg = V2TIMManager.getMessageManager().createImageMessage(path)
        V2TIMManager.getMessageManager().sendMessage(
            msg, peer, null, V2TIMMessage.V2TIM_PRIORITY_NORMAL, false, null,
            object : V2TIMSendCallback<V2TIMMessage> {
                override fun onProgress(progress: Int) {}
                override fun onSuccess(m: V2TIMMessage?) {
                    messages.value = messages.value + ChatMsg(
                        msgId = m?.msgID ?: System.currentTimeMillis().toString(),
                        isSelf = true,
                        text = "[图片]",
                        time = System.currentTimeMillis() / 1000,
                        type = 1,
                        url = path
                    )
                    onResult?.invoke(true)
                }
                override fun onError(code: Int, desc: String?) {
                    lastError.value = "图片发送失败 $code ${desc ?: ""}"
                    onResult?.invoke(false)
                }
            })
    }

    /** 发 emoji（文本形式，官方客户端会正常显示） */
    fun sendEmoji(emoji: String) {
        val peer = currentPeer
        if (peer.isEmpty()) return
        val msg = V2TIMManager.getMessageManager().createTextMessage(emoji)
        V2TIMManager.getMessageManager().sendMessage(
            msg, peer, null, V2TIMMessage.V2TIM_PRIORITY_NORMAL, false, null,
            object : V2TIMSendCallback<V2TIMMessage> {
                override fun onProgress(progress: Int) {}
                override fun onSuccess(m: V2TIMMessage?) {
                    messages.value = messages.value + ChatMsg(
                        m?.msgID ?: System.currentTimeMillis().toString(),
                        true, emoji, System.currentTimeMillis() / 1000
                    )
                }
                override fun onError(code: Int, desc: String?) {
                    lastError.value = "表情发送失败 $code"
                }
            })
    }
}
