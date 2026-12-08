package com.example.notebookia._3_Yapay_Zeka_Sistemi

/** Belge metnini ve sayfa bilgisini AI isteğine güvenli, sınırlı bir bağlam olarak ekler. */
internal object BelgeAnalizAsistani {
    private const val MAX_CONTEXT_CHARS = 16_000

    fun preparePrompt(userPrompt: String): String {
        val trimmedPrompt = userPrompt.trim()
        val asksForDiagram = trimmedPrompt.contains(
            Regex("çiz|şema|diyagram|akış", RegexOption.IGNORE_CASE),
        )
        return if (asksForDiagram && !trimmedPrompt.contains("\"version\"")) {
            "$trimmedPrompt\n\n${AiActionType.DRAW_DIAGRAM.promptInstruction}"
        } else {
            trimmedPrompt
        }
    }

    fun documentContext(text: String, pageNumber: Int, pageCount: Int): String? {
        val excerpt = text.trim().take(MAX_CONTEXT_CHARS)
        if (excerpt.isBlank()) return null
        val safePage = pageNumber.coerceAtLeast(1)
        val safePageCount = pageCount.coerceAtLeast(safePage)
        return buildString(excerpt.length + 96) {
            append("Açık belge metni (sayfa ")
            append(safePage)
            append(" / ")
            append(safePageCount)
            append("):\n")
            append(excerpt)
        }
    }
}
