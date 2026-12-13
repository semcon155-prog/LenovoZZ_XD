package com.example

import com.example.core.i18n.AppLanguage
import com.example.core.i18n.stringsFor
import com.example.data.local.ProjectType
import com.example.ui.theme.AppAppearance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `language switching resolves English and Hindi strings`() {
        val en = stringsFor(AppLanguage.ENGLISH)
        val hi = stringsFor(AppLanguage.HINDI)
        assertEquals("TAGWAT AI SOFT", en.appName)
        assertEquals("TAGWAT AI SOFT", hi.appName)
        assertNotEquals(en.navSettings, hi.navSettings)
        assertEquals(AppLanguage.HINDI, AppLanguage.fromCode("hi"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("unknown"))
    }

    @Test
    fun `appearance enum resolves safely`() {
        assertEquals(AppAppearance.OBSIDIAN, AppAppearance.fromKey("obsidian"))
        assertEquals(AppAppearance.MIDNIGHT, AppAppearance.fromKey("midnight"))
        assertEquals(AppAppearance.LIGHT, AppAppearance.fromKey("light"))
        assertEquals(AppAppearance.OBSIDIAN, AppAppearance.fromKey(null))
    }

    @Test
    fun `project types cover all studios`() {
        assertEquals(9, ProjectType.entries.size)
    }
}
