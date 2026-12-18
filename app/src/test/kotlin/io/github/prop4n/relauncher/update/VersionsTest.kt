package io.github.prop4n.relauncher.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionsTest {

    @Test
    fun tagsAndPlainVersionsReadTheSame() {
        assertEquals(listOf(1, 4, 2), Versions.parse("v1.4.2"))
        assertEquals(listOf(1, 4, 2), Versions.parse("1.4.2"))
        assertEquals(listOf(2, 0), Versions.parse("v2.0-beta"))
        assertNull(Versions.parse("nightly"))
    }

    @Test
    fun aHigherVersionIsNewerPartByPart() {
        assertTrue(Versions.isNewer("v1.10.0", "1.9.9"))
        assertTrue(Versions.isNewer("v2.0", "1.99.99"))
        assertTrue(Versions.isNewer("v1.0.1", "1.0"))
        assertFalse(Versions.isNewer("v1.0.0", "1.0"))
        assertFalse(Versions.isNewer("v1.2.0", "1.3.0"))
    }

    @Test
    fun unreadableVersionsNeverAskForAnUpdate() {
        assertFalse(Versions.isNewer("nightly", "1.0.0"))
        assertFalse(Versions.isNewer("v1.0.0", "0.0.0-dev"))
    }
}
