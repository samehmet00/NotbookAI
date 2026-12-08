package com.example.notebookia._4_Veri_Ve_Senkronizasyon
/** Bu bölüm not kayıtlarını, çok sayfa içeriğini ve Room veritabanı geçişlerini yönetir. */
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
import android.content.Context
import android.util.Base64
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.ink.brush.Brush
import androidx.ink.brush.StockBrushes
import androidx.ink.storage.decode
import androidx.ink.storage.encode
import androidx.ink.strokes.Stroke as InkStroke
import androidx.ink.strokes.StrokeInputBatch
import androidx.room.Dao
import androidx.room.Database
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.UUID
internal data class InkNoteSummary(
    val id: String,
    val title: String,
    val paperStyleName: String,
    val updatedAtMillis: Long,
    val documentDateMillis: Long,
)
/** Firestore'a yalnızca PDF kaynağı olmayan boş notların tam verisi gönderilir. */
internal data class CloudNotePayload(
    val id: String,
    val title: String,
    val updatedAtMillis: Long,
    val json: String,
)
internal data class InkNoteSnapshot(
    val id: String,
    val title: String,
    val paperStyle: PaperStyle,
    val elements: List<CanvasElement>,
    val layers: List<CanvasLayer>,
    val activeLayerId: Int,
    val noteText: String = "",
    val documentUri: String? = null,
    val documentFormatName: String? = null,
    val wordStyle: WordDocumentStyle = WordDocumentStyle(),
    val wordTextSpans: List<WordTextSpan> = emptyList(),
    val wordObjects: List<WordDocumentObject> = emptyList(),
    val pages: List<BlankPageSnapshot> = emptyList(),
    val coordinatePageWidth: Float = LOGICAL_PAGE_WIDTH,
    val documentDateMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)
private data class DecodedNoteMetadata(
    val layers: List<CanvasLayer>,
    val noteText: String,
    val documentUri: String?,
    val documentFormatName: String?,
    val wordStyle: WordDocumentStyle,
    val wordTextSpans: List<WordTextSpan>,
    val wordObjects: List<WordDocumentObject>,
    val pages: List<BlankPageSnapshot>,
    val coordinatePageWidth: Float,
)
@Entity(tableName = "ink_notes")
internal data class InkNoteRecord(
    @PrimaryKey val id: String,
    val title: String,
    val paperStyleName: String,
    val layersJson: String,
    val activeLayerId: Int,
    val updatedAtMillis: Long,
    @ColumnInfo(defaultValue = "0") val documentDateMillis: Long,
)
@Entity(
    tableName = "ink_note_elements",
    primaryKeys = ["noteId", "position"],
    indices = [Index("noteId")],
    foreignKeys = [
        ForeignKey(
            entity = InkNoteRecord::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class InkNoteElementRecord(
    val noteId: String,
    val position: Int,
    val elementId: String,
    val payloadJson: String,
)
@Dao
internal interface InkNoteDao {
    @Query("SELECT * FROM ink_notes WHERE id = :id LIMIT 1")
    suspend fun findNote(id: String): InkNoteRecord?
    @Query("SELECT * FROM ink_note_elements WHERE noteId = :noteId ORDER BY position")
    suspend fun findElements(noteId: String): List<InkNoteElementRecord>
    @Query("SELECT id, title, paperStyleName, updatedAtMillis, documentDateMillis FROM ink_notes WHERE id NOT LIKE 'document:%' ORDER BY updatedAtMillis DESC")
    suspend fun listNotes(): List<InkNoteSummary>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: InkNoteRecord)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertElements(elements: List<InkNoteElementRecord>)
    @Query("DELETE FROM ink_note_elements WHERE noteId = :noteId")
    suspend fun deleteElements(noteId: String)
    @Query("DELETE FROM ink_notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: String)
    @Transaction
    suspend fun replaceNote(note: InkNoteRecord, elements: List<InkNoteElementRecord>) {
        insertNote(note)
        deleteElements(note.id)
        if (elements.isNotEmpty()) insertElements(elements)
    }
}
@Database(
    entities = [InkNoteRecord::class, InkNoteElementRecord::class],
    version = 2,
    exportSchema = false,
)
internal abstract class InkNoteDatabase : RoomDatabase() {
    abstract fun noteDao(): InkNoteDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE ink_notes ADD COLUMN documentDateMillis INTEGER NOT NULL DEFAULT 0",
                )
            }
        }
    }
}
internal class BelgeVeritabani(context: Context) {
    private val database = Room.databaseBuilder(
        context.applicationContext,
        InkNoteDatabase::class.java,
        "ink-notes.db",
    ).addMigrations(InkNoteDatabase.MIGRATION_1_2).build()
    private val dao = database.noteDao()
    suspend fun listNotes(): List<InkNoteSummary> = withContext(Dispatchers.IO) {
        dao.listNotes().map { summary ->
            if (summary.documentDateMillis == 0L) {
                summary.copy(documentDateMillis = summary.updatedAtMillis)
            } else {
                summary
            }
        }
    }
    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        dao.deleteNote(id)
    }
    suspend fun load(id: String): InkNoteSnapshot? = withContext(Dispatchers.IO) {
        val note = dao.findNote(id) ?: return@withContext null
        val style = PaperStyle.entries.firstOrNull { it.name == note.paperStyleName }
            ?: PaperStyle.BLANK
        val metadata = decodeMetadata(note.layersJson)
        val rows = dao.findElements(id)
        if (rows.size > MAX_ELEMENTS) throw IOException("Not sınırdan büyük.")
        val elements = rows.map { decodeElement(it.payloadJson) }
        InkNoteSnapshot(
            id = note.id,
            title = note.title,
            paperStyle = style,
            elements = elements,
            layers = metadata.layers,
            activeLayerId = note.activeLayerId.coerceIn(0, maxOf(0, metadata.layers.lastIndex)),
            noteText = metadata.noteText,
            documentUri = metadata.documentUri,
            documentFormatName = metadata.documentFormatName,
            wordStyle = metadata.wordStyle,
            wordTextSpans = metadata.wordTextSpans,
            wordObjects = metadata.wordObjects,
            pages = metadata.pages,
            coordinatePageWidth = metadata.coordinatePageWidth,
            documentDateMillis = note.documentDateMillis.takeIf { it > 0L } ?: note.updatedAtMillis,
            updatedAtMillis = note.updatedAtMillis,
        )
    }
    /** Yerel notları eşitleme biçimine çevirir; dış PDF dosyalarına bağlı belgeleri dışarıda bırakır. */
    suspend fun cloudNotes(): List<CloudNotePayload> = withContext(Dispatchers.IO) {
        dao.listNotes().mapNotNull { summary ->
            if (summary.id.startsWith("document:")) return@mapNotNull null
            val note = dao.findNote(summary.id) ?: return@mapNotNull null
            val metadata = decodeMetadata(note.layersJson)
            if (metadata.documentUri != null) return@mapNotNull null
            val elements = dao.findElements(note.id)
            if (elements.size > MAX_ELEMENTS) throw IOException("Not sınırdan büyük.")
            val payload = JSONObject()
                .put("formatVersion", 1)
                .put("id", note.id)
                .put("title", note.title)
                .put("paperStyleName", note.paperStyleName)
                .put("layersJson", note.layersJson)
                .put("activeLayerId", note.activeLayerId)
                .put("updatedAtMillis", note.updatedAtMillis)
                .put("documentDateMillis", note.documentDateMillis)
                .put("elements", JSONArray().apply {
                    elements.forEach { put(it.payloadJson) }
                })
                .toString()
            require(payload.toByteArray(Charsets.UTF_8).size <= MAX_NOTE_BYTES) {
                "Not güvenli kayıt sınırını aşıyor."
            }
            CloudNotePayload(note.id, note.title, note.updatedAtMillis, payload)
        }
    }
    /** Buluttan gelen notu aynı yerel doğrulama kurallarından geçirerek Room'a yazar. */
    suspend fun importCloudNote(payload: CloudNotePayload): InkNoteSummary = withContext(Dispatchers.IO) {
        require(payload.id.length in 1..128 && !payload.id.startsWith("document:")) {
            "Bulut not kimliği geçersiz."
        }
        require(payload.json.toByteArray(Charsets.UTF_8).size <= MAX_NOTE_BYTES) {
            "Bulut notu güvenli kayıt sınırını aşıyor."
        }
        val json = JSONObject(payload.json)
        require(json.optInt("formatVersion") == 1 && json.getString("id") == payload.id) {
            "Bulut not biçimi desteklenmiyor."
        }
        val layersJson = json.getString("layersJson")
        val metadata = decodeMetadata(layersJson)
        require(metadata.documentUri == null) { "PDF belgeleri buluttan not olarak alınamaz." }
        val elementsJson = json.getJSONArray("elements")
        if (elementsJson.length() > MAX_ELEMENTS) throw IOException("Bulut notu çok fazla çizim içeriyor.")
        val rows = ArrayList<InkNoteElementRecord>(elementsJson.length())
        var elementBytes = layersJson.toByteArray(Charsets.UTF_8).size
        for (index in 0 until elementsJson.length()) {
            val elementJson = elementsJson.getString(index)
            elementBytes += elementJson.toByteArray(Charsets.UTF_8).size
            require(elementBytes <= MAX_NOTE_BYTES) { "Bulut notu güvenli kayıt sınırını aşıyor." }
            val element = decodeElement(elementJson)
            rows += InkNoteElementRecord(payload.id, index, element.id, elementJson)
        }
        val title = json.optString("title", "Adsız not").trim().take(MAX_TITLE_CHARS).ifBlank { "Adsız not" }
        val updatedAt = json.optLong("updatedAtMillis", payload.updatedAtMillis).coerceAtLeast(1L)
        val record = InkNoteRecord(
            id = payload.id,
            title = title,
            paperStyleName = json.optString("paperStyleName", PaperStyle.BLANK.name),
            layersJson = layersJson,
            activeLayerId = json.optInt("activeLayerId").coerceIn(0, maxOf(0, metadata.layers.lastIndex)),
            updatedAtMillis = updatedAt,
            documentDateMillis = json.optLong("documentDateMillis", updatedAt).coerceAtLeast(1L),
        )
        dao.replaceNote(record, rows)
        InkNoteSummary(record.id, record.title, record.paperStyleName, updatedAt, record.documentDateMillis)
    }
    suspend fun save(snapshot: InkNoteSnapshot): InkNoteSummary = withContext(Dispatchers.IO) {
        require(snapshot.id.length in 1..128) { "Not kimliği geçersiz." }
        require(snapshot.elements.size <= MAX_ELEMENTS) { "Bu not çok fazla çizim içeriyor." }
        val title = snapshot.title.trim().take(MAX_TITLE_CHARS).ifBlank { "Adsız not" }
        val record = InkNoteRecord(
            id = snapshot.id,
            title = title,
            paperStyleName = snapshot.paperStyle.name,
            layersJson = encodeMetadata(snapshot),
            activeLayerId = snapshot.activeLayerId,
            updatedAtMillis = System.currentTimeMillis(),
            documentDateMillis = snapshot.documentDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
        )
        var totalBytes = record.layersJson.toByteArray(Charsets.UTF_8).size
        val elementRows = snapshot.elements.mapIndexed { index, element ->
            val payload = encodeElement(element)
            val bytes = payload.toByteArray(Charsets.UTF_8).size
            require(bytes <= MAX_ELEMENT_BYTES) { "Tek bir çizim güvenli kayıt sınırını aşıyor." }
            totalBytes += bytes
            require(totalBytes <= MAX_NOTE_BYTES) { "Not güvenli kayıt sınırını aşıyor." }
            InkNoteElementRecord(snapshot.id, index, element.id, payload)
        }
        dao.replaceNote(record, elementRows)
        InkNoteSummary(
            record.id,
            record.title,
            record.paperStyleName,
            record.updatedAtMillis,
            record.documentDateMillis,
        )
    }
    private fun encodeElement(element: CanvasElement): String {
        val json = JSONObject()
            .put("id", element.id)
            .put("layerId", element.layerId)
            .put("pageIndex", element.pageIndex)
        when (element) {
            is CanvasElement.Ink -> {
                val inputBytes = ByteArrayOutputStream().use { output ->
                    element.stroke.inputs.encode(output)
                    output.toByteArray()
                }
                require(inputBytes.isNotEmpty() && inputBytes.size <= MAX_STROKE_INPUT_BYTES) {
                    "Çizgi güvenli kayıt sınırını aşıyor."
                }
                val familyName = when (element.stroke.brush.family) {
                    StockBrushes.marker() -> "marker"
                    StockBrushes.highlighter() -> "highlighter"
                    else -> "pressurePen"
                }
                val brush = JSONObject()
                    .put("family", familyName)
                    .put("size", element.stroke.brush.size)
                    .put("color", element.stroke.brush.colorLong)
                    .put("epsilon", element.stroke.brush.epsilon)
                json.put("type", "ink")
                    .put("inputs", Base64.encodeToString(inputBytes, Base64.NO_WRAP))
                    .put("brush", brush)
                    .put("eraseMasks", encodeMasks(element.eraseMasks))
            }
            is CanvasElement.Shape -> {
                json.put("type", "shape")
                    .put("kind", element.kind.name)
                    .put("start", encodePoint(element.start))
                    .put("end", encodePoint(element.end))
                    .put("color", element.color.toArgb())
                    .put("strokeWidth", element.strokeWidth)
                    .put("vertices", element.vertices?.let(::encodePoints) ?: JSONObject.NULL)
                    .put("eraseMasks", encodeMasks(element.eraseMasks))
            }
            is CanvasElement.Text -> {
                json.put("type", "text")
                    .put("position", encodePoint(element.position))
                    .put("text", element.text.take(MAX_TEXT_CHARS))
                    .put("color", element.color.toArgb())
                    .put("fontSize", element.fontSize)
                    .put("isBold", element.isBold)
                    .put("isItalic", element.isItalic)
                    .put("hasBackground", element.hasBackground)
                    .put("maxWidth", element.maxWidth)
                    .put("maxHeight", element.maxHeight ?: JSONObject.NULL)
            }
        }
        return json.toString()
    }
    private fun decodeElement(payload: String): CanvasElement {
        val json = JSONObject(payload)
        val id = json.getString("id").take(MAX_ID_CHARS)
        val layerId = json.getInt("layerId").coerceIn(0, MAX_LAYER_ID)
        val pageIndex = json.optInt("pageIndex", 0).coerceIn(0, MAX_PAGES)
        val masks = decodeMasks(json.optJSONArray("eraseMasks") ?: JSONArray())
        return when (json.getString("type")) {
            "ink" -> {
                val inputBytes = Base64.decode(json.getString("inputs"), Base64.DEFAULT)
                if (inputBytes.isEmpty() || inputBytes.size > MAX_STROKE_INPUT_BYTES) {
                    throw IOException("Çizgi verisi geçersiz.")
                }
                val brushJson = json.getJSONObject("brush")
                val family = when (brushJson.getString("family")) {
                    "marker" -> StockBrushes.marker()
                    "highlighter" -> StockBrushes.highlighter()
                    else -> StockBrushes.pressurePen()
                }
                val size = brushJson.getDouble("size").toFloat()
                val epsilon = brushJson.getDouble("epsilon").toFloat()
                if (!size.isFinite() || size <= 0f || !epsilon.isFinite() || epsilon <= 0f) {
                    throw IOException("Kalem bilgisi geçersiz.")
                }
                val brush = Brush.createWithColorLong(
                    family = family,
                    colorLong = brushJson.getLong("color"),
                    size = size.coerceAtMost(MAX_COORDINATE),
                    epsilon = epsilon.coerceAtMost(size * 0.5f),
                )
                val inputs = ByteArrayInputStream(inputBytes).use { StrokeInputBatch.decode(it) }
                CanvasElement.Ink(id, layerId, InkStroke(brush, inputs), masks, pageIndex)
            }
            "shape" -> {
                val kind = ShapeKind.entries.firstOrNull { it.name == json.getString("kind") }
                    ?: throw IOException("Şekil türü geçersiz.")
                val vertices = json.optJSONArray("vertices")?.let(::decodePoints)
                val width = json.getDouble("strokeWidth").toFloat()
                if (!width.isFinite() || width <= 0f) throw IOException("Çizgi kalınlığı geçersiz.")
                CanvasElement.Shape(
                    id = id,
                    layerId = layerId,
                    kind = kind,
                    start = decodePoint(json.getJSONArray("start")),
                    end = decodePoint(json.getJSONArray("end")),
                    color = Color(json.getInt("color")),
                    strokeWidth = width.coerceAtMost(MAX_COORDINATE),
                    vertices = vertices,
                    eraseMasks = masks,
                    pageIndex = pageIndex,
                )
            }
            "text" -> {
                val fontSize = json.optDouble("fontSize", 18.0).toFloat().coerceIn(8f, 120f)
                val maxWidth = json.optDouble("maxWidth", 360.0).toFloat().coerceIn(80f, 4000f)
                val maxHeight = json.optDouble("maxHeight", Double.NaN).toFloat()
                    .takeIf { it.isFinite() && it > 0f }
                    ?.coerceAtMost(MAX_COORDINATE)
                CanvasElement.Text(
                    id = id,
                    layerId = layerId,
                    position = decodePoint(json.getJSONArray("position")),
                    text = json.optString("text", "").take(MAX_TEXT_CHARS),
                    color = Color(json.optInt("color", 0xFF17191E.toInt())),
                    fontSize = fontSize,
                    isBold = json.optBoolean("isBold", false),
                    isItalic = json.optBoolean("isItalic", false),
                    hasBackground = json.optBoolean("hasBackground", false),
                    maxWidth = maxWidth,
                    maxHeight = maxHeight,
                    pageIndex = pageIndex,
                )
            }
            else -> throw IOException("Not öğesi türü desteklenmiyor.")
        }
    }
    private fun encodePageBlock(
        noteText: String,
        wordTextSpans: List<WordTextSpan>,
        wordObjects: List<WordDocumentObject>,
        pageId: String? = null,
    ): JSONObject {
        val storedNoteText = noteText.take(MAX_NOTE_TEXT_CHARS)
        val markerCount = storedNoteText.count { it == WORD_DOCUMENT_OBJECT_MARKER }
        val safeWordObjects = if (markerCount < wordObjects.size) wordObjects.take(markerCount) else wordObjects
        val objectsArray = JSONArray().apply {
            safeWordObjects.take(MAX_WORD_DOCUMENT_OBJECTS).forEach { documentObject ->
                when (documentObject) {
                    is WordDocumentObject.Table -> {
                        require(documentObject.rows.size in 1..MAX_WORD_TABLE_ROWS) { "Tablo satır sınırı aşıldı." }
                        val columnCount = documentObject.rows.maxOfOrNull { it.size } ?: 0
                        require(columnCount in 1..MAX_WORD_TABLE_COLUMNS) { "Tablo sütun sınırı aşıldı." }
                        put(JSONObject().apply {
                            put("type", "table")
                            put("header", documentObject.firstRowIsHeader)
                            put("rows", JSONArray().apply {
                                documentObject.rows.forEach { row ->
                                    put(JSONArray().apply {
                                        repeat(columnCount) { column ->
                                            put(row.getOrNull(column).orEmpty().take(MAX_TABLE_CELL_CHARS))
                                        }
                                    })
                                }
                            })
                        })
                    }
                    is WordDocumentObject.DateField -> put(
                        JSONObject()
                            .put("type", "date")
                            .put("format", documentObject.format.name)
                            .put("updateAutomatically", documentObject.updateAutomatically)
                            .put("fixedValue", documentObject.fixedValue ?: JSONObject.NULL)
                            .apply {
                                if (documentObject.customDateMillis != null) {
                                    put("customDateMillis", documentObject.customDateMillis)
                                }
                            },
                    )
                }
            }
        }
        val spansArray = JSONArray()
        require(wordTextSpans.size <= MAX_WORD_TEXT_SPANS) { "Metin biçimi sınırı aşıldı." }
        wordTextSpans.forEach { span ->
            val start = span.start.coerceIn(0, storedNoteText.length)
            val end = span.end.coerceIn(start, storedNoteText.length)
            if (end > start) {
                spansArray.put(JSONObject().apply {
                    put("start", start)
                    put("end", end)
                    span.bold?.let { put("bold", it) }
                    span.italic?.let { put("italic", it) }
                    span.underline?.let { put("underline", it) }
                    span.fontSizeSp?.let { put("fontSizeSp", it.toDouble()) }
                    span.colorArgb?.let { put("colorArgb", it) }
                    span.fontFamily?.let { put("fontFamily", it.name) }
                })
            }
        }
        return JSONObject().apply {
            if (pageId != null) put("id", pageId.take(MAX_ID_CHARS))
            put("noteText", storedNoteText)
            put("wordTextSpans", spansArray)
            put("wordObjects", objectsArray)
        }
    }
    private fun decodeObjects(objects: JSONArray): List<WordDocumentObject> {
        if (objects.length() > MAX_WORD_DOCUMENT_OBJECTS) throw IOException("Belge nesnesi sınırı aşıldı.")
        return List(objects.length()) { index ->
            val item = objects.getJSONObject(index)
            when (item.optString("type")) {
                "table" -> {
                    val rowsJson = item.optJSONArray("rows") ?: throw IOException("Tablo verisi geçersiz.")
                    if (rowsJson.length() !in 1..MAX_WORD_TABLE_ROWS) throw IOException("Tablo satır sınırı aşıldı.")
                    val rows = List(rowsJson.length()) { rowIndex ->
                        val cells = rowsJson.getJSONArray(rowIndex)
                        if (cells.length() !in 1..MAX_WORD_TABLE_COLUMNS) throw IOException("Tablo sütun sınırı aşıldı.")
                        List(cells.length()) { cellIndex ->
                            cells.getString(cellIndex).take(MAX_TABLE_CELL_CHARS)
                        }
                    }
                    WordDocumentObject.Table(rows, item.optBoolean("header", true))
                }
                "date" -> WordDocumentObject.DateField(
                    format = WordDateFormat.entries.firstOrNull { it.name == item.optString("format") }
                        ?: WordDateFormat.LONG_DATE,
                    updateAutomatically = item.optBoolean("updateAutomatically", false),
                    fixedValue = item.optString("fixedValue", "")
                        .takeIf { it.isNotBlank() && it != "null" }
                        ?.take(MAX_TABLE_CELL_CHARS),
                    customDateMillis = if (item.has("customDateMillis") && !item.isNull("customDateMillis")) {
                        item.optLong("customDateMillis")
                    } else null,
                )
                else -> throw IOException("Belge nesnesi türü desteklenmiyor.")
            }
        }
    }
    private fun decodeSpans(spans: JSONArray, maxTextLength: Int): List<WordTextSpan> {
        if (spans.length() > MAX_WORD_TEXT_SPANS) throw IOException("Metin biçimi sınırı aşıyor.")
        return (0 until spans.length()).mapNotNull { index ->
            val item = spans.getJSONObject(index)
            val start = item.getInt("start").coerceIn(0, maxTextLength)
            val end = item.getInt("end").coerceIn(start, maxTextLength)
            if (end <= start) return@mapNotNull null
            WordTextSpan(
                start = start,
                end = end,
                bold = if (item.has("bold")) item.getBoolean("bold") else null,
                italic = if (item.has("italic")) item.getBoolean("italic") else null,
                underline = if (item.has("underline")) item.getBoolean("underline") else null,
                fontSizeSp = if (item.has("fontSizeSp")) item.getDouble("fontSizeSp").toFloat().coerceIn(8f, 72f) else null,
                colorArgb = if (item.has("colorArgb")) item.getInt("colorArgb") else null,
                fontFamily = DocFontFamily.entries.firstOrNull { it.name == item.optString("fontFamily") },
            )
        }
    }
    private fun encodeMetadata(snapshot: InkNoteSnapshot): String {
        val layers = snapshot.layers
        require(layers.size <= MAX_LAYERS) { "Katman sayısı sınırı aşıldı." }
        val array = JSONArray()
        layers.forEach { layer ->
            array.put(
                JSONObject()
                    .put("id", layer.id)
                    .put("name", layer.name.take(MAX_TITLE_CHARS))
                    .put("subtitle", layer.subtitle.take(MAX_TITLE_CHARS))
                    .put("visible", layer.isVisible)
                    .put("locked", layer.isLocked),
            )
        }
        val styleObj = JSONObject()
            .put("isDocumentMode", snapshot.wordStyle.isDocumentMode)
            .put("fontSizeSp", snapshot.wordStyle.fontSizeSp.toDouble())
            .put("bold", snapshot.wordStyle.bold)
            .put("italic", snapshot.wordStyle.italic)
            .put("underline", snapshot.wordStyle.underline)
            .put("align", snapshot.wordStyle.align.name)
            .put("fontFamily", snapshot.wordStyle.fontFamily.name)
            .put("lineSpacing", snapshot.wordStyle.lineSpacingMultiplier.toDouble())
            .put("textColorArgb", snapshot.wordStyle.textColorArgb)
            .put("margin", snapshot.wordStyle.margin.name)
            .put("showHeaderFooter", snapshot.wordStyle.showHeaderFooter)
        val firstPageBlock = encodePageBlock(
            noteText = snapshot.noteText,
            wordTextSpans = snapshot.wordTextSpans,
            wordObjects = snapshot.wordObjects,
        )
        val pagesArray = JSONArray().apply {
            snapshot.pages.take(MAX_PAGES).forEach { page ->
                put(
                    encodePageBlock(
                        noteText = page.noteText,
                        wordTextSpans = page.wordTextSpans,
                        wordObjects = page.wordObjects,
                        pageId = page.id,
                    ),
                )
            }
        }
        return JSONObject()
            .put("layers", array)
            .put("noteText", firstPageBlock.getString("noteText"))
            .put("documentUri", snapshot.documentUri ?: JSONObject.NULL)
            .put("documentFormatName", snapshot.documentFormatName ?: JSONObject.NULL)
            .put("wordStyle", styleObj)
            .put("wordTextSpans", firstPageBlock.getJSONArray("wordTextSpans"))
            .put("wordObjects", firstPageBlock.getJSONArray("wordObjects"))
            .put("pages", pagesArray)
            .put("coordinatePageWidth", snapshot.coordinatePageWidth.coerceIn(1f, MAX_COORDINATE))
            .toString()
    }
    private fun decodeMetadata(raw: String): DecodedNoteMetadata {
        val trimmed = raw.trim()
        val array: JSONArray
        var noteText = ""
        val documentUri: String?
        val documentFormatName: String?
        val wordStyle: WordDocumentStyle
        var wordTextSpans = emptyList<WordTextSpan>()
        var wordObjects = emptyList<WordDocumentObject>()
        var pages = emptyList<BlankPageSnapshot>()
        var coordinatePageWidth = LOGICAL_PAGE_WIDTH
        if (trimmed.startsWith("{")) {
            val obj = JSONObject(trimmed)
            array = obj.getJSONArray("layers")
            noteText = obj.optString("noteText", "").take(MAX_NOTE_TEXT_CHARS)
            documentUri = obj.optString("documentUri", "").takeIf { it.isNotBlank() && it != "null" }
            documentFormatName = obj.optString("documentFormatName", "")
                .takeIf { it.isNotBlank() && it != "null" }
            val styleObj = obj.optJSONObject("wordStyle")
            wordStyle = if (styleObj != null) {
                WordDocumentStyle(
                    isDocumentMode = styleObj.optBoolean("isDocumentMode", false),
                    fontSizeSp = styleObj.optDouble("fontSizeSp", 16.0).toFloat().coerceIn(10f, 48f),
                    bold = styleObj.optBoolean("bold", false),
                    italic = styleObj.optBoolean("italic", false),
                    underline = styleObj.optBoolean("underline", false),
                    align = DocAlign.entries.firstOrNull { it.name == styleObj.optString("align") } ?: DocAlign.LEFT,
                    fontFamily = DocFontFamily.entries.firstOrNull { it.name == styleObj.optString("fontFamily") } ?: DocFontFamily.SANS,
                    lineSpacingMultiplier = styleObj.optDouble("lineSpacing", 1.45).toFloat().coerceIn(1.0f, 2.5f),
                    textColorArgb = styleObj.optInt("textColorArgb", DEFAULT_WORD_TEXT_COLOR_ARGB),
                    margin = DocMargin.entries.firstOrNull { it.name == styleObj.optString("margin") } ?: DocMargin.NORMAL,
                    showHeaderFooter = styleObj.optBoolean("showHeaderFooter", true),
                )
            } else {
                WordDocumentStyle()
            }
            wordTextSpans = decodeSpans(obj.optJSONArray("wordTextSpans") ?: JSONArray(), noteText.length)
            wordObjects = decodeObjects(obj.optJSONArray("wordObjects") ?: JSONArray())
            coordinatePageWidth = obj.optDouble("coordinatePageWidth", LOGICAL_PAGE_WIDTH.toDouble())
                .toFloat().takeIf { it.isFinite() && it > 0f }?.coerceAtMost(MAX_COORDINATE)
                ?: LOGICAL_PAGE_WIDTH
            val markerCount = noteText.count { it == WORD_DOCUMENT_OBJECT_MARKER }
            if (markerCount < wordObjects.size) wordObjects = wordObjects.take(markerCount)
            val pagesJson = obj.optJSONArray("pages")
            if (pagesJson != null && pagesJson.length() > 0) {
                pages = (0 until minOf(pagesJson.length(), MAX_PAGES)).map { idx ->
                    val pageObj = pagesJson.getJSONObject(idx)
                    val pText = pageObj.optString("noteText", "").take(MAX_NOTE_TEXT_CHARS)
                    val pSpans = decodeSpans(pageObj.optJSONArray("wordTextSpans") ?: JSONArray(), pText.length)
                    var pObjs = decodeObjects(pageObj.optJSONArray("wordObjects") ?: JSONArray())
                    val pMarkers = pText.count { it == WORD_DOCUMENT_OBJECT_MARKER }
                    if (pMarkers < pObjs.size) pObjs = pObjs.take(pMarkers)
                    BlankPageSnapshot(
                        id = pageObj.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                        noteText = pText,
                        wordTextSpans = pSpans,
                        wordObjects = pObjs,
                    )
                }
            } else if (wordStyle.isDocumentMode) {
                pages = CokluSayfaYoneticisi.splitLegacyNoteToPages(noteText, wordTextSpans, wordObjects)
            }
        } else {
            array = JSONArray(trimmed)
            documentUri = null
            documentFormatName = null
            wordStyle = WordDocumentStyle()
        }
        if (array.length() !in 1..MAX_LAYERS) throw IOException("Katman verisi geçersiz.")
        val layers = List(array.length()) { index ->
            val item = array.getJSONObject(index)
            CanvasLayer(
                id = item.getInt("id").coerceIn(0, MAX_LAYER_ID),
                name = item.getString("name").take(MAX_TITLE_CHARS),
                subtitle = item.getString("subtitle").take(MAX_TITLE_CHARS),
                isVisible = item.optBoolean("visible", true),
                isLocked = item.optBoolean("locked", false),
            )
        }
        if (layers.map { it.id }.distinct().size != layers.size) {
            throw IOException("Katman kimlikleri tekrarlanıyor.")
        }
        return DecodedNoteMetadata(
            layers = layers,
            noteText = noteText,
            documentUri = documentUri,
            documentFormatName = documentFormatName,
            wordStyle = wordStyle,
            wordTextSpans = wordTextSpans,
            wordObjects = wordObjects,
            pages = pages,
            coordinatePageWidth = coordinatePageWidth,
        )
    }
    private fun encodeMasks(masks: List<EraseMask>): JSONArray {
        require(masks.size <= MAX_MASKS_PER_ELEMENT) { "Silgi yolu sınırı aşıldı." }
        return JSONArray().apply {
            masks.forEach { mask ->
                put(
                    JSONObject()
                        .put("start", encodePoint(mask.start))
                        .put("end", encodePoint(mask.end))
                        .put("radius", mask.radius)
                        .put("points", encodePoints(mask.points)),
                )
            }
        }
    }
    private fun decodeMasks(array: JSONArray): List<EraseMask> {
        if (array.length() > MAX_MASKS_PER_ELEMENT) throw IOException("Silgi verisi sınırı aşıyor.")
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            val start = decodePoint(item.getJSONArray("start"))
            val end = decodePoint(item.getJSONArray("end"))
            val radius = item.getDouble("radius").toFloat()
            if (!radius.isFinite() || radius <= 0f) throw IOException("Silgi verisi geçersiz.")
            EraseMask(
                start = start,
                end = end,
                radius = radius.coerceAtMost(MAX_COORDINATE),
                points = decodePoints(item.getJSONArray("points")),
            )
        }
    }
    private fun encodePoint(point: Offset): JSONArray {
        require(point.x.isFinite() && point.y.isFinite()) { "Çizim koordinatı geçersiz." }
        require(kotlin.math.abs(point.x) <= MAX_COORDINATE && kotlin.math.abs(point.y) <= MAX_COORDINATE) {
            "Çizim koordinatı sınırı aşıyor."
        }
        return JSONArray().put(point.x).put(point.y)
    }
    private fun decodePoint(array: JSONArray): Offset {
        if (array.length() != 2) throw IOException("Koordinat verisi geçersiz.")
        val x = array.getDouble(0).toFloat()
        val y = array.getDouble(1).toFloat()
        if (!x.isFinite() || !y.isFinite()) throw IOException("Koordinat verisi geçersiz.")
        return Offset(x.coerceIn(-MAX_COORDINATE, MAX_COORDINATE), y.coerceIn(-MAX_COORDINATE, MAX_COORDINATE))
    }
    private fun encodePoints(points: List<Offset>): JSONArray {
        require(points.size <= MAX_POINTS_PER_SHAPE) { "Şekil noktası sınırı aşıldı." }
        return JSONArray().apply { points.forEach { put(encodePoint(it)) } }
    }
    private fun decodePoints(array: JSONArray): List<Offset> {
        if (array.length() > MAX_POINTS_PER_SHAPE) throw IOException("Şekil noktası sınırı aşıldı.")
        return List(array.length()) { decodePoint(array.getJSONArray(it)) }
    }
    private companion object {
        const val MAX_ELEMENTS = 30_000
        const val MAX_TITLE_CHARS = 120
        const val MAX_TEXT_CHARS = 10_000
        const val MAX_NOTE_TEXT_CHARS = 100_000
        const val MAX_WORD_TEXT_SPANS = 10_000
        const val MAX_WORD_DOCUMENT_OBJECTS = 500
        const val MAX_WORD_TABLE_ROWS = 500
        const val MAX_WORD_TABLE_COLUMNS = 40
        const val MAX_TABLE_CELL_CHARS = 10_000
        const val MAX_ID_CHARS = 128
        const val MAX_LAYERS = 32
        const val MAX_PAGES = 2_000
        const val MAX_LAYER_ID = 1_000_000
        const val MAX_MASKS_PER_ELEMENT = 20_000
        const val MAX_POINTS_PER_SHAPE = 20_000
        const val MAX_COORDINATE = 1_000_000f
        const val MAX_STROKE_INPUT_BYTES = 512 * 1024
        const val MAX_ELEMENT_BYTES = 1024 * 1024
        const val MAX_NOTE_BYTES = 64 * 1024 * 1024
    }
}
