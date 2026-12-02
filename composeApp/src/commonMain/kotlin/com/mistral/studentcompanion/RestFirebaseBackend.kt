package com.mistral.studentcompanion

import com.mistral.studentcompanion.data.Backend
import com.mistral.studentcompanion.data.Kind
import com.mistral.studentcompanion.data.collectionName
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File
import java.net.HttpURLConnection
import java.net.ProtocolException
import java.net.URI
import java.net.URLEncoder

/**
 * Backend Firebase pour la version PC, via l'API REST (Firestore + Storage).
 * Configuration dans `desktop/firebase.properties` :
 *   projectId=ton-projet
 *   apiKey=TA_CLE_API_WEB
 *   storageBucket=ton-projet.appspot.com
 */
class RestFirebaseBackend(private val projectId: String, private val apiKey: String, bucket: String? = null) : Backend {

    private val bucket: String = bucket ?: "$projectId.appspot.com"

    private fun baseUrl(kind: Kind): String =
        "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents/${collectionName(kind)}"

    private fun valueToFirestore(v: Any?): JsonObject = buildJsonObject {
        when (v) {
            is String -> put("stringValue", v)
            is Long -> put("integerValue", v.toString())
            is Int -> put("integerValue", v.toString())
            is Boolean -> put("booleanValue", v.toString())
            null -> put("nullValue", kotlinx.serialization.json.JsonNull)
            else -> put("stringValue", v.toString())
        }
    }

    private fun firestoreToValue(obj: JsonObject): Any? {
        val entry = obj.entries.firstOrNull() ?: return null
        return when (entry.key) {
            "stringValue" -> (entry.value as JsonPrimitive).content
            "integerValue" -> (entry.value as JsonPrimitive).longOrNull
            "doubleValue" -> (entry.value as JsonPrimitive).longOrNull
            "booleanValue" -> (entry.value as JsonPrimitive).booleanOrNull
            else -> null
        }
    }

    private data class RawResponse(val code: Int, val body: String)

    private fun rawRequest(method: String, url: String, body: ByteArray?, contentType: String): RawResponse {
        val conn = URI(url).toURL().openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.doOutput = body != null
            setHttpMethod(conn, method)
            conn.setRequestProperty("Content-Type", contentType)
            if (body != null) conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.use {
                it.readBytes().decodeToString()
            } ?: ""
            return RawResponse(code, text)
        } finally {
            conn.disconnect()
        }
    }

    private fun setHttpMethod(conn: HttpURLConnection, method: String) {
        try {
            conn.requestMethod = method
        } catch (e: ProtocolException) {
            try {
                val field = HttpURLConnection::class.java.getDeclaredField("method")
                field.isAccessible = true
                field.set(conn, method)
            } catch (e2: Exception) {
                throw e
            }
        }
    }

    private fun request(method: String, url: String, body: String? = null): String? {
        val fullUrl = url + (if (url.contains('?')) "&" else "?") + "key=$apiKey"
        val retryCodes = setOf(429, 500, 502, 503, 504)
        var last: RawResponse? = null
        for (attempt in 0 until 4) {
            last = runCatching { rawRequest(method, fullUrl, body?.toByteArray(), "application/json") }.getOrNull()
            if (last == null || (last.code !in 200..299 && last.code in retryCodes)) {
                Thread.sleep(400L * (attempt + 1))
                continue
            }
            break
        }
        val resp = last ?: return null
        return if (resp.code in 200..299) resp.body else null
    }

    data class ConnectionTest(val ok: Boolean, val statusCode: Int, val message: String?)

    suspend fun testConnection(): ConnectionTest = try {
        val resp = rawRequest(
            "GET",
            baseUrl(Kind.COURSE) + "?pageSize=1&key=$apiKey",
            null,
            "application/json"
        )
        if (resp.code in 200..299) {
            ConnectionTest(true, resp.code, null)
        } else {
            val msg = runCatching {
                val root = Json.parseToJsonElement(resp.body).jsonObject
                root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.content
            }.getOrNull()
            ConnectionTest(false, resp.code, msg)
        }
    } catch (e: Exception) {
        ConnectionTest(false, -1, e.message)
    }

    override suspend fun list(kind: Kind): List<Map<String, Any?>> {
        val result = mutableListOf<Map<String, Any?>>()
        var pageToken: String? = null
        var guard = 0
        do {
            val url = baseUrl(kind) + "?pageSize=300" +
                (if (pageToken != null) "&pageToken=" + URLEncoder.encode(pageToken, Charsets.UTF_8) else "")
            val body = request("GET", url) ?: return result
            val root = Json.parseToJsonElement(body).jsonObject
            val docs = root["documents"]?.jsonArray ?: return result
            docs.forEach { docEl ->
                val doc = docEl.jsonObject
                val fields = doc["fields"]?.jsonObject ?: return@forEach
                result.add(fields.entries.associate { (k, v) -> k to firestoreToValue(v.jsonObject) })
            }
            pageToken = root["nextPageToken"]?.jsonPrimitive?.content
            guard++
        } while (pageToken != null && guard < 100)
        return result
    }

    override suspend fun put(kind: Kind, id: Long, data: Map<String, Any?>) {
        val body = buildJsonObject {
            put("fields", buildJsonObject {
                for ((k, v) in data) put(k, valueToFirestore(v))
            })
        }.toString()
        request("PATCH", "${baseUrl(kind)}/$id", body)
    }

    private fun docPath(kind: Kind, id: Long): String =
        "projects/$projectId/databases/(default)/documents/${collectionName(kind)}/$id"

    private fun batchWrite(writes: List<JsonObject>): Boolean {
        var remaining = writes
        while (remaining.isNotEmpty()) {
            val chunk = remaining.take(400)
            remaining = remaining.drop(400)
            val body = buildJsonObject {
                put("writes", JsonArray(chunk))
            }.toString()
            val resp = request(
                "POST",
                "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents:batchWrite",
                body
            )
            if (resp == null) return false
        }
        return true
    }

    override suspend fun putBatch(kind: Kind, items: List<Map<String, Any?>>): Boolean {
        if (items.isEmpty()) return true
        val writes = items.map { item ->
            buildJsonObject {
                put("update", buildJsonObject {
                    put("name", docPath(kind, item["id"] as Long))
                    put("fields", buildJsonObject {
                        for ((k, v) in item) put(k, valueToFirestore(v))
                    })
                })
            }
        }
        return batchWrite(writes)
    }

    override suspend fun deleteBatch(kind: Kind, ids: List<Long>): Boolean {
        if (ids.isEmpty()) return true
        val writes = ids.map { id ->
            buildJsonObject {
                put("delete", docPath(kind, id))
            }
        }
        return batchWrite(writes)
    }

    override suspend fun delete(kind: Kind, id: Long) {
        request("DELETE", "${baseUrl(kind)}/$id")
    }

    override suspend fun uploadFile(name: String, bytes: ByteArray): String {
        val encoded = URLEncoder.encode(name, Charsets.UTF_8)
        val url = "https://firebasestorage.googleapis.com/v0/b/$bucket/o?uploadType=media&name=$encoded"
        val response = rawRequest("POST", "$url&key=$apiKey", bytes, "application/octet-stream")
        if (response.code !in 200..299) return ""
        val root = Json.parseToJsonElement(response.body).jsonObject
        val token = root["downloadTokens"]?.jsonPrimitive?.content ?: return ""
        return "https://firebasestorage.googleapis.com/v0/b/$bucket/o/$encoded?alt=media&token=$token"
    }

    private val counter = java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis())
    override suspend fun nextId(): Long = counter.incrementAndGet()
}
