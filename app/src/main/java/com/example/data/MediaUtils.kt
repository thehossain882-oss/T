package com.example.data

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

object MediaUtils {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun downloadPdfToCache(context: Context, pdfUrl: String, idHint: String): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                require(isValidHttpsUrl(pdfUrl, 1000)) { "Only secure HTTPS PDF links are supported." }
                val cacheDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
                val safeName = idHint.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "document" }
                val targetFile = File(cacheDir, "$safeName.pdf")
                val maxBytes = 50L * 1024L * 1024L
                val request = Request.Builder().url(pdfUrl).build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.request.url.isHttps) {
                        return@withContext Result.failure(
                            IllegalStateException("Insecure redirect blocked. Only HTTPS PDF files are allowed.")
                        )
                    }
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Server returned HTTP ${response.code} for PDF file.")
                        )
                    }
                    val body = response.body ?: return@withContext Result.failure(
                        IllegalStateException("Empty PDF response received.")
                    )
                    if (body.contentLength() > maxBytes) {
                        return@withContext Result.failure(
                            IllegalStateException("PDF file exceeds the 50 MB safety limit.")
                        )
                    }
                    var totalBytes = 0L
                    body.byteStream().use { input ->
                        targetFile.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                totalBytes += read
                                if (totalBytes > maxBytes) {
                                    throw IllegalStateException("PDF file exceeds the 50 MB safety limit.")
                                }
                                output.write(buffer, 0, read)
                            }
                        }
                    }
                }
                if (targetFile.length() == 0L) {
                    targetFile.delete()
                    return@withContext Result.failure(IllegalStateException("Downloaded PDF file is empty."))
                }
                Result.success(targetFile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun savePdfToDownloads(context: Context, sourceFile: File, title: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val safeTitle = title.replace(Regex("[^a-zA-Z0-9\\-_\\s]"), "_").trim().ifBlank { "nova_pdf" }
                val fileName = "$safeTitle.pdf"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/NOVA-1.0")
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext Result.failure(IllegalStateException("Could not create Downloads entry."))
                    resolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { input -> input.copyTo(out) }
                    } ?: return@withContext Result.failure(IllegalStateException("Unable to open output stream."))
                    Result.success("Saved to Downloads/NOVA-1.0/$fileName")
                } else {
                    val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "NOVA-1.0")
                        .apply { mkdirs() }
                    val dest = File(dir, fileName)
                    sourceFile.copyTo(dest, overwrite = true)
                    Result.success("Saved to ${dest.name}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun sharePdf(context: Context, file: File, title: String): Boolean {
        return try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareLink(context: Context, url: String, title: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, "$title\n$url")
            }
            context.startActivity(Intent.createChooser(intent, title))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openExternalUrl(context: Context, url: String): Boolean {
        if (!isValidHttpsUrl(url, 1000)) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }
}

fun extractYouTubeVideoId(url: String): String? {
    val patterns = listOf(
        Regex("youtube\\.com/watch\\?.*v=([a-zA-Z0-9_-]{11})"),
        Regex("youtu\\.be/([a-zA-Z0-9_-]{11})"),
        Regex("youtube\\.com/embed/([a-zA-Z0-9_-]{11})"),
        Regex("youtube\\.com/shorts/([a-zA-Z0-9_-]{11})")
    )
    return patterns.firstNotNullOfOrNull { it.find(url)?.groupValues?.getOrNull(1) }
}
