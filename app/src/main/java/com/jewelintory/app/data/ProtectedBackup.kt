package com.jewelintory.app.data

import com.google.crypto.tink.subtle.AesGcmHkdfStreaming
import java.io.DataInputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal object ProtectedBackup {
    private val header = "JEWEL1".toByteArray()

    private fun cipher(password: String, salt: ByteArray): AesGcmHkdfStreaming {
        val spec = PBEKeySpec(password.toCharArray(), salt, 600_000, 256)
        try {
            val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            return AesGcmHkdfStreaming(key, "HmacSha256", 32, 65536, 0)
        } finally {
            spec.clearPassword()
        }
    }

    fun encrypt(out: OutputStream, password: String): OutputStream {
        require(password.length >= 12)
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        out.write(header)
        out.write(salt)
        return cipher(password, salt).newEncryptingStream(out, header)
    }

    fun decrypt(input: InputStream, password: String): InputStream {
        val source = DataInputStream(input)
        val prefix = ByteArray(header.size)
        source.readFully(prefix)
        require(prefix.contentEquals(header))
        val salt = ByteArray(16)
        source.readFully(salt)
        return cipher(password, salt).newDecryptingStream(source, header)
    }
}
