package com.telefam.company.backend

import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

data class BotSignalDecision(
    val score: Int,
    val blocked: Boolean,
    val reason: String
)

data class ProcessedAvatar(
    val mediaId: UUID,
    val filename: String,
    val mimeType: String,
    val originalSha256: String,
    val encodedSha256: String,
    val byteSize: Int,
    val width: Int,
    val height: Int
)

object SecurityEngine {
    private val rng = SecureRandom()
    private val hmacSecret: ByteArray = (System.getenv("JWT_SIGNING_SECRET")
        ?.takeIf { it.length >= 32 }
        ?: run {
            val bytes = ByteArray(32)
            rng.nextBytes(bytes)
            bytes.joinToString("") { "%02x".format(it) }
        }).toByteArray(Charsets.UTF_8)

    private val seenNonces = ConcurrentHashMap<String, Long>()
    private val ipEvents = ConcurrentHashMap<String, MutableList<Long>>()
    private val deviceEvents = ConcurrentHashMap<String, MutableList<Long>>()
    private val ipDevices = ConcurrentHashMap<String, MutableSet<String>>()
    private val deviceIps = ConcurrentHashMap<String, MutableSet<String>>()

    fun sha256Hex(value: String): String = sha256Hex(value.toByteArray(Charsets.UTF_8))

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    fun hmacSha256Hex(data: String, saltHex: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(hmacSecret, "HmacSHA256"))
        val digest = mac.doFinal("$saltHex:$data".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))

    fun generateSaltHex(): String {
        val buf = ByteArray(16)
        rng.nextBytes(buf)
        return buf.joinToString("") { "%02x".format(it) }
    }

    fun generateSixDigitOtp(): String = "%06d".format(rng.nextInt(1_000_000))

    fun generateOpaqueToken(): String {
        val buf = ByteArray(32)
        rng.nextBytes(buf)
        return buf.joinToString("") { "%02x".format(it) }
    }

    fun maskedRef(correlationId: String): String =
        "TF-${sha256Hex("telefam-err:$correlationId").take(8).uppercase()}"

    fun sanitizePlainText(raw: String?, maxLen: Int, allowNewlines: Boolean = false): String {
        if (raw.isNullOrBlank()) return ""
        val sb = StringBuilder()
        var prevSpace = true
        var inTag = false
        for (ch in raw) {
            if (ch == '<') { inTag = true; continue }
            if (ch == '>') { inTag = false; continue }
            if (inTag || ch == '\u0000') continue
            if (allowNewlines && ch == '\n') {
                if (sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                prevSpace = true
            } else if (ch.isWhitespace()) {
                if (!prevSpace && sb.isNotEmpty()) {
                    sb.append(' ')
                    prevSpace = true
                }
            } else if (ch.code >= 0x20 && ch.code != 0x7F) {
                sb.append(ch)
                prevSpace = false
            }
            if (sb.length >= maxLen) break
        }
        return sb.toString().trim()
    }

    fun sanitizeUsername(raw: String?): String =
        (raw ?: "").lowercase()
            .filter { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '.' }
            .replace(Regex("\\.{2,}"), ".")
            .trim('.')
            .take(30)

    fun isValidUsername(u: String): Boolean =
        Regex("^[a-z0-9](?:[a-z0-9._]{1,28}[a-z0-9])$").matches(u) && !u.contains("..")

    fun isAgeAtLeast13(isoDate: String): Boolean = runCatching {
        val dob = LocalDate.parse(isoDate)
        val years = Period.between(dob, LocalDate.now()).years
        dob.year >= 1900 && years >= 13
    }.getOrDefault(false)

    fun checkAndRecordNonce(nonce: String?): Boolean {
        if (nonce.isNullOrBlank() || nonce.length < 16 || nonce.length > 128) return false
        val now = Instant.now().epochSecond
        seenNonces.entries.removeIf { now - it.value > 600 }
        val key = sha256Hex(nonce)
        return seenNonces.putIfAbsent(key, now) == null
    }

    fun assessBotBehavior(
        ipHash: String,
        deviceHash: String,
        elapsedMs: Long,
        honeypot: String?,
        nonceReplayed: Boolean
    ): BotSignalDecision {
        val now = Instant.now().epochSecond
        val ipList = ipEvents.computeIfAbsent(ipHash) { mutableListOf() }
        val devList = deviceEvents.computeIfAbsent(deviceHash) { mutableListOf() }
        synchronized(ipList) {
            ipList.removeIf { now - it > 300 }
            ipList.add(now)
        }
        synchronized(devList) {
            devList.removeIf { now - it > 300 }
            devList.add(now)
        }
        val devSet = ipDevices.computeIfAbsent(ipHash) { ConcurrentHashMap.newKeySet() }
        val ipSet = deviceIps.computeIfAbsent(deviceHash) { ConcurrentHashMap.newKeySet() }
        devSet.add(deviceHash)
        ipSet.add(ipHash)

        var score = 0
        var reason = "OK"
        if (!honeypot.isNullOrEmpty()) {
            score += 90; reason = "HONEYPOT_TRIGGERED"
        }
        if (nonceReplayed) {
            score += 85; reason = "NONCE_REPLAYED"
        }
        if (elapsedMs in 0..249) {
            score += 35; if (reason == "OK") reason = "SUB_HUMAN_TIMING"
        }
        if (ipList.size >= 8) {
            score += 40; if (reason == "OK") reason = "IP_VELOCITY_SPIKE"
        }
        if (devList.size >= 5) {
            score += 40; if (reason == "OK") reason = "DEVICE_VELOCITY_SPIKE"
        }
        if (devSet.size >= 6) {
            score += 30; if (reason == "OK") reason = "DEVICE_ROTATION_DETECTED"
        }
        if (ipSet.size >= 4) {
            score += 30; if (reason == "OK") reason = "IP_ROTATION_DETECTED"
        }
        val clamped = score.coerceAtMost(100)
        return BotSignalDecision(clamped, clamped >= 80, reason)
    }

    fun sniffMime(bytes: ByteArray): String? {
        if (bytes.size < 12) return null
        return when {
            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte() -> "image/jpeg"
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() -> "image/png"
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() &&
                bytes[3] == 'F'.code.toByte() && bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
                bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte() -> "image/webp"
            else -> null
        }
    }

    /**
     * Full decode & re-encode pipeline:
     * 1. Rejects files > 5MB or non-image magic bytes
     * 2. Computes SHA-256 hash of untrusted original bytes
     * 3. Fully decodes bitmap (rejecting malformed/polyglot payloads)
     * 4. Scales & center-crops to max 512x512 RGB (strips EXIF, GPS, comments, trailing chunks)
     * 5. Compresses cleanly to JPEG and saves under random UUID filename confined to TELEFAM_MEDIA_DIR
     */
    fun decodeSanitizeAndStoreAvatar(rawBytes: ByteArray, declaredMime: String?): ProcessedAvatar {
        require(rawBytes.isNotEmpty() && rawBytes.size <= 5 * 1024 * 1024) { "INVALID_FILE_SIZE" }
        val detectedMime = sniffMime(rawBytes) ?: throw IllegalArgumentException("INVALID_MAGIC_BYTES")
        if (declaredMime != null && declaredMime.isNotBlank() && declaredMime != detectedMime) {
            throw IllegalArgumentException("MIME_MISMATCH")
        }
        val originalHash = sha256Hex(rawBytes)
        val decoded: BufferedImage = ImageIO.read(ByteArrayInputStream(rawBytes))
            ?: throw IllegalArgumentException("MALFORMED_IMAGE")
        require(decoded.width in 32..8192 && decoded.height in 32..8192) { "INVALID_DIMENSIONS" }

        val target = 512.coerceAtMost(minOf(decoded.width, decoded.height))
        val side = minOf(decoded.width, decoded.height)
        val sx = (decoded.width - side) / 2
        val sy = (decoded.height - side) / 2
        val clean = BufferedImage(target, target, BufferedImage.TYPE_INT_RGB)
        val g = clean.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g.drawImage(decoded, 0, 0, target, target, sx, sy, sx + side, sy + side, null)
        } finally {
            g.dispose()
        }

        val out = ByteArrayOutputStream()
        val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
        try {
            val param = writer.defaultWriteParam
            param.compressionMode = ImageWriteParam.MODE_EXPLICIT
            param.compressionQuality = 0.82f
            ImageIO.createImageOutputStream(out).use { ios ->
                writer.output = ios
                writer.write(null, IIOImage(clean, null, null), param)
            }
        } finally {
            writer.dispose()
        }

        val encodedBytes = out.toByteArray()
        val encodedHash = sha256Hex(encodedBytes)
        val mediaId = UUID.randomUUID()
        val filename = "$mediaId.jpg"
        val baseDir: Path = Paths.get(System.getenv("TELEFAM_MEDIA_DIR") ?: "./data/media").toAbsolutePath().normalize()
        Files.createDirectories(baseDir)
        val resolved = baseDir.resolve(filename).normalize()
        check(resolved.startsWith(baseDir)) { "PATH_CONFINEMENT_VIOLATION" }
        Files.write(resolved, encodedBytes)

        return ProcessedAvatar(
            mediaId = mediaId,
            filename = filename,
            mimeType = "image/jpeg",
            originalSha256 = originalHash,
            encodedSha256 = encodedHash,
            byteSize = encodedBytes.size,
            width = target,
            height = target
        )
    }

    /**
     * Hardened panoramic banner pipeline (max 1280x720, strips EXIF/GPS/comments,
     * magic-byte & MIME validation, SHA-256 fingerprint, UUID rename confined to media dir).
     */
    fun decodeSanitizeAndStoreBanner(rawBytes: ByteArray, declaredMime: String?): ProcessedAvatar {
        require(rawBytes.isNotEmpty() && rawBytes.size <= 5 * 1024 * 1024) { "INVALID_FILE_SIZE" }
        val detectedMime = sniffMime(rawBytes) ?: throw IllegalArgumentException("INVALID_MAGIC_BYTES")
        if (declaredMime != null && declaredMime.isNotBlank() && declaredMime != detectedMime) {
            throw IllegalArgumentException("MIME_MISMATCH")
        }
        val originalHash = sha256Hex(rawBytes)
        val decoded: BufferedImage = ImageIO.read(ByteArrayInputStream(rawBytes))
            ?: throw IllegalArgumentException("MALFORMED_IMAGE")
        require(decoded.width in 64..8192 && decoded.height in 64..8192) { "INVALID_DIMENSIONS" }

        val maxW = 1280
        val maxH = 720
        val scale = minOf(1.0, minOf(maxW.toDouble() / decoded.width, maxH.toDouble() / decoded.height))
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(64)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(64)
        val clean = BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB)
        val g = clean.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g.drawImage(decoded, 0, 0, targetW, targetH, null)
        } finally {
            g.dispose()
        }

        val out = ByteArrayOutputStream()
        val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
        try {
            val param = writer.defaultWriteParam
            param.compressionMode = ImageWriteParam.MODE_EXPLICIT
            param.compressionQuality = 0.80f
            ImageIO.createImageOutputStream(out).use { ios ->
                writer.output = ios
                writer.write(null, IIOImage(clean, null, null), param)
            }
        } finally {
            writer.dispose()
        }

        val encodedBytes = out.toByteArray()
        val encodedHash = sha256Hex(encodedBytes)
        val mediaId = UUID.randomUUID()
        val filename = "$mediaId.jpg"
        val baseDir: Path = Paths.get(System.getenv("TELEFAM_MEDIA_DIR") ?: "./data/media").toAbsolutePath().normalize()
        Files.createDirectories(baseDir)
        val resolved = baseDir.resolve(filename).normalize()
        check(resolved.startsWith(baseDir)) { "PATH_CONFINEMENT_VIOLATION" }
        Files.write(resolved, encodedBytes)

        return ProcessedAvatar(
            mediaId = mediaId,
            filename = filename,
            mimeType = "image/jpeg",
            originalSha256 = originalHash,
            encodedSha256 = encodedHash,
            byteSize = encodedBytes.size,
            width = targetW,
            height = targetH
        )
    }

    fun audit(
        correlationId: String,
        severity: String,
        eventName: String,
        route: String,
        reason: String,
        deviceHash: String? = null,
        ipHash: String? = null
    ) {
        val ref = maskedRef(correlationId)
        System.err.println(
            """{"ts":"${Instant.now()}","severity":"$severity","ref":"$ref","cid":"$correlationId","event":"$eventName","route":"$route","reason":"$reason","dev":"${deviceHash?.take(12) ?: ""}","ip":"${ipHash?.take(12) ?: ""}"}"""
        )
    }
}
