package com.ml.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ml.client.ui.theme.*

@Composable
fun LoginScreen(vm: AppViewModel) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1B1246), Color(0xFF0E0F18), Bg)
                )
            )
    ) {
        // 顶部光斑
        Box(
            Modifier
                .size(320.dp)
                .offset(x = (-80).dp, y = (-120).dp)
                .background(
                    Brush.radialGradient(listOf(Purple.copy(alpha = 0.45f), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            Modifier
                .size(260.dp)
                .align(Alignment.TopEnd)
                .offset(x = 90.dp, y = 40.dp)
                .background(
                    Brush.radialGradient(listOf(Blue.copy(alpha = 0.30f), Color.Transparent)),
                    CircleShape
                )
        )

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(96.dp))

            // Logo
            Box(
                Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(Purple, Blue))),
                contentAlignment = Alignment.Center
            ) {
                Text("陌", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(20.dp))
            Text("陌聊助手", color = TextMain, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                "独立客户端 · 消息收发",
                color = TextDim, fontSize = 13.sp
            )

            Spacer(Modifier.height(40.dp))

            // 卡片
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF14161F))
                    .padding(22.dp)
            ) {
                Text("手机号登录", color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = vm.phone,
                    onValueChange = { s -> vm.phone = s.filter { it.isDigit() }.take(11) },
                    placeholder = { Text("请输入手机号", color = TextDim, fontSize = 14.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = vm.code,
                        onValueChange = { s -> vm.code = s.filter { it.isDigit() }.take(6) },
                        placeholder = { Text("验证码", color = TextDim, fontSize = 14.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF232637))
                            .clickable(enabled = vm.countdown == 0 && !vm.busy) { vm.sendCode() }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (vm.countdown > 0) "${vm.countdown}s" else "获取验证码",
                            color = if (vm.countdown > 0) TextDim else Purple,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                // 登录按钮
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (vm.busy) Brush.horizontalGradient(listOf(Color(0xFF3A3D52), Color(0xFF3A3D52)))
                            else Brush.horizontalGradient(listOf(Purple, Blue))
                        )
                        .clickable(enabled = !vm.busy) { vm.login() },
                    contentAlignment = Alignment.Center
                ) {
                    if (vm.busy) {
                        CircularProgressIndicator(
                            color = Color.White, strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text("登 录", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (vm.tip.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        vm.tip,
                        color = if (vm.tip.contains("成功")) Online else Color(0xFFFF6B6B),
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // 底部设备信息
            Column(
                Modifier.padding(bottom = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("设备标识  ${vm.deviceId}", color = Color(0xFF5A5F73), fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                Row {
                    Text(
                        "换一台设备",
                        color = Purple.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { vm.rotateDevice() }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Text(
                        "  登录即表示同意用户协议",
                        color = Color(0xFF44485A), fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Purple,
    unfocusedBorderColor = Divide,
    focusedContainerColor = Color(0xFF101219),
    unfocusedContainerColor = Color(0xFF101219),
    cursorColor = Purple,
    focusedTextColor = TextMain,
    unfocusedTextColor = TextMain
)
