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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.activity.compose.BackHandler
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
fun WalletScreen(vm: AppViewModel) {
    LaunchedEffect(Unit) { vm.loadWallet() }

    var name by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }
    var pick by remember { mutableIntStateOf(0) }

    BackHandler { vm.showWallet = false }

    Column(
        Modifier
            .fillMaxSize()
            .background(Bg)
    ) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { vm.showWallet = false }) {
                Icon(Icons.Filled.ArrowBack, null, tint = TextMain)
            }
            Text("钱包", color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            IconButton(onClick = { vm.loadWallet() }) {
                Icon(Icons.Filled.Refresh, null, tint = TextDim)
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            // 余额卡
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF3A2E6E), Color(0xFF1E2A4A))))
                        .padding(20.dp)
                ) {
                    Text("我的陌撩币", color = Color(0xFFB9B3E0), fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            vm.coin.toString(),
                            color = Color(0xFFFFD86B), fontSize = 38.sp, fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("币", color = Color(0xFFB9B3E0), fontSize = 13.sp, modifier = Modifier.padding(bottom = 7.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "100 币 ≈ 1 元起兑 · 提现只需收款账号，无需实名",
                        color = Color(0xFF8C86B8), fontSize = 11.sp
                    )
                }
            }

            // 档位
            item {
                Spacer(Modifier.height(16.dp))
                Text("选择档位", color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val list = if (vm.ratios.isEmpty())
                        listOf(com.ml.client.data.RatioItem(200, 200))
                    else vm.ratios.filter { it.coin > 0 }
                    list.forEachIndexed { i, r ->
                        val sel = pick == i
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (sel) Brush.linearGradient(listOf(Purple, Blue))
                                    else Brush.linearGradient(listOf(Color(0xFF232637), Color(0xFF232637)))
                                )
                                .clickable { pick = i }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${r.coin} 币", color = if (sel) Color.White else TextMain, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text("档位${i + 1}", color = if (sel) Color(0xCCFFFFFF) else TextDim, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            // 表单
            item {
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(CardBg)
                        .padding(16.dp)
                ) {
                    Text("提现信息", color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(20) },
                        placeholder = { Text("收款人姓名", color = TextDim, fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors2(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = account,
                        onValueChange = { account = it.take(40) },
                        placeholder = { Text("支付宝 / 微信号 / 手机号", color = TextDim, fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors2(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (vm.walletBusy) Brush.horizontalGradient(listOf(Color(0xFF3A3D52), Color(0xFF3A3D52)))
                                else Brush.horizontalGradient(listOf(Color(0xFFFFB84D), Color(0xFFFF7A45)))
                            )
                            .clickable(enabled = !vm.walletBusy) {
                                val c = if (vm.ratios.isEmpty()) 200 else (vm.ratios.filter { it.coin > 0 }.getOrNull(pick)?.coin ?: 200)
                                if (name.isBlank()) vm.walletTip = "请填写收款人姓名"
                                else if (account.isBlank()) vm.walletTip = "请填写收款账号"
                                else vm.doWithdraw(name.trim(), account.trim(), c)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (vm.walletBusy) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        else Text("申请提现", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (vm.walletTip.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(vm.walletTip, color = Color(0xFFFF9A6B), fontSize = 12.sp)
                    }
                }
            }

            // 流水
            item {
                Spacer(Modifier.height(18.dp))
                Text("提现记录", color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
            }
            if (vm.records.isEmpty()) {
                item { Text("暂无记录", color = Color(0xFF4A4F63), fontSize = 12.sp) }
            } else {
                items(vm.records, key = { it.id.toString() + it.created_at }) { r ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(Color(0xFF232637)),
                            contentAlignment = Alignment.Center
                        ) { Text("¥", color = Color(0xFFFFD86B), fontSize = 14.sp) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${r.coin} 币", color = TextMain, fontSize = 13.sp)
                            Text(r.created_at, color = TextDim, fontSize = 10.5.sp)
                        }
                        Text(
                            when (r.status) { 0 -> "审核中"; 1 -> "已到账"; 2 -> "已驳回"; else -> "-" },
                            color = when (r.status) { 1 -> Online; 2 -> Color(0xFFFF6B6B); else -> TextDim },
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }
}

@Composable
private fun fieldColors2() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Purple,
    unfocusedBorderColor = Divide,
    focusedContainerColor = Color(0xFF101219),
    unfocusedContainerColor = Color(0xFF101219),
    cursorColor = Purple,
    focusedTextColor = TextMain,
    unfocusedTextColor = TextMain
)
