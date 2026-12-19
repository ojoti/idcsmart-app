package com.mianyupro.client.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinkTest {

    @Test
    fun `parses custom scheme links`() {
        assertEquals(DeepLink.Host(123), DeepLink.parseString("idcsmart://host/123"))
        assertEquals(DeepLink.Order(45), DeepLink.parseString("idcsmart://order/45"))
        assertEquals(DeepLink.Ticket(7), DeepLink.parseString("idcsmart://ticket/7/"))
        assertEquals(DeepLink.Product(88), DeepLink.parseString("IDCSMART://Product/88?from=push#top"))
    }

    @Test
    fun `parses https links with app prefix`() {
        assertEquals(DeepLink.Host(17), DeepLink.parseString("https://example.com/app/host/17"))
        assertEquals(DeepLink.Order(9), DeepLink.parseString("https://example.com/app/order/9"))
        assertEquals(DeepLink.Ticket(3), DeepLink.parseString("http://localhost/app/ticket/3"))
        assertEquals(DeepLink.Product(5), DeepLink.parseString("https://example.com/idc/app/product/5"))
    }

    @Test
    fun `parses https links without app prefix`() {
        assertEquals(DeepLink.Host(2), DeepLink.parseString("https://example.com/host/2"))
        assertEquals(DeepLink.Order(6), DeepLink.parseString("https://example.com/sub/order/6"))
    }

    @Test
    fun `rejects unknown or malformed links`() {
        assertNull(DeepLink.parseString(null))
        assertNull(DeepLink.parseString(""))
        assertNull(DeepLink.parseString("idcsmart://host"))
        assertNull(DeepLink.parseString("idcsmart://host/abc"))
        assertNull(DeepLink.parseString("idcsmart://host/0"))
        assertNull(DeepLink.parseString("idcsmart://host/-3"))
        assertNull(DeepLink.parseString("idcsmart://unknown/12"))
        assertNull(DeepLink.parseString("https://example.com/app/"))
        assertNull(DeepLink.parseString("ftp://example.com/app/host/1"))
        assertNull(DeepLink.parseString("not a link"))
        assertNull(DeepLink.parse(null))
    }
}
