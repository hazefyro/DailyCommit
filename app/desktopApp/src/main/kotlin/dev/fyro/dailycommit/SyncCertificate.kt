package dev.fyro.dailycommit

import io.ktor.network.tls.certificates.buildKeyStore
import io.ktor.network.tls.extensions.HashAlgorithm
import io.ktor.network.tls.extensions.SignatureAlgorithm
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.nio.file.attribute.PosixFilePermissions
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.cert.X509Certificate
import javax.security.auth.x500.X500Principal

private const val FILE_NAME = "sync-certificate.p12"
private const val ALIAS = "sync"
private const val KEY_BITS = 3072

/** Other devices trust exactly this certificate, so a new one would only disconnect them. */
private const val VALID_DAYS = 100 * 365L

/** The format needs a password. It protects nothing here, because only the user can read the file. */
private const val PASSWORD = "dailycommit"

/** Proves to other devices that they talk to this computer, and encrypts what they send. */
internal class SyncCertificate private constructor(
    val keyStore: KeyStore,
) {
    val alias = ALIAS
    val password: CharArray get() = PASSWORD.toCharArray()
    val certificate get() = keyStore.getCertificate(ALIAS) as X509Certificate

    companion object {
        /** Reads the certificate from the [directory], or creates one there on the first use. */
        fun loadOrCreate(directory: Path): SyncCertificate {
            val file = directory.resolve(FILE_NAME)
            val stored =
                try {
                    Files.readAllBytes(file)
                } catch (_: NoSuchFileException) {
                    null
                }
            // A damaged file cannot be repaired. With a new one the devices can at least be connected again.
            return SyncCertificate(stored?.let(::readKeyStore) ?: createKeyStore().also { it.saveTo(file) })
        }

        private fun readKeyStore(bytes: ByteArray): KeyStore? =
            try {
                KeyStore
                    .getInstance("PKCS12")
                    .apply { load(bytes.inputStream(), PASSWORD.toCharArray()) }
                    .takeIf { it.isKeyEntry(ALIAS) }
            } catch (_: IOException) {
                null
            } catch (_: GeneralSecurityException) {
                null
            }

        private fun createKeyStore(): KeyStore =
            buildKeyStore {
                certificate(ALIAS) {
                    hash = HashAlgorithm.SHA256
                    sign = SignatureAlgorithm.RSA
                    keySizeInBits = KEY_BITS
                    daysValid = VALID_DAYS
                    subject = X500Principal("CN=DailyCommit")
                    password = PASSWORD
                }
            }

        private fun KeyStore.saveTo(file: Path) {
            val bytes = ByteArrayOutputStream().also { store(it, PASSWORD.toCharArray()) }.toByteArray()
            val newFile = file.resolveSibling("${file.fileName}.new")
            Files.deleteIfExists(newFile)
            createPrivateFile(newFile)
            Files.write(newFile, bytes)
            Files.move(newFile, file, ATOMIC_MOVE, REPLACE_EXISTING)
        }

        /** On Windows the file gets the permissions of its folder. Other users cannot read the usual one either. */
        private fun createPrivateFile(file: Path) {
            if ("posix" in file.fileSystem.supportedFileAttributeViews()) {
                val onlyOwner = PosixFilePermissions.fromString("rw-------")
                Files.createFile(file, PosixFilePermissions.asFileAttribute(onlyOwner))
            } else {
                Files.createFile(file)
            }
        }
    }
}
