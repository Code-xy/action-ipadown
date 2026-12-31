package com.ml.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ml.client.data.FlowUser
import com.ml.client.ui.theme.*

@Composable
fun DiscoverScreen(vm: AppViewModel) {
    LaunchedEffect(Unit) { if (vm.flows.isEmpty()) vm.loadFlows(true) }

    BackHandler { vm.showDiscover = false }

    Column(Modifier.fillMaxSize().background(Bg)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { vm.showDiscover = false }) {
                Icon(Icons.Filled.ArrowBack, null, tint = TextMain)
            }
            Column(Modifier.weight(1f)) {
                Text("发现", color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (vm.flowsBusy) "加载中…" else "漂流中的人 ${vm.flows.size}",
                    color = TextDim, fontSize = 11.5.sp
                )
            }
            if (vm.flowsTip.isNotBlank()) {
                Text(vm.flowsTip, color = Color(0xFFFF8A8A), fontSize = 11.sp, modifier = Modifier.padding(end = 8.dp))
            }
            IconButton(onClick = { vm.loadFlows(true) }) {
                Icon(Icons.Filled.Refresh, null, tint = TextDim)
            }
        }

        Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
        ) {
            items(vm.flows, key = { it.id }) { u -> FlowCard(vm, u) }
            item {
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (vm.flowsBusy) CircularProgressIndicator(color = Purple, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    else Text(
                        "加载更多",
                        color = Purple, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { vm.loadFlows(false) }.padding(10.dp)
                    )
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
        FloatingActionButton(
            onClick = { vm.showPublish = true },
            containerColor = Purple,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).navigationBarsPadding()
        ) { Icon(Icons.Filled.Add, null) }
        }
    }
}

@Composable
private fun FlowCard(vm: AppViewModel, u: FlowUser) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(CardBg)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                if (!u.avatar.isNullOrBlank()) {
                    AsyncImage(
                        model = u.avatar ?: "", contentDescription = null,
                        modifier = Modifier.size(52.dp).clip(CircleShape)
                    )
                } else {
                    Avatar(u.nickname.orEmpty(), u.id.toString(), 52)
                }
                if (u.online > 0) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(Online)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        u.nickname.orEmpty().ifBlank { "用户${u.id}" },
                        color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (u.sex == 1) Color(0xFF2A3F66) else Color(0xFF5A2A44))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(if (u.sex == 1) "♂" else "♀", color = if (u.sex == 1) Blue else Color(0xFFFF7A9A), fontSize = 10.sp)
                    }
                    if (u.auth > 0) {
                        Spacer(Modifier.width(4.dp))
                        Text("已实名", color = Online, fontSize = 9.sp)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    listOfNotNull(
                        u.city?.ifBlank { null },
                        if (u.member_level > 1) "V${u.member_level}" else null,
                        "❤ ${u.loves ?: "0"}"
                    ).joinToString(" · "),
                    color = TextDim, fontSize = 11.5.sp
                )
            }
        }

        if (!u.sign.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                u.sign ?: "", color = Color(0xFFB6BCCD), fontSize = 12.5.sp, lineHeight = 18.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionPill(
                text = if (u.isLove) "已喜欢" else "喜欢",
                active = u.isLove, activeColor = Color(0xFFFF4D6D)
            ) { vm.doLove(u) }
            ActionPill(
                text = if (u.follow) "已关注" else "关注",
                active = u.follow, activeColor = Blue
            ) { vm.doFollow(u) }
            ActionPill(text = "私聊", active = true, activeColor = Purple, enabled = true) {
                vm.showDiscover = false
                vm.openChat(u.id.toString(), u.nickname.orEmpty().ifBlank { u.id.toString() })
            }
        }
    }
}

@Composable
private fun ActionPill(text: String, active: Boolean, activeColor: Color, enabled: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (active) Brush.linearGradient(listOf(activeColor.copy(alpha = 0.9f), activeColor.copy(alpha = 0.6f)))
                else Brush.linearGradient(listOf(Color(0xFF232637), Color(0xFF232637)))
            )
            .clickable(enabled = enabled || !active) { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(text, color = if (active) Color.White else TextDim, fontSize = 12.sp)
    }
}
