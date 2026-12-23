package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val RELEASE_API =
    "https://api.github.com/repos/FLOWMAX57/-include754211/releases/tags/apk-latest"

private data class Update(val build: Int, val url: String)

private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
    connectTimeout = 15_000
    readTimeout = 30_000
}

private suspend fun findUpdate(): Update? = withContext(Dispatchers.IO) {
    runCatching {
        val json = JSONObject(open(RELEASE_API).inputStream.bufferedReader().use { it.readText() })
        val build = Regex("build:(\\d+)").find(json.optString("body"))!!.groupValues[1].toInt()
        val url = json.getJSONArray("assets").getJSONObject(0).getString("browser_download_url")
        Update(build, url).takeIf { build > BuildConfig.VERSION_CODE }
    }.getOrNull()
}

private suspend fun download(context: Context, url: String, onProgress: (Int) -> Unit): File =
    withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "update.apk")
        val connection = open(url)
        check(connection.responseCode == 200)
        val total = connection.contentLength
        connection.inputStream.use { input ->
            file.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var done = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    done += read
                    if (total > 0) onProgress((done * 100 / total).toInt())
                }
                check(total <= 0 || done == total.toLong())
            }
        }
        file
    }

private fun install(context: Context, file: File) {
    if (android.os.Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
        )
        return
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    context.startActivity(
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

@Composable
fun UpdateDialog() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<Update?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    var status by remember { mutableStateOf("في نسخة جديدة من التطبيق.") }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { update = findUpdate() }
    val found = update ?: return

    AlertDialog(
        onDismissRequest = { if (!busy) update = null },
        title = { Text("تحديث جديد") },
        text = { Text(status) },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                scope.launch {
                    busy = true
                    runCatching {
                        val apk = file ?: download(context, found.url) { status = "جاري التنزيل… $it%" }
                        file = apk
                        status = "اضغط «تحديث» للتثبيت. لو طلب منك إذن، فعّله وارجع اضغط تاني."
                        install(context, apk)
                    }.onFailure { status = "فشل التحديث. تأكد من الإنترنت وحاول تاني." }
                    busy = false
                }
            }) { Text("تحديث") }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = { update = null }) { Text("لاحقاً") }
        }
    )
}
