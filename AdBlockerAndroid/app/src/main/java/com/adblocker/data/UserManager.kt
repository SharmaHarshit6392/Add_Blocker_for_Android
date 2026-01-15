package com.adblocker.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Manages user authentication with encrypted storage
 */
class UserManager(private val context: Context) {
    
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()
    
    private val encryptedPrefs = EncryptedSharedPreferences.create(
        context,
        "secure_user_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )
    
    companion object {
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD_HASH = "password_hash"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val DEFAULT_USERNAME = "Harshit"
        private const val DEFAULT_PASSWORD = "Harshit@2006"
    }
    
    init {
        // Create default user if none exists
        if (!hasUser()) {
            createUser(DEFAULT_USERNAME, DEFAULT_PASSWORD)
        }
    }
    
    private fun hasUser(): Boolean {
        return encryptedPrefs.contains(KEY_USERNAME)
    }
    
    fun createUser(username: String, password: String) {
        encryptedPrefs.edit()
            .putString(KEY_USERNAME, username)
            .putString(KEY_PASSWORD_HASH, hashPassword(password))
            .apply()
    }
    
    fun authenticate(username: String, password: String): Boolean {
        val storedUsername = encryptedPrefs.getString(KEY_USERNAME, null)
        val storedPasswordHash = encryptedPrefs.getString(KEY_PASSWORD_HASH, null)
        
        val isValid = storedUsername == username && 
                     storedPasswordHash == hashPassword(password)
        
        if (isValid) {
            encryptedPrefs.edit()
                .putBoolean(KEY_IS_LOGGED_IN, true)
                .apply()
        }
        
        return isValid
    }
    
    fun isLoggedIn(): Boolean {
        return encryptedPrefs.getBoolean(KEY_IS_LOGGED_IN, false)
    }
    
    fun logout() {
        encryptedPrefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, false)
            .apply()
    }
    
    fun changePassword(oldPassword: String, newPassword: String): Boolean {
        val username = encryptedPrefs.getString(KEY_USERNAME, null) ?: return false
        
        if (authenticate(username, oldPassword)) {
            encryptedPrefs.edit()
                .putString(KEY_PASSWORD_HASH, hashPassword(newPassword))
                .apply()
            return true
        }
        
        return false
    }
    
    private fun hashPassword(password: String): String {
        return password.hashCode().toString()
    }
}
