package com.mianyupro.client.core.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppConfigTest {

    @Test
    fun `normalizes base url to trailing slash`() {
        val cfg = AppConfig.parse(
            """{"base_url":"http://localhost","site_name":"客户中心",
               "aes_key":"idcsmart.finance","aes_iv":"9311019310287172","allow_cleartext":true}""",
        )
        assertEquals("http://localhost/", cfg.baseUrl)
        assertEquals("http://localhost/console/v1/", cfg.apiBase)
    }

    @Test
    fun `keeps explicit path base`() {
        val cfg = AppConfig.parse(
            """{"base_url":"http://x.com/idc/","site_name":"s",
               "aes_key":"k","aes_iv":"i","allow_cleartext":false}""",
        )
        assertEquals("http://x.com/idc/", cfg.baseUrl)
        assertEquals("http://x.com/idc/console/v1/", cfg.apiBase)
        assertTrue(!cfg.allowCleartext)
    }

    @Test
    fun `unknown keys are ignored`() {
        val cfg = AppConfig.parse(
            """{"base_url":"http://a/","extra":123}""",
        )
        assertEquals("http://a/", cfg.baseUrl)
    }
}