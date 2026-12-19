package com.mianyupro.client.feature.flowpacket

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlowPacketParsingTest {

    private fun obj(json: String) = Json.parseToJsonElement(json).jsonObject

    @Test
    fun `parses grouped packets and detects active packets`() {
        val groups = parseFlowMineGroups(
            obj(
                """
                {"list":[{"host_id":17,"host_name":"host-a","product_name":"香港云","host_status":"Active",
                "dedicate_ip":"1.2.3.4","total_gb":150,"packets":[
                {"id":1,"packet_name":"100G包","size_gb":100,"due_time":0,"status":1,"expired":false,"create_time":1700000000},
                {"id":2,"packet_name":"","size_gb":50.5,"due_time":1700000000,"status":1,"expired":true,"create_time":1700000000},
                {"id":3,"packet_name":"旧包","size_gb":10,"due_time":1700000000,"status":2,"expired":false,"create_time":1700000000}
                ]}]}
                """.trimIndent(),
            ),
        )
        assertEquals(1, groups.size)
        val group = groups[0]
        assertEquals(17L, group.hostId)
        assertEquals("Active", group.hostStatus)
        assertEquals(150.0, group.totalGb, 0.001)
        assertEquals(3, group.packets.size)
        assertTrue(group.packets[0].active)
        assertFalse(group.packets[1].active)
        assertEquals("流量包", group.packets[1].packetName)
        assertFalse(group.packets[2].active)
    }

    @Test
    fun `parses purchasable hosts`() {
        val hosts = parseFlowHosts(
            obj(
                """{"list":[{"id":17,"name":"host-a","status":"Active","product_name":"香港云","dedicate_ip":"1.2.3.4"},
                {"id":"18","name":"host-b","status":"Suspended","product_name":"美国云","dedicate_ip":null}]}""",
            ),
        )
        assertEquals(2, hosts.size)
        assertEquals(18L, hosts[1].id)
        assertEquals("", hosts[1].ip)
        assertEquals("香港云（host-a）", hosts[0].displayName)
    }

    @Test
    fun `validity text follows valid_days semantics`() {
        fun offer(days: Int, mode: String = "") = FlowPacketOffer(
            id = 1, name = "包", capacity = 10, billingMode = 0, minCapacity = 0, maxCapacity = 0,
            price = 1.0, validDays = days, validityMode = mode, description = "",
            monthlyLimit = 0, monthlyCount = 0, monthlyLeft = 0, monthlyReached = false,
            stock = 0, stockEnabled = false,
        )
        assertEquals("截至上游本次流量重置", offer(-1).validText)
        assertEquals("截至上游本次流量重置", offer(0, "traffic_cycle").validText)
        assertEquals("永久有效", offer(0).validText)
        assertEquals("有效期 30 天", offer(30).validText)
    }

    @Test
    fun `parses offers with billing mode limits and stock`() {
        val offers = parseFlowOffers(
            obj(
                """
                {"list":[
                {"id":11,"name":"固定包","capacity":"100","billing_mode":0,"min_capacity":0,"max_capacity":0,"price":"12.50",
                 "long_term_valid":0,"valid_days":-1,"validity_mode":"traffic_cycle","description":"说明",
                 "monthly_purchase_limit":0,"monthly_purchase_count":0,"monthly_purchase_left":0,"monthly_purchase_limit_reached":0,
                 "stock":5,"stock_enable":1,"is_agent":0},
                {"id":12,"name":"总量包","capacity":0,"billing_mode":1,"min_capacity":10,"max_capacity":100,"price":0.5,
                 "long_term_valid":1,"valid_days":0,"validity_mode":"forever","description":"",
                 "monthly_purchase_limit":2,"monthly_purchase_count":2,"monthly_purchase_left":0,"monthly_purchase_limit_reached":1,
                 "stock":0,"stock_enable":1,"is_agent":1}
                ]}
                """.trimIndent(),
            ),
        )
        assertEquals(2, offers.size)
        val fixed = offers[0]
        assertFalse(fixed.isTotalBilling)
        assertEquals(100, fixed.capacity)
        assertEquals(12.5, fixed.price, 0.0001)
        assertEquals("截至上游本次流量重置", fixed.validText)
        assertFalse(fixed.soldOut)
        assertTrue(fixed.stockEnabled)
        val total = offers[1]
        assertTrue(total.isTotalBilling)
        assertEquals(10, total.minCapacity)
        assertEquals(100, total.maxCapacity)
        assertTrue(total.monthlyReached)
        assertTrue(total.soldOut)
        assertEquals("永久有效", total.validText)
    }
}
