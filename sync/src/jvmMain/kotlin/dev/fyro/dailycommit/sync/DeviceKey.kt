package dev.fyro.dailycommit.sync

import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.io.encoding.Base64

private const val KEY_BYTES = 32

/** A new random key for one device. Give it to the device and store only its [hashDeviceKey]. */
fun createDeviceKey(): String =
    Base64.UrlSafe
        .withPadding(Base64.PaddingOption.ABSENT)
        .encode(ByteArray(KEY_BYTES).also(SecureRandom()::nextBytes))

/** A fast hash without salt is enough, because nobody can guess a random key of this length. */
fun hashDeviceKey(key: String): String =
    MessageDigest.getInstance("SHA-256").digest(key.encodeToByteArray()).toHexString()
