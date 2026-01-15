package com.adblocker.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileWriter
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Manages the blocklist of ad domains
 */
class BlocklistManager(private val context: Context) {
    
    private val blockedDomains = mutableSetOf<String>()
    private val blocklistFile = File(context.filesDir, "blocklist.txt")
    
    companion object {
        private const val TAG = "BlocklistManager"
        private val DEFAULT_BLOCKLIST_SOURCES = listOf(
            "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",
            "https://raw.githubusercontent.com/anudeepND/blacklist/master/adservers.txt",
            "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=hosts&showintro=0&mimetype=plaintext",
            "https://adaway.org/hosts.txt"
        )
        
        private val PRELOADED_DOMAINS = listOf(
            // Google/YouTube Ads
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "adservice.google.com", "pagead2.googlesyndication.com",
            "afs.googlesyndication.com", "www.googletagservices.com",
            "video-stats.l.google.com", "ad.youtube.com", "s.youtube.com",
            "youtube-ui.l.google.com", "ytimg.l.google.com",
            
            // Facebook/Instagram Ads
            "facebook.com/tr", "connect.facebook.net", "an.facebook.com",
            "graph.facebook.com", "edge-mqtt.facebook.com",
            
            // Chrome/Generic DoH (to force fallback to system DNS)
            "dns.google", "dns.cloudflare.com", "chrome.cloudflare-dns.com",
            
            // Common ad networks & Pop-up sources
            "adnxs.com", "advertising.com", "rubiconproject.com",
            "criteo.com", "outbrain.com", "taboola.com",
            "scorecardresearch.com", "quantserve.com", "popads.net",
            "popcash.net", "ad-delivery.net", "proads.com"
        )
    }
    
    init {
        loadBlocklist()
    }
    
    private fun loadBlocklist() {
        try {
            blockedDomains.addAll(PRELOADED_DOMAINS)
            
            if (blocklistFile.exists()) {
                blocklistFile.bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        val domain = line.trim()
                        if (domain.isNotEmpty() && !domain.startsWith("#")) {
                            blockedDomains.add(domain.lowercase())
                        }
                    }
                }
            } else {
                saveBlocklist()
            }
            Log.d(TAG, "Loaded ${blockedDomains.size} blocked domains")
        } catch (e: Exception) {
            Log.e(TAG, "Error loading blocklist", e)
        }
    }
    
    private fun saveBlocklist() {
        try {
            BufferedWriter(FileWriter(blocklistFile)).use { writer ->
                blockedDomains.sorted().forEach { domain ->
                    writer.write(domain)
                    writer.newLine()
                }
            }
            Log.d(TAG, "Saved blocklist with ${blockedDomains.size} domains")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving blocklist", e)
        }
    }
    
    fun isBlocked(domain: String): Boolean {
        val normalizedDomain = domain.lowercase()
        if (blockedDomains.contains(normalizedDomain)) return true
        
        var currentDomain = normalizedDomain
        while (currentDomain.contains('.')) {
            val dotIndex = currentDomain.indexOf('.')
            if (dotIndex == -1) break
            currentDomain = currentDomain.substring(dotIndex + 1)
            if (blockedDomains.contains(currentDomain)) return true
        }
        return false
    }
    
    fun getBlockedDomainsCount(): Int = blockedDomains.size
    
    suspend fun updateFromOnline(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val totalBefore = blockedDomains.size
            for (sourceUrl in DEFAULT_BLOCKLIST_SOURCES) {
                downloadAndMerge(sourceUrl)
            }
            
            if (blockedDomains.size > totalBefore) {
                saveBlocklist()
                Result.success(blockedDomains.size)
            } else {
                Result.failure(Exception("No new domains added"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating blocklist", e)
            Result.failure(e)
        }
    }
    
    private fun downloadAndMerge(urlString: String) {
        try {
            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        line?.let { 
                            parseDomainFromHostsLine(it)?.let { domain ->
                                blockedDomains.add(domain)
                            }
                        }
                    }
                }
            }
            connection.disconnect()
        } catch (e: Exception) {
            Log.e(TAG, "Error downloading from $urlString", e)
        }
    }
    
    private fun parseDomainFromHostsLine(line: String): String? {
        val trimmed = line.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("#")) return null
        
        val parts = trimmed.split("\\s+".toRegex())
        if (parts.size >= 2 && (parts[0] == "0.0.0.0" || parts[0] == "127.0.0.1")) {
            val domain = parts[1].lowercase()
            if (domain != "localhost" && domain.contains('.')) return domain
        } else if (trimmed.contains('.') && !trimmed.contains(' ')) {
            return trimmed.lowercase()
        }
        return null
    }
}
