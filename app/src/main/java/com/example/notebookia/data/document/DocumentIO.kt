package com.example.notebookia.data.document

import android.content.ContentResolver
import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

internal enum class DocumentFormat(val extension: String, val mimeType: String, val label: String) {
    WORD("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "Word"),
    SPREADSHEET("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "Excel"),
    PDF("pdf", "application/pdf", "PDF"),
    TEXT("txt", "text/plain", "Metin"),
    CSV("csv", "text/csv", "CSV");

    companion object {
        fun fromFile(name: String, mimeType: String? = null): DocumentFormat {
            val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
            return when {
                ext == "docx" || mimeType == WORD.mimeType -> WORD
                ext == "xlsx" || mimeType == SPREADSHEET.mimeType -> SPREADSHEET
                ext == "pdf" || mimeType == PDF.mimeType -> PDF
                ext == "csv" || mimeType == CSV.mimeType -> CSV
                ext == "txt" || mimeType == "text/plain" -> TEXT
                else -> throw UnsupportedOperationException("Bu dosya türü desteklenmiyor.")
            }
        }
    }
}

internal data class EditableDocument(val title: String, val format: DocumentFormat, val content: String)

internal object DocumentIO {
    private const val MAX_SOURCE = 20 * 1024 * 1024
    private const val MAX_ENTRY = 8 * 1024 * 1024
    private const val MAX_UNCOMPRESSED = 32 * 1024 * 1024
    private const val MAX_ENTRIES = 128
    private const val MAX_CHARS = 1_000_000
    private const val MAX_ROWS = 500
    private const val MAX_COLUMNS = 40

    suspend fun read(context: Context, uri: Uri, fallbackTitle: String) =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val title = resolver.displayName(uri) ?: fallbackTitle
            val format = DocumentFormat.fromFile(title, resolver.getType(uri))
            require(format != DocumentFormat.PDF) { "PDF belgeleri çizim alanında açılır." }
            val bytes = resolver.openInputStream(uri)?.use { it.readBounded(MAX_SOURCE) }
                ?: throw IOException("Dosya okunamadı.")
            val content = when (format) {
                DocumentFormat.WORD -> readDocx(bytes)
                DocumentFormat.SPREADSHEET -> readXlsx(bytes)
                DocumentFormat.TEXT -> String(bytes, StandardCharsets.UTF_8).removePrefix("\uFEFF")
                DocumentFormat.CSV -> parseCsv(String(bytes, StandardCharsets.UTF_8).removePrefix("\uFEFF"))
                DocumentFormat.PDF -> error("Unreachable")
            }.take(MAX_CHARS)
            EditableDocument(title, format, content)
        }

    suspend fun write(
        resolver: ContentResolver,
        uri: Uri,
        format: DocumentFormat,
        title: String,
        content: String,
        fontSize: Int,
        bold: Boolean,
    ) = withContext(Dispatchers.IO) {
        require(content.length <= MAX_CHARS) { "Belge boyut sınırını aşıyor." }
        val output = resolver.openOutputStream(uri, "w") ?: throw IOException("Kaydetme hedefi açılamadı.")
        output.use { stream ->
            when (format) {
                DocumentFormat.WORD -> writeDocx(stream, content, fontSize, bold)
                DocumentFormat.SPREADSHEET -> writeXlsx(stream, content)
                DocumentFormat.PDF -> writePdf(stream, title, content, fontSize, bold)
                DocumentFormat.TEXT -> stream.write(content.toByteArray(StandardCharsets.UTF_8))
                DocumentFormat.CSV -> stream.write(serializeCsv(content).toByteArray(StandardCharsets.UTF_8))
            }
        }
    }

    private fun parseCsv(source: String): String {
        require(source.length <= MAX_CHARS) { "CSV dosyası çok büyük." }
        val rows = mutableListOf<MutableList<StringBuilder>>()
        var row = mutableListOf(StringBuilder())
        var cell = row.last()
        var quoted = false
        var index = 0
        while (index < source.length && rows.size < MAX_ROWS) {
            val char = source[index]
            when {
                char == '"' && quoted && source.getOrNull(index + 1) == '"' -> {
                    cell.append('"')
                    index++
                }
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> {
                    if (row.size < MAX_COLUMNS) {
                        row.add(StringBuilder())
                        cell = row.last()
                    }
                }
                (char == '\n' || char == '\r') && !quoted -> {
                    if (char == '\r' && source.getOrNull(index + 1) == '\n') index++
                    rows.add(row)
                    row = mutableListOf(StringBuilder())
                    cell = row.last()
                }
                else -> cell.append(char)
            }
            index++
            require(cell.length <= MAX_CHARS) { "CSV hücresi çok büyük." }
        }
        require(!quoted) { "CSV dosyasındaki tırnaklar eşleşmiyor." }
        if (row.size > 1 || row.firstOrNull()?.isNotEmpty() == true || rows.isEmpty()) rows.add(row)
        return rows.take(MAX_ROWS).joinToString("\n") { cells ->
            cells.take(MAX_COLUMNS).joinToString("\t") { it.toString() }
        }
    }

    private fun serializeCsv(content: String): String =
        content.lineSequence().take(MAX_ROWS).map { line ->
            line.split('\t').take(MAX_COLUMNS).joinToString(",") { value ->
                val startsWithFormula = when (value.trimStart().firstOrNull()) {
                    '=', '+', '-', '@' -> true
                    else -> false
                }
                val safeValue = if (startsWithFormula) "'" + value else value
                if (safeValue.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
                    "\"" + safeValue.replace("\"", "\"\"") + "\""
                } else safeValue
            }
        }.joinToString("\n")

    private fun readDocx(source: ByteArray): String {
        val xml = readZip(source)["word/document.xml"] ?: throw IOException("Word metni bulunamadı.")
        val parser = safeParser(xml)
        val result = StringBuilder()
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "t" -> result.append(parser.nextText())
                    "tab" -> result.append('\t')
                    "br", "cr" -> result.append('\n')
                }
            } else if (parser.eventType == XmlPullParser.END_TAG && parser.name == "p") {
                result.append('\n')
            }
            parser.next()
            require(result.length <= MAX_CHARS) { "Word metni çok büyük." }
        }
        return result.toString().trimEnd()
    }

    private fun readXlsx(source: ByteArray): String {
        val entries = readZip(source)
        val sheet = entries.entries.firstOrNull {
            it.key.matches(Regex("xl/worksheets/sheet[0-9]+\\.xml"))
        }?.value ?: throw IOException("Excel çalışma sayfası bulunamadı.")
        val strings = entries["xl/sharedStrings.xml"]?.let(::readSharedStrings).orEmpty()
        val parser = safeParser(sheet)
        val rows = sortedMapOf<Int, MutableMap<Int, String>>()
        var row = -1
        var lastRow = -1
        var col = -1
        var cellType = ""
        var value = StringBuilder()
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "row" -> {
                        row = (parser.getAttributeValue(null, "r")?.toIntOrNull()?.minus(1) ?: lastRow + 1)
                            .coerceIn(0, MAX_ROWS - 1)
                        lastRow = row
                    }
                    "c" -> {
                        col = columnIndex(parser.getAttributeValue(null, "r").orEmpty()).coerceIn(0, MAX_COLUMNS - 1)
                        cellType = parser.getAttributeValue(null, "t").orEmpty()
                        value = StringBuilder()
                    }
                    "v", "t" -> if (row >= 0 && col >= 0) value.append(parser.nextText())
                }
            } else if (parser.eventType == XmlPullParser.END_TAG && parser.name == "c") {
                if (row >= 0 && col >= 0) {
                    val raw = value.toString()
                    val cell = if (cellType == "s") strings.getOrNull(raw.toIntOrNull() ?: -1).orEmpty() else raw
                    rows.getOrPut(row) { sortedMapOf() }[col] = cell
                }
                col = -1
                cellType = ""
            }
            parser.next()
        }
        return rows.values.joinToString("\n") { cells ->
            (0..(cells.keys.maxOrNull() ?: -1)).joinToString("\t") { cells[it].orEmpty() }
        }
    }

    private fun readSharedStrings(xml: ByteArray): List<String> {
        val parser = safeParser(xml)
        val strings = mutableListOf<String>()
        var current: StringBuilder? = null
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "si" -> current = StringBuilder()
                    "t" -> current?.append(parser.nextText())
                }
            } else if (parser.eventType == XmlPullParser.END_TAG && parser.name == "si") {
                current?.let { strings += it.toString() }
                current = null
            }
            parser.next()
            require(strings.size <= MAX_ROWS * MAX_COLUMNS) { "Excel metin tablosu çok büyük." }
        }
        return strings
    }

    private fun columnIndex(reference: String): Int {
        var result = 0
        for (char in reference.takeWhile(Char::isLetter).uppercase(Locale.ROOT)) {
            result = result * 26 + (char - 'A' + 1)
            if (result > MAX_COLUMNS) return MAX_COLUMNS - 1
        }
        return (result - 1).coerceAtLeast(0)
    }

    private fun safeParser(xml: ByteArray) = Xml.newPullParser().apply {
        setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
        setInput(ByteArrayInputStream(xml), StandardCharsets.UTF_8.name())
    }

    private fun readZip(source: ByteArray): Map<String, ByteArray> {
        val result = mutableMapOf<String, ByteArray>()
        var total = 0
        var count = 0
        ZipInputStream(ByteArrayInputStream(source)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                require(++count <= MAX_ENTRIES) { "Belge çok fazla ZIP girdisi içeriyor." }
                if (!entry.isDirectory) {
                    val bytes = zip.readBounded(minOf(MAX_ENTRY, (MAX_UNCOMPRESSED - total).coerceAtLeast(1)))
                    total += bytes.size
                    if (entry.name == "word/document.xml" ||
                        entry.name == "xl/sharedStrings.xml" ||
                        entry.name.matches(Regex("xl/worksheets/sheet[0-9]+\\.xml"))
                    ) result[entry.name] = bytes
                }
                zip.closeEntry()
            }
        }
        return result
    }

    private fun writeDocx(output: OutputStream, content: String, fontSize: Int, bold: Boolean) {
        val size = (fontSize * 1.5f).toInt().coerceIn(16, 72)
        val boldTag = if (bold) "<w:b/>" else ""
        val paragraphs = content.split('\n').joinToString("") { line ->
            """<w:p><w:r><w:rPr>""" + boldTag + """<w:sz w:val=""" + size +
                """/></w:rPr><w:t xml:space="preserve">""" + xmlEscape(line) +
                """</w:t></w:r></w:p>"""
        }
        val doc = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$paragraphs<w:sectPr><w:pgSz w:w="11906" w:h="16838"/></w:sectPr></w:body></w:document>"""
        val types = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>"""
        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>"""
        ZipOutputStream(output).use { zip ->
            zip.putEntry("[Content_Types].xml", types)
            zip.putEntry("_rels/.rels", rels)
            zip.putEntry("word/document.xml", doc)
        }
    }



    private fun writeXlsx(output: OutputStream, content: String) {
        val rows = content.lineSequence().take(MAX_ROWS).mapIndexed { index, line ->
            val cells = line.split('\t').take(MAX_COLUMNS).mapIndexed { column, value ->
                val ref = columnName(column) + (index + 1)
                """<c r="$ref" t="inlineStr"><is><t xml:space="preserve">""" +
                    xmlEscape(value) + """</t></is></c>"""
            }.joinToString("")
            "<row r=\"" + (index + 1) + "\">" + cells + "</row>"
        }.joinToString("")
        val sheet = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>$rows</sheetData></worksheet>"""
        val workbook = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Sayfa1" sheetId="1" r:id="rId1"/></sheets></workbook>"""
        val types = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>"""
        val rootRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""
        val bookRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>"""
        ZipOutputStream(output).use { zip ->
            zip.putEntry("[Content_Types].xml", types)
            zip.putEntry("_rels/.rels", rootRels)
            zip.putEntry("xl/workbook.xml", workbook)
            zip.putEntry("xl/_rels/workbook.xml.rels", bookRels)
            zip.putEntry("xl/worksheets/sheet1.xml", sheet)
        }
    }

    private fun writePdf(output: OutputStream, title: String, content: String, fontSize: Int, bold: Boolean) {
        val width = 595
        val height = 842
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = fontSize.coerceIn(10, 24).toFloat()
            typeface = if (bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
            color = android.graphics.Color.rgb(28, 42, 54)
        }
        val heading = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 22f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            color = android.graphics.Color.rgb(20, 47, 67)
        }
        val lines = content.lineSequence().flatMap { wrapLine(it, body, width - 96f).asSequence() }.toList()
        val perPage = 48
        val pdf = PdfDocument()
        try {
            repeat(maxOf(1, (lines.size + perPage - 1) / perPage)) { pageIndex ->
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(width, height, pageIndex + 1).create())
                page.canvas.drawColor(android.graphics.Color.WHITE)
                if (pageIndex == 0) page.canvas.drawText(title.take(80), 48f, 50f, heading)
                val start = pageIndex * perPage
                val end = minOf(lines.size, start + perPage)
                for (index in start until end) {
                    page.canvas.drawText(lines[index], 48f, 84f + (index - start) * (body.textSize + 6f), body)
                }
                pdf.finishPage(page)
            }
            pdf.writeTo(output)
        } finally {
            pdf.close()
        }
    }

    private fun wrapLine(text: String, paint: Paint, width: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        val lines = mutableListOf<String>()
        var remaining = text
        while (remaining.isNotEmpty()) {
            val count = paint.breakText(remaining, true, width, null).coerceAtLeast(1)
            lines += remaining.take(count)
            remaining = remaining.drop(count)
        }
        return lines
    }

    private fun columnName(index: Int): String {
        var value = index + 1
        val out = StringBuilder()
        while (value > 0) {
            out.append(('A'.code + (value - 1) % 26).toChar())
            value = (value - 1) / 26
        }
        return out.reverse().toString()
    }

    private fun xmlEscape(value: String): String {
        val xmlSafe = value.filter { it == '\t' || it == '\n' || it == '\r' || it.code >= 0x20 }
        return xmlSafe.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    }

    private fun ZipOutputStream.putEntry(name: String, text: String) {
        putNextEntry(ZipEntry(name))
        write(text.toByteArray(StandardCharsets.UTF_8))
        closeEntry()
    }

    private fun ContentResolver.displayName(uri: Uri): String? =
        query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
            else null
        }

    private fun InputStream.readBounded(limit: Int): ByteArray {
        val output = ByteArrayOutputStream(minOf(8192, limit))
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            total += read
            require(total <= limit) { "Dosya boyut sınırını aşıyor." }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }
}
