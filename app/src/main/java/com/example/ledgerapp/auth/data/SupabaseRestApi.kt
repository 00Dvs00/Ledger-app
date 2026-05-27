package com.example.ledgerapp.auth.data

import android.util.Log
import com.example.ledgerapp.auth.model.AuthSession
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseRestApi @Inject constructor(
    private val json: Json,
    private val client: OkHttpClient
) {
    private val tag = "SupabaseRestApi"

    fun signUpWithEmail(email: String, password: String): AuthSession {
        val body = buildJsonObject {
            put("email", JsonPrimitive(email.trim()))
            put("password", JsonPrimitive(password))
        }
        val response = request("POST", "/auth/v1/signup", null, body)
        return (response as? JsonObject ?: error("Unexpected auth payload")).toAuthSession()
    }

    fun signInWithEmail(email: String, password: String): AuthSession {
        val body = buildJsonObject {
            put("email", JsonPrimitive(email.trim()))
            put("password", JsonPrimitive(password))
        }
        val response = request("POST", "/auth/v1/token?grant_type=password", null, body)
        return (response as? JsonObject ?: error("Unexpected auth payload")).toAuthSession()
    }

    fun refreshSession(refreshToken: String): AuthSession {
        val body = buildJsonObject {
            put("refresh_token", JsonPrimitive(refreshToken))
        }
        val response = request("POST", "/auth/v1/token?grant_type=refresh_token", null, body)
        return (response as? JsonObject ?: error("Unexpected auth payload")).toAuthSession()
    }

    fun createShop(accessToken: String, ownerUserId: String, shopName: String): String {
        val body = buildJsonObject {
            put("name", JsonPrimitive(shopName))
            put("owner_id", JsonPrimitive(ownerUserId))
        }
        val response = request(
            method = "POST",
            path = "/rest/v1/shops",
            bearerToken = accessToken,
            body = body,
            additionalHeaders = mapOf("Prefer" to "return=representation")
        )
        val shopObject = (response as? JsonArray)?.get(0)?.jsonObject
            ?: (response as? JsonObject)
            ?: error("Failed to create shop")

        val shopId = shopObject["id"]?.jsonPrimitive?.contentOrNull 
            ?: shopObject["shop_id"]?.jsonPrimitive?.contentOrNull 
            ?: error("Missing shop id in response")

        // Add owner to shop_members
        val memberBody = buildJsonObject {
            put("shop_id", JsonPrimitive(shopId))
            put("user_id", JsonPrimitive(ownerUserId))
            put("role", JsonPrimitive("owner"))
        }
        try {
            request(
                method = "POST",
                path = "/rest/v1/shop_members",
                bearerToken = accessToken,
                body = memberBody
            )
        } catch (e: Exception) {
            Log.e(tag, "Failed to add owner to shop_members: ${e.message}")
        }

        return shopId
    }

    fun getShops(accessToken: String): List<JsonObject> {
        // Fetch shops where user is a member
        // For simplicity, we fetch from shop_members and then the shop details, or just use a view if available.
        // Let's assume we can query shops directly if RLS allows based on membership, 
        // but often we query shop_members joined with shops.
        // For MVP, let's just query shops table directly assuming RLS is set up to filter by member/owner.
        val response = request(
            method = "GET",
            path = "/rest/v1/shops?select=*",
            bearerToken = accessToken,
            body = null
        )
        return (response as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()
    }

    fun inviteMember(accessToken: String, ownerUserId: String, shopId: String, inviteeIdentifier: String) {
        val body = buildJsonObject {
            put("shop_id", JsonPrimitive(shopId))
            put("user_id", JsonPrimitive(inviteeIdentifier)) // Assuming identifier is user_id for now
            put("role", JsonPrimitive("member"))
        }
        request(
            method = "POST",
            path = "/rest/v1/shop_members",
            bearerToken = accessToken,
            body = body
        )
    }

    fun removeMember(accessToken: String, ownerUserId: String, shopId: String, memberUserId: String) {
        request(
            method = "DELETE",
            path = "/rest/v1/shop_members?shop_id=eq.$shopId&user_id=eq.$memberUserId",
            bearerToken = accessToken,
            body = null
        )
    }

    private fun request(
        method: String,
        path: String,
        bearerToken: String?,
        body: JsonObject?,
        additionalHeaders: Map<String, String> = emptyMap()
    ): JsonElement {
        try {
            val url = SupabaseConfig.URL + path
            val requestBody = if (body != null && method != "GET" && method != "DELETE") {
                json.encodeToString(JsonObject.serializer(), body)
                    .toRequestBody("application/json".toMediaType())
            } else null

            val rb = Request.Builder().url(url)
            when (method) {
                "GET", "DELETE" -> rb.method(method, null)
                else -> rb.method(method, requestBody)
            }

            rb.addHeader("apikey", SupabaseConfig.PUBLISHABLE_KEY)
            rb.addHeader("Content-Type", "application/json")
            if (!bearerToken.isNullOrBlank()) {
                rb.addHeader("Authorization", "Bearer $bearerToken")
            }
            additionalHeaders.forEach { (k, v) -> rb.addHeader(k, v) }

            val resp = client.newCall(rb.build()).execute()
            val content = resp.body?.string() ?: ""

            Log.d(tag, "Request: $method $path | Code: ${resp.code}")

            if (!resp.isSuccessful) {
                throw Exception("HTTP ${resp.code}: $content")
            }

            return if (content.isBlank()) JsonObject(emptyMap()) else json.parseToJsonElement(content)
        } catch (e: Exception) {
            Log.e(tag, "Request failed", e)
            throw e
        }
    }

    private fun JsonObject.toAuthSession(): AuthSession {
        val accessToken = this["access_token"]?.jsonPrimitive?.contentOrNull ?: error("Missing access_token")
        val refreshToken = this["refresh_token"]?.jsonPrimitive?.contentOrNull ?: error("Missing refresh_token")
        val expiresIn = this["expires_in"]?.jsonPrimitive?.intOrNull ?: 3600
        val userObject = this["user"]?.jsonObject ?: JsonObject(emptyMap())
        val userId = userObject["id"]?.jsonPrimitive?.contentOrNull ?: error("Missing user id")
        val email = userObject["email"]?.jsonPrimitive?.contentOrNull
        val expiresAt = (System.currentTimeMillis() / 1000L) + expiresIn

        return AuthSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = userId,
            email = email,
            expiresAtEpochSeconds = expiresAt
        )
    }
}
