package com.ml.client.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ml.client.data.ChatMsg
import com.ml.client.im.IM
import com.ml.client.ui.theme.*
import java.io.File

private val EMOJIS = listOf(
    "😀","😄","😁","😆","😅","😂","🤣","😊","😇","🙂","🙃","😉",
    "😌","😍","🥰","😘","😗","😙","😚","😋","😛","😝","😜","🤪",
    "🤨","🧐","🤓","😎","🥳","😏","😒","😞","😔","😟","😕","🙁",
    "😣","😖","😫","😩","🥺","😢","😭","😤","😠","😡","🤬","🤯",
    "😳","🥵","🥶","😱","😨","😰","😥","😓","🤗","🤔","🤭","🤫",
    "🤥","😶","😐","😑","😬","🙄","😯","😦"
)

@Composable
fun ChatScreen(vm: AppViewModel) {
    val msgs by IM.messages.collectAsState()
    val name by IM.peerName.collectAsState()
    val err by IM.lastError.collectAsState()
    var input by remember { mutableStateOf("") }
    var showEmoji by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val ctx = LocalContext.current

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val f = copyToCache(ctx, uri)
            if (f != null) {
                sending = true
                IM.sendImage(f.absolutePath) { sending = false }
            }
        }
    }

    LaunchedEffect(msgs.size, msgs.lastOrNull()?.msgId) {
        if (msgs.isNotEmpty()) runCatching { listState.animateScrollToItem(msgs.size - 1) }
    }

    BackHandler { vm.closeChat() }

    Column(Modifier.fillMaxSize().background(Bg).imePadding()) {

        // 顶部
        Row(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFF12141D))
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { vm.closeChat() }) {
                Icon(Icons.Filled.ArrowBack, null, tint = TextMain)
            }
            Avatar(name.ifBlank { vm.peerName }, vm.peer, 36)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(name.ifBlank { "聊天" }, color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(if (sending) "发送中…" else "在线", color = if (sending) TextDim else Online, fontSize = 11.sp)
            }
        }

        if (err.isNotBlank()) {
            Text(
                err, color = Color(0xFFFF8A8A), fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // 消息区
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (msgs.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(top = 120.dp), contentAlignment = Alignment.Center) {
                        Text("还没有聊天记录，打个招呼吧 👋", color = TextDim, fontSize = 13.sp)
                    }
                }
            }
            items(msgs, key = { it.msgId.ifBlank { it.time.toString() + it.text.hashCode() } }) { m ->
                Bubble(m, vm.peer)
            }
        }

        // 表情面板
        AnimatedVisibility(visible = showEmoji) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(Color(0xFF12141D)),
                contentPadding = PaddingValues(8.dp)
            ) {
                gridItems(EMOJIS) { e ->
                    Box(
                        Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                IM.sendEmoji(e)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(e, fontSize = 22.sp)
                    }
                }
            }
        }

        // 输入栏
        Row(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFF12141D))
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            IconButton(onClick = { showEmoji = !showEmoji }) {
                Icon(Icons.Filled.EmojiEmotions, null, tint = if (showEmoji) Purple else TextDim)
            }
            IconButton(onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                Icon(Icons.Filled.Add, null, tint = TextDim)
            }
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF1E2130))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                TextField(
                    value = input,
                    onValueChange = { input = it.take(500) },
                    placeholder = { Text("说点什么…", color = TextDim, fontSize = 14.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = Purple,
                        focusedTextColor = TextMain,
                        unfocusedTextColor = TextMain
                    ),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.width(7.dp))
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        if (input.isBlank()) Brush.linearGradient(listOf(Color(0xFF2A2E40), Color(0xFF2A2E40)))
                        else Brush.linearGradient(listOf(Purple, Blue))
                    )
                    .clickable(enabled = input.isNotBlank()) {
                        vm.send(input.trim())
                        input = ""
                        showEmoji = false
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send, null,
                    tint = if (input.isBlank()) TextDim else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun Bubble(m: ChatMsg, peer: String) {
    if (m.type == 3) {
        Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
            Text(
                m.text,
                color = Color(0xFF6B7189),
                fontSize = 11.5.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(horizontal = 30.dp)
            )
        }
        return
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = if (m.isSelf) Arrangement.End else Arrangement.Start
    ) {
        Column(horizontalAlignment = if (m.isSelf) Alignment.End else Alignment.Start) {
            Box(
                Modifier
                    .widthIn(max = 240.dp)
                    .clip(
                        if (m.isSelf) RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
                        else RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                    )
                    .background(
                        if (m.isSelf) Brush.linearGradient(listOf(Purple, PurpleDeep))
                        else Brush.linearGradient(listOf(Color(0xFF222636), Color(0xFF222636)))
                    )
                    .padding(if (m.type == 1) 3.dp else 13.dp)
            ) {
                when (m.type) {
                    1 -> {
                        val model: Any? = when {
                            m.url.startsWith("http") -> m.url
                            m.url.isNotBlank() -> File(m.url)
                            else -> null
                        }
                        if (model != null) {
                            AsyncImage(
                                model = model,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .widthIn(max = 220.dp)
                                    .heightIn(max = 280.dp)
                                    .clip(RoundedCornerShape(15.dp))
                            )
                        } else Text("[图片]", color = Color.White, fontSize = 14.sp)
                    }
                    2 -> Text(m.text, color = if (m.isSelf) Color.White else TextMain, fontSize = 15.sp)
                    else -> Text(
                        m.text,
                        color = if (m.isSelf) Color.White else TextMain,
                        fontSize = 15.sp,
                        lineHeight = 21.sp
                    )
                }
            }
            if (m.isSelf && m.type == 0) {
                Spacer(Modifier.height(2.dp))
                Text(
                    if (m.read) "已读" else "未读",
                    color = if (m.read) Online.copy(alpha = 0.85f) else Color(0xFF5A6076),
                    fontSize = 9.5.sp
                )
            }
        }
    }
}

private fun copyToCache(ctx: android.content.Context, uri: Uri): File? = try {
    val f = File(ctx.cacheDir, "img_${System.currentTimeMillis()}.jpg")
    ctx.contentResolver.openInputStream(uri)?.use { input ->
        f.outputStream().use { input.copyTo(it) }
    }
    if (f.length() > 0) f else null
} catch (e: Exception) { null }
