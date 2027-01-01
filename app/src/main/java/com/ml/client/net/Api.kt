package com.ml.client.net

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.ml.client.data.ApiResp
import com.ml.client.data.Bottle
import com.ml.client.data.FlowUser
import com.ml.client.data.LoginData
import com.ml.client.data.RatioItem
import com.ml.client.data.WalletRecord
import com.ml.client.data.UserProfile
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class Api(private val store: com.ml.client.data.Store) {

    private val base = "http://api.moliaos.com/"
    private val gson = Gson()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun headers(): Map<String, String> {
        val m = linkedMapOf(
            "d" to store.deviceId,
            "e" to "0",
            "av" to "38",
            "v" to "1.8.0",
            "c" to "xiaomi",
            "b" to "Redmi:M2012K11AC",
            "User-Agent" to "okhttp/4.12.0"
        )
        if (store.token.isNotBlank()) m["t"] = store.token
        return m
    }

    private fun <T> exec(req: Request, type: TypeToken<ApiResp<T>>): ApiResp<T> {
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string() ?: ""
            return gson.fromJson(body, type.type) ?: ApiResp(-1, "empty", null)
        }
    }

    /** 登录（必须是 PUT） */
    fun login(phone: String, code: String): ApiResp<LoginData> {
        val form = FormBody.Builder()
            .add("phone", phone)
            .add("code", code)
            .add("unusual", "0")
            .build()
        val b = Request.Builder().url(base + "login")
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        val req = b.put(form).build()
        return exec(req, object : TypeToken<ApiResp<LoginData>>() {})
    }

    /** 一键登录（阿里号码认证拿到的 accessToken） */
    fun loginByToken(accessToken: String): ApiResp<LoginData> {
        val form = FormBody.Builder()
            .add("accessToken", accessToken)
            .add("unusual", "0")
            .build()
        val b = Request.Builder().url(base + "login")
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.put(form).build(), object : TypeToken<ApiResp<LoginData>>() {})
    }

    /** 发验证码 */
    fun sendCode(phone: String): ApiResp<String> {
        val form = FormBody.Builder().add("phone", phone).build()
        val b = Request.Builder().url(base + "codes")
        headers().filterKeys { it != "t" }.forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.post(form).build(), object : TypeToken<ApiResp<String>>() {})
    }

    /** 是否被拉黑预检（不消耗验证码） */
    fun checkDeleted(phone: String, code: String): ApiResp<String> {
        val url = base + "users/v2/deletes?phone=" + phone + "&code=" + code + "&unusual=0"
        val b = Request.Builder().url(url)
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.get().build(), object : TypeToken<ApiResp<String>>() {})
    }

    fun profile(uid: Int): ApiResp<UserProfile> {
        val b = Request.Builder().url(base + "users/" + uid + "?id=" + uid)
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.get().build(), object : TypeToken<ApiResp<UserProfile>>() {})
    }

    /** 官方客户端每条消息都会上报，这里保持同样节奏（4 条一批由上层控制） */
    fun reportMessage(toId: String, msg: String): ApiResp<String> {
        val form = FormBody.Builder()
            .add("user_id", store.userId.toString())
            .add("to_id", toId)
            .add("msg", msg)
            .build()
        val b = Request.Builder().url(base + "messages/repeats")
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.post(form).build(), object : TypeToken<ApiResp<String>>() {})
    }

    /** 捞瓶：漂流列表 */
    fun flows(page: Int): ApiResp<List<FlowUser>> {
        val b = Request.Builder().url(base + "flows?page=" + page)
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.get().build(), object : TypeToken<ApiResp<List<FlowUser>>>() {})
    }

    /** 喜欢 */
    fun love(id: Int): ApiResp<String> {
        val form = FormBody.Builder().add("love_id", id.toString()).build()
        val b = Request.Builder().url(base + "loves")
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.post(form).build(), object : TypeToken<ApiResp<String>>() {})
    }

    /** 关注 */
    fun follow(id: Int): ApiResp<String> {
        val form = FormBody.Builder().add("user_id", id.toString()).build()
        val b = Request.Builder().url(base + "follows")
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.post(form).build(), object : TypeToken<ApiResp<String>>() {})
    }

    /** 提现档位 */
    fun ratios(): ApiResp<List<RatioItem>> {
        val b = Request.Builder().url(base + "wallets/ratios")
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.get().build(), object : TypeToken<ApiResp<List<RatioItem>>>() {})
    }

    /** 提现 */
    fun withdraw(name: String, account: String, coin: Int, certNo: String = ""): ApiResp<String> {
        val fb = FormBody.Builder()
            .add("name", name)
            .add("account", account)
            .add("coin", coin.toString())
        if (certNo.isNotBlank()) fb.add("cert_no", certNo)
        val b = Request.Builder().url(base + "wallets/dec")
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.post(fb.build()).build(), object : TypeToken<ApiResp<String>>() {})
    }

    /** 钱包流水 */
    fun walletRecords(page: Int): ApiResp<List<WalletRecord>> {
        val b = Request.Builder().url(base + "record/wallets?page=" + page)
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.get().build(), object : TypeToken<ApiResp<List<WalletRecord>>>() {})
    }

    /** 发瓶（发布动态） */
    fun publishZone(content: String, city: String, lat: String, lng: String): ApiResp<String> {
        val fb = okhttp3.FormBody.Builder()
            .add("content", content)
            .add("city", city)
            .add("latitude", lat)
            .add("longitude", lng)
            .add("gps", "1")
            .add("type", "1")
            .build()
        val b = Request.Builder().url(base + "zones")
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.post(fb).build(), object : TypeToken<ApiResp<String>>() {})
    }

    /** 捞瓶 */
    fun pickBottle(): ApiResp<Bottle> {
        val b = Request.Builder().url(base + "answers")
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.get().build(), object : TypeToken<ApiResp<Bottle>>() {})
    }

    /** 扔瓶 */
    fun throwBottle(content: String): ApiResp<String> {
        val form = FormBody.Builder().add("content", content).build()
        val b = Request.Builder().url(base + "answers")
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.post(form).build(), object : TypeToken<ApiResp<String>>() {})
    }

    /** 回复瓶子（对方会收到，自动建会话） */
    fun replyBottle(id: Long, content: String): ApiResp<String> {
        val form = FormBody.Builder().add("content", content).build()
        val b = Request.Builder().url(base + "answers/" + id)
        headers().forEach { (k, v) -> b.addHeader(k, v) }
        return exec(b.put(form).build(), object : TypeToken<ApiResp<String>>() {})
    }
}
