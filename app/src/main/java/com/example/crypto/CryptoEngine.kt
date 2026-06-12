package com.example.crypto

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Handles AES symmetric encryption/decryption of direct messages.
 */
object CryptoEngine {
    private const val ALGORITHM = "AES"
    private const val TRANSFORMATION = "AES/CBC/PKCS5Padding"
    private val secureRandom = SecureRandom()

    /**
     * Derives a 256-bit SecretKeySpec from a string password using SHA-256
     */
    private fun deriveKey(password: String): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = password.toByteArray(Charsets.UTF_8)
        val hash = digest.digest(bytes)
        return SecretKeySpec(hash, ALGORITHM)
    }

    /**
     * Encrypts the plain text using AES/CBC with the given secret key.
     * Returns a Pair of: (Base64 Ciphertext, Base64 Initialization Vector)
     */
    fun encrypt(plainText: String, secretKey: String): Pair<String, String> {
        return try {
            val keySpec = deriveKey(secretKey)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            
            // Create a random 16-byte initialization vector (IV) for CBC
            val iv = ByteArray(16)
            secureRandom.nextBytes(iv)
            val ivSpec = IvParameterSpec(iv)

            cipher.init(Cipher.ENCRYPT_MODE, keySpec, ivSpec)
            val encryptedBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

            val encryptedBase64 = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
            val ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP)

            Pair(encryptedBase64, ivBase64)
        } catch (e: Exception) {
            e.printStackTrace()
            Pair("", "")
        }
    }

    /**
     * Decrypts the Base64 ciphertext using the secret key and Base64 IV.
     * Gracefully returns an error message if the key/IV is invalid.
     */
    fun decrypt(cipherText: String, secretKey: String, ivBase64: String): String {
        if (cipherText.isEmpty() || ivBase64.isEmpty()) return ""
        return try {
            val keySpec = deriveKey(secretKey)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            
            val ivBytes = Base64.decode(ivBase64, Base64.NO_WRAP)
            val ivSpec = IvParameterSpec(ivBytes)

            cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec)
            val encryptedBytes = Base64.decode(cipherText, Base64.NO_WRAP)
            val decryptedBytes = cipher.doFinal(encryptedBytes)

            String(decryptedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            // Decryption failures happen when keys are changed or manipulated, which is helpful to demonstrate
            "⚠️ [Decryption Failed: Verification key mismatch]"
        }
    }
}
