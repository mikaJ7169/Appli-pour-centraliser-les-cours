package com.mistral.studentcompanion.data

import com.mistral.studentcompanion.AppSettings
import java.net.HttpURLConnection
import java.net.ProtocolException
import java.net.URI
import java.net.URLEncoder
import kotlinx.coroutines.delay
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

object OAuthCodes {
    @Volatile
    var pending: String? = null

    @Volatile
    var lastError: String? = null
}

data class DriveToken(val accessToken: String, val refreshToken: String?, val expiresInSeconds: Long)

object DriveAuth {

    fun authorizeUrl(clientId: String, redirectUri: String): String =
        "https://accounts.google.com/o/oauth2/v2/auth" +
            "?client_id=" + URLEncoder.encode(clientId, Charsets.UTF_8) +
            "&redirect_uri=" + URLEncoder.encode(redirectUri, Charsets.UTF_8) +
            "&response_type=code" +
            "&scope=" + URLEncoder.encode(
            "https://www.googleapis.com/auth/drive.file", Charsets.UTF_8
        ) +
            "&access_type=offline&prompt=consent"

    private fun formPost(url: String, params: Map<String, String>): JsonObject? {
        val body = params.entries.joinToString("&") {
            URLEncoder.encode(it.key, Charsets.UTF_8) + "=" + URLEncoder.encode(it.value, Charsets.UTF_8)
        }
        val conn = try {
            URI(url).toURL().openConnection() as HttpURLConnection
        } catch (e: Exception) {
            OAuthCodes.lastError = "Erreur réseau : " + (e.message ?: e::class.simpleName)
            return null
        }
        return try {
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            conn.outputStream.use { it.write(body.toByteArray()) }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.use { it.readBytes().decodeToString() }
            if (text == null) {
                OAuthCodes.lastError = "Réponse vide de Google (HTTP $code)"
                return null
            }
            if (code !in 200..299) {
                OAuthCodes.lastError = runCatching {
                    val root = Json.parseToJsonElement(text).jsonObject
                    root["error_description"]?.jsonPrimitive?.content
                        ?: root["error"]?.jsonPrimitive?.content
                }.getOrNull() ?: "Erreur HTTP $code"
                return null
            }
            Json.parseToJsonElement(text).jsonObject
        } catch (e: Exception) {
            OAuthCodes.lastError = "Erreur réseau : " + (e.message ?: e::class.simpleName)
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun parseToken(root: JsonObject): DriveToken? {
        val access = root["access_token"]?.jsonPrimitive?.content ?: return null
        val refresh = root["refresh_token"]?.jsonPrimitive?.content
        val expires = root["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600L
        return DriveToken(access, refresh, expires)
    }

    fun exchange(clientId: String, clientSecret: String, code: String, redirectUri: String): DriveToken? {
        val root = formPost(
            "https://oauth2.googleapis.com/token",
            mapOf(
                "code" to code,
                "client_id" to clientId,
                "client_secret" to clientSecret,
                "redirect_uri" to redirectUri,
                "grant_type" to "authorization_code"
            )
        ) ?: return null
        return parseToken(root)
    }

    fun refresh(clientId: String, clientSecret: String, refreshToken: String): DriveToken? {
        val root = formPost(
            "https://oauth2.googleapis.com/token",
            mapOf(
                "client_id" to clientId,
                "client_secret" to clientSecret,
                "refresh_token" to refreshToken,
                "grant_type" to "refresh_token"
            )
        ) ?: return null
        return parseToken(root)
    }
}

/**
 * Backend 100 % Google Drive : les données sont stockées dans des fichiers JSON
 * (dossier ALTEGO/data) et les médias dans ALTEGO/media, dans le Drive de l'utilisateur.
 * Les fichiers créés sont lisibles par lien (lecteur "anyone"), ce qui permet à
 * l'appli d'ouvrir/télécharger les médias sans token.
 */
class DriveBackend(
    private val clientId: String,
    private val clientSecret: String,
    private val settings: AppSettings
) : Backend {

    private var folderId: String? = null
    private var dataFolderId: String? = null
    private var mediaFolderId: String? = null

    private val cache = java.util.concurrent.ConcurrentHashMap<Kind, MutableList<Map<String, Any?>>>()
    private val loaded = java.util.Collections.synchronizedSet(mutableSetOf<Kind>())

    private val counter = java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis())

    private fun accessToken(): String {
        val token = settings.get("drive_accessToken")
        val expiry = settings.get("drive_tokenExpiry")?.toLongOrNull() ?: 0L
        if (token != null && System.currentTimeMillis() < expiry - 60_000) return token
        val refreshToken = settings.get("drive_refreshToken")
            ?: throw IllegalStateException("Non connecté à Google Drive")
        val refreshed = DriveAuth.refresh(clientId, clientSecret, refreshToken)
            ?: throw IllegalStateException("Session Google expirée — reconnecte Google Drive dans Réglages")
        settings.set("drive_accessToken", refreshed.accessToken)
        settings.set("drive_tokenExpiry", (System.currentTimeMillis() + refreshed.expiresInSeconds * 1000).toString())
        return refreshed.accessToken
    }

    private fun request(
        method: String,
        url: String,
        body: ByteArray? = null,
        contentType: String = "application/json",
        retry: Boolean = true
    ): Pair<Int, String> {
        val conn = URI(url).toURL().openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.doOutput = body != null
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
            conn.setRequestProperty("Authorization", "Bearer ${accessToken()}")
            conn.setRequestProperty("Content-Type", contentType)
            if (body != null) conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.use { it.readBytes().decodeToString() } ?: ""
            if (code == 401 && retry) {
                settings.set("drive_accessToken", null)
                return request(method, url, body, contentType, retry = false)
            }
            return code to text
        } finally {
            conn.disconnect()
        }
    }

    private fun findChild(name: String, parent: String?, mimeType: String): String? {
        val q = buildString {
            append("name=").append("'").append(name.replace("'", "\\'")).append("'")
            append(" and mimeType='").append(mimeType).append("'")
            append(" and trashed=false")
            if (parent != null) append(" and '").append(parent).append("' in parents")
        }
        val (code, text) = request(
            "GET",
            "https://www.googleapis.com/drive/v3/files?q=" +
                URLEncoder.encode(q, Charsets.UTF_8) + "&spaces=drive&fields=files(id)"
        )
        if (code !in 200..299) throw IllegalStateException("Drive inaccessible")
        val root = Json.parseToJsonElement(text).jsonObject
        return root["files"]?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("id")?.jsonPrimitive?.content
    }

    private fun createFile(name: String, parent: String?, mimeType: String, bytes: ByteArray? = null): String {
        val meta = buildJsonObject {
            put("name", name)
            put("mimeType", mimeType)
            if (parent != null) {
                put("parents", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive(parent))))
            }
        }.toString()
        val (code, text) = request("POST", "https://www.googleapis.com/drive/v3/files", meta.toByteArray())
        if (code !in 200..299) throw IllegalStateException("Création Drive impossible")
        val id = Json.parseToJsonElement(text).jsonObject["id"]?.jsonPrimitive?.content
            ?: throw IllegalStateException("Création Drive impossible")
        if (bytes != null) {
            val (ucode, _) = request(
                "PATCH",
                "https://www.googleapis.com/upload/drive/v3/files/$id?uploadType=media",
                bytes,
                mimeType
            )
            if (ucode !in 200..299) throw IllegalStateException("Écriture Drive impossible")
        }
        return id
    }

    private fun uploadContent(id: String, mimeType: String, bytes: ByteArray) {
        val (code, _) = request(
            "PATCH",
            "https://www.googleapis.com/upload/drive/v3/files/$id?uploadType=media",
            bytes,
            mimeType
        )
        if (code !in 200..299) throw IllegalStateException("Écriture Drive impossible")
    }

    private fun downloadText(id: String): String? {
        val (code, text) = request("GET", "https://www.googleapis.com/drive/v3/files/$id?alt=media")
        return if (code in 200..299) text else null
    }

    fun test(): Boolean = runCatching {
        ensureFolders()
        true
    }.getOrDefault(false)

    private fun ensureFolders() {
        if (folderId != null) return
        val root = findChild("ALTEGO", null, "application/vnd.google-apps.folder")
            ?: createFile("ALTEGO", null, "application/vnd.google-apps.folder")
        folderId = root
        dataFolderId = findChild("data", root, "application/vnd.google-apps.folder")
            ?: createFile("data", root, "application/vnd.google-apps.folder")
        mediaFolderId = findChild("media", root, "application/vnd.google-apps.folder")
            ?: createFile("media", root, "application/vnd.google-apps.folder")
    }

    private fun mapToJson(item: Map<String, Any?>): JsonObject = buildJsonObject {
        for ((k, v) in item) {
            when (v) {
                null -> {}
                is String -> put(k, v)
                is Long -> put(k, v)
                is Int -> put(k, v.toLong())
                is Boolean -> put(k, v)
                else -> put(k, v.toString())
            }
        }
    }

    private fun jsonToMap(obj: JsonObject): Map<String, Any?> = obj.entries.mapNotNull { (k, v) ->
        val p = v as? JsonPrimitive
        val value: Any? = when {
            p == null -> null
            p.isString -> p.content
            p.longOrNull != null -> p.longOrNull
            p.booleanOrNull != null -> p.booleanOrNull
            else -> p.content
        }
        k to value
    }.toMap()

    private fun dataFileId(kind: Kind): String {
        ensureFolders()
        return findChild(kindFileName(kind), dataFolderId, "application/json")
            ?: createFile(
                kindFileName(kind), dataFolderId, "application/json",
                "[]".toByteArray()
            )
    }

    private fun kindFileName(kind: Kind): String = kind.name.lowercase() + ".json"

    private fun items(kind: Kind): MutableList<Map<String, Any?>> {
        if (kind !in loaded) {
            synchronized(loaded) {
                if (kind !in loaded) {
                    val text = downloadText(dataFileId(kind)) ?: "[]"
                    val list = runCatching {
                        val arr = Json.parseToJsonElement(text).jsonArray
                        arr.map { jsonToMap(it.jsonObject) }.toMutableList()
                    }.getOrDefault(mutableListOf())
                    cache[kind] = java.util.Collections.synchronizedList(list)
                    loaded.add(kind)
                }
            }
        }
        return cache.getValue(kind)
    }

    private fun persist(kind: Kind) {
        val list = items(kind)
        val arr = JsonArray(list.map { mapToJson(it) })
        uploadContent(dataFileId(kind), "application/json", arr.toString().toByteArray())
    }

    override suspend fun list(kind: Kind): List<Map<String, Any?>> = items(kind).toList()

    override suspend fun put(kind: Kind, id: Long, data: Map<String, Any?>) {
        val list = items(kind)
        list.removeAll { it["id"] as? Long == id }
        list.add(data)
        persist(kind)
    }

    override suspend fun delete(kind: Kind, id: Long) {
        items(kind).removeAll { it["id"] as? Long == id }
        persist(kind)
    }

    override suspend fun putBatch(kind: Kind, batch: List<Map<String, Any?>>): Boolean {
        if (batch.isEmpty()) return true
        val list = items(kind)
        val ids = batch.mapNotNull { it["id"] as? Long }.toSet()
        list.removeAll { it["id"] as? Long in ids }
        list.addAll(batch)
        persist(kind)
        return true
    }

    override suspend fun deleteBatch(kind: Kind, ids: List<Long>): Boolean {
        if (ids.isEmpty()) return true
        items(kind).removeAll { it["id"] as? Long in ids }
        persist(kind)
        return true
    }

    override suspend fun uploadFile(name: String, bytes: ByteArray): String {
        ensureFolders()
        val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val id = createFile(safe, mediaFolderId, guessMime(safe), bytes)
        runCatching {
            val perm = """{"role":"reader","type":"anyone"}"""
            request(
                "POST",
                "https://www.googleapis.com/drive/v3/files/$id/permissions",
                perm.toByteArray()
            )
        }
        return "https://drive.google.com/uc?export=download&id=$id"
    }

    private fun guessMime(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "mp4" -> "video/mp4"
            "pdf" -> "application/pdf"
            "txt", "md" -> "text/plain"
            "json" -> "application/json"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            else -> "application/octet-stream"
        }
    }

    override suspend fun nextId(): Long = counter.incrementAndGet()
}
