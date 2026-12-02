package com.yegorkapomidorka.headswap.aa

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream

/** User-provided credentials stay in app-private no-backup storage. Never exported or logged. */
object AaImportedCerts {
    private fun file(ctx: Context, profile: String): AtomicFile {
        require(profile in AapCerts.SETS)
        return AtomicFile(File(ctx.noBackupFilesDir, "aa-imported/$profile.zip"))
    }

    @Synchronized
    fun has(ctx: Context, profile: String): Boolean = try {
        file(ctx, profile).openRead().use { true }
    } catch (_: FileNotFoundException) {
        false
    }

    @Synchronized
    fun install(ctx: Context, profile: String, input: InputStream) {
        val bytes = HuCredentialBundle.readBounded(input)
        HuCredentialBundle.parse(bytes).validate(profile)
        val target = file(ctx, profile)
        check(target.baseFile.parentFile?.let { it.isDirectory || it.mkdirs() } == true)
        val out = target.startWrite()
        try {
            out.write(bytes)
            target.finishWrite(out)
        } catch (e: Exception) {
            target.failWrite(out)
            throw e
        }
    }

    @Synchronized
    fun remove(ctx: Context, profile: String) = file(ctx, profile).delete()

    /** Snapshot both sets together, so concurrent imports cannot mix cert.pem from one pair with another key. */
    @Synchronized
    fun opener(ctx: Context): (String) -> InputStream {
        val bundles = AapCerts.SETS.associateWith { profile ->
            runCatching {
                try {
                    file(ctx, profile).openRead().use { HuCredentialBundle.parse(HuCredentialBundle.readBounded(it)) }
                } catch (_: FileNotFoundException) {
                    null
                }
            }
        }
        return { path ->
            val profile = path.split('/').getOrNull(1)
            val bundle = bundles[profile]?.getOrThrow()
            if (bundle == null) ctx.assets.open(path) else bundle.open(path.substringAfterLast('/'))
        }
    }
}
