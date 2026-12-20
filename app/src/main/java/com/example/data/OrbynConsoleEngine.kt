package com.example.data

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Deterministic local storage command engine. Executes genuine filesystem and
 * volume operations directly against the active directory/volume with structured
 * JSON output and execution timing. Zero simulated or fake responses.
 */
class OrbynConsoleEngine(
    private val fileEngine: OrbynFileEngine,
) {
    data class ExecutionResult(
        val entry: ConsoleEntry,
        val mutatedFilesystem: Boolean = false,
        val scannedDuplicates: List<DuplicateSet>? = null,
    )

    fun execute(
        rawInput: String,
        activeVolume: StorageVolumeInfo,
        currentPath: String,
        allVolumes: List<StorageVolumeInfo>,
        indexedItems: List<OrbynItem>,
        bookmarks: Set<String>,
    ): ExecutionResult {
        val trimmed = rawInput.trim()
        val startNs = System.nanoTime()
        val timeLabel = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

        if (trimmed.isEmpty()) {
            return ExecutionResult(
                entry = ConsoleEntry(
                    id = nextId(),
                    command = "",
                    status = "INFO",
                    durationMs = 0L,
                    summary = "Type 'help' to see available real storage commands.",
                    jsonOutput = """{"commands": ["help","ls","pwd","volumes","du","mkdir","touch","cat","stat","hash","rm","zip","find","dup"]}""",
                    timestampLabel = timeLabel,
                ),
            )
        }

        val parts = splitArgs(trimmed)
        val cmd = parts.first().lowercase(Locale.US)
        val argStr = trimmed.drop(cmd.length).trim()

        return try {
            val result = when (cmd) {
                "help", "?" -> ExecutionResult(
                    entry = ConsoleEntry(
                        id = nextId(),
                        command = trimmed,
                        status = "OK",
                        durationMs = elapsedMs(startNs),
                        summary = "14 real local storage commands ready.",
                        jsonOutput = buildJson(
                            "help" to listOf(
                                "pwd" to "Show active volume & OS path",
                                "ls" to "List real entries in current directory",
                                "volumes | df" to "Capacity report for Internal, SD, USB & SAF",
                                "du" to "Indexed byte usage by category",
                                "mkdir <name>" to "Create real folder in current directory",
                                "touch <name> [text]" to "Create real file in current directory",
                                "cat <name>" to "Read first 1.5KB of a text file",
                                "stat <name>" to "Inspect metadata & permissions",
                                "hash <name>" to "Compute real SHA-256 digest",
                                "zip <name>" to "Compress item into .zip archive",
                                "rm <name>" to "Delete file/folder permanently",
                                "find <query>" to "Search indexed items across volumes",
                                "dup" to "Scan real SHA-256 duplicates",
                            ),
                        ),
                        timestampLabel = timeLabel,
                    ),
                )

                "pwd" -> ExecutionResult(
                    entry = ConsoleEntry(
                        id = nextId(),
                        command = trimmed,
                        status = "OK",
                        durationMs = elapsedMs(startNs),
                        summary = "${activeVolume.label} · $currentPath",
                        jsonOutput = """{
  "volume": "${esc(activeVolume.label)}",
  "kind": "${activeVolume.kind.name}",
  "path": "${esc(currentPath)}",
  "writable": ${activeVolume.isWritable},
  "free": "${OrbynFileEngine.formatFileSize(activeVolume.freeBytes)}"
}""",
                        timestampLabel = timeLabel,
                    ),
                )

                "volumes", "df" -> {
                    val lines = allVolumes.joinToString(",\n") { v ->
                        """    {
      "label": "${esc(v.label)}",
      "kind": "${v.kind.name}",
      "root": "${esc(v.rootPath)}",
      "used_pct": ${v.usedPercent},
      "free": "${OrbynFileEngine.formatFileSize(v.freeBytes)}",
      "total": "${OrbynFileEngine.formatFileSize(v.totalBytes)}",
      "writable": ${v.isWritable}
    }"""
                    }
                    ExecutionResult(
                        entry = ConsoleEntry(
                            id = nextId(),
                            command = trimmed,
                            status = "OK",
                            durationMs = elapsedMs(startNs),
                            summary = "Detected ${allVolumes.size} mounted storage volumes.",
                            jsonOutput = "{\n  \"volumes\": [\n$lines\n  ]\n}",
                            timestampLabel = timeLabel,
                        ),
                    )
                }

                "ls", "dir" -> {
                    val entries = fileEngine.listDirectory(activeVolume, currentPath, bookmarks)
                    val shown = entries.take(20)
                    val rows = shown.joinToString(",\n") { item ->
                        """    { "name": "${esc(item.name)}", "type": "${if (item.isFolder) "dir" else "file"}", "size": "${item.sizeLabel}", "perm": "${item.accessLabel}" }"""
                    }
                    val tail = if (entries.size > 20) "\n  \"truncated\": ${entries.size - 20}," else ""
                    ExecutionResult(
                        entry = ConsoleEntry(
                            id = nextId(),
                            command = trimmed,
                            status = "OK",
                            durationMs = elapsedMs(startNs),
                            summary = "${entries.size} entries in $currentPath",
                            jsonOutput = "{\n  \"path\": \"${esc(currentPath)}\",\n  \"count\": ${entries.size},$tail\n  \"entries\": [\n$rows\n  ]\n}",
                            timestampLabel = timeLabel,
                        ),
                    )
                }

                "du" -> {
                    val breakdown = fileEngine.computeStorageBreakdown(indexedItems, allVolumes)
                    ExecutionResult(
                        entry = ConsoleEntry(
                            id = nextId(),
                            command = trimmed,
                            status = "OK",
                            durationMs = elapsedMs(startNs),
                            summary = "Indexed ${OrbynFileEngine.formatFileSize(breakdown.totalIndexedBytes)} across ${indexedItems.count { !it.isFolder }} files.",
                            jsonOutput = """{
  "device_used": "${OrbynFileEngine.formatFileSize(breakdown.deviceUsedBytes)}",
  "device_free": "${OrbynFileEngine.formatFileSize(breakdown.deviceFreeBytes)}",
  "indexed_media": "${OrbynFileEngine.formatFileSize(breakdown.mediaBytes)}",
  "indexed_docs": "${OrbynFileEngine.formatFileSize(breakdown.docsBytes)}",
  "indexed_archives": "${OrbynFileEngine.formatFileSize(breakdown.archiveBytes)}",
  "indexed_other": "${OrbynFileEngine.formatFileSize(breakdown.otherBytes)}",
  "sd_card_present": ${breakdown.hasSdCard}
}""",
                            timestampLabel = timeLabel,
                        ),
                    )
                }

                "mkdir" -> {
                    require(argStr.isNotBlank()) { "Usage: mkdir <folder_name>" }
                    val created = fileEngine.createFolder(activeVolume, currentPath, argStr)
                    ExecutionResult(
                        entry = ConsoleEntry(
                            id = nextId(),
                            command = trimmed,
                            status = "OK",
                            durationMs = elapsedMs(startNs),
                            summary = "Created folder '${argStr}' in ${activeVolume.label}.",
                            jsonOutput = """{ "action": "mkdir", "created": "${esc(created)}", "volume": "${esc(activeVolume.label)}" }""",
                            timestampLabel = timeLabel,
                        ),
                        mutatedFilesystem = true,
                    )
                }

                "touch" -> {
                    require(parts.size >= 2) { "Usage: touch <filename> [optional text]" }
                    val name = parts[1]
                    val content = if (parts.size > 2) trimmed.substringAfter(name).trim() else ""
                    val created = fileEngine.createTextFile(activeVolume, currentPath, name, content)
                    ExecutionResult(
                        entry = ConsoleEntry(
                            id = nextId(),
                            command = trimmed,
                            status = "OK",
                            durationMs = elapsedMs(startNs),
                            summary = "Wrote ${content.toByteArray(Charsets.UTF_8).size} B to '$name'.",
                            jsonOutput = """{ "action": "touch", "file": "${esc(created)}", "bytes": ${content.toByteArray(Charsets.UTF_8).size} }""",
                            timestampLabel = timeLabel,
                        ),
                        mutatedFilesystem = true,
                    )
                }

                "stat" -> {
                    require(argStr.isNotBlank()) { "Usage: stat <filename>" }
                    val target = findInCurrentDir(activeVolume, currentPath, argStr, bookmarks)
                        ?: error("Not found in current folder: $argStr")
                    ExecutionResult(
                        entry = ConsoleEntry(
                            id = nextId(),
                            command = trimmed,
                            status = "OK",
                            durationMs = elapsedMs(startNs),
                            summary = "${target.name} · ${target.sizeLabel} · ${target.accessLabel}",
                            jsonOutput = """{
  "name": "${esc(target.name)}",
  "is_folder": ${target.isFolder},
  "size_bytes": ${target.sizeBytes},
  "mime": "${esc(target.mimeType)}",
  "perm": "${target.accessLabel}",
  "modified": "${esc(target.modifiedDateFull)}",
  "path": "${esc(target.fullPath)}"
}""",
                            timestampLabel = timeLabel,
                        ),
                    )
                }

                "cat" -> {
                    require(argStr.isNotBlank()) { "Usage: cat <filename>" }
                    val target = findInCurrentDir(activeVolume, currentPath, argStr, bookmarks)
                        ?: error("Not found in current folder: $argStr")
                    require(!target.isFolder) { "$argStr is a directory" }
                    val text = fileEngine.readTextContent(target, maxBytes = 1500)
                    ExecutionResult(
                        entry = ConsoleEntry(
                            id = nextId(),
                            command = trimmed,
                            status = "OK",
                            durationMs = elapsedMs(startNs),
                            summary = "Read ${text.length} chars from ${target.name}.",
                            jsonOutput = text.ifBlank { "(empty file)" },
                            timestampLabel = timeLabel,
                        ),
                    )
                }

                "hash", "sha256" -> {
                    require(argStr.isNotBlank()) { "Usage: hash <filename>" }
                    val target = findInCurrentDir(activeVolume, currentPath, argStr, bookmarks)
                        ?: error("Not found in current folder: $argStr")
                    require(!target.isFolder) { "Cannot hash a directory" }
                    val digest = fileEngine.computeSha256(target)
                    ExecutionResult(
                        entry = ConsoleEntry(
                            id = nextId(),
                            command = trimmed,
                            status = "OK",
                            durationMs = elapsedMs(startNs),
                            summary = "SHA-256 computed for ${target.name}.",
                            jsonOutput = """{
  "file": "${esc(target.name)}",
  "size_bytes": ${target.sizeBytes},
  "sha256": "$digest"
}""",
                            timestampLabel = timeLabel,
                        ),
                    )
                }

                "zip" -> {
                    require(argStr.isNotBlank()) { "Usage: zip <name>" }
                    val target = findInCurrentDir(activeVolume, currentPath, argStr, bookmarks)
                        ?: error("Not found in current folder: $argStr")
                    val out = fileEngine.createZipArchive(target)
                    ExecutionResult(
                        entry = ConsoleEntry(
                            id = nextId(),
                            command = trimmed,
                            status = "OK",
                            durationMs = elapsedMs(startNs),
                            summary = "Created archive ${out.name} (${OrbynFileEngine.formatFileSize(out.length())}).",
                            jsonOutput = """{ "action": "zip", "archive": "${esc(out.absolutePath)}", "bytes": ${out.length()} }""",
                            timestampLabel = timeLabel,
                        ),
                        mutatedFilesystem = true,
                    )
                }

                "rm" -> {
                    require(argStr.isNotBlank()) { "Usage: rm <name>" }
                    val target = findInCurrentDir(activeVolume, currentPath, argStr, bookmarks)
                        ?: error("Not found in current folder: $argStr")
                    fileEngine.deleteItem(target)
                    ExecutionResult(
                        entry = ConsoleEntry(
                            id = nextId(),
                            command = trimmed,
                            status = "OK",
                            durationMs = elapsedMs(startNs),
                            summary = "Deleted ${target.name}.",
                            jsonOutput = """{ "action": "rm", "deleted": "${esc(target.fullPath)}" }""",
                            timestampLabel = timeLabel,
                        ),
                        mutatedFilesystem = true,
                    )
                }

                "find" -> {
                    require(argStr.isNotBlank()) { "Usage: find <query>" }
                    val q = argStr.lowercase(Locale.US)
                    val hits = indexedItems.filter {
                        it.name.lowercase(Locale.US).contains(q) ||
                            it.parentPath.lowercase(Locale.US).contains(q) ||
                            it.searchSnippet.lowercase(Locale.US).contains(q)
                    }.take(15)
                    val rows = hits.joinToString(",\n") { h ->
                        """    { "name": "${esc(h.name)}", "source": "${esc(h.sourceLabel)}", "size": "${h.sizeLabel}" }"""
                    }
                    ExecutionResult(
                        entry = ConsoleEntry(
                            id = nextId(),
                            command = trimmed,
                            status = "OK",
                            durationMs = elapsedMs(startNs),
                            summary = "Found ${hits.size} matches for '$argStr'.",
                            jsonOutput = "{\n  \"query\": \"${esc(argStr)}\",\n  \"matches\": [\n$rows\n  ]\n}",
                            timestampLabel = timeLabel,
                        ),
                    )
                }

                "dup" -> {
                    val dupSets = fileEngine.scanDuplicates(indexedItems)
                    val reclaim = dupSets.sumOf { it.reclaimableBytes }
                    val rows = dupSets.take(8).joinToString(",\n") { d ->
                        """    { "sha256": "${d.hash.take(12)}…", "copies": ${d.items.size}, "reclaimable": "${OrbynFileEngine.formatFileSize(d.reclaimableBytes)}" }"""
                    }
                    ExecutionResult(
                        entry = ConsoleEntry(
                            id = nextId(),
                            command = trimmed,
                            status = "OK",
                            durationMs = elapsedMs(startNs),
                            summary = if (dupSets.isEmpty()) "No duplicate files found." else "${dupSets.size} duplicate groups (${OrbynFileEngine.formatFileSize(reclaim)} reclaimable).",
                            jsonOutput = "{\n  \"groups\": ${dupSets.size},\n  \"reclaimable\": \"${OrbynFileEngine.formatFileSize(reclaim)}\",\n  \"sets\": [\n$rows\n  ]\n}",
                            timestampLabel = timeLabel,
                        ),
                        scannedDuplicates = dupSets,
                    )
                }

                else -> ExecutionResult(
                    entry = ConsoleEntry(
                        id = nextId(),
                        command = trimmed,
                        status = "ERR",
                        durationMs = elapsedMs(startNs),
                        summary = "Unknown command '$cmd'. Type 'help' for real commands.",
                        jsonOutput = """{ "error": "unknown_command", "cmd": "${esc(cmd)}" }""",
                        timestampLabel = timeLabel,
                        isError = true,
                    ),
                )
            }
            result
        } catch (t: Throwable) {
            ExecutionResult(
                entry = ConsoleEntry(
                    id = nextId(),
                    command = trimmed,
                    status = "ERR",
                    durationMs = elapsedMs(startNs),
                    summary = t.message ?: "Operation failed",
                    jsonOutput = """{ "error": "${esc(t::class.simpleName ?: "Exception")}", "message": "${esc(t.message ?: "failed")}" }""",
                    timestampLabel = timeLabel,
                    isError = true,
                ),
            )
        }
    }

    private fun findInCurrentDir(
        volume: StorageVolumeInfo,
        currentPath: String,
        targetName: String,
        bookmarks: Set<String>,
    ): OrbynItem? {
        val entries = fileEngine.listDirectory(volume, currentPath, bookmarks)
        return entries.firstOrNull { it.name.equals(targetName, ignoreCase = false) }
            ?: entries.firstOrNull { it.name.equals(targetName, ignoreCase = true) }
    }

    private fun buildJson(vararg pairs: Pair<String, List<Pair<String, String>>>): String {
        val body = pairs.joinToString(",\n") { (k, items) ->
            val inner = items.joinToString(",\n") { (ck, cv) ->
                """    "${esc(ck)}": "${esc(cv)}""""
            }
            """  "$k": {
$inner
  }"""
        }
        return "{\n$body\n}"
    }

    private fun splitArgs(input: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuote = false
        for (ch in input) {
            when {
                ch == '"' -> inQuote = !inQuote
                ch.isWhitespace() && !inQuote -> {
                    if (sb.isNotEmpty()) {
                        out.add(sb.toString())
                        sb.clear()
                    }
                }
                else -> sb.append(ch)
            }
        }
        if (sb.isNotEmpty()) out.add(sb.toString())
        return out
    }

    private fun esc(s: String): String = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
    private fun elapsedMs(startNs: Long): Long = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
    private fun nextId(): String = "cmd_${UUID.randomUUID().toString().take(8)}"
}
