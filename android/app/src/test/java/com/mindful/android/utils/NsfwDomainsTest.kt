package com.mindful.android.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NsfwDomainsTest {

    private val domains = NsfwDomains.init()

    @Test
    fun `mainstream sites that show up in film and actor searches are not listed`() {
        for (domain in listOf("allocine.fr", "doctissimo.fr", "eonline.com", "justjared.com")) {
            assertFalse(domain, domains[domain] == true)
        }
    }

    @Test
    fun `adult sites are still listed`() {
        assertTrue(domains["pornhub.com"] == true)
    }
}
