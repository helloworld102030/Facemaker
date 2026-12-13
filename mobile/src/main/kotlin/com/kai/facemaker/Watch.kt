package com.kai.facemaker

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.BatteryManager
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.google.android.gms.wearable.*
import com.google.android.wearable.watchface.validator.client.DwfValidatorFactory
import com.kai.facemaker.shared.*
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

// Only the generated, resource-only package uses this local key. The phone
// and watch apps themselves must have identical Gradle signing credentials.
internal fun designKey(): KeyStore.PrivateKeyEntry {
    val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    val alias = "FaceMakerDesign"
    if (!store.containsAlias(alias)) {
        val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
            .setKeySize(2048)
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
            .build()
        KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, "AndroidKeyStore").apply {
            initialize(spec)
            generateKeyPair()
        }
    }
    return store.getEntry(alias, null) as KeyStore.PrivateKeyEntry
}

internal fun preview(layout: FaceLayout): ByteArray {
    val d = WatchXml.D
    val bitmap = Bitmap.createBitmap(d, d, Bitmap.Config.ARGB_8888)
    return try {
        FaceDrawer().draw(Canvas(bitmap), d.toFloat(), d.toFloat(), layout,
            ZonedDateTime.now().withHour(10).withMinute(8).withSecond(36), 82, false)
        ByteArrayOutputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            it.toByteArray()
        }
    } finally { bitmap.recycle() }
}

suspend fun sendToWatch(context: Context, layout: FaceLayout): Unit = withContext(Dispatchers.IO) {
    val prefs = context.getSharedPreferences("facemaker", Context.MODE_PRIVATE)
    val revision = maxOf(System.currentTimeMillis(), prefs.getLong(Sync.REVISION, 0) + 1)
    val code = maxOf((revision / 1000L).toInt(), prefs.getInt("code", 0) + 1)
    val file = File.createTempFile("design", ".apk", context.cacheDir)
    try {
        require(layout.elements.isNotEmpty()) { "Add at least one element first." }
        layout.elements.filter { it.type == ElementType.DATE }.forEach {
            android.icu.text.SimpleDateFormat(Geometry.pattern(it, false)).format(java.util.Date())
        }
        context.assets.open("base.zip").use {
            FacePackage.build(it, layout, preview(layout), code, designKey(), file)
        }
        val result = DwfValidatorFactory.create().validate(file, context.packageName)
        require(result.failures().isEmpty()) {
            result.failures().joinToString { it.failureMessage() }.take(240)
        }
        val request = PutDataMapRequest.create(Sync.DESIGN)
        request.dataMap.putAsset(Sync.APK, Asset.createFromBytes(file.readBytes()))
        request.dataMap.putString(Sync.TOKEN, result.validationToken())
        request.dataMap.putLong(Sync.REVISION, revision)
        prefs.edit().putLong(Sync.REVISION, revision).putInt("code", code)
            .putString(Sync.MESSAGE, "Queued. Open Face Maker on your paired watch to sync.").commit()
        Wearable.getDataClient(context).putDataItem(request.asPutDataRequest().setUrgent()).await()
    } finally { file.delete() }
}

class StatusListener : WearableListenerService() {
    override fun onDataChanged(events: DataEventBuffer) {
        val prefs = getSharedPreferences("facemaker", MODE_PRIVATE)
        for (event in events) {
            if (event.type != DataEvent.TYPE_CHANGED || event.dataItem.uri.path != Sync.STATUS) continue
            val data = DataMapItem.fromDataItem(event.dataItem).dataMap
            if (prefs.getLong(Sync.REVISION, -1) == data.getLong(Sync.REVISION)) {
                prefs.edit().putString(Sync.MESSAGE, data.getString(Sync.MESSAGE)).apply()
            }
        }
    }
}

fun phoneBattery(context: Context): Int {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    return if (level >= 0 && scale > 0) level * 100 / scale else 80
}
