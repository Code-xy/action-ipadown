package com.ml.client.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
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
fun PublishScreen(vm: AppViewModel) {
    BackHandler { vm.showPublish = false }

    Column(Modifier.fillMaxSize().background(Bg)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { vm.showPublish = false }) {
                Icon(Icons.Filled.ArrowBack, null, tint = TextMain)
            }
            Text("扔漂流瓶", color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }

        Column(Modifier.padding(horizontal = 16.dp)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardBg)
                    .padding(16.dp)
            ) {
                OutlinedTextField(
                    value = vm.publishText,
                    onValueChange = { vm.publishText = it.take(300) },
                    placeholder = { Text("说点什么，会被别人捞到…", color = TextDim, fontSize = 14.sp) },
                    minLines = 5,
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
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text("${vm.publishText.length}/300", color = TextDim, fontSize = 11.sp)
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(Purple, Blue)))
                        .clickable(enabled = !vm.publishBusy) { vm.throwBottle(vm.publishText.trim()) },
                    contentAlignment = Alignment.Center
                ) {
                    if (vm.publishBusy) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    else Text("扔出去", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                if (vm.publishTip.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        vm.publishTip,
                        color = if (vm.publishTip.contains("成功")) Online else Color(0xFFFF9A6B),
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "提示：每天扔 1~3 条就够。扔太多会被判定为营销号，反而招封。",
                color = Color(0xFF5A6076), fontSize = 11.5.sp, lineHeight = 17.sp
            )
        }
    }
}
