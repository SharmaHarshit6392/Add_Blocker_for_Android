package com.adblocker.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import com.adblocker.MainActivity
import com.adblocker.R
import com.adblocker.data.BlocklistManager
import com.adblocker.data.DNSPacket
import kotlinx.coroutines.*
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer

class AdBlockVpnService : VpnService() {
    
    private var vpnInterface: ParcelFileDescriptor? = null
    private var serviceJob: Job? = null
    private lateinit var blocklistManager: BlocklistManager
    private val upstreamDns = "1.1.1.1" // Cloudflare DNS
    private val upstreamDnsPort = 53
    
    companion object {
        private const val TAG = "AdBlockVpnService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "adblock_vpn_channel"
        @Volatile var isRunning = false
            private set
        @Volatile var blockedCount = 0
            private set
        @Volatile var allowedCount = 0
            private set
    }
    
    override fun onCreate() {
        super.onCreate()
        blocklistManager = BlocklistManager(this)
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "START" -> startVpn()
            "STOP" -> stopVpn()
        }
        return START_STICKY
    }
    
    private fun startVpn() {
        if (isRunning) return
        
        try {
            val builder = Builder()
                .setSession("AdBlocker")
                .addAddress("10.0.0.2", 32)
                // Use a non-existent internal IP for DNS to force capture
                .addDnsServer("10.0.0.53")
                .addRoute("10.0.0.53", 32)
                .setMtu(1500)
                .setBlocking(true)
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                builder.setMetered(false)
            }
            
            vpnInterface = builder.establish()
            
            if (vpnInterface == null) {
                Log.e(TAG, "Failed to establish VPN interface")
                return
            }
            
            isRunning = true
            blockedCount = 0
            allowedCount = 0
            
            startForeground(NOTIFICATION_ID, createNotification())
            
            serviceJob = CoroutineScope(Dispatchers.IO).launch {
                try {
                    processPackets()
                } catch (e: Exception) {
                    Log.e(TAG, "Process packets failed", e)
                } finally {
                    withContext(Dispatchers.Main) {
                        stopVpn()
                    }
                }
            }
            
            Log.d(TAG, "VPN Started")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting VPN", e)
            stopVpn()
        }
    }
    
    private fun stopVpn() {
        isRunning = false
        serviceJob?.cancel()
        serviceJob = null
        
        try {
            vpnInterface?.close()
        } catch (e: IOException) {
            Log.e(TAG, "Error closing VPN interface", e)
        }
        vpnInterface = null
        
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        Log.d(TAG, "VPN Stopped")
    }
    
    private suspend fun processPackets() {
        val fileDescriptor = vpnInterface?.fileDescriptor ?: return
        val inputStream = FileInputStream(fileDescriptor)
        val outputStream = FileOutputStream(fileDescriptor)
        val packet = ByteBuffer.allocate(Short.MAX_VALUE.toInt())
        
        while (isRunning) {
            try {
                packet.clear()
                val readLength = inputStream.read(packet.array())
                if (readLength > 0) {
                    packet.limit(readLength)
                    val response = handlePacket(packet)
                    if (response != null) {
                        outputStream.write(response)
                    }
                }
            } catch (e: Exception) {
                if (isRunning) Log.e(TAG, "Error in loop", e)
                else break
            }
            yield() // Prevent blocking the thread entirely
        }
    }
    
    private suspend fun handlePacket(packet: ByteBuffer): ByteArray? {
        val data = packet.array()
        val length = packet.limit()
        
        // IP Header
        if (length < 20) return null
        val versionIhl = data[0].toInt() and 0xFF
        val ihl = (versionIhl and 0x0F) * 4
        val protocol = data[9].toInt() and 0xFF
        
        if (protocol != 17) return null // Only UDP
        
        // UDP Header
        if (length < ihl + 8) return null
        val srcPort = ((data[ihl].toInt() and 0xFF) shl 8) or (data[ihl + 1].toInt() and 0xFF)
        val dstPort = ((data[ihl + 2].toInt() and 0xFF) shl 8) or (data[ihl + 3].toInt() and 0xFF)
        
        if (dstPort != 53) return null // Only DNS
        
        val dnsDataOffset = ihl + 8
        val dnsDataSize = length - dnsDataOffset
        if (dnsDataSize <= 0) return null
        
        val dnsData = data.copyOfRange(dnsDataOffset, length)
        val dnsPacket = DNSPacket.parse(dnsData)
        val domain = dnsPacket?.queryName ?: return null
        
        Log.d(TAG, "DNS Query: $domain")
        
        val responseDnsData = if (blocklistManager.isBlocked(domain)) {
            blockedCount++
            Log.d(TAG, "Blocked: $domain")
            createBlockedResponse(dnsData)
        } else {
            allowedCount++
            forwardDnsQuery(dnsData)
        } ?: return null
        
        // Build IP+UDP packet back
        val responseBuffer = ByteBuffer.allocate(ihl + 8 + responseDnsData.size)
        
        // Copy IP Header and swap IPs
        responseBuffer.put(data, 0, ihl)
        responseBuffer.put(12, data[16])
        responseBuffer.put(13, data[17])
        responseBuffer.put(14, data[18])
        responseBuffer.put(15, data[19])
        responseBuffer.put(16, data[12])
        responseBuffer.put(17, data[13])
        responseBuffer.put(18, data[14])
        responseBuffer.put(19, data[15])
        
        // Total Length
        responseBuffer.putShort(2, (ihl + 8 + responseDnsData.size).toShort())
        // Recalculate IP Checksum
        responseBuffer.putShort(10, 0)
        val ipChecksum = calculateChecksum(responseBuffer.array(), 0, ihl)
        responseBuffer.putShort(10, ipChecksum.toShort())
        
        // UDP Header
        responseBuffer.position(ihl)
        responseBuffer.putShort(dstPort.toShort()) // Src Port
        responseBuffer.putShort(srcPort.toShort()) // Dst Port
        responseBuffer.putShort((8 + responseDnsData.size).toShort()) // UDP Length
        responseBuffer.putShort(0) // UDP Checksum (0 is valid for IPv4)
        
        // DNS Data
        responseBuffer.put(responseDnsData)
        
        return responseBuffer.array().copyOf(responseBuffer.position())
    }
    
    private fun createBlockedResponse(queryData: ByteArray): ByteArray {
        val response = queryData.copyOf()
        if (response.size >= 4) {
            response[2] = (response[2].toInt() or 0x81).toByte() // QR=1, RA=1
            response[3] = (response[3].toInt() or 0x03).toByte() // RCODE=3 (NXDOMAIN)
        }
        return response
    }
    
    private suspend fun forwardDnsQuery(queryData: ByteArray): ByteArray? = withContext(Dispatchers.IO) {
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket()
            protect(socket)
            socket.soTimeout = 3000
            
            val packet = DatagramPacket(queryData, queryData.size, InetAddress.getByName(upstreamDns), upstreamDnsPort)
            socket.send(packet)
            
            val receiveBuffer = ByteArray(1024)
            val receivePacket = DatagramPacket(receiveBuffer, receiveBuffer.size)
            socket.receive(receivePacket)
            
            receiveBuffer.copyOf(receivePacket.length)
        } catch (e: Exception) {
            null
        } finally {
            socket?.close()
        }
    }
    
    private fun calculateChecksum(data: ByteArray, offset: Int, length: Int): Int {
        var sum = 0
        var i = offset
        while (i < offset + length) {
            val word = ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        while (sum shr 16 != 0) {
            sum = (sum and 0xFFFF) + (sum shr 16)
        }
        return (sum.inv() and 0xFFFF)
    }
    
    private fun createNotification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "AdBlock VPN", NotificationManager.IMPORTANCE_LOW))
        }
        
        val intent = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("AdBlocker is Active")
            .setContentText("Protecting your device from ads")
            .setSmallIcon(android.R.drawable.ic_secure)
            .setContentIntent(intent)
            .setOngoing(true)
            .build()
    }
}
