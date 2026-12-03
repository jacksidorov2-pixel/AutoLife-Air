package com.yegorkapomidorka.headswap.aa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Test
import java.io.File
import java.io.FileInputStream
import java.io.InputStream

/**
 * CI использует отдельные самоподписанные RSA-сертификаты для локального TLS/loopback.
 * AUTOLIFE_TEST_AA_CERTS указывает на корень тестовых assets (с каталогом aa/).
 * Без переменной сохраняется проверка реальных локальных assets, если они доступны.
 * Тестовые ключи не копируются в APK.
 */
object TestAssets {
    val opener: (String) -> InputStream = { path ->
        val testRoot = System.getenv("AUTOLIFE_TEST_AA_CERTS")
        if (testRoot != null) {
            // Ошибка конфигурации CI должна падать, а не превращаться в пропущенный тест.
            FileInputStream(File(testRoot, path))
        } else {
            val f = listOf(File("src/main/assets/$path"), File("app/src/main/assets/$path")).firstOrNull { it.isFile }
            Assume.assumeTrue("AA certs missing, see README", f != null)
            FileInputStream(f!!)
        }
    }
}

class AapTlsTest {
    @Test
    fun certificatesLoad() {
        for (set in AapCerts.SETS) {
            val c = AapCerts.load(TestAssets.opener, set)
            assertEquals(set, c.certSet)
            assertEquals("RSA", c.key.algorithm)
            println("[$set] subject=${c.chain[0].subjectX500Principal} notBefore=${c.chain[0].notBefore} notAfter=${c.chain[0].notAfter}")
        }
    }

    @Test
    fun jvcLoadsWithoutFallback() {
        // странный notBefore (UTCTime с -0700): если JVM-парсер его не съест, этот тест это покажет
        val l = AapCerts.loadWithFallback(TestAssets.opener, "jvc")
        assertEquals("откат на hur: ${l.error}", "jvc", l.creds.certSet)
        assertEquals(null, l.error)
    }

    @Test
    fun pkcs1KeyIsWrappedToPkcs8() {
        val key = AapCerts.parsePrivateKey(String(TestAssets.opener("aa/jvc/key.pem").readBytes()))
        assertEquals("PKCS#8", key.format)
    }

    private fun check(set: String, tls12: Boolean) {
        // AapTlsSelfTest.run глотает любые Throwable (в т.ч. пропуск теста), поэтому проверяем наличие заранее
        TestAssets.opener("aa/$set/cert.pem").close()
        val r = AapTlsSelfTest.run(TestAssets.opener, set, tls12)
        println("TLS selftest set=$set tls12=$tls12 -> ${r.ok} ${r.detail}")
        assertTrue("set=$set tls12=$tls12: ${r.detail}", r.ok)
        if (tls12) assertTrue(r.detail, r.detail.startsWith("TLSv1.2"))
    }

    @Test
    fun localSelfTestWithOnlyOneInstalledProfile() {
        for (set in AapCerts.SETS) {
            val cert = TestAssets.opener("aa/$set/cert.pem").use { it.readBytes() }
            val key = TestAssets.opener("aa/$set/key.pem").use { it.readBytes() }
            val single: (String) -> InputStream = { path ->
                when (path) {
                    "aa/$set/cert.pem" -> cert.inputStream()
                    "aa/$set/key.pem" -> key.inputStream()
                    else -> throw java.io.FileNotFoundException(path)
                }
            }
            for (tls12 in listOf(false, true)) {
                val result = AapTlsSelfTest.run(single, set, tls12, peerSet = set)
                assertTrue(result.detail, result.ok)
            }
        }
    }

    @Test fun handshakeJvcAuto() = check("jvc", false)
    @Test fun handshakeHurAuto() = check("hur", false)
    @Test fun handshakeJvcTls12() = check("jvc", true)
    @Test fun handshakeHurTls12() = check("hur", true)

    @Test
    fun clientCertificateReachesServer() {
        // клиент jvc, сервер hur: сервер требует сертификат клиента; handshake проходит только если он принят
        val client = AapTls(AapCerts.load(TestAssets.opener, "jvc"))
        val server = AapTls(AapCerts.load(TestAssets.opener, "hur"), serverMode = true)
        var toServer = client.handshakeStep()
        repeat(6) {
            val toClient = server.handshakeStep(toServer)
            toServer = client.handshakeStep(toClient)
        }
        assertTrue(client.handshakeDone && server.handshakeDone)
        val big = ByteArray(16384) { it.toByte() }
        val rec = client.encrypt(big)
        assertTrue(rec.size > big.size)
        assertEquals(big.toList(), server.decrypt(rec).plaintext.toList())
    }
}
