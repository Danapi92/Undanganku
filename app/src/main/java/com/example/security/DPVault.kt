package com.example.security

import android.app.AlertDialog
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class TamperDetectedException(message: String) : SecurityException(message)

data class DeveloperProfileConfig(
    val handle: String,
    val subtitle: String,
    val projects: String,
    val likes: String,
    val comments: String,
    val instagramUrl: String,
    val waChannelUrl: String,
    val contactUrl: String,
    val qrisMerchant: String,
    val qrisNmid: String,
    val donationTitle: String,
    val donationSubtitle: String,
    val avatarBytes: ByteArray,
    val qrisBytes: ByteArray
)

object DPVault {

    private val SHARD_A = intArrayOf(
        0x94, 0x2F, 0xD1, 0x67, 0xB8, 0x43, 0x0E, 0xA9,
        0x5C, 0xE2, 0x71, 0x3B, 0x8F, 0x16, 0xC4, 0x4D
    )
    private val SHARD_B = intArrayOf(
        0x3A, 0x78, 0x19, 0xE5, 0x42, 0x9C, 0xF0, 0x63,
        0xD7, 0x28, 0x8B, 0x51, 0x04, 0xB6, 0xAF, 0x1D
    )
    private val SHIELD_ENC_SHA_MASKED = intArrayOf(
        0xE6, 0xE0, 0x7C, 0x9E, 0xAE, 0xB6, 0x92, 0x27,
        0xF4, 0xB9, 0xCE, 0x52, 0xA6, 0x6F, 0x7D, 0x55,
        0x82, 0xA1, 0x00, 0x55, 0xBE, 0xE9, 0xBF, 0xB0,
        0x58, 0x95, 0xCF, 0xB3, 0x23, 0x92, 0x54, 0xF3
    )
    private val CRITICAL_DIGEST_MASKED = intArrayOf(
        0x67, 0x9B, 0x1E, 0x90, 0x9C, 0x9B, 0x07, 0x96,
        0x0A, 0xE3, 0x1A, 0xC1, 0xA3, 0xB7, 0xE5, 0x18,
        0x37, 0x03, 0x8B, 0x79, 0x68, 0xA5, 0xBF, 0xCB,
        0xCF, 0x11, 0x35, 0x3C, 0xF0, 0x5B, 0x04, 0xCA
    )
    private val PKG_BYTES_MASKED = intArrayOf(
        0x28, 0x24, 0x26, 0x65, 0x2F, 0x2A, 0x25, 0x2A,
        0x3B, 0x22, 0x65, 0x3E, 0x25, 0x2F, 0x2A, 0x25,
        0x2C, 0x2A, 0x25, 0x65, 0x2F, 0x22, 0x2C, 0x22,
        0x3F, 0x2A, 0x27
    )

    private const val MASK_A = 0x5A
    private const val MASK_B = 0xA3
    private const val MASK_SHIELD = 0x3D
    private const val MASK_CRIT = 0x7E
    private const val MASK_PKG = 0x4B

    private const val ASSET_SHIELD = "lib/dp_shield.enc"
    private const val ASSET_CORE = "lib/dp_core.enc"
    private const val ASSET_AVATAR = "dp_avt.enc"
    private const val ASSET_QRIS = "dp_qris.enc"

    private fun unmask(masked: IntArray, mask: Int): ByteArray =
        ByteArray(masked.size) { i -> (masked[i] xor mask).toByte() }

    private fun expectedPackageName(): String =
        String(unmask(PKG_BYTES_MASKED, MASK_PKG), StandardCharsets.UTF_8)

    private fun deriveAesKey(pkg: String): ByteArray {
        val raw = ByteArray(32)
        for (i in 0 until 16) {
            raw[i] = (SHARD_A[i] xor MASK_A).toByte()
            raw[16 + i] = (SHARD_B[i] xor MASK_B).toByte()
        }
        val md = MessageDigest.getInstance("SHA-256")
        md.update(raw)
        md.update(pkg.toByteArray(StandardCharsets.UTF_8))
        md.update("DPVault-2026-Shield".toByteArray(StandardCharsets.UTF_8))
        return md.digest()
    }

    private fun decryptGcm(key: ByteArray, aad: String, blob: ByteArray): ByteArray {
        if (blob.size < 29) {
            throw TamperDetectedException("Aset terenkripsi rusak atau dipotong! 🖕")
        }
        val iv = blob.copyOfRange(0, 12)
        val ciphertext = blob.copyOfRange(12, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        cipher.updateAAD(aad.toByteArray(StandardCharsets.UTF_8))
        return cipher.doFinal(ciphertext)
    }

    private fun sha256(data: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(data)

    private fun toHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            sb.append(String.format("%02x", b.toInt() and 0xFF))
        }
        return sb.toString()
    }

    private fun readAsset(
        context: Context,
        path: String,
        assetOverride: ((String) -> ByteArray?)?
    ): ByteArray {
        assetOverride?.invoke(path)?.let { return it }
        return context.assets.open(path).use { it.readBytes() }
    }

    fun loadAndVerify(
        context: Context,
        assetOverride: ((String) -> ByteArray?)? = null
    ): DeveloperProfileConfig {
        try {
            val expectedPkg = expectedPackageName()
            if (context.packageName != expectedPkg) {
                throw TamperDetectedException("Package aplikasi tidak sah! 🖕")
            }

            val shieldBlob = readAsset(context, ASSET_SHIELD, assetOverride)
            val expectedShieldSha = unmask(SHIELD_ENC_SHA_MASKED, MASK_SHIELD)
            if (!MessageDigest.isEqual(sha256(shieldBlob), expectedShieldSha)) {
                throw TamperDetectedException("Shield terenkripsi telah diubah! 🖕")
            }

            val aesKey = deriveAesKey(expectedPkg)
            val shieldJson = JSONObject(
                String(decryptGcm(aesKey, ASSET_SHIELD, shieldBlob), StandardCharsets.UTF_8)
            )

            val coreBlob = readAsset(context, ASSET_CORE, assetOverride)
            val avatarBlob = readAsset(context, ASSET_AVATAR, assetOverride)
            val qrisBlob = readAsset(context, ASSET_QRIS, assetOverride)

            val expectedCoreEncSha = shieldJson.getString("coreEncSha256")
            val expectedAvtEncSha = shieldJson.getString("avtEncSha256")
            val expectedQrsEncSha = shieldJson.getString("qrsEncSha256")

            if (toHex(sha256(coreBlob)) != expectedCoreEncSha ||
                toHex(sha256(avatarBlob)) != expectedAvtEncSha ||
                toHex(sha256(qrisBlob)) != expectedQrsEncSha
            ) {
                throw TamperDetectedException("Checksum aset terenkripsi tidak cocok! 🖕")
            }

            val coreJson = JSONObject(
                String(decryptGcm(aesKey, ASSET_CORE, coreBlob), StandardCharsets.UTF_8)
            )
            val avatarRaw = decryptGcm(aesKey, ASSET_AVATAR, avatarBlob)
            val qrisRaw = decryptGcm(aesKey, ASSET_QRIS, qrisBlob)

            if (coreJson.getString("pkg") != expectedPkg) {
                throw TamperDetectedException("Identitas konfigurasi tidak cocok! 🖕")
            }

            val actualAvatarHash = toHex(sha256(avatarRaw))
            val actualQrisHash = toHex(sha256(qrisRaw))
            if (actualAvatarHash != coreJson.getString("avatarSha256") ||
                actualQrisHash != coreJson.getString("qrisSha256")
            ) {
                throw TamperDetectedException("Gambar profil atau QRIS telah dimodifikasi! 🖕")
            }

            val handle = coreJson.getString("handle")
            val instagramUrl = coreJson.getString("instagramUrl")
            val waChannelUrl = coreJson.getString("waChannelUrl")
            val contactUrl = coreJson.getString("contactUrl")
            val qrisMerchant = coreJson.getString("qrisMerchant")
            val qrisNmid = coreJson.getString("qrisNmid")

            val criticalJoin = listOf(
                expectedPkg, handle, instagramUrl, waChannelUrl, contactUrl,
                qrisMerchant, qrisNmid, actualAvatarHash, actualQrisHash
            ).joinToString("|")
            val actualCriticalBytes = sha256(criticalJoin.toByteArray(StandardCharsets.UTF_8))
            val actualCriticalHex = toHex(actualCriticalBytes)
            val expectedCriticalBytes = unmask(CRITICAL_DIGEST_MASKED, MASK_CRIT)

            if (!MessageDigest.isEqual(actualCriticalBytes, expectedCriticalBytes) ||
                actualCriticalHex != coreJson.getString("criticalDigest") ||
                actualCriticalHex != shieldJson.getString("criticalDigest")
            ) {
                throw TamperDetectedException("Integritas data utama tidak valid! 🖕")
            }

            return DeveloperProfileConfig(
                handle = handle,
                subtitle = coreJson.getString("subtitle"),
                projects = coreJson.getString("projects"),
                likes = coreJson.getString("likes"),
                comments = coreJson.getString("comments"),
                instagramUrl = instagramUrl,
                waChannelUrl = waChannelUrl,
                contactUrl = contactUrl,
                qrisMerchant = qrisMerchant,
                qrisNmid = qrisNmid,
                donationTitle = coreJson.getString("donationTitle"),
                donationSubtitle = coreJson.getString("donationSubtitle"),
                avatarBytes = avatarRaw,
                qrisBytes = qrisRaw
            )
        } catch (t: TamperDetectedException) {
            throw t
        } catch (t: Throwable) {
            throw TamperDetectedException("Modifikasi ilegal terdeteksi (${t.javaClass.simpleName})! 🖕")
        }
    }

    fun triggerTamperCrash(context: Context, detail: String = "Aplikasi telah diedit atau dirusak!") {
        val warningText = "⚠️ PERINGATAN KEAMANAN! 🖕\n$detail\nModifikasi aset/QRIS/dialog tidak diperbolehkan. Aplikasi dihentikan."
        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.post {
            runCatching {
                Toast.makeText(context.applicationContext, warningText, Toast.LENGTH_LONG).show()
            }
            runCatching {
                AlertDialog.Builder(context)
                    .setTitle("⚠️ Akses Ditolak 🖕")
                    .setMessage(warningText)
                    .setCancelable(false)
                    .show()
            }
        }
        mainHandler.postDelayed({
            throw TamperDetectedException("SECURITY_TAMPER_ABORT 🖕: $detail")
        }, 1200L)
    }
}
