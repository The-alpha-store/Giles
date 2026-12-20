package com.example.ui.screens.viewers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OrbynFileEngine
import com.example.data.OrbynItem
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.StringReader
import java.util.Locale
import java.util.zip.ZipFile

private sealed interface ParsedDocument {
    data class Paragraphs(val title: String, val lines: List<String>, val embeddedMediaCount: Int = 0) : ParsedDocument
    data class Spreadsheet(val sheets: List<Pair<String, List<List<String>>>>) : ParsedDocument
    data class Slides(val slides: List<Pair<String, List<String>>>) : ParsedDocument
    data class Failure(val message: String) : ParsedDocument
}

/**
 * Real pure-Kotlin Office & Document viewer supporting DOCX, XLSX, PPTX, ODT, ODS, ODP, EPUB, and RTF
 * directly in-app using ZipFile + XmlPullParser without heavy external dependencies.
 */
@Composable
fun OfficeDocumentViewerCard(
    item: OrbynItem,
    fileEngine: OrbynFileEngine,
    onOpenExternal: () -> Unit,
    onExtractArchive: () -> Unit,
    onToast: (String) -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    val upperExt = item.extension.uppercase(Locale.US)
    var parsed by remember(item.id, item.modifiedMillis) { mutableStateOf<ParsedDocument?>(null) }
    var loading by remember(item.id) { mutableStateOf(true) }
    var showZipInspector by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id, item.modifiedMillis) {
        loading = true
        parsed = withContext(Dispatchers.IO) {
            runCatching {
                val file = fileEngine.resolveReadableFile(item, "doc_stage")
                    ?: return@runCatching ParsedDocument.Failure("Cannot open document on this volume")
                when (upperExt) {
                    "DOCX" -> parseDocx(file)
                    "XLSX" -> parseXlsx(file)
                    "PPTX" -> parsePptx(file)
                    "ODT", "ODS", "ODP" -> parseOdf(file, upperExt)
                    "EPUB" -> parseEpub(file)
                    "RTF" -> parseRtf(file)
                    else -> ParsedDocument.Failure("Unsupported document format")
                }
            }.getOrElse { ParsedDocument.Failure(it.message ?: "Unable to parse $upperExt") }
        }
        loading = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ext.glassSurface,
            border = BorderStroke(1.dp, ext.cobaltBlue.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = ext.cobaltBlue, modifier = Modifier.size(20.dp))
                        Text("$upperExt Document Viewer", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ext.cobaltBlue)
                    }
                    Row {
                        if (upperExt != "RTF") {
                            TextButton(onClick = { showZipInspector = !showZipInspector }) {
                                Icon(Icons.Outlined.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(if (showZipInspector) " Hide" else " ZIP", style = MonoSmallStyle)
                            }
                        }
                        TextButton(onClick = onOpenExternal) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, tint = ext.emeraldPulse, modifier = Modifier.size(15.dp))
                            Text(" App", style = MonoSmallStyle, color = ext.emeraldPulse)
                        }
                    }
                }
                HorizontalDivider(color = ext.borderSubtle)

                when {
                    loading -> Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ext.emeraldPulse)
                    }
                    parsed is ParsedDocument.Paragraphs -> {
                        val doc = parsed as ParsedDocument.Paragraphs
                        if (doc.embeddedMediaCount > 0) {
                            Text("${doc.embeddedMediaCount} embedded media asset(s) inside package", style = MonoSmallStyle.copy(fontSize = 9.5.sp), color = ext.cyanPulse)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (doc.lines.isEmpty()) {
                                Text("(No extractable text found in document)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                doc.lines.forEach { para ->
                                    Text(para, style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp), color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                    parsed is ParsedDocument.Spreadsheet -> {
                        val wb = parsed as ParsedDocument.Spreadsheet
                        var selectedSheet by remember { mutableIntStateOf(0) }
                        if (wb.sheets.isEmpty()) {
                            Text("(Empty workbook)", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                wb.sheets.forEachIndexed { idx, (name, _) ->
                                    val active = idx == selectedSheet
                                    Surface(
                                        onClick = { selectedSheet = idx },
                                        shape = CircleShape,
                                        color = if (active) ext.emeraldPulse.copy(alpha = 0.18f) else Color.Transparent,
                                        border = BorderStroke(1.dp, if (active) ext.emeraldPulse else ext.borderSubtle),
                                    ) {
                                        Text(name, style = MonoSmallStyle.copy(fontSize = 10.sp), color = if (active) ext.emeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                }
                            }
                            val rows = wb.sheets[selectedSheet].second
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 340.dp)
                                    .verticalScroll(rememberScrollState())
                                    .horizontalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                rows.take(100).forEachIndexed { rIdx, cols ->
                                    Row(
                                        modifier = Modifier
                                            .background(if (rIdx == 0) ext.cobaltBlue.copy(alpha = 0.18f) else if (rIdx % 2 == 0) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent)
                                            .padding(vertical = 4.dp),
                                    ) {
                                        cols.forEach { cell ->
                                            Text(
                                                text = cell,
                                                style = MonoSmallStyle.copy(fontSize = 10.5.sp, fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.width(120.dp).padding(horizontal = 6.dp),
                                                maxLines = 2,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    parsed is ParsedDocument.Slides -> {
                        val deck = parsed as ParsedDocument.Slides
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            deck.slides.forEach { (title, bullets) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, ext.borderSubtle),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(title, style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = ext.amberWarning)
                                        bullets.forEach { b ->
                                            Text("• $b", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    parsed is ParsedDocument.Failure -> {
                        Text((parsed as ParsedDocument.Failure).message, style = MaterialTheme.typography.bodySmall, color = ext.dangerRed)
                    }
                }
            }
        }

        if (showZipInspector) {
            ArchiveViewerCard(item = item, fileEngine = fileEngine, onExtractAll = onExtractArchive, onToast = onToast)
        }
    }
}

private fun parseDocx(file: File): ParsedDocument.Paragraphs {
    ZipFile(file).use { zf ->
        val entry = zf.getEntry("word/document.xml") ?: return ParsedDocument.Paragraphs("DOCX", listOf("Missing word/document.xml"))
        val mediaCount = zf.entries().asSequence().count { it.name.startsWith("word/media/") && !it.isDirectory }
        val xml = zf.getInputStream(entry).bufferedReader(Charsets.UTF_8).readText()
        val paragraphs = extractXmlParagraphs(xml, paragraphTag = "p", textTag = "t")
        return ParsedDocument.Paragraphs("DOCX", paragraphs, mediaCount)
    }
}

private fun parsePptx(file: File): ParsedDocument.Slides {
    ZipFile(file).use { zf ->
        val slideEntries = zf.entries().asSequence()
            .filter { it.name.matches(Regex("ppt/slides/slide\\d+\\.xml")) }
            .sortedBy { it.name.filter(Char::isDigit).toIntOrNull() ?: 0 }
            .toList()
        val slides = slideEntries.mapIndexed { idx, e ->
            val xml = zf.getInputStream(e).bufferedReader(Charsets.UTF_8).readText()
            val lines = extractXmlParagraphs(xml, paragraphTag = "p", textTag = "t")
            "Slide ${idx + 1}" to lines
        }
        return ParsedDocument.Slides(slides)
    }
}

private fun parseXlsx(file: File): ParsedDocument.Spreadsheet {
    ZipFile(file).use { zf ->
        val shared = zf.getEntry("xl/sharedStrings.xml")?.let { e ->
            val xml = zf.getInputStream(e).bufferedReader(Charsets.UTF_8).readText()
            extractXmlParagraphs(xml, paragraphTag = "si", textTag = "t")
        }.orEmpty()

        val sheetEntries = zf.entries().asSequence()
            .filter { it.name.matches(Regex("xl/worksheets/sheet\\d+\\.xml")) }
            .sortedBy { it.name.filter(Char::isDigit).toIntOrNull() ?: 0 }
            .take(5)
            .toList()

        val sheets = sheetEntries.mapIndexed { idx, e ->
            val xml = zf.getInputStream(e).bufferedReader(Charsets.UTF_8).readText()
            "Sheet ${idx + 1}" to parseSheetXml(xml, shared)
        }
        return ParsedDocument.Spreadsheet(sheets)
    }
}

private fun parseSheetXml(xml: String, shared: List<String>): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
    val parser = factory.newPullParser().apply { setInput(StringReader(xml)) }
    var currentRow: MutableList<String>? = null
    var cellType: String? = null
    var inValue = false
    var cellBuf = StringBuilder()

    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT && rows.size < 120) {
        when (event) {
            XmlPullParser.START_TAG -> when (parser.name) {
                "row" -> currentRow = mutableListOf()
                "c" -> {
                    cellType = parser.getAttributeValue(null, "t")
                    cellBuf = StringBuilder()
                }
                "v", "t" -> inValue = true
            }
            XmlPullParser.TEXT -> if (inValue) cellBuf.append(parser.text)
            XmlPullParser.END_TAG -> when (parser.name) {
                "v", "t" -> inValue = false
                "c" -> {
                    val raw = cellBuf.toString()
                    val value = if (cellType == "s") {
                        shared.getOrNull(raw.toIntOrNull() ?: -1) ?: raw
                    } else raw
                    currentRow?.add(value)
                }
                "row" -> {
                    if (!currentRow.isNullOrEmpty()) rows.add(currentRow!!)
                    currentRow = null
                }
            }
        }
        event = parser.next()
    }
    return rows
}

private fun parseOdf(file: File, label: String): ParsedDocument.Paragraphs {
    ZipFile(file).use { zf ->
        val entry = zf.getEntry("content.xml") ?: return ParsedDocument.Paragraphs(label, listOf("Missing content.xml"))
        val xml = zf.getInputStream(entry).bufferedReader(Charsets.UTF_8).readText()
        return ParsedDocument.Paragraphs(label, extractXmlParagraphs(xml, paragraphTag = "p", textTag = "p"))
    }
}

private fun parseEpub(file: File): ParsedDocument.Paragraphs {
    ZipFile(file).use { zf ->
        val chapters = zf.entries().asSequence()
            .filter { !it.isDirectory && (it.name.endsWith(".xhtml", true) || it.name.endsWith(".html", true)) }
            .sortedBy { it.name }
            .take(6)
            .toList()
        val lines = mutableListOf<String>()
        chapters.forEach { e ->
            val raw = zf.getInputStream(e).bufferedReader(Charsets.UTF_8).readText()
            val plain = raw.replace(Regex("<(script|style)[^>]*>.*?</(script|style)>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), " ")
                .replace(Regex("<[^>]+>"), "\n")
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            lines.add("— ${e.name.substringAfterLast('/')} —")
            lines.addAll(plain.take(80))
        }
        return ParsedDocument.Paragraphs("EPUB", lines)
    }
}

private fun parseRtf(file: File): ParsedDocument.Paragraphs {
    val raw = file.readText(Charsets.UTF_8)
    val stripped = raw
        .replace(Regex("\\\\par[d]?\\b"), "\n")
        .replace(Regex("\\\\tab\\b"), "\t")
        .replace(Regex("\\\\[a-zA-Z]+-?\\d* ?"), "")
        .replace("{", "")
        .replace("}", "")
        .lines()
        .map { it.trim() }
        .filter { it.isNotBlank() }
    return ParsedDocument.Paragraphs("RTF", stripped.take(300))
}

private fun extractXmlParagraphs(xml: String, paragraphTag: String, textTag: String): List<String> {
    val out = mutableListOf<String>()
    val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
    val parser = factory.newPullParser().apply { setInput(StringReader(xml)) }
    var inPara = false
    var inText = false
    var buf = StringBuilder()

    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT && out.size < 400) {
        when (event) {
            XmlPullParser.START_TAG -> {
                if (parser.name == paragraphTag) {
                    inPara = true
                    buf = StringBuilder()
                }
                if (parser.name == textTag) inText = true
            }
            XmlPullParser.TEXT -> {
                if (inPara && inText) buf.append(parser.text)
            }
            XmlPullParser.END_TAG -> {
                if (parser.name == textTag) inText = false
                if (parser.name == paragraphTag) {
                    val line = buf.toString().trim()
                    if (line.isNotEmpty()) out.add(line)
                    inPara = false
                }
            }
        }
        event = parser.next()
    }
    return out
}
