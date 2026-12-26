package com.ml.client.im

import android.content.Context
import com.ml.client.data.ChatMsg
import com.ml.client.data.SessionItem
import com.tencent.imsdk.v2.V2TIMCallback
import com.tencent.imsdk.v2.V2TIMConversation
import com.tencent.imsdk.v2.V2TIMManager
import com.tencent.imsdk.v2.V2TIMMessage
import com.tencent.imsdk.v2.V2TIMSDKConfig
import com.tencent.imsdk.v2.V2TIMSDKListener
import com.tencent.imsdk.v2.V2TIMSendCallback
import com.tencent.imsdk.v2.V2TIMSimpleMsgListener
import com.tencent.imsdk.v2.V2TIMUserInfo
import com.tencent.imsdk.v2.V2TIMValueCallback
import kotlinx.coroutines.flow.MutableStateFlow

object IM {
    const val SDK_APP_ID = 1600164423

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
                    lastError.value = "连接失败 $code $error"
                }
                override fun onKickedOffline() { loginState.value = 0; lastError.value = "已在其他设备登录" }
                override fun onUserSigExpired() { loginState.value = 0; lastError.value = "登录已过期" }
            })
        if (!listenerAdded) {
            listenerAdded = true
            V2TIMManager.getInstance().addSimpleMsgListener(object : V2TIMSimpleMsgListener() {
                override fun onRecvC2CTextMessage(msgID: String?, sender: V2TIMUserInfo?, text: String?) {
                    val uid = sender?.userID ?: ""
                    val name = sender?.nickName ?: uid
                    if (uid.isNotEmpty() && uid == currentPeer) {
                        messages.value = messages.value + ChatMsg(
                            msgID ?: System.currentTimeMillis().toString(),
                            false, text ?: "", System.currentTimeMillis() / 1000
                        )
                    }
                    // 刷新会话
                    loadSessions()
                }
            })
        }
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
            .getConversationList(0, 100, object : V2TIMValueCallback<List<V2TIMConversation>> {
                override fun onSuccess(list: MutableList<V2TIMConversation>?) {
                    sessions.value = (list ?: emptyList()).mapNotNull { c ->
                        val uid = c.userID ?: c.groupID ?: return@mapNotNull null
                        val last = c.lastMessage
                        val txt = last?.textElem?.text ?: last?.summary ?: ""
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
                override fun onError(code: Int, desc: String?) { lastError.value = "拉会话失败 $code $desc" }
            })
    }

    fun openChat(peer: String, name: String) {
        currentPeer = peer
        peerName.value = name
        messages.value = emptyList()
        V2TIMManager.getMessageManager()
            .getC2CHistoryMessageList(peer, 40, null, object : V2TIMValueCallback<List<V2TIMMessage>> {
                override fun onSuccess(msgs: MutableList<V2TIMMessage>?) {
                    messages.value = (msgs ?: emptyList()).map {
                        ChatMsg(
                            msgId = it.msgId ?: "",
                            isSelf = it.isSelf,
                            text = it.textElem?.text ?: "",
                            time = it.timestamp,
                            status = it.status
                        )
                    }
                }
                override fun onError(code: Int, desc: String?) { lastError.value = "拉消息失败 $code $desc" }
            })
    }

    fun closeChat() { currentPeer = "" }

    fun sendText(text: String, onReport: ((String) -> Unit)? = null) {
        val peer = currentPeer
        if (peer.isEmpty() || text.isBlank()) return
        val msg = V2TIMManager.getMessageManager().createTextMessage(text)
        V2TIMManager.getMessageManager().sendMessage(
            msg, peer, null, V2TIMMessage.V2TIM_PRIORITY_NORMAL, false, null,
            object : V2TIMSendCallback<V2TIMMessage> {
                override fun onProgress(progress: Int) {}
                override fun onSuccess(m: V2TIMMessage?) {
                    messages.value = messages.value + ChatMsg(
                        m?.msgId ?: System.currentTimeMillis().toString(),
                        true, text, System.currentTimeMillis() / 1000
                    )
                    onReport?.invoke(text)
                }
                override fun onError(code: Int, desc: String?) {
                    lastError.value = "发送失败 $code ${desc ?: ""}"
                }
            })
    }
}
