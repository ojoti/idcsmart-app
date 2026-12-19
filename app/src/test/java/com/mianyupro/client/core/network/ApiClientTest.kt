package com.mianyupro.client.core.network

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.http.GET

class ApiClientTest {

    interface TestApi {
        @GET("ping")
        suspend fun ping(): ApiResponse<JsonObject>
    }

    @Test
    fun `injects bearer token and parses envelope`() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            val retrofit = ApiClient.create(
                baseUrl = server.url("/console/v1/").toString(),
                tokenProvider = { "abc" },
                sessionEvents = SessionEvents(),
            )
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"status":200,"msg":"ok","data":{"x":1}}"""),
            )

            val response = retrofit.create(TestApi::class.java).ping()

            assertEquals(200, response.status)
            assertEquals("ok", response.msg)
            assertEquals("1", response.data?.get("x").toString())
            val request = server.takeRequest()
            assertEquals("Bearer abc", request.getHeader("Authorization"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `omits authorization when token absent`() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            val retrofit = ApiClient.create(
                baseUrl = server.url("/console/v1/").toString(),
                tokenProvider = { null },
                sessionEvents = SessionEvents(),
            )
            server.enqueue(MockResponse().setBody("""{"status":200,"msg":"ok"}"""))
            retrofit.create(TestApi::class.java).ping()
            assertEquals(null, server.takeRequest().getHeader("Authorization"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `business error keeps status and msg`() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            val retrofit = ApiClient.create(
                baseUrl = server.url("/console/v1/").toString(),
                tokenProvider = { null },
                sessionEvents = SessionEvents(),
            )
            server.enqueue(MockResponse().setBody("""{"status":400,"msg":"请输入密码"}"""))
            val response = retrofit.create(TestApi::class.java).ping()
            assertEquals(400, response.status)
            assertEquals("请输入密码", response.msg)
        } finally {
            server.shutdown()
        }
    }
}