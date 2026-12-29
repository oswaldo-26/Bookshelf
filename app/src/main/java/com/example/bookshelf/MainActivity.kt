@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)
package com.example.bookshelf

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.graphics.Paint as AndroidPaint
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.net.Uri as AndroidUri
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.content.FileProvider
import com.example.bookshelf.ui.components.BookCoverImage
import com.example.bookshelf.ui.components.BookProgressBar
import com.example.bookshelf.ui.components.FloatingNavDock
import com.example.bookshelf.ui.components.SectionHeader
import com.example.bookshelf.ui.components.SettingsDivider
import com.example.bookshelf.ui.components.SettingsGroup
import com.example.bookshelf.ui.components.SettingsItem
import com.example.bookshelf.ui.components.SettingsSwitchItem
import com.example.bookshelf.ui.theme.BookshelfPalettes
import com.example.bookshelf.ui.theme.BookshelfTheme
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageDestination
import com.tom_roush.pdfbox.text.PDFTextStripper
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import android.util.Xml
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.xmlpull.v1.XmlPullParser
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.roundToInt

data class Book(
    val id: String,
    val name: String,
    val pages: Int,
    val page: Int = 0,
    val marks: Set<Int> = emptySet(),
    val seen: Long = System.currentTimeMillis(),
    val added: Long = System.currentTimeMillis(),
    val seenPage: Int = page
)

data class ReadingSession(val started: Long, val ended: Long, val startPage: Int, val endPage: Int)
private data class BookTimelineEvent(val time: Long, val label: String, val showTime: Boolean = true)

data class WritingChapter(val id: String, val projectId: String, val title: String, val body: String)
data class WritingProject(val id: String, val title: String, val chapterIds: List<String>, val updated: Long, val wordGoal: Int = 0)
data class WritingRevision(val id: String, val title: String, val created: Long, val wordCount: Int, val preview: String = "")
data class WritingRevisionContent(val title: String, val body: String)

private data class AvailableAppUpdate(val version: String, val releaseUrl: String, val apkUrl: String)
private sealed interface AppUpdateStatus {
    data object Checking : AppUpdateStatus
    data class Current(val version: String) : AppUpdateStatus
    data class Available(val current: String, val update: AvailableAppUpdate) : AppUpdateStatus
    data class Downloading(val update: AvailableAppUpdate, val progress: Int) : AppUpdateStatus
    data class ReadyToInstall(val update: AvailableAppUpdate, val apk: File) : AppUpdateStatus
    data object Failed : AppUpdateStatus
}

private suspend fun checkForAppUpdate(context: Context): AppUpdateStatus = withContext(Dispatchers.IO) {
    val currentVersion = runCatching {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
    }.getOrDefault("1.0")
    val connection = (URL("https://api.github.com/repos/oswaldo-26/Bookshelf/releases/latest").openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 7000
        readTimeout = 7000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "Bookshelf-Android")
    }
    try {
        if (connection.responseCode !in 200..299) return@withContext AppUpdateStatus.Failed
        val release = JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
        val version = release.optString("tag_name").trimStart('v', 'V')
        val url = release.optString("html_url")
        val assets = release.optJSONArray("assets") ?: JSONArray()
        val apkUrl = (0 until assets.length()).asSequence()
            .mapNotNull { assets.optJSONObject(it) }
            .firstOrNull { it.optString("name").equals("Bookshelf.apk", ignoreCase = true) }
            ?.optString("browser_download_url")
            .orEmpty()
        if (version.isBlank() || url.isBlank() || apkUrl.isBlank()) return@withContext AppUpdateStatus.Failed
        val currentParts = currentVersion.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val updateParts = version.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val count = maxOf(currentParts.size, updateParts.size)
        var comparison = 0
        for (i in 0 until count) {
            val currentPart = currentParts.getOrElse(i) { 0 }
            val updatePart = updateParts.getOrElse(i) { 0 }
            if (updatePart != currentPart) { comparison = updatePart.compareTo(currentPart); break }
        }
        if (comparison > 0) AppUpdateStatus.Available(currentVersion, AvailableAppUpdate(version, url, apkUrl))
        else AppUpdateStatus.Current(currentVersion)
    } catch (_: Exception) {
        AppUpdateStatus.Failed
    } finally {
        connection.disconnect()
    }
}

private suspend fun downloadUpdateApk(
    context: Context,
    update: AvailableAppUpdate,
    onProgress: (Int) -> Unit
): File = withContext(Dispatchers.IO) {
    val connection = (URL(update.apkUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15000
        readTimeout = 30000
        setRequestProperty("User-Agent", "Bookshelf-Android")
    }
    try {
        if (connection.responseCode !in 200..299) error("Download failed (${connection.responseCode})")
        val total = connection.contentLengthLong
        val directory = File(context.cacheDir, "updates").apply { mkdirs() }
        val apk = File(directory, "Bookshelf-${update.version}.apk")
        connection.inputStream.use { input ->
            FileOutputStream(apk).use { output ->
                val buffer = ByteArray(64 * 1024)
                var copied = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    copied += count
                    if (total > 0) onProgress(((copied * 100) / total).toInt().coerceIn(0, 100))
                }
                output.fd.sync()
            }
        }
        apk
    } finally {
        connection.disconnect()
    }
}

private fun requestInstallUpdate(context: Context, apk: File): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return false
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
    context.startActivity(
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    )
    return true
}

private data class StyledTextRun(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false
)

private data class RichMarkerSpan(
    val openStart: Int,
    val openEnd: Int,
    val closeStart: Int,
    val closeEnd: Int,
    val marker: String
)

private fun findRichMarkerSpans(text: String): List<RichMarkerSpan> {
    val spans = mutableListOf<RichMarkerSpan>()
    var i = 0
    val n = text.length
    while (i < n) {
        val ch = text[i]
        val marker = when {
            ch == '*' && i + 2 < n && text[i + 1] == '*' && text[i + 2] == '*' -> "***"
            ch == '*' && i + 1 < n && text[i + 1] == '*' -> "**"
            ch == '_' && i + 1 < n && text[i + 1] == '_' -> "__"
            ch == '~' && i + 1 < n && text[i + 1] == '~' -> "~~"
            ch == '*' -> "*"
            else -> null
        }
        if (marker != null) {
            val contentStart = i + marker.length
            if (contentStart < n && !text[contentStart].isWhitespace() && text[contentStart] != '\n') {
                var j = contentStart
                var closeIdx = -1
                while (j <= n - marker.length) {
                    if (text[j] == '\n') break
                    if (text.regionMatches(j, marker, 0, marker.length)) {
                        val validSingleStar = marker != "*" ||
                            ((j == 0 || text[j - 1] != '*') && (j + 1 >= n || text[j + 1] != '*'))
                        if (validSingleStar && j > contentStart && !text[j - 1].isWhitespace()) {
                            closeIdx = j
                            break
                        }
                    }
                    j++
                }
                if (closeIdx > contentStart) {
                    spans += RichMarkerSpan(i, contentStart, closeIdx, closeIdx + marker.length, marker)
                    i = closeIdx + marker.length
                    continue
                }
            }
        }
        i++
    }
    return spans
}

private fun textDecorationFor(underline: Boolean, strike: Boolean): TextDecoration? = when {
    underline && strike -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
    underline -> TextDecoration.Underline
    strike -> TextDecoration.LineThrough
    else -> null
}

private fun richTextSpanStyle(bold: Boolean, italic: Boolean, underline: Boolean, strike: Boolean): SpanStyle = SpanStyle(
    fontWeight = if (bold) FontWeight.Bold else null,
    fontStyle = if (italic) FontStyle.Italic else null,
    textDecoration = textDecorationFor(underline, strike)
)

private data class RichBlockLine(
    val type: String, // "h1", "h2", "h3", "quote", "body"
    val prefixLength: Int,
    val content: String
)

private fun parseRichBlockLine(line: String): RichBlockLine = when {
    line.startsWith("### ") -> RichBlockLine("h3", 4, line.substring(4))
    line.startsWith("## ") -> RichBlockLine("h2", 3, line.substring(3))
    line.startsWith("# ") -> RichBlockLine("h1", 2, line.substring(2))
    line.startsWith("> ") -> RichBlockLine("quote", 2, line.substring(2))
    else -> RichBlockLine("body", 0, line)
}

private fun findAllSearchMatches(
    text: String,
    query: String,
    matchCase: Boolean,
    wholeWord: Boolean
): List<IntRange> {
    if (query.isEmpty() || text.isEmpty()) return emptyList()
    val escaped = Regex.escape(query)
    val pattern = if (wholeWord) "(?<!\\w)$escaped(?!\\w)" else escaped
    val options = if (matchCase) emptySet() else setOf(RegexOption.IGNORE_CASE)
    return Regex(pattern, options).findAll(text).map { it.range }.toList()
}

private fun buildRichEditorAnnotatedString(text: String, markerColor: Color, quoteColor: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    val markerStyle = SpanStyle(color = markerColor, fontWeight = FontWeight.Normal, fontStyle = FontStyle.Normal, textDecoration = TextDecoration.None)
    var lineStart = 0
    while (lineStart <= text.length) {
        val nextNewline = text.indexOf('\n', lineStart)
        val lineEnd = if (nextNewline >= 0) nextNewline else text.length
        val line = text.substring(lineStart, lineEnd)
        val block = parseRichBlockLine(line)
        if (block.prefixLength > 0) {
            addStyle(markerStyle, lineStart, lineStart + block.prefixLength)
        }
        val contentStart = lineStart + block.prefixLength
        when (block.type) {
            "h1" -> addStyle(SpanStyle(fontSize = 1.45.em, fontWeight = FontWeight.Bold), contentStart, lineEnd)
            "h2" -> addStyle(SpanStyle(fontSize = 1.28.em, fontWeight = FontWeight.Bold), contentStart, lineEnd)
            "h3" -> addStyle(SpanStyle(fontSize = 1.14.em, fontWeight = FontWeight.Bold), contentStart, lineEnd)
            "quote" -> addStyle(SpanStyle(color = quoteColor, fontStyle = FontStyle.Italic), contentStart, lineEnd)
        }
        if (nextNewline < 0) break
        lineStart = nextNewline + 1
    }
    fun applySpans(rangeStart: Int, rangeEnd: Int) {
        val slice = text.substring(rangeStart, rangeEnd)
        findRichMarkerSpans(slice).forEach { span ->
            val os = rangeStart + span.openStart
            val oe = rangeStart + span.openEnd
            val cs = rangeStart + span.closeStart
            val ce = rangeStart + span.closeEnd
            addStyle(markerStyle, os, oe)
            addStyle(markerStyle, cs, ce)
            when (span.marker) {
                "**" -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), oe, cs)
                "*" -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), oe, cs)
                "__" -> addStyle(SpanStyle(textDecoration = TextDecoration.Underline), oe, cs)
                "~~" -> addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), oe, cs)
            }
            applySpans(oe, cs)
        }
    }
    applySpans(0, text.length)
}

private fun buildRichHiddenTransformedText(text: String, quoteColor: Color): TransformedText {
    if (text.isEmpty()) return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
    val n = text.length
    val hidden = BooleanArray(n)
    val styleMask = IntArray(n)
    val bitBold = 1
    val bitItalic = 2
    val bitUnderline = 4
    val bitStrike = 8
    val bitH1 = 16
    val bitH2 = 32
    val bitH3 = 64
    val bitQuote = 128

    fun applyBit(start: Int, end: Int, bit: Int) {
        for (k in start.coerceAtLeast(0) until end.coerceAtMost(n)) {
            styleMask[k] = styleMask[k] or bit
        }
    }

    var lineStart = 0
    while (lineStart <= n) {
        val nextNewline = text.indexOf('\n', lineStart)
        val lineEnd = if (nextNewline >= 0) nextNewline else n
        val line = text.substring(lineStart, lineEnd)
        val block = parseRichBlockLine(line)
        if (block.prefixLength > 0) {
            for (k in lineStart until (lineStart + block.prefixLength).coerceAtMost(n)) {
                hidden[k] = true
            }
        }
        val contentStart = lineStart + block.prefixLength
        when (block.type) {
            "h1" -> applyBit(contentStart, lineEnd, bitH1 or bitBold)
            "h2" -> applyBit(contentStart, lineEnd, bitH2 or bitBold)
            "h3" -> applyBit(contentStart, lineEnd, bitH3 or bitBold)
            "quote" -> applyBit(contentStart, lineEnd, bitQuote or bitItalic)
        }
        if (nextNewline < 0) break
        lineStart = nextNewline + 1
    }

    fun collectInline(rangeStart: Int, rangeEnd: Int) {
        if (rangeStart >= rangeEnd) return
        val slice = text.substring(rangeStart, rangeEnd)
        findRichMarkerSpans(slice).forEach { span ->
            val os = rangeStart + span.openStart
            val oe = rangeStart + span.openEnd
            val cs = rangeStart + span.closeStart
            val ce = rangeStart + span.closeEnd
            for (k in os until oe) hidden[k] = true
            for (k in cs until ce) hidden[k] = true
            val bit = when (span.marker) {
                "***" -> bitBold or bitItalic
                "**" -> bitBold
                "*" -> bitItalic
                "__" -> bitUnderline
                "~~" -> bitStrike
                else -> 0
            }
            if (bit != 0) applyBit(oe, cs, bit)
            collectInline(oe, cs)
        }
    }
    collectInline(0, n)

    val origToTrans = IntArray(n + 1)
    val visibleText = StringBuilder(n)
    val visibleMask = IntArray(n)
    val transToOrigList = IntArray(n + 1)
    var t = 0
    for (o in 0 until n) {
        origToTrans[o] = t
        if (!hidden[o]) {
            visibleText.append(text[o])
            visibleMask[t] = styleMask[o]
            transToOrigList[t] = o
            t++
        }
    }
    origToTrans[n] = t
    transToOrigList[t] = n

    val transLength = t
    val annotated = buildAnnotatedString {
        append(visibleText.toString())
        var runStart = 0
        while (runStart < transLength) {
            val mask = visibleMask[runStart]
            var runEnd = runStart + 1
            while (runEnd < transLength && visibleMask[runEnd] == mask) runEnd++
            if (mask != 0) {
                val underline = (mask and bitUnderline) != 0
                val strike = (mask and bitStrike) != 0
                val fontSize = when {
                    (mask and bitH1) != 0 -> 1.45.em
                    (mask and bitH2) != 0 -> 1.28.em
                    (mask and bitH3) != 0 -> 1.14.em
                    else -> androidx.compose.ui.unit.TextUnit.Unspecified
                }
                addStyle(
                    SpanStyle(
                        fontWeight = if ((mask and bitBold) != 0) FontWeight.Bold else null,
                        fontStyle = if ((mask and bitItalic) != 0) FontStyle.Italic else null,
                        textDecoration = textDecorationFor(underline, strike),
                        fontSize = fontSize,
                        color = if ((mask and bitQuote) != 0) quoteColor else Color.Unspecified
                    ),
                    runStart,
                    runEnd
                )
            }
            runStart = runEnd
        }
    }

    val mapping = object : OffsetMapping {
        override fun originalToTransformed(offset: Int): Int =
            origToTrans[offset.coerceIn(0, n)]

        override fun transformedToOriginal(offset: Int): Int =
            transToOrigList[offset.coerceIn(0, transLength)]
    }
    return TransformedText(annotated, mapping)
}

private const val RT_BOLD = 1
private const val RT_ITALIC = 2
private const val RT_UNDERLINE = 4
private const val RT_STRIKE = 8
private const val RT_H1 = 16
private const val RT_H2 = 32
private const val RT_H3 = 64
private const val RT_QUOTE = 128
private const val RT_INLINE_MASK = RT_BOLD or RT_ITALIC or RT_UNDERLINE or RT_STRIKE
private const val RT_BLOCK_MASK = RT_H1 or RT_H2 or RT_H3 or RT_QUOTE

private data class NativeRichDoc(
    val plainText: String,
    val charMasks: IntArray
)

private fun parseMarkdownToNativeDoc(markdown: String): NativeRichDoc {
    if (markdown.isEmpty()) return NativeRichDoc("", IntArray(0))
    val n = markdown.length
    val hidden = BooleanArray(n)
    val styleMask = IntArray(n)

    fun applyBit(start: Int, end: Int, bit: Int) {
        for (k in start.coerceAtLeast(0) until end.coerceAtMost(n)) {
            styleMask[k] = styleMask[k] or bit
        }
    }

    var lineStart = 0
    while (lineStart <= n) {
        val nextNewline = markdown.indexOf('\n', lineStart)
        val lineEnd = if (nextNewline >= 0) nextNewline else n
        val block = parseRichBlockLine(markdown.substring(lineStart, lineEnd))
        if (block.prefixLength > 0) {
            for (k in lineStart until (lineStart + block.prefixLength).coerceAtMost(n)) hidden[k] = true
        }
        val contentStart = lineStart + block.prefixLength
        when (block.type) {
            "h1" -> applyBit(contentStart, lineEnd, RT_H1)
            "h2" -> applyBit(contentStart, lineEnd, RT_H2)
            "h3" -> applyBit(contentStart, lineEnd, RT_H3)
            "quote" -> applyBit(contentStart, lineEnd, RT_QUOTE)
        }
        if (nextNewline < 0) break
        lineStart = nextNewline + 1
    }

    fun collectInline(rangeStart: Int, rangeEnd: Int) {
        if (rangeStart >= rangeEnd) return
        findRichMarkerSpans(markdown.substring(rangeStart, rangeEnd)).forEach { span ->
            val os = rangeStart + span.openStart
            val oe = rangeStart + span.openEnd
            val cs = rangeStart + span.closeStart
            val ce = rangeStart + span.closeEnd
            for (k in os until oe) hidden[k] = true
            for (k in cs until ce) hidden[k] = true
            val bit = when (span.marker) {
                "***" -> RT_BOLD or RT_ITALIC
                "**" -> RT_BOLD
                "*" -> RT_ITALIC
                "__" -> RT_UNDERLINE
                "~~" -> RT_STRIKE
                else -> 0
            }
            if (bit != 0) applyBit(oe, cs, bit)
            collectInline(oe, cs)
        }
    }
    collectInline(0, n)

    val outText = StringBuilder(n)
    val outMasks = IntArray(n)
    var outLen = 0
    for (i in 0 until n) {
        if (!hidden[i]) {
            outText.append(markdown[i])
            outMasks[outLen++] = styleMask[i]
        }
    }
    return NativeRichDoc(outText.toString(), outMasks.copyOf(outLen))
}

private fun serializeNativeDocToMarkdown(plainText: String, charMasks: IntArray): String {
    if (plainText.isEmpty()) return ""
    var hasAnyStyle = false
    for (m in charMasks) {
        if (m != 0) { hasAnyStyle = true; break }
    }
    if (!hasAnyStyle) return plainText

    val result = StringBuilder(plainText.length + 32)
    var lineStart = 0
    val n = plainText.length
    while (lineStart <= n) {
        val nextNewline = plainText.indexOf('\n', lineStart)
        val lineEnd = if (nextNewline >= 0) nextNewline else n
        var blockMask = 0
        for (i in lineStart until lineEnd) {
            val bm = charMasks.getOrElse(i) { 0 } and RT_BLOCK_MASK
            if (bm != 0) { blockMask = bm; break }
        }
        when {
            (blockMask and RT_H1) != 0 -> result.append("# ")
            (blockMask and RT_H2) != 0 -> result.append("## ")
            (blockMask and RT_H3) != 0 -> result.append("### ")
            (blockMask and RT_QUOTE) != 0 -> result.append("> ")
        }
        var runStart = lineStart
        while (runStart < lineEnd) {
            val inlineMask = charMasks.getOrElse(runStart) { 0 } and RT_INLINE_MASK
            var runEnd = runStart + 1
            while (runEnd < lineEnd && (charMasks.getOrElse(runEnd) { 0 } and RT_INLINE_MASK) == inlineMask) {
                runEnd++
            }
            val slice = plainText.substring(runStart, runEnd)
            if (inlineMask == 0 || slice.isBlank()) {
                result.append(slice)
            } else {
                val lead = slice.takeWhile { it.isWhitespace() }
                val trail = slice.takeLastWhile { it.isWhitespace() }
                val core = slice.trim()
                val bold = (inlineMask and RT_BOLD) != 0
                val italic = (inlineMask and RT_ITALIC) != 0
                val underline = (inlineMask and RT_UNDERLINE) != 0
                val strike = (inlineMask and RT_STRIKE) != 0
                val open = buildString {
                    if (strike) append("~~")
                    if (underline) append("__")
                    if (bold && italic) append("***")
                    else if (bold) append("**")
                    else if (italic) append("*")
                }
                val close = buildString {
                    if (bold && italic) append("***")
                    else if (bold) append("**")
                    else if (italic) append("*")
                    if (underline) append("__")
                    if (strike) append("~~")
                }
                result.append(lead).append(open).append(core).append(close).append(trail)
            }
            runStart = runEnd
        }
        if (nextNewline < 0) break
        result.append('\n')
        lineStart = nextNewline + 1
    }
    return result.toString()
}

private fun adjustCharMasksForEdit(
    oldText: String,
    oldMasks: IntArray,
    newText: String,
    typingMask: Int
): IntArray {
    val oldLen = oldText.length
    val newLen = newText.length
    if (newLen == 0) return IntArray(0)
    if (oldText == newText) return oldMasks

    val minLen = minOf(oldLen, newLen)
    var prefix = 0
    while (prefix < minLen && oldText[prefix] == newText[prefix]) prefix++
    var suffix = 0
    while (suffix < minLen - prefix && oldText[oldLen - 1 - suffix] == newText[newLen - 1 - suffix]) suffix++

    val newMasks = IntArray(newLen)
    if (prefix > 0) {
        System.arraycopy(oldMasks, 0, newMasks, 0, prefix.coerceAtMost(oldMasks.size))
    }
    val insertEnd = newLen - suffix
    val inheritedBlock = when {
        prefix > 0 && oldText[prefix - 1] != '\n' -> oldMasks.getOrElse(prefix - 1) { 0 } and RT_BLOCK_MASK
        else -> 0
    }
    val fillMask = (typingMask and RT_INLINE_MASK) or inheritedBlock
    for (i in prefix until insertEnd) {
        newMasks[i] = if (newText[i] == '\n') 0 else fillMask
    }
    if (suffix > 0) {
        val oldSuffixStart = oldLen - suffix
        val newSuffixStart = newLen - suffix
        for (k in 0 until suffix) {
            newMasks[newSuffixStart + k] = oldMasks.getOrElse(oldSuffixStart + k) { 0 }
        }
    }
    return newMasks
}

private class NativeSpanVisualTransformation(
    private val masksProvider: () -> IntArray,
    private val quoteColor: Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val n = raw.length
        if (n == 0) return TransformedText(text, OffsetMapping.Identity)
        val masks = masksProvider()
        val annotated = buildAnnotatedString {
            append(raw)
            var runStart = 0
            while (runStart < n) {
                val mask = masks.getOrElse(runStart) { 0 }
                var runEnd = runStart + 1
                while (runEnd < n && masks.getOrElse(runEnd) { 0 } == mask) runEnd++
                if (mask != 0) {
                    val underline = (mask and RT_UNDERLINE) != 0
                    val strike = (mask and RT_STRIKE) != 0
                    val isHeading = (mask and (RT_H1 or RT_H2 or RT_H3)) != 0
                    val fontSize = when {
                        (mask and RT_H1) != 0 -> 1.45.em
                        (mask and RT_H2) != 0 -> 1.28.em
                        (mask and RT_H3) != 0 -> 1.14.em
                        else -> androidx.compose.ui.unit.TextUnit.Unspecified
                    }
                    addStyle(
                        SpanStyle(
                            fontWeight = if ((mask and RT_BOLD) != 0 || isHeading) FontWeight.Bold else null,
                            fontStyle = if ((mask and RT_ITALIC) != 0 || (mask and RT_QUOTE) != 0) FontStyle.Italic else null,
                            textDecoration = textDecorationFor(underline, strike),
                            fontSize = fontSize,
                            color = if ((mask and RT_QUOTE) != 0) quoteColor else Color.Unspecified
                        ),
                        runStart,
                        runEnd
                    )
                }
                runStart = runEnd
            }
        }
        return TransformedText(annotated, OffsetMapping.Identity)
    }
}

private class RichTextVisualTransformation(
    private val quoteColor: Color
) : VisualTransformation {
    private var lastText: String? = null
    private var lastResult: TransformedText? = null

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw == lastText) {
            lastResult?.let { return it }
        }
        val result = if (raw.isEmpty() || (
                !raw.contains('*') && !raw.contains('_') && !raw.contains('~') &&
                    !raw.contains('#') && !raw.contains('>')
                )
        ) {
            TransformedText(text, OffsetMapping.Identity)
        } else {
            buildRichHiddenTransformedText(raw, quoteColor)
        }
        lastText = raw
        lastResult = result
        return result
    }
}

private fun parseRichTextRuns(text: String): List<StyledTextRun> {
    if (text.isEmpty()) return emptyList()
    val spans = findRichMarkerSpans(text)
    if (spans.isEmpty()) return listOf(StyledTextRun(text))
    val runs = mutableListOf<StyledTextRun>()
    var cursor = 0
    for (span in spans) {
        if (span.openStart > cursor) {
            runs += StyledTextRun(text.substring(cursor, span.openStart))
        }
        val inner = text.substring(span.openEnd, span.closeStart)
        val bold = span.marker == "**" || span.marker == "***"
        val italic = span.marker == "*" || span.marker == "***"
        val underline = span.marker == "__"
        val strike = span.marker == "~~"
        val nested = findRichMarkerSpans(inner)
        if (nested.isEmpty()) {
            runs += StyledTextRun(inner, bold, italic, underline, strike)
        } else {
            parseRichTextRuns(inner).forEach { child ->
                runs += StyledTextRun(
                    child.text,
                    bold || child.bold,
                    italic || child.italic,
                    underline || child.underline,
                    strike || child.strike
                )
            }
        }
        cursor = span.closeEnd
    }
    if (cursor < text.length) {
        runs += StyledTextRun(text.substring(cursor))
    }
    return runs
}

private fun buildRichReadingAnnotatedString(text: String): AnnotatedString = buildAnnotatedString {
    parseRichTextRuns(text).forEach { run ->
        val start = length
        append(run.text)
        if (run.bold || run.italic || run.underline || run.strike) {
            addStyle(richTextSpanStyle(run.bold, run.italic, run.underline, run.strike), start, length)
        }
    }
}

private data class ImportedWritingDoc(
    val title: String,
    val chapters: List<Pair<String, String>>
)

private fun parseDocxToWritingChapters(bytes: ByteArray, fallbackTitle: String): List<Pair<String, String>> {
    var documentXml: ByteArray? = null
    ZipInputStream(bytes.inputStream()).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            if (entry.name.equals("word/document.xml", ignoreCase = true)) {
                documentXml = zip.readBytes()
                zip.closeEntry()
                break
            }
            zip.closeEntry()
        }
    }
    val xmlBytes = documentXml ?: error("No document.xml found in DOCX file")
    val parser = Xml.newPullParser()
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
    parser.setInput(xmlBytes.inputStream(), "UTF-8")

    data class ParsedParagraph(
        val text: String,
        val pageBreakBefore: Boolean,
        val headingLevel: Int,
        val isQuote: Boolean
    )

    val paragraphs = mutableListOf<ParsedParagraph>()
    var inParagraph = false
    var inPPr = false
    var inRun = false
    var inRPr = false
    var inText = false
    var pageBreakBefore = false
    var headingLevel = 0
    var isQuote = false
    var runBold = false
    var runItalic = false
    var runUnderline = false
    var runStrike = false
    var runSize = 0
    val paraBuilder = StringBuilder()
    val runTextBuilder = StringBuilder()

    fun localName(name: String?): String = name.orEmpty().substringAfter(':')

    fun flushRun() {
        val raw = runTextBuilder.toString()
        runTextBuilder.setLength(0)
        if (raw.isEmpty()) return
        val leading = raw.takeWhile { it.isWhitespace() }
        val trailing = raw.takeLastWhile { it.isWhitespace() }
        val core = raw.trim()
        if (core.isEmpty()) {
            paraBuilder.append(raw)
            return
        }
        var styled = core
        if (headingLevel == 0 && !isQuote) {
            if (runStrike) styled = "~~$styled~~"
            if (runUnderline) styled = "__${styled}__"
            if (runItalic) styled = "*$styled*"
            if (runBold) styled = "**$styled**"
        }
        paraBuilder.append(leading).append(styled).append(trailing)
    }

    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT) {
        when (event) {
            XmlPullParser.START_TAG -> when (localName(parser.name)) {
                "p" -> {
                    inParagraph = true
                    pageBreakBefore = false
                    headingLevel = 0
                    isQuote = false
                    paraBuilder.setLength(0)
                }
                "pPr" -> if (inParagraph) inPPr = true
                "pageBreakBefore" -> if (inPPr) pageBreakBefore = true
                "pStyle" -> if (inPPr) {
                    val styleVal = (0 until parser.attributeCount)
                        .firstOrNull { localName(parser.getAttributeName(it)) == "val" }
                        ?.let { parser.getAttributeValue(it) }
                        .orEmpty()
                    headingLevel = when {
                        styleVal.equals("Heading1", ignoreCase = true) || styleVal.equals("Title", ignoreCase = true) -> 1
                        styleVal.equals("Heading2", ignoreCase = true) -> 2
                        styleVal.equals("Heading3", ignoreCase = true) -> 3
                        else -> headingLevel
                    }
                    if (styleVal.contains("Quote", ignoreCase = true)) isQuote = true
                }
                "ind" -> if (inPPr) {
                    val left = (0 until parser.attributeCount)
                        .firstOrNull { localName(parser.getAttributeName(it)) == "left" }
                        ?.let { parser.getAttributeValue(it).toIntOrNull() } ?: 0
                    if (left >= 400) isQuote = true
                }
                "r" -> if (inParagraph) {
                    inRun = true
                    runBold = false
                    runItalic = false
                    runUnderline = false
                    runStrike = false
                    runSize = 0
                    runTextBuilder.setLength(0)
                }
                "rPr" -> if (inRun) inRPr = true
                "b" -> if (inRPr) runBold = true
                "i" -> if (inRPr) runItalic = true
                "u" -> if (inRPr) runUnderline = true
                "strike" -> if (inRPr) runStrike = true
                "sz" -> if (inRPr) {
                    runSize = (0 until parser.attributeCount)
                        .firstOrNull { localName(parser.getAttributeName(it)) == "val" }
                        ?.let { parser.getAttributeValue(it).toIntOrNull() } ?: 0
                }
                "t" -> if (inRun) inText = true
                "tab" -> if (inRun) runTextBuilder.append('\t')
                "br" -> if (inRun) runTextBuilder.append('\n')
            }
            XmlPullParser.TEXT -> if (inText) runTextBuilder.append(parser.text)
            XmlPullParser.END_TAG -> when (localName(parser.name)) {
                "t" -> inText = false
                "rPr" -> inRPr = false
                "r" -> {
                    flushRun()
                    inRun = false
                }
                "pPr" -> inPPr = false
                "p" -> {
                    val line = paraBuilder.toString()
                    val inferredHeading = if (headingLevel > 0) headingLevel else when {
                        !isQuote && pageBreakBefore && line.isNotBlank() -> 0
                        !isQuote && runSize >= 36 && line.isNotBlank() -> 1
                        !isQuote && runSize >= 32 && line.isNotBlank() -> 2
                        !isQuote && runSize >= 28 && line.isNotBlank() -> 3
                        else -> 0
                    }
                    paragraphs += ParsedParagraph(line, pageBreakBefore, inferredHeading, isQuote)
                    inParagraph = false
                }
            }
        }
        event = parser.next()
    }

    val hasChapterBreaks = paragraphs.any { it.pageBreakBefore && it.text.isNotBlank() }
    if (!hasChapterBreaks) {
        val body = paragraphs.joinToString("\n") { p ->
            when {
                p.text.isBlank() -> ""
                p.headingLevel == 1 -> "# ${p.text.trim()}"
                p.headingLevel == 2 -> "## ${p.text.trim()}"
                p.headingLevel == 3 -> "### ${p.text.trim()}"
                p.isQuote -> "> ${p.text.trim()}"
                else -> p.text
            }
        }.trimEnd()
        return listOf(fallbackTitle to body)
    }

    val chapters = mutableListOf<Pair<String, String>>()
    var currentTitle: String? = null
    val currentBody = mutableListOf<String>()
    fun flushChapter() {
        val title = currentTitle
        if (title != null) {
            chapters += title to currentBody.joinToString("\n").trimEnd()
        }
        currentBody.clear()
    }
    for (p in paragraphs) {
        if (p.pageBreakBefore && p.text.isNotBlank()) {
            flushChapter()
            currentTitle = p.text.trim().replace(Regex("^\\*+|\\*+$"), "").ifBlank { fallbackTitle }
        } else if (currentTitle != null) {
            currentBody += when {
                p.text.isBlank() -> ""
                p.headingLevel == 1 -> "# ${p.text.trim()}"
                p.headingLevel == 2 -> "## ${p.text.trim()}"
                p.headingLevel == 3 -> "### ${p.text.trim()}"
                p.isQuote -> "> ${p.text.trim()}"
                else -> p.text
            }
        }
    }
    flushChapter()
    return if (chapters.isNotEmpty()) chapters else listOf(fallbackTitle to "")
}

private suspend fun readImportedWritingDocument(context: Context, uri: Uri): ImportedWritingDoc = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val displayName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }.orEmpty().ifBlank { "Imported draft" }
    val baseTitle = displayName.substringBeforeLast('.').trim().ifBlank { "Imported draft" }
    val mime = resolver.getType(uri).orEmpty()
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Could not read selected file")
    val isDocx = mime.contains("wordprocessingml", ignoreCase = true) ||
        displayName.endsWith(".docx", ignoreCase = true) ||
        (bytes.size >= 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte() && bytes[2] == 3.toByte() && bytes[3] == 4.toByte())
    if (isDocx) {
        ImportedWritingDoc(baseTitle, parseDocxToWritingChapters(bytes, baseTitle))
    } else {
        val text = String(bytes, Charsets.UTF_8)
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        ImportedWritingDoc(baseTitle, listOf(baseTitle to text))
    }
}

private fun writingFontFamily(index: Int): FontFamily = when (index) {
    1 -> FontFamily.Serif
    2 -> FontFamily.Monospace
    3 -> FontFamily.Cursive
    4 -> FontFamily(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.NORMAL))
    5 -> FontFamily(android.graphics.Typeface.create("casual", android.graphics.Typeface.NORMAL))
    else -> FontFamily.SansSerif
}

private fun writingFontLabel(index: Int): String = when (index) {
    1 -> "Serif"
    2 -> "Mono"
    3 -> "Cursive"
    4 -> "Condensed"
    5 -> "Casual"
    else -> "Sans"
}

private val writingFontCount = 6

private fun writingTextAlign(index: Int): TextAlign = when (index) {
    1 -> TextAlign.Center
    2 -> TextAlign.End
    3 -> TextAlign.Justify
    else -> TextAlign.Start
}

class Store(private val c: Context) {
    private val p = c.getSharedPreferences("shelf", 0)
    val books = mutableStateListOf<Book>()
    var name by mutableStateOf(p.getString("name", "")!!)
    var theme by mutableStateOf(p.getInt("theme", 0))
    var dynamicColor by mutableStateOf(p.getBoolean("dynamicColor", false))
    var tone by mutableStateOf(p.getInt("tone", 0))
    var swipe by mutableStateOf(p.getBoolean("swipe", true))
    var verticalReading by mutableStateOf(p.getBoolean("verticalReading", false))
    var byName by mutableStateOf(p.getBoolean("byName", false))
    var accent by mutableStateOf(p.getInt("accent", 0))
    var pageAnimation by mutableStateOf(p.getInt("pageAnimation", 0))
    var tapNavigation by mutableStateOf(p.getBoolean("tapNavigation", true))
    var readerMargin by mutableStateOf(p.getFloat("readerMargin", 8f))
    var readerBrightness by mutableStateOf(p.getFloat("readerBrightness", 1f))
    var writingFont by mutableStateOf(p.getInt("writingFont", 0))
    var writingAlign by mutableStateOf(p.getInt("writingAlign", 0))
    var onboardingComplete by mutableStateOf(p.getBoolean("onboardingComplete", false))
    val highlights = mutableStateMapOf<String, String>()
    val genres = mutableStateMapOf<String, String>()
    val authors = mutableStateMapOf<String, String>()
    val descriptions = mutableStateMapOf<String, String>()
    val notes = mutableStateMapOf<String, String>()
    val openedCounts = mutableStateMapOf<String, Int>()
    val readingSessions = mutableStateMapOf<String, List<ReadingSession>>()
    val monthlyPages = mutableStateMapOf<String, Int>()
    val monthlySeconds = mutableStateMapOf<String, Long>()
    val collections = mutableStateMapOf<String, Set<String>>()
    // Series store book ids in the user-defined reading order.
    val series = mutableStateMapOf<String, List<String>>()
    var scanFolderUri by mutableStateOf(p.getString("scanFolderUri", null))
    var scanSubfolders by mutableStateOf(p.getBoolean("scanSubfolders", true))
    val importedFolderUris = mutableStateMapOf<String, String>()
    val writingProjects = mutableStateListOf<WritingProject>()
    private val writingChapterTitles = mutableStateMapOf<String, String>()
    private val writingChapterProjects = mutableStateMapOf<String, String>()
    private val writingWordCounts = mutableStateMapOf<String, Int>()
    private val writingDirectory = File(c.filesDir, "writing")

    init {
        val a = JSONArray(p.getString("books", "[]") ?: "[]")
        for (i in 0 until a.length()) a.getJSONObject(i).let { o ->
            val m = o.getJSONArray("marks")
            books += Book(
                o.getString("id"), o.getString("name"), o.getInt("pages"), o.getInt("page"),
                (0 until m.length()).map { m.getInt(it) }.toSet(),
                o.getLong("seen"), o.optLong("added", o.getLong("seen")), o.optInt("seenPage", -1)
            )
        }
        fun loadMap(key: String, target: MutableMap<String, String>) {
            val obj = JSONObject(p.getString(key, "{}") ?: "{}")
            obj.keys().forEach { k -> target[k] = obj.optString(k, "") }
        }
        loadMap("genres", genres)
        loadMap("authors", authors)
        loadMap("descriptions", descriptions)
        loadMap("notes", notes)
        loadMap("highlights", highlights)
        val openedObj = JSONObject(p.getString("openedCounts", "{}") ?: "{}")
        openedObj.keys().forEach { openedCounts[it] = openedObj.optInt(it) }
        val sessionsObj = JSONObject(p.getString("readingSessions", "{}") ?: "{}")
        sessionsObj.keys().forEach { id ->
            val entries = sessionsObj.optJSONArray(id) ?: JSONArray()
            readingSessions[id] = (0 until entries.length()).mapNotNull { i ->
                entries.optJSONObject(i)?.let { e -> ReadingSession(e.optLong("started"), e.optLong("ended"), e.optInt("startPage"), e.optInt("endPage")) }
            }
        }
        for (index in books.indices) {
            val book = books[index]
            if (book.seenPage < 0) {
                val nearbySession = readingSessions[book.id].orEmpty()
                    .filter { it.started >= book.seen }
                    .minByOrNull { it.started - book.seen }
                    ?.takeIf { it.started - book.seen <= 30 * 60 * 1000L }
                books[index] = book.copy(seenPage = nearbySession?.startPage ?: book.page)
            }
        }
        val pagesObj = JSONObject(p.getString("monthlyPages", "{}") ?: "{}")
        pagesObj.keys().forEach { monthlyPages[it] = pagesObj.optInt(it) }
        val secondsObj = JSONObject(p.getString("monthlySeconds", "{}") ?: "{}")
        secondsObj.keys().forEach { monthlySeconds[it] = secondsObj.optLong(it) }
        val savedCollections = JSONObject(p.getString("collections", "{}") ?: "{}")
        savedCollections.keys().forEach { key ->
            val ids = savedCollections.optJSONArray(key) ?: JSONArray()
            collections[key] = (0 until ids.length()).map { ids.getString(it) }.toSet()
        }
        val importedObj = JSONObject(p.getString("importedFolderUris", "{}") ?: "{}")
        importedObj.keys().forEach { importedFolderUris[it] = importedObj.optString(it) }
        val savedSeries = JSONObject(p.getString("series", "{}") ?: "{}")
        savedSeries.keys().forEach { key ->
            val ids = savedSeries.optJSONArray(key) ?: JSONArray()
            series[key] = (0 until ids.length()).map { ids.getString(it) }
        }
        loadWritingIndex()
    }

    fun file(id: String) = File(c.filesDir, "$id.pdf")

    fun save() {
        val a = JSONArray()
        books.forEach {
            a.put(
                JSONObject().put("id", it.id).put("name", it.name).put("pages", it.pages)
                    .put("page", it.page).put("marks", JSONArray(it.marks)).put("seen", it.seen)
                    .put("added", it.added).put("seenPage", it.seenPage)
            )
        }
        p.edit().putString("books", a.toString()).putString("name", name).putInt("theme", theme)
            .putBoolean("dynamicColor", dynamicColor)
            .putInt("tone", tone).putBoolean("swipe", swipe)
            .putBoolean("verticalReading", verticalReading).putBoolean("byName", byName)
            .putInt("accent", accent).putInt("pageAnimation", pageAnimation)
            .putBoolean("tapNavigation", tapNavigation)
            .putFloat("readerMargin", readerMargin).putFloat("readerBrightness", readerBrightness)
            .putInt("writingFont", writingFont).putInt("writingAlign", writingAlign)
            .putBoolean("onboardingComplete", onboardingComplete)
            .putString("genres", mapJson(genres)).putString("authors", mapJson(authors))
            .putString("descriptions", mapJson(descriptions))
            .putString("notes", mapJson(notes)).putString("highlights", mapJson(highlights))
            .putString("openedCounts", mapJson(openedCounts))
            .putString("readingSessions", JSONObject().apply {
                readingSessions.forEach { (id, sessions) ->
                    put(id, JSONArray().apply { sessions.forEach { session -> put(JSONObject().put("started", session.started).put("ended", session.ended).put("startPage", session.startPage).put("endPage", session.endPage)) } })
                }
            }.toString())
            .putString("monthlyPages", mapJson(monthlyPages))
            .putString("monthlySeconds", mapJson(monthlySeconds))
            .putString("collections", JSONObject().apply {
                collections.forEach { (k, ids) -> put(k, JSONArray(ids.toList())) }
            }.toString())
            .putString("series", JSONObject().apply {
                series.forEach { (k, ids) -> put(k, JSONArray(ids)) }
            }.toString())
            .putString("scanFolderUri", scanFolderUri)
            .putBoolean("scanSubfolders", scanSubfolders)
            .putString("importedFolderUris", mapJson(importedFolderUris)).apply()
    }

    private fun mapJson(map: Map<String, *>) = JSONObject().apply { map.forEach { (k, v) -> put(k, v) } }.toString()

    private fun chapterFile(id: String) = File(writingDirectory, "$id.txt")
    private fun writingChapterWordCount(id: String): Int = chapterFile(id).takeIf { it.exists() }
        ?.readText(Charsets.UTF_8)?.split(Regex("\\s+"))?.count { it.isNotBlank() } ?: 0
    private fun revisionDirectory(chapterId: String) = File(File(writingDirectory, "revisions"), chapterId)

    fun writingRevisions(chapterId: String): List<WritingRevision> {
        val index = File(revisionDirectory(chapterId), "index.json")
        if (!index.exists()) return emptyList()
        return runCatching {
            val entries = JSONObject(index.readText()).optJSONArray("revisions") ?: JSONArray()
            (0 until entries.length()).mapNotNull { i -> entries.optJSONObject(i)?.let { item ->
                val id = item.optString("id")
                if (id.isBlank()) null else {
                    val preview = File(revisionDirectory(chapterId), "$id.txt").takeIf { it.exists() }?.let { file ->
                        runCatching { file.reader(Charsets.UTF_8).use { reader -> CharArray(220).let { buffer -> val count = reader.read(buffer); if (count > 0) String(buffer, 0, count) else "" } } }.getOrDefault("")
                    }.orEmpty().replace(Regex("\\s+"), " ").trim()
                    WritingRevision(id, item.optString("title", "Untitled chapter"), item.optLong("created"), item.optInt("wordCount"), preview)
                }
            } }.sortedByDescending { it.created }
        }.getOrDefault(emptyList())
    }

    fun loadWritingRevision(chapterId: String, revisionId: String): WritingRevisionContent? {
        val revision = writingRevisions(chapterId).firstOrNull { it.id == revisionId } ?: return null
        val bodyFile = File(revisionDirectory(chapterId), "$revisionId.txt")
        if (!bodyFile.exists()) return null
        return WritingRevisionContent(revision.title, bodyFile.readText(Charsets.UTF_8))
    }

    @Synchronized
    fun createWritingCheckpoint(chapterId: String, title: String, body: String): Boolean {
        if (writingChapterProjects[chapterId] == null) return false
        val dir = revisionDirectory(chapterId)
        val previous = writingRevisions(chapterId).firstOrNull()
        if (previous != null) {
            val previousBody = File(dir, "${previous.id}.txt").takeIf { it.exists() }?.readText(Charsets.UTF_8)
            if (previous.title == title && previousBody == body) return false
        }
        dir.mkdirs()
        val id = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        writeAtomically(File(dir, "$id.txt"), body)
        val revisions = (listOf(WritingRevision(id, title.trim().ifBlank { "Untitled chapter" }, System.currentTimeMillis(), body.split(Regex("\\s+")).count { it.isNotBlank() })) + writingRevisions(chapterId)).take(12)
        val retained = revisions.map { it.id }.toSet()
        dir.listFiles()?.filter { it.extension == "txt" && it.nameWithoutExtension !in retained }?.forEach { it.delete() }
        val index = JSONObject().put("revisions", JSONArray().apply {
            revisions.forEach { item -> put(JSONObject().put("id", item.id).put("title", item.title).put("created", item.created).put("wordCount", item.wordCount)) }
        })
        writeAtomically(File(dir, "index.json"), index.toString())
        return true
    }

    private fun loadWritingIndex() {
        val index = File(writingDirectory, "index.json")
        if (!index.exists()) return
        try {
            val root = JSONObject(index.readText())
            val projects = root.optJSONArray("projects") ?: JSONArray()
            for (i in 0 until projects.length()) {
                val obj = projects.optJSONObject(i) ?: continue
                val chapterEntries = obj.optJSONArray("chapters") ?: JSONArray()
                val ids = mutableListOf<String>()
                for (j in 0 until chapterEntries.length()) {
                    val chapter = chapterEntries.optJSONObject(j) ?: continue
                    val chapterId = chapter.optString("id")
                    if (chapterId.isBlank()) continue
                    ids += chapterId
                    writingChapterTitles[chapterId] = chapter.optString("title", "Untitled chapter")
                    writingChapterProjects[chapterId] = obj.optString("id")
                }
                val id = obj.optString("id")
                if (id.isNotBlank()) {
                    writingProjects += WritingProject(id, obj.optString("title", "Untitled book"), ids, obj.optLong("updated"), obj.optInt("wordGoal", 0).coerceAtLeast(0))
                    writingWordCounts[id] = ids.sumOf(::writingChapterWordCount)
                }
            }
        } catch (_: Exception) {
            writingProjects.clear(); writingChapterTitles.clear(); writingChapterProjects.clear(); writingWordCounts.clear()
        }
    }

    private fun saveWritingIndex() {
        writingDirectory.mkdirs()
        val index = JSONObject().put("projects", JSONArray().apply {
            writingProjects.forEach { project ->
                put(JSONObject().put("id", project.id).put("title", project.title).put("updated", project.updated).put("wordGoal", project.wordGoal)
                    .put("chapters", JSONArray().apply {
                        project.chapterIds.forEach { id -> put(JSONObject().put("id", id).put("title", writingChapterTitles[id] ?: "Untitled chapter")) }
                    }))
            }
        })
        writeAtomically(File(writingDirectory, "index.json"), index.toString())
    }

    private fun writeAtomically(file: File, text: String) {
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeText(text, Charsets.UTF_8)
        if (!temp.renameTo(file)) {
            temp.copyTo(file, overwrite = true)
            temp.delete()
        }
    }

    fun createWritingProject(title: String): String {
        val projectId = UUID.randomUUID().toString()
        val chapterId = UUID.randomUUID().toString()
        writingWordCounts[projectId] = 0
        writingChapterTitles[chapterId] = "Chapter 1"
        writingChapterProjects[chapterId] = projectId
        writeAtomically(chapterFile(chapterId), "")
        writingProjects.add(0, WritingProject(projectId, title.trim().ifBlank { "Untitled book" }, listOf(chapterId), System.currentTimeMillis()))
        saveWritingIndex()
        return projectId
    }

    fun renameWritingProject(projectId: String, title: String) {
        val clean = title.trim()
        if (clean.isBlank()) return
        val index = writingProjects.indexOfFirst { it.id == projectId }
        if (index >= 0) {
            writingProjects[index] = writingProjects[index].copy(title = clean, updated = System.currentTimeMillis())
            saveWritingIndex()
        }
    }

    fun setWritingWordGoal(projectId: String, goal: Int) {
        val index = writingProjects.indexOfFirst { it.id == projectId }
        if (index >= 0) {
            writingProjects[index] = writingProjects[index].copy(wordGoal = goal.coerceAtLeast(0), updated = System.currentTimeMillis())
            saveWritingIndex()
        }
    }

    fun writingWordCount(projectId: String): Int {
        return writingWordCounts[projectId] ?: 0
    }

    private fun chapterNotesFile(id: String) = File(File(writingDirectory, "notes"), "$id.txt")

    fun loadWritingChapterNotes(chapterId: String): String =
        chapterNotesFile(chapterId).takeIf { it.exists() }?.readText(Charsets.UTF_8).orEmpty()

    fun saveWritingChapterNotes(chapterId: String, notes: String) {
        val clean = notes.trim()
        val file = chapterNotesFile(chapterId)
        if (clean.isEmpty()) file.delete() else writeAtomically(file, clean)
    }

    fun exportBackupZip(output: OutputStream) {
        save()
        ZipOutputStream(output).use { zip ->
            val prefsObj = JSONObject()
            p.all.forEach { (key, value) ->
                val typed = JSONObject()
                when (value) {
                    is Boolean -> typed.put("t", "b").put("v", value)
                    is Int -> typed.put("t", "i").put("v", value)
                    is Long -> typed.put("t", "l").put("v", value)
                    is Float -> typed.put("t", "f").put("v", value.toDouble())
                    is String -> typed.put("t", "s").put("v", value)
                }
                if (typed.has("t")) prefsObj.put(key, typed)
            }
            zip.putNextEntry(ZipEntry("preferences.json"))
            zip.write(prefsObj.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            if (writingDirectory.exists()) {
                val base = writingDirectory.canonicalPath
                writingDirectory.walkTopDown().filter { it.isFile }.forEach { file ->
                    val rel = file.canonicalPath.removePrefix(base).trimStart(File.separatorChar).replace(File.separatorChar, '/')
                    if (rel.isNotBlank()) {
                        zip.putNextEntry(ZipEntry("writing/$rel"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
        }
    }

    fun restoreBackupZip(input: InputStream) {
        val writingBase = writingDirectory.canonicalFile
        var restoredPrefs: JSONObject? = null
        var hasWritingEntries = false
        val tempWriting = File(c.filesDir, "writing_restore_tmp").apply {
            deleteRecursively()
            mkdirs()
        }
        val tempBase = tempWriting.canonicalFile
        try {
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name
                    if (!entry.isDirectory) {
                        if (name == "preferences.json") {
                            restoredPrefs = JSONObject(String(zip.readBytes(), Charsets.UTF_8))
                        } else if (name.startsWith("writing/")) {
                            val rel = name.removePrefix("writing/")
                            val dest = File(tempWriting, rel).canonicalFile
                            if (dest.path.startsWith(tempBase.path + File.separator)) {
                                dest.parentFile?.mkdirs()
                                dest.outputStream().use { out -> zip.copyTo(out) }
                                hasWritingEntries = true
                            }
                        }
                    }
                    zip.closeEntry()
                }
            }
            val prefs = restoredPrefs ?: if (hasWritingEntries) null else error("Not a valid Bookshelf backup")
            if (prefs != null) {
                val editor = p.edit()
                prefs.keys().forEach { key ->
                    val typed = prefs.optJSONObject(key) ?: return@forEach
                    when (typed.optString("t")) {
                        "b" -> editor.putBoolean(key, typed.optBoolean("v"))
                        "i" -> editor.putInt(key, typed.optInt("v"))
                        "l" -> editor.putLong(key, typed.optLong("v"))
                        "f" -> editor.putFloat(key, typed.optDouble("v").toFloat())
                        "s" -> editor.putString(key, typed.optString("v"))
                    }
                }
                editor.apply()
                reloadPreferencesIntoState()
            }
            if (hasWritingEntries) {
                if (writingBase.exists()) writingBase.deleteRecursively()
                writingBase.mkdirs()
                tempWriting.walkTopDown().filter { it.isFile }.forEach { src ->
                    val rel = src.canonicalPath.removePrefix(tempBase.canonicalPath).trimStart(File.separatorChar)
                    val dest = File(writingBase, rel)
                    dest.parentFile?.mkdirs()
                    src.copyTo(dest, overwrite = true)
                }
                loadWritingIndex()
            }
        } finally {
            tempWriting.deleteRecursively()
        }
    }

    private fun reloadPreferencesIntoState() {
        name = p.getString("name", "")!!
        theme = p.getInt("theme", 0)
        dynamicColor = p.getBoolean("dynamicColor", false)
        tone = p.getInt("tone", 0)
        swipe = p.getBoolean("swipe", true)
        verticalReading = p.getBoolean("verticalReading", false)
        byName = p.getBoolean("byName", false)
        accent = p.getInt("accent", 0)
        pageAnimation = p.getInt("pageAnimation", 0)
        tapNavigation = p.getBoolean("tapNavigation", true)
        readerMargin = p.getFloat("readerMargin", 8f)
        readerBrightness = p.getFloat("readerBrightness", 1f)
        writingFont = p.getInt("writingFont", 0)
        writingAlign = p.getInt("writingAlign", 0)
        onboardingComplete = p.getBoolean("onboardingComplete", false)
        scanFolderUri = p.getString("scanFolderUri", null)
        scanSubfolders = p.getBoolean("scanSubfolders", true)

        books.clear()
        val a = JSONArray(p.getString("books", "[]") ?: "[]")
        for (i in 0 until a.length()) a.getJSONObject(i).let { o ->
            val m = o.getJSONArray("marks")
            books += Book(
                o.getString("id"), o.getString("name"), o.getInt("pages"), o.getInt("page"),
                (0 until m.length()).map { m.getInt(it) }.toSet(),
                o.getLong("seen"), o.optLong("added", o.getLong("seen")), o.optInt("seenPage", -1)
            )
        }
        fun loadMap(k: String, target: MutableMap<String, String>) {
            target.clear()
            val obj = JSONObject(p.getString(k, "{}") ?: "{}")
            obj.keys().forEach { target[it] = obj.optString(it) }
        }
        loadMap("genres", genres)
        loadMap("authors", authors)
        loadMap("descriptions", descriptions)
        loadMap("notes", notes)
        loadMap("highlights", highlights)
        loadMap("importedFolderUris", importedFolderUris)
        openedCounts.clear()
        JSONObject(p.getString("openedCounts", "{}") ?: "{}").let { obj -> obj.keys().forEach { openedCounts[it] = obj.optInt(it) } }
        readingSessions.clear()
        val sessionsObj = JSONObject(p.getString("readingSessions", "{}") ?: "{}")
        sessionsObj.keys().forEach { id ->
            val entries = sessionsObj.optJSONArray(id) ?: JSONArray()
            readingSessions[id] = (0 until entries.length()).mapNotNull { i ->
                entries.optJSONObject(i)?.let { e -> ReadingSession(e.optLong("started"), e.optLong("ended"), e.optInt("startPage"), e.optInt("endPage")) }
            }
        }
        monthlyPages.clear()
        JSONObject(p.getString("monthlyPages", "{}") ?: "{}").let { obj -> obj.keys().forEach { monthlyPages[it] = obj.optInt(it) } }
        monthlySeconds.clear()
        JSONObject(p.getString("monthlySeconds", "{}") ?: "{}").let { obj -> obj.keys().forEach { monthlySeconds[it] = obj.optLong(it) } }
        collections.clear()
        val savedCollections = JSONObject(p.getString("collections", "{}") ?: "{}")
        savedCollections.keys().forEach { key ->
            val ids = savedCollections.optJSONArray(key) ?: JSONArray()
            collections[key] = (0 until ids.length()).map { ids.getString(it) }.toSet()
        }
        series.clear()
        val savedSeries = JSONObject(p.getString("series", "{}") ?: "{}")
        savedSeries.keys().forEach { key ->
            val ids = savedSeries.optJSONArray(key) ?: JSONArray()
            series[key] = (0 until ids.length()).map { ids.getString(it) }
        }
    }

    fun writingChapterPreview(chapterId: String): String = chapterFile(chapterId).takeIf { it.exists() }
        ?.let { file -> runCatching { file.reader(Charsets.UTF_8).use { reader -> CharArray(512).let { buffer -> val count = reader.read(buffer); if (count > 0) String(buffer, 0, count) else "" } } }.getOrDefault("") }
        ?.replace(Regex("\\s+"), " ")?.trim()?.take(110).orEmpty()

    fun deleteWritingProject(projectId: String) {
        val project = writingProjects.firstOrNull { it.id == projectId } ?: return
        project.chapterIds.forEach { id -> chapterFile(id).delete(); chapterNotesFile(id).delete(); revisionDirectory(id).deleteRecursively(); writingChapterTitles.remove(id); writingChapterProjects.remove(id) }
        writingWordCounts.remove(projectId)
        writingProjects.removeAll { it.id == projectId }
        saveWritingIndex()
    }

    fun addWritingChapter(projectId: String): String? {
        val index = writingProjects.indexOfFirst { it.id == projectId }
        if (index < 0) return null
        val project = writingProjects[index]
        val id = UUID.randomUUID().toString()
        writingChapterTitles[id] = "Chapter ${project.chapterIds.size + 1}"
        writingChapterProjects[id] = projectId
        writeAtomically(chapterFile(id), "")
        writingProjects[index] = project.copy(chapterIds = project.chapterIds + id, updated = System.currentTimeMillis())
        saveWritingIndex()
        return id
    }

    fun deleteWritingChapter(projectId: String, chapterId: String) {
        val index = writingProjects.indexOfFirst { it.id == projectId }
        if (index < 0) return
        val project = writingProjects[index]
        if (chapterId !in project.chapterIds) return
        val removedWords = writingChapterWordCount(chapterId)
        chapterFile(chapterId).delete(); chapterNotesFile(chapterId).delete(); revisionDirectory(chapterId).deleteRecursively(); writingChapterTitles.remove(chapterId); writingChapterProjects.remove(chapterId)
        writingWordCounts[projectId] = ((writingWordCounts[projectId] ?: 0) - removedWords).coerceAtLeast(0)
        writingProjects[index] = project.copy(chapterIds = project.chapterIds - chapterId, updated = System.currentTimeMillis())
        saveWritingIndex()
    }

    fun moveWritingChapter(projectId: String, from: Int, to: Int) {
        val index = writingProjects.indexOfFirst { it.id == projectId }
        if (index < 0) return
        val ids = writingProjects[index].chapterIds.toMutableList()
        if (from !in ids.indices || to !in ids.indices) return
        val id = ids.removeAt(from); ids.add(to, id)
        writingProjects[index] = writingProjects[index].copy(chapterIds = ids, updated = System.currentTimeMillis())
        saveWritingIndex()
    }

    fun loadWritingChapter(chapterId: String): WritingChapter? {
        val projectId = writingChapterProjects[chapterId] ?: return null
        return WritingChapter(chapterId, projectId, writingChapterTitles[chapterId] ?: "Untitled chapter", chapterFile(chapterId).takeIf { it.exists() }?.readText(Charsets.UTF_8).orEmpty())
    }

    fun writingChapterTitle(chapterId: String) = writingChapterTitles[chapterId] ?: "Untitled chapter"

    @Synchronized
    fun saveWritingChapter(chapterId: String, title: String, body: String) {
        val projectId = writingChapterProjects[chapterId] ?: return
        val projectIndex = writingProjects.indexOfFirst { it.id == projectId }
        if (projectIndex < 0) return
        writingChapterTitles[chapterId] = title.trim().ifBlank { "Untitled chapter" }
        val previousWords = writingChapterWordCount(chapterId)
        writeAtomically(chapterFile(chapterId), body)
        writingWordCounts[projectId] = ((writingWordCounts[projectId] ?: 0) - previousWords + body.split(Regex("\\s+")).count { it.isNotBlank() }).coerceAtLeast(0)
        writingProjects[projectIndex] = writingProjects[projectIndex].copy(updated = System.currentTimeMillis())
        saveWritingIndex()
    }

    fun exportWritingDocx(projectId: String, output: OutputStream) {
        val project = writingProjects.firstOrNull { it.id == projectId } ?: error("Writing project not found")
        val xml = buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>")
            append(wordParagraph(project.title, bold = true, size = 36))
            project.chapterIds.forEach { id ->
                append(wordParagraph(writingChapterTitles[id] ?: "Untitled chapter", bold = true, size = 28, pageBreakBefore = true))
                val body = chapterFile(id).takeIf { it.exists() }?.readText(Charsets.UTF_8).orEmpty()
                body.split('\n').forEach { paragraph -> append(wordRichParagraph(paragraph)) }
            }
            append("<w:sectPr><w:pgSz w:w=\"12240\" w:h=\"15840\"/><w:pgMar w:top=\"1440\" w:right=\"1440\" w:bottom=\"1440\" w:left=\"1440\"/></w:sectPr></w:body></w:document>")
        }
        ZipOutputStream(output).use { zip ->
            fun entry(name: String, text: String) {
                zip.putNextEntry(ZipEntry(name)); zip.write(text.toByteArray(Charsets.UTF_8)); zip.closeEntry()
            }
            entry("[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>")
            entry("_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>")
            entry("word/document.xml", xml)
        }
    }

    private fun escapeWordXml(text: String): String =
        text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")

    private fun wordParagraph(text: String, bold: Boolean = false, size: Int = 24, pageBreakBefore: Boolean = false): String {
        val escaped = escapeWordXml(text)
        val paragraphProperties = if (pageBreakBefore) "<w:pPr><w:pageBreakBefore/></w:pPr>" else ""
        val runProperties = "<w:rPr>${if (bold) "<w:b/>" else ""}<w:sz w:val=\"$size\"/></w:rPr>"
        return "<w:p>$paragraphProperties<w:r>$runProperties<w:t xml:space=\"preserve\">$escaped</w:t></w:r></w:p>"
    }

    private fun wordRichParagraph(text: String, size: Int = 24): String {
        if (text.isEmpty()) return wordParagraph("", size = size)
        val block = parseRichBlockLine(text)
        val effectiveSize = when (block.type) {
            "h1" -> 36
            "h2" -> 32
            "h3" -> 28
            else -> size
        }
        val forceBold = block.type == "h1" || block.type == "h2" || block.type == "h3"
        val forceItalic = block.type == "quote"
        val runs = parseRichTextRuns(block.content)
        val alignmentTag = when (writingAlign) {
            1 -> "<w:jc w:val=\"center\"/>"
            2 -> "<w:jc w:val=\"right\"/>"
            3 -> "<w:jc w:val=\"both\"/>"
            else -> ""
        }
        val quotePr = if (block.type == "quote") {
            "<w:pBdr><w:left w:val=\"single\" w:sz=\"12\" w:space=\"10\" w:color=\"888888\"/></w:pBdr><w:ind w:left=\"720\"/>"
        } else ""
        val pPr = if (alignmentTag.isNotEmpty() || quotePr.isNotEmpty()) "<w:pPr>$quotePr$alignmentTag</w:pPr>" else ""
        val runXml = buildString {
            runs.forEach { run ->
                val rPr = buildString {
                    append("<w:rPr>")
                    if (run.bold || forceBold) append("<w:b/>")
                    if (run.italic || forceItalic) append("<w:i/>")
                    if (run.underline) append("<w:u w:val=\"single\"/>")
                    if (run.strike) append("<w:strike/>")
                    append("<w:sz w:val=\"$effectiveSize\"/>")
                    append("</w:rPr>")
                }
                append("<w:r>$rPr<w:t xml:space=\"preserve\">${escapeWordXml(run.text)}</w:t></w:r>")
            }
        }
        return "<w:p>$pPr$runXml</w:p>"
    }

    fun exportWritingPdf(projectId: String, output: OutputStream) {
        val project = writingProjects.firstOrNull { it.id == projectId } ?: error("Writing project not found")
        val document = PdfDocument()
        val pageWidth = 595; val pageHeight = 842; val margin = 52f
        val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { textSize = 12f; color = android.graphics.Color.BLACK }
        val titlePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { textSize = 22f; color = android.graphics.Color.BLACK; typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD) }
        val chapterPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { textSize = 17f; color = android.graphics.Color.BLACK; typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD) }
        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var canvas: android.graphics.Canvas? = null
        var y = margin
        fun startPage() {
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page!!.canvas
            y = margin
        }
        fun finishPage() { page?.let { document.finishPage(it) }; page = null; canvas = null }
        fun ensureSpace(height: Float) { if (y + height > pageHeight - margin) { finishPage(); startPage() } }
        fun drawParagraph(text: String, paint: AndroidPaint, gap: Float = 10f) {
            val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
            var line = ""
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) > pageWidth - margin * 2 && line.isNotEmpty()) {
                    ensureSpace(paint.textSize + gap); canvas!!.drawText(line, margin, y, paint); y += paint.textSize + gap; line = word
                } else line = candidate
            }
            ensureSpace(paint.textSize + gap)
            canvas!!.drawText(line, margin, y, paint); y += paint.textSize + gap * 1.5f
        }
        fun drawStyledParagraph(text: String, baseSize: Float = 12f, gap: Float = 10f) {
            val block = parseRichBlockLine(text)
            val isHeading = block.type == "h1" || block.type == "h2" || block.type == "h3"
            val isQuote = block.type == "quote"
            val effectiveSize = when (block.type) {
                "h1" -> 20f
                "h2" -> 17f
                "h3" -> 14.5f
                else -> baseSize
            }
            if (isHeading) y += gap * 0.6f
            val leftMargin = if (isQuote) margin + 16f else margin
            val baseFamily = if (isHeading) "serif" else when (writingFont) {
                1 -> "serif"
                2 -> "monospace"
                3 -> "cursive"
                4 -> "sans-serif-condensed"
                5 -> "casual"
                else -> "sans-serif"
            }
            fun paintFor(run: StyledTextRun): AndroidPaint {
                val bold = run.bold || isHeading
                val italic = run.italic || isQuote
                val style = when {
                    bold && italic -> android.graphics.Typeface.BOLD_ITALIC
                    bold -> android.graphics.Typeface.BOLD
                    italic -> android.graphics.Typeface.ITALIC
                    else -> android.graphics.Typeface.NORMAL
                }
                return AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    textSize = effectiveSize
                    color = if (isQuote) android.graphics.Color.DKGRAY else android.graphics.Color.BLACK
                    typeface = android.graphics.Typeface.create(baseFamily, style)
                    isUnderlineText = run.underline
                    isStrikeThruText = run.strike
                }
            }
            val runs = parseRichTextRuns(block.content)
            if (runs.isEmpty()) { y += effectiveSize; return }
            data class StyledWord(val text: String, val paint: AndroidPaint, val width: Float)
            val tokens = mutableListOf<StyledWord>()
            for (run in runs) {
                val paint = paintFor(run)
                val parts = Regex("\\S+|\\s+").findAll(run.text).map { it.value }
                for (part in parts) {
                    tokens += StyledWord(part, paint, paint.measureText(part))
                }
            }
            val maxWidth = pageWidth - leftMargin - margin
            val lines = mutableListOf<MutableList<StyledWord>>()
            var currentLine = mutableListOf<StyledWord>()
            var lineWidth = 0f
            for (token in tokens) {
                val isSpace = token.text.isBlank()
                if (isSpace && currentLine.isEmpty()) continue
                if (!isSpace && lineWidth + token.width > maxWidth && currentLine.isNotEmpty()) {
                    while (currentLine.isNotEmpty() && currentLine.last().text.isBlank()) {
                        lineWidth -= currentLine.removeAt(currentLine.lastIndex).width
                    }
                    lines += currentLine
                    currentLine = mutableListOf()
                    lineWidth = 0f
                }
                currentLine += token
                lineWidth += token.width
            }
            if (currentLine.isNotEmpty()) {
                while (currentLine.isNotEmpty() && currentLine.last().text.isBlank()) {
                    currentLine.removeAt(currentLine.lastIndex)
                }
                if (currentLine.isNotEmpty()) lines += currentLine
            }
            val quoteBarPaint = if (isQuote) AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.GRAY
                strokeWidth = 2.5f
            } else null
            for (lineTokens in lines) {
                ensureSpace(effectiveSize + gap)
                if (quoteBarPaint != null) {
                    canvas!!.drawLine(margin + 5f, y - effectiveSize + 2f, margin + 5f, y + 4f, quoteBarPaint)
                }
                val totalWidth = lineTokens.sumOf { it.width.toDouble() }.toFloat()
                var x = when (writingAlign) {
                    1 -> leftMargin + ((maxWidth - totalWidth) / 2f).coerceAtLeast(0f)
                    2 -> leftMargin + (maxWidth - totalWidth).coerceAtLeast(0f)
                    else -> leftMargin
                }
                for (token in lineTokens) {
                    canvas!!.drawText(token.text, x, y, token.paint)
                    x += token.width
                }
                y += effectiveSize + gap
            }
            y += gap * 0.5f
        }
        try {
            startPage(); drawParagraph(project.title, titlePaint, 18f); y += 20f
            project.chapterIds.forEach { id ->
                finishPage(); startPage()
                drawParagraph(writingChapterTitles[id] ?: "Untitled chapter", chapterPaint, 14f); y += 8f
                val body = chapterFile(id).takeIf { it.exists() }?.readText(Charsets.UTF_8).orEmpty()
                body.split('\n').forEach { paragraph ->
                    if (paragraph.isBlank()) y += textPaint.textSize
                    else drawStyledParagraph(paragraph, textPaint.textSize)
                }
            }
            finishPage(); document.writeTo(output)
        } finally { document.close() }
    }

    fun createCollection(title: String) {
        val clean = title.trim()
        if (clean.isNotEmpty() && collections.keys.none { it.equals(clean, true) }) {
            collections[clean] = emptySet(); save()
        }
    }

    fun setBookInCollection(title: String, bookId: String, included: Boolean) {
        val ids = collections[title].orEmpty().toMutableSet()
        if (included) ids.add(bookId) else ids.remove(bookId)
        collections[title] = ids; save()
    }

    fun renameCollection(title: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isNotEmpty() && (clean == title || collections.keys.none { it.equals(clean, true) })) {
            collections[clean] = collections.remove(title).orEmpty(); save()
        }
    }

    fun deleteCollection(title: String) { collections.remove(title); save() }

    fun resetData() {
        books.toList().forEach { file(it.id).delete() }
        writingDirectory.deleteRecursively()
        writingProjects.clear(); writingChapterTitles.clear(); writingChapterProjects.clear(); writingWordCounts.clear()
        books.clear(); highlights.clear(); genres.clear(); authors.clear(); descriptions.clear(); notes.clear()
        openedCounts.clear(); readingSessions.clear(); monthlyPages.clear(); monthlySeconds.clear()
        collections.clear(); series.clear(); importedFolderUris.clear()
        p.edit().clear().apply()
        name = ""; theme = 0; dynamicColor = false; tone = 0; swipe = true; verticalReading = false
        byName = false; accent = 0; pageAnimation = 0; tapNavigation = true
        readerMargin = 8f; readerBrightness = 1f; scanFolderUri = null; scanSubfolders = true; onboardingComplete = false
        save()
    }

    fun createSeries(title: String) {
        val clean = title.trim()
        if (clean.isNotEmpty() && series.keys.none { it.equals(clean, true) }) {
            series[clean] = emptyList(); save()
        }
    }

    fun addBookToSeries(title: String, bookId: String) {
        series[title] = (series[title].orEmpty() - bookId) + bookId; save()
    }

    fun removeBookFromSeries(title: String, bookId: String) {
        series[title] = series[title].orEmpty() - bookId; save()
    }

    fun moveSeriesBook(title: String, from: Int, to: Int) {
        val items = series[title].orEmpty().toMutableList()
        if (from in items.indices && to in items.indices) {
            val item = items.removeAt(from); items.add(to, item); series[title] = items; save()
        }
    }

    fun recordOpen(id: String) { openedCounts[id] = (openedCounts[id] ?: 0) + 1; save() }

    fun recordPageTurn() {
        val month = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        monthlyPages[month] = (monthlyPages[month] ?: 0) + 1
        save()
    }

    fun recordReadingTime(seconds: Long) {
        if (seconds <= 0) return
        val month = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        monthlySeconds[month] = (monthlySeconds[month] ?: 0L) + seconds
        save()
    }

    fun update(b: Book) { val i = books.indexOfFirst { it.id == b.id }; if (i >= 0) books[i] = b; save() }

    fun remove(b: Book) {
        file(b.id).delete()
        books.removeAll { it.id == b.id }
        importedFolderUris.remove(b.id)
        save()
    }

    fun rememberScanFolder(uri: Uri) {
        scanFolderUri = uri.toString()
        try {
            c.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) { }
        save()
    }

    suspend fun scanFolder(): List<Uri> = withContext(Dispatchers.IO) {
        val root = scanFolderUri?.let(Uri::parse) ?: return@withContext emptyList()
        val found = mutableListOf<Uri>()
        val visited = mutableSetOf<String>()
        fun walk(tree: Uri, documentId: String, recursive: Boolean) {
            if (!visited.add(documentId)) return
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, documentId)
            c.contentResolver.query(
                children,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                ), null, null, null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    val id = cursor.getString(idCol)
                    val mime = cursor.getString(mimeCol)
                    if (mime == "application/pdf") found += DocumentsContract.buildDocumentUriUsingTree(tree, id)
                    else if (recursive && mime == DocumentsContract.Document.MIME_TYPE_DIR) walk(tree, id, true)
                }
            }
        }
        try { walk(root, DocumentsContract.getTreeDocumentId(root), scanSubfolders) } catch (_: Exception) { }
        found.distinctBy { it.toString() }
    }

    suspend fun addFromFolder(uri: Uri): Boolean {
        val source = uri.toString()
        if (importedFolderUris.values.contains(source)) return false
        val displayName = withContext(Dispatchers.IO) {
            c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        } ?: return false
        val title = displayName.removeSuffix(".pdf")
        if (books.any { it.name.equals(title, ignoreCase = true) }) return false
        val before = books.map { it.id }.toSet()
        val ok = add(uri)
        if (ok) books.firstOrNull { it.id !in before }?.let { importedFolderUris[it.id] = source; save() }
        return ok
    }

    suspend fun add(uri: Uri): Boolean {
        val id = UUID.randomUUID().toString()
        return try {
            val book = withContext(Dispatchers.IO) {
                c.contentResolver.openInputStream(uri)!!.use { i -> file(id).outputStream().use { i.copyTo(it) } }
                val title = c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "Untitled"
                val metadata = PDDocument.load(file(id)).use { document ->
                    val info = document.documentInformation
                    val text = PDFTextStripper().apply { startPage = 1; endPage = minOf(3, document.numberOfPages) }.getText(document)
                    val author = info.author?.trim()?.takeIf { it.isNotEmpty() }
                        ?: Regex("(?im)^\\s*(?:by|author\\s*:)\\s*([^\\r\\n]{2,80})").find(text)?.groupValues?.get(1)?.trim()
                    val sample = (info.subject.orEmpty() + " " + text.take(12000)).lowercase()
                    val genre = listOf(
                        "Fantasy" to listOf("fantasy", "wizard", "dragon", "magic", "kingdom"),
                        "Science Fiction" to listOf("science fiction", "spaceship", "galaxy", "alien", "robot"),
                        "Mystery" to listOf("mystery", "detective", "murder", "investigation", "crime"),
                        "Romance" to listOf("romance", "love story", "relationship"),
                        "Biography" to listOf("biography", "memoir", "autobiography"),
                        "History" to listOf("history", "historical", "century", "war"),
                        "Self-help" to listOf("self-help", "personal growth", "habits", "productivity"),
                        "Business" to listOf("business", "leadership", "marketing", "entrepreneur")
                    ).firstOrNull { (name, words) ->
                        info.subject?.contains(name, true) == true || words.count { it in sample } >= 2
                    }?.first
                    Triple(info.title?.trim()?.takeIf { it.isNotEmpty() }, author, genre)
                }
                val pdf = Pdf(file(id))
                Book(id, metadata.first ?: title.removeSuffix(".pdf"), pdf.count).also { pdf.close() } to metadata
            }
            books += book.first
            book.second.second?.let { authors[id] = it }
            book.second.third?.let { genres[id] = it }
            save(); true
        } catch (_: Exception) {
            file(id).delete(); false
        }
    }

    fun recordSession(id: String, started: Long, ended: Long, startPage: Int, endPage: Int) {
        if (ended - started < 5_000L) return
        readingSessions[id] = (readingSessions[id].orEmpty() + ReadingSession(started, ended, startPage, endPage)).takeLast(200)
        val month = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(ended))
        monthlySeconds[month] = (monthlySeconds[month] ?: 0L) + (ended - started) / 1000L
        save()
    }
}

class Pdf(f: File) {
    private val r = PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY))
    private val lock = Mutex()
    private var closed = false
    val count = r.pageCount

    suspend fun render(n: Int, width: Int): Bitmap? = withContext(Dispatchers.IO) {
        lock.withLock {
            if (closed || n !in 0 until count) null else r.openPage(n).use {
                val safeW = width.coerceAtLeast(1)
                val safeH = (safeW * it.height / it.width.coerceAtLeast(1)).coerceAtLeast(1)
                val b = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
                b.eraseColor(android.graphics.Color.WHITE)
                it.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); b
            }
        }
    }

    fun extractText(file: File, page: Int): String = try {
        PDDocument.load(file).use { document ->
            PDFTextStripper().apply {
                startPage = page + 1
                endPage = page + 1
            }.getText(document).trim()
        }
    } catch (_: Exception) { "" }

    suspend fun extractTextOrOcr(file: File, page: Int): String {
        val embeddedText = withContext(Dispatchers.IO) { extractText(file, page) }
        if (embeddedText.isNotBlank()) return embeddedText

        val bitmap = render(page, 1800) ?: return ""
        return try {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                suspendCancellableCoroutine { continuation ->
                    recognizer.process(InputImage.fromBitmap(bitmap, 0))
                        .addOnSuccessListener { result ->
                            if (continuation.isActive) continuation.resume(result.text.trim())
                        }
                        .addOnFailureListener {
                            if (continuation.isActive) continuation.resume("")
                        }
                }
            } finally {
                recognizer.close()
                bitmap.recycle()
            }
        } catch (_: Exception) {
            if (!bitmap.isRecycled) bitmap.recycle()
            ""
        }
    }

    fun tableOfContents(file: File): List<Pair<String, Int>> = try {
        PDDocument.load(file).use { document ->
            val outline = document.documentCatalog.documentOutline
            val entries = mutableListOf<Pair<String, Int>>()
            fun walk(item: com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem?) {
                var node = item
                while (node != null) {
                    val destination = try { node.destination as? PDPageDestination } catch (_: Exception) { null }
                    val pageIndex = try {
                        destination?.page?.let { document.pages.indexOf(it) } ?: destination?.pageNumber?.minus(1)
                    } catch (_: Exception) { null }
                    if (pageIndex != null && pageIndex >= 0 && pageIndex < document.numberOfPages) {
                        entries += (node.title?.takeIf { it.isNotBlank() } ?: "Untitled section") to pageIndex
                    }
                    walk(node.firstChild)
                    node = node.nextSibling
                }
            }
            walk(outline?.firstChild)
            entries.distinctBy { it.first to it.second }
        }
    } catch (_: Exception) { emptyList() }

    fun close() {
        CoroutineScope(Dispatchers.IO).launch { lock.withLock { if (!closed) { closed = true; r.close() } } }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        PDFBoxResourceLoader.init(applicationContext)
        val store = Store(applicationContext)
        setContent {
            val dark = if (store.theme == 0) isSystemInDarkTheme() else store.theme == 2
            val view = LocalView.current
            LaunchedEffect(dark) {
                val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
                val controller = WindowInsetsControllerCompat(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            BookshelfTheme(
                darkTheme = dark,
                accentIndex = store.accent,
                dynamicColor = store.dynamicColor
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    App(store)
                }
            }
        }
    }
}

@Composable
fun App(s: Store) {
    var tab by remember { mutableIntStateOf(0) }
    var writingEditorOpen by remember { mutableStateOf(false) }
    var bannerUpdateStatus by remember { mutableStateOf<AppUpdateStatus>(AppUpdateStatus.Checking) }
    var updateBannerDismissed by remember { mutableStateOf(false) }
    val appContext = LocalContext.current
    LaunchedEffect(Unit) {
        bannerUpdateStatus = checkForAppUpdate(appContext)
    }
    val libraryListState = rememberLazyListState()
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var selectedSeries by remember { mutableStateOf<String?>(null) }
    var selectedCollection by remember { mutableStateOf<String?>(null) }
    var reviewBookIds by remember { mutableStateOf(emptyList<String>()) }
    var failedImport by remember { mutableStateOf<Uri?>(null) }
    var exportProject by remember { mutableStateOf<Pair<String, String>?>(null) }

    val book = s.books.find { it.id == open }
    val infoBook = s.books.find { it.id == info }

    if (book != null) {
        ScreenMotion {
            Reader(
                s = s,
                book = book,
                onClose = { open = null },
                onInfo = { info = book.id; open = null }
            )
        }
        return
    }
    if (infoBook != null) {
        ScreenMotion {
            BookInfo(
                s = s,
                book = infoBook,
                onBack = { info = null },
                onRead = { page ->
                    val openedPage = page ?: infoBook.page
                    s.update(infoBook.copy(page = openedPage, seen = System.currentTimeMillis(), seenPage = openedPage))
                    s.recordOpen(infoBook.id)
                    info = null
                    open = infoBook.id
                }
            )
        }
        return
    }
    if (selectedSeries != null) {
        ScreenMotion {
            SeriesPage(
                s = s,
                title = selectedSeries!!,
                onBack = { selectedSeries = null },
                onOpen = { id -> info = id }
            )
        }
        return
    }
    if (selectedCollection != null) {
        ScreenMotion {
            CollectionPage(
                s = s,
                title = selectedCollection!!,
                onBack = { selectedCollection = null },
                onOpen = { id -> info = id },
                onRemove = { id -> s.setBookInCollection(selectedCollection!!, id, false) }
            )
        }
        return
    }

    BackHandler(enabled = searching) {
        searching = false
        query = ""
    }

    val haze = remember { HazeState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        scope.launch {
            val imported = mutableListOf<String>()
            for (u in uris) {
                val before = s.books.map { it.id }.toSet()
                if (s.add(u)) s.books.firstOrNull { it.id !in before }?.let { imported += it.id }
                else failedImport = u
            }
            reviewBookIds = imported
        }
    }
    val chooseFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            s.rememberScanFolder(uri)
            scope.launch { scanAndImportFolder(s, context) }
        }
    }
    val docxExport = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    ) { uri ->
        val request = exportProject
        if (uri != null && request != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { s.exportWritingDocx(request.first, it) }
                        ?: error("Unable to open the selected file")
                }
                Toast.makeText(context, "DOCX manuscript exported", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { Toast.makeText(context, "Could not export the DOCX file", Toast.LENGTH_LONG).show() }
            exportProject = null
        } else exportProject = null
    }
    val pdfExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val request = exportProject
        if (uri != null && request != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { s.exportWritingPdf(request.first, it) }
                        ?: error("Unable to open the selected file")
                }
                Toast.makeText(context, "PDF manuscript exported", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { Toast.makeText(context, "Could not export the PDF file", Toast.LENGTH_LONG).show() }
            exportProject = null
        } else exportProject = null
    }

    ScreenMotion {
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(haze)
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
        ) {
            AnimatedVisibility(visible = searching) {
                val focus = remember { FocusRequester() }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { searching = false; query = "" }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Close search")
                        }
                        TextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.weight(1f).focusRequester(focus),
                            placeholder = { Text("Search your books…") },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            )
                        )
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, "Clear query")
                            }
                        }
                    }
                }
                LaunchedEffect(Unit) { focus.requestFocus() }
            }

            val availableBanner = bannerUpdateStatus as? AppUpdateStatus.Available
            if (availableBanner != null && !updateBannerDismissed && !writingEditorOpen && tab != 3) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Update available", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Bookshelf v${availableBanner.update.version} is ready", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { tab = 3 }) {
                            Text("Update", fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = { updateBannerDismissed = true }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Close, "Dismiss update banner", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = tab,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(180)) + slideInHorizontally(tween(240)) { direction * it / 14 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(220)) { -direction * it / 14 })
                },
                label = "tabTransition"
            ) { currentTab ->
                when (currentTab) {
                    0 -> Library(
                        s = s,
                        listState = libraryListState,
                        q = if (searching) query else "",
                        onOpen = { id -> info = id },
                        onContinue = { id ->
                            s.books.find { it.id == id }?.let { book ->
                                s.update(book.copy(seen = System.currentTimeMillis(), seenPage = book.page))
                            }
                            s.recordOpen(id)
                            open = id
                        },
                        onInfo = { info = it },
                        onAddBooks = { pick.launch(arrayOf("application/pdf")) },
                        onChooseFolder = { chooseFolder.launch(null) },
                        onRescanFolder = { scope.launch { scanAndImportFolder(s, context) } },
                        onSelectCollection = { selectedCollection = it },
                        onSelectSeries = { selectedSeries = it }
                    )
                    1 -> WritingWorkspace(
                        s = s,
                        onEditorVisibility = { writingEditorOpen = it },
                        onExportDocx = { project ->
                            exportProject = project.id to project.title
                            docxExport.launch("${project.title.safeFileName()}.docx")
                        },
                        onExportPdf = { project ->
                            exportProject = project.id to project.title
                            pdfExport.launch("${project.title.safeFileName()}.pdf")
                        }
                    )
                    2 -> Profile(s)
                    else -> Settings(s)
                }
            }
        }

        if (!writingEditorOpen) FloatingNavDock(
            haze = haze,
            tab = tab,
            searching = searching,
            modifier = Modifier.align(Alignment.BottomCenter),
            onTab = {
                tab = it
                writingEditorOpen = false
                searching = false
                query = ""
            },
            onSearchToggle = {
                if (searching) {
                    searching = false
                    query = ""
                } else {
                    tab = 0
                    searching = true
                }
            }
        )
        if (!s.onboardingComplete) {
            AlertDialog(
                onDismissRequest = { s.onboardingComplete = true; s.save() },
                icon = { Icon(Icons.Rounded.AutoStories, null, tint = MaterialTheme.colorScheme.primary) },
                title = { Text("Welcome to Bookshelf") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Import a PDF to start building your library.")
                        Text("Open a book to add bookmarks, notes, and shelves.")
                        Text("Your reading sessions and activity appear in Profile.")
                    }
                },
                confirmButton = {
                    Button(onClick = { s.onboardingComplete = true; s.save() }) { Text("Get started") }
                }
            )
        }
        failedImport?.let { uri ->
            AlertDialog(
                onDismissRequest = { failedImport = null },
                icon = { Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error) },
                title = { Text("Couldn’t import this PDF") },
                text = { Text("The file may be damaged, protected, or unavailable. You can try importing it again.") },
                confirmButton = { TextButton(onClick = { scope.launch { if (s.add(uri)) failedImport = null } }) { Text("Retry") } },
                dismissButton = { TextButton(onClick = { failedImport = null }) { Text("Dismiss") } }
            )
        }
        val reviewId = reviewBookIds.firstOrNull()
        val reviewBook = s.books.firstOrNull { it.id == reviewId }
        if (reviewBook != null) {
            var title by remember(reviewBook.id) { mutableStateOf(reviewBook.name) }
            var author by remember(reviewBook.id) { mutableStateOf(s.authors[reviewBook.id].orEmpty()) }
            var genre by remember(reviewBook.id) { mutableStateOf(s.genres[reviewBook.id].orEmpty()) }
            AlertDialog(
                onDismissRequest = { reviewBookIds = reviewBookIds.drop(1) },
                title = { Text("Review imported details") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Check the details detected from the PDF. You can edit them later.", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                        OutlinedTextField(author, { author = it }, label = { Text("Author") }, singleLine = true)
                        OutlinedTextField(genre, { genre = it }, label = { Text("Genre") }, singleLine = true)
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        s.update(reviewBook.copy(name = title.trim().ifBlank { reviewBook.name }))
                        if (author.isBlank()) s.authors.remove(reviewBook.id) else s.authors[reviewBook.id] = author.trim()
                        if (genre.isBlank()) s.genres.remove(reviewBook.id) else s.genres[reviewBook.id] = genre.trim()
                        s.save(); reviewBookIds = reviewBookIds.drop(1)
                    }) { Text("Save details") }
                },
                dismissButton = { TextButton(onClick = { reviewBookIds = reviewBookIds.drop(1) }) { Text("Skip") } }
            )
        }
    }
    }
}

@Composable
private fun ScreenMotion(content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = true,
        modifier = Modifier.fillMaxSize(),
        enter = fadeIn(tween(180)) + slideInVertically(tween(240)) { it / 28 },
        exit = fadeOut(tween(120)) + slideOutVertically(tween(180)) { it / 36 }
    ) { content() }
}

suspend fun scanAndImportFolder(store: Store, context: Context) {
    val found = store.scanFolder()
    if (found.isEmpty()) {
        Toast.makeText(context, "No PDF files found in the selected folder.", Toast.LENGTH_SHORT).show()
        return
    }
    var imported = 0
    var skipped = 0
    for (uri in found) {
        if (store.addFromFolder(uri)) imported++ else skipped++
    }
    Toast.makeText(context, "Scan complete: $imported imported, $skipped skipped.", Toast.LENGTH_LONG).show()
}

@Composable
fun Library(
    s: Store,
    listState: androidx.compose.foundation.lazy.LazyListState,
    q: String,
    onOpen: (String) -> Unit,
    onContinue: (String) -> Unit,
    onInfo: (String) -> Unit,
    onAddBooks: () -> Unit,
    onChooseFolder: () -> Unit,
    onRescanFolder: () -> Unit,
    onSelectCollection: (String) -> Unit,
    onSelectSeries: (String) -> Unit
) {
    var doomed by remember { mutableStateOf<Book?>(null) }
    var selectedCategory by remember { mutableStateOf("All") }
    var showNewCollection by remember { mutableStateOf(false) }
    var newCollectionName by remember { mutableStateOf("") }
    var showNewSeries by remember { mutableStateOf(false) }
    var newSeriesName by remember { mutableStateOf("") }
    var allBooksSort by remember(s.byName) { mutableStateOf(if (s.byName) "Title A–Z" else "Recently read") }
    var allBooksSortMenu by remember { mutableStateOf(false) }
    var folderOptionsOpen by remember { mutableStateOf(false) }
    var readingStatus by remember { mutableStateOf("All") }
    var libraryLayout by remember { mutableIntStateOf(0) }

    val categories = listOf("All") + s.genres.values.filter { it.isNotBlank() }.distinct().take(6)
    val filteredBooks = s.books.filter { book ->
        (q.isBlank() || book.name.contains(q, true) || s.authors[book.id].orEmpty().contains(q, true) ||
            s.notes.filterKeys { it.startsWith("${book.id}:") }.values.any { it.contains(q, true) }) &&
            (selectedCategory == "All" || s.genres[book.id] == selectedCategory) &&
            (readingStatus == "All" || when (readingStatus) {
                "Unread" -> book.page <= 0 && (s.openedCounts[book.id] ?: 0) == 0
                "In progress" -> book.page > 0 && book.page < book.pages - 1
                "Finished" -> book.pages > 0 && book.page >= book.pages - 1
                else -> true
            })
    }.let { l ->
        when (allBooksSort) {
            "Title A–Z" -> l.sortedBy { it.name.lowercase() }
            "Title Z–A" -> l.sortedByDescending { it.name.lowercase() }
            "Date added" -> l.sortedByDescending { it.added }
            "Oldest added" -> l.sortedBy { it.added }
            "Most progress" -> l.sortedByDescending { it.page.toFloat() / it.pages.coerceAtLeast(1) }
            else -> l.sortedByDescending { it.seen }
        }
    }

    val todaysPick = remember(s.books.toList()) {
        s.books.filter { (s.openedCounts[it.id] ?: 0) > 0 && it.page < it.pages - 1 }
            .maxByOrNull { it.seen } ?: s.books.maxByOrNull { it.seen }
    }
    val colors = MaterialTheme.colorScheme

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 116.dp)
    ) {
        if (q.isBlank()) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Bookshelf",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = if (s.name.isBlank()) "A quiet space for great stories" else "Welcome back, ${s.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = { folderOptionsOpen = true },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = colors.surfaceContainerHigh,
                                contentColor = colors.onSurface
                            )
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = "Scan PDF folder")
                        }
                        Button(
                            onClick = onAddBooks,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add")
                        }
                    }
                }
            }

            item(key = "todaysPick") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(MaterialTheme.shapes.extraLarge)
                        .clickable(enabled = todaysPick != null) { todaysPick?.let { onContinue(it.id) } },
                    shape = MaterialTheme.shapes.extraLarge,
                    color = colors.primaryContainer,
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.14f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (todaysPick != null) "TODAY’S PICK" else "GET STARTED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.4.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.onPrimaryContainer.copy(alpha = 0.72f)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = todaysPick?.name ?: "Make room for a new story",
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.onPrimaryContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (todaysPick == null) {
                                    "Import a PDF to build your personal shelf."
                                } else {
                                    "Page ${todaysPick.page + 1} of ${todaysPick.pages} · Continue where you left off."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Spacer(Modifier.height(14.dp))
                            if (todaysPick != null) {
                                Button(
                                    onClick = { onContinue(todaysPick.id) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primary,
                                        contentColor = colors.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                                ) {
                                    Text("Continue reading")
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                Button(
                                    onClick = onAddBooks,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primary,
                                        contentColor = colors.onPrimary
                                    )
                                ) {
                                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import PDF")
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        if (todaysPick != null) {
                            BookCoverImage(
                                file = s.file(todaysPick.id),
                                cacheKey = todaysPick.id,
                                contentDescription = todaysPick.name,
                                targetWidth = 260,
                                modifier = Modifier
                                    .size(width = 76.dp, height = 110.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        1.dp,
                                        colors.onPrimaryContainer.copy(alpha = 0.14f),
                                        RoundedCornerShape(12.dp)
                                    )
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(width = 76.dp, height = 110.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "myCollections") {
                SectionHeader(
                    title = "Shelves",
                    subtitle = if (s.collections.isEmpty()) "Organize your shelf your way" else null,
                    action = {
                        TextButton(onClick = { showNewCollection = true }) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New")
                        }
                    }
                )
                if (s.collections.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        s.collections.keys.sorted().chunked(2).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { title ->
                                    Surface(
                                        onClick = { onSelectCollection(title) },
                                        modifier = Modifier.weight(1f),
                                        shape = MaterialTheme.shapes.medium,
                                        color = colors.surfaceContainerLow,
                                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.Folder,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    title,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    "${s.collections[title].orEmpty().size} books",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item(key = "bookSeries") {
                SectionHeader(
                    title = "Book series",
                    subtitle = if (s.series.isEmpty()) "Group books in reading order" else null,
                    action = {
                        TextButton(onClick = { showNewSeries = true }) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New")
                        }
                    }
                )
                if (s.series.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        s.series.keys.sorted().forEach { seriesTitle ->
                            val ids = s.series[seriesTitle].orEmpty()
                            val completed = ids.count { id ->
                                s.books.find { it.id == id }?.let { it.pages > 0 && it.page >= it.pages - 1 } == true
                            }
                            Surface(
                                onClick = { onSelectSeries(seriesTitle) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = colors.surfaceContainerLow,
                                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.CollectionsBookmark,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            seriesTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "$completed / ${ids.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                        Icon(
                                            Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    BookProgressBar(
                                        progress = if (ids.isEmpty()) 0f else completed.toFloat() / ids.size,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (categories.size > 1) {
                item(key = "categoryChips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { category ->
                            val selected = selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = { selectedCategory = category },
                                label = { Text(category) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                shape = CircleShape
                            )
                        }
                    }
                }
            }
        }

        if (s.books.isNotEmpty()) {
            item(key = "readingStatusFilters") {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Unread", "In progress", "Finished").forEach { status ->
                        FilterChip(
                            selected = readingStatus == status,
                            onClick = { readingStatus = status },
                            label = { Text(status) },
                            shape = CircleShape
                        )
                    }
                }
            }
            item(key = "allBooksHeader") {
                SectionHeader(
                    title = if (q.isNotBlank()) "Search results" else "All books",
                    subtitle = "${filteredBooks.size} ${if (filteredBooks.size == 1) "book" else "books"}",
                    action = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                          IconButton(onClick = { libraryLayout = 1 - libraryLayout }) {
                              Icon(if (libraryLayout == 0) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                                  if (libraryLayout == 0) "Switch to list view" else "Switch to grid view")
                          }
                          Box {
                            FilledTonalButton(
                                onClick = { allBooksSortMenu = true },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = colors.surfaceContainerHigh,
                                    contentColor = colors.onSurface
                                )
                            ) {
                                Icon(Icons.Rounded.SwapVert, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sort", style = MaterialTheme.typography.labelMedium)
                            }
                            DropdownMenu(
                                expanded = allBooksSortMenu,
                                onDismissRequest = { allBooksSortMenu = false }
                            ) {
                                listOf(
                                    "Recently read",
                                    "Title A–Z",
                                    "Title Z–A",
                                    "Date added",
                                    "Oldest added",
                                    "Most progress"
                                ).forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        trailingIcon = {
                                            if (allBooksSort == option) Icon(Icons.Rounded.Check, null)
                                        },
                                        onClick = { allBooksSort = option; allBooksSortMenu = false }
                                    )
                                }
                            }
                          }
                        }
                    }
                )
            }
        }

        if (s.books.isEmpty()) {
            item(key = "emptyLibrary") {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(colors.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.AutoStories,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                          }
                        Spacer(Modifier.height(14.dp))
                        Text("Your shelf is waiting", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Add a PDF or scan a folder to start building your personal library.",
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else if (filteredBooks.isEmpty()) {
            item(key = "emptyFiltered") {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    shape = MaterialTheme.shapes.large,
                    color = colors.surfaceContainerLow
                ) {
                    Text(
                        text = if (q.isNotBlank()) "No books match “$q”." else "No books in this filter yet.",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(24.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            if (libraryLayout == 0) {
                val rows = filteredBooks.chunked(2)
                items(rows, key = { rowBooks -> "row_${rowBooks.joinToString("_") { it.id }}" }) { rowBooks ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        rowBooks.forEach { b ->
                            BookGridCard(
                                book = b,
                                author = s.authors[b.id]?.takeIf { it.isNotBlank() } ?: "Author not set",
                                genre = s.genres[b.id]?.takeIf { it.isNotBlank() } ?: "PDF",
                                file = s.file(b.id),
                                onClick = { onOpen(b.id) }, onLongClick = { doomed = b }, onInfo = { onInfo(b.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowBooks.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                items(filteredBooks, key = { "list_${it.id}" }) { b ->
                    Surface(
                        onClick = { onOpen(b.id) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        shape = MaterialTheme.shapes.large,
                        color = colors.surfaceContainerLow,
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.32f))
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            BookCoverImage(
                                file = s.file(b.id), cacheKey = b.id, contentDescription = b.name,
                                modifier = Modifier.size(width = 52.dp, height = 74.dp).clip(RoundedCornerShape(8.dp)),
                                targetWidth = 160
                            )
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(b.name, style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(s.authors[b.id]?.takeIf { it.isNotBlank() } ?: "Author not set", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
                                Spacer(Modifier.height(8.dp))
                                BookProgressBar((b.page + 1f) / b.pages.coerceAtLeast(1), Modifier.fillMaxWidth())
                            }
                            IconButton(onClick = { onInfo(b.id) }) { Icon(Icons.Rounded.Info, "Book details") }
                        }
                    }
                }
            }
        }
    }

    if (showNewCollection) {
        AlertDialog(
            onDismissRequest = { showNewCollection = false; newCollectionName = "" },
            icon = { Icon(Icons.Rounded.CreateNewFolder, null) },
            title = { Text("Create collection") },
            text = {
                OutlinedTextField(
                    value = newCollectionName,
                    onValueChange = { newCollectionName = it },
                    label = { Text("Collection name") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newCollectionName.trim()
                        s.createCollection(trimmed)
                        if (trimmed.isNotEmpty()) onSelectCollection(trimmed)
                        showNewCollection = false
                        newCollectionName = ""
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewCollection = false; newCollectionName = "" }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showNewSeries) {
        AlertDialog(
            onDismissRequest = { showNewSeries = false; newSeriesName = "" },
            icon = { Icon(Icons.Rounded.CollectionsBookmark, null) },
            title = { Text("Create book series") },
            text = {
                OutlinedTextField(
                    value = newSeriesName,
                    onValueChange = { newSeriesName = it },
                    label = { Text("Series name") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newSeriesName.trim()
                        s.createSeries(trimmed)
                        if (trimmed.isNotEmpty()) onSelectSeries(trimmed)
                        showNewSeries = false
                        newSeriesName = ""
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewSeries = false; newSeriesName = "" }) {
                    Text("Cancel")
                }
            }
        )
    }

    doomed?.let { b ->
        AlertDialog(
            onDismissRequest = { doomed = null },
            icon = { Icon(Icons.Rounded.DeleteOutline, null, tint = colors.error) },
            title = { Text("Remove “${b.name}”?") },
            text = { Text("This removes the book and reading progress from Bookshelf.") },
            confirmButton = {
                Button(
                    onClick = { s.remove(b); doomed = null },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    )
                ) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { doomed = null }) { Text("Cancel") } }
        )
    }

    if (folderOptionsOpen) {
        AlertDialog(
            onDismissRequest = { folderOptionsOpen = false },
            icon = { Icon(Icons.Rounded.FolderOpen, null) },
            title = { Text("PDF folder scanner") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (s.scanFolderUri == null) "Select a folder to import PDF files into your library."
                        else "Saved folder: ${Uri.parse(s.scanFolderUri!!).lastPathSegment ?: "Library folder"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Include subfolders", Modifier.weight(1f))
                        Switch(
                            checked = s.scanSubfolders,
                            onCheckedChange = { s.scanSubfolders = it; s.save() }
                        )
                    }
                    Text(
                        "Duplicates already imported from this folder are skipped. Removing a book never deletes the original file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        folderOptionsOpen = false
                        if (s.scanFolderUri == null) onChooseFolder() else onRescanFolder()
                    }
                ) { Text(if (s.scanFolderUri == null) "Choose folder" else "Rescan") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        folderOptionsOpen = false
                        if (s.scanFolderUri != null) onChooseFolder()
                    }
                ) { Text(if (s.scanFolderUri == null) "Cancel" else "Change folder") }
            }
        )
    }
}

@Composable
private fun BookGridCard(
    book: Book,
    author: String,
    genre: String,
    file: File,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val progress = (book.page + 1f) / book.pages.coerceAtLeast(1)
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.75f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            ) {
                BookCoverImage(
                    file = file,
                    cacheKey = book.id,
                    contentDescription = book.name,
                    targetWidth = 360,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.48f))))
                )
                Surface(
                    onClick = onInfo,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(32.dp),
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = "Book information",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = book.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif),
                color = colors.onSurface
            )
            Text(
                text = author,
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = genre,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BookProgressBar(progress = progress, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SeriesPage(s: Store, title: String, onBack: () -> Unit, onOpen: (String) -> Unit) {
    BackHandler(onBack = onBack)
    var addBooksOpen by remember(title) { mutableStateOf(false) }
    var arranging by remember(title) { mutableStateOf(false) }
    val ids = s.series[title].orEmpty()
    val books = ids.mapNotNull { id -> s.books.find { it.id == id } }
    val completed = books.count { it.pages > 0 && it.page >= it.pages - 1 }
    val nextBook = books.firstOrNull { it.pages > 0 && it.page < it.pages - 1 }
    val colors = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${books.size} books · $completed completed",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to library")
                    }
                },
                actions = {
                    TextButton(onClick = { arranging = !arranging }, enabled = books.size > 1) {
                        AnimatedContent(targetState = arranging, label = "seriesArrangeToggle") { editMode ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (editMode) Icons.Rounded.Done else Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (editMode) "Done" else "Arrange")
                            }
                        }
                    }
                    FilledTonalButton(
                        onClick = { addBooksOpen = true },
                        modifier = Modifier.padding(end = 8.dp),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        },
        containerColor = colors.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            BookProgressBar(
                progress = if (books.isEmpty()) 0f else completed.toFloat() / books.size,
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
            )
            if (nextBook != null) {
                Surface(
                    onClick = { onOpen(nextBook.id) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    shape = MaterialTheme.shapes.large,
                    color = colors.primaryContainer
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "READ NEXT",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = colors.onPrimaryContainer.copy(alpha = 0.72f)
                            )
                            Text(
                                nextBook.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
                                color = colors.onPrimaryContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Book ${books.indexOf(nextBook) + 1} of ${books.size} · Page ${nextBook.page + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.onPrimaryContainer)
                    }
                }
            }
            if (books.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Add books from your library to set their reading order.",
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(books.size, key = { books[it].id }) { index ->
                        val book = books[index]
                        Surface(
                            onClick = { if (!arranging) onOpen(book.id) },
                            modifier = Modifier.animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                            shape = MaterialTheme.shapes.large,
                            color = colors.surfaceContainerLow,
                            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(colors.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${index + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.onSecondaryContainer
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                BookCoverImage(
                                    file = s.file(book.id),
                                    cacheKey = book.id,
                                    contentDescription = "Cover of ${book.name}",
                                    targetWidth = 170,
                                    modifier = Modifier.size(width = 50.dp, height = 72.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        book.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        when {
                                            book.pages > 0 && book.page >= book.pages - 1 -> "Finished"
                                            book.page > 0 -> "In progress · ${((book.page + 1f) / book.pages.coerceAtLeast(1) * 100).toInt()}%"
                                            else -> "Not started"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    BookProgressBar(
                                        progress = if (book.pages <= 0) 0f else (book.page + 1f) / book.pages,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (arranging) {
                                    AnimatedVisibility(
                                        visible = arranging,
                                        enter = fadeIn(tween(160)) + expandHorizontally(tween(220)),
                                        exit = fadeOut(tween(120)) + shrinkHorizontally(tween(180))
                                    ) {
                                      Column {
                                        IconButton(onClick = { s.moveSeriesBook(title, index, index - 1) }, enabled = index > 0) {
                                            Icon(Icons.Rounded.KeyboardArrowUp, "Move up")
                                        }
                                        IconButton(onClick = { s.moveSeriesBook(title, index, index + 1) }, enabled = index < books.lastIndex) {
                                            Icon(Icons.Rounded.KeyboardArrowDown, "Move down")
                                        }
                                        IconButton(onClick = { s.removeBookFromSeries(title, book.id) }) {
                                            Icon(Icons.Rounded.Close, "Remove from series", tint = colors.error)
                                        }
                                      }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (addBooksOpen) {
        AlertDialog(
            onDismissRequest = { addBooksOpen = false },
            title = { Text("Add books to $title") },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    s.books.filter { it.id !in ids }.forEach { book ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { s.addBookToSeries(title, book.id) }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(book.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (s.books.all { it.id in ids }) {
                        Text("All library books are already in this series.")
                    }
                }
            },
            confirmButton = { Button(onClick = { addBooksOpen = false }) { Text("Done") } }
        )
    }
}

@Composable
fun CollectionPage(
    s: Store,
    title: String,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var sort by remember(title) { mutableStateOf("Date added") }
    var sortMenu by remember { mutableStateOf(false) }
    var shelfMenu by remember { mutableStateOf(false) }
    var editingName by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var newTitle by remember(title) { mutableStateOf(title) }
    val books = s.books.filter { it.id in s.collections[title].orEmpty() }.let { items ->
        when (sort) {
            "Name" -> items.sortedBy { it.name.lowercase() }
            "Most recent read" -> items.sortedByDescending { it.seen }
            else -> items.sortedByDescending { it.added }
        }
    }
    val colors = MaterialTheme.colorScheme

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${books.size} ${if (books.size == 1) "book" else "books"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to library")
                    }
                },
                actions = {
                    IconButton(onClick = { shelfMenu = true }) { Icon(Icons.Rounded.MoreVert, "Shelf options") }
                    DropdownMenu(expanded = shelfMenu, onDismissRequest = { shelfMenu = false }) {
                        DropdownMenuItem(text = { Text("Rename shelf") }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { shelfMenu = false; editingName = true })
                        DropdownMenuItem(text = { Text("Delete shelf") }, leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) }, onClick = { shelfMenu = false; deleting = true })
                    }
                    Box(Modifier.padding(end = 8.dp)) {
                        FilledTonalButton(onClick = { sortMenu = true }, shape = CircleShape) {
                            Icon(Icons.Rounded.SwapVert, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(sort, style = MaterialTheme.typography.labelMedium)
                        }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            listOf("Name", "Date added", "Most recent read").forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    leadingIcon = { if (sort == option) Icon(Icons.Rounded.Check, null) },
                                    onClick = { sort = option; sortMenu = false }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        },
        containerColor = colors.background
    ) { padding ->
        if (books.isEmpty()) {
            Box(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "This shelf is empty. Open a book’s details and add it to this shelf to get started.",
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val rows = books.chunked(2)
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(rows.size, key = { "col_row_$it" }) { idx ->
                    val rowBooks = rows[idx]
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        rowBooks.forEach { book ->
                            Column(Modifier.weight(1f)) {
                                BookGridCard(
                                    book = book,
                                    author = s.authors[book.id]?.takeIf { it.isNotBlank() } ?: "Author not set",
                                    genre = s.genres[book.id]?.takeIf { it.isNotBlank() } ?: "PDF",
                                    file = s.file(book.id),
                                    onClick = { onOpen(book.id) },
                                    onLongClick = {},
                                    onInfo = { onOpen(book.id) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TextButton(
                                    onClick = {
                                        onRemove(book.id)
                                        scope.launch {
                                            if (snackbarHostState.showSnackbar("Removed from shelf", "Undo") == SnackbarResult.ActionPerformed) {
                                                s.setBookInCollection(title, book.id, true)
                                            }
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.RemoveCircleOutline,
                                        null,
                                        modifier = Modifier.size(16.dp),
                                        tint = colors.error
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Remove", style = MaterialTheme.typography.labelSmall, color = colors.error)
                                }
                            }
                        }
                        if (rowBooks.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
    if (editingName) AlertDialog(
        onDismissRequest = { editingName = false }, title = { Text("Rename shelf") },
        text = { OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("Shelf name") }, singleLine = true) },
        confirmButton = { TextButton(onClick = { s.renameCollection(title, newTitle); editingName = false; onBack() }) { Text("Save") } },
        dismissButton = { TextButton(onClick = { editingName = false }) { Text("Cancel") } }
    )
    if (deleting) AlertDialog(
        onDismissRequest = { deleting = false }, title = { Text("Delete shelf?") },
        text = { Text("Books on this shelf will stay in your library.") },
        confirmButton = { TextButton(onClick = { s.deleteCollection(title); deleting = false; onBack() }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancel") } }
    )
}

@Composable
fun WritingWorkspace(
    s: Store,
    onEditorVisibility: (Boolean) -> Unit,
    onExportDocx: (WritingProject) -> Unit,
    onExportPdf: (WritingProject) -> Unit
) {
    var selectedProjectId by remember { mutableStateOf<String?>(null) }
    var selectedChapterId by remember { mutableStateOf<String?>(null) }
    var createProjectOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val project = s.writingProjects.firstOrNull { it.id == selectedProjectId }
    val chapter = selectedChapterId?.let(s::loadWritingChapter)
    val importMimeTypes = remember {
        arrayOf(
            "text/plain",
            "text/markdown",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/octet-stream"
        )
    }
    val importBookLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { readImportedWritingDocument(context, uri) }
                    .onSuccess { doc ->
                        val projectId = s.createWritingProject(doc.title)
                        val createdProject = s.writingProjects.firstOrNull { it.id == projectId }
                        val firstChapterId = createdProject?.chapterIds?.firstOrNull()
                        doc.chapters.forEachIndexed { index, (chapterTitle, chapterBody) ->
                            val targetId = if (index == 0 && firstChapterId != null) firstChapterId
                            else s.addWritingChapter(projectId)
                            if (targetId != null) {
                                s.saveWritingChapter(targetId, chapterTitle, chapterBody)
                            }
                        }
                        selectedProjectId = projectId
                        selectedChapterId = if (doc.chapters.size == 1) firstChapterId else null
                        Toast.makeText(context, "Imported ‘${doc.title}’", Toast.LENGTH_SHORT).show()
                    }
                    .onFailure {
                        Toast.makeText(context, "Could not import file. Try a .txt, .md, or .docx file.", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }
    val importChapterLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val activeProject = s.writingProjects.firstOrNull { it.id == selectedProjectId }
        if (uri != null && activeProject != null) {
            scope.launch {
                runCatching { readImportedWritingDocument(context, uri) }
                    .onSuccess { doc ->
                        var firstCreatedId: String? = null
                        doc.chapters.forEach { (chapterTitle, chapterBody) ->
                            val chapterId = s.addWritingChapter(activeProject.id)
                            if (chapterId != null) {
                                if (firstCreatedId == null) firstCreatedId = chapterId
                                s.saveWritingChapter(chapterId, chapterTitle, chapterBody)
                            }
                        }
                        selectedChapterId = if (doc.chapters.size == 1) firstCreatedId else null
                        val count = doc.chapters.size
                        Toast.makeText(
                            context,
                            if (count == 1) "Imported chapter ‘${doc.chapters.first().first}’"
                            else "Imported $count chapters",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .onFailure {
                        Toast.makeText(context, "Could not import file. Try a .txt, .md, or .docx file.", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    LaunchedEffect(selectedChapterId) { onEditorVisibility(selectedChapterId != null) }
    BackHandler(enabled = chapter != null) { selectedChapterId = null }

    if (chapter != null && project != null) {
        WritingChapterEditor(
            s = s,
            chapter = chapter,
            projectChapters = project.chapterIds.mapNotNull(s::loadWritingChapter),
            onBack = { selectedChapterId = null },
            onSelectChapter = { selectedChapterId = it },
            onProjectTitle = project.title
        )
        return
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 104.dp)) {
        if (project == null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Write", style = MaterialTheme.typography.headlineLarge, color = colors.onSurface)
                    Text("Your book projects", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                OutlinedButton(onClick = { importBookLauncher.launch(importMimeTypes) }, shape = CircleShape) {
                    Icon(Icons.Rounded.FileOpen, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(5.dp)); Text("Import")
                }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { createProjectOpen = true }, shape = CircleShape) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("New book")
                }
            }
            Spacer(Modifier.height(12.dp))
            if (s.writingProjects.isEmpty()) {
                Surface(Modifier.fillMaxWidth().weight(1f), shape = MaterialTheme.shapes.extraLarge, color = colors.surfaceContainerLow) {
                    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Rounded.EditNote, null, tint = colors.primary, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Start your first book", style = MaterialTheme.typography.titleLarge)
                        Text("Create a project, add chapters, and write at your own pace.", color = colors.onSurfaceVariant, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    s.writingProjects.forEach { item ->
                        Surface(
                            onClick = { selectedProjectId = item.id },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = colors.surfaceContainerLow,
                            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(14.dp), color = colors.primaryContainer) {
                                    Icon(Icons.Rounded.MenuBook, null, tint = colors.onPrimaryContainer, modifier = Modifier.padding(12.dp).size(24.dp))
                                }
                                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text("${item.chapterIds.size} ${if (item.chapterIds.size == 1) "chapter" else "chapters"} · ${s.writingWordCount(item.id)} words · Updated ${SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(item.updated))}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                    if (item.wordGoal > 0) {
                                        val progress = (s.writingWordCount(item.id).toFloat() / item.wordGoal).coerceIn(0f, 1f)
                                        Spacer(Modifier.height(7.dp))
                                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), trackColor = colors.surfaceVariant)
                                        Text("${(progress * 100).toInt()}% of ${item.wordGoal} words", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                                    }
                                }
                                Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        } else {
            var exportMenu by remember(project.id) { mutableStateOf(false) }
            var renameOpen by remember(project.id) { mutableStateOf(false) }
            var deleteProjectOpen by remember(project.id) { mutableStateOf(false) }
            var wordGoalOpen by remember(project.id) { mutableStateOf(false) }
            var arrangeChapters by remember(project.id) { mutableStateOf(false) }
            var goalDraft by remember(project.id) { mutableStateOf(project.wordGoal.takeIf { it > 0 }?.toString().orEmpty()) }
            var draftTitle by remember(project.id) { mutableStateOf(project.title) }
            var deleteChapterId by remember(project.id) { mutableStateOf<String?>(null) }
            val projectWordCount = s.writingWordCount(project.id)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selectedProjectId = null }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to writing projects") }
                Column(Modifier.weight(1f)) {
                    Text(project.title, style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${project.chapterIds.size} chapters", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                Box {
                    IconButton(onClick = { exportMenu = true }) { Icon(Icons.Rounded.IosShare, "Export manuscript") }
                    DropdownMenu(expanded = exportMenu, onDismissRequest = { exportMenu = false }) {
                        DropdownMenuItem(text = { Text("Export as DOCX") }, leadingIcon = { Icon(Icons.Rounded.Description, null) }, onClick = { exportMenu = false; onExportDocx(project) })
                        DropdownMenuItem(text = { Text("Export as PDF") }, leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, null) }, onClick = { exportMenu = false; onExportPdf(project) })
                    }
                }
                Box {
                    var menuOpen by remember(project.id) { mutableStateOf(false) }
                    IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreVert, "Book project options") }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text("Import chapter") }, leadingIcon = { Icon(Icons.Rounded.FileOpen, null) }, onClick = { menuOpen = false; importChapterLauncher.launch(importMimeTypes) })
                        DropdownMenuItem(text = { Text("Rename book") }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { menuOpen = false; renameOpen = true })
                    DropdownMenuItem(text = { Text(if (project.wordGoal > 0) "Change word goal" else "Set word goal") }, leadingIcon = { Icon(Icons.Rounded.Flag, null) }, onClick = { menuOpen = false; wordGoalOpen = true })
                    if (project.wordGoal > 0) DropdownMenuItem(text = { Text("Remove word goal") }, leadingIcon = { Icon(Icons.Rounded.Close, null) }, onClick = { menuOpen = false; s.setWritingWordGoal(project.id, 0) })
                        DropdownMenuItem(text = { Text("Delete book") }, leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) }, onClick = { menuOpen = false; deleteProjectOpen = true })
                    }
                }
            }
            if (project.wordGoal > 0) {
                val progress = (projectWordCount.toFloat() / project.wordGoal).coerceIn(0f, 1f)
                Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = colors.primaryContainer.copy(alpha = 0.5f)) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Manuscript progress", style = MaterialTheme.typography.labelMedium)
                            Text("$projectWordCount / ${project.wordGoal} words", style = MaterialTheme.typography.labelMedium, color = colors.primary)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), trackColor = colors.surface.copy(alpha = 0.7f))
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { s.addWritingChapter(project.id)?.let { selectedChapterId = it } }, modifier = Modifier.weight(1f), shape = CircleShape) {
                    Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("Add chapter")
                }
                OutlinedButton(onClick = { arrangeChapters = !arrangeChapters }, shape = CircleShape) {
                    Icon(if (arrangeChapters) Icons.Rounded.Check else Icons.Rounded.SwapVert, null)
                    Spacer(Modifier.width(5.dp)); Text(if (arrangeChapters) "Done" else "Arrange")
                }
            }
            Spacer(Modifier.height(12.dp))
            if (project.chapterIds.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text("No chapters yet. Add one to begin writing.", color = colors.onSurfaceVariant) }
            } else {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    project.chapterIds.forEachIndexed { index, chapterId ->
                        val chapterTitle = s.writingChapterTitle(chapterId)
                        Surface(
                            onClick = { selectedChapterId = chapterId },
                            modifier = Modifier.fillMaxWidth().animateContentSize(),
                            shape = MaterialTheme.shapes.large,
                            color = colors.surfaceContainerLow,
                            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.3f))
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${index + 1}", modifier = Modifier.width(28.dp), color = colors.primary, style = MaterialTheme.typography.titleMedium)
                                Column(Modifier.weight(1f)) {
                                    Text(chapterTitle, style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val synopsis = remember(chapterId, project.updated) { s.loadWritingChapterNotes(chapterId).replace(Regex("\\s+"), " ").trim() }
                                    if (synopsis.isNotBlank()) {
                                        Text("Note: $synopsis", style = MaterialTheme.typography.labelSmall, color = colors.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    val preview = s.writingChapterPreview(chapterId)
                                    Text(preview.ifBlank { "Tap to write" }, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                if (arrangeChapters) {
                                    IconButton(onClick = { s.moveWritingChapter(project.id, index, index - 1) }, enabled = index > 0) { Icon(Icons.Rounded.KeyboardArrowUp, "Move chapter up") }
                                    IconButton(onClick = { s.moveWritingChapter(project.id, index, index + 1) }, enabled = index < project.chapterIds.lastIndex) { Icon(Icons.Rounded.KeyboardArrowDown, "Move chapter down") }
                                    IconButton(onClick = { deleteChapterId = chapterId }) { Icon(Icons.Rounded.DeleteOutline, "Delete chapter", tint = colors.error) }
                                }
                            }
                        }
                    }
                }
            }
            if (renameOpen) AlertDialog(
                onDismissRequest = { renameOpen = false }, title = { Text("Rename book") },
                text = { OutlinedTextField(draftTitle, { draftTitle = it }, label = { Text("Book title") }, singleLine = true) },
                confirmButton = { Button(onClick = { s.renameWritingProject(project.id, draftTitle); renameOpen = false }) { Text("Save") } },
                dismissButton = { TextButton(onClick = { renameOpen = false }) { Text("Cancel") } }
            )
            if (wordGoalOpen) AlertDialog(
                onDismissRequest = { wordGoalOpen = false }, title = { Text("Set a manuscript word goal") },
                text = { OutlinedTextField(goalDraft, { goalDraft = it.filter(Char::isDigit).take(7) }, label = { Text("Target words") }, placeholder = { Text("For example, 50000") }, singleLine = true) },
                confirmButton = { Button(onClick = { s.setWritingWordGoal(project.id, goalDraft.toIntOrNull() ?: 0); wordGoalOpen = false }) { Text("Save goal") } },
                dismissButton = { TextButton(onClick = { wordGoalOpen = false }) { Text("Cancel") } }
            )
            if (deleteProjectOpen) AlertDialog(
                onDismissRequest = { deleteProjectOpen = false }, title = { Text("Delete this book project?") },
                text = { Text("Its chapters and writing will be permanently removed.") },
                confirmButton = { Button(onClick = { s.deleteWritingProject(project.id); selectedProjectId = null; deleteProjectOpen = false }, colors = ButtonDefaults.buttonColors(containerColor = colors.error)) { Text("Delete") } },
                dismissButton = { TextButton(onClick = { deleteProjectOpen = false }) { Text("Cancel") } }
            )
            deleteChapterId?.let { id ->
                AlertDialog(
                    onDismissRequest = { deleteChapterId = null }, title = { Text("Delete chapter?") },
                    text = { Text("This permanently removes the chapter text.") },
                    confirmButton = { Button(onClick = { s.deleteWritingChapter(project.id, id); deleteChapterId = null }, colors = ButtonDefaults.buttonColors(containerColor = colors.error)) { Text("Delete") } },
                    dismissButton = { TextButton(onClick = { deleteChapterId = null }) { Text("Cancel") } }
                )
            }
        }
    }

    if (createProjectOpen) {
        var draft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { createProjectOpen = false }, icon = { Icon(Icons.Rounded.MenuBook, null) }, title = { Text("New book project") },
            text = { OutlinedTextField(draft, { draft = it }, label = { Text("Book title") }, placeholder = { Text("Untitled book") }, singleLine = true) },
            confirmButton = { Button(onClick = { selectedProjectId = s.createWritingProject(draft); createProjectOpen = false }) { Text("Create") } },
            dismissButton = { TextButton(onClick = { createProjectOpen = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun WritingChapterEditor(s: Store, chapter: WritingChapter, projectChapters: List<WritingChapter>, onBack: () -> Unit, onSelectChapter: (String) -> Unit, onProjectTitle: String) {
    var title by remember(chapter.id) { mutableStateOf(chapter.title) }
    val initialDoc = remember(chapter.id) { parseMarkdownToNativeDoc(chapter.body) }
    var bodyValue by remember(chapter.id) { mutableStateOf(TextFieldValue(initialDoc.plainText)) }
    var charMasks by remember(chapter.id) { mutableStateOf(initialDoc.charMasks) }
    var typingMask by remember(chapter.id) { mutableIntStateOf(0) }
    var styleVersion by remember(chapter.id) { mutableIntStateOf(0) }
    val body = bodyValue.text
    val markdownBody = remember(body, styleVersion) { serializeNativeDocToMarkdown(body, charMasks) }
    var saveState by remember(chapter.id) { mutableStateOf("Saved on this device") }
    var textSize by remember(chapter.id) { mutableFloatStateOf(18f) }
    var focusMode by remember(chapter.id) { mutableStateOf(false) }
    var readingMode by remember(chapter.id) { mutableStateOf(false) }
    var findReplaceOpen by remember(chapter.id) { mutableStateOf(false) }
    var historyOpen by remember(chapter.id) { mutableStateOf(false) }
    var notesOpen by remember(chapter.id) { mutableStateOf(false) }
    var chapterNotes by remember(chapter.id) { mutableStateOf(s.loadWritingChapterNotes(chapter.id)) }
    var notesDraft by remember(chapter.id) { mutableStateOf(chapterNotes) }
    var insertMenuOpen by remember(chapter.id) { mutableStateOf(false) }
    var headingMenuOpen by remember(chapter.id) { mutableStateOf(false) }
    var fontMenuOpen by remember(chapter.id) { mutableStateOf(false) }
    var alignMenuOpen by remember(chapter.id) { mutableStateOf(false) }
    var chapterMenuOpen by remember(chapter.id) { mutableStateOf(false) }
    val activeFontFamily = writingFontFamily(s.writingFont)
    val activeTextAlign = writingTextAlign(s.writingAlign)
    var revisionList by remember(chapter.id) { mutableStateOf(emptyList<WritingRevision>()) }
    var restorePending by remember(chapter.id) { mutableStateOf<WritingRevision?>(null) }
    var findText by remember(chapter.id) { mutableStateOf("") }
    var replaceText by remember(chapter.id) { mutableStateOf("") }
    var findMatchCase by remember(chapter.id) { mutableStateOf(false) }
    var findWholeWord by remember(chapter.id) { mutableStateOf(false) }
    var undoStack by remember(chapter.id) { mutableStateOf(emptyList<Triple<String, IntArray, TextRange>>()) }
    var redoStack by remember(chapter.id) { mutableStateOf(emptyList<Triple<String, IntArray, TextRange>>()) }
    var lastUndoPushAt by remember(chapter.id) { mutableLongStateOf(0L) }
    val editorFocus = remember(chapter.id) { FocusRequester() }
    val editorScroll = rememberScrollState()
    LaunchedEffect(chapter.id) { editorScroll.scrollTo(0) }
    val scope = rememberCoroutineScope()
    var lastCheckpointAt by remember(chapter.id) { mutableLongStateOf(0L) }
    val latestTitle by rememberUpdatedState(title)
    val latestMarkdownBody by rememberUpdatedState(markdownBody)
    val colors = MaterialTheme.colorScheme
    val quoteColor = colors.onSurfaceVariant
    val nativeTransformation = remember(quoteColor) {
        NativeSpanVisualTransformation(masksProvider = { charMasks }, quoteColor = quoteColor)
    }
    fun recordUndoSnapshot(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (force || undoStack.isEmpty() || now - lastUndoPushAt >= 650L) {
            undoStack = (undoStack + Triple(body, charMasks.copyOf(), bodyValue.selection)).takeLast(40)
            lastUndoPushAt = now
        }
        redoStack = emptyList()
    }
    val activeStyleFlags by remember(bodyValue, styleVersion) {
        derivedStateOf {
            val sel = bodyValue.selection
            val activeInline = if (sel.collapsed) {
                typingMask and RT_INLINE_MASK
            } else {
                var mask = RT_INLINE_MASK
                for (i in sel.min.coerceAtLeast(0) until sel.max.coerceAtMost(charMasks.size)) {
                    mask = mask and charMasks[i]
                }
                mask
            }
            val cursor = sel.min.coerceIn(0, body.length)
            val lineStart = body.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (cursor == 0 || it < 0) 0 else it + 1 }
            val lineEnd = body.indexOf('\n', cursor).let { if (it < 0) body.length else it }
            var blockMask = 0
            for (i in lineStart until lineEnd) {
                val bm = charMasks.getOrElse(i) { 0 } and RT_BLOCK_MASK
                if (bm != 0) { blockMask = bm; break }
            }
            val blockType = when {
                (blockMask and RT_H1) != 0 -> "h1"
                (blockMask and RT_H2) != 0 -> "h2"
                (blockMask and RT_H3) != 0 -> "h3"
                (blockMask and RT_QUOTE) != 0 -> "quote"
                else -> "body"
            }
            blockType to activeInline
        }
    }
    val activeBlockType = activeStyleFlags.first
    val activeInlineMask = activeStyleFlags.second
    val context = LocalContext.current
    val previewChapters = remember(projectChapters, chapter.id, title, markdownBody, readingMode) {
        if (!readingMode) emptyList()
        else projectChapters.map { if (it.id == chapter.id) it.copy(title = title, body = markdownBody) else it }
    }
    val searchMatches = remember(body, findText, findMatchCase, findWholeWord, findReplaceOpen) {
        if (!findReplaceOpen) emptyList()
        else findAllSearchMatches(body, findText, findMatchCase, findWholeWord)
    }
    val editorStats by remember(body) {
        derivedStateOf {
            var words = 0
            var inWord = false
            for (ch in body) {
                if (ch.isWhitespace()) {
                    inWord = false
                } else if (!inWord) {
                    inWord = true
                    words++
                }
            }
            val chars = body.length
            val mins = if (words > 0) (words / 200f).toInt().coerceAtLeast(1) else 0
            Triple(words, chars, mins)
        }
    }

    fun findNext(query: String = findText) {
        val matches = findAllSearchMatches(body, query, findMatchCase, findWholeWord)
        if (matches.isEmpty()) return
        val startFrom = bodyValue.selection.end.coerceAtMost(body.length)
        val match = matches.firstOrNull { it.first >= startFrom } ?: matches.first()
        bodyValue = bodyValue.copy(selection = TextRange(match.first, match.last + 1))
        editorFocus.requestFocus()
    }

    fun findPrevious(query: String = findText) {
        val matches = findAllSearchMatches(body, query, findMatchCase, findWholeWord)
        if (matches.isEmpty()) return
        val before = bodyValue.selection.start.coerceAtLeast(0)
        val match = matches.lastOrNull { it.first < before } ?: matches.last()
        bodyValue = bodyValue.copy(selection = TextRange(match.first, match.last + 1))
        editorFocus.requestFocus()
    }

    fun replaceNext() {
        val matches = findAllSearchMatches(body, findText, findMatchCase, findWholeWord)
        if (matches.isEmpty()) return
        val selection = bodyValue.selection
        val match = matches.firstOrNull { it.first == selection.min && it.last + 1 == selection.max }
            ?: matches.firstOrNull { it.first >= selection.end }
            ?: matches.first()
        val updated = body.replaceRange(match.first, match.last + 1, replaceText)
        recordUndoSnapshot(force = true)
        charMasks = adjustCharMasksForEdit(body, charMasks, updated, typingMask)
        bodyValue = TextFieldValue(updated, TextRange(match.first + replaceText.length))
        styleVersion++
    }

    fun replaceAllMatches(): Int {
        val matches = findAllSearchMatches(body, findText, findMatchCase, findWholeWord)
        if (matches.isEmpty()) return 0
        var updated = body
        var updatedMasks = charMasks
        matches.asReversed().forEach { range ->
            val next = updated.replaceRange(range.first, range.last + 1, replaceText)
            updatedMasks = adjustCharMasksForEdit(updated, updatedMasks, next, updatedMasks.getOrElse(range.first) { 0 })
            updated = next
        }
        recordUndoSnapshot(force = true)
        charMasks = updatedMasks
        bodyValue = TextFieldValue(updated, TextRange(updated.length.coerceAtMost(bodyValue.selection.start)))
        styleVersion++
        return matches.size
    }

    fun insertText(text: String) {
        val selection = bodyValue.selection
        val updated = body.replaceRange(selection.min, selection.max, text)
        recordUndoSnapshot(force = true)
        charMasks = adjustCharMasksForEdit(body, charMasks, updated, typingMask)
        val cursor = selection.min + text.length
        bodyValue = TextFieldValue(updated, TextRange(cursor))
        styleVersion++
        editorFocus.requestFocus()
    }

    fun insertList(numbered: Boolean) {
        val selection = bodyValue.selection
        val selected = body.substring(selection.min, selection.max)
        val lines = selected.split('\n').filter { it.isNotBlank() }
        val replacement = if (lines.isEmpty()) {
            if (numbered) "1. " else "• "
        } else {
            lines.mapIndexed { index, line ->
                val cleaned = line.trimStart().removePrefix("• ").removePrefix("- ").replace(Regex("^\\d+\\.\\s*"), "")
                if (numbered) "${index + 1}. $cleaned" else "• $cleaned"
            }.joinToString("\n")
        }
        insertText(replacement)
    }

    fun insertQuote() {
        val selection = bodyValue.selection
        val selected = body.substring(selection.min, selection.max)
        if (selected.isBlank()) insertText("“”")
        else insertText("“${selected.trim()}”")
    }

    fun toggleBlockStyle(blockBit: Int) {
        val selection = bodyValue.selection
        val lineStart = body.lastIndexOf('\n', (selection.min - 1).coerceAtLeast(0)).let { if (selection.min == 0 || it < 0) 0 else it + 1 }
        val lineEnd = body.indexOf('\n', selection.max).let { if (it < 0) body.length else it }
        recordUndoSnapshot(force = true)
        val nextMasks = charMasks.copyOf()
        val hasBit = blockBit != 0 && (lineStart until lineEnd).any { (nextMasks.getOrElse(it) { 0 } and blockBit) != 0 }
        val targetBit = if (hasBit) 0 else blockBit
        for (i in lineStart until lineEnd.coerceAtMost(nextMasks.size)) {
            if (body[i] != '\n') {
                nextMasks[i] = (nextMasks[i] and RT_BLOCK_MASK.inv()) or targetBit
            }
        }
        charMasks = nextMasks
        styleVersion++
        editorFocus.requestFocus()
    }

    fun toggleInlineStyle(bit: Int) {
        val selection = bodyValue.selection
        if (selection.collapsed) {
            typingMask = typingMask xor bit
            editorFocus.requestFocus()
            return
        }
        val start = selection.min.coerceAtLeast(0)
        val end = selection.max.coerceAtMost(charMasks.size)
        if (start >= end) return
        recordUndoSnapshot(force = true)
        val nextMasks = charMasks.copyOf()
        val allHave = (start until end).all { (nextMasks[it] and bit) != 0 }
        for (i in start until end) {
            nextMasks[i] = if (allHave) nextMasks[i] and bit.inv() else nextMasks[i] or bit
        }
        charMasks = nextMasks
        styleVersion++
        editorFocus.requestFocus()
    }

    val currentChapterIndex = projectChapters.indexOfFirst { it.id == chapter.id }.coerceAtLeast(0)

    LaunchedEffect(chapter.id, title, markdownBody) {
        delay(650)
        if (saveState != "Saved on this device" && saveState != "Save failed") saveState = "Saving…"
        try {
            withContext(Dispatchers.IO) { s.saveWritingChapter(chapter.id, title, markdownBody) }
            saveState = "Saved on this device"
            if (lastCheckpointAt > 0L && System.currentTimeMillis() - lastCheckpointAt >= 5 * 60 * 1000L) {
                withContext(Dispatchers.IO) { s.createWritingCheckpoint(chapter.id, title, markdownBody) }
                lastCheckpointAt = System.currentTimeMillis()
            }
        } catch (_: Exception) { saveState = "Save failed" }
    }
    LaunchedEffect(chapter.id) {
        withContext(Dispatchers.IO) { s.createWritingCheckpoint(chapter.id, chapter.title, chapter.body) }
        lastCheckpointAt = System.currentTimeMillis()
    }
    DisposableEffect(chapter.id) {
        onDispose { s.saveWritingChapter(chapter.id, latestTitle, latestMarkdownBody) }
    }
    LaunchedEffect(findReplaceOpen) {
        if (!findReplaceOpen && !readingMode && bodyValue.selection.length > 0) editorFocus.requestFocus()
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to chapters") }
            Column(Modifier.weight(1f)) {
                if (!focusMode) Text(onProjectTitle, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (readingMode) "Reading mode" else if (focusMode) "Focus mode · $saveState" else saveState, style = MaterialTheme.typography.labelSmall, color = if (saveState == "Save failed") colors.error else colors.primary)
            }
            if (!readingMode) IconButton(onClick = { notesDraft = chapterNotes; notesOpen = true }) {
                Icon(Icons.AutoMirrored.Rounded.StickyNote2, "Chapter notes", tint = if (chapterNotes.isNotBlank()) colors.primary else colors.onSurfaceVariant)
            }
            if (!readingMode) TextButton(onClick = { focusMode = !focusMode }) { Icon(if (focusMode) Icons.Rounded.Visibility else Icons.Rounded.CenterFocusStrong, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(if (focusMode) "Exit focus" else "Focus") }
            TextButton(onClick = { readingMode = !readingMode }) { Icon(if (readingMode) Icons.Rounded.Edit else Icons.Rounded.MenuBook, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(if (readingMode) "Edit" else "Read") }
        }
        if (readingMode) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 20.dp)) {
                Text(onProjectTitle, style = MaterialTheme.typography.labelLarge, color = colors.primary)
                Spacer(Modifier.height(10.dp))
                previewChapters.forEachIndexed { index, item ->
                    Text(item.title, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Serif), color = colors.onSurface)
                    Spacer(Modifier.height(14.dp))
                    val readText = item.body.ifBlank { "This chapter is empty." }
                    val readLines = readText.split('\n')
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        readLines.forEach { rawLine ->
                            if (rawLine.isBlank()) {
                                Spacer(Modifier.height(6.dp))
                            } else {
                                val block = parseRichBlockLine(rawLine)
                                val baseFont = if (s.writingFont == 0) FontFamily.Serif else activeFontFamily
                                when (block.type) {
                                    "h1" -> Text(
                                        buildRichReadingAnnotatedString(block.content),
                                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = (textSize * 1.45f).sp, lineHeight = (textSize * 1.75f).sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, textAlign = activeTextAlign),
                                        color = colors.onSurface
                                    )
                                    "h2" -> Text(
                                        buildRichReadingAnnotatedString(block.content),
                                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                        style = MaterialTheme.typography.titleLarge.copy(fontSize = (textSize * 1.28f).sp, lineHeight = (textSize * 1.6f).sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, textAlign = activeTextAlign),
                                        color = colors.onSurface
                                    )
                                    "h3" -> Text(
                                        buildRichReadingAnnotatedString(block.content),
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = (textSize * 1.14f).sp, lineHeight = (textSize * 1.5f).sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif, textAlign = activeTextAlign),
                                        color = colors.onSurface
                                    )
                                    "quote" -> Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                                        Box(Modifier.width(3.dp).heightIn(min = (textSize * 1.5f).dp).clip(CircleShape).background(colors.primary.copy(alpha = 0.7f)))
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            buildRichReadingAnnotatedString(block.content),
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = textSize.sp, lineHeight = (textSize * 1.65f).sp, fontStyle = FontStyle.Italic, fontFamily = baseFont, textAlign = activeTextAlign),
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                    else -> Text(
                                        buildRichReadingAnnotatedString(block.content),
                                        modifier = Modifier.fillMaxWidth(),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = textSize.sp, lineHeight = (textSize * 1.65f).sp, fontFamily = baseFont, textAlign = activeTextAlign),
                                        color = colors.onSurface
                                    )
                                }
                            }
                        }
                    }
                    if (index < previewChapters.lastIndex) Spacer(Modifier.height(42.dp))
                }
            }
        } else {
        // Clean Google Docs-style scrollable sheet with title + body flowing together
        Surface(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = if (focusMode) 8.dp else 12.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.surface
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(editorScroll)
                    .padding(horizontal = if (focusMode) 22.dp else 18.dp, vertical = 18.dp)
            ) {
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(colors.primary),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth()) {
                            if (title.isEmpty()) Text("Chapter title", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Serif, color = colors.onSurfaceVariant.copy(alpha = 0.55f)))
                            inner()
                        }
                    }
                )
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = colors.outlineVariant.copy(alpha = 0.45f))
                BasicTextField(
                    value = bodyValue,
                    onValueChange = { value ->
                        if (value.text != body) {
                            recordUndoSnapshot(force = false)
                            charMasks = adjustCharMasksForEdit(body, charMasks, value.text, typingMask)
                            styleVersion++
                        } else if (value.selection != bodyValue.selection && value.selection.collapsed) {
                            val idx = (value.selection.min - 1).coerceIn(0, (charMasks.size - 1).coerceAtLeast(0))
                            typingMask = if (charMasks.isEmpty() || value.selection.min == 0) 0 else charMasks[idx] and RT_INLINE_MASK
                        }
                        bodyValue = value
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 420.dp).focusRequester(editorFocus),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = textSize.sp,
                        lineHeight = (textSize * 1.6f).sp,
                        fontFamily = activeFontFamily,
                        textAlign = activeTextAlign,
                        color = colors.onSurface
                    ),
                    cursorBrush = SolidColor(colors.primary),
                    visualTransformation = nativeTransformation,
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth()) {
                            if (body.isEmpty()) Text("Start writing your chapter…", style = MaterialTheme.typography.bodyLarge.copy(fontSize = textSize.sp, color = colors.onSurfaceVariant.copy(alpha = 0.5f)))
                            inner()
                        }
                    }
                )
                Spacer(Modifier.height(64.dp))
            }
        }
        val wordCount = editorStats.first
        val characterCount = editorStats.second
        val readingMinutes = editorStats.third
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$wordCount words · $characterCount chars · $readingMinutes min read", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (saveState == "Save failed") TextButton(onClick = { s.saveWritingChapter(chapter.id, title, markdownBody); saveState = "Saved on this device" }) { Text("Retry") }
                IconButton(onClick = { projectChapters.getOrNull(currentChapterIndex - 1)?.let { onSelectChapter(it.id) } }, enabled = currentChapterIndex > 0, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Previous chapter", modifier = Modifier.size(16.dp))
                }
                Box {
                    TextButton(onClick = { chapterMenuOpen = true }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text("${currentChapterIndex + 1}/${projectChapters.size}", style = MaterialTheme.typography.labelSmall)
                    }
                    DropdownMenu(expanded = chapterMenuOpen, onDismissRequest = { chapterMenuOpen = false }) {
                        projectChapters.forEachIndexed { index, item ->
                            DropdownMenuItem(
                                text = { Text("${index + 1}. ${item.title}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = if (item.id == chapter.id) ({ Icon(Icons.Rounded.Edit, null) }) else null,
                                onClick = { chapterMenuOpen = false; onSelectChapter(item.id) }
                            )
                        }
                    }
                }
                IconButton(onClick = { projectChapters.getOrNull(currentChapterIndex + 1)?.let { onSelectChapter(it.id) } }, enabled = currentChapterIndex < projectChapters.lastIndex, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Next chapter", modifier = Modifier.size(16.dp))
                }
            }
        }
        // Bottom formatting toolbar pinned smoothly right above the keyboard (Google Docs style)
        Surface(color = colors.surfaceContainerLow, tonalElevation = 2.dp) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (undoStack.isNotEmpty()) {
                        redoStack = (redoStack + Triple(body, charMasks.copyOf(), bodyValue.selection)).takeLast(40)
                        val (prevText, prevMasks, prevSel) = undoStack.last()
                        charMasks = prevMasks
                        bodyValue = TextFieldValue(prevText, TextRange(prevSel.start.coerceIn(0, prevText.length), prevSel.end.coerceIn(0, prevText.length)))
                        styleVersion++
                        undoStack = undoStack.dropLast(1)
                    }
                }, enabled = undoStack.isNotEmpty()) { Icon(Icons.Rounded.Undo, "Undo") }
                IconButton(onClick = {
                    if (redoStack.isNotEmpty()) {
                        undoStack = (undoStack + Triple(body, charMasks.copyOf(), bodyValue.selection)).takeLast(40)
                        val (nextText, nextMasks, nextSel) = redoStack.last()
                        charMasks = nextMasks
                        bodyValue = TextFieldValue(nextText, TextRange(nextSel.start.coerceIn(0, nextText.length), nextSel.end.coerceIn(0, nextText.length)))
                        styleVersion++
                        redoStack = redoStack.dropLast(1)
                    }
                }, enabled = redoStack.isNotEmpty()) { Icon(Icons.Rounded.Redo, "Redo") }
                val activeBg = colors.primaryContainer
                val activeTint = colors.onPrimaryContainer
                val inactiveTint = colors.onSurfaceVariant
                FilledIconButton(
                    onClick = { toggleInlineStyle(RT_BOLD) },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if ((activeInlineMask and RT_BOLD) != 0) activeBg else Color.Transparent,
                        contentColor = if ((activeInlineMask and RT_BOLD) != 0) activeTint else inactiveTint
                    )
                ) { Icon(Icons.Rounded.FormatBold, "Bold") }
                FilledIconButton(
                    onClick = { toggleInlineStyle(RT_ITALIC) },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if ((activeInlineMask and RT_ITALIC) != 0) activeBg else Color.Transparent,
                        contentColor = if ((activeInlineMask and RT_ITALIC) != 0) activeTint else inactiveTint
                    )
                ) { Icon(Icons.Rounded.FormatItalic, "Italic") }
                FilledIconButton(
                    onClick = { toggleInlineStyle(RT_UNDERLINE) },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if ((activeInlineMask and RT_UNDERLINE) != 0) activeBg else Color.Transparent,
                        contentColor = if ((activeInlineMask and RT_UNDERLINE) != 0) activeTint else inactiveTint
                    )
                ) { Icon(Icons.Rounded.FormatUnderlined, "Underline") }
                FilledIconButton(
                    onClick = { toggleInlineStyle(RT_STRIKE) },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if ((activeInlineMask and RT_STRIKE) != 0) activeBg else Color.Transparent,
                        contentColor = if ((activeInlineMask and RT_STRIKE) != 0) activeTint else inactiveTint
                    )
                ) { Icon(Icons.Rounded.FormatStrikethrough, "Strikethrough") }
                Box {
                    FilledIconButton(
                        onClick = { headingMenuOpen = true },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (activeBlockType in listOf("h1", "h2", "h3")) activeBg else Color.Transparent,
                            contentColor = if (activeBlockType in listOf("h1", "h2", "h3")) activeTint else inactiveTint
                        )
                    ) { Icon(Icons.Rounded.Title, "Heading style") }
                    DropdownMenu(expanded = headingMenuOpen, onDismissRequest = { headingMenuOpen = false }) {
                        DropdownMenuItem(text = { Text("Normal text", fontWeight = if (activeBlockType == "body") FontWeight.SemiBold else FontWeight.Normal) }, onClick = { headingMenuOpen = false; toggleBlockStyle(0) })
                        DropdownMenuItem(text = { Text("Heading 1", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = if (activeBlockType == "h1") colors.primary else colors.onSurface) }, onClick = { headingMenuOpen = false; toggleBlockStyle(RT_H1) })
                        DropdownMenuItem(text = { Text("Heading 2", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = if (activeBlockType == "h2") colors.primary else colors.onSurface) }, onClick = { headingMenuOpen = false; toggleBlockStyle(RT_H2) })
                        DropdownMenuItem(text = { Text("Heading 3", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = if (activeBlockType == "h3") colors.primary else colors.onSurface) }, onClick = { headingMenuOpen = false; toggleBlockStyle(RT_H3) })
                    }
                }
                FilledIconButton(
                    onClick = { toggleBlockStyle(RT_QUOTE) },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (activeBlockType == "quote") activeBg else Color.Transparent,
                        contentColor = if (activeBlockType == "quote") activeTint else inactiveTint
                    )
                ) { Icon(Icons.Rounded.FormatQuote, "Blockquote") }
                Box {
                    IconButton(onClick = { alignMenuOpen = true }) {
                        Icon(
                            when (s.writingAlign) {
                                1 -> Icons.Rounded.FormatAlignCenter
                                2 -> Icons.Rounded.FormatAlignRight
                                3 -> Icons.Rounded.FormatAlignJustify
                                else -> Icons.Rounded.FormatAlignLeft
                            },
                            "Text alignment"
                        )
                    }
                    DropdownMenu(expanded = alignMenuOpen, onDismissRequest = { alignMenuOpen = false }) {
                        listOf(
                            "Left" to Icons.Rounded.FormatAlignLeft,
                            "Center" to Icons.Rounded.FormatAlignCenter,
                            "Right" to Icons.Rounded.FormatAlignRight,
                            "Justify" to Icons.Rounded.FormatAlignJustify
                        ).forEachIndexed { index, (label, icon) ->
                            DropdownMenuItem(
                                text = { Text(label, fontWeight = if (s.writingAlign == index) FontWeight.SemiBold else FontWeight.Normal) },
                                leadingIcon = { Icon(icon, null) },
                                trailingIcon = if (s.writingAlign == index) ({ Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }) else null,
                                onClick = { alignMenuOpen = false; s.writingAlign = index; s.save() }
                            )
                        }
                    }
                }
                Box {
                    TextButton(onClick = { fontMenuOpen = true }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text(writingFontLabel(s.writingFont), style = MaterialTheme.typography.labelMedium, fontFamily = activeFontFamily)
                    }
                    DropdownMenu(expanded = fontMenuOpen, onDismissRequest = { fontMenuOpen = false }) {
                        (0 until writingFontCount).forEach { index ->
                            DropdownMenuItem(
                                text = { Text(writingFontLabel(index), fontFamily = writingFontFamily(index), fontWeight = if (s.writingFont == index) FontWeight.SemiBold else FontWeight.Normal) },
                                trailingIcon = if (s.writingFont == index) ({ Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }) else null,
                                onClick = { fontMenuOpen = false; s.writingFont = index; s.save() }
                            )
                        }
                    }
                }
                IconButton(onClick = { findReplaceOpen = true }) { Icon(Icons.Rounded.FindReplace, "Find and replace") }
                IconButton(onClick = { revisionList = s.writingRevisions(chapter.id); historyOpen = true }) { Icon(Icons.Rounded.History, "Draft history") }
                Box {
                    IconButton(onClick = { insertMenuOpen = true }) { Icon(Icons.Rounded.AddBox, "Insert writing element") }
                    DropdownMenu(expanded = insertMenuOpen, onDismissRequest = { insertMenuOpen = false }) {
                        DropdownMenuItem(text = { Text("Bulleted list") }, leadingIcon = { Icon(Icons.Rounded.FormatListBulleted, null) }, onClick = { insertMenuOpen = false; insertList(false) })
                        DropdownMenuItem(text = { Text("Numbered list") }, leadingIcon = { Icon(Icons.Rounded.FormatListNumbered, null) }, onClick = { insertMenuOpen = false; insertList(true) })
                        DropdownMenuItem(text = { Text("Quote selected text") }, leadingIcon = { Icon(Icons.Rounded.FormatQuote, null) }, onClick = { insertMenuOpen = false; insertQuote() })
                        DropdownMenuItem(text = { Text("Scene break") }, leadingIcon = { Icon(Icons.Rounded.HorizontalRule, null) }, onClick = { insertMenuOpen = false; insertText("\n\n* * *\n\n") })
                        DropdownMenuItem(text = { Text("Em dash") }, onClick = { insertMenuOpen = false; insertText("—") })
                        DropdownMenuItem(text = { Text("Ellipsis") }, onClick = { insertMenuOpen = false; insertText("…") })
                    }
                }
                TextButton(onClick = { textSize = (textSize - 1f).coerceAtLeast(14f) }, enabled = textSize > 14f, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("A−") }
                TextButton(onClick = { textSize = (textSize + 1f).coerceAtMost(28f) }, enabled = textSize < 28f, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("A+") }
            }
        }
        }
    }

    if (notesOpen) AlertDialog(
        onDismissRequest = { notesOpen = false },
        title = { Text("Chapter notes & synopsis") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Keep outline notes, scene beats, or a quick summary for this chapter.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 260.dp),
                    placeholder = { Text("Write a synopsis, outline, or reminder…") }
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                chapterNotes = notesDraft.trim()
                s.saveWritingChapterNotes(chapter.id, chapterNotes)
                notesOpen = false
                Toast.makeText(context, "Chapter notes saved", Toast.LENGTH_SHORT).show()
            }) { Text("Save notes") }
        },
        dismissButton = { TextButton(onClick = { notesOpen = false }) { Text("Cancel") } }
    )
    if (findReplaceOpen) AlertDialog(
        onDismissRequest = { findReplaceOpen = false },
        title = { Text("Find and replace") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(findText, { findText = it }, label = { Text("Find") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(replaceText, { replaceText = it }, label = { Text("Replace with") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = findMatchCase,
                    onClick = { findMatchCase = !findMatchCase },
                    label = { Text("Match case") }
                )
                FilterChip(
                    selected = findWholeWord,
                    onClick = { findWholeWord = !findWholeWord },
                    label = { Text("Whole word") }
                )
            }
            val matchSummary = when {
                findText.isEmpty() -> "Enter text to search"
                searchMatches.isEmpty() -> "No matches"
                searchMatches.size == 1 -> "1 match"
                else -> "${searchMatches.size} matches"
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(matchSummary, style = MaterialTheme.typography.labelMedium, color = if (findText.isNotEmpty() && searchMatches.isEmpty()) colors.error else colors.onSurfaceVariant)
                Row {
                    IconButton(onClick = { findPrevious() }, enabled = searchMatches.isNotEmpty()) { Icon(Icons.Rounded.KeyboardArrowUp, "Previous match") }
                    IconButton(onClick = { findNext() }, enabled = searchMatches.isNotEmpty()) { Icon(Icons.Rounded.KeyboardArrowDown, "Next match") }
                }
            }
        } },
        confirmButton = {
            Row {
                TextButton(onClick = { replaceNext(); findReplaceOpen = false }, enabled = searchMatches.isNotEmpty()) { Text("Replace next") }
                TextButton(onClick = {
                    val replaced = replaceAllMatches()
                    if (replaced > 0) Toast.makeText(context, "Replaced $replaced ${if (replaced == 1) "match" else "matches"}", Toast.LENGTH_SHORT).show()
                    findReplaceOpen = false
                }, enabled = searchMatches.isNotEmpty()) { Text("Replace all") }
            }
        },
        dismissButton = { TextButton(onClick = { findReplaceOpen = false }) { Text("Close") } }
    )
    if (historyOpen) AlertDialog(
        onDismissRequest = { historyOpen = false },
        title = { Text("Draft history") },
        text = {
            if (revisionList.isEmpty()) Text("No checkpoints yet. Create one to save a version you can restore later.")
            else LazyColumn(Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(revisionList, key = { it.id }) { revision ->
                    Surface(shape = MaterialTheme.shapes.large, color = colors.surfaceContainerLow) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(revision.title, style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(revision.created))} · ${revision.wordCount} words", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                                TextButton(onClick = { historyOpen = false; restorePending = revision }) { Text("Restore") }
                            }
                            if (revision.preview.isNotBlank()) Text(revision.preview, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch {
                    saveState = "Saving checkpoint…"
                    withContext(Dispatchers.IO) { s.createWritingCheckpoint(chapter.id, title, markdownBody) }
                    revisionList = s.writingRevisions(chapter.id)
                    lastCheckpointAt = System.currentTimeMillis()
                    saveState = "Saved on this device"
                }
            }) { Text("Create checkpoint") }
        },
        dismissButton = { TextButton(onClick = { historyOpen = false }) { Text("Close") } }
    )
    restorePending?.let { revision ->
        AlertDialog(
            onDismissRequest = { restorePending = null },
            title = { Text("Restore this version?") },
            text = { Text("The current draft will be checkpointed first. This restores ‘${revision.title}’ from ${SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(revision.created))}.") },
            confirmButton = { Button(onClick = {
                restorePending = null
                scope.launch {
                    saveState = "Restoring version…"
                    val restored = withContext(Dispatchers.IO) {
                        s.createWritingCheckpoint(chapter.id, title, markdownBody)
                        s.loadWritingRevision(chapter.id, revision.id)
                    }
                    if (restored != null) {
                        title = restored.title
                        val restoredDoc = parseMarkdownToNativeDoc(restored.body)
                        charMasks = restoredDoc.charMasks
                        bodyValue = TextFieldValue(restoredDoc.plainText, TextRange(restoredDoc.plainText.length))
                        styleVersion++
                        lastCheckpointAt = System.currentTimeMillis()
                        saveState = "Version restored"
                    } else saveState = "Restore failed"
                }
            }) { Text("Restore") } },
            dismissButton = { TextButton(onClick = { restorePending = null }) { Text("Cancel") } }
        )
    }
}

private fun pushWritingHistory(history: List<String>, snapshot: String): List<String> {
    val bounded = (history + snapshot).toMutableList()
    var characters = bounded.sumOf { it.length }
    while (bounded.size > 40 || (characters > 1_500_000 && bounded.size > 1)) {
        characters -= bounded.removeAt(0).length
    }
    return bounded
}

private fun String.safeFileName(): String = replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().take(80).ifBlank { "manuscript" }

@Composable
fun Profile(s: Store) {
    val colors = MaterialTheme.colorScheme
    val month = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
    val monthLabel = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())
    val pagesThisMonth = s.monthlyPages[month] ?: 0
    val secondsThisMonth = s.monthlySeconds[month] ?: 0L
    val lifetimePages = s.monthlyPages.values.sum()
    val lifetimeSeconds = s.monthlySeconds.values.sum()
    val finished = s.books.count { it.pages > 0 && it.page >= it.pages - 1 }
    val bookmarks = s.books.sumOf { it.marks.size }
    val topBooks = s.books.sortedByDescending { s.openedCounts[it.id] ?: 0 }.take(5)
    val genreCounts = s.books.groupingBy { s.genres[it.id]?.takeIf(String::isNotBlank) ?: "Uncategorized" }
        .eachCount().entries.sortedByDescending { it.value }.take(5)

    fun readingTime(seconds: Long): String = when {
        seconds >= 3600 -> "${seconds / 3600}h ${(seconds % 3600) / 60}m"
        seconds >= 60 -> "${seconds / 60}m"
        else -> "${seconds}s"
    }

    val history = (5 downTo 0).map { offset ->
        val cal = Calendar.getInstance().apply { add(Calendar.MONTH, -offset) }
        val key = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
        val label = SimpleDateFormat("MMM", Locale.getDefault()).format(cal.time)
        label to (s.monthlyPages[key] ?: 0)
    }
    val timeHistory = (5 downTo 0).map { offset ->
        val cal = Calendar.getInstance().apply { add(Calendar.MONTH, -offset) }
        val key = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
        val label = SimpleDateFormat("MMM", Locale.getDefault()).format(cal.time)
        label to ((s.monthlySeconds[key] ?: 0L) / 60L).toInt()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 116.dp)
    ) {
        Text("Profile", style = MaterialTheme.typography.headlineLarge, color = colors.onSurface)
        Text(
            "Your reading journey, at a glance",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        // Hero Reading Replay card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.primaryContainer,
            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.14f))
        ) {
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        val initials = s.name.trim().split(Regex("\\s+"))
                            .filter { it.isNotBlank() }
                            .take(2)
                            .joinToString("") { it.first().uppercase() }
                        if (initials.isNotEmpty()) {
                            Text(
                                initials,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onPrimary
                            )
                        } else {
                            Icon(Icons.Rounded.Person, null, tint = colors.onPrimary)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            s.name.ifBlank { "Bookshelf Reader" },
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onPrimaryContainer
                        )
                        Text(
                            "READING REPLAY",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = colors.onPrimaryContainer.copy(alpha = 0.72f)
                        )
                    }
                    Icon(
                        Icons.Rounded.AutoStories,
                        null,
                        tint = colors.onPrimaryContainer.copy(alpha = 0.6f)
                    )
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    lifetimePages.toString(),
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.onPrimaryContainer
                )
                Text(
                    "TOTAL PAGE TURNS",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = colors.onPrimaryContainer.copy(alpha = 0.75f)
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        "$finished finished · ${s.books.size} on shelf",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "READING TIME",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                        Text(
                            readingTime(lifetimeSeconds),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onPrimaryContainer
                        )
                    }
                }
            }
        }

        SectionHeader("Library stats")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Books on shelf", "${s.books.size}", Icons.Rounded.AutoStories, Modifier.weight(1f))
            MetricCard("Finished", "$finished", Icons.Rounded.CheckCircle, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Page turns", "$lifetimePages", Icons.AutoMirrored.Rounded.MenuBook, Modifier.weight(1f))
            MetricCard("Bookmarks", "$bookmarks", Icons.Rounded.Bookmark, Modifier.weight(1f))
        }

        SectionHeader("This month", monthLabel)
        val sessionDays = s.readingSessions.values.flatten().map { session ->
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(session.ended))
        }.toSet()
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        var streakCursor = Calendar.getInstance()
        if (todayKey !in sessionDays) streakCursor.add(Calendar.DAY_OF_YEAR, -1)
        var currentStreak = 0
        while (SimpleDateFormat("yyyy-MM-dd", Locale.US).format(streakCursor.time) in sessionDays) {
            currentStreak++
            streakCursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        var bestStreak = 0
        var run = 0
        sessionDays.sorted().forEachIndexed { index, key ->
            val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(key)!!
            if (index > 0) {
                val previous = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(sessionDays.sorted()[index - 1])!!
                run = if (day.time - previous.time in 86_000_000L..86_500_000L) run + 1 else 1
            } else run = 1
            bestStreak = maxOf(bestStreak, run)
        }
        ReadingCalendar(sessionDays, currentStreak, bestStreak, s.readingSessions.toMap(), s.books.associateBy { it.id })
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surfaceContainerLow,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            pagesThisMonth.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.primary
                        )
                        Text(
                            "Page turns",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            readingTime(secondsThisMonth),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.primary
                        )
                        Text(
                            "Reading time",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Text("Page turns", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text("6 months · peak ${history.maxOfOrNull { it.second } ?: 0}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                Spacer(Modifier.height(10.dp))
                MiniBarChart(
                    values = history.map { it.second },
                    barColor = colors.primary,
                    trackColor = colors.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth().height(92.dp)
                )
                Text("Each bar counts page changes in that month.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    history.forEach { (label, _) ->
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Text("Reading time", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text("6 months · peak ${timeHistory.maxOfOrNull { it.second } ?: 0} min", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                Spacer(Modifier.height(10.dp))
                MiniBarChart(
                    values = timeHistory.map { it.second },
                    barColor = colors.tertiary,
                    trackColor = colors.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth().height(68.dp)
                )
                Text("Each bar shows minutes read in that month.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    timeHistory.forEach { (label, _) ->
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        SectionHeader("Most opened books", "The titles you return to most")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surfaceContainerLow,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                if (topBooks.isEmpty()) {
                    Text(
                        "Your reading activity will appear here.",
                        Modifier.padding(vertical = 14.dp),
                        color = colors.onSurfaceVariant
                    )
                } else topBooks.forEachIndexed { index, book ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${index + 1}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primary,
                            modifier = Modifier.width(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        BookCoverImage(
                            file = s.file(book.id),
                            cacheKey = book.id,
                            contentDescription = book.name,
                            targetWidth = 140,
                            modifier = Modifier
                                .size(width = 36.dp, height = 52.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(
                                book.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                "${s.openedCounts[book.id] ?: 0} opens",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Surface(shape = CircleShape, color = colors.surfaceContainerHigh) {
                            Text(
                                "${((book.page + 1f) / book.pages.coerceAtLeast(1) * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (index != topBooks.lastIndex) {
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        }

        SectionHeader("Favorite genres", "Distribution across your shelf")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surfaceContainerLow,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (genreCounts.isEmpty()) {
                    Text(
                        "Add genres from a book’s information page to see your favorites.",
                        color = colors.onSurfaceVariant
                    )
                }
                val maxCount = genreCounts.maxOfOrNull { it.value }?.coerceAtLeast(1) ?: 1
                genreCounts.forEach { (genre, count) ->
                    Column {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(genre, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "$count ${if (count == 1) "book" else "books"}",
                                color = colors.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        BookProgressBar(
                            progress = count.toFloat() / maxCount,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        SectionHeader("Display name")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surfaceContainerLow,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                OutlinedTextField(
                    value = s.name,
                    onValueChange = { s.name = it; s.save() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Your name") },
                    leadingIcon = { Icon(Icons.Rounded.Badge, null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
            }
        }
    }
}

@Composable
fun ReadingCalendar(sessionDays: Set<String>, currentStreak: Int, bestStreak: Int, sessionsByBook: Map<String, List<ReadingSession>>, booksById: Map<String, Book>) {
    val colors = MaterialTheme.colorScheme
    var selectedDay by remember { mutableStateOf<String?>(null) }
    var monthOffset by remember { mutableIntStateOf(0) }
    val calendar = Calendar.getInstance().apply { add(Calendar.MONTH, monthOffset) }
    val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(calendar.time)
    val month = calendar.get(Calendar.MONTH)
    val year = calendar.get(Calendar.YEAR)
    calendar.set(Calendar.DAY_OF_MONTH, 1)
    val offset = (calendar.get(Calendar.DAY_OF_WEEK) - calendar.firstDayOfWeek + 7) % 7
    val days = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    SectionHeader("Reading calendar", "Reading days and streaks")
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { monthOffset--; selectedDay = null }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Previous month") }
                Text(monthTitle, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = { if (monthOffset < 0) monthOffset++; selectedDay = null }, enabled = monthOffset < 0) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Next month")
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                    Text(day, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(8.dp))
            (0 until ((offset + days + 6) / 7)).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (0..6).forEach { weekday ->
                        val day = week * 7 + weekday - offset + 1
                        if (day in 1..days) {
                            val cal = Calendar.getInstance().apply { set(year, month, day) }
                            val key = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
                            val active = key in sessionDays
                            Box(Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).clickable { selectedDay = key }
                                .background(if (active) colors.primary else Color.Transparent), contentAlignment = Alignment.Center) {
                                Text("$day", style = MaterialTheme.typography.labelSmall,
                                    color = if (active) colors.onPrimary else if (day == today) colors.primary else colors.onSurface)
                            }
                        } else Spacer(Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (monthOffset == 0) {
                    Text("🔥 $currentStreak day streak", style = MaterialTheme.typography.labelMedium, color = colors.primary)
                    Text("Best: $bestStreak days", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                } else Text("${sessionDays.count { it.startsWith(SimpleDateFormat("yyyy-MM", Locale.US).format(calendar.time)) }} reading days this month", style = MaterialTheme.typography.labelMedium, color = colors.primary)
            }
            selectedDay?.let { key ->
                Spacer(Modifier.height(8.dp))
                Text("Selected day: $key", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                val sessions = sessionsByBook.flatMap { (id, entries) -> entries.filter { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it.ended)) == key }.map { id to it } }
                if (sessions.isEmpty()) Text("No reading session recorded", style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                else sessions.forEach { (id, session) ->
                    val duration = ((session.ended - session.started) / 60_000L).coerceAtLeast(1L)
                    Text("${booksById[id]?.name ?: "Book"} · ${duration} min · pages ${session.startPage + 1}–${session.endPage + 1}", style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                }
            }
        }
    }
}

@Composable
fun MetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.secondaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = colors.onSecondaryContainer, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(value, style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
                Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun MiniBarChart(
    values: List<Int>,
    barColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        val count = values.size.coerceAtLeast(1)
        val max = (values.maxOrNull() ?: 0).coerceAtLeast(1).toFloat()
        val gap = size.width * 0.045f
        val barWidth = (size.width - gap * (count - 1)) / count
        val radius = CornerRadius(8.dp.toPx())
        values.forEachIndexed { i, value ->
            val left = i * (barWidth + gap)
            drawRoundRect(
                color = trackColor.copy(alpha = 0.65f),
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = radius
            )
            if (value > 0) {
                val h = (size.height * value / max).coerceAtLeast(8.dp.toPx())
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, size.height - h),
                    size = Size(barWidth, h),
                    cornerRadius = radius
                )
            }
        }
    }
}

@Composable
fun BookInfo(s: Store, book: Book, onBack: () -> Unit, onRead: (Int?) -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var genre by remember(book.id) { mutableStateOf(s.genres[book.id] ?: "") }
    var author by remember(book.id) { mutableStateOf(s.authors[book.id] ?: "") }
    var description by remember(book.id) { mutableStateOf(s.descriptions[book.id] ?: "") }
    var toc by remember(book.id) { mutableStateOf<List<Pair<String, Int>>?>(null) }
    var tocExpanded by remember(book.id) { mutableStateOf(false) }
    val sessions = s.readingSessions[book.id].orEmpty()
    LaunchedEffect(book.id) {
        toc = withContext(Dispatchers.IO) {
            Pdf(s.file(book.id)).let { pdf ->
                try { pdf.tableOfContents(s.file(book.id)) } finally { pdf.close() }
            }
        }
    }
    val pageNotes = s.notes.filter { (key, value) -> key.startsWith("${book.id}:page:") && value.isNotBlank() }
    val wholeNote = s.notes["${book.id}:book"].orEmpty()
    val progress = (book.page + 1f) / book.pages.coerceAtLeast(1)
    val colors = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Book details") },
                navigationIcon = {
                    IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        },
        containerColor = colors.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            // Cover + metadata hero
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BookCoverImage(
                    file = s.file(book.id),
                    cacheKey = book.id,
                    contentDescription = book.name,
                    targetWidth = 360,
                    modifier = Modifier
                        .size(width = 104.dp, height = 148.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .border(1.dp, colors.outlineVariant.copy(alpha = 0.4f), MaterialTheme.shapes.medium)
                )
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        book.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        author.ifBlank { "Author not set" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primary
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${book.pages} pages · ${(progress * 100).toInt()}% read",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    BookProgressBar(progress = progress, modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { onRead(null) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = CircleShape
            ) {
                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (book.page > 0) "Continue reading" else "Start reading")
            }

            SectionHeader(
                "Table of contents",
                "Jump to a chapter or section",
                action = {
                    IconButton(onClick = { tocExpanded = !tocExpanded }) {
                        Icon(
                            if (tocExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            if (tocExpanded) "Collapse table of contents" else "Expand table of contents"
                        )
                    }
                }
            )
            if (tocExpanded) Column(Modifier.fillMaxWidth().animateContentSize()) { when {
                toc == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                toc!!.isEmpty() -> Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = colors.surfaceContainerLow
                ) {
                    Text(
                        "This PDF doesn’t contain a built-in table of contents.",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                else -> Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
                ) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        toc!!.forEachIndexed { index, (title, page) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onRead(page) }
                                    .padding(vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(title, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "${page + 1}",
                                    color = colors.primary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            if (index != toc!!.lastIndex) {
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            } }

            val timelineEvents = buildList {
                sessions.forEach { session ->
                    val minutes = ((session.ended - session.started) / 60_000L).coerceAtLeast(1L)
                    add(BookTimelineEvent(session.ended, "Read for ${minutes} min · pages ${session.startPage + 1}–${session.endPage + 1}"))
                }
                if (book.seen > book.added) add(BookTimelineEvent(book.seen, "Last opened · page ${book.seenPage.coerceIn(0, book.pages.coerceAtLeast(1) - 1) + 1}"))
                pageNotes.keys
                    .mapNotNull { it.substringAfterLast(":page:").toIntOrNull() }
                    .distinct()
                    .sorted()
                    .forEach { add(BookTimelineEvent(book.seen, "Note saved · page ${it + 1}", showTime = false)) }
                add(BookTimelineEvent(book.added, "Added to your shelf", showTime = false))
            }.sortedByDescending { it.time }
            SectionHeader("Reading timeline", "Your milestones for this book")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    timelineEvents.forEachIndexed { index, event ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (event.label.startsWith("Added")) Icons.Rounded.LibraryAdd else Icons.Rounded.History,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(event.label, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    SimpleDateFormat(if (event.showTime) "MMM d, yyyy · h:mm a" else "MMM d, yyyy", Locale.getDefault()).format(Date(event.time)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                        if (index != timelineEvents.lastIndex) HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                    }
                    Text("Past open dates aren’t recorded yet.", Modifier.padding(top = 4.dp, bottom = 10.dp), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }

            SectionHeader("About this book", "Personalize this title’s metadata")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Author") },
                        placeholder = { Text("e.g. Suzanne Collins") },
                        leadingIcon = { Icon(Icons.Rounded.Person, null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )
                    OutlinedTextField(
                        value = genre,
                        onValueChange = { genre = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Genre") },
                        placeholder = { Text("e.g. Fiction, History, Fantasy") },
                        leadingIcon = { Icon(Icons.Rounded.Category, null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Notes or description") },
                        placeholder = { Text("Add a short description or your thoughts…") },
                        minLines = 3,
                        shape = MaterialTheme.shapes.medium
                    )
                }
            }

            SectionHeader("Your reading notes", "Thoughts saved inside this book")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.StickyNote2, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Whole-book note", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (wholeNote.isBlank()) "No whole-book note yet." else wholeNote,
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${pageNotes.size} ${if (pageNotes.size == 1) "page" else "pages"} with sticky notes",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary
                    )
                    pageNotes.keys.sortedBy { it.substringAfterLast(":").toIntOrNull() ?: Int.MAX_VALUE }.forEach { key ->
                        val pageIndex = key.substringAfterLast(":").toIntOrNull() ?: return@forEach
                        Surface(
                            onClick = { onRead(pageIndex) },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            shape = MaterialTheme.shapes.medium,
                            color = Color(0xFFFFF3CD),
                            border = BorderStroke(1.dp, Color(0xFFB48A32).copy(alpha = 0.25f))
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.StickyNote2, null, tint = Color(0xFF72551A), modifier = Modifier.size(18.dp))
                                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                    Text("Page ${pageIndex + 1}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF72551A))
                                    Text(s.notes[key].orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            if (s.collections.isNotEmpty()) {
                SectionHeader("Collections", "Choose the shelves this book belongs to")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    s.collections.keys.sorted().forEach { title ->
                        val included = s.collections[title].orEmpty().contains(book.id)
                        FilterChip(
                            selected = included,
                            onClick = { s.setBookInCollection(title, book.id, !included) },
                            leadingIcon = if (included) {
                                { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                            } else {
                                { Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(16.dp)) }
                            },
                            label = { Text(title) },
                            shape = CircleShape
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            FilledTonalButton(
                onClick = {
                    s.authors[book.id] = author.trim()
                    s.genres[book.id] = genre.trim()
                    s.descriptions[book.id] = description.trim()
                    s.save()
                    Toast.makeText(context, "Book information saved", Toast.LENGTH_SHORT).show()
                    onBack()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save book information")
            }
        }
    }
}

@Composable
fun Line(label: String, end: @Composable () -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        end()
    }

@Composable
fun Settings(s: Store) {
    var confirmReset by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<AndroidUri?>(null) }
    val context = LocalContext.current
    val updateScope = rememberCoroutineScope()
    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            updateScope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { s.exportBackupZip(it) }
                            ?: error("Unable to open backup destination")
                    }
                }.onSuccess {
                    Toast.makeText(context, "Backup saved", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Could not create backup", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val backupRestoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }
    var updateCheck by remember { mutableIntStateOf(0) }
    var updateStatus by remember { mutableStateOf<AppUpdateStatus>(AppUpdateStatus.Checking) }
    val themes = listOf("Auto", "Light", "Dark")
    val tones = listOf("White", "Sepia", "Dark")
    val animations = listOf("3D", "Slide", "Fade", "None")
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(updateCheck) {
        updateStatus = AppUpdateStatus.Checking
        updateStatus = checkForAppUpdate(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 116.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineLarge, color = colors.onSurface)
        Text(
            "Shape a reading space that feels like your own",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )

        SectionHeader("App updates", "Check for the latest Bookshelf release")
        SettingsGroup {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SystemUpdateAlt, null, tint = colors.primary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        when (val status = updateStatus) {
                            AppUpdateStatus.Checking -> {
                                Text("Checking for updates…", style = MaterialTheme.typography.titleSmall)
                                Text("Looking for a newer GitHub release", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            is AppUpdateStatus.Current -> {
                                Text("Bookshelf is up to date", style = MaterialTheme.typography.titleSmall)
                                Text("Current version ${status.version}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            is AppUpdateStatus.Available -> {
                                Text("Version ${status.update.version} is available", style = MaterialTheme.typography.titleSmall)
                                Text("You have version ${status.current}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            is AppUpdateStatus.Downloading -> {
                                Text("Downloading version ${status.update.version}…", style = MaterialTheme.typography.titleSmall)
                                Text("${status.progress}% downloaded", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            is AppUpdateStatus.ReadyToInstall -> {
                                Text("Version ${status.update.version} is ready", style = MaterialTheme.typography.titleSmall)
                                Text("Tap Install now to open Android’s installer.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            AppUpdateStatus.Failed -> {
                                Text("Couldn’t check for updates", style = MaterialTheme.typography.titleSmall)
                                Text("Check your connection and try again.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
                when (val status = updateStatus) {
                    is AppUpdateStatus.Available -> Button(
                        onClick = {
                            val update = status.update
                            updateScope.launch {
                                updateStatus = AppUpdateStatus.Downloading(update, 0)
                                runCatching {
                                    val apk = downloadUpdateApk(context, update) { progress ->
                                        updateStatus = AppUpdateStatus.Downloading(update, progress)
                                    }
                                    updateStatus = AppUpdateStatus.ReadyToInstall(update, apk)
                                    requestInstallUpdate(context, apk)
                                }.onFailure {
                                    updateStatus = AppUpdateStatus.Failed
                                    Toast.makeText(context, "Could not download the update. Check your connection and try again.", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape
                    ) { Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(8.dp)); Text("Update to ${status.update.version}") }
                    is AppUpdateStatus.Downloading -> {
                        LinearProgressIndicator(
                            progress = { status.progress / 100f },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                        )
                    }
                    is AppUpdateStatus.ReadyToInstall -> Button(
                        onClick = {
                            runCatching { requestInstallUpdate(context, status.apk) }
                                .onFailure { Toast.makeText(context, "Could not open Android’s installer", Toast.LENGTH_SHORT).show() }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape
                    ) { Icon(Icons.Rounded.InstallMobile, null); Spacer(Modifier.width(8.dp)); Text("Install now") }
                    AppUpdateStatus.Failed -> OutlinedButton(onClick = { updateCheck++ }, modifier = Modifier.fillMaxWidth(), shape = CircleShape) {
                        Icon(Icons.Rounded.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Check again")
                    }
                    is AppUpdateStatus.Current -> TextButton(onClick = { updateCheck++ }, modifier = Modifier.align(Alignment.End)) { Text("Check again") }
                    else -> Unit
                }
            }
        }

        SectionHeader("Appearance", "Theme, dynamic color, and mood")
        SettingsGroup {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Contrast, null, tint = colors.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("App theme", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    themes.forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = s.theme == index,
                            onClick = { s.theme = index; s.save() },
                            shape = SegmentedButtonDefaults.itemShape(index, themes.size)
                        ) {
                            Text(label)
                        }
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingsDivider()
                SettingsSwitchItem(
                    icon = Icons.Rounded.Palette,
                    title = "Material You colors",
                    subtitle = "Match your device wallpaper palette",
                    checked = s.dynamicColor,
                    onCheckedChange = { s.dynamicColor = it; s.save() }
                )
            }
            SettingsDivider()
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Curated palette", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text(
                        if (s.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Using system"
                        else BookshelfPalettes[s.accent.coerceIn(BookshelfPalettes.indices)].name,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BookshelfPalettes.forEachIndexed { i, palette ->
                        val selected = s.accent == i && !(s.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(palette.swatch)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) colors.onSurface else colors.outlineVariant.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    s.dynamicColor = false
                                    s.accent = i
                                    s.save()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = palette.name,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        SectionHeader("Reading experience", "Choose how your pages look and move")
        SettingsGroup {
            Column(Modifier.padding(16.dp)) {
                Text("Page tone", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    tones.forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = s.tone == index,
                            onClick = { s.tone = index; s.save() },
                            shape = SegmentedButtonDefaults.itemShape(index, tones.size)
                        ) {
                            Text(label)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Page-turn animation", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    animations.forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = s.pageAnimation == index,
                            onClick = { s.pageAnimation = index; s.save() },
                            shape = SegmentedButtonDefaults.itemShape(index, animations.size)
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }
            SettingsDivider()
            SettingsSwitchItem(
                icon = Icons.Rounded.Swipe,
                title = "Swipe to turn pages",
                subtitle = "Drag left or right between pages",
                checked = s.swipe,
                onCheckedChange = { s.swipe = it; s.save() }
            )
            SettingsDivider()
            SettingsSwitchItem(
                icon = Icons.Rounded.ViewAgenda,
                title = "Vertical scrolling",
                subtitle = "Scroll continuously down through pages",
                checked = s.verticalReading,
                onCheckedChange = { s.verticalReading = it; s.save() }
            )
            SettingsDivider()
            SettingsSwitchItem(
                icon = Icons.Rounded.TouchApp,
                title = "Tap page edges to turn",
                subtitle = "Tap left or right side to change pages",
                checked = s.tapNavigation,
                onCheckedChange = { s.tapNavigation = it; s.save() }
            )
        }

        SectionHeader("Read Aloud", "Offline neural voice (Piper)")
        var settingsVoiceState by remember { mutableStateOf(VoicePackManager.currentState(context)) }
        SettingsGroup {
            when (val vp = settingsVoiceState) {
                is VoicePackState.Installed -> SettingsItem(
                    icon = Icons.Rounded.RecordVoiceOver,
                    title = "English neural voice installed",
                    subtitle = "${vp.sizeMb} MB · works completely offline",
                    onClick = {
                        VoicePackManager.deleteVoicePack(context)
                        settingsVoiceState = VoicePackManager.currentState(context)
                        Toast.makeText(context, "Voice pack removed", Toast.LENGTH_SHORT).show()
                    },
                    trailing = { Text("Delete", style = MaterialTheme.typography.labelMedium, color = colors.error) }
                )
                is VoicePackState.Downloading -> SettingsItem(
                    icon = Icons.Rounded.Download,
                    title = "Downloading voice pack…",
                    subtitle = "${vp.progress}% complete",
                    onClick = {},
                    trailing = { CircularProgressIndicator(progress = { vp.progress / 100f }, modifier = Modifier.size(20.dp), strokeWidth = 2.dp) }
                )
                is VoicePackState.Extracting -> SettingsItem(
                    icon = Icons.Rounded.Download,
                    title = "Installing voice pack…",
                    subtitle = "Unpacking neural voice files",
                    onClick = {},
                    trailing = { CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp) }
                )
                else -> SettingsItem(
                    icon = Icons.Rounded.RecordVoiceOver,
                    title = "Download neural voice pack",
                    subtitle = (vp as? VoicePackState.Failed)?.message ?: "~63 MB · natural offline speech via Piper",
                    onClick = {
                        updateScope.launch {
                            VoicePackManager.downloadAndInstall(context) { st -> settingsVoiceState = st }
                        }
                    },
                    trailing = { Icon(Icons.Rounded.Download, null, tint = colors.primary) }
                )
            }
        }

        SectionHeader("Library", "Sorting and data management")
        SettingsGroup {
            SettingsSwitchItem(
                icon = Icons.Rounded.SortByAlpha,
                title = "Default sort by title",
                subtitle = "Order your library alphabetically",
                checked = s.byName,
                onCheckedChange = { s.byName = it; s.save() }
            )
            SettingsDivider()
            SettingsItem(
                icon = Icons.Rounded.Backup,
                title = "Back up app data",
                subtitle = "Save settings, stats, notes, and writing projects as a ZIP (PDFs stay on device)",
                onClick = { backupExportLauncher.launch("Bookshelf-backup.zip") },
                trailing = { Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant) }
            )
            SettingsDivider()
            SettingsItem(
                icon = Icons.Rounded.Restore,
                title = "Restore from backup",
                subtitle = "Load settings, notes, and writing projects from a backup ZIP",
                onClick = { backupRestoreLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                trailing = { Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant) }
            )
            SettingsDivider()
            SettingsItem(
                icon = Icons.Rounded.DeleteSweep,
                title = "Reset data",
                subtitle = "Remove books, notes, shelves, history, and settings",
                onClick = { confirmReset = true },
                trailing = { Icon(Icons.Rounded.ChevronRight, null, tint = colors.onSurfaceVariant) }
            )
        }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("Restore this backup?") },
            text = { Text("This replaces your current settings, reading stats, notes, and writing projects with the contents of the backup ZIP.") },
            confirmButton = {
                Button(onClick = {
                    pendingRestoreUri = null
                    updateScope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                context.contentResolver.openInputStream(uri)?.use { s.restoreBackupZip(it) }
                                    ?: error("Unable to open backup file")
                            }
                        }.onSuccess {
                            Toast.makeText(context, "Backup restored", Toast.LENGTH_SHORT).show()
                        }.onFailure {
                            Toast.makeText(context, "Could not restore backup file", Toast.LENGTH_LONG).show()
                        }
                    }
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { pendingRestoreUri = null }) { Text("Cancel") } }
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            icon = { Icon(Icons.Rounded.WarningAmber, null, tint = colors.error) },
            title = { Text("Reset all app data?") },
            text = {
                Text("This permanently removes all ${s.books.size} imported PDFs, notes, shelves, bookmarks, reading history, and settings. This can’t be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        s.resetData()
                        confirmReset = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    )
                ) { Text("Reset data") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            }
        )
    }
}

private fun pdfAuthor(file: File): String = try {
    PDDocument.load(file).use { it.documentInformation.author?.takeIf { a -> a.isNotBlank() } ?: "Unknown author" }
} catch (_: Exception) { "Unknown author" }

private fun createQuoteCard(
    context: Context,
    cover: Bitmap?,
    title: String,
    author: String,
    quote: String,
    background: Int
): AndroidUri? {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(background)

    val light = background == android.graphics.Color.WHITE || background == 0xFFE8D8B8.toInt()
    val ink = if (light) android.graphics.Color.rgb(31, 35, 34) else android.graphics.Color.WHITE
    val muted = if (light) android.graphics.Color.rgb(82, 88, 84) else android.graphics.Color.rgb(220, 226, 224)
    val margin = 92f
    val headerPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = ink
        textSize = 43f
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
    }
    val authorPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = muted
        textSize = 32f
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
    }
    val coverRect = android.graphics.RectF(width - margin - 150f, 82f, width - margin, 292f)
    if (cover != null && !cover.isRecycled) {
        canvas.drawBitmap(
            cover, android.graphics.Rect(0, 0, cover.width, cover.height), coverRect,
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
        )
    } else {
        canvas.drawRoundRect(
            coverRect, 8f, 8f,
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = ink; alpha = 35 }
        )
    }

    val metaMaxWidth = width - margin * 3 - 150f
    fun drawMeta(text: String, paint: android.graphics.Paint, firstBaseline: Float, maxLines: Int) {
        var line = ""
        var lineNo = 0
        for (word in text.split(Regex("\\s+"))) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) > metaMaxWidth && line.isNotEmpty()) {
                canvas.drawText(line, margin, firstBaseline + lineNo * paint.textSize * 1.18f, paint)
                lineNo++
                line = word
                if (lineNo >= maxLines) return
            } else line = candidate
        }
        if (line.isNotEmpty() && lineNo < maxLines) {
            canvas.drawText(line, margin, firstBaseline + lineNo * paint.textSize * 1.18f, paint)
        }
    }
    drawMeta(title, headerPaint, 164f, 2)
    drawMeta(author, authorPaint, 255f, 1)

    val divider = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = ink; alpha = 95; strokeWidth = 3f
    }
    canvas.drawLine(margin, 350f, width - margin, 350f, divider)

    val quotePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = ink
        textAlign = android.graphics.Paint.Align.LEFT
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
    }
    val words = quote.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    fun makeLines(size: Float): List<String> {
        quotePaint.textSize = size
        val result = mutableListOf<String>()
        var line = ""
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (quotePaint.measureText(candidate) > width - margin * 2 && line.isNotEmpty()) {
                result += line
                line = word
            } else line = candidate
        }
        if (line.isNotEmpty()) result += line
        return result
    }
    var textSize = when {
        words.size > 13 -> 68f
        words.size > 10 -> 76f
        words.size > 7 -> 86f
        words.size > 4 -> 96f
        else -> 108f
    }
    var lines = makeLines(textSize)
    val maxQuoteHeight = 820f
    while (textSize > 48f && (lines.size > 10 || lines.size * textSize * 1.18f > maxQuoteHeight)) {
        textSize -= 3f
        lines = makeLines(textSize)
    }
    quotePaint.textSize = textSize
    val lineHeight = textSize * 1.18f
    val blockHeight = lines.size * lineHeight
    var y = (820f - blockHeight / 2f + textSize).coerceAtLeast(440f)
    lines.forEach { line ->
        canvas.drawText(line, margin, y, quotePaint)
        y += lineHeight
    }

    val brand = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = muted; textSize = 24f; letterSpacing = 0.16f
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        textAlign = android.graphics.Paint.Align.RIGHT
    }
    canvas.drawText("BOOKSHELF", width - margin, 1285f, brand)

    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "Bookshelf-Quote-${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Bookshelf Quotes")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: run { bitmap.recycle(); return null }
    return try {
        resolver.openOutputStream(uri)?.use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) error("PNG encoding failed")
        } ?: error("Unable to open output stream")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        }
        uri
    } catch (_: Exception) {
        resolver.delete(uri, null, null); null
    } finally {
        bitmap.recycle()
    }
}

@Composable
fun Reader(s: Store, book: Book, onClose: () -> Unit, onInfo: () -> Unit) {
    val readerView = LocalView.current
    DisposableEffect(readerView) {
        val wasKeepingScreenOn = readerView.keepScreenOn
        readerView.keepScreenOn = true
        onDispose { readerView.keepScreenOn = wasKeepingScreenOn }
    }
    val pdf = remember(book.id) { Pdf(s.file(book.id)) }
    DisposableEffect(pdf) { onDispose { pdf.close() } }
    val safeInitial = book.page.coerceIn(0, (book.pages - 1).coerceAtLeast(0))
    val pager = rememberPagerState(safeInitial) { book.pages.coerceAtLeast(1) }
    val verticalListState = rememberLazyListState(initialFirstVisibleItemIndex = safeInitial)
    val currentPage = if (s.verticalReading) verticalListState.firstVisibleItemIndex else pager.currentPage
    val scope = rememberCoroutineScope()
    var zoom by remember { mutableFloatStateOf(1f) }
    var zoomPositionLocked by remember { mutableStateOf(false) }
    var jumpDialog by remember { mutableStateOf(false) }
    var optionsOpen by remember { mutableStateOf(false) }
    var thumbnailsOpen by remember { mutableStateOf(false) }
    var notesOpen by remember { mutableStateOf(false) }
    var noteEditorTab by remember { mutableIntStateOf(0) }
    var quoteSelectOpen by remember { mutableStateOf(false) }
    var quoteCardOpen by remember { mutableStateOf(false) }
    var quoteText by remember { mutableStateOf(TextFieldValue("")) }
    var selectedQuote by remember { mutableStateOf("") }
    var quoteColor by remember { mutableIntStateOf(0) }
    var quoteCover by remember { mutableStateOf<Bitmap?>(null) }
    var quoteAuthor by remember { mutableStateOf("Unknown author") }
    var quoteWorking by remember { mutableStateOf(false) }
            var quoteStatus by remember { mutableStateOf("") }
    var fullscreen by remember { mutableStateOf(false) }
    var showFullscreenControls by remember { mutableStateOf(true) }
    val context = LocalContext.current
    val activity = context as? Activity
    val ttsPlayer = remember(book.id) { NeuralTtsPlayer(context.applicationContext) }
    val pageTextReader = remember(book.id) { PdfPageTextReader(s.file(book.id)) }
    var readAloudOpen by remember(book.id) { mutableStateOf(false) }
    var voicePackState by remember { mutableStateOf(VoicePackManager.currentState(context)) }
    var playbackState by remember(book.id) { mutableStateOf(ReadAloudPlaybackState.Stopped) }
    var readSpeed by remember(book.id) { mutableFloatStateOf(1.0f) }
    var readAloudStatusNote by remember(book.id) { mutableStateOf("") }
    DisposableEffect(book.id) {
        ttsPlayer.warmupAsync(scope)
        onDispose {
            ttsPlayer.release()
            pageTextReader.close()
        }
    }
    var jumpValue by remember { mutableStateOf((currentPage + 1).toString()) }
    var previousPage by remember { mutableIntStateOf(currentPage) }
    var pageNote by remember(book.id) { mutableStateOf(s.notes["${book.id}:page:$currentPage"] ?: "") }
    var bookNote by remember(book.id) { mutableStateOf(s.notes["${book.id}:book"] ?: "") }
    var scrubPage by remember(currentPage) { mutableFloatStateOf(currentPage.toFloat()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestPage by rememberUpdatedState(currentPage)
    var segmentStarted by remember(book.id) { mutableLongStateOf(0L) }
    var segmentStartPage by remember(book.id) { mutableIntStateOf(currentPage) }
    var lastInteraction by remember(book.id) { mutableLongStateOf(System.currentTimeMillis()) }
    fun beginSegment() {
        if (segmentStarted == 0L) {
            segmentStarted = System.currentTimeMillis()
            segmentStartPage = latestPage
        }
    }
    fun finishSegment() {
        if (segmentStarted > 0L) {
            val ended = minOf(System.currentTimeMillis(), lastInteraction + 120_000L)
            s.recordSession(book.id, segmentStarted, ended, segmentStartPage, latestPage)
            segmentStarted = 0L
        }
    }

    DisposableEffect(book.id) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) beginSegment()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> finishSegment()
                Lifecycle.Event.ON_RESUME -> if (segmentStarted == 0L) {
                    lastInteraction = System.currentTimeMillis()
                    beginSegment()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            activity?.window?.let { WindowInsetsControllerCompat(it, it.decorView).show(WindowInsetsCompat.Type.systemBars()) }
            finishSegment()
        }
    }
    LaunchedEffect(book.id) {
        while (true) {
            delay(1_000L)
            if (segmentStarted > 0L && System.currentTimeMillis() - lastInteraction >= 120_000L) finishSegment()
        }
    }
    LaunchedEffect(fullscreen) {
        activity?.window?.let { window ->
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            if (fullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
    BackHandler {
        if (fullscreen) {
            fullscreen = false
            showFullscreenControls = true
        } else {
            onClose()
        }
    }
    LaunchedEffect(currentPage) {
        if (currentPage != previousPage) s.recordPageTurn()
        previousPage = currentPage
        s.update(book.copy(page = currentPage))
        pageNote = s.notes["${book.id}:page:$currentPage"] ?: ""
    }

    val pageSurface = when (s.tone) {
        1 -> Color(0xFFF3E6CC)
        2 -> Color(0xFF1F1F1F)
        else -> Color(0xFFFFFFFF)
    }
    val brightnessMatrix = if (s.readerBrightness < 0.99f) {
        ColorMatrix().apply { setToScale(s.readerBrightness, s.readerBrightness, s.readerBrightness, 1f) }
    } else null
    val filter = when {
        s.tone == 1 -> ColorFilter.tint(Color(0xFFF1E2C3), BlendMode.Multiply)
        s.tone == 2 -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.88f, 0f, 0f, 0f, 232f,
                    0f, -0.88f, 0f, 0f, 232f,
                    0f, 0f, -0.88f, 0f, 232f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        brightnessMatrix != null -> ColorFilter.colorMatrix(brightnessMatrix)
        else -> null
    }
    val marked = currentPage in book.marks
    val goTo: (Int) -> Unit = { target ->
        val safe = target.coerceIn(0, (book.pages - 1).coerceAtLeast(0))
        scope.launch {
            if (s.verticalReading) verticalListState.animateScrollToItem(safe)
            else pager.animateScrollToPage(safe)
        }
    }
    fun startReadAloud(pageIndex: Int) {
        if (!VoicePackManager.isInstalled(context)) {
            voicePackState = VoicePackManager.currentState(context)
            readAloudOpen = true
            return
        }
        readAloudOpen = true
        ttsPlayer.speed = readSpeed
        scope.launch {
            readAloudStatusNote = "Loading page ${pageIndex + 1}…"
            val text = pageTextReader.getPageText(pageIndex)
            if (text.isBlank()) {
                readAloudStatusNote = "No readable text found on this page"
                playbackState = ReadAloudPlaybackState.Stopped
                return@launch
            }
            readAloudStatusNote = "Reading page ${pageIndex + 1}"
            ttsPlayer.playText(
                scope = scope,
                text = text,
                onState = { st -> playbackState = st },
                onProgress = { status -> readAloudStatusNote = "Page ${pageIndex + 1} · $status" },
                onError = { err -> readAloudStatusNote = err },
                onFinished = {
                    val nextPage = pageIndex + 1
                    if (nextPage < book.pages) {
                        scope.launch {
                            goTo(nextPage)
                            startReadAloud(nextPage)
                        }
                    } else {
                        readAloudStatusNote = "Finished book"
                    }
                }
            )
        }
    }
    val colors = MaterialTheme.colorScheme
    val controlsVisible = !fullscreen || showFullscreenControls

    Box(
        Modifier.fillMaxSize().background(pageSurface).pointerInput(book.id) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial)
                    lastInteraction = System.currentTimeMillis()
                    if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) beginSegment()
                }
            }
        }
    ) {
        // Reader viewport
        val pinchZoomModifier = Modifier.pointerInput(Unit) {
            awaitEachGesture {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val pressedCount = event.changes.count { it.pressed }
                    if (pressedCount == 0) break
                    if (pressedCount >= 2) {
                        val gestureZoom = event.calculateZoom()
                        if (gestureZoom != 1f && !gestureZoom.isNaN()) {
                            val updated = (zoom * gestureZoom).coerceIn(1f, 3f)
                            zoom = updated
                            if (updated <= 1f) zoomPositionLocked = false
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
        }
        if (s.verticalReading) {
            val verticalZoomHScroll = rememberScrollState()
            LaunchedEffect(zoomPositionLocked, zoom, verticalZoomHScroll.maxValue) {
                if (zoom > 1f && verticalZoomHScroll.maxValue > 0 && zoomPositionLocked) {
                    verticalZoomHScroll.scrollTo(verticalZoomHScroll.maxValue / 2)
                }
            }
            LazyColumn(
                state = verticalListState,
                modifier = Modifier.fillMaxSize().then(pinchZoomModifier),
                contentPadding = PaddingValues(
                    top = if (fullscreen) 12.dp else 112.dp,
                    bottom = if (fullscreen) 24.dp else 120.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(book.pages, key = { it }) { n ->
                    val screenWidth = (LocalConfiguration.current.screenWidthDp.dp - s.readerMargin.dp * 2).coerceAtLeast(1.dp)
                    val px = with(LocalDensity.current) { (screenWidth * zoom).roundToPx() }.coerceIn(1, 2400)
                    val image by produceState<Bitmap?>(null, n, px) { value = pdf.render(n, px) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(pageSurface)
                            .horizontalScroll(verticalZoomHScroll, enabled = zoom > 1f && !zoomPositionLocked)
                            .clickable(enabled = fullscreen) { showFullscreenControls = !showFullscreenControls },
                        contentAlignment = Alignment.TopCenter
                    ) {
                        image?.let { bitmap ->
                            Image(
                                bitmap.asImageBitmap(),
                                contentDescription = "Page ${n + 1}",
                                modifier = Modifier.width(screenWidth * zoom).padding(horizontal = s.readerMargin.dp),
                                colorFilter = filter,
                                contentScale = ContentScale.FillWidth
                            )
                        } ?: Box(Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        val savedPageNote = s.notes["${book.id}:page:$n"].orEmpty()
                        if (savedPageNote.isNotBlank()) {
                            StickyNoteBadge(
                                text = savedPageNote,
                                onClick = {
                                    goTo(n)
                                    pageNote = savedPageNote
                                    noteEditorTab = 0
                                    notesOpen = true
                                },
                                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                            )
                        }
                    }
                }
            }
        } else {
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize().then(pinchZoomModifier),
                userScrollEnabled = s.swipe && (zoom == 1f || zoomPositionLocked)
            ) { n ->
                val pageOffset = (pager.currentPage - n) + pager.currentPageOffsetFraction
                val zoomVerticalScroll = rememberScrollState()
                val zoomHorizontalScroll = rememberScrollState()
                LaunchedEffect(zoomPositionLocked, zoom, zoomHorizontalScroll.maxValue, zoomVerticalScroll.maxValue) {
                    if (zoom > 1f && zoomPositionLocked) {
                        if (zoomHorizontalScroll.maxValue > 0) {
                            zoomHorizontalScroll.scrollTo(zoomHorizontalScroll.maxValue / 2)
                        }
                        if (zoomVerticalScroll.maxValue > 0) {
                            zoomVerticalScroll.scrollTo(0)
                        }
                    }
                }
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(pageSurface)
                        .graphicsLayer {
                            when (s.pageAnimation) {
                                0 -> {
                                    rotationY = pageOffset * -68f
                                    cameraDistance = 14f * density
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(
                                        if (pageOffset >= 0f) 0f else 1f,
                                        0.5f
                                    )
                                    shadowElevation = abs(pageOffset) * 20.dp.toPx()
                                    scaleX = 1f - abs(pageOffset) * 0.035f
                                    alpha = (1f - abs(pageOffset) * 0.08f).coerceIn(0.88f, 1f)
                                }
                                1 -> {
                                    translationX = pageOffset * size.width * 0.1f
                                    scaleX = 1f - abs(pageOffset) * 0.05f
                                }
                                2 -> {
                                    alpha = (1f - abs(pageOffset) * 0.85f).coerceIn(0.1f, 1f)
                                }
                                else -> Unit
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val availableWidth = (maxWidth - s.readerMargin.dp * 2).coerceAtLeast(1.dp)
                    val availableHeight = maxHeight.coerceAtLeast(1.dp)
                    val px = with(LocalDensity.current) { (availableWidth * zoom).roundToPx() }.coerceIn(1, 2400)
                    val image by produceState<Bitmap?>(null, n, px) { value = pdf.render(n, px) }
                    image?.let { bitmap ->
                        val bitmapRatio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()
                        val fitWidth = minOf(availableWidth, availableHeight * bitmapRatio)
                        val displayWidth = fitWidth * zoom
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(zoomVerticalScroll, enabled = !zoomPositionLocked)
                                .horizontalScroll(zoomHorizontalScroll, enabled = !zoomPositionLocked),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap.asImageBitmap(),
                                contentDescription = "Page ${n + 1}",
                                modifier = Modifier.width(displayWidth).padding(horizontal = s.readerMargin.dp),
                                colorFilter = filter,
                                contentScale = ContentScale.Fit
                            )
                        }
                    } ?: CircularProgressIndicator(Modifier.padding(32.dp))

                    val savedPageNote = s.notes["${book.id}:page:$n"].orEmpty()
                    if (savedPageNote.isNotBlank()) {
                        StickyNoteBadge(
                            text = savedPageNote,
                            onClick = {
                                if (n == currentPage) { pageNote = savedPageNote; noteEditorTab = 0; notesOpen = true }
                                else goTo(n)
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = if (controlsVisible) 116.dp else 16.dp, end = 12.dp)
                        )
                    }

                    // Unified 3-zone tap overlay so center tap ALWAYS toggles controls
                    // in fullscreen and edge taps turn pages cleanly when enabled.
                    if ((zoom == 1f || zoomPositionLocked) && (fullscreen || s.tapNavigation)) {
                        Row(Modifier.fillMaxSize()) {
                            if (s.tapNavigation) {
                                Box(Modifier.weight(1f).fillMaxHeight().clickable(enabled = n > 0) { goTo(n - 1) })
                            }
                            if (fullscreen) {
                                Box(Modifier.weight(1.2f).fillMaxHeight().clickable {
                                    showFullscreenControls = !showFullscreenControls
                                })
                            } else {
                                Spacer(Modifier.weight(1.2f))
                            }
                            if (s.tapNavigation) {
                                Box(Modifier.weight(1f).fillMaxHeight().clickable(enabled = n < book.pages - 1) { goTo(n + 1) })
                            }
                        }
                    }
                    if (s.pageAnimation == 0 && abs(pageOffset) > 0.01f) {
                        val edgeAlpha = (abs(pageOffset) * 0.32f).coerceIn(0f, 0.32f)
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.horizontalGradient(
                                    if (pageOffset > 0f) listOf(Color.Black.copy(alpha = edgeAlpha), Color.Transparent)
                                    else listOf(Color.Transparent, Color.Black.copy(alpha = edgeAlpha))
                                )
                            )
                        )
                    }
                }
            }
        }

        // Animated Top Toolbar
        AnimatedVisibility(
            visible = readAloudOpen,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (controlsVisible) 136.dp else 56.dp, start = 14.dp, end = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceContainerHigh.copy(alpha = 0.97f),
                shadowElevation = 6.dp
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.RecordVoiceOver, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Neural Read Aloud", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { ttsPlayer.stop(); playbackState = ReadAloudPlaybackState.Stopped; readAloudOpen = false }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, "Close read aloud", modifier = Modifier.size(18.dp))
                        }
                    }
                    when (val vp = voicePackState) {
                        is VoicePackState.NotInstalled, is VoicePackState.Failed -> {
                            val err = (vp as? VoicePackState.Failed)?.message
                            Text(
                                err ?: "Download the offline English neural voice once (~63 MB) to read PDFs aloud with no internet or API keys.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (err != null) colors.error else colors.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        val ok = VoicePackManager.downloadAndInstall(context) { st -> voicePackState = st }
                                        if (ok) startReadAloud(currentPage)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download voice pack")
                            }
                        }
                        is VoicePackState.Downloading -> {
                            Text("Downloading voice pack… ${vp.progress}%", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            LinearProgressIndicator(progress = { vp.progress / 100f }, modifier = Modifier.fillMaxWidth())
                        }
                        is VoicePackState.Extracting -> {
                            Text("Installing voice pack on device…", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        is VoicePackState.Installed -> {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledIconButton(onClick = {
                                    when (playbackState) {
                                        ReadAloudPlaybackState.Stopped -> startReadAloud(currentPage)
                                        ReadAloudPlaybackState.Playing, ReadAloudPlaybackState.Paused -> ttsPlayer.togglePause { playbackState = it }
                                        ReadAloudPlaybackState.Preparing -> Unit
                                    }
                                }) {
                                    Icon(
                                        when (playbackState) {
                                            ReadAloudPlaybackState.Playing -> Icons.Rounded.Pause
                                            else -> Icons.Rounded.PlayArrow
                                        },
                                        "Play or pause"
                                    )
                                }
                                IconButton(
                                    onClick = { ttsPlayer.stop(); playbackState = ReadAloudPlaybackState.Stopped; readAloudStatusNote = "Stopped" },
                                    enabled = playbackState != ReadAloudPlaybackState.Stopped
                                ) { Icon(Icons.Rounded.Stop, "Stop") }
                                Text(
                                    when (playbackState) {
                                        ReadAloudPlaybackState.Preparing -> readAloudStatusNote.ifBlank { "Generating speech…" }
                                        ReadAloudPlaybackState.Paused -> "Paused · Page ${currentPage + 1}"
                                        ReadAloudPlaybackState.Playing -> readAloudStatusNote.ifBlank { "Reading page ${currentPage + 1}" }
                                        ReadAloudPlaybackState.Stopped -> readAloudStatusNote.ifBlank { "Ready · offline voice" }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                                OutlinedButton(
                                    onClick = {
                                        val nextIdx = (speeds.indexOfFirst { abs(it - readSpeed) < 0.05f } + 1) % speeds.size
                                        readSpeed = speeds[nextIdx]
                                        ttsPlayer.speed = readSpeed
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = CircleShape
                                ) { Text("${readSpeed}×", style = MaterialTheme.typography.labelMedium) }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surfaceContainer.copy(alpha = 0.94f),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (!fullscreen) Modifier.statusBarsPadding() else Modifier.padding(top = 8.dp))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to library")
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                book.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif)
                            )
                            Text(
                                "Page ${currentPage + 1} of ${book.pages}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            if (readAloudOpen && playbackState == ReadAloudPlaybackState.Stopped) {
                                readAloudOpen = false
                            } else {
                                readAloudOpen = true
                                voicePackState = VoicePackManager.currentState(context)
                                if (VoicePackManager.isInstalled(context) && playbackState == ReadAloudPlaybackState.Stopped) {
                                    startReadAloud(currentPage)
                                }
                            }
                        }) {
                            Icon(
                                Icons.Rounded.RecordVoiceOver,
                                contentDescription = "Read aloud",
                                tint = if (readAloudOpen || playbackState != ReadAloudPlaybackState.Stopped) colors.primary else colors.onSurface
                            )
                        }
                        IconButton(onClick = {
                            s.update(book.copy(marks = if (marked) book.marks - currentPage else book.marks + currentPage))
                        }) {
                            Icon(
                                if (marked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (marked) "Remove bookmark" else "Bookmark page",
                                tint = if (marked) colors.primary else colors.onSurface
                            )
                        }
                        IconButton(onClick = {
                            if (fullscreen) {
                                fullscreen = false
                                showFullscreenControls = true
                            } else {
                                fullscreen = true
                                showFullscreenControls = false
                            }
                        }) {
                            Icon(
                                if (fullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = if (fullscreen) "Exit fullscreen" else "Fullscreen"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { jumpValue = (currentPage + 1).toString(); jumpDialog = true }) {
                            Icon(Icons.Rounded.Search, "Go to page", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { thumbnailsOpen = true }) {
                            Icon(Icons.Rounded.GridView, "Page thumbnails", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onInfo) {
                            Icon(Icons.Rounded.Info, "Book details", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { quoteSelectOpen = true; quoteText = TextFieldValue("") }) {
                            Icon(Icons.Rounded.FormatQuote, "Create quote card", modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = { noteEditorTab = 0; notesOpen = true }) {
                            Icon(Icons.AutoMirrored.Rounded.StickyNote2, "Sticky note", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { optionsOpen = true }) {
                            Icon(Icons.Rounded.Tune, "Reading options", modifier = Modifier.size(20.dp))
                        }
                    }

                    if (book.marks.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            book.marks.sorted().forEach { m ->
                                SuggestionChip(
                                    onClick = { goTo(m) },
                                    label = { Text("p. ${m + 1}") },
                                    icon = { Icon(Icons.Rounded.Bookmark, null, modifier = Modifier.size(14.dp)) },
                                    shape = CircleShape
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated Bottom Scrubber & Navigation Pill
        AnimatedVisibility(
            visible = controlsVisible,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surfaceContainer.copy(alpha = 0.94f),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    if (book.pages > 1) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Slider(
                                value = scrubPage,
                                onValueChange = { scrubPage = it },
                                onValueChangeFinished = { goTo(scrubPage.roundToInt()) },
                                valueRange = 0f..(book.pages - 1).toFloat(),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${scrubPage.roundToInt() + 1} / ${book.pages}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = { goTo(currentPage - 1) },
                            enabled = currentPage > 0
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, "Previous page")
                        }

                        Surface(shape = CircleShape, color = colors.surfaceContainerHigh) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        zoom = (zoom - 0.25f).coerceAtLeast(1f)
                                        if (zoom <= 1f) zoomPositionLocked = false
                                    },
                                    enabled = zoom > 1f
                                ) {
                                    Icon(Icons.Rounded.Remove, "Zoom out", modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    "${(zoom * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                                Slider(
                                    value = zoom,
                                    onValueChange = {
                                        zoom = it
                                        if (it <= 1f) zoomPositionLocked = false
                                    },
                                    valueRange = 1f..3f,
                                    modifier = Modifier.width(104.dp).height(36.dp).semantics {
                                        contentDescription = "Reading zoom"
                                        stateDescription = "${(zoom * 100).toInt()} percent"
                                    }
                                )
                                IconButton(
                                    onClick = { zoom = (zoom + 0.25f).coerceAtMost(3f) },
                                    enabled = zoom < 3f
                                ) {
                                    Icon(Icons.Rounded.Add, "Zoom in", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        zoomPositionLocked = !zoomPositionLocked
                                        if (zoomPositionLocked) {
                                            Toast.makeText(context, "Zoom locked & centered (${(zoom * 100).toInt()}%)", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    enabled = zoom > 1f
                                ) {
                                    Icon(
                                        if (zoomPositionLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        if (zoomPositionLocked) "Unlock zoom position" else "Lock zoom position",
                                        tint = if (zoomPositionLocked) colors.primary else colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        FilledTonalIconButton(
                            onClick = { goTo(currentPage + 1) },
                            enabled = currentPage < book.pages - 1
                        ) {
                            Icon(Icons.Rounded.ChevronRight, "Next page")
                        }
                    }
                }
            }
        }
    }

    if (optionsOpen) {
        val tones = listOf("White", "Sepia", "Dark")
        val styles = listOf("3D", "Slide", "Fade", "None")
        AlertDialog(
            onDismissRequest = { optionsOpen = false },
            icon = { Icon(Icons.Rounded.Tune, null) },
            title = { Text("Reading options") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Page tone", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        tones.forEachIndexed { i, label ->
                            SegmentedButton(
                                selected = s.tone == i,
                                onClick = { s.tone = i; s.save() },
                                shape = SegmentedButtonDefaults.itemShape(i, tones.size)
                            ) { Text(label) }
                        }
                    }
                    Text("Page-turn style", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        styles.forEachIndexed { i, label ->
                            SegmentedButton(
                                selected = s.pageAnimation == i,
                                onClick = { s.pageAnimation = i; s.save() },
                                shape = SegmentedButtonDefaults.itemShape(i, styles.size)
                            ) { Text(label, maxLines = 1) }
                        }
                    }
                    HorizontalDivider()
                    Text("Page margin · ${s.readerMargin.toInt()} dp", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = s.readerMargin,
                        onValueChange = { s.readerMargin = it },
                        valueRange = 0f..28f,
                        onValueChangeFinished = { s.save() }
                    )
                    Text("Page brightness · ${(s.readerBrightness * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = s.readerBrightness,
                        onValueChange = { s.readerBrightness = it },
                        valueRange = 0.55f..1f,
                        onValueChangeFinished = { s.save() }
                    )
                    HorizontalDivider()
                    Line("Swipe to turn pages") { Switch(s.swipe, { s.swipe = it; s.save() }) }
                    Line("Continuous vertical scrolling") {
                        Switch(s.verticalReading, { s.verticalReading = it; s.save() })
                    }
                    Line("Tap page edges") { Switch(s.tapNavigation, { s.tapNavigation = it; s.save() }) }
                }
            },
            confirmButton = { Button(onClick = { optionsOpen = false }) { Text("Done") } }
        )
    }

    if (quoteSelectOpen) {
        AlertDialog(
            onDismissRequest = { quoteSelectOpen = false },
            icon = { Icon(Icons.Rounded.FormatQuote, null) },
            title = { Text("Select a sentence") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Highlight up to 15 words from this page to craft a shareable quote card.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    var pageText by remember(book.id, currentPage) { mutableStateOf<String?>(null) }
                    LaunchedEffect(book.id, currentPage) {
                        pageText = withContext(Dispatchers.IO) { pdf.extractTextOrOcr(s.file(book.id), currentPage) }
                        quoteText = TextFieldValue(pageText.orEmpty())
                    }
                    if (pageText == null) {
                        Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (pageText!!.isBlank()) {
                        Text("No readable text was found on this page.")
                    } else {
                        OutlinedTextField(
                            value = quoteText,
                            onValueChange = { quoteText = it },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 330.dp),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            label = { Text("Page text") },
                            shape = MaterialTheme.shapes.medium
                        )
                        val selected = quoteText.selection.let { range ->
                            if (range.collapsed) "" else quoteText.text.substring(
                                minOf(range.start, range.end), maxOf(range.start, range.end)
                            ).trim()
                        }
                        val count = selected.split(Regex("\\s+")).count { it.isNotBlank() }
                        Text(
                            if (selected.isBlank()) "Long-press and drag to select a sentence."
                            else "$count / 15 words selected",
                            color = if (count > 15) colors.error else colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            },
            confirmButton = {
                val selected = quoteText.selection.let { range ->
                    if (range.collapsed) "" else quoteText.text.substring(
                        minOf(range.start, range.end), maxOf(range.start, range.end)
                    ).trim()
                }
                val count = selected.split(Regex("\\s+")).count { it.isNotBlank() }
                Button(
                    enabled = selected.isNotBlank() && count <= 15,
                    onClick = {
                        selectedQuote = selected
                        quoteSelectOpen = false
                        quoteCardOpen = true
                    }
                ) { Text("Create card") }
            },
            dismissButton = { TextButton(onClick = { quoteSelectOpen = false }) { Text("Cancel") } }
        )
    }

    if (quoteCardOpen) {
        val palette = listOf(
            0xFF263238.toInt(), 0xFF6C4F45.toInt(), 0xFFB7C9B2.toInt(),
            0xFFE8D8B8.toInt(), 0xFFB9C8DC.toInt(), 0xFFB98288.toInt(),
            android.graphics.Color.WHITE, 0xFF252329.toInt()
        )
        LaunchedEffect(book.id) {
            quoteAuthor = withContext(Dispatchers.IO) { pdfAuthor(s.file(book.id)) }
            quoteCover = pdf.render(0, 420)
        }
        AlertDialog(
            onDismissRequest = { if (!quoteWorking) quoteCardOpen = false },
            title = { Text("Your quote card") },
            text = {
                Column(
                    Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val onCard = if (quoteColor in listOf(3, 6)) Color(0xFF30291F) else Color.White
                    val onCardMuted = if (quoteColor in listOf(3, 6)) Color(0xFF665D52) else Color.White.copy(0.72f)
                    Box(
                        Modifier.fillMaxWidth().height(260.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(Color(palette[quoteColor]))
                    ) {
                        Column(
                            Modifier.fillMaxSize().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(book.name, color = onCard, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(quoteAuthor, color = onCardMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.width(12.dp))
                                quoteCover?.let {
                                    Image(
                                        it.asImageBitmap(), null,
                                        Modifier.size(width = 42.dp, height = 60.dp).clip(RoundedCornerShape(4.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                            HorizontalDivider(color = onCard.copy(alpha = 0.28f))
                            Text(
                                selectedQuote,
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                color = onCard,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = when {
                                        selectedQuote.length > 150 -> 14.sp
                                        selectedQuote.length > 105 -> 16.sp
                                        selectedQuote.length > 65 -> 18.sp
                                        else -> 21.sp
                                    }
                                ),
                                maxLines = 7,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "BOOKSHELF",
                                modifier = Modifier.align(Alignment.End),
                                color = onCardMuted,
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                    Text("Card background", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        palette.forEachIndexed { index, color ->
                            Box(
                                Modifier.size(30.dp).clip(CircleShape).background(Color(color))
                                    .border(
                                        if (quoteColor == index) 3.dp else 1.dp,
                                        if (quoteColor == index) colors.primary else colors.outline,
                                        CircleShape
                                    )
                                    .clickable { quoteColor = index }
                            )
                        }
                    }
                    if (quoteStatus.isNotBlank()) Text(quoteStatus, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        enabled = !quoteWorking,
                        onClick = {
                            quoteWorking = true
                            scope.launch {
                                val uri = withContext(Dispatchers.IO) {
                                    createQuoteCard(context, quoteCover, book.name, quoteAuthor, selectedQuote.trim(), palette[quoteColor])
                                }
                                quoteWorking = false
                                quoteStatus = if (uri == null) "Could not save PNG." else "Saved to Pictures/Bookshelf Quotes"
                            }
                        }
                    ) { Text("Save") }
                    Button(
                        enabled = !quoteWorking,
                        onClick = {
                            quoteWorking = true
                            scope.launch {
                                val uri = withContext(Dispatchers.IO) {
                                    createQuoteCard(context, quoteCover, book.name, quoteAuthor, selectedQuote.trim(), palette[quoteColor])
                                }
                                quoteWorking = false
                                if (uri == null) quoteStatus = "Could not save PNG."
                                else {
                                    quoteStatus = "Saved to Pictures/Bookshelf Quotes"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share quote card"))
                                }
                            }
                        }
                    ) { Text(if (quoteWorking) "Saving…" else "Share") }
                }
            },
            dismissButton = { TextButton(onClick = { quoteCardOpen = false }) { Text("Close") } }
        )
    }

    if (notesOpen) {
        Dialog(onDismissRequest = { notesOpen = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surface,
                tonalElevation = 6.dp,
                shadowElevation = 16.dp
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFFFE7A3)) {
                            Icon(Icons.AutoMirrored.Rounded.StickyNote2, null, tint = Color(0xFF72551A), modifier = Modifier.padding(10.dp).size(22.dp))
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(if (noteEditorTab == 0) "Page note" else "Book note", style = MaterialTheme.typography.titleLarge)
                            Text(if (noteEditorTab == 0) "Page ${currentPage + 1} of ${book.pages}" else book.name, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { notesOpen = false }) { Icon(Icons.Rounded.Close, "Close note editor") }
                    }
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("This page", "Whole book").forEachIndexed { index, label ->
                            SegmentedButton(
                                selected = noteEditorTab == index,
                                onClick = { noteEditorTab = index },
                                shape = SegmentedButtonDefaults.itemShape(index, 2)
                            ) { Text(label, maxLines = 1) }
                        }
                    }
                    val value = if (noteEditorTab == 0) pageNote else bookNote
                    OutlinedTextField(
                        value = value,
                        onValueChange = { if (noteEditorTab == 0) pageNote = it else bookNote = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp, max = 280.dp),
                        label = { Text(if (noteEditorTab == 0) "Your note" else "Thoughts about this book") },
                        placeholder = { Text(if (noteEditorTab == 0) "Capture an idea, question, or passage…" else "Keep a running reflection…") },
                        supportingText = { Text("${value.length} characters") },
                        shape = MaterialTheme.shapes.large
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                if (noteEditorTab == 0) pageNote = "" else bookNote = ""
                            },
                            enabled = value.isNotBlank()
                        ) { Text("Clear", color = colors.error) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { notesOpen = false }) { Text("Cancel") }
                            Button(onClick = {
                                val pageKey = "${book.id}:page:$currentPage"
                                if (pageNote.isBlank()) s.notes.remove(pageKey) else s.notes[pageKey] = pageNote.trim()
                                if (bookNote.isBlank()) s.notes.remove("${book.id}:book") else s.notes["${book.id}:book"] = bookNote.trim()
                                s.save(); notesOpen = false
                                Toast.makeText(context, "Note saved", Toast.LENGTH_SHORT).show()
                            }) { Text("Save") }
                        }
                    }
                }
            }
        }
    }

    if (jumpDialog) {
        AlertDialog(
            onDismissRequest = { jumpDialog = false },
            icon = { Icon(Icons.Rounded.Search, null) },
            title = { Text("Go to page") },
            text = {
                OutlinedTextField(
                    value = jumpValue,
                    onValueChange = { jumpValue = it.filter(Char::isDigit).take(6) },
                    label = { Text("Page number (1–${book.pages})") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
            },
            confirmButton = {
                Button(onClick = {
                    jumpValue.toIntOrNull()?.let { goTo(it - 1) }
                    jumpDialog = false
                }) { Text("Go") }
            },
            dismissButton = { TextButton(onClick = { jumpDialog = false }) { Text("Cancel") } }
        )
    }

    if (thumbnailsOpen) {
        AlertDialog(
            onDismissRequest = { thumbnailsOpen = false },
            icon = { Icon(Icons.Rounded.GridView, null) },
            title = { Text("Pages") },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(book.pages) { page ->
                        val thumb by produceState<Bitmap?>(null, book.id, page) { value = pdf.render(page, 240) }
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                                .background(if (page == currentPage) colors.secondaryContainer else colors.surfaceContainerLow)
                                .clickable { goTo(page); thumbnailsOpen = false }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            thumb?.let { bitmap ->
                                Image(bitmap.asImageBitmap(), "Page ${page + 1} thumbnail", Modifier.fillMaxWidth().height(104.dp), contentScale = ContentScale.Fit)
                            } ?: Box(Modifier.fillMaxWidth().height(104.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(20.dp)) }
                            Text("${page + 1}", style = MaterialTheme.typography.labelMedium, color = if (page == currentPage) colors.onSecondaryContainer else colors.onSurface)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { thumbnailsOpen = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun StickyNoteBadge(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.widthIn(min = 132.dp, max = 184.dp),
        color = Color(0xFFFFE7A3),
        shape = RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomEnd = 6.dp, bottomStart = 18.dp),
        border = BorderStroke(1.dp, Color(0xFFB48A32).copy(alpha = 0.34f)),
        shadowElevation = 8.dp
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.StickyNote2, null, tint = Color(0xFF72551A), modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "NOTE",
                    color = Color(0xFF72551A),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp)
                )
                Spacer(Modifier.weight(1f))
                Icon(Icons.Rounded.Bookmark, null, tint = Color(0xFF9B5A35), modifier = Modifier.size(13.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text,
                color = Color(0xFF3D321B),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
