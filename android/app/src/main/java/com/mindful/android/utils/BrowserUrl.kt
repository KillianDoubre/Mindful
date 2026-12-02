/*
 *
 *  *
 *  *  * Copyright (c) 2024 Mindful (https://github.com/akaMrNagar/Mindful)
 *  *  * Author : Pawan Nagar (https://github.com/akaMrNagar)
 *  *  *
 *  *  * This source code is licensed under the GPL-2.0 license license found in the
 *  *  * LICENSE file in the root directory of this source tree.
 *  *
 *
 */
package com.mindful.android.utils

import java.net.URI

/**
 * Pure helpers to read the URL a browser toolbar is showing.
 *
 * Kept free of Android classes so the rules can be unit tested.
 */
object BrowserUrl {

    private val whitespace = Regex("\\s+")

    /**
     * Returns the URL shown by a toolbar label, or null when the label is not one.
     *
     * Firefox's Compose address bar has no text and describes itself as
     * `"<url>. <hint>"` (e.g. `" google.com/search?q=x. Recherche ou adresse"`),
     * so only the leading token is the URL, minus the sentence's final dot.
     */
    fun fromToolbarLabel(label: CharSequence?): String? {
        val token = label?.toString()?.trim()?.split(whitespace)?.firstOrNull()
            ?.trimEnd('.')
            ?: return null
        return token.takeIf(::looksLikeUrl)
    }

    /** True for a single token whose host is dotted and ends with a real TLD. */
    fun looksLikeUrl(value: String): Boolean {
        if (value.isEmpty() || value.length > 2048 || value.any(Char::isWhitespace)) return false
        if (!value.contains('.')) return false

        val withScheme = if (value.contains("://")) value else "https://$value"
        val host = runCatching { URI(withScheme).host }.getOrNull()
            ?.trimEnd('.')
            ?: return false

        val tld = host.substringAfterLast('.', "")
        return host.contains('.') && tld.length >= 2 && tld.any(Char::isLetter) &&
                tld.all { it.isLetterOrDigit() || it == '-' }
    }
}
