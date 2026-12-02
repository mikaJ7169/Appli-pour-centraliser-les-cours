package com.mistral.studentcompanion.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/**
 * Backend de repli 100 % local (fichier JSON), utilisé tant que Firebase n'est pas configuré.
 * Permet d'utiliser l'application immédiatement, sur Android comme sur PC.
 */
class LocalFileBackend(private val dataFile: File) : Backend {

    val mediaDir: File get() = File(dataFile.parentFile, "media")


    private val store = java.util.concurrent.ConcurrentHashMap<Kind, MutableList<Map<String, Any?>>>()
    private val counter = AtomicLong(System.currentTimeMillis())

    init {
        if (dataFile.exists()) {
            runCatching {
                val root = Json.parseToJsonElement(dataFile.readText()).jsonObject
                for (kind in Kind.values()) {
                    val arr = root[kind.name.lowercase()] as? kotlinx.serialization.json.JsonArray ?: continue
                    val list = arr.mapNotNull { el ->
                        val obj = el as? JsonObject ?: return@mapNotNull null
                        val map = mutableMapOf<String, Any?>()
                        for ((k, v) in obj) {
                            val p = v as? JsonPrimitive ?: continue
                            when {
                                p.isString -> map[k] = p.content
                                p.longOrNull != null -> map[k] = p.longOrNull
                                p.booleanOrNull != null -> map[k] = p.booleanOrNull
                            }
                        }
                        map
                    }
                    store[kind] = list.toMutableList()
                }
            }
        }
    }

    private fun save() {
        val root = buildJsonObject {
            for (kind in Kind.values()) {
                val list = store[kind] ?: emptyList()
                put(kind.name.lowercase(), kotlinx.serialization.json.JsonArray(list.map { doc ->
                    JsonObject(doc.mapValues { (_, v) ->
                        when (v) {
                            is Long -> JsonPrimitive(v)
                            is Boolean -> JsonPrimitive(v)
                            is Int -> JsonPrimitive(v.toLong())
                            else -> JsonPrimitive(v?.toString() ?: "")
                        }
                    })
                }))
            }
        }
        dataFile.parentFile?.mkdirs()
        dataFile.writeText(root.toString())
    }

    private fun docs(kind: Kind): MutableList<Map<String, Any?>> =
        store.getOrPut(kind) { mutableListOf() }

    override suspend fun list(kind: Kind): List<Map<String, Any?>> = docs(kind).toList()

    override suspend fun put(kind: Kind, id: Long, data: Map<String, Any?>) {
        val list = docs(kind)
        list.removeAll { it["id"] as? Long == id }
        list.add(0, data + ("id" to id))
        save()
    }

    override suspend fun delete(kind: Kind, id: Long) {
        docs(kind).removeAll { it["id"] as? Long == id }
        save()
    }

    override suspend fun uploadFile(name: String, bytes: ByteArray): String {
        val mediaDir = File(dataFile.parentFile, "media").apply { mkdirs() }
        val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(mediaDir, "${counter.get()}_$safe")
        file.writeBytes(bytes)
        counter.incrementAndGet()
        return file.toURI().toString()
    }

    override suspend fun nextId(): Long = counter.incrementAndGet()
}
