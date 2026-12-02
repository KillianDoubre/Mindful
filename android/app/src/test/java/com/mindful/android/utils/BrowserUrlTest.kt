package com.mindful.android.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserUrlTest {

    @Test
    fun `firefox compose address bar label yields the url it shows`() {
        // Exact label read from Firefox 159 on the device
        assertEquals(
            "google.com/search?q=Jean+Dujardin+acteur",
            BrowserUrl.fromToolbarLabel(" google.com/search?q=Jean+Dujardin+acteur. Recherche ou adresse"),
        )
        assertEquals(
            "allocine.fr/film/fichefilm_gen_cfilm=1.html",
            BrowserUrl.fromToolbarLabel("allocine.fr/film/fichefilm_gen_cfilm=1.html. Search or enter address"),
        )
    }

    @Test
    fun `plain urls are kept as they are`() {
        assertEquals("https://www.imdb.com", BrowserUrl.fromToolbarLabel("https://www.imdb.com"))
        assertEquals("google.com", BrowserUrl.fromToolbarLabel("google.com"))
    }

    @Test
    fun `labels that are not urls are rejected`() {
        assertNull(BrowserUrl.fromToolbarLabel(null))
        assertNull(BrowserUrl.fromToolbarLabel(""))
        assertNull(BrowserUrl.fromToolbarLabel("Informations sur le site"))
        assertNull(BrowserUrl.fromToolbarLabel("5 onglets non privés ouverts. Appuyez pour changer"))
        assertNull(BrowserUrl.fromToolbarLabel("Jean Dujardin"))
        assertNull(BrowserUrl.fromToolbarLabel("v1.2"))
    }

    @Test
    fun `looksLikeUrl requires a dotted host and no whitespace`() {
        assertTrue(BrowserUrl.looksLikeUrl("fr.wikipedia.org/wiki/Jean_Dujardin"))
        assertFalse(BrowserUrl.looksLikeUrl("google.com/search?q=a b"))
        assertFalse(BrowserUrl.looksLikeUrl("hello"))
    }
}
