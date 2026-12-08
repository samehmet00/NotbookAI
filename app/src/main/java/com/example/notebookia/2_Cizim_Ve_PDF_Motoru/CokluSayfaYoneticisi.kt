package com.example.notebookia._2_Cizim_Ve_PDF_Motoru

import java.util.UUID

/** Bu yönetici sayfa gezintisini, sayfa sonlarını ve kaydedilecek sayfa içeriklerini düzenler. */
internal object CokluSayfaYoneticisi {
    const val MAX_PAGE_COUNT = 2_000

    fun pageStartOffsets(noteText: String): List<Int> = buildList {
        add(0)
        var searchFrom = 0
        while (searchFrom <= noteText.length && size < MAX_PAGE_COUNT) {
            val markerAt = noteText.indexOf(LEGACY_PAGE_BREAK_MARKER, searchFrom)
            if (markerAt < 0) break
            var pageStart = markerAt + LEGACY_PAGE_BREAK_MARKER.length
            while (pageStart < noteText.length && noteText[pageStart] == '\n') pageStart++
            add(pageStart)
            searchFrom = pageStart
        }
    }

    fun blankPageSnapshots(pageCount: Int): List<BlankPageSnapshot> =
        List(pageCount.coerceIn(1, MAX_PAGE_COUNT)) {
            BlankPageSnapshot(UUID.randomUUID().toString(), "", emptyList(), emptyList())
        }

    fun splitLegacyNoteToPages(
        noteText: String,
        spans: List<WordTextSpan>,
        objects: List<WordDocumentObject>,
    ): List<BlankPageSnapshot> {
        if (!noteText.contains(LEGACY_PAGE_BREAK_MARKER)) {
            return listOf(BlankPageSnapshot(UUID.randomUUID().toString(), noteText, spans, objects))
        }
        val result = mutableListOf<BlankPageSnapshot>()
        var cursor = 0
        while (cursor <= noteText.length && result.size < MAX_PAGE_COUNT) {
            val nextBreak = noteText.indexOf(LEGACY_PAGE_BREAK_MARKER, cursor)
            val end = if (nextBreak >= 0) nextBreak else noteText.length
            val rawSlice = noteText.substring(cursor, end)
            val pageText = rawSlice.trim('\n')
            val leadingTrim = rawSlice.indexOfFirst { it != '\n' }.let { if (it < 0) 0 else it }
            val pageStart = cursor + leadingTrim
            val pageEnd = pageStart + pageText.length
            val pageSpans = spans.mapNotNull { span ->
                val start = maxOf(span.start, pageStart) - pageStart
                val finish = minOf(span.end, pageEnd) - pageStart
                if (finish > start) span.copy(start = start, end = finish) else null
            }
            val objectsBeforePage = noteText.substring(0, pageStart).count { it == WORD_DOCUMENT_OBJECT_MARKER }
            val pageObjectCount = pageText.count { it == WORD_DOCUMENT_OBJECT_MARKER }
            val pageObjects = objects.subList(
                objectsBeforePage.coerceIn(0, objects.size),
                (objectsBeforePage + pageObjectCount).coerceIn(0, objects.size),
            ).toList()
            result += BlankPageSnapshot(
                id = UUID.randomUUID().toString(),
                noteText = pageText,
                wordTextSpans = pageSpans,
                wordObjects = pageObjects,
            )
            if (nextBreak < 0) break
            cursor = nextBreak + LEGACY_PAGE_BREAK_MARKER.length
            if (cursor < noteText.length && noteText[cursor] == '\n') cursor++
        }
        return result.ifEmpty {
            listOf(BlankPageSnapshot(UUID.randomUUID().toString(), "", emptyList(), emptyList()))
        }
    }
}
