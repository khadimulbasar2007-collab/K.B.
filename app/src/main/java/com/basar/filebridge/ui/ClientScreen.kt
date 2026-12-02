package com.basar.filebridge.ui

import android.content.ContentValues
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.basar.filebridge.client.ClientSession
import com.basar.filebridge.model.FileEntry
import com.basar.filebridge.security.PasswordStore
import com.basar.filebridge.ui.theme.CyanAccent
import com.basar.filebridge.ui.theme.DarkCard
import com.basar.filebridge.ui.theme.ElectricBlue
import com.basar.filebridge.ui.theme.FileBridgeBackgroundGradient
import com.basar.filebridge.ui.theme.FileBridgeButtonGradient
import com.basar.filebridge.ui.theme.TextMuted
import com.basar.filebridge.ui.theme.TextWhite
import com.basar.filebridge.ui.theme.VividPurple
import kotlinx.coroutines.launch
import java.io.File

private fun isImageFile(name: String): Boolean =
    name.substringAfterLast('.', "").lowercase() in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp")

private fun isVideoFile(name: String): Boolean =
    name.substringAfterLast('.', "").lowercase() in setOf("mp4", "mkv", "3gp", "mov", "webm", "avi")

@Composable
fun ClientScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val passwordStore = remember { PasswordStore(context) }
    var savedPassword by remember { mutableStateOf(passwordStore.get()) }

    if (savedPassword == null) {
        EnterPasswordForm { typed ->
            passwordStore.set(typed)
            savedPassword = typed
        }
        return
    }

    ConnectedClient(
        password = savedPassword!!,
        onForgetPassword = {
            passwordStore.clear()
            savedPassword = null
        },
        onBack = onBack
    )
}

@Composable
private fun EnterPasswordForm(onConfirmed: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().background(FileBridgeBackgroundGradient).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("এই ফোন থেকে অন্য ফোনের ফাইল দেখুন", color = TextWhite, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        Text("Host ফোনে যে পাসওয়ার্ডটা সেট করা হয়েছে, সেটা এখানে দিন।", color = TextMuted)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("পাসওয়ার্ড") },
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = { if (password.isNotBlank()) onConfirmed(password) }) {
            Text("সংরক্ষণ করে কানেক্ট করুন")
        }
    }
}

@Composable
private fun ConnectedClient(password: String, onForgetPassword: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val session = remember(password) { ClientSession(password) }

    val joinState by session.joinState.collectAsState()
    val entries by session.currentEntries.collectAsState()
    val path by session.currentPath.collectAsState()
    val downloadState by session.downloadState.collectAsState()
    val thumbnails by session.thumbnails.collectAsState()

    var previewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var activePath by remember { mutableStateOf<String?>(null) }
    var pendingBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingName by remember { mutableStateOf<String?>(null) }
    var savedMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(password) {
        session.start()
        scope.launch { session.listenForever() }
        session.join()
    }
    DisposableEffect(password) {
        onDispose { session.stop() }
    }

    LaunchedEffect(downloadState) {
        val state = downloadState
        if (state is ClientSession.DownloadState.Done) {
            activePath = null
            pendingBytes = state.bytes
            pendingName = state.suggestedName
            when {
                isImageFile(state.suggestedName) -> {
                    val bmp = BitmapFactory.decodeByteArray(state.bytes, 0, state.bytes.size)
                    previewBitmap = bmp
                }
                isVideoFile(state.suggestedName) -> {
                    try {
                        val tempFile = File(context.cacheDir, state.suggestedName)
                        tempFile.writeBytes(state.bytes)
                        val uri = FileProvider.getUriForFile(
                            context, "com.basar.filebridge.fileprovider", tempFile
                        )
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "video/*")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(intent)
                    } catch (e: Exception) { }
                }
            }
        } else if (state is ClientSession.DownloadState.Failed) {
            activePath = null
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(FileBridgeBackgroundGradient)) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Folder, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("এই ফোন থেকে অন্য ফোনের ফাইল দেখুন", color = TextWhite, fontWeight = FontWeight.Bold)
                        Text("ফোল্ডারে ঢুকে ফাইল দেখুন ও ডাউনলোড করুন", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    Box(
                        modifier = Modifier.size(38.dp).clip(CircleShape).background(FileBridgeButtonGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when (joinState) {
                is ClientSession.JoinState.Joined -> {
                    LaunchedEffect(Unit) { session.openFolder("") }

                    BackHandler(enabled = path.isNotEmpty()) {
                        session.openFolder(path.substringBeforeLast("/", ""))
                    }

                    if (path.isNotEmpty()) {
                        TextButton(onClick = {
                            session.openFolder(path.substringBeforeLast("/", ""))
                        }) { Text("⬆ উপরে যান ( $path )", color = CyanAccent) }
                    }

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(entries) { entry ->
                            val isActive = activePath == entry.path
                            val progressText = (downloadState as? ClientSession.DownloadState.InProgress)
                                ?.takeIf { isActive }
                                ?.let { "${it.received}/${it.total}" }

                            FileRow(
                                entry = entry,
                                isDownloading = isActive,
                                progressText = progressText,
                                thumbnailBytes = thumbnails[entry.path],
                                onOpenFolder = { session.openFolder(entry.path) },
                                onReview = {
                                    activePath = entry.path
                                    session.download(entry)
                                },
                                onRequestThumbnail = { session.requestThumbnail(entry.path) }
                            )
                        }
                    }

                    if (pendingBytes != null && pendingName != null && previewBitmap == null) {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkCard),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("\"$pendingName\"", color = TextWhite, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    saveToDownloads(context, pendingName!!, pendingBytes!!)
                                    savedMessage = "✅ সংরক্ষণ হয়েছে: $pendingName"
                                    pendingBytes = null
                                    pendingName = null
                                }) { Text("ডাউনলোড করুন", color = CyanAccent) }
                                TextButton(onClick = {
                                    pendingBytes = null
                                    pendingName = null
                                }) { Text("বাতিল", color = TextMuted) }
                            }
                        }
                    }

                    savedMessage?.let { Text(it, color = TextWhite) }

                    (downloadState as? ClientSession.DownloadState.Failed)?.let {
                        Text("❌ ব্যর্থ: ${it.message}", color = Color(0xFFFF6B6B))
                    }
                }

                is ClientSession.JoinState.Connecting ->
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = ElectricBlue)
                        Spacer(Modifier.height(12.dp))
                        Text("কানেক্ট হচ্ছে…", color = TextWhite)
                    }

                is ClientSession.JoinState.Failed ->
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("❌ কানেক্ট করা যায়নি।", color = TextWhite)
                        Text("হয় Host ফোনে শেয়ারিং চালু নেই, অথবা পাসওয়ার্ড ভুল।", color = TextMuted)
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = onForgetPassword) { Text("পাসওয়ার্ড পরিবর্তন করুন") }
                    }

                else -> {}
            }

            Spacer(Modifier.height(8.dp))
            Row {
                TextButton(onClick = onForgetPassword) { Text("পাসওয়ার্ড পরিবর্তন", color = TextMuted) }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onBack) { Text("ফিরে যান", color = TextMuted) }
            }
        }

        previewBitmap?.let { bmp ->
            Dialog(onDismissRequest = { previewBitmap = null }) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = pendingName,
                        modifier = Modifier.fillMaxWidth()
                    )
                    IconButton(
                        onClick = { previewBitmap = null },
                        modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                    Button(
                        onClick = {
                            if (pendingBytes != null && pendingName != null) {
                                saveToDownloads(context, pendingName!!, pendingBytes!!)
                                savedMessage = "✅ সংরক্ষণ হয়েছে: $pendingName"
                                pendingBytes = null
                                pendingName = null
                            }
                            previewBitmap = null
                        },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp)
                    ) { Text("ডাউনলোড করে রাখুন") }
                }
            }
        }
    }
}

@Composable
private fun FileRow(
    entry: FileEntry,
    isDownloading: Boolean,
    progressText: String?,
    thumbnailBytes: ByteArray?,
    onOpenFolder: () -> Unit,
    onReview: () -> Unit,
    onRequestThumbnail: () -> Unit
) {
    var requestedThumbnail by remember(entry.path) { mutableStateOf(false) }
    LaunchedEffect(entry.path, thumbnailBytes) {
        if (!entry.isDirectory && isImageFile(entry.name) && thumbnailBytes == null && !requestedThumbnail) {
            requestedThumbnail = true
            onRequestThumbnail()
        }
    }

    val thumbBitmap = remember(thumbnailBytes) {
        thumbnailBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCard),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { if (entry.isDirectory) onOpenFolder() else onReview() }
                    .padding(if (entry.isDirectory) 18.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val iconBg = when {
                    entry.isDirectory -> FileBridgeButtonGradient
                    isVideoFile(entry.name) -> androidx.compose.ui.graphics.Brush.linearGradient(listOf(ElectricBlue, VividPurple))
                    else -> androidx.compose.ui.graphics.Brush.linearGradient(listOf(VividPurple, CyanAccent))
                }
                Box(
                    modifier = Modifier
                        .size(if (entry.isDirectory) 44.dp else 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (thumbBitmap != null) {
                        Image(
                            bitmap = thumbBitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = when {
                                entry.isDirectory -> Icons.Filled.Folder
                                isImageFile(entry.name) -> Icons.Filled.Image
                                isVideoFile(entry.name) -> Icons.Filled.Videocam
                                else -> Icons.Filled.InsertDriveFile
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(if (entry.isDirectory) 24.dp else 20.dp)
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        entry.name,
                        color = TextWhite,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (entry.isDirectory) 17.sp else 15.sp
                    )
                    if (!entry.isDirectory) {
                        Text("${entry.sizeBytes / 1024} KB", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (entry.isDirectory) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(26.dp))
                }
            }
            if (!entry.isDirectory) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Button(
                        onClick = onReview,
                        enabled = !isDownloading,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(0.55f).height(40.dp)
                    ) {
                        if (isDownloading) {
                            Text(if (progressText != null) "আনা হচ্ছে… $progressText" else "আনা হচ্ছে…", fontSize = 13.sp)
                        } else {
                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("দেখুন", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun saveToDownloads(context: android.content.Context, fileName: String, bytes: ByteArray): Uri? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { it.write(bytes) }
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return uri
    } else {
        @Suppress("DEPRECATION")
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        dir.mkdirs()
        val file = File(dir, fileName)
        file.writeBytes(bytes)
        return Uri.fromFile(file)
    }
}
