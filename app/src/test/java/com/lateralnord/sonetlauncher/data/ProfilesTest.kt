package com.lateralnord.sonetlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfilesTest {
    private val gmail = "com.google.android.gm/.ConversationListActivityGmail"

    @Test
    fun personalKeysAreThePlainComponent() {
        assertEquals(gmail, appKey(gmail, null))
        assertNull(profileSerialOf(gmail))
        assertEquals(gmail, personalKeyOf(gmail))
    }

    @Test
    fun otherProfilesKeysCarryTheirSerial() {
        val key = appKey(gmail, 10)
        assertEquals(10L, profileSerialOf(key))
        assertEquals(gmail, personalKeyOf(key))
        assertEquals("com.google.android.gm", packageOf(key))
    }

    @Test
    fun shortcutKeysWorkLikeAppKeysWhateverTheirId() {
        // Ids can contain the characters that separate a key's parts.
        val id = "chat/42#work"
        val personal = shortcutKey("org.telegram.messenger", id, null)
        assertEquals("org.telegram.messenger", packageOf(personal))
        assertNull(profileSerialOf(personal))
        assertEquals(personal, personalKeyOf(personal))
        val work = shortcutKey("org.telegram.messenger", id, 10)
        assertEquals("org.telegram.messenger", packageOf(work))
        assertEquals(10L, profileSerialOf(work))
        assertEquals(personal, personalKeyOf(work))
        // Never the same as an app's key, or another shortcut's.
        assertNotEquals(personal, shortcutKey("org.telegram.messenger", "chat/43#work", null))
        assertNotEquals(gmail, shortcutKey("com.google.android.gm", ".ConversationListActivityGmail", null))
    }

    @Test
    fun cloneJoinsItsOriginalsSection() {
        val layout = SectionLayout(top = listOf("a"), dividers = listOf(Divider("1", listOf("b", "c"))), defaultDividerId = "1")
        assertEquals(listOf("a", "a#11"), layout.withNextTo("a#11", "a").top)
        assertEquals(listOf("b", "c", "b#11"), layout.withNextTo("b#11", "b").dividers.single().members)
        // In the default section, which the clone is in already.
        assertEquals(layout, layout.withNextTo("d#11", "d"))
    }
}
