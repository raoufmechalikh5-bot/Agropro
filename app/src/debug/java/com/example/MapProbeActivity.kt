package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.ui.farm.MapProbeScreen
import org.maplibre.android.MapLibre
import org.maplibre.android.RenderingEngine
import org.maplibre.android.WellKnownTileServer

/** Debug-only: adb shell am start -n com.aistudio.applet.zhvnnf/com.example.MapProbeActivity */
class MapProbeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MapLibre.getInstance(applicationContext, null, WellKnownTileServer.MapLibre, RenderingEngine.Type.OPENGL)
        setContent { MapProbeScreen() }
    }
}
