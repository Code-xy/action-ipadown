package com.ml.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ml.client.data.SessionItem
import com.ml.client.im.IM
import com.ml.client.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SessionScreen(vm: AppViewModel) {
    val sessions by IM.sessions.collectAsState()
    val state by IM.loginState.collectAsState()
    val err by IM.lastError.collectAsState()

    Column(Modifier.fillMaxSize().background(Bg)) {

        // 顶栏
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 22.dp, end = 14.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("消息", color = TextMain, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (state == 2) ("已连接 · " + (if (vm.nickname.isBlank()) "用户" else vm.nickname))
                    else if (state == 1) "正在连接…"
                    else "未连接",
                    color = if (state == 2) Online else TextDim,
                    fontSize = 12.sp
                )
            }
            IconButton(onClick = { vm.showWallet = true }) {
                Icon(Icons.Filled.AccountBalanceWallet, null, tint = TextDim)
            }
            IconButton(onClick = { vm.showBottle = true }) {
                Icon(Icons.Filled.LocalDrink, null, tint = TextDim)
            }
            IconButton(onClick = { vm.showDiscover = true }) {
                Icon(Icons.Filled.Explore, null, tint = TextDim)
            }
            IconButton(onClick = { vm.showSettings = true }) {
                Icon(Icons.Filled.Settings, null, tint = TextDim)
            }
            IconButton(onClick = { IM.loadSessions() }) {
                Icon(Icons.Filled.Refresh, null, tint = TextDim)
            }
            IconButton(onClick = { vm.rotateDevice() }) {
                Icon(Icons.Filled.Logout, null, tint = TextDim)
            }
        }

        if (err.isNotBlank()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF3A1E24))
                    .padding(12.dp)
            ) {
                Text(err, color = Color(0xFFFF8A8A), fontSize = 12.sp)
            }
        }

        if (sessions.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFF232637), Color(0xFF1A1C28)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("💬", fontSize = 28.sp)
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("还没有会话", color = TextDim, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("去首页点点赞、丢个瓶子就会有人来找你", color = Color(0xFF4A4F63), fontSize = 12.sp)
                    Spacer(Modifier.height(22.dp))
                    var showDlg by remember { mutableStateOf(false) }
                    var peerInput by remember { mutableStateOf("") }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(Purple, Blue)))
                            .clickable { showDlg = true }
                            .padding(horizontal = 22.dp, vertical = 11.dp)
                    ) {
                        Text("手动发起会话", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    if (showDlg) {
                        AlertDialog(
                            onDismissRequest = { showDlg = false },
                            containerColor = CardBg,
                            title = { Text("发起会话", color = TextMain, fontSize = 16.sp) },
                            text = {
                                Column {
                                    Text("输入对方的用户 ID", color = TextDim, fontSize = 12.sp)
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = peerInput,
                                        onValueChange = { peerInput = it.filter { c -> c.isDigit() }.take(10) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Purple, unfocusedBorderColor = Divide,
                                            focusedContainerColor = Color(0xFF101219),
                                            unfocusedContainerColor = Color(0xFF101219),
                                            cursorColor = Purple,
                                            focusedTextColor = TextMain, unfocusedTextColor = TextMain
                                        )
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    if (peerInput.isNotBlank()) {
                                        vm.openChat(peerInput, peerInput)
                                        showDlg = false
                                    }
                                }) { Text("开始", color = Purple) }
                            },
                            dismissButton = {
                                TextButton(onClick = { showDlg = false }) { Text("取消", color = TextDim) }
                            }
                        )
                    }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(sessions, key = { it.userId }) { s ->
                    SessionRow(s) { vm.openChat(s.userId, s.name) }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun SessionRow(s: SessionItem, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(s.name, s.userId)
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(
                s.name.ifBlank { s.userId },
                color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                s.lastMsg.ifBlank { "[图片/其他消息]" },
                color = TextDim, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                fmtTime(s.time),
                color = Color(0xFF4A4F63), fontSize = 11.sp
            )
            Spacer(Modifier.height(6.dp))
            if (s.unread > 0) {
                Box(
                    Modifier
                        .size(19.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF4D6D)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (s.unread > 99) "99+" else s.unread.toString(),
                        color = Color.White,
                        fontSize = if (s.unread > 9) 9.sp else 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else Spacer(Modifier.height(19.dp))
        }
    }
}

@Composable
fun Avatar(name: String, seed: String, size: Int = 48) {
    val colors = listOf(
        listOf(Color(0xFF7C5CFF), Color(0xFF4E9BFF)),
        listOf(Color(0xFFFF7A9A), Color(0xFFFF4D6D)),
        listOf(Color(0xFF37D67A), Color(0xFF2BB5A0)),
        listOf(Color(0xFFFFA63D), Color(0xFFFF6B35))
    )
    val idx = (seed.hashCode() and 0x7fffffff) % colors.size
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(colors[idx])),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.take(1).ifBlank { "?" },
            color = Color.White,
            fontSize = (size / 2.4).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

fun fmtTime(ts: Long): String {
    if (ts <= 0) return ""
    val now = System.currentTimeMillis()
    val d = ts * 1000
    val diff = now - d
    return when {
        diff < 60_000 -> "刚刚"
        diff < 3_600_000 -> "${diff / 60_000}分钟前"
        isToday(d) -> SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(d))
        diff < 86_400_000 * 2 -> "昨天"
        else -> SimpleDateFormat("MM/dd", Locale.CHINA).format(Date(d))
    }
}

private fun isToday(t: Long): Boolean {
    val a = java.util.Calendar.getInstance()
    val b = java.util.Calendar.getInstance().apply { timeInMillis = t }
    return a.get(java.util.Calendar.YEAR) == b.get(java.util.Calendar.YEAR) &&
            a.get(java.util.Calendar.DAY_OF_YEAR) == b.get(java.util.Calendar.DAY_OF_YEAR)
}
