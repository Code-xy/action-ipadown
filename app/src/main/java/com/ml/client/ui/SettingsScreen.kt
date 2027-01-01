package com.ml.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ml.client.core.AutoPilot
import com.ml.client.core.AutoReply
import com.ml.client.ui.theme.*

@Composable
fun SettingsScreen(vm: AppViewModel) {
    // 用可观察状态持有配置，改动即重组
    var cfg by remember { mutableStateOf(vm.robot.cfg) }
    val logs by AutoReply.logs.collectAsState()
    val pilotLogs by AutoPilot.logs.collectAsState()
    val allLogs = remember(pilotLogs, logs) {
        (pilotLogs + logs).sortedByDescending { it.substringBefore("  ") }
    }

    fun save(block: (com.ml.client.data.RobotCfg) -> Unit) {
        val c = cfg.copy()
        block(c)
        cfg = c              // 新对象 -> 触发重组
        vm.robot.save(c)     // 落盘
    }

    BackHandler { vm.showSettings = false }

    Column(Modifier.fillMaxSize().background(Bg)) {
        // 顶栏
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { vm.showSettings = false }) {
                Icon(Icons.Filled.ArrowBack, null, tint = TextMain)
            }
            Text("AI 与防封", color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
        ) {
            item { SwitchCard("AI 自动回复", "关闭时代理只收不发，最安全", cfg.enabled) { save { c -> c.enabled = it } } }

            item { SectionCard("AI 接口") {
                Field("接口地址", cfg.apiBase) { save { c -> c.apiBase = it } }
                Field("API Key", cfg.apiKey, true) { save { c -> c.apiKey = it } }
                Field("模型", cfg.model) { save { c -> c.model = it } }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF232637))
                            .clickable(enabled = !vm.modelLoading) { vm.loadModels() }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            if (vm.modelLoading) "拉取中…" else "拉取模型列表",
                            color = if (vm.modelLoading) TextDim else Purple, fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    if (vm.modelTip.isNotBlank())
                        Text(vm.modelTip, color = Color(0xFF8E94AA), fontSize = 11.sp)
                }
                Spacer(Modifier.height(6.dp))
                Text("语气", color = TextDim, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                ToneRow(listOf("默认", "灵动撩人", "温柔软萌", "高冷知性"), cfg.tone) { save { c -> c.tone = it } }
                Spacer(Modifier.height(6.dp))
                ToneRow(listOf("俏皮可爱", "成熟御姐", "直球热情", "清冷文艺"), cfg.tone) { save { c -> c.tone = it } }
                Spacer(Modifier.height(10.dp))
                Field("人设（留空用默认）", cfg.persona, false, 3) { save { c -> c.persona = it } }
            } }

            item { SectionCard("记忆") {
                SliderRow("短期记忆轮数", "${cfg.memTurns} 轮", cfg.memTurns.toFloat(), 2f..30f) { v ->
                    save { c -> c.memTurns = v.toInt() }
                }
                SwitchCardInline("长期人物画像", cfg.profOn) { save { c -> c.profOn = it } }
                SliderRow("每 N 轮提炼画像", "${cfg.profEvery} 轮", cfg.profEvery.toFloat(), 3f..30f) { v ->
                    save { c -> c.profEvery = v.toInt() }
                }
                Hint("短期=每次带给 AI 的最近对话；画像=长期记住对方的性格/喜好/态度，永不过期")
            } }

            item { SectionCard("节奏 · 拟人化") {
                SliderRow("回复前等待", "${cfg.delayMin}~${cfg.delayMax} ms", cfg.delayMin.toFloat(), 500f..12000f) { v ->
                    save { c -> c.delayMin = v.toInt(); if (c.delayMax < c.delayMin + 500) c.delayMax = c.delayMin + 2500 }
                }
                SliderRow("每字打字时长", "${cfg.perCharMs} ms", cfg.perCharMs.toFloat(), 20f..120f) { v ->
                    save { c -> c.perCharMs = v.toInt() }
                }
                SliderRow("分段发送概率", "${cfg.splitChance}%", cfg.splitChance.toFloat(), 0f..80f) { v ->
                    save { c -> c.splitChance = v.toInt() }
                }
                Hint("分段 = 一句拆两条发，真人常这样，能显著降低脚本特征")
            } }

            item { SectionCard("频控 · 命门") {
                SliderRow("每小时上限", "${cfg.hourlyLimit} 条", cfg.hourlyLimit.toFloat(), 1f..40f) { v ->
                    save { c -> c.hourlyLimit = v.toInt() }
                }
                SliderRow("每天上限", "${cfg.dailyLimit} 条", cfg.dailyLimit.toFloat(), 5f..300f) { v ->
                    save { c -> c.dailyLimit = v.toInt() }
                }
                SliderRow("同一人冷却", "${cfg.peerCoolMin} 分钟", cfg.peerCoolMin.toFloat(), 0f..60f) { v ->
                    save { c -> c.peerCoolMin = v.toInt() }
                }
                SliderRow("随机不回", "${cfg.skipChance}%", cfg.skipChance.toFloat(), 0f..40f) { v ->
                    save { c -> c.skipChance = v.toInt() }
                }
                Hint("真人不会每条都秒回。留 5~15% 不回，比全回安全得多")
            } }

            item { SectionCard("在线时段") {
                SwitchCardInline("夜间静默", cfg.nightOn) { save { c -> c.nightOn = it } }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) { Field("开始", cfg.nightStart) { save { c -> c.nightStart = it } } }
                    Box(Modifier.weight(1f)) { Field("结束", cfg.nightEnd) { save { c -> c.nightEnd = it } } }
                }
                Hint("24 小时在线的号最容易被打成机器人")
            } }

            item { SectionCard("内容安全") {
                Field("风险词（逗号分隔）", cfg.keywords, false, 3) { save { c -> c.keywords = it } }
                SliderRow("相似度阈值", "≥${cfg.dupThreshold}% 改写", cfg.dupThreshold.toFloat(), 50f..100f) { v ->
                    save { c -> c.dupThreshold = v.toInt() }
                }
                Hint("命中风险词会自动换成安全话术；重复度太高会改写，防止被判复读机")
            } }

            item { SectionCard("自动捞瓶") {
                SwitchCardInline("启用自动捞瓶", cfg.autoPick) { save { c -> c.autoPick = it } }
                SliderRow("间隔下限", "${cfg.pickMin} 分钟", cfg.pickMin.toFloat(), 3f..60f) { v ->
                    save { c -> c.pickMin = v.toInt(); if (c.pickMax < c.pickMin + 3) c.pickMax = c.pickMin + 8 }
                }
                SliderRow("间隔上限", "${cfg.pickMax} 分钟", cfg.pickMax.toFloat(), 5f..120f) { v ->
                    save { c -> c.pickMax = v.toInt() }
                }
                SliderRow("每轮喜欢", "${cfg.autoLove} 个", cfg.autoLove.toFloat(), 0f..5f) { v ->
                    save { c -> c.autoLove = v.toInt() }
                }
                SliderRow("每日喜欢上限", "${cfg.loveDaily} 个", cfg.loveDaily.toFloat(), 10f..200f) { v ->
                    save { c -> c.loveDaily = v.toInt() }
                }
                SwitchCardInline("捞到后自动打招呼（私聊）", cfg.pickGreet) { save { c -> c.pickGreet = it } }
                SliderRow("每轮打招呼", "${cfg.greetMax} 个", cfg.greetMax.toFloat(), 0f..3f) { v ->
                    save { c -> c.greetMax = v.toInt() }
                }
                SliderRow("每日打招呼上限", "${cfg.greetDaily} 个", cfg.greetDaily.toFloat(), 0f..50f) { v ->
                    save { c -> c.greetDaily = v.toInt() }
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.horizontalGradient(listOf(Purple.copy(alpha = 0.9f), Blue.copy(alpha = 0.7f))))
                        .clickable { com.ml.client.core.AutoPilot.runOnce() }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) { Text("立即测试一次（不等间隔）", color = Color.White, fontSize = 12.5.sp) }
                Hint("捞瓶只读列表不打扰别人；喜欢才会触发通知。建议每轮 1~2 个，别扫")
            } }

            item { SectionCard("失败保护") {
                SliderRow("连续失败", "${cfg.failLimit} 次", cfg.failLimit.toFloat(), 1f..10f) { v ->
                    save { c -> c.failLimit = v.toInt() }
                }
                SliderRow("冷却时长", "${cfg.failCoolMin} 分钟", cfg.failCoolMin.toFloat(), 3f..120f) { v ->
                    save { c -> c.failCoolMin = v.toInt() }
                }
                Hint("发送失败/被拒时自动停手，避免越撞越死")
            } }

            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("运行日志", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("清空", color = Purple, fontSize = 12.sp, modifier = Modifier.clickable { AutoReply.clearLogs() })
                }
            }
            if (allLogs.isEmpty()) {
                item { Text("暂无记录。开启后这里会显示每次捞瓶/回复的决策原因", color = Color(0xFF4A4F63), fontSize = 12.sp) }
            } else {
                items(allLogs) { line ->
                    val isPick = line.contains("捞") || line.contains("喜欢")
                    Text(
                        line,
                        color = if (isPick) Color(0xFF7E94AA) else Color(0xFF9E8FCF),
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }

    if (vm.showModelPicker) {
        AlertDialog(
            onDismissRequest = { vm.showModelPicker = false },
            containerColor = CardBg,
            title = { Text("选择模型（${vm.modelList.size}）", color = TextMain, fontSize = 15.sp) },
            text = {
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(vm.modelList) { m ->
                        Text(
                            m,
                            color = if (m == cfg.model) Purple else TextMain,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    save { c -> c.model = m }
                                    vm.showModelPicker = false
                                }
                                .padding(vertical = 9.dp, horizontal = 4.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.showModelPicker = false }) { Text("关闭", color = TextDim) }
            }
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(CardBg)
            .padding(16.dp)
    ) {
        Text(title, color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun SwitchCard(title: String, desc: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (value) Brush.linearGradient(listOf(Color(0xFF2A2350), Color(0xFF1B2740)))
                else Brush.linearGradient(listOf(CardBg, CardBg))
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text(desc, color = TextDim, fontSize = 11.5.sp)
        }
        Switch(
            checked = value, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Purple,
                uncheckedThumbColor = Color(0xFF8A8FA3),
                uncheckedTrackColor = Color(0xFF2A2E40)
            )
        )
    }
}

@Composable
private fun SwitchCardInline(title: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = TextMain, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = value, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = Purple,
                uncheckedThumbColor = Color(0xFF8A8FA3), uncheckedTrackColor = Color(0xFF2A2E40)
            )
        )
    }
}

@Composable
private fun Field(label: String, value: String, secret: Boolean = false, lines: Int = 1, onChange: (String) -> Unit) {
    var text by remember { mutableStateOf(value) }
    LaunchedEffect(value) { if (text != value) text = value }
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Text(label, color = TextDim, fontSize = 11.5.sp)
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; onChange(it) },
            singleLine = lines == 1,
            maxLines = lines,
            visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Purple, unfocusedBorderColor = Divide,
                focusedContainerColor = Color(0xFF101219), unfocusedContainerColor = Color(0xFF101219),
                cursorColor = Purple, focusedTextColor = TextMain, unfocusedTextColor = TextMain
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SliderRow(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, color = TextMain, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
            Text(valueText, color = Purple, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Purple,
                activeTrackColor = Purple,
                inactiveTrackColor = Color(0xFF2A2E40)
            )
        )
    }
}

@Composable
private fun ToneRow(items: List<String>, current: String, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { t ->
            val sel = t == current
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (sel) Brush.linearGradient(listOf(Purple, Blue))
                        else Brush.linearGradient(listOf(Color(0xFF232637), Color(0xFF232637)))
                    )
                    .clickable { onPick(t) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(t, color = if (sel) Color.White else TextDim, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, color = Color(0xFF5A6076), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
}
