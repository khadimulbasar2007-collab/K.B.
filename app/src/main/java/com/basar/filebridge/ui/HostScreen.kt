package com.basar.filebridge.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.basar.filebridge.host.HostForegroundService
import com.basar.filebridge.security.PasswordStore
import com.basar.filebridge.ui.theme.CyanAccent
import com.basar.filebridge.ui.theme.DarkCard
import com.basar.filebridge.ui.theme.ElectricBlue
import com.basar.filebridge.ui.theme.FileBridgeBackgroundGradient
import com.basar.filebridge.ui.theme.TextMuted
import com.basar.filebridge.ui.theme.TextWhite

private const val RECOVERY_EMAIL = "khadimulbasar2007@gmail.com"

private fun sendPasswordEmail(context: android.content.Context, password: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "message/rfc822"
        putExtra(Intent.EXTRA_EMAIL, arrayOf(RECOVERY_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, "FileBridge Host পাসওয়ার্ড")
        putExtra(Intent.EXTRA_TEXT, "আপনার FileBridge Host পাসওয়ার্ড: $password")
    }
    context.startActivity(Intent.createChooser(intent, "ইমেইল পাঠান"))
}

@Composable
fun HostScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val passwordStore = remember { PasswordStore(context) }

    var hasStoragePermission by remember { mutableStateOf(hasAllFilesPermission()) }
    var savedPassword by remember { mutableStateOf(passwordStore.get()) }
    var serviceStarted by remember { mutableStateOf(false) }

    val permissionSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        hasStoragePermission = hasAllFilesPermission()
    }

    val isSharing by HostForegroundService.isSharing.collectAsState()
    val clientConnected by HostForegroundService.isClientConnected.collectAsState()
    val registerFailed by HostForegroundService.registerFailed.collectAsState()

    fun startSharing() {
        if (!serviceStarted) {
            serviceStarted = true
            val intent = Intent(context, HostForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    LaunchedEffect(hasStoragePermission, savedPassword) {
        if (hasStoragePermission && savedPassword != null) startSharing()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FileBridgeBackgroundGradient)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "এই ফোনটা Host (ফাইল যেখানে থাকবে)",
                color = TextWhite,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(20.dp))

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when {
                        !hasStoragePermission -> {
                            Text("ফাইল দেখানোর জন্য স্টোরেজ পারমিশন দরকার।", color = TextMuted)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                permissionSettingsLauncher.launch(intent)
                            }) { Text("পারমিশন দিন") }
                        }

                        savedPassword == null -> {
                            SetPasswordForm { newPassword ->
                                passwordStore.set(newPassword)
                                savedPassword = newPassword
                            }
                        }

                        else -> {
                            if (!isSharing) {
                                CircularProgressIndicator(color = ElectricBlue)
                                Spacer(Modifier.height(12.dp))
                                Text("রিলে সার্ভারের সাথে কানেক্ট হচ্ছে...", color = TextMuted)
                            } else {
                                Text(
                                    if (clientConnected) "✅ একটা ফোন কানেক্টেড, ফাইল ব্রাউজ করছে"
                                    else "🔒 শেয়ারিং চালু আছে, পাসওয়ার্ড দিয়ে অন্য ফোনে কানেক্ট করুন",
                                    color = TextWhite
                                )
                            }
                            if (registerFailed) {
                                Spacer(Modifier.height(8.dp))
                                Text("⚠️ এই পাসওয়ার্ড দিয়ে আরেকটা Host চালু আছে।", color = Color(0xFFFFB84D))
                            }

                            Spacer(Modifier.height(20.dp))
                            OutlinedButton(
                                onClick = { sendPasswordEmail(context, savedPassword!!) },
                                border = BorderStroke(1.dp, CyanAccent)
                            ) { Text("📧 পাসওয়ার্ড Gmail-এ পাঠান", color = CyanAccent) }

                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    context.stopService(Intent(context, HostForegroundService::class.java))
                                    passwordStore.clear()
                                    savedPassword = null
                                    serviceStarted = false
                                },
                                border = BorderStroke(1.dp, CyanAccent)
                            ) { Text("পাসওয়ার্ড পরিবর্তন করুন", color = CyanAccent) }
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
            TextButton(onClick = onBack) { Text("ফিরে যান", color = TextMuted) }
        }
    }
}

@Composable
private fun SetPasswordForm(onConfirmed: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Text("একটা পাসওয়ার্ড সেট করুন", color = TextWhite, style = MaterialTheme.typography.bodyLarge)
    Text(
        "এটা একবারই নিতে হবে। পরে শুধু যার কাছে এই পাসওয়ার্ড থাকবে সে-ই কানেক্ট করতে পারবে।",
        color = TextMuted,
        style = MaterialTheme.typography.bodySmall
    )
    Spacer(Modifier.height(16.dp))
    OutlinedTextField(
        value = password,
        onValueChange = { password = it; error = null },
        label = { Text("পাসওয়ার্ড") },
        visualTransformation = PasswordVisualTransformation()
    )
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        value = confirm,
        onValueChange = { confirm = it; error = null },
        label = { Text("পাসওয়ার্ড আবার লিখুন") },
        visualTransformation = PasswordVisualTransformation()
    )
    error?.let {
        Spacer(Modifier.height(8.dp))
        Text(it, color = MaterialTheme.colorScheme.error)
    }
    Spacer(Modifier.height(16.dp))
    Button(onClick = {
        when {
            password.length < 6 -> error = "কমপক্ষে ৬ অক্ষরের পাসওয়ার্ড দিন"
            password != confirm -> error = "দুইটা পাসওয়ার্ড মিলছে না"
            else -> onConfirmed(password)
        }
    }) { Text("সেট করে শেয়ারিং চালু করুন") }
}

private fun hasAllFilesPermission(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        true
    }
