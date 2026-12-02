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

import java.net.URLEncoder

/**
 * Turns text shared to Mindful (Android "Share" menu) into the `capture` deep
 * link, so Flutter handles it like any other link and offers task or note.
 */
object ShareCapture {
    private const val CAPTURE_URI = "com.mindful.android://open/capture"

    /** The capture deep link for [text], or null when there is nothing to save. */
    fun captureUri(text: String?, subject: String?): String? {
        if (text.isNullOrBlank()) return null
        val query = StringBuilder("text=").append(encode(text))
        subject?.trim()?.takeIf { it.isNotEmpty() }?.let {
            query.append("&subject=").append(encode(it))
        }
        return "$CAPTURE_URI?$query"
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
