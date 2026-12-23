package com.example

import com.example.data.model.BlockType
import com.example.data.model.FolderColors
import com.example.data.model.FolderIconKey
import com.example.data.model.FontSizeOption
import com.example.data.model.NoteBlock
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun domainModels_haveExpectedDefaults() {
        assertEquals(6, FolderColors.curatedHexes.size)
        assertEquals(8, FolderIconKey.entries.size)
        assertEquals(14f, FontSizeOption.SMALL.baseSp)
        assertEquals(16f, FontSizeOption.MEDIUM.baseSp)
        assertEquals(18f, FontSizeOption.LARGE.baseSp)
        val block = NoteBlock(type = BlockType.CHECKLIST, text = "Test", checked = true)
        assertEquals(true, block.checked)
        val imageBlock = NoteBlock(type = BlockType.IMAGE, attachmentId = "img-1")
        assertEquals("img-1", imageBlock.attachmentId)
        assertEquals(BlockType.IMAGE, imageBlock.type)
    }
}
