package com.dixlen.android

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.json.JSONObject
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import java.security.spec.PKCS8EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Secrets at rest, Telegram-style: a hardware-backed AES-256 key in the
 * Android Keystore wraps every stored secret (session tokens, E2E private
 * key). Nothing sensitive is ever written in plaintext; backups are off.
 */
class SecureStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("dixlen_secure", Context.MODE_PRIVATE)
    private val key: SecretKey by lazy { keystoreKey() }

    private fun keystoreKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry("dixlen_master", null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = javax.crypto.KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder("dixlen_master", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return gen.generateKey()
    }

    fun put(name: String, value: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val ct = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val blob = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(ct, Base64.NO_WRAP)
        prefs.edit().putString(name, blob).apply()
    }

    fun get(name: String): String? = try {
        val blob = prefs.getString(name, null) ?: return null
        val (ivB64, ctB64) = blob.split(":", limit = 2)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, Base64.decode(ivB64, Base64.NO_WRAP)))
        String(cipher.doFinal(Base64.decode(ctB64, Base64.NO_WRAP)), Charsets.UTF_8)
    } catch (e: Exception) { null }

    fun remove(name: String) { prefs.edit().remove(name).apply() }
}

/**
 * DM end-to-end encryption, wire-compatible with the web client
 * (frontend/lib/chat-crypto.ts): ECDH P-256 device keypair, per-DM key =
 * HKDF-SHA256(shared, salt = conversation id, info = "dixlen-dm-v1"),
 * AES-GCM-256 with a fresh 96-bit IV. The private key only ever exists
 * wrapped by the Keystore master key.
 */
object E2E {
    private fun b64url(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    private fun unb64url(s: String): ByteArray {
        var t = s.replace('-', '+').replace('_', '/')
        while (t.length % 4 != 0) t += "="
        return Base64.decode(t, Base64.NO_WRAP)
    }

    private fun fixed32(v: BigInteger): ByteArray {
        val raw = v.toByteArray()
        val out = ByteArray(32)
        val src = if (raw.size > 32) raw.copyOfRange(raw.size - 32, raw.size) else raw
        System.arraycopy(src, 0, out, 32 - src.size, src.size)
        return out
    }

    /** Returns (privateKey, publicJwkJson), creating + persisting on first use. */
    fun deviceKey(store: SecureStore, username: String): Pair<ECPrivateKey, JSONObject> {
        val name = "e2e_key_${username.lowercase()}"
        store.get(name)?.let { saved ->
            val o = JSONObject(saved)
            val priv = KeyFactory.getInstance("EC")
                .generatePrivate(PKCS8EncodedKeySpec(Base64.decode(o.getString("priv"), Base64.NO_WRAP))) as ECPrivateKey
            return priv to o.getJSONObject("pub")
        }
        val gen = KeyPairGenerator.getInstance("EC")
        gen.initialize(ECGenParameterSpec("secp256r1"), SecureRandom())
        val pair = gen.generateKeyPair()
        val pub = pair.public as ECPublicKey
        val jwk = JSONObject()
            .put("kty", "EC").put("crv", "P-256")
            .put("x", b64url(fixed32(pub.w.affineX)))
            .put("y", b64url(fixed32(pub.w.affineY)))
        val saved = JSONObject()
            .put("priv", Base64.encodeToString(pair.private.encoded, Base64.NO_WRAP))
            .put("pub", jwk)
        store.put(name, saved.toString())
        return (pair.private as ECPrivateKey) to jwk
    }

    private fun peerPublic(jwk: JSONObject): ECPublicKey {
        val x = BigInteger(1, unb64url(jwk.getString("x")))
        val y = BigInteger(1, unb64url(jwk.getString("y")))
        val params = java.security.AlgorithmParameters.getInstance("EC")
            .apply { init(ECGenParameterSpec("secp256r1")) }
            .getParameterSpec(java.security.spec.ECParameterSpec::class.java)
        return KeyFactory.getInstance("EC")
            .generatePublic(ECPublicKeySpec(ECPoint(x, y), params)) as ECPublicKey
    }

    private fun hkdf(ikm: ByteArray, salt: ByteArray, info: ByteArray, length: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(salt, "HmacSHA256"))
        val prk = mac.doFinal(ikm)
        val out = ByteArray(length)
        var t = ByteArray(0)
        var pos = 0
        var counter = 1
        while (pos < length) {
            mac.init(SecretKeySpec(prk, "HmacSHA256"))
            mac.update(t); mac.update(info); mac.update(counter.toByte())
            t = mac.doFinal()
            val take = minOf(t.size, length - pos)
            System.arraycopy(t, 0, out, pos, take)
            pos += take; counter++
        }
        return out
    }

    private fun dmKey(priv: ECPrivateKey, peerJwk: JSONObject, conversationId: String): SecretKey {
        val agree = KeyAgreement.getInstance("ECDH")
        agree.init(priv)
        agree.doPhase(peerPublic(peerJwk), true)
        val shared = agree.generateSecret()
        val keyBytes = hkdf(shared, conversationId.toByteArray(Charsets.UTF_8),
            "dixlen-dm-v1".toByteArray(Charsets.UTF_8), 32)
        return SecretKeySpec(keyBytes, "AES")
    }

    /** Returns (ciphertextB64, ivB64) in the web wire format. */
    fun encrypt(priv: ECPrivateKey, peerJwk: JSONObject, conversationId: String, plaintext: String): Pair<String, String> {
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, dmKey(priv, peerJwk, conversationId), GCMParameterSpec(128, iv))
        val ct = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(ct, Base64.NO_WRAP) to Base64.encodeToString(iv, Base64.NO_WRAP)
    }

    fun decrypt(priv: ECPrivateKey, peerJwk: JSONObject, conversationId: String, ctB64: String, ivB64: String): String? = try {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, dmKey(priv, peerJwk, conversationId),
            GCMParameterSpec(128, Base64.decode(ivB64, Base64.NO_WRAP)))
        String(cipher.doFinal(Base64.decode(ctB64, Base64.NO_WRAP)), Charsets.UTF_8)
    } catch (e: Exception) { null }

    /** Safety number over both public keys, for out-of-band verification. */
    fun safetyNumber(a: JSONObject, b: JSONObject): String {
        val parts = listOf(a.optString("x") + a.optString("y"), b.optString("x") + b.optString("y")).sorted()
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(parts.joinToString("|").toByteArray(Charsets.UTF_8))
        return hash.take(15).joinToString(" ") { "%02x".format(it) }
    }
}

object Notifications {
    private const val CHANNEL = "dixlen_messages"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(NotificationManager::class.java)
            if (mgr.getNotificationChannel(CHANNEL) == null) {
                mgr.createNotificationChannel(
                    NotificationChannel(CHANNEL, "Messages", NotificationManager.IMPORTANCE_HIGH).apply {
                        description = "New Dixlen messages and activity"
                    }
                )
            }
        }
    }

    fun show(context: Context, id: Int, title: String, text: String) {
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title).setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true).setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try { NotificationManagerCompat.from(context).notify(id, notification) } catch (e: SecurityException) { }
    }
}
