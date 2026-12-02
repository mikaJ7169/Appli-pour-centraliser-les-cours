package com.mistral.studentcompanion.data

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
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Sauvegarde et restauration complètes au format zip :
 * data.json (toutes les collections) + media/ (fichiers locaux éventuels).
 */
object BackupCodec {

    private fun mapToJson(item: Map<String, Any?>): JsonObject = buildJsonObject {
        for ((k, v) in item) {
            when (v) {
                null -> put(k, kotlinx.serialization.json.JsonNull)
                is String -> put(k, v)
                is Long -> put(k, v)
                is Int -> put(k, v.toLong())
                is Boolean -> put(k, v)
                else -> put(k, v.toString())
            }
        }
    }

    private fun jsonToMap(obj: JsonObject): Map<String, Any?> = obj.entries.associate { (k, v) ->
        val p = v as? JsonPrimitive
        val value: Any? = when {
            p == null -> null
            p.isString -> p.content
            p.longOrNull != null -> p.longOrNull
            p.booleanOrNull != null -> p.booleanOrNull
            else -> p.content
        }
        k to value
    }

    suspend fun create(backend: Backend, mediaDir: File?): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zip ->
            val data = buildJsonObject {
                for (kind in Kind.values()) {
                    val items = backend.list(kind)
                    put(kind.name.lowercase(), JsonArray(items.map { mapToJson(it) }))
                }
            }
            zip.putNextEntry(ZipEntry("data.json"))
            zip.write(data.toString().toByteArray())
            zip.closeEntry()
            mediaDir?.listFiles()?.forEach { f ->
                if (f.isFile) {
                    zip.putNextEntry(ZipEntry("media/${f.name}"))
                    zip.write(f.readBytes())
                    zip.closeEntry()
                }
            }
        }
        return bos.toByteArray()
    }

    suspend fun restore(backend: Backend, bytes: ByteArray, mediaDir: File?): Int {
        for (kind in Kind.values()) {
            val ids = runCatching { backend.list(kind) }.getOrDefault(emptyList())
                .mapNotNull { it["id"] as? Long }
            if (ids.isNotEmpty()) {
                runCatching { backend.deleteBatch(kind, ids) }
            }
        }
        var restored = 0
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == "data.json") {
                    val text = zip.readBytes().decodeToString()
                    val root = Json.parseToJsonElement(text).jsonObject
                    for (kind in Kind.values()) {
                        val arr = root[kind.name.lowercase()]?.jsonArray ?: continue
                        val items = arr.mapNotNull { el -> jsonToMap(el.jsonObject) }
                        if (items.isNotEmpty()) {
                            runCatching { backend.putBatch(kind, items) }
                            restored += items.size
                        }
                    }
                } else if (entry.name.startsWith("media/")) {
                    val name = entry.name.removePrefix("media/").substringAfterLast('/')
                    if (name.isNotBlank()) {
                        runCatching {
                            mediaDir?.mkdirs()
                            File(mediaDir, name).writeBytes(zip.readBytes())
                        }
                    }
                }
                zip.closeEntry()
            }
        }
        return restored
    }
}
