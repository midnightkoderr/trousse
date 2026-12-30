package com.trousse.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolFilterTest {
    private fun filter(query: String = "", category: ToolCategory? = null, favorites: Set<Tool> = emptySet()) =
        filterTools(query, category, favorites) { tool ->
            if (tool == Tool.LEVEL) "Bubble level tilt" else tool.id
        }

    @Test
    fun `shows every tool once without a filter`() {
        assertEquals(ToolSections(emptyList(), Tool.entries), filter())
    }

    @Test
    fun `lists favorites apart from the other tools`() {
        val sections = filter(favorites = setOf(Tool.TUNER))
        assertEquals(listOf(Tool.TUNER), sections.favorites)
        assertEquals(Tool.entries - Tool.TUNER, sections.others)
    }

    @Test
    fun `finds tools by all words in any order and case`() {
        assertEquals(listOf(Tool.LEVEL), filter(" TILT  bubble ").others)
        assertTrue(filter("tilt banana").isEmpty)
    }

    @Test
    fun `applies the category to favorites as well`() {
        val sections = filter(category = ToolCategory.AUDIO, favorites = setOf(Tool.RULER, Tool.TONE))
        assertEquals(listOf(Tool.TONE), sections.favorites)
        assertEquals(listOf(Tool.SOUND_METER, Tool.TUNER), sections.others)
    }

    @Test
    fun `finds tools by a unique id`() {
        Tool.entries.forEach { assertEquals(it, Tool.fromId(it.id)) }
        assertNull(Tool.fromId("unknown"))
        assertNull(Tool.fromId(null))
    }
}
