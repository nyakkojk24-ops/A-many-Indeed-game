package com.example.boardgame.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    onSave: (ronMessage: String, drawMessage: String) -> Unit,
    onBack: () -> Unit
) {
    var ronText by remember { mutableStateOf(initialRonMessage) }
    var drawText by remember { mutableStateOf(initialDrawMessage) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = Color(0xFFFFB300),
        unfocusedBorderColor = Color(0xFF81C784),
        focusedLabelColor = Color(0xFFFFE082),
        unfocusedLabelColor = Color(0xFFC8E6C9)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF144A18))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF0C2E0F),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .width(420.dp)
                    .padding(horizontal = 32.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "個人設定",
                    color = Color(0xFFFFE082),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = ronText,
                    onValueChange = { ronText = it },
                    label = { Text("ロン和了時の見出し") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = drawText,
                    onValueChange = { drawText = it },
                    label = { Text("流局時の見出し") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(24.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onBack,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("戻る", color = Color(0xFFC8E6C9))
                    }
                    Button(
                        onClick = { onSave(ronText, drawText) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFB300),
                            contentColor = Color(0xFF1B1B1B)
                        )
                    ) {
                        Text("保存する", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
