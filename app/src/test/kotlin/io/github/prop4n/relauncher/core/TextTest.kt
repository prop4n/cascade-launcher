package io.github.prop4n.relauncher.core

import org.junit.Assert.assertEquals
import org.junit.Test

class TextTest {

    @Test
    fun foldingRemovesAccentsAndCase() {
        assertEquals("ete", Text.fold("Été"))
        assertEquals("francais", Text.fold("FRANÇAIS"))
    }

    @Test
    fun foldingKeepsEverythingElse() {
        assertEquals("1password - vault", Text.fold("1Password - Vault"))
    }
}
