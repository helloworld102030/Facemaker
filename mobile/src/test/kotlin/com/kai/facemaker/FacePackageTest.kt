package com.kai.facemaker

import com.android.apksig.ApkVerifier
import com.google.android.wearable.watchface.validator.client.DwfValidatorFactory
import com.kai.facemaker.shared.*
import java.io.File
import java.security.KeyStore
import java.util.zip.ZipFile
import org.junit.Assert.*
import org.junit.Test
import org.junit.Rule
import org.junit.rules.TemporaryFolder

class FacePackageTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun designsPassGoogleValidator() {
        val file = File(folder.root, "test.p12")
        val process = ProcessBuilder("keytool", "-genkeypair", "-alias", "test", "-keyalg", "RSA",
            "-keystore", file.path, "-storepass", "test1234", "-storetype", "PKCS12",
            "-dname", "CN=Test", "-validity", "30").inheritIO().start()
        assertEquals(0, process.waitFor())
        val pass = "test1234".toCharArray()
        val keys = KeyStore.getInstance("PKCS12")
        file.inputStream().use { keys.load(it, pass) }
        val signer = keys.getEntry("test", KeyStore.PasswordProtection(pass)) as KeyStore.PrivateKeyEntry
        val validator = DwfValidatorFactory.create()
        val extra = FaceLayout(elements = listOf(
            Presets.defaultElement(ElementType.TIME).copy(use24h = false, showSeconds = true, font = "mono"),
            Presets.defaultElement(ElementType.TEXT).copy(text = "A & B <3", font = "serif"),
            Presets.defaultElement(ElementType.DATE).copy(text = "yyyy-MM-dd", font = "condensed")
        ))
        val base = File(requireNotNull(System.getProperty("face.base")))
        val preview = ZipFile(base).use { z ->
            z.getInputStream(z.entries().asSequence().single { it.name.endsWith("/preview.png") }).readBytes()
        }
        listOf(Presets.digital(), Presets.analog(), Presets.hybrid(), extra).forEachIndexed { i, layout ->
            val output = File(folder.root, "design$i.apk")
            FacePackage.build(base.inputStream(), layout, preview, 100+i, signer, output)
            val verified = ApkVerifier.Builder(output).build().verify()
            assertTrue(verified.errors.toString(), verified.isVerified)
            val result = validator.validate(output, "com.kai.facemaker")
            val failures = result.failures().joinToString { it.failureMessage() }
            if (failures.isNotEmpty()) println("Validation failed for $i: $failures")
            assertTrue(failures, result.failures().isEmpty())
            assertTrue(result.validationToken().isNotBlank())
        }
    }
}
