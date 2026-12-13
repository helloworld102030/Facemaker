package com.kai.facemaker

import com.android.apksig.ApkSigner
import com.android.apksig.KeyConfig
import com.kai.facemaker.shared.FaceLayout
import com.kai.facemaker.shared.WatchXml
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyStore
import java.security.cert.X509Certificate
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object FacePackage {
    // aapt2 encodes the template versionCode as a little-endian integer.
    // Only replace a unique match. Never guess when the template changes.
    private fun version(manifest: ByteArray, code: Int) {
        val data = ByteBuffer.wrap(manifest).order(ByteOrder.LITTLE_ENDIAN)
        val offset = (0..manifest.size-4 step 4).single { data.getInt(it) == 123456789 }
        data.putInt(offset, code)
    }

    fun build(base: InputStream, design: FaceLayout, preview: ByteArray?, code: Int,
              signer: KeyStore.PrivateKeyEntry, output: File) {
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(base).use { zip ->
            while (true) {
                val item = zip.nextEntry ?: break
                if (!item.isDirectory) entries[item.name] = zip.readBytes()
            }
        }
        version(entries.getValue("AndroidManifest.xml"), code)
        val raw = entries.keys.single { it.endsWith("/watchface.xml") }
        entries[raw] = WatchXml.render(design).toByteArray()
        if (preview != null) entries[entries.keys.single { it.endsWith("/preview.png") }] = preview
        val temp = File.createTempFile("unsigned", ".apk", output.parentFile)
        try {
            ZipOutputStream(temp.outputStream().buffered()).use { zip ->
                // First local header is 30 + 14 bytes, aligning the uncompressed resource table.
                val data = entries.remove("resources.arsc")!!
                zip.putNextEntry(ZipEntry("resources.arsc").apply {
                    method = ZipEntry.STORED
                    size = data.size.toLong()
                    compressedSize = size
                    crc = CRC32().apply { update(data) }.value
                })
                zip.write(data)
                zip.closeEntry()
                entries.forEach { (name, bytes) ->
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(bytes)
                    zip.closeEntry()
                }
            }
            val config = ApkSigner.SignerConfig.Builder(
                "maker", KeyConfig.Jca(signer.privateKey),
                listOf(signer.certificate as X509Certificate)
            ).build()
            ApkSigner.Builder(listOf(config)).setInputApk(temp).setOutputApk(output)
                .setMinSdkVersion(36).setV1SigningEnabled(false).setV2SigningEnabled(true)
                .setV3SigningEnabled(true).setV4SigningEnabled(false).build().sign()
        } finally {
            temp.delete()
        }
    }
}
