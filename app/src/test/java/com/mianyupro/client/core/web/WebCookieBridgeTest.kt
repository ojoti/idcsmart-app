package com.mianyupro.client.core.web

import org.junit.Assert.assertEquals
import org.junit.Test

class WebCookieBridgeTest {

    @Test
    fun `builds session cookie`() {
        assertEquals(
            "idcsmart_jwt=abc.def.ghi; Path=/",
            WebCookieBridge.cookieFor("abc.def.ghi"),
        )
    }
}