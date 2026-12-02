/*
 *
 *  *
 *  *  * Copyright (c) 2024 Mindful (https://github.com/akaMrNagar/Mindful)
 *  *  * Author : Pawan Nagar (https://github.com/akaMrNagar/Mindful)
 *  *  *
 *  *  * This source code is licensed under the GPL-2.0 license license found in the
 *  *  * LICENSE file in the root directory of this source tree.
 *  *
 *
 */
package com.mindful.android.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchEnginesTest {

    @Test
    fun `google search is recognised on every country domain`() {
        assertTrue(SearchEngines.isSafeSearchParamEngine("google.com/search?q=x"))
        assertTrue(SearchEngines.isSafeSearchParamEngine("https://www.google.fr/search?q=x"))
        assertTrue(SearchEngines.isSafeSearchParamEngine("www.google.co.uk/search?q=x"))
        assertTrue(SearchEngines.isSafeSearchParamEngine("google.com.br/search?q=x"))
        assertTrue(SearchEngines.isSafeSearchParamEngine("bing.com/search?q=x"))
    }

    @Test
    fun `other sites and google pages are not search engines`() {
        assertFalse(SearchEngines.isSafeSearchParamEngine("notgoogle.fr/search?q=x"))
        assertFalse(SearchEngines.isSafeSearchParamEngine("google.fr/maps?q=x"))
        assertFalse(SearchEngines.isSafeSearchParamEngine("example.com/google.fr/search"))
        assertFalse(SearchEngines.isSafeSearchParamEngine("mygoogle.fr.evil.com/search?q=x"))
    }
}
