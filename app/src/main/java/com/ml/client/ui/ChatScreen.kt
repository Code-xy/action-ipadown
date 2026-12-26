package com.ml.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ml.client.data.ChatMsg
import com.ml.client.im.IM
import com.ml.client.ui.theme.*

@Composable
fun ChatScreen(vm: AppViewModel) {
    val msgs by IM.messages.collectAsState()
    val name by IM.peerName.collectAsState()
    val err by IM.lastError.collectAsState()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(msgs.size) {
        if (msgs.isNotEmpty()) listState.animateScrollToItem(msgs.size - 1)
    }

    Column(Modifier.fillMaxSize().background(Bg)) {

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
                Text("在线", color = Online, fontSize = 11.sp)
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
            items(msgs, key = { it.msgId }) { m -> Bubble(m) }
        }

        // 输入栏
        Row(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFF12141D))
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF1E2130))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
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
            Spacer(Modifier.width(9.dp))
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
private fun Bubble(m: ChatMsg) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = if (m.isSelf) Arrangement.End else Arrangement.Start
    ) {
        Box(
            Modifier
                .widthIn(max = 280.dp)
                .clip(
                    if (m.isSelf) RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
                    else RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                )
                .background(
                    if (m.isSelf) Brush.linearGradient(listOf(Purple, PurpleDeep))
                    else Brush.linearGradient(listOf(Color(0xFF222636), Color(0xFF222636)))
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                m.text,
                color = if (m.isSelf) Color.White else TextMain,
                fontSize = 15.sp,
                lineHeight = 21.sp
            )
        }
    }
}
