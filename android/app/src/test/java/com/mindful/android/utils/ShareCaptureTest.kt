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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShareCaptureTest {

    @Test
    fun `shared text becomes an encoded capture deep link`() {
        assertEquals(
            "com.mindful.android://open/capture?text=Lire+%C3%A7a+%26+r%C3%A9pondre%0Avite",
            ShareCapture.captureUri("Lire ça & répondre\nvite", null),
        )
    }

    @Test
    fun `the subject is passed along when present`() {
        assertEquals(
            "com.mindful.android://open/capture?text=https%3A%2F%2Fex.com%2Fa%3Fb%3D1&subject=Article",
            ShareCapture.captureUri("https://ex.com/a?b=1", " Article "),
        )
    }

    @Test
    fun `nothing to capture gives no link`() {
        assertNull(ShareCapture.captureUri(null, null))
        assertNull(ShareCapture.captureUri("  ", "subject only"))
    }
}
