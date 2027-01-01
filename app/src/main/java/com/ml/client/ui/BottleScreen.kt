package com.ml.client.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ml.client.ui.theme.*

@Composable
fun BottleScreen(vm: AppViewModel) {
    BackHandler { vm.showBottle = false }
    var reply by remember { mutableStateOf("") }
    val b = vm.bottle

    LaunchedEffect(Unit) { if (vm.bottle == null) vm.pickBottle() }

    Column(Modifier.fillMaxSize().background(Bg).imePadding()) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { vm.showBottle = false }) {
                Icon(Icons.Filled.ArrowBack, null, tint = TextMain)
            }
            Column(Modifier.weight(1f)) {
                Text("漂流瓶", color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (vm.bottleBusy) "捞取中…" else "捞一个看看",
                    color = TextDim, fontSize = 11.5.sp
                )
            }
            IconButton(onClick = { vm.pickBottle() }) {
                Icon(Icons.Filled.Refresh, null, tint = TextDim)
            }
        }

        if (vm.bottleTip.isNotBlank()) {
            Text(
                vm.bottleTip, color = Color(0xFFFF9A6B), fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        Box(Modifier.fillMaxSize()) {
            if (b == null) {
                Column(
                    Modifier.fillMaxSize().padding(bottom = 80.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier.size(88.dp).clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFF2A2350), Color(0xFF1B2740)))),
                        contentAlignment = Alignment.Center
                    ) { Text("🍾", fontSize = 38.sp) }
                    Spacer(Modifier.height(18.dp))
                    Text("海面很平静", color = TextDim, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("点下面捞一个", color = Color(0xFF4A4F63), fontSize = 12.sp)
                    Spacer(Modifier.height(24.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(Purple, Blue)))
                            .clickable(enabled = !vm.bottleBusy) { vm.pickBottle() }
                            .padding(horizontal = 34.dp, vertical = 13.dp)
                    ) {
                        Text(
                            if (vm.bottleBusy) "捞取中…" else "捞一个漂流瓶",
                            color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    item {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFF232042), Color(0xFF1A2333)))
                                )
                                .padding(20.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!b.avatar.isNullOrBlank()) {
                                    coil.compose.AsyncImage(
                                        model = b.avatar, contentDescription = null,
                                        modifier = Modifier.size(40.dp).clip(CircleShape)
                                    )
                                } else {
                                    Avatar(b.nickname.orEmpty(), b.userId.toString(), 40)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        b.nickname.orEmpty().ifBlank { "匿名" },
                                        color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        listOfNotNull(
                                            b.city?.ifBlank { null },
                                            b.created_at?.ifBlank { null }
                                        ).joinToString(" · "),
                                        color = TextDim, fontSize = 10.5.sp
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "「${b.content.orEmpty()}」",
                                color = Color(0xFFE8E4FF), fontSize = 17.sp, lineHeight = 27.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF2A2E40))
                                        .clickable { vm.pickBottle() }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) { Text("换一个", color = TextDim, fontSize = 12.sp) }
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF2A2E40))
                                        .clickable {
                                            vm.closeBottleAndChat(b)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) { Text("进他主页聊", color = Blue, fontSize = 12.sp) }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(16.dp))
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(CardBg)
                                .padding(16.dp)
                        ) {
                            Text("回复这个瓶子", color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = reply,
                                onValueChange = { reply = it.take(200) },
                                placeholder = { Text("说点什么…", color = TextDim, fontSize = 13.sp) },
                                minLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Purple, unfocusedBorderColor = Divide,
                                    focusedContainerColor = Color(0xFF101219),
                                    unfocusedContainerColor = Color(0xFF101219),
                                    cursorColor = Purple,
                                    focusedTextColor = TextMain, unfocusedTextColor = TextMain
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.horizontalGradient(listOf(Purple, Blue)))
                                        .clickable(enabled = !vm.bottleBusy && reply.isNotBlank()) {
                                            vm.replyBottle(reply.trim())
                                            reply = ""
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("回复瓶子", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                                Box(
                                    Modifier
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF232637))
                                        .clickable(enabled = !vm.bottleBusy && reply.isNotBlank()) {
                                            vm.send(reply.trim())
                                            vm.replyBottle(reply.trim())
                                            reply = ""
                                        }
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text("回复+私聊", color = TextDim, fontSize = 12.sp) }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(40.dp)) }
                }
            }
        }
    }
}
