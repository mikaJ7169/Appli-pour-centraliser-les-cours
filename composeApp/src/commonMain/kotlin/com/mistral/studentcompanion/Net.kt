package com.mistral.studentcompanion

import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Dns
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Client HTTP partagé avec repli DNS-over-HTTPS : si le DNS du réseau refuse de
 * résoudre un domaine (ex. googleapis.com filtré), on interroge Cloudflare
 * directement par adresse IP (1.1.1.1), sans passer par le DNS du réseau.
 */
object DoHDns : Dns {

    private val cache = ConcurrentHashMap<String, List<InetAddress>>()

    override fun lookup(hostname: String): List<InetAddress> {
        cache[hostname]?.let { return it }
        return try {
            Dns.SYSTEM.lookup(hostname)
        } catch (e: UnknownHostException) {
            val ips = dohLookup(hostname)
            if (ips.isNotEmpty()) {
                cache[hostname] = ips
                ips
            } else {
                throw e
            }
        }
    }

    // Résolveurs DoH joignables directement par IP littérale : aucune résolution
    // DNS n'est nécessaire pour les contacter, ce qui contourne un DNS filtré.
    private val dohResolvers = listOf(
        "https://1.1.1.1/dns-query",
        "https://1.0.0.1/dns-query",
        "https://8.8.8.8/resolve",
        "https://9.9.9.9:5053/dns-query"
    )

    private fun dohLookup(hostname: String): List<InetAddress> {
        for (resolver in dohResolvers) {
            val ips = runCatching {
                val plain = OkHttpClient.Builder()
                    .connectTimeout(5, TimeUnit.SECONDS)
                    .readTimeout(5, TimeUnit.SECONDS)
                    .build()
                val url = resolver + "?name=" +
                    java.net.URLEncoder.encode(hostname, Charsets.UTF_8) + "&type=A"
                val request = okhttp3.Request.Builder()
                    .url(url)
                    .header("Accept", "application/dns-json")
                    .build()
                plain.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@runCatching emptyList()
                    val body = response.body?.string() ?: return@runCatching emptyList()
                    val answers = Json.parseToJsonElement(body).jsonObject["Answer"]?.jsonArray
                        ?: return@runCatching emptyList()
                    answers.mapNotNull { el ->
                        val ip = el.jsonObject["data"]?.jsonPrimitive?.content ?: return@mapNotNull null
                        runCatching { InetAddress.getByName(ip) }.getOrNull()
                    }
                }
            }.getOrDefault(emptyList())
            if (ips.isNotEmpty()) return ips
        }
        return emptyList()
    }
}

object Net {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(DoHDns)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
