package com.ml.client.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ml.client.App
import com.ml.client.data.Bottle
import com.ml.client.data.FlowUser
import com.ml.client.data.RatioItem
import com.ml.client.data.WalletRecord
import com.ml.client.im.IM
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.concurrent.thread

class AppViewModel : ViewModel() {

    private val store get() = App.store
    private val api get() = App.api

    val nickname: String get() = store.nickname
    val robot get() = App.robot
    var showSettings by mutableStateOf(false)
    var showDiscover by mutableStateOf(false)
    var flows by mutableStateOf<List<FlowUser>>(emptyList())
    var flowsBusy by mutableStateOf(false)
    var flowsPage by mutableIntStateOf(1)
    var flowsTip by mutableStateOf("")
    var showWallet by mutableStateOf(false)
    var coin by mutableIntStateOf(0)
    var ratios by mutableStateOf<List<RatioItem>>(emptyList())
    var records by mutableStateOf<List<WalletRecord>>(emptyList())
    var walletTip by mutableStateOf("")
    var walletBusy by mutableStateOf(false)
    var showPublish by mutableStateOf(false)
    var publishText by mutableStateOf("")
    var publishTip by mutableStateOf("")
    var publishBusy by mutableStateOf(false)
    var modelList by mutableStateOf<List<String>>(emptyList())
    var showModelPicker by mutableStateOf(false)
    var modelLoading by mutableStateOf(false)
    var modelTip by mutableStateOf("")
    var bottle by mutableStateOf<Bottle?>(null)
    var bottleTip by mutableStateOf("")
    var bottleBusy by mutableStateOf(false)
    var showBottle by mutableStateOf(false)

    init {
        // 已有登录态时自动连 IM
        if (store.isLogin && store.sig.isNotBlank()) {
            IM.login(store.userId.toString(), store.sig)
        }
    }

    var phone by mutableStateOf(store.phone)
    var code by mutableStateOf("")
    var busy by mutableStateOf(false)
    var tip by mutableStateOf("")
    var countdown by mutableIntStateOf(0)
    var loggedIn by mutableStateOf(store.isLogin)
    var deviceId by mutableStateOf(store.deviceId)
    var peer by mutableStateOf("")
    var peerName by mutableStateOf("")

    private var reportBuf = ArrayList<String>()

    fun sendCode() {
        if (phone.length != 11) { tip = "请输入 11 位手机号"; return }
        if (countdown > 0) return
        busy = true
        thread {
            val r = try { api.sendCode(phone) } catch (e: Exception) { null }
            launch_ui {
                busy = false
                if (r == null) { tip = "网络异常"; return@launch_ui }
                tip = r.msg
                if (r.code == 200) startCountdown()
            }
        }
    }

    private fun startCountdown() {
        viewModelScope.launch {
            countdown = 60
            while (countdown > 0) { delay(1000); countdown -= 1 }
        }
    }

    fun login() {
        if (phone.length != 11) { tip = "请输入手机号"; return }
        if (code.isBlank()) { tip = "请输入验证码"; return }
        busy = true
        tip = ""
        thread {
            val r = try { api.login(phone, code.trim()) } catch (e: Exception) { null }
            launch_ui {
                busy = false
                val d = r?.data
                if (r == null) { tip = "网络异常"; return@launch_ui }
                if (r.code != 200 || d == null) { tip = r.msg.ifBlank { "登录失败" }; return@launch_ui }
                store.saveLogin(d, phone)
                deviceId = store.deviceId
                loggedIn = true
                IM.login(d.id.toString(), d.sig)
            }
        }
    }

    fun rotateDevice() {
        store.logout()
        deviceId = store.rotateDevice()
        loggedIn = false
        tip = "已切换设备，请重新登录"
        IM.logout()
    }

    fun openChat(uid: String, name: String) {
        peer = uid
        peerName = name
        IM.openChat(uid, name)
    }

    fun closeChat() {
        peer = ""
        IM.closeChat()
    }

    fun send(text: String) {
        if (text.isBlank()) return
        IM.sendText(text) { msg ->
            // 与官方客户端一致：攒 4 条上报一次
            synchronized(reportBuf) {
                reportBuf.add(msg)
                if (reportBuf.size >= 4) {
                    val batch = ArrayList(reportBuf)
                    reportBuf.clear()
                    thread { try { api.reportMessage(peer, batch.last()) } catch (_: Exception) {} }
                }
            }
        }
    }

    private fun launch_ui(block: () -> Unit) {
        viewModelScope.launch { block() }
    }

    fun loadFlows(reset: Boolean = true) {
        if (flowsBusy) return
        flowsBusy = true
        val page = if (reset) 1 else flowsPage + 1
        thread {
            val r = try { api.flows(page) } catch (e: Exception) { null }
            viewModelScope.launch {
                flowsBusy = false
                if (r == null) { flowsTip = "网络异常"; return@launch }
                if (r.code != 200) { flowsTip = r.msg.ifBlank { "加载失败" }; return@launch }
                val list = r.data ?: emptyList()
                flows = if (reset) list else flows + list
                flowsPage = page
                flowsTip = if (list.isEmpty()) "没有更多了" else ""
            }
        }
    }

    fun doLove(u: FlowUser) {
        if (u.isLove) return
        thread {
            val r = try { api.love(u.id) } catch (e: Exception) { null }
            viewModelScope.launch {
                if (r?.code == 200) {
                    flows = flows.map { if (it.id == u.id) it.copy(isLove = true) else it }
                } else flowsTip = r?.msg ?: "喜欢失败"
            }
        }
    }

    fun doFollow(u: FlowUser) {
        if (u.follow) return
        thread {
            val r = try { api.follow(u.id) } catch (e: Exception) { null }
            viewModelScope.launch {
                if (r?.code == 200) {
                    flows = flows.map { if (it.id == u.id) it.copy(follow = true) else it }
                } else flowsTip = r?.msg ?: "关注失败"
            }
        }
    }

    fun loadWallet() {
        walletBusy = true
        thread {
            val p = try { api.profile(store.userId) } catch (e: Exception) { null }
            val r = try { api.ratios() } catch (e: Exception) { null }
            val rec = try { api.walletRecords(1) } catch (e: Exception) { null }
            viewModelScope.launch {
                walletBusy = false
                if (p?.data != null) coin = p.data!!.coin
                r?.data?.let { ratios = it }
                rec?.data?.let { records = it }
                if (p == null) walletTip = "余额刷新失败"
            }
        }
    }

    fun doWithdraw(name: String, account: String, coinCount: Int) {
        if (walletBusy) return
        walletBusy = true
        walletTip = ""
        thread {
            val r = try { api.withdraw(name, account, coinCount) } catch (e: Exception) { null }
            viewModelScope.launch {
                walletBusy = false
                walletTip = r?.msg ?: "网络异常"
                if (r?.code == 200) loadWallet()
            }
        }
    }

    fun doPublish() {
        if (publishBusy) return
        val txt = publishText.trim()
        if (txt.length < 2) { publishTip = "至少写两个字"; return }
        publishBusy = true
        publishTip = ""
        thread {
            val r = try { api.publishZone(txt, "北京", "39.908", "116.397") } catch (e: Exception) { null }
            viewModelScope.launch {
                publishBusy = false
                if (r == null) { publishTip = "网络异常"; return@launch }
                publishTip = r.msg.ifBlank { if (r.code == 200) "发布成功" else "发布失败" }
                if (r.code == 200) { publishText = "" }
            }
        }
    }

    fun loadModels() {
        if (modelLoading) return
        val c = robot.cfg
        if (c.apiBase.isBlank()) { modelTip = "先填接口地址"; return }
        modelLoading = true
        modelTip = ""
        thread {
            var err = ""
            val list = try { com.ml.client.net.AiClient().models(c.apiBase, c.apiKey) }
                       catch (e: Exception) { err = e.message ?: e.javaClass.simpleName; emptyList<String>() }
            viewModelScope.launch {
                modelLoading = false
                if (list.isEmpty()) modelTip = "失败：" + err.take(70)
                else { modelList = list; showModelPicker = true; modelTip = "共 ${list.size} 个" }
            }
        }
    }

    fun pickBottle() {
        if (bottleBusy) return
        bottleBusy = true
        bottleTip = ""
        thread {
            val r = try { api.pickBottle() } catch (e: Exception) { null }
            viewModelScope.launch {
                bottleBusy = false
                when {
                    r == null -> bottleTip = "网络异常"
                    r.code != 200 -> bottleTip = r.msg.ifBlank { "捞瓶失败" }
                    r.data == null || r.data!!.id == 0L -> bottleTip = "空瓶了，等会儿再来"
                    else -> { bottle = r.data; bottleTip = "" }
                }
            }
        }
    }

    fun replyBottle(text: String) {
        val b = bottle ?: return
        if (text.isBlank() || bottleBusy) return
        bottleBusy = true
        thread {
            val r = try { api.replyBottle(b.id, text) } catch (e: Exception) { null }
            viewModelScope.launch {
                bottleBusy = false
                if (r?.code == 200) {
                    bottleTip = "已回复 ${b.nickname ?: ""}"
                    bottle = null
                } else bottleTip = r?.msg ?: "回复失败"
            }
        }
    }

    fun throwBottle(text: String) {
        if (text.isBlank() || publishBusy) return
        publishBusy = true
        publishTip = ""
        thread {
            val r = try { api.throwBottle(text) } catch (e: Exception) { null }
            viewModelScope.launch {
                publishBusy = false
                if (r?.code == 200) { publishTip = "扔出去了"; publishText = "" }
                else publishTip = r?.msg ?: "扔瓶失败"
            }
        }
    }

    fun closeBottleAndChat(b: Bottle) {
        showBottle = false
        bottle = null
        openChat(b.userId.toString(), b.nickname.orEmpty().ifBlank { b.userId.toString() })
    }
}
