package com.ml.client.data

data class LoginData(
    val id: Int = 0,
    val nickname: String = "",
    val avatar: String = "",
    val token: String = "",
    val sig: String = "",
    val first: Int = 0
)

data class ApiResp<T>(
    val code: Int = 0,
    val msg: String = "",
    val data: T? = null
)

data class UserProfile(
    val id: Int = 0,
    val nickname: String = "",
    val avatar: String = "",
    val sign: String = "",
    val sex: Int = 0,
    val score: Int = 0,
    val coin: Int = 0,
    val member_level: Int = 0,
    val auth: Int = -1
)

data class SessionItem(
    val userId: String,
    val name: String,
    val avatar: String = "",
    val lastMsg: String = "",
    val time: Long = 0L,
    val unread: Int = 0
)

data class ChatMsg(
    val msgId: String,
    val isSelf: Boolean,
    val text: String,
    val time: Long,
    val status: Int = 1,
    /** 0=文本 1=图片 2=语音 3=自定义 */
    val type: Int = 0,
    val url: String = "",
    /** 对方是否已读（仅自己发的消息有效） */
    val read: Boolean = false
)

data class FlowUser(
    val id: Int = 0,
    val nickname: String? = null,
    val avatar: String? = null,
    val sex: Int = 0,
    val city: String? = null,
    val sign: String? = null,
    val online: Int = 0,
    val loves: String? = null,
    @com.google.gson.annotations.SerializedName("is_love")
    val isLove: Boolean = false,
    val follow: Boolean = false,
    val member_level: Int = 0,
    val birthday: Long = 0,
    val height: Int = 0,
    val weight: Int = 0,
    val job: String? = null,
    val auth: Int = -1
)

data class RatioItem(
    val coin: Int = 0,
    val ratio: Int = 0
)

data class WalletRecord(
    val id: Int = 0,
    val coin: Int = 0,
    val money: Double = 0.0,
    val type: Int = 0,
    val status: Int = 0,
    val created_at: String = "",
    val msg: String = ""
)

data class Bottle(
    val id: Long = 0,
    @com.google.gson.annotations.SerializedName("user_id")
    val userId: Long = 0,
    val content: String? = null,
    val nickname: String? = null,
    val avatar: String? = null,
    val city: String? = null,
    val sex: Int = 0,
    val online: Int = 0,
    val created_at: String? = null,
    val member_level: Int = 0
)
