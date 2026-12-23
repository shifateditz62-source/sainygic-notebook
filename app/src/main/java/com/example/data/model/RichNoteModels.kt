package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class BlockType {
    PARAGRAPH,
    H1,
    H2,
    BULLET,
    NUMBERED,
    CHECKLIST,
    IMAGE
}

data class InlineSpan(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false
)

data class NoteBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: BlockType = BlockType.PARAGRAPH,
    val text: String = "",
    val checked: Boolean = false,
    val spans: List<InlineSpan> = emptyList(),
    val attachmentId: String = ""
)

enum class FontSizeOption(val label: String, val baseSp: Float) {
    SMALL("Small", 14f),
    MEDIUM("Medium", 16f),
    LARGE("Large", 18f)
}

enum class FolderIconKey(val key: String, val label: String) {
    WORK("work", "Work"),
    PERSONAL("personal", "Personal"),
    IDEAS("ideas", "Ideas"),
    CODE("code", "Code"),
    FINANCE("finance", "Finance"),
    STUDY("study", "Study"),
    JOURNAL("journal", "Journal"),
    STAR("star", "Star");

    companion object {
        fun fromKey(key: String): FolderIconKey =
            entries.firstOrNull { it.key == key } ?: PERSONAL
    }
}

object FolderColors {
    val curatedHexes = listOf(
        "#7C3AED", // Royal Purple
        "#10B981", // Emerald
        "#0EA5E9", // Sky Blue
        "#F59E0B", // Amber
        "#F43F5E", // Rose
        "#6366F1"  // Indigo
    )
}

object RichContentSerializer {
    fun toJson(blocks: List<NoteBlock>): String {
        val array = JSONArray()
        blocks.forEach { block ->
            val obj = JSONObject()
            obj.put("id", block.id)
            obj.put("type", block.type.name)
            obj.put("text", block.text)
            obj.put("checked", block.checked)
            if (block.attachmentId.isNotEmpty()) {
                obj.put("attachmentId", block.attachmentId)
            }
            val spansArr = JSONArray()
            block.spans.forEach { span ->
                val sObj = JSONObject()
                sObj.put("start", span.start)
                sObj.put("end", span.end)
                sObj.put("bold", span.bold)
                sObj.put("italic", span.italic)
                sObj.put("underline", span.underline)
                spansArr.put(sObj)
            }
            obj.put("spans", spansArr)
            array.put(obj)
        }
        return array.toString()
    }

    fun fromJson(json: String): List<NoteBlock> {
        if (json.isBlank()) return listOf(NoteBlock())
        return try {
            val array = JSONArray(json)
            val result = mutableListOf<NoteBlock>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = obj.optString("id", UUID.randomUUID().toString())
                val typeStr = obj.optString("type", BlockType.PARAGRAPH.name)
                val type = runCatching { BlockType.valueOf(typeStr) }.getOrDefault(BlockType.PARAGRAPH)
                val text = obj.optString("text", "")
                val checked = obj.optBoolean("checked", false)
                val attachmentId = obj.optString("attachmentId", "")
                val spansArr = obj.optJSONArray("spans") ?: JSONArray()
                val spans = mutableListOf<InlineSpan>()
                for (j in 0 until spansArr.length()) {
                    val sObj = spansArr.getJSONObject(j)
                    val start = sObj.optInt("start", 0).coerceIn(0, text.length)
                    val end = sObj.optInt("end", 0).coerceIn(start, text.length)
                    if (end > start) {
                        spans.add(
                            InlineSpan(
                                start = start,
                                end = end,
                                bold = sObj.optBoolean("bold", false),
                                italic = sObj.optBoolean("italic", false),
                                underline = sObj.optBoolean("underline", false)
                            )
                        )
                    }
                }
                result.add(
                    NoteBlock(
                        id = id,
                        type = type,
                        text = text,
                        checked = checked,
                        spans = spans,
                        attachmentId = attachmentId
                    )
                )
            }
            if (result.isEmpty()) listOf(NoteBlock()) else result
        } catch (_: Exception) {
            listOf(NoteBlock(text = json))
        }
    }

    fun toPlainText(blocks: List<NoteBlock>): String {
        var numCounter = 0
        return blocks.mapNotNull { block ->
            if (block.type == BlockType.NUMBERED) numCounter++ else numCounter = 0
            when (block.type) {
                BlockType.PARAGRAPH, BlockType.H1, BlockType.H2 -> block.text
                BlockType.BULLET -> "• ${block.text}"
                BlockType.NUMBERED -> "$numCounter. ${block.text}"
                BlockType.CHECKLIST -> if (block.checked) "[x] ${block.text}" else "[ ] ${block.text}"
                BlockType.IMAGE -> null
            }
        }.joinToString("\n").trim()
    }
}
