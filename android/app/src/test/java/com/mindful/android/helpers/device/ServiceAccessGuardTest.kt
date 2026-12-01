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
package com.mindful.android.helpers.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServiceAccessGuardTest {
    private val mindful =
        "com.mindful.android/com.mindful.android.services.accessibility.MindfulAccessibilityService"
    private val other = "com.other.app/com.other.app.SomeService"

    @Test
    fun `adds the service when the setting is empty or missing`() {
        assertEquals(mindful, ServiceAccessGuard.withService(null, mindful))
        assertEquals(mindful, ServiceAccessGuard.withService("", mindful))
        assertEquals(mindful, ServiceAccessGuard.withService("null", mindful))
    }

    @Test
    fun `keeps the other enabled services`() {
        assertEquals("$other:$mindful", ServiceAccessGuard.withService(other, mindful))
    }

    @Test
    fun `returns null when the service is already enabled`() {
        assertNull(ServiceAccessGuard.withService(mindful, mindful))
        assertNull(ServiceAccessGuard.withService("$other:$mindful", mindful))
    }

    @Test
    fun `recognises the short component form android may store`() {
        val short = "com.mindful.android/.services.accessibility.MindfulAccessibilityService"
        assertNull(ServiceAccessGuard.withService("$other:$short", mindful))
    }

    @Test
    fun `ignores blank entries left by other tools`() {
        assertEquals("$other:$mindful", ServiceAccessGuard.withService(":$other:", mindful))
    }
}
