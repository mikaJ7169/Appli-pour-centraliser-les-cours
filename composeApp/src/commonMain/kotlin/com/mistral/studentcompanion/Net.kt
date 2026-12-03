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

    private fun dohLookup(hostname: String): List<InetAddress> {
        // Client SANS DoHDns pour éviter la récursion ; 1.1.1.1 est une IP littérale,
        // aucune résolution DNS n'est nécessaire pour le joindre.
        return runCatching {
            val plain = OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .build()
            val url = "https://1.1.1.1/dns-query?name=" +
                java.net.URLEncoder.encode(hostname, Charsets.UTF_8) + "&type=A"
            val request = okhttp3.Request.Builder()
                .url(url)
                .header("Accept", "application/dns-json")
                .build()
            plain.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: return emptyList()
                val answers = Json.parseToJsonElement(body).jsonObject["Answer"]?.jsonArray
                    ?: return emptyList()
                answers.mapNotNull { el ->
                    val ip = el.jsonObject["data"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    runCatching { InetAddress.getByName(ip) }.getOrNull()
                }
            }
        }.getOrDefault(emptyList())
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
