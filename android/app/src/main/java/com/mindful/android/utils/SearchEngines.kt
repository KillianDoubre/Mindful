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

object SearchEngines {
    /// Host (optional scheme and www) then `/search?`. Google is matched on
    /// every country domain: google.fr, google.co.uk, google.com.br...
    private val SAFE_PARAM_SEARCH = Regex(
        """^(https?://)?(www\.)?(google\.[a-z]{2,3}(\.[a-z]{2})?|bing\.com)/search\?""",
        RegexOption.IGNORE_CASE,
    )

    /** Whether [url] is a Google/Bing search page, where `safe=active` enforces SafeSearch. */
    fun isSafeSearchParamEngine(url: String): Boolean = SAFE_PARAM_SEARCH.containsMatchIn(url)
}
