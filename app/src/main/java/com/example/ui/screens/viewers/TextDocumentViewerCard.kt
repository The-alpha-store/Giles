package com.example.ui.screens.viewers

import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatAlignLeft
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WrapText
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.OrbynFileEngine
import com.example.data.OrbynItem
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.OrbynThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private enum class TextViewMode(val label: String) {
    SOURCE("Code"),
    RENDERED("Preview"),
    EDIT("Edit"),
}

@Composable
fun TextDocumentViewerCard(
    item: OrbynItem,
    fileEngine: OrbynFileEngine,
    onSave: (String) -> Unit,
) {
    val ext = OrbynThemeTokens.colors
    val upperExt = item.extension.uppercase(Locale.US)
    val supportsPreview = upperExt in setOf("MD", "MARKDOWN", "CSV", "TSV", "JSON", "HTML", "HTM")

    var content by remember(item.id, item.modifiedMillis) { mutableStateOf("") }
    var loading by remember(item.id, item.modifiedMillis) { mutableStateOf(true) }
    var viewMode by remember(item.id) {
        mutableStateOf(if (upperExt in setOf("MD", "MARKDOWN", "CSV")) TextViewMode.RENDERED else TextViewMode.SOURCE)
    }
    var showLineNumbers by remember(item.id) { mutableStateOf(true) }
    var wordWrap by remember(item.id) { mutableStateOf(upperExt in setOf("TXT", "MD", "MARKDOWN", "LOG")) }
    var searchOpen by remember(item.id) { mutableStateOf(false) }
    var searchQuery by remember(item.id) { mutableStateOf("") }
    var showFullscreen by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id, item.modifiedMillis) {
        loading = true
        content = withContext(Dispatchers.IO) {
            runCatching { fileEngine.readTextContent(item, maxBytes = 256_000) }.getOrDefault("Unable to read file.")
        }
        loading = false
    }

    val lines = remember(content) { content.lines() }
    val matchCount = remember(content, searchQuery) {
        if (searchQuery.isBlank()) 0 else Regex(Regex.escape(searchQuery), RegexOption.IGNORE_CASE).findAll(content).count()
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, ext.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            // Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    "${upperExt.ifBlank { "TXT" }} · ${lines.size}L",
                    style = MonoSmallStyle.copy(fontSize = 10.sp),
                    color = ext.emeraldPulse,
                    modifier = Modifier.padding(end = 4.dp),
                )
                if (supportsPreview) {
                    ModeChip("Preview", viewMode == TextViewMode.RENDERED) { viewMode = TextViewMode.RENDERED }
                }
                ModeChip("Code", viewMode == TextViewMode.SOURCE) { viewMode = TextViewMode.SOURCE }
                if (item.isWritable) {
                    if (viewMode == TextViewMode.EDIT) {
                        TextButton(onClick = { onSave(content); viewMode = TextViewMode.SOURCE }) {
                            Icon(Icons.Outlined.Save, contentDescription = null, tint = ext.emeraldPulse, modifier = Modifier.size(16.dp))
                            Text(" Save", color = ext.emeraldPulse, style = MonoSmallStyle)
                        }
                    } else {
                        ModeChip("Edit", false) { viewMode = TextViewMode.EDIT }
                    }
                }
                IconButton(onClick = { searchOpen = !searchOpen }) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search inside file", tint = if (searchOpen) ext.emeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { showLineNumbers = !showLineNumbers }) {
                    Icon(Icons.Outlined.FormatAlignLeft, contentDescription = "Toggle line numbers", tint = if (showLineNumbers) ext.cyanPulse else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { wordWrap = !wordWrap }) {
                    Icon(Icons.Outlined.WrapText, contentDescription = "Toggle word wrap", tint = if (wordWrap) ext.cyanPulse else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { showFullscreen = true }) {
                    Icon(Icons.Outlined.Fullscreen, contentDescription = "Fullscreen viewer", tint = ext.emeraldPulse, modifier = Modifier.size(18.dp))
                }
            }

            if (searchOpen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ext.glassSurface)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = ext.emeraldPulse, modifier = Modifier.size(16.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MonoSmallStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(ext.emeraldPulse),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        if (searchQuery.isBlank()) "Find…" else "$matchCount hits",
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = ext.emeraldPulse,
                    )
                    IconButton(onClick = { searchQuery = ""; searchOpen = false }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close search", modifier = Modifier.size(14.dp))
                    }
                }
            }

            HorizontalDivider(color = ext.borderSubtle)

            when {
                loading -> Box(modifier = Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ext.emeraldPulse)
                }
                viewMode == TextViewMode.EDIT -> {
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        textStyle = MonoSmallStyle.copy(color = MaterialTheme.colorScheme.onSurface, lineHeight = 17.sp),
                        minLines = 10,
                        maxLines = 22,
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                    )
                }
                viewMode == TextViewMode.RENDERED && supportsPreview -> {
                    RenderedSpecialContent(upperExt, content, modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp))
                }
                else -> {
                    CodeTextBlock(
                        content = content,
                        upperExt = upperExt,
                        showLineNumbers = showLineNumbers,
                        wordWrap = wordWrap,
                        searchQuery = searchQuery,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                    )
                }
            }
        }
    }

    if (showFullscreen) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(ext.navSurface).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text("${lines.size} lines · ${item.sizeLabel}", style = MonoSmallStyle.copy(fontSize = 10.sp), color = ext.emeraldPulse)
                    }
                    Row {
                        if (supportsPreview) {
                            IconButton(onClick = {
                                viewMode = if (viewMode == TextViewMode.RENDERED) TextViewMode.SOURCE else TextViewMode.RENDERED
                            }) {
                                Icon(Icons.Outlined.Visibility, contentDescription = "Toggle preview", tint = ext.cyanPulse)
                            }
                        }
                        if (item.isWritable) {
                            IconButton(onClick = {
                                viewMode = if (viewMode == TextViewMode.EDIT) {
                                    onSave(content); TextViewMode.SOURCE
                                } else TextViewMode.EDIT
                            }) {
                                Icon(
                                    if (viewMode == TextViewMode.EDIT) Icons.Outlined.Save else Icons.Outlined.Edit,
                                    contentDescription = "Edit or save",
                                    tint = ext.emeraldPulse,
                                )
                            }
                        }
                        IconButton(onClick = { showFullscreen = false }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close", tint = ext.emeraldPulse)
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        viewMode == TextViewMode.EDIT -> OutlinedTextField(
                            value = content,
                            onValueChange = { content = it },
                            textStyle = MonoSmallStyle.copy(color = MaterialTheme.colorScheme.onSurface, lineHeight = 18.sp),
                            modifier = Modifier.fillMaxSize().padding(12.dp),
                        )
                        viewMode == TextViewMode.RENDERED && supportsPreview -> RenderedSpecialContent(upperExt, content, Modifier.fillMaxSize())
                        else -> CodeTextBlock(content, upperExt, showLineNumbers, wordWrap, searchQuery, Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val ext = OrbynThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) ext.emeraldPulse.copy(alpha = 0.16f) else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) ext.emeraldPulse else ext.borderSubtle),
    ) {
        Text(
            label,
            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
            color = if (selected) ext.emeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun CodeTextBlock(
    content: String,
    upperExt: String,
    showLineNumbers: Boolean,
    wordWrap: Boolean,
    searchQuery: String,
    modifier: Modifier = Modifier,
) {
    val ext = OrbynThemeTokens.colors
    val displayText = if (content.isEmpty()) "(Empty file)" else content
    val highlighted = remember(displayText, upperExt, searchQuery, ext) {
        highlightCode(
            text = displayText,
            query = searchQuery,
            keywordColor = ext.electricViolet,
            stringColor = ext.emeraldPulse,
            commentColor = Color(0xFF6B847B),
            numberColor = ext.amberWarning,
            hitBg = ext.amberWarning.copy(alpha = 0.35f),
        )
    }
    val lines = remember(displayText) { displayText.lines() }
    val vScroll = rememberScrollState()
    val hScroll = rememberScrollState()

    Row(
        modifier = modifier
            .verticalScroll(vScroll)
            .let { if (!wordWrap) it.horizontalScroll(hScroll) else it }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showLineNumbers) {
            Text(
                text = lines.indices.joinToString("\n") { "${it + 1}" },
                style = MonoSmallStyle.copy(fontSize = 11.sp, lineHeight = 16.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            )
        }
        Text(
            text = highlighted,
            style = MonoSmallStyle.copy(fontSize = 11.5.sp, lineHeight = 16.5.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun RenderedSpecialContent(upperExt: String, content: String, modifier: Modifier = Modifier) {
    val ext = OrbynThemeTokens.colors
    when (upperExt) {
        "MD", "MARKDOWN" -> {
            Column(
                modifier = modifier.verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                content.lines().forEach { line ->
                    when {
                        line.startsWith("### ") -> Text(line.removePrefix("### "), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ext.cyanPulse)
                        line.startsWith("## ") -> Text(line.removePrefix("## "), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ext.emeraldPulse)
                        line.startsWith("# ") -> Text(line.removePrefix("# "), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                        line.trimStart().startsWith("- [x]") || line.trimStart().startsWith("- [X]") -> Text("☑ ${line.substringAfter("]").trim()}", style = MaterialTheme.typography.bodySmall, color = ext.emeraldPulse)
                        line.trimStart().startsWith("- [ ]") -> Text("☐ ${line.substringAfter("]").trim()}", style = MaterialTheme.typography.bodySmall)
                        line.trimStart().startsWith("- ") || line.trimStart().startsWith("* ") -> Text("• ${line.trimStart().drop(2)}", style = MaterialTheme.typography.bodySmall)
                        line.trimStart().startsWith("> ") -> Text(line.trimStart().drop(2), style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic), color = ext.cyanPulse, modifier = Modifier.padding(start = 10.dp))
                        else -> Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        "CSV", "TSV" -> {
            val delim = if (upperExt == "TSV") '\t' else ','
            val rows = remember(content) { content.lines().take(120).map { it.split(delim) } }
            Column(
                modifier = modifier
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                rows.forEachIndexed { rIdx, cols ->
                    Row(
                        modifier = Modifier
                            .background(if (rIdx == 0) ext.emeraldPulse.copy(alpha = 0.16f) else if (rIdx % 2 == 0) ext.glassSurface else Color.Transparent)
                            .padding(vertical = 4.dp),
                    ) {
                        cols.forEach { cell ->
                            Text(
                                text = cell.trim().trim('"'),
                                style = MonoSmallStyle.copy(fontSize = 10.5.sp, fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal),
                                color = if (rIdx == 0) ext.emeraldPulse else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.width(120.dp).padding(horizontal = 6.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        "JSON" -> {
            val pretty = remember(content) {
                runCatching {
                    val t = content.trim()
                    if (t.startsWith("[")) JSONArray(t).toString(2) else JSONObject(t).toString(2)
                }.getOrDefault(content)
            }
            CodeTextBlock(pretty, "JSON", true, false, "", modifier)
        }
        "HTML", "HTM" -> {
            // Hardened offline HTML preview: JS disabled, file/content access disabled
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = false
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        loadDataWithBaseURL(null, content, "text/html", "UTF-8", null)
                    }
                },
                update = { wv -> wv.loadDataWithBaseURL(null, content, "text/html", "UTF-8", null) },
                modifier = modifier.height(340.dp),
            )
        }
        else -> CodeTextBlock(content, upperExt, true, true, "", modifier)
    }
}

private fun highlightCode(
    text: String,
    query: String,
    keywordColor: Color,
    stringColor: Color,
    commentColor: Color,
    numberColor: Color,
    hitBg: Color,
): AnnotatedString = buildAnnotatedString {
    append(text)
    if (text.length > 80_000) return@buildAnnotatedString

    val kwRegex = Regex("\\b(fun|val|var|class|object|if|else|when|for|while|return|import|package|def|const|let|function|SELECT|FROM|WHERE|true|false|null)\\b")
    kwRegex.findAll(text).forEach { m ->
        addStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
    }
    Regex("\"([^\"\\\\]|\\\\.)*\"").findAll(text).forEach { m ->
        addStyle(SpanStyle(color = stringColor), m.range.first, m.range.last + 1)
    }
    Regex("//[^\n]*|#[^\n]*").findAll(text).forEach { m ->
        addStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic), m.range.first, m.range.last + 1)
    }
    Regex("\\b\\d+(\\.\\d+)?\\b").findAll(text).forEach { m ->
        addStyle(SpanStyle(color = numberColor), m.range.first, m.range.last + 1)
    }
    if (query.isNotBlank()) {
        Regex(Regex.escape(query), RegexOption.IGNORE_CASE).findAll(text).forEach { m ->
            addStyle(SpanStyle(background = hitBg, fontWeight = FontWeight.Bold), m.range.first, m.range.last + 1)
        }
    }
}
