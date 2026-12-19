package com.mianyupro.client.feature.account

import com.mianyupro.client.core.network.ApiResponse
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardRechargeParsingTest {

    private fun element(json: String): JsonElement = Json.parseToJsonElement(json)

    @Test
    fun `detects card recharge enabled from plugin config`() {
        val enabled = ApiResponse(
            status = 200,
            data = element("""{"settings":{"enable_card_recharge":"1","show_records":"1"},"credit":"12.50"}"""),
        )
        assertTrue(parseCardRechargeEnabled(enabled))

        val disabled = ApiResponse(
            status = 200,
            data = element("""{"settings":{"enable_card_recharge":"0"},"credit":"0.00"}"""),
        )
        assertFalse(parseCardRechargeEnabled(disabled))

        val numeric = ApiResponse(
            status = 200,
            data = element("""{"settings":{"enable_card_recharge":1}}"""),
        )
        assertTrue(parseCardRechargeEnabled(numeric))

        assertFalse(parseCardRechargeEnabled(null))
        assertFalse(parseCardRechargeEnabled(ApiResponse(status = 404, data = null)))
    }

    @Test
    fun `parses card recharge records with masked card numbers`() {
        val json = element(
            """
            {"list":[
            {"id":7,"batch_no":"B001","card_no":"ABCD****WXYZ","amount":"50.00","redeem_time":1700000000},
            {"id":"8","batch_no":"","card_no":"EFGH****1234","amount":10.5,"redeem_time":"1700000100"}
            ]}
            """.trimIndent(),
        )
        val records = parseCardRecords(ApiResponse(status = 200, data = json))
        assertEquals(2, records.size)
        assertEquals(7L, records[0].id)
        assertEquals("B001", records[0].batchNo)
        assertEquals("ABCD****WXYZ", records[0].cardNo)
        assertEquals("50.00", records[0].amount)
        assertEquals(1700000000L, records[0].redeemTime)
        assertEquals(8L, records[1].id)
        assertEquals("10.5", records[1].amount)
        assertEquals(1700000100L, records[1].redeemTime)
    }

    @Test
    fun `treats missing or malformed records as empty`() {
        assertTrue(parseCardRecords(null).isEmpty())
        assertTrue(parseCardRecords(ApiResponse(status = 400, data = null)).isEmpty())
        val badShape = ApiResponse<JsonElement>(
            status = 200,
            data = Json.parseToJsonElement("""{"list":"oops"}""").jsonObject,
        )
        assertTrue(parseCardRecords(badShape).isEmpty())
    }

    @Test
    fun `parses card flag and string fields from json object`() {
        val obj: JsonObject = element("""{"flag_int":1,"flag_str":"true","flag_zero":0,"text":"abc","num":12}""").jsonObject
        assertTrue(obj.cardFlag("flag_int"))
        assertTrue(obj.cardFlag("flag_str"))
        assertFalse(obj.cardFlag("flag_zero"))
        assertFalse(obj.cardFlag("missing"))
        assertEquals("abc", obj.cardStr("text"))
        assertEquals("12", obj.cardStr("num"))
        assertEquals("", obj.cardStr("missing"))
        assertEquals("", (null as JsonObject?).cardStr("text"))
    }
}
