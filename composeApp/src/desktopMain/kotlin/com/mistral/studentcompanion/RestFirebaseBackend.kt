package com.mistral.studentcompanion

import com.mistral.studentcompanion.data.Backend
import com.mistral.studentcompanion.data.Kind
import com.mistral.studentcompanion.data.collectionName
import kotlinx.serialization.json.Json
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
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

/**
 * Backend Firebase pour la version PC, via l'API REST (Firestore + Storage).
 * Configuration dans `desktop/firebase.properties` :
 *   projectId=ton-projet
 *   apiKey=TA_CLE_API_WEB
 *   storageBucket=ton-projet.appspot.com
 */
class RestFirebaseBackend(configFile: File) : Backend {

    private val http: HttpClient = HttpClient.newHttpClient()
    private val projectId: String
    private val apiKey: String
    private val bucket: String

    init {
        val props = java.util.Properties()
        configFile.inputStream().use { props.load(it) }
        projectId = props.getProperty("projectId") ?: error("projectId manquant")
        apiKey = props.getProperty("apiKey") ?: error("apiKey manquante")
        bucket = props.getProperty("storageBucket") ?: "$projectId.appspot.com"
    }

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

    private fun request(method: String, url: String, body: String? = null): String? {
        val fullUrl = url + (if (url.contains('?')) "&" else "?") + "key=$apiKey"
        val builder = HttpRequest.newBuilder()
            .uri(URI.create(fullUrl))
            .header("Content-Type", "application/json")
        when (method) {
            "DELETE" -> builder.DELETE()
            "GET" -> builder.GET()
            else -> builder.method(method, HttpRequest.BodyPublishers.ofString(body ?: "{}"))
        }
        val response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString())
        return if (response.statusCode() in 200..299) response.body() else null
    }

    override suspend fun list(kind: Kind): List<Map<String, Any?>> {
        val body = request("GET", baseUrl(kind)) ?: return emptyList()
        val root = Json.parseToJsonElement(body).jsonObject
        val docs = root["documents"]?.jsonArray ?: return emptyList()
        return docs.mapNotNull { docEl ->
            val doc = docEl.jsonObject
            val fields = doc["fields"]?.jsonObject ?: return@mapNotNull null
            fields.entries.associate { (k, v) -> k to firestoreToValue(v.jsonObject) }
        }
    }

    override suspend fun put(kind: Kind, id: Long, data: Map<String, Any?>) {
        val body = buildJsonObject {
            put("fields", buildJsonObject {
                for ((k, v) in data) put(k, valueToFirestore(v))
            })
        }.toString()
        request("PATCH", "${baseUrl(kind)}/$id", body)
    }

    override suspend fun delete(kind: Kind, id: Long) {
        request("DELETE", "${baseUrl(kind)}/$id")
    }

    override suspend fun uploadFile(name: String, bytes: ByteArray): String {
        val encoded = URLEncoder.encode(name, Charsets.UTF_8)
        val url = "https://firebasestorage.googleapis.com/v0/b/$bucket/o?uploadType=media&name=$encoded"
        val request = HttpRequest.newBuilder()
            .uri(URI.create("$url&key=$apiKey"))
            .header("Content-Type", "application/octet-stream")
            .POST(HttpRequest.BodyPublishers.ofByteArray(bytes))
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) return ""
        val root = Json.parseToJsonElement(response.body()).jsonObject
        val token = root["downloadTokens"]?.jsonPrimitive?.content ?: return ""
        return "https://firebasestorage.googleapis.com/v0/b/$bucket/o/$encoded?alt=media&token=$token"
    }

    private val counter = java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis())
    override suspend fun nextId(): Long = counter.incrementAndGet()

    companion object {
        fun createOrNull(): RestFirebaseBackend? {
            val config = File(System.getProperty("user.home"), ".student-companion/firebase.properties")
            val localConfig = File("desktop/firebase.properties")
            val file = when {
                config.exists() -> config
                localConfig.exists() -> localConfig
                else -> return null
            }
            return runCatching { RestFirebaseBackend(file) }.getOrNull()
        }
    }
}
