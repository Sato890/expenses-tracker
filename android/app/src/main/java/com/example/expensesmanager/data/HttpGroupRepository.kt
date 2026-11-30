package com.example.expensesmanager.data

import com.example.expensesmanager.BuildConfig
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val REQUEST_TIMEOUT_MILLIS = 5000
private const val SUCCESS_START = 200
private const val SUCCESS_END = 299

sealed class ApiFailure(message: String, cause: Throwable? = null) : IOException(message, cause) {
    class Rejected(val status: Int, val code: String) : ApiFailure(code)
    class Connection(cause: Throwable) : ApiFailure("Could not connect to the server", cause)
    class Uncertain(cause: Throwable) : ApiFailure("The save outcome is unknown", cause)
}

class HttpGroupRepository(private val baseUrl: String = BuildConfig.API_BASE_URL) : GroupRepository {
    override suspend fun createGroup(name: String): Group = withContext(Dispatchers.IO) {
        val body = JSONObject(request("/groups", JSONObject().put("name", name)))
        Group(body.getString("id"), body.getString("name"))
    }

    override suspend fun createMember(groupId: String, name: String): Member = withContext(Dispatchers.IO) {
        val body = JSONObject(request("/groups/$groupId/members", JSONObject().put("display_name", name)))
        Member(body.getString("id"), body.getString("display_name"))
    }
    override suspend fun loadGroups(): List<Group> = withContext(Dispatchers.IO) {
        val items = JSONArray(request("/groups"))
        (0 until items.length()).map { index ->
            items.getJSONObject(index).let { Group(it.getString("id"), it.getString("name")) }
        }
    }

    override suspend fun loadGroupOverview(groupId: String): GroupOverview = withContext(Dispatchers.IO) {
        val body = JSONObject(request("/groups/$groupId/download"))
        val group = body.getJSONObject("group")
        val members = body.getJSONArray("members").objects().map {
            Member(it.getString("id"), it.getString("display_name"))
        }
        val categories = JSONObject(request("/categories")).getJSONArray("items").objects().map {
            Category(it.getString("id"), it.getString("name"))
        }
        val categoryNames = (
            body.getJSONArray("categories").objects().map {
                it.getString("id") to it.getString("name")
            } + categories.map { it.id to it.name }
            ).toMap()
        val memberNames = members.associate { it.id to it.name }
        val amounts = body.getJSONObject("settlement_amounts").getJSONArray("items").objects().map {
            MemberAmount(
                it.getString("member_id"),
                memberNames[it.getString("member_id")].orEmpty(),
                it.getString("amount"),
            )
        }
        val expenses = body.getJSONArray("transactions").objects().map {
            ExpenseSummary(
                id = it.getString("id"),
                amount = it.getString("amount"),
                currency = it.getString("currency"),
                payerName = memberNames[it.getString("payer_id")].orEmpty(),
                date = it.getString("date"),
                categoryName = categoryNames[it.getString("category_id")].orEmpty(),
            )
        }.sortedWith(compareByDescending<ExpenseSummary> { it.date }.thenByDescending { it.id })
        GroupOverview(
            groupId,
            group.getString("name"),
            null,
            members.map {
                it.name
            },
            expenses,
            amounts,
            members,
            categories,
        )
    }

    override suspend fun createExpense(groupId: String, expense: NewExpense): String = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("type", "expense")
            .put("amount", expense.amount)
            .put("category_id", expense.categoryId)
            .put("payer_id", expense.payerId)
            .put("date", expense.date)
            .put("split", JSONObject().put("type", "equal").put("receiver_ids", JSONArray(expense.receiverIds)))
        try {
            JSONObject(request("/groups/$groupId/transactions", payload)).getString("id")
        } catch (e: ConnectException) {
            throw ApiFailure.Connection(e)
        } catch (e: UnknownHostException) {
            throw ApiFailure.Connection(e)
        } catch (e: SocketTimeoutException) {
            throw ApiFailure.Uncertain(e)
        } catch (e: IOException) {
            // A connection can drop after the server commits. A rejected HTTP response is definitive.
            if (e is ApiFailure.Rejected) throw e
            throw ApiFailure.Uncertain(e)
        }
    }

    private fun request(path: String, payload: JSONObject? = null): String {
        val connection = URL("${baseUrl.trimEnd('/')}$path").openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = REQUEST_TIMEOUT_MILLIS
            connection.readTimeout = REQUEST_TIMEOUT_MILLIS
            connection.instanceFollowRedirects = false
            if (payload != null) {
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            val body = (if (status in SUCCESS_START..SUCCESS_END) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in SUCCESS_START..SUCCESS_END) {
                val code = runCatching { JSONObject(body).getJSONObject("error").getString("code") }
                    .getOrDefault("HTTP_$status")
                throw ApiFailure.Rejected(status, code)
            }
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map(::getJSONObject)
}
