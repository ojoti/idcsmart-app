package com.mianyupro.client.core.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AesPasswordCipherTest {

    @Test
    fun `matches server aes vector`() {
        assertEquals(
            "HP/j1aJhw+GoD5XkYgGejQ==",
            AesPasswordCipher.encrypt("buyer@test.com", "idcsmart.finance", "9311019310287172"),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects bad key length`() {
        AesPasswordCipher.encrypt("x", "short", "9311019310287172")
    }

    @Test
    fun `secret box round trip`() {
        val box = AesGcmBox(ByteArray(32) { (it + 1).toByte() })
        val sealed = box.seal("jwt.payload.sig")
        assertEquals("jwt.payload.sig", box.open(sealed))
    }

    @Test
    fun `secret box rejects tampered payload`() {
        val box = AesGcmBox(ByteArray(32) { (it + 1).toByte() })
        val sealed = box.seal("secret")
        val tampered = sealed.dropLast(4) + "AAAA"
        assertNull(box.open(tampered))
    }

    @Test
    fun `secret box opens foreign payload to null`() {
        val box = AesGcmBox(ByteArray(32) { 7 })
        assertNull(box.open("not-base64!!"))
        assertNotNull("noop", "noop")
    }
}