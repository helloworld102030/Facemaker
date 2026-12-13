package com.kai.facemaker

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.wear.watchfacepush.WatchFacePushManagerFactory
import androidx.work.*
import com.google.android.gms.wearable.*
import com.kai.facemaker.shared.Sync
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class LayoutListenerService : WearableListenerService() {
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        if (dataEvents.any { it.type == DataEvent.TYPE_CHANGED && it.dataItem.uri.path == Sync.DESIGN }) {
            InstallDesign.schedule(this)
        }
    }
}

class InstallDesign(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    companion object {
        // Serialize updates. Each worker reads the latest durable DataItem when it starts.
        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork("design",
                ExistingWorkPolicy.APPEND_OR_REPLACE, OneTimeWorkRequestBuilder<InstallDesign>().build())
        }
    }

    private val prefs = applicationContext.getSharedPreferences("maker", Context.MODE_PRIVATE)
    private val client by lazy { Wearable.getDataClient(applicationContext) }

    private suspend fun status(rev: Long, message: String) {
        prefs.edit().putString(Sync.MESSAGE, message).apply()
        if (rev == 0L) return
        val request = PutDataMapRequest.create(Sync.STATUS)
        request.dataMap.putLong(Sync.REVISION, rev)
        request.dataMap.putString(Sync.MESSAGE, message)
        client.putDataItem(request.asPutDataRequest().setUrgent()).await()
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        var rev = 0L
        val apk = File(applicationContext.cacheDir, "incoming.apk")
        try {
            val buffer = client.getDataItems(Uri.parse("wear://*" + Sync.DESIGN)).await()
            val item = try {
                buffer.map { it.freeze() }.map { DataMapItem.fromDataItem(it).dataMap }
                    .maxByOrNull { it.getLong(Sync.REVISION) }
            } finally { buffer.release() }
            if (item == null) {
                status(0, "Open Face Maker on your phone and tap Send to watch.")
                return@withContext Result.success()
            }
            rev = item.getLong(Sync.REVISION)
            val manager = WatchFacePushManagerFactory.createWatchFacePushManager(applicationContext)
            val state = manager.listWatchFaces()
            val installed = state.installedWatchFaceDetails.firstOrNull { it.packageName == Sync.PACKAGE }
            if (installed == null || prefs.getLong("installed", 0L) != rev) {
                status(rev, "Installing Face Maker…")
                val asset = requireNotNull(item.getAsset(Sync.APK))
                val token = requireNotNull(item.getString(Sync.TOKEN))
                val response = client.getFdForAsset(asset).await()
                try {
                    requireNotNull(response.inputStream).use { input ->
                        apk.outputStream().use { input.copyTo(it) }
                    }
                } finally { response.release() }
                ParcelFileDescriptor.open(apk, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                    if (installed == null) {
                        check(state.remainingSlotCount > 0) { "No Face Maker slot available" }
                        manager.addWatchFace(fd, token)
                    } else {
                        manager.updateWatchFace(installed.slotId, fd, token)
                    }
                }
                prefs.edit().putLong("installed", rev).commit()
            }
            status(rev, "Installed. Select Face Maker in the watch face picker if needed.")
            Result.success()
        } catch (ex: CancellationException) {
            throw ex
        } catch (ex: Exception) {
            Log.e("FaceMaker", "Install failed", ex)
            val retry = runAttemptCount < 2
            val message = if (retry) "Waiting to retry installation…" else
                "Install failed. " + (ex.message ?: ex.javaClass.simpleName).take(150)
            runCatching { status(rev, message) }
            if (retry) Result.retry() else Result.failure()
        } finally {
            apk.delete()
        }
    }
}
