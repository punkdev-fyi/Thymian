package fyi.punkdev.thymian.settings

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.File
import java.security.MessageDigest

/**
 * The Thyme theme's colours are a copy of a published file, never edited here
 * (specification 8.19). A new version replaces the file and the digest together.
 */
class ThymeThemeTest {
    // Gradle runs each module's tests from the module directory.
    private val themeFile = File("src/main/res/values/thyme.xml")

    @Test
    fun `the theme file is the one published in release 1_1_0`() {
        val digest = MessageDigest.getInstance("SHA-256").digest(themeFile.readBytes())

        assertEquals(
            "d30d7e0b9ccd392820b4eadefe5bbce4b20e9e97cc9a53ac77620f3048115f00",
            digest.joinToString(separator = "") { byte -> "%02x".format(byte) },
            "${themeFile.path} differs from thyme.xml in thyme-theme v1.1.0",
        )
    }

    @Test
    fun `the Thyme pink swatch is the colour of the theme's primary text`() {
        val primaryText =
            Regex("""<color name="thyme_primary_text">#([0-9a-f]{6})</color>""")
                .findAll(themeFile.readText())
                .single()
                .groupValues[1]
        val swatch = ColourPalette.swatches.single { namedColour -> namedColour.name == "Thyme pink" }

        assertEquals(primaryText, "%06x".format(swatch.rgb))
    }
}
