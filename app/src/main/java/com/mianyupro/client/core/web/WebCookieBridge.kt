package com.mianyupro.client.core.web

object WebCookieBridge {
    fun cookieFor(jwt: String): String = "idcsmart_jwt=$jwt; Path=/"
}