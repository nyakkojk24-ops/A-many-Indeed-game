package com.example.boardgame.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    initialRonMessage: String,
    initialDrawMessage: String,
    initialRuleFile: String,
    onSave: (ronMessage: String, drawMessage: String, ruleFile: String) -> Unit,
    onBack: () -> Unit
) {
    var ronText by remember { mutableStateOf(initialRonMessage) }
    var drawText by remember { mutableStateOf(initialDrawMessage) }
    var selectedRule by remember { mutableStateOf(initialRuleFile) }

    val ruleOptions = listOf(
        "Japan_majang.json" to "日本麻雀（通常）",
        "Japan_majang_Original1.json" to "日本麻雀（オリジナル1：排他解除・数え倍役満）",
        "Japan_sanma.json" to "三人麻雀（北抜きあり・ツモ損あり）",
        "Japan_sanma_no_loss.json" to "三人麻雀（北抜きあり・ツモ損なし）"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF1B5E20)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "個人設定",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(20.dp))

            // ルール選択
            Column(
                modifier = Modifier.fillMaxWidth(0.9f)
            ) {
                Text(
                    text = "使用ルール",
                    color = Color(0xFFFFE082),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                ruleOptions.forEach { (fileName, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        RadioButton(
                            selected = (selectedRule == fileName),
                            onClick = { selectedRule = fileName },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = Color(0xFFFFD54F),
                                unselectedColor = Color(0xFFC8E6C9)
                            )
                        )
                        Text(
                            text = label,
                            color = Color.White,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = ronText,
                onValueChange = { ronText = it },
                label = { Text("ロン和了時の見出し", color = Color(0xFFC8E6C9)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(0.9f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = drawText,
                onValueChange = { drawText = it },
                label = { Text("流局時の見出し", color = Color(0xFFC8E6C9)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(0.9f)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("戻る", color = Color.White)
                }
                Button(
                    onClick = { onSave(ronText, drawText, selectedRule) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F))
                ) {
                    Text("保存", color = Color(0xFF1B1B1B), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}