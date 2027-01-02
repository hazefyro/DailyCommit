package dev.fyro.dailycommit

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class SyncCertificateTest {
    private val directory: Path = Files.createTempDirectory("dailycommit-test")

    @OptIn(ExperimentalPathApi::class)
    @AfterTest
    fun deleteFiles() = directory.deleteRecursively()

    @Test
    fun staysTheSameAndIsValidForYears() {
        val first = SyncCertificate.loadOrCreate(directory).certificate
        val second = SyncCertificate.loadOrCreate(directory).certificate

        assertEquals(first, second)
        assertEquals("SHA256withRSA", first.sigAlgName)
        first.checkValidity(Date.from(Instant.now().plus(50 * 365, ChronoUnit.DAYS)))
    }

    @Test
    fun everyComputerGetsItsOwn() {
        val other = Files.createDirectory(directory.resolve("other"))

        assertNotEquals(
            SyncCertificate.loadOrCreate(directory).certificate,
            SyncCertificate.loadOrCreate(other).certificate,
        )
    }

    @Test
    fun onlyTheUserCanReadTheFile() {
        SyncCertificate.loadOrCreate(directory)

        val file = directory.listDirectoryEntries().single()
        if ("posix" in file.fileSystem.supportedFileAttributeViews()) {
            assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(file)))
        }
    }

    @Test
    fun aDamagedFileIsReplaced() {
        SyncCertificate.loadOrCreate(directory)
        directory.listDirectoryEntries().single().writeText("damaged")

        val replaced = SyncCertificate.loadOrCreate(directory).certificate

        assertEquals(replaced, SyncCertificate.loadOrCreate(directory).certificate)
    }
}
