package com.example.notebookia._1_Arayuz_Ekranlar.CizimVeBelgeEkrani
import com.example.notebookia._1_Arayuz_Ekranlar.AyarlarEkrani.*
import com.example.notebookia._1_Arayuz_Ekranlar.Tema.*
import com.example.notebookia._1_Arayuz_Ekranlar.YapayZekaPaneli.*
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
import com.example.notebookia._3_Yapay_Zeka_Sistemi.*
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
private val TableBorder = Color(0xFFD6DCE5)
private val TableHeaderBackground = Color(0xFFEAF2FC)
private val TableTextColor = Color(0xFF1E293B)
private sealed interface WordBodyBlock {
    data class Text(val start: Int, val end: Int) : WordBodyBlock
    data class Object(val index: Int, val value: WordDocumentObject) : WordBodyBlock
}
@Composable
internal fun WordDocumentBody(
    value: TextFieldValue,
    objects: List<WordDocumentObject>,
    textStyle: TextStyle,
    placeholder: String,
    editable: Boolean,
    cursorColor: Color,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    onSegmentValueChange: (start: Int, end: Int, value: TextFieldValue) -> Unit,
    onTableChange: (objectIndex: Int, table: WordDocumentObject.Table) -> Unit,
    onRemoveObject: (objectIndex: Int) -> Unit,
) {
    val blocks = remember(value.text, objects) {
        buildList {
            var segmentStart = 0
            var objectIndex = 0
            value.text.forEachIndexed { index, char ->
                if (char == WORD_DOCUMENT_OBJECT_MARKER && objectIndex < objects.size) {
                    if (index > segmentStart) add(WordBodyBlock.Text(segmentStart, index))
                    add(WordBodyBlock.Object(objectIndex, objects[objectIndex]))
                    segmentStart = index + 1
                    objectIndex++
                }
            }
            if (segmentStart < value.text.length || isEmpty()) {
                add(WordBodyBlock.Text(segmentStart, value.text.length))
            }
        }
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        blocks.forEachIndexed { blockIdx, block ->
            val isLastTextBlock = block is WordBodyBlock.Text &&
                blocks.drop(blockIdx + 1).none { it is WordBodyBlock.Text }
            when (block) {
                is WordBodyBlock.Text -> ParagraphEditor(
                    documentValue = value,
                    block = block,
                    textStyle = textStyle,
                    placeholder = placeholder,
                    isEntireDocumentEmpty = value.text.isEmpty(),
                    editable = editable,
                    cursorColor = cursorColor,
                    onFocused = onFocused,
                    onTextLayout = if (isLastTextBlock) onTextLayout else null,
                    onValueChange = onSegmentValueChange,
                )
                is WordBodyBlock.Object -> when (val documentObject = block.value) {
                    is WordDocumentObject.Table -> WordTableEditor(
                        objectIndex = block.index,
                        table = documentObject,
                        editable = editable,
                        cursorColor = cursorColor,
                        onTableChange = onTableChange,
                        onRemove = { onRemoveObject(block.index) },
                    )
                    is WordDocumentObject.DateField -> DateFieldEditor(
                        field = documentObject,
                        editable = editable,
                        onRemove = { onRemoveObject(block.index) },
                    )
                }
            }
        }
    }
}
@Composable
private fun ParagraphEditor(
    documentValue: TextFieldValue,
    block: WordBodyBlock.Text,
    textStyle: TextStyle,
    placeholder: String,
    isEntireDocumentEmpty: Boolean,
    editable: Boolean,
    cursorColor: Color,
    onFocused: () -> Unit,
    onTextLayout: ((TextLayoutResult) -> Unit)?,
    onValueChange: (Int, Int, TextFieldValue) -> Unit,
) {
    val start = block.start.coerceIn(0, documentValue.text.length)
    val end = block.end.coerceIn(start, documentValue.text.length)
    val annotated = remember(documentValue.annotatedString, start, end) {
        documentValue.annotatedString.subSequence(start, end)
    }
    val localSelection = TextRange(
        documentValue.selection.start.coerceIn(start, end) - start,
        documentValue.selection.end.coerceIn(start, end) - start,
    )
    if (editable) {
        BasicTextField(
            value = TextFieldValue(annotated, localSelection),
            onValueChange = { onValueChange(start, end, it) },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (isEntireDocumentEmpty) 28.dp else 18.dp)
                .onFocusChanged { if (it.isFocused) onFocused() },
            textStyle = textStyle,
            cursorBrush = SolidColor(cursorColor),
            onTextLayout = { result -> onTextLayout?.invoke(result) },
            decorationBox = { inner ->
                if (isEntireDocumentEmpty) {
                    Text(
                        text = placeholder,
                        style = textStyle.copy(color = Color(0xFF94A3B8)),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                inner()
            },
        )
    } else {
        Text(
            text = annotated,
            style = textStyle,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (isEntireDocumentEmpty) 28.dp else 18.dp),
        )
    }
}
@Composable
private fun WordTableEditor(
    objectIndex: Int,
    table: WordDocumentObject.Table,
    editable: Boolean,
    cursorColor: Color,
    onTableChange: (Int, WordDocumentObject.Table) -> Unit,
    onRemove: () -> Unit,
) {
    val columnCount = table.rows.maxOfOrNull { it.size }?.coerceIn(1, 40) ?: 1
    val rows = table.rows.map { row -> List(columnCount) { row.getOrNull(it).orEmpty() } }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .border(BorderStroke(1.dp, TableBorder), RoundedCornerShape(4.dp)),
    ) {
        BoxWithConstraints {
            val cellWidth = maxOf(100.dp, maxWidth / columnCount)
            Column {
                rows.forEachIndexed { rowIndex, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        row.forEachIndexed { columnIndex, cellText ->
                            TableCellEditor(
                                key = "$objectIndex:$rowIndex:$columnIndex",
                                value = cellText,
                                width = cellWidth,
                                isHeader = table.firstRowIsHeader && rowIndex == 0,
                                editable = editable,
                                cursorColor = cursorColor,
                                onChange = { newText ->
                                    val updatedRows = rows.map { it.toMutableList() }.toMutableList()
                                    updatedRows[rowIndex][columnIndex] = newText
                                    onTableChange(
                                        objectIndex,
                                        table.copy(rows = updatedRows.map { it.toList() }),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
        if (editable) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF8FAFC))
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    enabled = table.rows.size < 500,
                    onClick = {
                        onTableChange(
                            objectIndex,
                            table.copy(rows = table.rows + listOf(List(columnCount) { "" })),
                        )
                    },
                ) { Text("+ Satır") }
                TextButton(
                    enabled = columnCount < 40,
                    onClick = {
                        onTableChange(
                            objectIndex,
                            table.copy(rows = rows.map { it + "" }),
                        )
                    },
                ) { Text("+ Sütun") }
                TextButton(onClick = onRemove) { Text("Tabloyu sil") }
            }
        }
    }
}
@Composable
private fun TableCellEditor(
    key: String,
    value: String,
    width: androidx.compose.ui.unit.Dp,
    isHeader: Boolean,
    editable: Boolean,
    cursorColor: Color,
    onChange: (String) -> Unit,
) {
    var fieldValue by remember(key) { mutableStateOf(TextFieldValue(value)) }
    LaunchedEffect(value) {
        if (fieldValue.text != value) {
            fieldValue = TextFieldValue(value, TextRange(value.length))
        }
    }
    Box(
        modifier = Modifier
            .width(width)
            .background(if (isHeader) TableHeaderBackground else Color.White)
            .border(0.5.dp, TableBorder)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (editable) {
            BasicTextField(
                value = fieldValue,
                onValueChange = { incoming ->
                    val cleanText = incoming.text.replace('\n', ' ').replace('\t', ' ')
                    val cleanValue = incoming.copy(
                        text = cleanText,
                        selection = TextRange(incoming.selection.end.coerceIn(0, cleanText.length)),
                    )
                    fieldValue = cleanValue
                    onChange(cleanText)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 26.dp),
                singleLine = true,
                textStyle = TextStyle(
                    color = TableTextColor,
                    fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal,
                ),
                cursorBrush = SolidColor(cursorColor),
                decorationBox = { inner ->
                    if (value.isEmpty() && isHeader) {
                        Text("Başlık", color = Color(0xFF98A2B3))
                    }
                    inner()
                },
            )
        } else {
            Text(
                text = value.ifEmpty { " " },
                color = TableTextColor,
                fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}
@Composable
private fun DateFieldEditor(
    field: WordDocumentObject.DateField,
    editable: Boolean,
    onRemove: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = field.resolvedText(),
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFFF3F6FA))
                .border(1.dp, Color(0xFFE1E6EE), RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            color = TableTextColor,
        )
        if (field.updateAutomatically) {
            Text(
                text = "Otomatik",
                modifier = Modifier.padding(start = 6.dp),
                color = Color(0xFF667085),
            )
        }
        if (editable) {
            TextButton(onClick = onRemove) { Text("×", color = Color(0xFF667085)) }
        }
    }
}
internal fun flattenWordDocumentText(content: String, objects: List<WordDocumentObject>): String = buildString {
    var objectIndex = 0
    content.forEach { char ->
        if (char == WORD_DOCUMENT_OBJECT_MARKER && objectIndex < objects.size) {
            when (val documentObject = objects[objectIndex++]) {
                is WordDocumentObject.Table -> append(
                    documentObject.rows.joinToString("\n") { row -> row.joinToString("\t") },
                )
                is WordDocumentObject.DateField -> append(documentObject.resolvedText())
            }
        } else {
            append(char)
        }
    }
}
