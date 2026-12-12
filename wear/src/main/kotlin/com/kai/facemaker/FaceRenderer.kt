package com.kai.facemaker

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Rect
import android.os.BatteryManager
import android.view.SurfaceHolder
import androidx.wear.watchface.CanvasType
import androidx.wear.watchface.DrawMode
import androidx.wear.watchface.Renderer
import androidx.wear.watchface.WatchState
import androidx.wear.watchface.style.CurrentUserStyleRepository
import com.kai.facemaker.shared.FaceDrawer
import java.time.ZonedDateTime

class FaceRenderer(
    private val context: Context,
    surfaceHolder: SurfaceHolder,
    currentUserStyleRepository: CurrentUserStyleRepository,
    watchState: WatchState
) : Renderer.CanvasRenderer2<FaceRenderer.Assets>(
    surfaceHolder,
    currentUserStyleRepository,
    watchState,
    CanvasType.HARDWARE,
    1000L, // redraw once a second while the screen is on
    clearWithBackgroundTintBeforeRenderingHighlightLayer = false
) {

    class Assets : Renderer.SharedAssets {
        override fun onDestroy() {}
    }

    private val drawer = FaceDrawer()
    private val layoutListener: () -> Unit = { invalidate() }
    private var batteryPercent = 100
    private var batteryReadAt = 0L

    init {
        LayoutStore.addListener(layoutListener)
    }

    override suspend fun createSharedAssets(): Assets = Assets()

    override fun render(
        canvas: Canvas,
        bounds: Rect,
        zonedDateTime: ZonedDateTime,
        sharedAssets: Assets
    ) {
        val ambient = renderParameters.drawMode == DrawMode.AMBIENT
        drawer.draw(
            canvas,
            bounds.width().toFloat(),
            bounds.height().toFloat(),
            LayoutStore.layout,
            zonedDateTime,
            readBattery(),
            ambient
        )
    }

    // Only used by the system's editor overlay, which this face doesn't have.
    override fun renderHighlightLayer(
        canvas: Canvas,
        bounds: Rect,
        zonedDateTime: ZonedDateTime,
        sharedAssets: Assets
    ) {
    }

    override fun onDestroy() {
        LayoutStore.removeListener(layoutListener)
        super.onDestroy()
    }

    private fun readBattery(): Int {
        val now = System.currentTimeMillis()
        if (now - batteryReadAt > 30_000L) {
            batteryReadAt = now
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent != null) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (level >= 0 && scale > 0) batteryPercent = level * 100 / scale
            }
        }
        return batteryPercent
    }
}
