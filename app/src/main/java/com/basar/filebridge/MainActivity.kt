package com.basar.filebridge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.basar.filebridge.ui.ClientScreen
import com.basar.filebridge.ui.HostScreen
import com.basar.filebridge.ui.theme.CyanAccent
import com.basar.filebridge.ui.theme.DarkCard
import com.basar.filebridge.ui.theme.FileBridgeBackgroundGradient
import com.basar.filebridge.ui.theme.FileBridgeButtonGradient
import com.basar.filebridge.ui.theme.FileBridgeTheme
import com.basar.filebridge.ui.theme.TextMuted
import com.basar.filebridge.ui.theme.TextWhite

private enum class Screen { HOME, HOST, CLIENT }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        Thread.setDefaultUncaughtExceptionHandler(CrashHandler(applicationContext))
        super.onCreate(savedInstanceState)
        setContent {
            FileBridgeTheme {
                var screen by remember { mutableStateOf(Screen.HOME) }
                Surface(modifier = Modifier.fillMaxSize()) {
                    when (screen) {
                        Screen.HOME -> HomeScreen(
                            onPickHost = { screen = Screen.HOST },
                            onPickClient = { screen = Screen.CLIENT }
                        )
                        Screen.HOST -> HostScreen(onBack = { screen = Screen.HOME })
                        Screen.CLIENT -> ClientScreen(onBack = { screen = Screen.HOME })
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(onPickHost: () -> Unit, onPickClient: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FileBridgeBackgroundGradient)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {

            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(FileBridgeButtonGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Folder,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp).align(Alignment.TopEnd)
                )
            }

            Spacer(Modifier.height(20.dp))

            Text("FileBridge", color = TextWhite, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(4.dp))
            Text("Your Files • Your Choice", color = CyanAccent, fontSize = 14.sp, letterSpacing = 1.sp)

            Spacer(Modifier.height(28.dp))

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🚀 স্বাগতম!", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "এই ফোনটা কোন ভূমিকায় থাকবে? Host নাকি Client, বেছে নিন।",
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = onPickHost,
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(FileBridgeButtonGradient, shape = RoundedCornerShape(26.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Folder, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Host — এই ফোনের ফাইল শেয়ার করুন", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            OutlinedButton(
                onClick = onPickClient,
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.5.dp, CyanAccent),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Icon(Icons.Filled.Group, contentDescription = null, tint = CyanAccent)
                Spacer(Modifier.width(8.dp))
                Text("Client — অন্য ফোনের ফাইল দেখুন", color = CyanAccent, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(28.dp))
            Text("Read • Manage • Enjoy", color = TextMuted, fontSize = 12.sp)
            Spacer(Modifier.height(20.dp))
            Text("Created by Mohammad Khadimul Basar ❤️", color = TextMuted, fontSize = 11.sp)
        }
    }
}
