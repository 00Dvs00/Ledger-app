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

    fun signUpWithEmail(email: String, password: String, displayName: String? = null): AuthSession {
        val body = buildJsonObject {
            put("email", JsonPrimitive(email.trim()))
            put("password", JsonPrimitive(password))
            displayName?.takeIf { it.isNotBlank() }?.let { name ->
                put("data", buildJsonObject { put("full_name", JsonPrimitive(name.trim())) })
            }
        }
        val response = request("POST", "/auth/v1/signup", null, body)
        val respObj = response as? JsonObject ?: error("Unexpected auth payload")

        // Supabase can be configured to require email confirmation and therefore
        // not return an access token on signup. In that case, surface a friendly
        // message up the stack instead of failing with a low-level parsing error.
        val maybeAccess = respObj["access_token"]?.jsonPrimitive?.contentOrNull
        return if (!maybeAccess.isNullOrBlank()) {
            respObj.toAuthSession()
        } else {
            // No access token - treat as "confirmation required" scenario.
            throw Exception("Account created — please check your email to confirm your account before signing in.")
        }
    }

    fun signInWithEmail(email: String, password: String, displayName: String? = null): AuthSession {
        val body = buildJsonObject {
            put("email", JsonPrimitive(email.trim()))
            put("password", JsonPrimitive(password))
            displayName?.takeIf { it.isNotBlank() }?.let { name ->
                put("data", buildJsonObject { put("full_name", JsonPrimitive(name.trim())) })
            }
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

    fun createShop(accessToken: String, ownerUserId: String, shopName: String, displayName: String? = null): String {
        val body = buildJsonObject {
            put("name", JsonPrimitive(shopName))
            put("owner_user_id", JsonPrimitive(ownerUserId))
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
            ?: error("Missing shop id in response: $shopObject")

        // Keep the owner visible as an active member row as well, since downstream
        // RLS policies for customer/transaction tables are membership-based.
        upsertShopMember(
            accessToken = accessToken,
            shopId = shopId,
            userId = ownerUserId,
            role = "owner",
            displayName = displayName
        )

        return shopId
    }

    fun getShops(accessToken: String): List<JsonObject> {
        val response = request(
            method = "GET",
            path = "/rest/v1/shops?select=*",
            bearerToken = accessToken,
            body = null
        )
        return (response as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()
    }

    fun getShopMembers(accessToken: String, shopId: String): List<JsonObject> {
        return try {
            val response = request(
                method = "GET",
                path = "/rest/v1/shop_members?shop_id=eq.$shopId&select=*",
                bearerToken = accessToken,
                body = null
            )
            (response as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()
        } catch (e: Exception) {
            Log.e(tag, "Failed to fetch shop members", e)
            emptyList()
        }
    }

    fun inviteMember(accessToken: String, ownerUserId: String, shopId: String, inviteeIdentifier: String) {
        val body = buildJsonObject {
            put("shop_id", JsonPrimitive(shopId))
            put("user_id", JsonPrimitive(inviteeIdentifier))
            put("role", JsonPrimitive("member"))
            put("membership_status", JsonPrimitive("active"))
        }
        request(
            method = "POST",
            path = "/rest/v1/shop_members",
            bearerToken = accessToken,
            body = body
        )
    }

    fun joinShop(accessToken: String, userId: String, shopId: String, displayName: String? = null) {
        val body = buildJsonObject {
            put("shop_id", JsonPrimitive(shopId))
            put("user_id", JsonPrimitive(userId))
            put("role", JsonPrimitive("member"))
            put("membership_status", JsonPrimitive("active"))
            normalizedDisplayName(displayName)?.let { put("display_name", JsonPrimitive(it)) }
        }
        request(
            method = "POST",
            path = "/rest/v1/shop_members",
            bearerToken = accessToken,
            body = body,
            additionalHeaders = mapOf("Prefer" to "return=representation")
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

    fun deleteShop(accessToken: String, shopId: String) {
        // Since the database ON DELETE CASCADE and trigger guard are now in place,
        // we can simply delete the shop. The DB will handle the members and logs.
        request(
            method = "DELETE",
            path = "/rest/v1/shops?id=eq.$shopId",
            bearerToken = accessToken,
            body = null
        )
    }

    private fun upsertShopMember(
        accessToken: String,
        shopId: String,
        userId: String,
        role: String,
        displayName: String?
    ) {
        val name = normalizedDisplayName(displayName)
        Log.d(tag, "Upserting member: shop=$shopId, user=$userId, role=$role, name=$name")
        
        val body = buildJsonObject {
            put("shop_id", JsonPrimitive(shopId))
            put("user_id", JsonPrimitive(userId))
            put("role", JsonPrimitive(role))
            put("membership_status", JsonPrimitive("active"))
            if (name != null) {
                put("display_name", JsonPrimitive(name))
            }
        }

        // Try upserting. If the table doesn't have a unique constraint for on_conflict, 
        // this might fail on some Supabase configs. We'll fall back to simple POST if needed.
        try {
            request(
                method = "POST",
                path = "/rest/v1/shop_members",
                bearerToken = accessToken,
                body = body,
                additionalHeaders = mapOf(
                    "Prefer" to "resolution=merge-duplicates,return=representation"
                )
            )
            Log.i(tag, "Member upsert successful")
        } catch (e: Exception) {
            Log.e(tag, "Upsert failed, trying simple insert: ${e.message}")
            try {
                request(
                    method = "POST",
                    path = "/rest/v1/shop_members",
                    bearerToken = accessToken,
                    body = body
                )
            } catch (e2: Exception) {
                Log.e(tag, "Critical failure adding member: ${e2.message}")
                throw e2
            }
        }
    }

    private fun normalizedDisplayName(displayName: String?): String? {
        val name = displayName?.trim().orEmpty()
        return name.takeIf { it.isNotBlank() }
    }

    // ========== CUSTOMER ENDPOINTS ==========
    fun getCustomers(accessToken: String, shopId: String): List<JsonObject> {
        return try {
            val response = request(
                method = "GET",
                path = "/rest/v1/customers?shop_id=eq.$shopId&select=*",
                bearerToken = accessToken,
                body = null
            )
            (response as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()
        } catch (e: Exception) {
            Log.e(tag, "Failed to fetch customers", e)
            emptyList()
        }
    }

    fun createCustomer(
        accessToken: String,
        shopId: String,
        firstName: String,
        lastName: String,
        reference: String? = null,
        createdBy: String,
        updatedBy: String? = null,
        id: String? = null
    ): String {
        val body = buildJsonObject {
            if (!id.isNullOrBlank()) put("id", JsonPrimitive(id))
            put("shop_id", JsonPrimitive(shopId))
            put("first_name", JsonPrimitive(firstName))
            put("last_name", JsonPrimitive(lastName))
            if (!reference.isNullOrBlank()) put("reference", JsonPrimitive(reference))
            put("created_by", JsonPrimitive(createdBy))
            if (!updatedBy.isNullOrBlank()) put("updated_by", JsonPrimitive(updatedBy))
        }
        val response = request(
            method = "POST",
            path = "/rest/v1/customers",
            bearerToken = accessToken,
            body = body,
            additionalHeaders = mapOf("Prefer" to "return=representation")
        )
        val customerObject = (response as? JsonArray)?.get(0)?.jsonObject
            ?: (response as? JsonObject)
            ?: error("Failed to create customer")
        return customerObject["id"]?.jsonPrimitive?.contentOrNull ?: error("Missing customer id in response")
    }

    fun updateCustomer(
        accessToken: String,
        customer: com.example.ledgerapp.auth.model.Customer
    ) {
        val body = buildJsonObject {
            put("first_name", JsonPrimitive(customer.firstName))
            put("last_name", JsonPrimitive(customer.lastName))
            put("status", JsonPrimitive(customer.status))
            customer.reference?.let { put("reference", JsonPrimitive(it)) }
            customer.updatedBy?.let { put("updated_by", JsonPrimitive(it)) }
            customer.settledAt?.let { put("settled_at", JsonPrimitive(it)) }
            customer.archivedAt?.let { put("archived_at", JsonPrimitive(it)) }
        }
        request(
            method = "PATCH",
            path = "/rest/v1/customers?id=eq.${customer.id}",
            bearerToken = accessToken,
            body = body
        )
    }

    // ========== TRANSACTION ENDPOINTS ==========
    fun getTransactions(accessToken: String, shopId: String): List<JsonObject> {
        return try {
            val response = request(
                method = "GET",
                path = "/rest/v1/transactions?shop_id=eq.$shopId&select=*&order=created_at.desc",
                bearerToken = accessToken,
                body = null
            )
            (response as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()
        } catch (e: Exception) {
            Log.e(tag, "Failed to fetch transactions", e)
            emptyList()
        }
    }

    fun getCustomerTransactions(accessToken: String, customerId: String): List<JsonObject> {
        return try {
            val response = request(
                method = "GET",
                path = "/rest/v1/transactions?customer_id=eq.$customerId&select=*&order=created_at.desc",
                bearerToken = accessToken,
                body = null
            )
            (response as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()
        } catch (e: Exception) {
            Log.e(tag, "Failed to fetch transactions for customer", e)
            emptyList()
        }
    }

    fun createTransaction(
        accessToken: String,
        shopId: String,
        customerId: String,
        type: String,
        amount: String,
        note: String? = null,
        createdBy: String,
        updatedBy: String? = null,
        id: String? = null
    ): String {
        val body = buildJsonObject {
            if (!id.isNullOrBlank()) put("id", JsonPrimitive(id))
            put("shop_id", JsonPrimitive(shopId))
            put("customer_id", JsonPrimitive(customerId))
            put("type", JsonPrimitive(type))
            put("amount", JsonPrimitive(amount))
            if (!note.isNullOrBlank()) put("note", JsonPrimitive(note))
            put("created_by", JsonPrimitive(createdBy))
            if (!updatedBy.isNullOrBlank()) put("updated_by", JsonPrimitive(updatedBy))
        }
        val response = request(
            method = "POST",
            path = "/rest/v1/transactions",
            bearerToken = accessToken,
            body = body,
            additionalHeaders = mapOf("Prefer" to "return=representation")
        )
        val transObject = (response as? JsonArray)?.get(0)?.jsonObject
            ?: (response as? JsonObject)
            ?: error("Failed to create transaction")
        return transObject["id"]?.jsonPrimitive?.contentOrNull ?: error("Missing transaction id in response")
    }

    fun updateTransaction(
        accessToken: String,
        transactionId: String,
        note: String? = null,
        updatedBy: String? = null
    ) {
        val body = buildJsonObject {
            if (!note.isNullOrBlank()) put("note", JsonPrimitive(note))
            if (!updatedBy.isNullOrBlank()) put("updated_by", JsonPrimitive(updatedBy))
        }
        request(
            method = "PATCH",
            path = "/rest/v1/transactions?id=eq.$transactionId",
            bearerToken = accessToken,
            body = body
        )
    }

    fun voidTransaction(
        accessToken: String,
        transactionId: String,
        updatedBy: String
    ) {
        val body = buildJsonObject {
            put("is_voided", JsonPrimitive(true))
            put("updated_by", JsonPrimitive(updatedBy))
        }
        request(
            method = "PATCH",
            path = "/rest/v1/transactions?id=eq.$transactionId",
            bearerToken = accessToken,
            body = body
        )
    }

    // ========== SYNC OPERATION ENDPOINTS ==========
    fun createSyncOperation(
        accessToken: String,
        operation: com.example.ledgerapp.data.local.entity.SyncOperationEntity
    ) {
        val body = buildJsonObject {
            put("id", JsonPrimitive(operation.id))
            put("device_id", JsonPrimitive(operation.deviceId))
            put("shop_id", JsonPrimitive(operation.shopId))
            put("entity_type", JsonPrimitive(operation.entityType))
            put("entity_id", JsonPrimitive(operation.entityId))
            put("operation_type", JsonPrimitive(operation.operationType))
            put("payload", json.parseToJsonElement(operation.payload))
            put("operation_status", JsonPrimitive(operation.operationStatus))
            put("retry_count", JsonPrimitive(operation.retryCount))
            put("version", JsonPrimitive(operation.version))
            put("created_at", JsonPrimitive(operation.createdAt))
            operation.syncedAt?.let { put("synced_at", JsonPrimitive(it)) }
        }
        request(
            method = "POST",
            path = "/rest/v1/sync_operations",
            bearerToken = accessToken,
            body = body
        )
    }

    // ========== DATA CLEARING ENDPOINTS ==========
    fun clearShopData(accessToken: String, shopId: String) {
        Log.w(tag, "Clearing all data for shop: $shopId")
        // Delete transactions first (since they reference customers)
        request(
            method = "DELETE",
            path = "/rest/v1/transactions?shop_id=eq.$shopId",
            bearerToken = accessToken,
            body = null
        )
        Log.i(tag, "Deleted all transactions for shop $shopId")

        // Delete customers
        request(
            method = "DELETE",
            path = "/rest/v1/customers?shop_id=eq.$shopId",
            bearerToken = accessToken,
            body = null
        )
        Log.i(tag, "Deleted all customers for shop $shopId")

        // Delete audit logs
        request(
            method = "DELETE",
            path = "/rest/v1/audit_logs?shop_id=eq.$shopId",
            bearerToken = accessToken,
            body = null
        )
        Log.i(tag, "Deleted all audit logs for shop $shopId")

        // Delete sync operations
        request(
            method = "DELETE",
            path = "/rest/v1/sync_operations?shop_id=eq.$shopId",
            bearerToken = accessToken,
            body = null
        )
        Log.i(tag, "Deleted all sync operations for shop $shopId")

        Log.i(tag, "Data clearing completed for shop $shopId")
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
            if (content.length < 500) Log.d(tag, "Response: $content")

            if (!resp.isSuccessful) {
                throw Exception("HTTP ${resp.code}: $content")
            }

            return if (content.isBlank()) JsonObject(emptyMap()) else json.parseToJsonElement(content)
        } catch (e: Exception) {
            Log.e(tag, "Request failed: $method $path", e)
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
        val displayName = extractDisplayName(userObject, email)
        val expiresAt = (System.currentTimeMillis() / 1000L) + expiresIn

        return AuthSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = userId,
            email = email,
            displayName = displayName,
            expiresAtEpochSeconds = expiresAt
        )
    }

    private fun extractDisplayName(userObject: JsonObject, email: String?): String? {
        val metadata = userObject["user_metadata"]?.jsonObject
        val candidates = listOfNotNull(
            metadata?.get("full_name")?.jsonPrimitive?.contentOrNull,
            metadata?.get("name")?.jsonPrimitive?.contentOrNull,
            metadata?.get("first_name")?.jsonPrimitive?.contentOrNull?.let { first ->
                val last = metadata.get("last_name")?.jsonPrimitive?.contentOrNull.orEmpty()
                listOf(first, last).filter { it.isNotBlank() }.joinToString(" ").trim()
            },
            userObject["full_name"]?.jsonPrimitive?.contentOrNull,
            userObject["name"]?.jsonPrimitive?.contentOrNull,
            metadata?.get("display_name")?.jsonPrimitive?.contentOrNull,
            metadata?.get("username")?.jsonPrimitive?.contentOrNull
        )

        return candidates.firstOrNull { it.isNotBlank() }?.trim()
            ?: email?.let { prettifyIdentifier(it) }
    }

    private fun prettifyIdentifier(value: String): String {
        val localPart = value.substringBefore('@').trim()
        if (localPart.isBlank()) return value.trim()

        val words = localPart
            .replace(Regex("[._-]+"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        if (words.isEmpty()) return value.trim()

        return words.joinToString(" ") { word ->
            word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }
}
