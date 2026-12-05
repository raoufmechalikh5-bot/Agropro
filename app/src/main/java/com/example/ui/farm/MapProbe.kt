package com.example.ui.farm

import android.os.SystemClock
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.Style

private const val PROBE_STYLE = "https://tiles.openfreemap.org/styles/liberty"

private enum class Variant(val label: String) {
    PLAIN("A: AndroidView مباشرة"),
    CARD_SCROLL("B: داخل Card + verticalScroll"),
    TEXTURE("C: TextureView")
}

@Composable
fun MapProbeScreen() {
    var variant by remember { mutableStateOf(Variant.PLAIN) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(8.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Variant.values().forEach { v ->
                Button(onClick = { variant = v }, modifier = Modifier.padding(end = 6.dp)) {
                    Text(v.label.take(2))
                }
            }
        }
        Text(variant.label)
        androidx.compose.runtime.key(variant) {
            when (variant) {
                Variant.PLAIN -> ProbeMap(textureMode = false, Modifier.fillMaxWidth().height(480.dp))
                Variant.TEXTURE -> ProbeMap(textureMode = true, Modifier.fillMaxWidth().height(480.dp))
                Variant.CARD_SCROLL -> Column(Modifier.verticalScroll(rememberScrollState())) {
                    Card(Modifier.fillMaxWidth().height(480.dp)) {
                        ProbeMap(textureMode = false, Modifier.fillMaxSize())
                    }
                    Text("(محتوى تمرير)")
                }
            }
        }
    }
}

@Composable
private fun ProbeMap(textureMode: Boolean, modifier: Modifier) {
    val mapView = rememberManagedMapView(textureMode = textureMode)
    var status by remember { mutableStateOf("view created") }
    val t0 = remember { SystemClock.elapsedRealtime() }
    fun mark(msg: String) { status = "+${SystemClock.elapsedRealtime() - t0}ms $msg" }

    DisposableEffect(mapView) {
        fun findRender(v: View): View? {
            if (v is SurfaceView || v is TextureView) return v
            if (v is ViewGroup) for (i in 0 until v.childCount) findRender(v.getChildAt(i))?.let { return it }
            return null
        }
        val render = findRender(mapView)
        val holderCb = object : SurfaceHolder.Callback {
            override fun surfaceCreated(h: SurfaceHolder) = mark("SURFACE created")
            override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, hh: Int) = mark("surface ${w}x$hh")
            override fun surfaceDestroyed(h: SurfaceHolder) = mark("surface destroyed")
        }
        (render as? SurfaceView)?.holder?.addCallback(holderCb)
        mapView.getMapAsync { map ->
            mark("MAP READY")
            map.setStyle(Style.Builder().fromUri(PROBE_STYLE)) {
                mark("STYLE loaded")
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(36.75, 3.06), 9.0))
            }
        }
        onDispose { (render as? SurfaceView)?.holder?.removeCallback(holderCb) }
    }
    Column(modifier) {
        Text(status)
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxWidth().weight(1f))
    }
}
