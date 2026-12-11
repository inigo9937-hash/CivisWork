package com.example.core.security

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class PrlAuditSeal(
    val sealCode: String,
    val sha256Prefix: String,
    val issuedDate: String
)

object SecurityEngine {
    private const val INTERNAL_SECRET = "CIVISWORK-PRL-2026-HMAC-SHIELD"

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hmacSha256Hex(input: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        val keySpec = SecretKeySpec(INTERNAL_SECRET.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")
        mac.init(keySpec)
        val bytes = mac.doFinal(input.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun signPrlReport(orgName: String, avgDb: Double, incidentCount: Int, healthyScoreTotal: Int): PrlAuditSeal {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val payload = "$orgName|$avgDb|$incidentCount|$healthyScoreTotal|$today"
        val hash = hmacSha256Hex(payload).uppercase(Locale.ROOT)
        return PrlAuditSeal(
            sealCode = "CIVI-${hash.substring(0, 12)}",
            sha256Prefix = sha256Hex(payload).substring(0, 24),
            issuedDate = today
        )
    }
}
