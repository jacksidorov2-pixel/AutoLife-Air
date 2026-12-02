package com.yegorkapomidorka.headswap.aa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class HuCredentialBundleTest {
    private fun pem(set: String, name: String): ByteArray = TestAssets.opener("aa/$set/$name").use { it.readBytes() }

    private fun zip(vararg files: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            for ((name, bytes) in files) {
                z.putNextEntry(ZipEntry(name))
                z.write(bytes)
                z.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test fun matchingPairAccepted() {
        val cert = pem("jvc", "cert.pem")
        val key = pem("jvc", "key.pem")
        val bundle = HuCredentialBundle.parse(zip("cert.pem" to cert, "key.pem" to key))
        bundle.validate("jvc")
        assertEquals(cert.toList(), bundle.open("cert.pem").use { it.readBytes() }.toList())
    }

    @Test fun mismatchedPairRejected() {
        val bundle = HuCredentialBundle.parse(zip("cert.pem" to pem("jvc", "cert.pem"), "key.pem" to pem("hur", "key.pem")))
        assertThrows(IllegalArgumentException::class.java) { bundle.validate("jvc") }
    }

    @Test fun rejectsMissingFile() {
        assertThrows(IllegalArgumentException::class.java) { HuCredentialBundle.parse(zip("cert.pem" to byteArrayOf(1))) }
    }

    @Test fun rejectsUnexpectedOrTraversalEntries() {
        for (name in listOf("../key.pem", "dir/key.pem", "extra.txt")) {
            assertThrows(IllegalArgumentException::class.java) {
                HuCredentialBundle.parse(zip("cert.pem" to byteArrayOf(1), "key.pem" to byteArrayOf(2), name to byteArrayOf(3)))
            }
        }
    }

    @Test fun rejectsOversizedArchiveAndExpandedPem() {
        assertThrows(IllegalArgumentException::class.java) {
            HuCredentialBundle.readBounded(ByteArrayInputStream(ByteArray(HuCredentialBundle.MAX_ARCHIVE + 1)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            HuCredentialBundle.parse(zip("cert.pem" to ByteArray(65537), "key.pem" to byteArrayOf(2)))
        }
    }

    @Test fun rejectsMalformedPem() {
        val bundle = HuCredentialBundle.parse(zip("cert.pem" to "not a cert".toByteArray(), "key.pem" to "not a key".toByteArray()))
        assertThrows(Exception::class.java) { bundle.validate("jvc") }
    }
}
