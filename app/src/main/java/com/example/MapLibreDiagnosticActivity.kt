package com.example

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import okhttp3.OkHttpClient
import org.maplibre.android.module.http.HttpRequestUtil
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style

/**
 * Isolated native MapView diagnostic.
 * This deliberately does not touch SmartFarmScreen state, Room, farm boundaries,
 * or Sentinel analysis. It helps distinguish a MapView/Compose integration issue
 * from a renderer, style, or tile-service issue.
 */
class MapLibreDiagnosticActivity : Activity() {
    private lateinit var mapView: MapView
    private lateinit var status: TextView
    private var map: MapLibreMap? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val esriStyle = """{
      "version": 8,
      "name": "AgroPro Esri Diagnostic",
      "sources": {
        "esri-imagery": {
          "type": "raster",
          "tiles": ["https://services.arcgisonline.com/arcgis/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"],
          "tileSize": 256,
          "attribution": "Imagery © Esri, Maxar, Earthstar Geographics, and the GIS User Community"
        }
      },
      "layers": [
        {"id":"diagnostic-background","type":"background","paint":{"background-color":"#24352B"}},
        {"id":"diagnostic-imagery","type":"raster","source":"esri-imagery"}
      ]
    }"""

    private val requestClient by lazy {
        OkHttpClient.Builder().addInterceptor { chain ->
            val original = chain.request()
            val host = original.url.host
            val isEsri = host == "services.arcgisonline.com"
            val isOpenFreeMap = host == "tiles.openfreemap.org"
            val request = if (isEsri || isOpenFreeMap) {
                original.newBuilder()
                    .header("User-Agent", "AgroPro Android/1.0 (com.aistudio.applet.zhvnnf)")
                    .build()
            } else original
            val response = chain.proceed(request)
            if (isEsri || isOpenFreeMap) {
                val provider = if (isEsri) "Esri" else "OpenFreeMap"
                val resource = when {
                    original.url.encodedPath.contains("/styles/") -> "style"
                    original.url.encodedPath.endsWith(".pbf") -> "vector tiles"
                    else -> "map resources"
                }
                mainHandler.post {
                    status.text = "$provider $resource: HTTP ${response.code}" +
                        if (response.isSuccessful) " — استجابة ناجحة" else " — فشل الطلب"
                }
            }
            response
        }.build()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply {
            text = "جارٍ إنشاء MapView الأصلي..."
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(18, 14, 18, 14)
            setBackgroundColor(0xDD17231D.toInt())
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(245, 247, 244))
        }
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(8, 8, 8, 8)
        }
        val esriButton = Button(this).apply {
            text = "صور Esri"
            setOnClickListener { loadEsriStyle() }
        }
        val vectorButton = Button(this).apply {
            text = "خريطة الطرق"
            setOnClickListener { loadOpenFreeMapStyle() }
        }
        val closeButton = Button(this).apply {
            text = "عودة"
            setOnClickListener { finish() }
        }
        controls.addView(esriButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        controls.addView(vectorButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        controls.addView(closeButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f))
        root.addView(controls)

        val mapContainer = FrameLayout(this)
        root.addView(
            mapContainer,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )
        mapContainer.addView(
            status,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM)
        )
        setContentView(root)

        // Configure requests before creating MapView; MapLibre itself is initialized in MainActivity.
        HttpRequestUtil.setOkHttpClient(requestClient)
        mapView = MapView(this)
        mapContainer.addView(
            mapView,
            0,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        mapView.onCreate(savedInstanceState)
        status.text = "تم إنشاء MapView الأصلي؛ نطلب كائن الخريطة..."
        mapView.addOnDidFailLoadingMapListener { error ->
            status.text = "فشل تحميل الخريطة: ${error.take(180)}"
        }
        mapView.addOnDidFinishLoadingStyleListener {
            status.text = "اكتمل تحميل نمط الخريطة. إذا ظهرت الخلفية/الخريطة فمحرك العرض يعمل."
        }
        mapView.getMapAsync { loadedMap ->
            map = loadedMap
            loadedMap.uiSettings.isLogoEnabled = true
            loadedMap.cameraPosition = CameraPosition.Builder()
                .target(LatLng(28.0, 2.6))
                .zoom(4.2)
                .build()
            status.text = "وصل getMapAsync بنجاح؛ جارٍ تحميل صور Esri..."
            loadEsriStyle()
        }
    }

    private fun loadEsriStyle() {
        val currentMap = map ?: run {
            status.text = "ننتظر getMapAsync قبل تحميل النمط..."
            return
        }
        status.text = "جارٍ تحميل نمط صور Esri..."
        currentMap.setStyle(Style.Builder().fromJson(esriStyle)) {
            status.text = "تم تحميل نمط Esri؛ ننتظر استجابات صور الأقمار الصناعية..."
        }
    }

    private fun loadOpenFreeMapStyle() {
        val currentMap = map ?: run {
            status.text = "ننتظر getMapAsync قبل تحميل النمط..."
            return
        }
        status.text = "جارٍ تحميل خريطة الطرق OpenFreeMap Liberty..."
        try {
            currentMap.setStyle(
                Style.Builder().fromUri("https://tiles.openfreemap.org/styles/liberty")
            ) {
                status.text = "تم تحميل نمط Liberty؛ ننتظر بيانات الطرق والأماكن..."
            }
        } catch (error: Exception) {
            status.text = "تعذر تحميل نمط Liberty: ${error.message?.take(140)}"
        }
    }

    override fun onStart() { super.onStart(); if (::mapView.isInitialized) mapView.onStart() }
    override fun onResume() { super.onResume(); if (::mapView.isInitialized) mapView.onResume() }
    override fun onPause() { if (::mapView.isInitialized) mapView.onPause(); super.onPause() }
    override fun onStop() { if (::mapView.isInitialized) mapView.onStop(); super.onStop() }
    override fun onLowMemory() { super.onLowMemory(); if (::mapView.isInitialized) mapView.onLowMemory() }
    override fun onSaveInstanceState(outState: Bundle) {
        if (::mapView.isInitialized) mapView.onSaveInstanceState(outState)
        super.onSaveInstanceState(outState)
    }
    override fun onDestroy() {
        if (::mapView.isInitialized) mapView.onDestroy()
        super.onDestroy()
    }
}
