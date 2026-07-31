package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object EncryptionManager {
    private const val KEY_ALIAS = "MXPrivateGalleryMasterKey"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH = 128
    private const val IV_SIZE = 12
    private const val BUFFER_SIZE = 262144 // 256 KB buffer for ultra fast I/O performance

    private fun getSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) {
            val entry = keyStore.getEntry(KEY_ALIAS, null) as KeyStore.SecretKeyEntry
            return entry.secretKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val keyGenSpec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        keyGenerator.init(keyGenSpec)
        return keyGenerator.generateKey()
    }

    /**
     * Encrypts an input stream to a target encrypted file.
     * Writes IV (12 bytes) first, followed by encrypted payload.
     */
    fun encryptStream(inputStream: InputStream, outputFile: File) {
        val secretKey = getSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv

        outputFile.parentFile?.mkdirs()
        java.io.BufferedOutputStream(FileOutputStream(outputFile), BUFFER_SIZE).use { fos ->
            // Write 12-byte IV header
            fos.write(iv)
            val inBuffer = ByteArray(BUFFER_SIZE)
            var bytesRead: Int
            val bufferedIn = if (inputStream is java.io.BufferedInputStream) inputStream else java.io.BufferedInputStream(inputStream, BUFFER_SIZE)
            while (bufferedIn.read(inBuffer).also { bytesRead = it } != -1) {
                val outBuffer = cipher.update(inBuffer, 0, bytesRead)
                if (outBuffer != null && outBuffer.isNotEmpty()) {
                    fos.write(outBuffer)
                }
            }
            val finalBytes = cipher.doFinal()
            if (finalBytes != null && finalBytes.isNotEmpty()) {
                fos.write(finalBytes)
            }
            fos.flush()
        }
    }

    /**
     * Decrypts an encrypted file to an output stream (e.g. temporary file or image/video cache).
     */
    fun decryptStream(inputFile: File, outputStream: OutputStream) {
        if (!inputFile.exists()) return
        val secretKey = getSecretKey()
        val bufferedOut = if (outputStream is java.io.BufferedOutputStream) outputStream else java.io.BufferedOutputStream(outputStream, BUFFER_SIZE)
        FileInputStream(inputFile).use { fis ->
            val bufferedIn = java.io.BufferedInputStream(fis, BUFFER_SIZE)
            val iv = ByteArray(IV_SIZE)
            val readIvBytes = bufferedIn.read(iv)
            if (readIvBytes < IV_SIZE) return@use

            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)

            val inBuffer = ByteArray(BUFFER_SIZE)
            var bytesRead: Int
            while (bufferedIn.read(inBuffer).also { bytesRead = it } != -1) {
                val outBuffer = cipher.update(inBuffer, 0, bytesRead)
                if (outBuffer != null && outBuffer.isNotEmpty()) {
                    bufferedOut.write(outBuffer)
                }
            }
            val finalBytes = cipher.doFinal()
            if (finalBytes != null && finalBytes.isNotEmpty()) {
                bufferedOut.write(finalBytes)
            }
            bufferedOut.flush()
        }
    }

    /**
     * Creates a temporary decrypted file for displaying in media player or sharing.
     * Uses deterministic naming so existing decrypted cache is reused instantly.
     */
    fun getDecryptedTempFile(context: Context, encryptedFilePath: String, mimeType: String): File? {
        val encryptedFile = File(encryptedFilePath)
        if (!encryptedFile.exists()) return null

        val ext = when {
            mimeType.contains("png") -> ".png"
            mimeType.contains("gif") -> ".gif"
            mimeType.contains("webp") -> ".webp"
            mimeType.contains("video") || mimeType.contains("mp4") || mimeType.contains("mkv") -> ".mp4"
            else -> ".jpg"
        }

        val tempDir = File(context.cacheDir, "decrypted_temp").apply { mkdirs() }
        val tempFile = File(tempDir, "cached_${encryptedFile.nameWithoutExtension}$ext")

        if (tempFile.exists() && tempFile.length() > 0 && tempFile.lastModified() >= encryptedFile.lastModified()) {
            return tempFile
        }

        try {
            FileOutputStream(tempFile).use { fos ->
                decryptStream(encryptedFile, fos)
            }
            return tempFile
        } catch (e: Exception) {
            e.printStackTrace()
            tempFile.delete()
            return null
        }
    }

    fun clearTempCache(context: Context) {
        try {
            val tempDir = File(context.cacheDir, "decrypted_temp")
            if (tempDir.exists()) {
                tempDir.deleteRecursively()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
