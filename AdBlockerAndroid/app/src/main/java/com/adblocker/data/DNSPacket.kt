package com.adblocker.data

import java.nio.ByteBuffer

/**
 * DNS packet parser for extracting domain names from DNS queries
 */
data class DNSPacket(
    val transactionId: Int,
    val flags: Int,
    val questions: Int,
    val answers: Int,
    val authority: Int,
    val additional: Int,
    val queryName: String?,
    val queryType: Int,
    val queryClass: Int
) {
    companion object {
        fun parse(data: ByteArray): DNSPacket? {
            try {
                val buffer = ByteBuffer.wrap(data)
                
                if (buffer.remaining() < 12) return null
                
                val transactionId = buffer.short.toInt() and 0xFFFF
                val flags = buffer.short.toInt() and 0xFFFF
                val questions = buffer.short.toInt() and 0xFFFF
                val answers = buffer.short.toInt() and 0xFFFF
                val authority = buffer.short.toInt() and 0xFFFF
                val additional = buffer.short.toInt() and 0xFFFF
                
                if (questions == 0) return null
                
                // Parse domain name
                val domainName = parseDomainName(buffer, data)
                
                if (buffer.remaining() < 4) return null
                
                val queryType = buffer.short.toInt() and 0xFFFF
                val queryClass = buffer.short.toInt() and 0xFFFF
                
                return DNSPacket(
                    transactionId, flags, questions, answers,
                    authority, additional, domainName, queryType, queryClass
                )
                
            } catch (e: Exception) {
                return null
            }
        }
        
        private fun parseDomainName(buffer: ByteBuffer, fullData: ByteArray): String {
            val domain = StringBuilder()
            var position = buffer.position()
            var jumped = false
            var maxJumps = 5
            
            while (true) {
                if (maxJumps-- == 0) break
                
                val length = buffer.get(position).toInt() and 0xFF
                
                if (length == 0) {
                    if (!jumped) buffer.position(position + 1)
                    break
                }
                
                // Check for compression pointer
                if ((length and 0xC0) == 0xC0) {
                    if (!jumped) {
                        buffer.position(position + 2)
                    }
                    
                    val pointer = ((length and 0x3F) shl 8) or (buffer.get(position + 1).toInt() and 0xFF)
                    position = pointer
                    jumped = true
                    continue
                }
                
                if (domain.isNotEmpty()) domain.append('.')
                
                position++
                for (i in 0 until length) {
                    val char = (buffer.get(position + i).toInt() and 0xFF).toChar()
                    domain.append(char)
                }
                position += length
            }
            
            return domain.toString().lowercase()
        }
    }
}
