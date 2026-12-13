package com.kai.facemaker

import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.wearable.watchface.validator.client.DwfValidatorFactory
import com.kai.facemaker.shared.*
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class AndroidExportTest {
    @Test fun phoneCanGenerateAndSignAnUpdate() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val validator = DwfValidatorFactory.create()
        val apk = File(context.cacheDir, "test.apk")
        try {
            var cert: ByteArray? = null
            listOf(Presets.digital(), Presets.hybrid()).forEachIndexed { index, face ->
                val key = designKey()
                if (index == 0) cert = key.certificate.encoded
                assertArrayEquals(cert, key.certificate.encoded)
                val code = 1800000000 + index
                context.assets.open("base.zip").use {
                    FacePackage.build(it, face, preview(face), code, key, apk)
                }
                val result = validator.validate(apk, context.packageName)
                assertTrue(result.failures().joinToString { it.failureMessage() }, result.failures().isEmpty())
                assertTrue(result.validationToken().isNotBlank())
                val pkg = requireNotNull(context.packageManager.getPackageArchiveInfo(
                    apk.path, PackageManager.GET_SIGNING_CERTIFICATES))
                assertEquals(Sync.PACKAGE, pkg.packageName)
                assertEquals(code.toLong(), pkg.longVersionCode)
                assertArrayEquals(cert, pkg.signingInfo!!.apkContentsSigners.single().toByteArray())
            }
        } finally { apk.delete() }
    }
}
