package com.danielneira.setronomo.ui.strings

import com.danielneira.setronomo.domain.Accent
import com.danielneira.setronomo.domain.Measure
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Completeness of the one string table (T17, N4, D6; plan §9.3). The table is read by reflection
 * over its nested objects, so a section or key added to `Strings.kt` is covered without a test
 * edit, and a section the plan names but the table lacks fails the first test.
 */
class StringsTest {
    /** The fourteen sections §9.3 names, in its order. */
    private val planSections = setOf(
        "Common",
        "Format",
        "Symbol",
        "Navigation",
        "Metronome",
        "BeatDots",
        "BpmEntry",
        "SongName",
        "SongDuration",
        "SaveSong",
        "Setlists",
        "Songs",
        "Database",
        "Audio",
    )

    private val sections: List<Pair<String, Any>> = Strings::class.java.declaredClasses.map { section ->
        section.simpleName to section.getField("INSTANCE").get(null)
    }

    @Test
    fun `every section of the plan's table is present`() {
        assertEquals(planSections, sections.map { it.first }.toSet())
    }

    @Test
    fun `every fixed string is non-blank`() {
        val fixed = sections.flatMap { (section, instance) ->
            instance.javaClass.declaredFields
                .filter { Modifier.isStatic(it.modifiers) && it.type == String::class.java }
                .map { field -> "$section.${field.name}" to field.get(null) as String }
        }

        assertTrue(fixed.isNotEmpty())
        fixed.forEach { (key, value) -> assertTrue(value.isNotBlank(), "$key is blank") }
    }

    @Test
    fun `every interpolation returns non-blank for a sample argument`() {
        val interpolations = sections.flatMap { (section, instance) ->
            instance.javaClass.declaredMethods
                .filter { !it.isSynthetic && !Modifier.isStatic(it.modifiers) }
                .map { method -> Triple("$section.${method.name}", instance, method) }
        }

        assertEquals(21, interpolations.size, "the table's interpolation count changed")
        interpolations.forEach { (key, instance, method) ->
            val args = method.parameterTypes.map(::sampleArgument).toTypedArray()
            val value = try {
                method.invoke(instance, *args) as String
            } catch (error: InvocationTargetException) {
                throw AssertionError("$key threw for sample arguments", error.cause)
            }
            assertTrue(value.isNotBlank(), "$key returned a blank string")
        }
    }

    @Test
    fun `the duration formats are 3 45 and 0 45`() {
        assertEquals("3:45", Strings.Format.duration(225))
        assertEquals("0:45", Strings.Format.duration(45))
    }

    @Test
    fun `the four symbol glyphs are each a single codepoint`() {
        listOf(
            Strings.Symbol.DECREASE_BPM,
            Strings.Symbol.INCREASE_BPM,
            Strings.Symbol.MOVE_UP,
            Strings.Symbol.MOVE_DOWN,
        ).forEach { glyph -> assertEquals(1, glyph.codePointCount(0, glyph.length), "$glyph is not one codepoint") }
    }

    @Test
    fun `the shared song count reads one song or several songs`() {
        assertEquals("1 song", Strings.Setlists.songCount(1))
        assertEquals("0 songs", Strings.Setlists.songCount(0))
        assertEquals("2 songs", Strings.Setlists.songCount(2))
    }

    @Test
    fun `the setlist delete dialog names the setlist and its song count`() {
        assertEquals(
            "\"Example list\" and its 3 songs will be deleted.",
            Strings.Setlists.deleteMessage("Example list", 3),
        )
        assertEquals(
            "\"Example list\" and its 1 song will be deleted.",
            Strings.Setlists.deleteMessage("Example list", 1),
        )
    }

    @Test
    fun `the song delete dialog names the song`() {
        assertEquals(
            "\"Song 1\" will be deleted from this setlist.",
            Strings.Songs.deleteMessage("Song 1"),
        )
    }

    private fun sampleArgument(type: Class<*>): Any = when (type) {
        Int::class.javaPrimitiveType -> 225
        String::class.java -> "Ada"
        Boolean::class.javaPrimitiveType -> true
        Measure::class.java -> Measure.FOUR_FOUR
        Accent::class.java -> Accent.ACCENT
        else -> throw AssertionError("no sample argument for ${type.name}")
    }
}
