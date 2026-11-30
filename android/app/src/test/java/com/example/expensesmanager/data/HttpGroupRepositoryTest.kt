package com.example.expensesmanager.data

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class HttpGroupRepositoryTest {
    @Test
    fun newGroupAndLocalMemberUseTheirReturnedIds() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/groups") { exchange ->
            assertEquals(
                "Trips",
                JSONObject(
                    exchange.requestBody.bufferedReader().use {
                        it.readText()
                    },
                ).getString("name"),
            )
            val response = """{"id":"group-2","name":"Trips"}"""
            exchange.sendResponseHeaders(201, response.length.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.createContext("/groups/group-2/members") { exchange ->
            assertEquals(
                "Satoshi",
                JSONObject(
                    exchange.requestBody.bufferedReader().use {
                        it.readText()
                    },
                ).getString("display_name"),
            )
            val response = """{"id":"member-3","display_name":"Satoshi"}"""
            exchange.sendResponseHeaders(201, response.length.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.start()
        try {
            val repository = HttpGroupRepository("http://127.0.0.1:${server.address.port}")
            val group = repository.createGroup("Trips")
            val member = repository.createMember(group.id, "Satoshi")
            assertEquals("group-2", group.id)
            assertEquals("member-3", member.id)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun completeDownloadUsesServerAmountsAndCatalogIds() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/groups") { exchange ->
            val response = """[{"id":"group-1","name":"Household"}]"""
            exchange.sendResponseHeaders(200, response.length.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.createContext("/groups/group-1/download") { exchange ->
            val response = """{
                "group":{"id":"group-1","name":"Household"},
                "members":[{"id":"member-1","display_name":"Satoshi"},{"id":"member-2","display_name":"Ilaria"}],
                "categories":[{"id":"category-1","name":"Groceries"}],
                "transactions":[{"id":"expense-1","amount":"10","currency":"EUR","payer_id":"member-1",
                    "date":"2026-11-29","category_id":"category-1"}],
                "settlement_amounts":{"items":[{"member_id":"member-1","amount":"5"},
                    {"member_id":"member-2","amount":"-5"}]},"transaction_count":1
            }"""
            exchange.sendResponseHeaders(200, response.toByteArray().size.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.createContext("/categories") { exchange ->
            val response = """{"items":[{"id":"category-1","name":"Groceries"}]}"""
            exchange.sendResponseHeaders(200, response.length.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.start()
        try {
            val repository = HttpGroupRepository("http://127.0.0.1:${server.address.port}")
            assertEquals(listOf(Group("group-1", "Household")), repository.loadGroups())
            val data = repository.loadGroupOverview("group-1")
            assertEquals("Groceries", data.expenses.single().categoryName)
            assertEquals("Satoshi", data.expenses.single().payerName)
            assertEquals("5", data.settlementAmounts.first().amount)
            assertEquals("category-1", data.categories.single().id)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun rejectedSaveRetainsHttpCodeAndSendsExactAmountString() = runBlocking {
        var request: JSONObject? = null
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/groups/group-1/transactions") { exchange ->
            request = JSONObject(exchange.requestBody.bufferedReader().use { it.readText() })
            val response = """{"error":{"code":"GROUP_TRANSACTION_LIMIT_REACHED","message":"Full"}}"""
            exchange.sendResponseHeaders(409, response.length.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.start()
        try {
            val repository = HttpGroupRepository("http://127.0.0.1:${server.address.port}")
            val expense = NewExpense("10.50", "category-1", "member-1", "2026-11-29", listOf("member-2"))
            val failure = assertThrows(ApiFailure.Rejected::class.java) {
                runBlocking { repository.createExpense("group-1", expense) }
            }
            assertEquals(409, failure.status)
            assertEquals("GROUP_TRANSACTION_LIMIT_REACHED", failure.code)
            assertEquals("10.50", request?.getString("amount"))
            assertEquals("member-2", request?.getJSONObject("split")?.getJSONArray("receiver_ids")?.getString(0))
        } finally {
            server.stop(0)
        }
    }
}
