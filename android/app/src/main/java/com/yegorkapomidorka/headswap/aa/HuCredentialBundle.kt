package com.yegorkapomidorka.headswap.aa

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.security.Signature
import java.util.zip.ZipInputStream

/** Strict, bounded import. No extraction, no paths, no trust bypass. A local pair is not proof of Google authorization. */
class HuCredentialBundle private constructor(
    private val entries: Map<String, ByteArray>,
) {
    fun open(name: String): InputStream = ByteArrayInputStream(
        entries[name] ?: throw java.io.FileNotFoundException(name),
    )

    fun validate(profile: String) {
        val creds = AapCerts.load({ path -> open(path.substringAfterLast('/')) }, profile)
        val cert = creds.chain.single()
        cert.checkValidity()
        require(cert.publicKey.algorithm == "RSA" && creds.key.algorithm == "RSA")
        val challenge = "AutoLife Air local key-pair check".toByteArray(Charsets.US_ASCII)
        val signature = Signature.getInstance("SHA256withRSA")
        signature.initSign(creds.key)
        signature.update(challenge)
        val proof = signature.sign()
        signature.initVerify(cert.publicKey)
        signature.update(challenge)
        require(signature.verify(proof)) { "Certificate and private key do not match" }
    }

    companion object {
        const val MAX_ARCHIVE = 256 * 1024
        private const val MAX_PEM = 64 * 1024
        private val NAMES = setOf("cert.pem", "key.pem")

        fun readBounded(input: InputStream, max: Int = MAX_ARCHIVE): ByteArray {
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                require(n > 0)
                require(n <= max - out.size()) { "Credentials file is too large" }
                out.write(buf, 0, n)
            }
            return out.toByteArray()
        }

        fun parse(archive: ByteArray): HuCredentialBundle {
            require(archive.size in 1..MAX_ARCHIVE)
            val entries = linkedMapOf<String, ByteArray>()
            ZipInputStream(ByteArrayInputStream(archive)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    require(!entry.isDirectory && entry.name in NAMES && entry.name !in entries) {
                        "ZIP must contain exactly cert.pem and key.pem at its root"
                    }
                    entries[entry.name] = readBounded(zip, MAX_PEM)
                    zip.closeEntry()
                }
            }
            require(entries.keys == NAMES) { "Missing certificate or private key" }
            return HuCredentialBundle(entries)
        }
    }
}
