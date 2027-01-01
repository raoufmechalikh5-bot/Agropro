package com.example.ui.farm

import android.Manifest
import android.content.Context
import android.location.Geocoder
import android.location.LocationManager
import android.location.Location
import android.location.LocationListener
import android.os.Build
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import java.net.URL
import java.net.HttpURLConnection
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import org.maplibre.android.style.sources.TileSet
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.layers.PropertyFactory.visibility
import org.maplibre.android.style.layers.PropertyFactory.rasterOpacity
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import com.example.data.local.FarmEntity
import com.example.data.local.FarmNdviDao
import com.example.data.local.FarmNdviPointEntity
import com.example.data.local.SmartFarmDao
import com.example.R
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.maplibre.android.module.http.HttpRequestUtil
import okhttp3.OkHttpClient
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.fillColor
import org.maplibre.android.style.layers.PropertyFactory.fillOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon

private const val FARM_OPENFREEMAP_STYLE_URI = "https://tiles.openfreemap.org/styles/liberty"
private const val FARM_ESRI_SOURCE = "agropro-esri-imagery"
private const val FARM_ESRI_LAYER = "agropro-esri-imagery-base"
private const val FARM_BOUNDARY_SOURCE = "farm-boundary-source"
private const val FARM_SATELLITE_SOURCE = "farm-satellite-source"
private const val FARM_SATELLITE_LAYER = "farm-satellite-layer"
private const val FARM_NDVI_SOURCE = "farm-ndvi-source"
private const val FARM_NDVI_LAYER = "farm-ndvi-layer"
private const val FARM_NDMI_SOURCE = "farm-ndmi-source"
private const val FARM_NDMI_LAYER = "farm-ndmi-layer"

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SmartFarmScreen(farmDao: SmartFarmDao, farmNdviDao: FarmNdviDao) {
    val context = LocalContext.current
    val savedFarms = farmDao.getAllFarms().collectAsState(initial = emptyList()).value
    val scope = rememberCoroutineScope()
    val smartFarmScrollState = rememberScrollState()
    val selectedFarmSection = remember { mutableStateOf("map") }
    val farmName = remember { mutableStateOf("") }
    val placeQuery = remember { mutableStateOf("") }
    val mapSearchStatus = remember { mutableStateOf("") }
    val farmCropName = remember { mutableStateOf("") }
    val editingFarmId = remember { mutableStateOf<Long?>(null) }
    val ndviHistoryFlow = remember(editingFarmId.value) { farmNdviDao.observe(editingFarmId.value ?: -1L) }
    val ndviHistory = ndviHistoryFlow.collectAsState(initial = emptyList()).value
    val boundarySource = remember { mutableStateOf("رسم على الخريطة") }
    val selectedBaseMap = remember { mutableStateOf("map") }
    val selectedMapLayer = remember { mutableStateOf("none") }
    val rgbLayerState = remember { mutableStateOf<RasterLayer?>(null) }
    val ndviLayerState = remember { mutableStateOf<RasterLayer?>(null) }
    val ndmiLayerState = remember { mutableStateOf<RasterLayer?>(null) }
    val ndviMean = remember { mutableStateOf<Double?>(null) }
    val ndviZones = remember { mutableStateOf<NdviZones?>(null) }
    val sentinelLayerOpacity = remember { mutableStateOf(0.85f) }
    val isBuildingNdviSeries = remember { mutableStateOf(false) }
    val ndviSeriesStatus = remember { mutableStateOf("") }
    val ndmiMean = remember { mutableStateOf<Double?>(null) }
    val ndviStats = remember { mutableStateOf<SentinelIndexStats?>(null) }
    val ndmiStats = remember { mutableStateOf<SentinelIndexStats?>(null) }
    val previousScene = remember { mutableStateOf<SentinelSceneMetadata?>(null) }
    val previousNdviMean = remember { mutableStateOf<Double?>(null) }
    val previousNdmiMean = remember { mutableStateOf<Double?>(null) }
    val comparisonStatus = remember { mutableStateOf("") }
    val ndviStatus = remember { mutableStateOf("") }
    val ndmiStatus = remember { mutableStateOf("") }
    val sentinelStatus = remember { mutableStateOf(context.getString(R.string.sentinel_initial_status)) }
    val sentinelMetadata = remember { mutableStateOf<SentinelSceneMetadata?>(null) }
    val isSearchingSentinel = remember { mutableStateOf(false) }
    val sentinelRequestId = remember { mutableStateOf(0) }
    val sentinelTileReceived = remember { mutableStateOf(false) }
    val mapState = remember { mutableStateOf<MapLibreMap?>(null) }
    val pendingCameraTarget = remember { mutableStateOf<LatLng?>(null) }
    val mapLoadError = remember { mutableStateOf("") }
    val mapTileStatus = remember { mutableStateOf(context.getString(R.string.map_tile_loading)) }
    val esriLayerState = remember { mutableStateOf<RasterLayer?>(null) }
    val mapHttpClient = remember {
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val original = chain.request()
                val host = original.url.host
                val isEsri = host == "services.arcgisonline.com"
                val isOpenFreeMap = host == "tiles.openfreemap.org"
                val isPlanetaryComputer = host == "planetarycomputer.microsoft.com"
                val request = if (isEsri || isOpenFreeMap || isPlanetaryComputer) {
                    original.newBuilder()
                        .header("User-Agent", "AgroPro Android/1.0 (com.aistudio.applet.zhvnnf)")
                        .build()
                } else original
                val response = chain.proceed(request)
                if (isEsri || isOpenFreeMap || isPlanetaryComputer) {
                    val provider = when {
                        isEsri -> "Esri"
                        isOpenFreeMap -> "OpenFreeMap"
                        else -> "Sentinel/Planetary Computer"
                    }
                    val resource = when {
                        original.url.encodedPath.contains("/styles/") -> "style"
                        original.url.encodedPath.endsWith(".pbf") -> "vector tiles"
                        original.url.encodedPath.contains("/item/tiles/") -> "Sentinel raster tile"
                        else -> "map resources"
                    }
                    if (!response.isSuccessful) {
                        val message = "$provider $resource failed: HTTP ${response.code}, path=${original.url.encodedPath}"
                        if (isPlanetaryComputer && response.code == 404) {
                            // Tiles outside an individual scene footprint can legitimately be empty.
                            android.util.Log.w("SmartFarmMap", message)
                        } else {
                            android.util.Log.e("SmartFarmMap", message)
                            Handler(Looper.getMainLooper()).post {
                                if (isPlanetaryComputer && original.url.encodedPath.contains("/item/tiles/")) {
                                    sentinelStatus.value = context.getString(R.string.sentinel_tile_http_error, response.code)
                                } else {
                                    mapTileStatus.value = context.getString(R.string.map_resource_http_error, provider, resource, response.code)
                                    mapLoadError.value = context.getString(R.string.map_provider_http_error, provider, response.code)
                                }
                            }
                        }
                    } else if (isPlanetaryComputer &&
                        original.url.encodedPath.contains("/item/tiles/")) {
                        val contentType = response.header("Content-Type").orEmpty()
                        if (contentType.startsWith("image/")) {
                            Handler(Looper.getMainLooper()).post {
                                if (!sentinelTileReceived.value) {
                                    sentinelTileReceived.value = true
                                    sentinelStatus.value = context.getString(R.string.sentinel_tiles_received)
                                }
                            }
                        }
                    } else if (isOpenFreeMap && original.url.encodedPath.contains("/styles/")) {
                        Handler(Looper.getMainLooper()).post {
                            mapTileStatus.value = context.getString(R.string.map_style_loaded)
                        }
                    }
                }
                response
            }
            .build()
    }
    // One MapView per composition, created outside AndroidView.factory and driven by
    // a single lifecycle observer (see FarmMapView.kt).
    val mapView = rememberManagedMapView(
        beforeCreate = { HttpRequestUtil.setOkHttpClient(mapHttpClient) }
    )
    val boundaryPoints = remember { mutableStateListOf<LatLng>() }
    val isDrawing = remember { mutableStateOf(true) }
    val importStatus = remember { mutableStateOf(context.getString(R.string.import_boundary_prompt)) }
    val clearSentinelAnalysis = {
        sentinelRequestId.value += 1
        isSearchingSentinel.value = false
        isBuildingNdviSeries.value = false
        sentinelTileReceived.value = false
        rgbLayerState.value?.setProperties(visibility("none"))
        ndviLayerState.value?.setProperties(visibility("none"))
        ndmiLayerState.value?.setProperties(visibility("none"))
        selectedMapLayer.value = "none"
        sentinelMetadata.value = null
        ndviMean.value = null
        ndviZones.value = null
        ndmiMean.value = null
        ndviStats.value = null
        ndmiStats.value = null
        previousScene.value = null
        previousNdviMean.value = null
        previousNdmiMean.value = null
        ndviStatus.value = ""
        ndmiStatus.value = ""
        comparisonStatus.value = ""
        sentinelStatus.value = context.getString(R.string.sentinel_farm_changed)
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            try {
                val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val provider = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                    .firstOrNull { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
                if (provider == null) {
                    mapSearchStatus.value = "فعّل خدمات الموقع (GPS) في الهاتف ثم أعد المحاولة."
                } else {
                    fun moveToLocation(location: Location?) {
                        if (location == null) {
                            val cached = manager.getProviders(true)
                                .mapNotNull { name -> runCatching { manager.getLastKnownLocation(name) }.getOrNull() }
                                .maxByOrNull { it.time }
                            if (cached != null) {
                                val target = LatLng(cached.latitude, cached.longitude)
                                val map = mapState.value
                                if (map != null) {
                                    map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, 14.0))
                                } else {
                                    pendingCameraTarget.value = target
                                }
                                mapSearchStatus.value = "استخدمنا آخر موقع متاح؛ تعذر الحصول على تحديث جديد."
                            } else {
                                mapSearchStatus.value = "لم يصل موقع من الهاتف. تأكد من تشغيل GPS والاتصال، ثم حاول مجدداً."
                            }
                            return
                        }
                        val target = LatLng(location.latitude, location.longitude)
                        val map = mapState.value
                        if (map == null) {
                            pendingCameraTarget.value = target
                            mapSearchStatus.value = "تم تحديد موقعك؛ سننتقل إليه فور جاهزية الخريطة."
                        } else {
                            map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, 14.0))
                            mapSearchStatus.value = "تم تحديد موقعك الحالي والانتقال إليه."
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        manager.getCurrentLocation(provider, null, context.mainExecutor) { location ->
                            moveToLocation(location)
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        manager.requestSingleUpdate(
                            provider,
                            object : LocationListener {
                                override fun onLocationChanged(location: Location) {
                                    manager.removeUpdates(this)
                                    moveToLocation(location)
                                }
                                override fun onProviderEnabled(providerName: String) = Unit
                                override fun onProviderDisabled(providerName: String) = Unit
                                @Deprecated("Deprecated in Android")
                                override fun onStatusChanged(providerName: String?, status: Int, extras: Bundle?) = Unit
                            },
                            Looper.getMainLooper()
                        )
                    }
                }
            } catch (_: SecurityException) {
                mapSearchStatus.value = "لم يُسمح بالوصول إلى الموقع. تحقق من أذونات التطبيق."
            } catch (_: Exception) {
                mapSearchStatus.value = "تعذر تحديد الموقع حالياً. تحقق من تشغيل GPS."
            }
        } else {
            mapSearchStatus.value = "يلزم السماح بإذن الموقع لاستخدام هذه الخاصية."
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IllegalStateException(context.getString(R.string.farm_file_open_failed))
                val imported = parseFarmBoundaryFile(content, uri.lastPathSegment.orEmpty())
                if (imported.size < 3) throw IllegalArgumentException("الملف لا يحتوي على حدود أرض صالحة")
                clearSentinelAnalysis()
                boundaryPoints.clear()
                boundaryPoints.addAll(imported)
                updateFarmBoundary(mapState.value, imported)
                mapState.value?.let { map ->
                    val boundsBuilder = org.maplibre.android.geometry.LatLngBounds.Builder()
                    imported.forEach { boundsBuilder.include(it) }
                    map.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 48))
                }
                isDrawing.value = false
                boundarySource.value = "استيراد KML / GeoJSON"
                importStatus.value = "تم استيراد ${imported.size} نقطة من الملف بنجاح"
            } catch (error: Exception) {
                importStatus.value = error.message ?: "تعذر قراءة ملف الحدود"
            }
        }
    }

    DisposableEffect(mapView) {
        // Registered once per MapView. MapView clears pending callbacks in onDestroy(),
        // which FarmMapView's lifecycle effect calls on dispose.
        mapView.apply {
            mapTileStatus.value = context.getString(R.string.map_view_created)
            android.util.Log.i("SmartFarmMap", "MapView created; renderer=" + org.maplibre.android.RenderingEngine.getCurrentType())
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    android.view.MotionEvent.ACTION_DOWN,
                    android.view.MotionEvent.ACTION_MOVE ->
                        view.parent?.requestDisallowInterceptTouchEvent(true)
                    android.view.MotionEvent.ACTION_UP,
                    android.view.MotionEvent.ACTION_CANCEL ->
                        view.parent?.requestDisallowInterceptTouchEvent(false)
                }
                false
            }
            mapTileStatus.value = context.getString(R.string.map_view_waiting)
            addOnDidFailLoadingMapListener { errorMessage ->
                mapLoadError.value = errorMessage
                mapTileStatus.value = context.getString(R.string.map_load_failed, errorMessage.take(100))
                android.util.Log.e("SmartFarmMap", "MapLibre loading failed: $errorMessage")
            }
            addOnDidFinishLoadingStyleListener {
                mapLoadError.value = ""
                mapTileStatus.value = context.getString(R.string.map_style_waiting_tiles)
                pendingCameraTarget.value?.let { target ->
                    mapState.value?.animateCamera(CameraUpdateFactory.newLatLngZoom(target, 14.0))
                    pendingCameraTarget.value = null
                    mapSearchStatus.value = context.getString(R.string.map_location_moved)
                }
                android.util.Log.i("SmartFarmMap", "OpenFreeMap style finished loading")
            }
            getMapAsync { map ->
                android.util.Log.i("SmartFarmMap", "getMapAsync callback received")
                mapTileStatus.value = context.getString(R.string.map_object_loading_style)
                mapState.value = map
                map.setMaxZoomPreference(19.0)
                map.uiSettings.isLogoEnabled = false
                try {
                    map.setStyle(Style.Builder().fromUri(FARM_OPENFREEMAP_STYLE_URI)) { style ->
                        mapLoadError.value = ""
                        mapTileStatus.value = context.getString(R.string.map_roads_ready)
                        val esriTiles = TileSet(
                            "2.0.0",
                            "https://services.arcgisonline.com/arcgis/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"
                        ).apply {
                            attribution = "Imagery © Esri, Maxar, Earthstar Geographics, and the GIS User Community"
                            minZoom = 0f
                            maxZoom = 17f
                        }
                        style.addSource(RasterSource(FARM_ESRI_SOURCE, esriTiles, 256))
                        val esriLayer = RasterLayer(FARM_ESRI_LAYER, FARM_ESRI_SOURCE)
                            .withProperties(visibility("none"))
                        addRasterLayerBelowLabels(style, esriLayer)
                        esriLayerState.value = esriLayer
                        val source = GeoJsonSource(
                            FARM_BOUNDARY_SOURCE,
                            FeatureCollection.fromFeatures(emptyList())
                        )
                        style.addSource(source)
                        style.addLayer(
                            FillLayer("farm-boundary-fill", FARM_BOUNDARY_SOURCE).withProperties(
                                fillColor("#43A047"),
                                fillOpacity(0.24f)
                            )
                        )
                        style.addLayer(
                            LineLayer("farm-boundary-line", FARM_BOUNDARY_SOURCE).withProperties(
                                lineColor("#1B5E20"),
                                lineWidth(3f)
                            )
                        )
                        style.addLayer(
                            CircleLayer("farm-boundary-points", FARM_BOUNDARY_SOURCE).withProperties(
                                circleColor("#1B5E20"),
                                circleRadius(6f),
                                circleStrokeColor("#FFFFFF"),
                                circleStrokeWidth(2f)
                            )
                        )
                        // Reapply saved/imported points after the asynchronous style is ready.
                        val restoredPoints = boundaryPoints.toList()
                        updateFarmBoundary(map, restoredPoints)
                        if (restoredPoints.size >= 3) {
                            val bounds = org.maplibre.android.geometry.LatLngBounds.Builder()
                            restoredPoints.forEach { bounds.include(it) }
                            map.moveCamera(
                                CameraUpdateFactory.newLatLngBounds(bounds.build(), 48)
                            )
                        } else {
                            map.cameraPosition = CameraPosition.Builder()
                                .target(LatLng(28.0, 2.6))
                                .zoom(4.2)
                                .build()
                        }
                        pendingCameraTarget.value?.let { target ->
                            map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, 14.0))
                            pendingCameraTarget.value = null
                            mapSearchStatus.value = "تم الانتقال إلى الموقع الذي حددته."
                        }
                        map.addOnMapClickListener { coordinate ->
                            if (isDrawing.value) {
                                clearSentinelAnalysis()
                                boundaryPoints.add(coordinate)
                                boundarySource.value = "رسم على الخريطة"
                                updateFarmBoundary(map, boundaryPoints.toList())
                                true
                            } else {
                                false
                            }
                        }
                    }
                } catch (error: Exception) {
                    mapLoadError.value = error.message ?: context.getString(R.string.map_style_init_error)
                    mapTileStatus.value = context.getString(R.string.map_style_setup_error, (error.message ?: context.getString(R.string.generic_unknown_error)).take(100))
                    android.util.Log.e("SmartFarmMap", "Map style initialization failed", error)
                }
            }
            android.util.Log.i("SmartFarmMap", "getMapAsync request registered")
        }
        onDispose { mapState.value = null }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(smartFarmScrollState)
            .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF075B36),
            shape = RoundedCornerShape(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 17.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("مزرعتي الذكية", style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Text("AgroPro · إدارة وتحليل الأراضي", style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFB9E86A))
                }
                Icon(Icons.Default.Eco, contentDescription = null, tint = Color(0xFF9BDB42),
                    modifier = Modifier.size(46.dp))
            }
        }

        val mapTabSelected = selectedFarmSection.value == "map"
        val analysisTabSelected = selectedFarmSection.value == "analysis"
        val farmsTabSelected = selectedFarmSection.value == "farms"
        val mapTabWeight = animateFloatAsState(if (mapTabSelected) 1.65f else 0.85f, spring(dampingRatio = 0.82f, stiffness = 420f), label = "farm_map_tab_width")
        val analysisTabWeight = animateFloatAsState(if (analysisTabSelected) 1.65f else 0.85f, spring(dampingRatio = 0.82f, stiffness = 420f), label = "farm_analysis_tab_width")
        val farmsTabWeight = animateFloatAsState(if (farmsTabSelected) 1.65f else 0.85f, spring(dampingRatio = 0.82f, stiffness = 420f), label = "farm_farms_tab_width")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf("map" to "الخريطة", "analysis" to "التحليل", "farms" to "المزارع").forEach { (tab, label) ->
                val selected = selectedFarmSection.value == tab
                val tabIcon = when (tab) {
                    "map" -> Icons.Default.Map
                    "analysis" -> Icons.Default.Eco
                    else -> Icons.Default.FileOpen
                }
                val tabWeight = when (tab) {
                    "map" -> mapTabWeight.value
                    "analysis" -> analysisTabWeight.value
                    else -> farmsTabWeight.value
                }
                Surface(
                    modifier = Modifier.weight(tabWeight).height(62.dp).clip(RoundedCornerShape(20.dp))
                        .clickable { selectedFarmSection.value = tab },
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            tabIcon,
                            contentDescription = label,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(23.dp)
                        )
                        AnimatedVisibility(
                            visible = selected,
                            enter = fadeIn(spring()) + expandHorizontally(spring()),
                            exit = fadeOut(spring()) + shrinkHorizontally(spring())
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(start = 7.dp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (selectedFarmSection.value == "map") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("map" to "خريطة عادية", "satellite" to "صور الأقمار الصناعية").forEach { (mode, label) ->
                Surface(
                    modifier = Modifier.weight(1f).height(46.dp).clickable {
                        selectedBaseMap.value = mode
                        esriLayerState.value?.setProperties(visibility(if (mode == "satellite") "visible" else "none"))
                        rgbLayerState.value?.setProperties(visibility("none"))
                        ndviLayerState.value?.setProperties(visibility("none"))
                        ndmiLayerState.value?.setProperties(visibility("none"))
                    },
                    color = if (selectedBaseMap.value == mode) Color(0xFFDDF2E3) else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 1.dp
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                            color = if (selectedBaseMap.value == mode) Color(0xFF08763D) else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ndmi" to "NDMI\nرطوبة الغطاء", "ndvi" to "NDVI\nصحة النبات", "rgb" to "RGB\nصورة طبيعية").forEach { (mode, label) ->
                Surface(
                    modifier = Modifier.weight(1f).height(58.dp).clickable {
                        selectedMapLayer.value = mode
                        rgbLayerState.value?.setProperties(visibility(if (mode == "rgb") "visible" else "none"))
                        ndviLayerState.value?.setProperties(visibility(if (mode == "ndvi") "visible" else "none"))
                        ndmiLayerState.value?.setProperties(visibility(if (mode == "ndmi") "visible" else "none"))
                    },
                    color = when {
                        selectedMapLayer.value != mode -> MaterialTheme.colorScheme.surface
                        mode == "ndmi" -> Color(0xFF1266C5)
                        mode == "ndvi" -> Color(0xFF269B43)
                        else -> Color(0xFF294765)
                    },
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 1.dp
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                            color = if (selectedMapLayer.value == mode) Color.White else MaterialTheme.colorScheme.onSurface,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        }
        if (selectedMapLayer.value != "none") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.sentinel_layer_opacity), style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.weight(1f))
                    Text("${(sentinelLayerOpacity.value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                }
                Slider(
                    value = sentinelLayerOpacity.value,
                    onValueChange = { opacity ->
                        sentinelLayerOpacity.value = opacity
                        rgbLayerState.value?.setProperties(rasterOpacity(opacity))
                        ndviLayerState.value?.setProperties(rasterOpacity(opacity))
                        ndmiLayerState.value?.setProperties(rasterOpacity(opacity))
                    },
                    valueRange = 0.1f..1f
                )
            }
        }
        if (selectedMapLayer.value == "ndvi" || selectedMapLayer.value == "ndmi") {
            val isNdviLegend = selectedMapLayer.value == "ndvi"
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    stringResource(if (isNdviLegend) R.string.ndvi_legend_title else R.string.ndmi_legend_title),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(
                        Brush.horizontalGradient(
                            if (isNdviLegend) listOf(Color(0xFFD32F2F), Color(0xFFFFEB3B), Color(0xFF43A047))
                            else listOf(Color(0xFF795548), Color(0xFF90CAF9), Color(0xFF1565C0))
                        )
                    )
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("-1", style = MaterialTheme.typography.labelSmall)
                    Text("0", style = MaterialTheme.typography.labelSmall)
                    Text("1", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("خريطة المزرعة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("اختر الطبقة لعرضها", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(430.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { mapView },
                    update = { }
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = placeQuery.value,
                            onValueChange = { placeQuery.value = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            placeholder = { Text("ابحث باسم الولاية أو البلدية أو المنطقة") },
                            trailingIcon = {
                                IconButton(
                                    enabled = placeQuery.value.isNotBlank(),
                                    onClick = {
                                        val query = placeQuery.value.trim()
                                        scope.launch {
                                            mapSearchStatus.value = "جارٍ البحث عن المكان..."
                                            try {
                                                val result = withContext(Dispatchers.IO) {
                                                    @Suppress("DEPRECATION")
                                                    Geocoder(context, Locale.getDefault()).getFromLocationName(query, 1)
                                                }?.firstOrNull()
                                                if (result != null) {
                                                    val target = LatLng(result.latitude, result.longitude)
                                                    val map = mapState.value
                                                    if (map != null) {
                                                        map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, 14.0))
                                                    } else {
                                                        pendingCameraTarget.value = target
                                                    }
                                                    mapSearchStatus.value = if (map != null) {
                                                        "تم العثور على المكان. حدد زوايا أرضك مباشرة على الخريطة."
                                                    } else {
                                                        "تم العثور على المكان؛ سننتقل إليه عند جاهزية الخريطة."
                                                    }
                                                } else {
                                                    mapSearchStatus.value = "لم نعثر على المكان. جرّب اسم البلدية أو الولاية."
                                                }
                                            } catch (_: Exception) {
                                                mapSearchStatus.value = "تعذر البحث. تحقق من اتصال الإنترنت."
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = "بحث")
                                }
                            }
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            ) {
                                Icon(Icons.Default.MyLocation, contentDescription = "تحديد موقعي على الخريطة")
                            }
                        }
                    }
                    if (mapSearchStatus.value.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                mapSearchStatus.value,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }


                if (mapLoadError.value.isNotBlank()) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopCenter).padding(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "تعذر تحميل الخريطة: " + mapLoadError.value.take(180),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }



        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(mapTileStatus.value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    when (selectedMapLayer.value) {
                        "satellite" -> "Imagery © Esri, Maxar, Earthstar Geographics, and the GIS User Community"
                        "rgb", "ndvi", "ndmi" -> "Sentinel-2 · Copernicus/ESA · Microsoft Planetary Computer"
                        else -> "© OpenFreeMap · © OpenStreetMap contributors"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                        .size(width = 76.dp, height = 5.dp)
                        .background(Color(0xFFB9C5D2), RoundedCornerShape(50))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            farmName.value.ifBlank { "مزرعة جديدة" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF17231D)
                        )
                        Text(
                            (if (boundaryPoints.size >= 3)
                                "المساحة: " + String.format(java.util.Locale.US, "%.2f", calculateFarmAreaHectares(boundaryPoints.toList())) + " هكتار"
                            else "ارسم حدود الأرض لعرض مساحتها") +
                                (farmCropName.value.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF43534A)
                        )
                        Text(
                            sentinelMetadata.value?.let { "آخر صورة فضائية: ${it.acquiredAt}" } ?: "بيانات المزرعة والتحليل تظهر هنا",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF718078)
                        )
                    }
                    Icon(Icons.Default.Eco, contentDescription = null,
                        tint = Color(0xFF269B43), modifier = Modifier.size(38.dp))
                }
                if (ndviMean.value != null || ndmiMean.value != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple("متوسط NDVI", ndviMean.value, Color(0xFFE0F3D8)),
                            Triple("متوسط NDMI", ndmiMean.value, Color(0xFFDCEBFF))
                        ).forEach { metric ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = metric.third,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(metric.first, style = MaterialTheme.typography.labelMedium, color = Color(0xFF34443A))
                                    Text(
                                        metric.second?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "—",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF17231D)
                                    )
                                }
                            }
                        }
                    }
                }
                if (ndviMean.value != null || ndmiMean.value != null) {
                    Text(
                        buildFarmRecommendations(ndviMean.value, ndmiMean.value, farmCropName.value).first(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF183A29)
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "حدود الأرض",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when (boundaryPoints.size) {
                                0 -> "اضغط على الخريطة لإضافة زوايا أرضك"
                                1 -> "تم تحديد نقطة واحدة — أضف نقطتين على الأقل"
                                2 -> "أضف نقطة أخرى لإغلاق حدود الأرض"
                                else -> "تم تحديد ${boundaryPoints.size} نقاط"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (boundaryPoints.size >= 3) {
                            Text(
                                "المساحة التقريبية: " + String.format(java.util.Locale.US, "%.2f", calculateFarmAreaHectares(boundaryPoints.toList())) + " هكتار",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Eco,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "application/geo+json", "application/vnd.google-earth.kml+xml", "text/xml", "application/xml")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Text("استيراد حدود الأرض (KML / GeoJSON)", modifier = Modifier.padding(start = 8.dp))
                }
                Text(
                    text = importStatus.value,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { isDrawing.value = !isDrawing.value },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDrawing.value) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isDrawing.value) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text(if (isDrawing.value) "الرسم مفعّل" else "متابعة الرسم")
                    }
                    OutlinedButton(
                        onClick = {
                            if (boundaryPoints.isNotEmpty()) {
                                clearSentinelAnalysis()
                                boundaryPoints.removeAt(boundaryPoints.lastIndex)
                                updateFarmBoundary(mapState.value, boundaryPoints.toList())
                            }
                        },
                        enabled = boundaryPoints.isNotEmpty()
                    ) {
                        Icon(Icons.Default.Undo, contentDescription = "تراجع")
                    }
                    OutlinedButton(
                        onClick = {
                            clearSentinelAnalysis()
                            boundaryPoints.clear()
                            updateFarmBoundary(mapState.value, emptyList())
                            isDrawing.value = true
                            importStatus.value = "تم مسح الحدود. يمكنك البدء من جديد."
                        },
                        enabled = boundaryPoints.isNotEmpty()
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "مسح")
                    }
                }

                Text(
                    text = "حدد زوايا الأرض بالنقر على الخريطة، أو استورد ملف حدود جاهز بصيغة KML أو GeoJSON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        }

        if (selectedFarmSection.value == "analysis") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("بيانات القمر الصناعي Sentinel-2", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "ابحث عن أحدث مشهد يغطي حدود الأرض، مع تاريخ الالتقاط ونسبة الغيوم.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        if (boundaryPoints.size < 3) {
                            sentinelStatus.value = context.getString(R.string.sentinel_boundary_required)
                        } else {
                            scope.launch {
                                val requestId = sentinelRequestId.value
                                isSearchingSentinel.value = true
                                sentinelTileReceived.value = false
                                sentinelStatus.value = context.getString(R.string.sentinel_searching)
                                ndviStatus.value = ""
                                ndmiStatus.value = ""
                                ndviMean.value = null
                                ndviZones.value = null
                                ndmiMean.value = null
                                ndviStats.value = null
                                ndmiStats.value = null
                                previousScene.value = null
                                previousNdviMean.value = null
                                previousNdmiMean.value = null
                                comparisonStatus.value = context.getString(R.string.sentinel_previous_loading)
                                try {
                                    val result = searchLatestSentinelScene(boundaryPoints.toList(), context)
                                    if (sentinelRequestId.value != requestId) return@launch
                                    sentinelMetadata.value = result
                                    selectedMapLayer.value = "rgb"
                                    val layers = updateSentinelMapLayers(mapState.value, result, "rgb", sentinelLayerOpacity.value)
                                    if (sentinelRequestId.value != requestId) return@launch
                                    if (layers != null) {
                                        rgbLayerState.value = layers.first
                                        ndviLayerState.value = layers.second
                                        ndmiLayerState.value = layers.third
                                        sentinelStatus.value = context.getString(R.string.sentinel_scene_ready)
                                    } else {
                                        sentinelStatus.value = context.getString(R.string.sentinel_map_not_ready)
                                    }
                                    ndviStatus.value = context.getString(R.string.ndvi_mean_loading)
                                    try {
                                        val stats = calculateSentinelIndexStats(
                                            boundaryPoints.toList(),
                                            result.sceneId,
                                            "B04",
                                            "B08",
                                            "%28B08-B04%29%2F%28B08%2BB04%29",
                                            context
                                        )
                                        if (sentinelRequestId.value != requestId) return@launch
                                        ndviStats.value = stats
                                        ndviMean.value = stats.mean
                                        ndviZones.value = calculateNdviZones(boundaryPoints.toList(), result.sceneId)
                                        ndviStatus.value = context.getString(R.string.ndvi_mean_complete)
                                    } catch (analysisError: Exception) {
                                        if (sentinelRequestId.value == requestId) {
                                            ndviStatus.value = analysisError.message ?: "تعذر حساب متوسط NDVI."
                                        }
                                    }
                                    if (sentinelRequestId.value != requestId) return@launch
                                    ndmiStatus.value = context.getString(R.string.ndmi_mean_loading)
                                    try {
                                        val stats = calculateSentinelIndexStats(
                                            boundaryPoints.toList(),
                                            result.sceneId,
                                            "B8A",
                                            "B11",
                                            "%28B8A-B11%29%2F%28B8A%2BB11%29",
                                            context
                                        )
                                        if (sentinelRequestId.value != requestId) return@launch
                                        ndmiStats.value = stats
                                        ndmiMean.value = stats.mean
                                        ndmiStatus.value = context.getString(R.string.ndmi_mean_complete)
                                    } catch (analysisError: Exception) {
                                        if (sentinelRequestId.value == requestId) {
                                            ndmiStatus.value = analysisError.message ?: "تعذر حساب متوسط NDMI."
                                        }
                                    }
                                    if (sentinelRequestId.value != requestId) return@launch
                                    try {
                                        val previous = searchPreviousSentinelScene(boundaryPoints.toList(), result.sceneId, result.acquiredAt, context)
                                        if (sentinelRequestId.value != requestId) return@launch
                                        previousScene.value = previous
                                        val previousNdvi = calculateSentinelIndexStats(boundaryPoints.toList(), previous.sceneId, "B04", "B08", "%28B08-B04%29%2F%28B08%2BB04%29", context).mean
                                        if (sentinelRequestId.value != requestId) return@launch
                                        previousNdviMean.value = previousNdvi
                                        val previousNdmi = calculateSentinelIndexStats(boundaryPoints.toList(), previous.sceneId, "B8A", "B11", "%28B8A-B11%29%2F%28B8A%2BB11%29", context).mean
                                        if (sentinelRequestId.value != requestId) return@launch
                                        previousNdmiMean.value = previousNdmi
                                        comparisonStatus.value = context.getString(R.string.sentinel_comparison_complete)
                                    } catch (comparisonError: Exception) {
                                        if (sentinelRequestId.value == requestId) {
                                            previousScene.value = null
                                            previousNdviMean.value = null
                                            ndviZones.value = null
                                            previousNdmiMean.value = null
                                            comparisonStatus.value = comparisonError.message ?: "لا تتوفر صورة سابقة صالحة للمقارنة حالياً."
                                        }
                                    }
                                } catch (error: Exception) {
                                    if (sentinelRequestId.value == requestId) {
                                        sentinelStatus.value = error.message ?: context.getString(R.string.sentinel_fetch_failed)
                                    }
                                } finally {
                                    if (sentinelRequestId.value == requestId) {
                                        isSearchingSentinel.value = false
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSearchingSentinel.value
                ) {
                    Text(if (isSearchingSentinel.value) stringResource(R.string.sentinel_searching_short) else stringResource(R.string.sentinel_search_latest))
                }
                Text(sentinelStatus.value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                sentinelMetadata.value?.let { scene ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("آخر مشهد متاح", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("تاريخ الالتقاط: " + scene.acquiredAt, style = MaterialTheme.typography.bodyMedium)
                            Text("نسبة الغيوم في المشهد بالكامل (ليست داخل حدود المزرعة): " + (scene.cloudCover?.let { String.format(java.util.Locale.US, "%.1f%%", it) } ?: "غير متاحة"), style = MaterialTheme.typography.bodyMedium)
                            scene.farmCloudPercent?.let { farmCloud ->
                                Text(stringResource(R.string.farm_cloud_percent, farmCloud), style = MaterialTheme.typography.bodyMedium)
                                if (farmCloud > 15.0) {
                                    Text(
                                        stringResource(R.string.farm_cloud_warning),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            Text("القمر: " + scene.platform, style = MaterialTheme.typography.bodyMedium)
                            Text("معرّف المشهد: " + scene.sceneId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("دقة النطاقات الحمراء وNIR المستخدمة في NDVI: 10 أمتار/بكسل", style = MaterialTheme.typography.bodySmall)
                            ndviMean.value?.let { mean ->
                                val (statusRes, statusColor) = ndviStatusFor(mean)
                                Surface(
                                    color = statusColor.copy(alpha = 0.12f),
                                    contentColor = statusColor,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        stringResource(statusRes),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(stringResource(R.string.ndvi_interpretation_note), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "متوسط NDVI داخل حدود المزرعة: " + String.format(java.util.Locale.US, "%.3f", mean),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                ndviZones.value?.let { zones ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(50)),
                                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Box(Modifier.weight(zones.weakPercent.toFloat().coerceAtLeast(0.001f)).fillMaxSize().background(Color(0xFFE53935)))
                                        Box(Modifier.weight(zones.mediumPercent.toFloat().coerceAtLeast(0.001f)).fillMaxSize().background(Color(0xFFFFB300)))
                                        Box(Modifier.weight(zones.goodPercent.toFloat().coerceAtLeast(0.001f)).fillMaxSize().background(Color(0xFF43A047)))
                                    }
                                    Text(
                                        stringResource(R.string.ndvi_zones_summary, zones.weakPercent, zones.mediumPercent, zones.goodPercent),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                ndviStats.value?.let { stats ->
                                    Text(
                                        (if (stats.min != null && stats.max != null) {
                                            "النطاق داخل المزرعة: " + String.format(java.util.Locale.US, "%.3f", stats.min) +
                                                " إلى " + String.format(java.util.Locale.US, "%.3f", stats.max)
                                        } else "النطاق غير متاح") +
                                            (stats.validPercent?.let { " · صلاحية البيانات " + String.format(java.util.Locale.US, "%.1f%%", it) } ?: ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    stats.standardDeviation?.let {
                                        Text("تباين NDVI (الانحراف المعياري): " + String.format(java.util.Locale.US, "%.3f", it), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text(
                                    when {
                                        mean < 0.2 -> "قراءة أولية: غطاء نباتي منخفض أو مساحة مكشوفة في المشهد"
                                        mean < 0.45 -> "قراءة أولية: غطاء نباتي منخفض إلى متوسط"
                                        mean < 0.65 -> "قراءة أولية: غطاء نباتي متوسط إلى جيد"
                                        else -> "قراءة أولية: غطاء نباتي كثيف في المشهد"
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text("ألوان NDVI: الأحمر غطاء أقل · الأخضر غطاء أكثر", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            ndmiMean.value?.let { ndmiValue ->
                                Text(
                                    "متوسط NDMI لرطوبة الغطاء النباتي: " + String.format(java.util.Locale.US, "%.3f", ndmiValue),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("دقة نطاقات NDMI: 20 متراً/بكسل · " + ndmiStatus.value, style = MaterialTheme.typography.labelSmall)
                                ndmiStats.value?.let { stats ->
                                    Text(
                                        (if (stats.min != null && stats.max != null) {
                                            "النطاق داخل المزرعة: " + String.format(java.util.Locale.US, "%.3f", stats.min) +
                                                " إلى " + String.format(java.util.Locale.US, "%.3f", stats.max)
                                        } else "النطاق غير متاح") +
                                            (stats.validPercent?.let { " · صلاحية البيانات " + String.format(java.util.Locale.US, "%.1f%%", it) } ?: ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    stats.standardDeviation?.let {
                                        Text("تباين NDMI (الانحراف المعياري): " + String.format(java.util.Locale.US, "%.3f", it), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text("ألوان NDMI: الأحمر قيمة أقل · الأزرق قيمة أعلى", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (ndmiMean.value == null && ndmiStatus.value.isNotBlank()) {
                                Text(ndmiStatus.value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (ndviStats.value != null || ndmiStats.value != null) {
                                Text(
                                    "الدقة الأصلية للنطاقات 10–20 متراً حسب المؤشر؛ وقد تُخفّض خدمة الإحصاء كثافة العينة للمساحات الكبيرة (حد أقصى 1024 بكسل للبعد الأكبر).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (ndviStatus.value.isNotBlank()) {
                                Text(ndviStatus.value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (comparisonStatus.value.isNotBlank()) {
                                Text(comparisonStatus.value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            val previousSceneSnapshot = previousScene.value
                            val previousNdviSnapshot = previousNdviMean.value
                            val currentNdviSnapshot = ndviMean.value
                            if (previousSceneSnapshot != null && previousNdviSnapshot != null && currentNdviSnapshot != null) {
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                                Text("مقارنة مع صورة سابقة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("الصورة السابقة: " + previousSceneSnapshot.acquiredAt + " · غيوم " + (previousSceneSnapshot.cloudCover?.let { String.format(java.util.Locale.US, "%.1f%%", it) } ?: "غير متاحة") + (previousSceneSnapshot.farmCloudPercent?.let { " · " + context.getString(R.string.farm_cloud_percent, it) } ?: ""), style = MaterialTheme.typography.bodySmall)
                                val ndviDelta = currentNdviSnapshot - previousNdviSnapshot
                                Text("NDVI: " + String.format(java.util.Locale.US, "%.3f", previousNdviSnapshot) + " ← " + String.format(java.util.Locale.US, "%.3f", currentNdviSnapshot) + " (" + (if (ndviDelta >= 0) "+" else "") + String.format(java.util.Locale.US, "%.3f", ndviDelta) + ")", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                val previousNdmiSnapshot = previousNdmiMean.value
                                val currentNdmiSnapshot = ndmiMean.value
                                if (previousNdmiSnapshot != null && currentNdmiSnapshot != null) {
                                    val ndmiDelta = currentNdmiSnapshot - previousNdmiSnapshot
                                    Text("NDMI: " + String.format(java.util.Locale.US, "%.3f", previousNdmiSnapshot) + " ← " + String.format(java.util.Locale.US, "%.3f", currentNdmiSnapshot) + " (" + (if (ndmiDelta >= 0) "+" else "") + String.format(java.util.Locale.US, "%.3f", ndmiDelta) + ")", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                }
                                Text("المقارنة بين متوسطَي مشهدين فقط؛ اختلاف الموسم والغيوم ومرحلة نمو المحصول قد يؤثر في التغير.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (ndviMean.value != null || ndmiMean.value != null) {
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                                Text("توصيات أولية للمزرعة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                buildFarmRecommendations(ndviMean.value, ndmiMean.value, farmCropName.value).forEach { recommendation ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        Text(recommendation, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        "الصورة وطبقتا NDVI وNDMI مأخوذتان من المشهد نفسه. NDVI يصف الغطاء النباتي، وNDMI مؤشر تقريبي لرطوبة الغطاء النباتي لا رطوبة التربة؛ ولا يشخّص الأمراض. قد تؤثر الغيوم ونوع المحصول ومرحلته في القراءة.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(stringResource(R.string.ndvi_history_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(
                    onClick = {
                        val farmId = editingFarmId.value
                        val polygon = boundaryPoints.toList()
                        if (farmId == null || polygon.size < 3) {
                            ndviSeriesStatus.value = context.getString(R.string.ndvi_history_select_farm)
                        } else {
                            sentinelRequestId.value += 1
                            val requestId = sentinelRequestId.value
                            isBuildingNdviSeries.value = true
                            ndviSeriesStatus.value = context.getString(R.string.ndvi_history_loading)
                            scope.launch {
                                try {
                                    val series = buildNdviSeries(polygon, context)
                                    if (sentinelRequestId.value != requestId) return@launch
                                    farmNdviDao.upsertAll(
                                        series.map { (date, mean, cloud) ->
                                            FarmNdviPointEntity(
                                                farmId = farmId,
                                                sceneDate = date,
                                                ndviMean = mean,
                                                farmCloudPercent = cloud
                                            )
                                        }
                                    )
                                    ndviSeriesStatus.value = if (series.isEmpty()) {
                                        context.getString(R.string.ndvi_history_no_new_points)
                                    } else {
                                        context.getString(R.string.ndvi_history_saved, series.size)
                                    }
                                } catch (error: Exception) {
                                    if (sentinelRequestId.value == requestId) {
                                        ndviSeriesStatus.value = error.message ?: context.getString(R.string.ndvi_history_failed)
                                    }
                                } finally {
                                    if (sentinelRequestId.value == requestId) {
                                        isBuildingNdviSeries.value = false
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isBuildingNdviSeries.value && !isSearchingSentinel.value
                ) {
                    if (isBuildingNdviSeries.value) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.size(8.dp))
                    }
                    Text(stringResource(R.string.ndvi_history_update))
                }
                if (ndviSeriesStatus.value.isNotBlank()) {
                    Text(ndviSeriesStatus.value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                NdviTrendChart(ndviHistory)
            }
        }

        }

        if (selectedFarmSection.value == "farms") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("مزارعي المحفوظة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = farmName.value,
                    onValueChange = { farmName.value = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("اسم المزرعة") },
                    placeholder = { Text("مثال: مزرعة الزيتون") }
                )
                OutlinedTextField(
                    value = farmCropName.value,
                    onValueChange = { farmCropName.value = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("المحصول المزروع (اختياري)") },
                    placeholder = { Text("مثال: زيتون، قمح، بطاطا") }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                Button(
                    onClick = {
                        val name = farmName.value.trim()
                        if (name.isNotEmpty() && boundaryPoints.size >= 3 && !hasSelfIntersectingBoundary(boundaryPoints.toList()) && calculateFarmAreaHectares(boundaryPoints.toList()) > 0.0001) {
                            val encoded = JSONArray().apply {
                                boundaryPoints.forEach { point -> put(JSONArray().put(point.latitude).put(point.longitude)) }
                            }.toString()
                            scope.launch {
                                try {
                                    val editingId = editingFarmId.value
                                    if (editingId == null) {
                                        val newId = farmDao.insertFarm(FarmEntity(name = name, cropName = farmCropName.value.trim(), boundaryJson = encoded, boundarySource = boundarySource.value))
                                        editingFarmId.value = newId
                                        importStatus.value = "تم حفظ المزرعة. يمكنك الآن البحث عن صورها الفضائية."
                                    } else {
                                        val existing = savedFarms.firstOrNull { it.id == editingId }
                                            ?: throw IllegalStateException(context.getString(R.string.farm_update_target_missing))
                                        farmDao.updateFarm(existing.copy(name = name, cropName = farmCropName.value.trim(), boundaryJson = encoded, boundarySource = boundarySource.value, updatedAt = System.currentTimeMillis()))
                                        importStatus.value = "تم تحديث بيانات المزرعة"
                                    }
                                } catch (error: Exception) {
                                    importStatus.value = error.message?.takeIf { it.isNotBlank() }
                                        ?: "تعذر حفظ بيانات المزرعة. حاول مرة أخرى."
                                }
                            }
                        } else {
                            importStatus.value = when {
                                name.isEmpty() -> "أدخل اسم المزرعة"
                                boundaryPoints.size < 3 -> "حدد ثلاث نقاط على الأقل قبل الحفظ"
                                hasSelfIntersectingBoundary(boundaryPoints.toList()) -> "حدود الأرض تتقاطع مع نفسها. صحح ترتيب النقاط قبل الحفظ."
                                calculateFarmAreaHectares(boundaryPoints.toList()) <= 0.0001 -> "حدود الأرض لا تكوّن مساحة صالحة. أضف نقاطاً تحدد مساحة فعلية."
                                else -> "تعذر حفظ بيانات المزرعة"
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = farmName.value.trim().isNotEmpty() && boundaryPoints.size >= 3 && !hasSelfIntersectingBoundary(boundaryPoints.toList()) && calculateFarmAreaHectares(boundaryPoints.toList()) > 0.0001 && calculateFarmAreaHectares(boundaryPoints.toList()) > 0.0001
                ) {
                    Text(if (editingFarmId.value == null) "حفظ المزرعة" else "حفظ التعديلات")
                }
                OutlinedButton(
                    onClick = {
                        clearSentinelAnalysis()
                        editingFarmId.value = null
                        farmName.value = ""
                        farmCropName.value = ""
                        boundaryPoints.clear()
                        updateFarmBoundary(mapState.value, emptyList())
                        boundarySource.value = "رسم على الخريطة"
                        isDrawing.value = true
                        importStatus.value = "ابدأ تحديد مزرعة جديدة"
                    }
                ) {
                    Text("مزرعة جديدة")
                }
                }
                if (savedFarms.isEmpty()) {
                    Text("لم تحفظ أي مزرعة بعد", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    savedFarms.forEach { farm ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(farm.name, fontWeight = FontWeight.SemiBold)
                                if (farm.cropName.isNotBlank()) {
                                    Text("المحصول: ${farm.cropName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                val farmPoints = decodeFarmBoundary(farm.boundaryJson)
                                Text(
                                    String.format(java.util.Locale.US, "%.2f", calculateFarmAreaHectares(farmPoints)) + " هكتار · " + farmPoints.size + " نقطة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(farm.boundarySource, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = {
                                clearSentinelAnalysis()
                                val points = decodeFarmBoundary(farm.boundaryJson)
                                boundaryPoints.clear()
                                boundaryPoints.addAll(points)
                                boundarySource.value = farm.boundarySource
                                updateFarmBoundary(mapState.value, points)
                                mapState.value?.let { map ->
                                    if (points.isNotEmpty()) {
                                        val bounds = org.maplibre.android.geometry.LatLngBounds.Builder()
                                        points.forEach { bounds.include(it) }
                                        map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), 48))
                                    }
                                }
                                farmName.value = farm.name
                                farmCropName.value = farm.cropName
                                editingFarmId.value = farm.id
                                isDrawing.value = false
                                importStatus.value = "تم فتح ${farm.name} للتعديل"
                            }) { Text("فتح") }
                            OutlinedButton(onClick = {
                                scope.launch {
                                    try {
                                        farmDao.deleteFarm(farm.id)
                                        farmNdviDao.clear(farm.id)
                                        if (editingFarmId.value == farm.id) {
                                            clearSentinelAnalysis()
                                            editingFarmId.value = null
                                            farmName.value = ""
                                            farmCropName.value = ""
                                            boundaryPoints.clear()
                                            updateFarmBoundary(mapState.value, emptyList())
                                            boundarySource.value = "رسم على الخريطة"
                                            isDrawing.value = true
                                        }
                                        importStatus.value = "تم حذف المزرعة. يمكنك تحديد مزرعة جديدة."
                                    } catch (error: Exception) {
                                        importStatus.value = error.message?.takeIf { it.isNotBlank() }
                                            ?: "تعذر حذف المزرعة. حاول مرة أخرى."
                                    }
                                }
                            }) { Text("حذف") }
                        }
                    }
                }
            }
        }

        }

        Spacer(modifier = Modifier.height(2.dp))
    }
}

private fun hasSelfIntersectingBoundary(points: List<LatLng>): Boolean {
    if (points.size < 4) return false
    fun cross(a: LatLng, b: LatLng, c: LatLng): Double =
        (b.longitude - a.longitude) * (c.latitude - a.latitude) -
            (b.latitude - a.latitude) * (c.longitude - a.longitude)
    fun onSegment(a: LatLng, b: LatLng, p: LatLng): Boolean =
        p.longitude >= minOf(a.longitude, b.longitude) - 1e-10 &&
            p.longitude <= maxOf(a.longitude, b.longitude) + 1e-10 &&
            p.latitude >= minOf(a.latitude, b.latitude) - 1e-10 &&
            p.latitude <= maxOf(a.latitude, b.latitude) + 1e-10
    fun intersects(a: LatLng, b: LatLng, c: LatLng, d: LatLng): Boolean {
        val abC = cross(a, b, c)
        val abD = cross(a, b, d)
        val cdA = cross(c, d, a)
        val cdB = cross(c, d, b)
        if (((abC > 1e-10 && abD < -1e-10) || (abC < -1e-10 && abD > 1e-10)) &&
            ((cdA > 1e-10 && cdB < -1e-10) || (cdA < -1e-10 && cdB > 1e-10))) return true
        return (kotlin.math.abs(abC) <= 1e-10 && onSegment(a, b, c)) ||
            (kotlin.math.abs(abD) <= 1e-10 && onSegment(a, b, d)) ||
            (kotlin.math.abs(cdA) <= 1e-10 && onSegment(c, d, a)) ||
            (kotlin.math.abs(cdB) <= 1e-10 && onSegment(c, d, b))
    }
    for (i in points.indices) {
        val nextI = (i + 1) % points.size
        for (j in i + 1 until points.size) {
            val nextJ = (j + 1) % points.size
            if (i == j || nextI == j || nextJ == i) continue
            if (intersects(points[i], points[nextI], points[j], points[nextJ])) return true
        }
    }
    return false
}

private fun calculateFarmAreaHectares(points: List<LatLng>): Double {
    if (points.size < 3) return 0.0
    val radiusMeters = 6378137.0
    var sum = 0.0
    for (index in points.indices) {
        val current = points[index]
        val next = points[(index + 1) % points.size]
        val latitude1 = Math.toRadians(current.latitude)
        val latitude2 = Math.toRadians(next.latitude)
        val longitudeDelta = Math.toRadians(next.longitude - current.longitude)
        sum += longitudeDelta * (2.0 + kotlin.math.sin(latitude1) + kotlin.math.sin(latitude2))
    }
    val areaSquareMeters = kotlin.math.abs(sum * radiusMeters * radiusMeters / 2.0)
    return areaSquareMeters / 10000.0
}

private fun buildFarmRecommendations(ndvi: Double?, ndmi: Double?, cropName: String): List<String> {
    val recommendations = mutableListOf<String>()
    val cropLabel = cropName.trim().takeIf { it.isNotEmpty() }?.let { " لمحصول $it" }.orEmpty()
    if (ndvi != null) {
        when {
            ndvi < 0.2 -> recommendations.add("الغطاء النباتي$cropLabel منخفض في المشهد؛ راجع مرحلة النمو، وكثافة الزراعة، والمناطق المكشوفة ميدانياً.")
            ndvi < 0.45 -> recommendations.add("الغطاء النباتي$cropLabel منخفض إلى متوسط؛ قارن المناطق الأقل خضرة ببقية الحقل وافحصها ميدانياً.")
            ndvi < 0.65 -> recommendations.add("الغطاء النباتي$cropLabel متوسط إلى جيد؛ راقب تغير المؤشر في المشاهد القادمة.")
            else -> recommendations.add("المشهد يُظهر غطاءً نباتياً كثيفاً$cropLabel؛ استمر في المتابعة وقارن المؤشر حسب مرحلة النمو.")
        }
    }
    if (ndmi != null && ndmi < 0.1) {
        recommendations.add("مؤشر رطوبة الغطاء النباتي منخفض نسبياً؛ افحص رطوبة التربة وانتظام شبكة الري قبل إجراء أي تعديل في برنامج السقي.")
    } else if (ndmi != null && ndmi >= 0.1) {
        recommendations.add("مؤشر رطوبة الغطاء النباتي لا يظهر انخفاضاً واضحاً في متوسط الحقل؛ تابع المناطق المختلفة ولا تعتمد على المتوسط وحده.")
    }
    if (ndvi != null && ndmi != null && ndvi < 0.3 && ndmi < 0.1) {
        recommendations.add("اجمع بين فحص كثافة النباتات وفحص التربة في البقع الضعيفة؛ لا يمكن تحديد السبب من المؤشرات الفضائية وحدها.")
    }
    recommendations.add("أعد المقارنة مع صورة لاحقة من موسم النمو نفسه وبظروف غيوم مناسبة لرصد التغير، ولا تعتبر المؤشرات تشخيصاً للأمراض أو الآفات.")
    return recommendations
}

private data class SentinelSceneMetadata(
    val sceneId: String,
    val acquiredAt: String,
    val cloudCover: Double?,
    val platform: String,
    val rgbTileUrl: String,
    val ndviTileUrl: String,
    val ndmiTileUrl: String,
    val farmCloudPercent: Double? = null
)

private fun buildFarmPolygon(points: List<LatLng>): JSONObject {
    val ring = JSONArray()
    points.forEach { ring.put(JSONArray().put(it.longitude).put(it.latitude)) }
    val first = points.first()
    val last = points.last()
    if (first.latitude != last.latitude || first.longitude != last.longitude) {
        ring.put(JSONArray().put(first.longitude).put(first.latitude))
    }
    return JSONObject()
        .put("type", "Polygon")
        .put("coordinates", JSONArray().put(ring))
}

private suspend fun searchSentinelScenes(
    points: List<LatLng>,
    days: Int,
    context: Context
): List<SentinelSceneMetadata> = withContext(Dispatchers.IO) {
    require(points.size >= 3) { context.getString(R.string.farm_boundary_incomplete) }
    require(!hasSelfIntersectingBoundary(points)) { context.getString(R.string.farm_boundary_self_intersection) }
    val formatter = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }
    val now = System.currentTimeMillis()
    val start = now - days.coerceAtLeast(1).toLong() * 24L * 60L * 60L * 1000L
    val requestBody = JSONObject()
        .put("collections", JSONArray().put("sentinel-2-l2a"))
        .put("intersects", buildFarmPolygon(points))
        .put("datetime", formatter.format(start) + "/" + formatter.format(now))
        .put("query", JSONObject().put("eo:cloud_cover", JSONObject().put("lt", 80)))
        .put("sortby", JSONArray().put(JSONObject().put("field", "properties.datetime").put("direction", "desc")))
        .put("limit", 100)
    val connection = URL("https://planetarycomputer.microsoft.com/api/stac/v1/search").openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 20000
        connection.readTimeout = 45000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Accept", "application/geo+json, application/json")
        connection.setRequestProperty("User-Agent", "AgroPro-Android/1.0")
        connection.outputStream.use { it.write(requestBody.toString().toByteArray(Charsets.UTF_8)) }
        val responseCode = connection.responseCode
        val responseStream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
        val response = responseStream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (responseCode !in 200..299) {
            throw IllegalStateException(context.getString(R.string.sentinel_catalog_http_error, responseCode))
        }
        val features = JSONObject(response).optJSONArray("features") ?: JSONArray()
        (0 until features.length()).mapNotNull { index ->
            val feature = features.optJSONObject(index) ?: return@mapNotNull null
            val properties = feature.optJSONObject("properties") ?: return@mapNotNull null
            val assets = feature.optJSONObject("assets") ?: return@mapNotNull null
            if (!assets.has("visual") || !assets.has("B04") || !assets.has("B08") ||
                !assets.has("B8A") || !assets.has("B11") || !assets.has("SCL")) return@mapNotNull null
            val date = properties.optString("datetime").takeIf { it.isNotBlank() && it != "null" }
                ?: return@mapNotNull null
            val itemId = feature.optString("id", "")
            if (itemId.isBlank()) return@mapNotNull null
            val cloud = if (properties.has("eo:cloud_cover") && !properties.isNull("eo:cloud_cover")) {
                properties.optDouble("eo:cloud_cover", Double.NaN).takeIf { it.isFinite() }
            } else null
            val encodedItem = java.net.URLEncoder.encode(itemId, "UTF-8")
            val base = "https://planetarycomputer.microsoft.com/api/data/v1/item/tiles/WebMercatorQuad/{z}/{x}/{y}@1x?collection=sentinel-2-l2a&item=" + encodedItem
            SentinelSceneMetadata(
                sceneId = itemId,
                acquiredAt = date.take(10),
                cloudCover = cloud,
                platform = properties.optString("platform", "Sentinel-2"),
                rgbTileUrl = base + "&assets=visual&asset_bidx=visual%7C1%2C2%2C3&nodata=0&format=png",
                ndviTileUrl = base + "&assets=B04&assets=B08&expression=%28B08-B04%29%2F%28B08%2BB04%29&asset_as_band=true&rescale=-1%2C1&colormap_name=rdylgn&format=png",
                ndmiTileUrl = base + "&assets=B8A&assets=B11&expression=%28B8A-B11%29%2F%28B8A%2BB11%29&asset_as_band=true&rescale=-1%2C1&colormap_name=rdbu&format=png"
            )
        }.sortedByDescending { it.acquiredAt }
    } finally {
        connection.disconnect()
    }
}

private suspend fun searchLatestSentinelScene(
    points: List<LatLng>,
    context: Context
): SentinelSceneMetadata {
    val sorted = searchSentinelScenes(points, days = 180, context = context)
    if (sorted.isEmpty()) throw IllegalStateException(context.getString(R.string.sentinel_no_scenes_180_days))
    var best: SentinelSceneMetadata? = null
    var bestCloud = Double.MAX_VALUE
    for (candidate in sorted.take(8)) {
        val farmCloud = calculateFarmCloudPercent(points, candidate.sceneId) ?: continue
        val withCloud = candidate.copy(farmCloudPercent = farmCloud)
        if (farmCloud <= 15.0) {
            best = withCloud
            break
        }
        if (farmCloud < bestCloud) {
            best = withCloud
            bestCloud = farmCloud
        }
    }
    return best ?: sorted.firstOrNull()
        ?: throw IllegalStateException(context.getString(R.string.sentinel_no_suitable_scene))
}

private fun addRasterLayerBelowLabels(style: Style, layer: RasterLayer) {
    // Place imagery below the first line layer (roads/boundaries) so vector
    // road strokes and all later symbol labels remain visible above the raster.
    // Fall back to the first symbol layer for styles that contain no line layers.
    val anchorLayerId = style.layers.firstOrNull { it is LineLayer }?.id
        ?: style.layers.firstOrNull { it is SymbolLayer }?.id
    if (anchorLayerId != null) {
        style.addLayerBelow(layer, anchorLayerId)
    } else {
        style.addLayer(layer)
    }
}

private fun updateSentinelMapLayers(
    map: MapLibreMap?,
    scene: SentinelSceneMetadata,
    selectedMode: String,
    opacity: Float = 0.85f
): Triple<RasterLayer, RasterLayer, RasterLayer>? {
    val style = map?.style ?: return null
    listOf(FARM_SATELLITE_LAYER, FARM_NDVI_LAYER, FARM_NDMI_LAYER).forEach { layerId ->
        if (style.getLayer(layerId) != null) style.removeLayer(layerId)
    }
    listOf(FARM_SATELLITE_SOURCE, FARM_NDVI_SOURCE, FARM_NDMI_SOURCE).forEach { sourceId ->
        if (style.getSource(sourceId) != null) style.removeSource(sourceId)
    }

    val attribution = "Sentinel-2 © Copernicus / ESA · Microsoft Planetary Computer"
    val rgbTiles = TileSet("2.0.0", scene.rgbTileUrl).apply { this.attribution = attribution }
    val ndviTiles = TileSet("2.0.0", scene.ndviTileUrl).apply { this.attribution = attribution }
    val ndmiTiles = TileSet("2.0.0", scene.ndmiTileUrl).apply { this.attribution = attribution }
    style.addSource(RasterSource(FARM_SATELLITE_SOURCE, rgbTiles, 256))
    style.addSource(RasterSource(FARM_NDVI_SOURCE, ndviTiles, 256))
    style.addSource(RasterSource(FARM_NDMI_SOURCE, ndmiTiles, 256))

    val rgbLayer = RasterLayer(FARM_SATELLITE_LAYER, FARM_SATELLITE_SOURCE)
        .withProperties(visibility(if (selectedMode == "rgb") "visible" else "none"), rasterOpacity(opacity))
    val ndviLayer = RasterLayer(FARM_NDVI_LAYER, FARM_NDVI_SOURCE)
        .withProperties(visibility(if (selectedMode == "ndvi") "visible" else "none"), rasterOpacity(opacity))
    val ndmiLayer = RasterLayer(FARM_NDMI_LAYER, FARM_NDMI_SOURCE)
        .withProperties(visibility(if (selectedMode == "ndmi") "visible" else "none"), rasterOpacity(opacity))
    addRasterLayerBelowLabels(style, rgbLayer)
    addRasterLayerBelowLabels(style, ndviLayer)
    addRasterLayerBelowLabels(style, ndmiLayer)
    // Re-apply the stored opacity after insertion so refreshed layers keep the user's setting.
    rgbLayer.setProperties(rasterOpacity(opacity))
    ndviLayer.setProperties(rasterOpacity(opacity))
    ndmiLayer.setProperties(rasterOpacity(opacity))
    return Triple(rgbLayer, ndviLayer, ndmiLayer)
}

private data class SentinelIndexStats(
    val mean: Double,
    val min: Double?,
    val max: Double?,
    val standardDeviation: Double?,
    val validPercent: Double?
)

private fun postFarmStatistics(endpoint: String, points: List<LatLng>): JSONObject {
    val connection = URL(endpoint).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 20000
        connection.readTimeout = 60000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Accept", "application/json")
        val feature = JSONObject()
            .put("type", "Feature")
            .put("properties", JSONObject())
            .put("geometry", buildFarmPolygon(points))
        connection.outputStream.use { it.write(feature.toString().toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        return JSONObject(response).optJSONObject("properties")?.optJSONObject("statistics")
            ?: throw IllegalStateException("No statistics in response")
    } finally {
        connection.disconnect()
    }
}

/** Planetary Computer returns histogram as [counts, binEdges]; tolerate flat counts as well. */
private fun histogramCounts(histogram: JSONArray?): JSONArray? {
    if (histogram == null || histogram.length() == 0) return null
    val counts = histogram.optJSONArray(0)
    if (counts != null) return counts
    return histogram.takeIf { histogram.opt(0) is Number }
}

private fun firstHistogramCounts(statistics: JSONObject, preferredKey: String? = null): JSONArray? {
    preferredKey?.let { key ->
        val histogram = statistics.optJSONObject(key)?.optJSONArray("histogram")
        histogramCounts(histogram)?.let { return it }
    }
    val candidates = mutableListOf<Pair<String, JSONArray>>()
    val keys = statistics.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        val band = statistics.optJSONObject(key) ?: continue
        val counts = histogramCounts(band.optJSONArray("histogram")) ?: continue
        candidates += key to counts
    }
    return candidates.firstOrNull { it.first.contains("B08", ignoreCase = true) &&
        it.first.contains("B04", ignoreCase = true) }?.second
        ?: candidates.singleOrNull()?.second
        ?: null
}

/** Cloud/shadow/snow percentage within the farm polygon, based on Sentinel-2 SCL classes. */
private suspend fun calculateFarmCloudPercent(points: List<LatLng>, itemId: String): Double? =
    withContext(Dispatchers.IO) {
        try {
            val encodedItem = java.net.URLEncoder.encode(itemId, "UTF-8")
            val endpoint = "https://planetarycomputer.microsoft.com/api/data/v1/item/statistics" +
                "?collection=sentinel-2-l2a&item=" + encodedItem +
                "&assets=SCL&asset_as_band=true&max_size=512" +
                "&histogram_bins=12&histogram_range=0%2C12"
            val counts = firstHistogramCounts(postFarmStatistics(endpoint, points))
                ?: return@withContext null
            if (counts.length() < 12) return@withContext null
            fun c(i: Int) = counts.optDouble(i, 0.0).takeIf { it.isFinite() } ?: 0.0
            val total = (1..11).sumOf { c(it) }
            if (total <= 0.0) return@withContext null
            val bad = c(3) + c(8) + c(9) + c(10) + c(11)
            (bad / total * 100.0).takeIf { it.isFinite() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }

private data class NdviZones(
    val weakPercent: Double,
    val mediumPercent: Double,
    val goodPercent: Double
)

private const val NDVI_WEAK_MAX_BIN = 11
private const val NDVI_MEDIUM_MAX_BIN = 14

private suspend fun calculateNdviZones(points: List<LatLng>, itemId: String): NdviZones? =
    withContext(Dispatchers.IO) {
        try {
            val encodedItem = java.net.URLEncoder.encode(itemId, "UTF-8")
            val expression = "%28B08-B04%29%2F%28B08%2BB04%29"
            val endpoint = "https://planetarycomputer.microsoft.com/api/data/v1/item/statistics" +
                "?collection=sentinel-2-l2a&item=" + encodedItem +
                "&assets=B04&assets=B08&expression=" + expression +
                "&asset_as_band=true&max_size=1024" +
                "&histogram_bins=20&histogram_range=-1%2C1"
            val expressionKey = java.net.URLDecoder.decode(expression, "UTF-8")
            val counts = firstHistogramCounts(postFarmStatistics(endpoint, points), expressionKey)
                ?: return@withContext null
            if (counts.length() < 20) return@withContext null
            fun c(i: Int) = counts.optDouble(i, 0.0).takeIf { it.isFinite() } ?: 0.0
            val total = (0..19).sumOf { c(it) }
            if (total <= 0.0) return@withContext null
            val weak = (0..NDVI_WEAK_MAX_BIN).sumOf { c(it) }
            val medium = ((NDVI_WEAK_MAX_BIN + 1)..NDVI_MEDIUM_MAX_BIN).sumOf { c(it) }
            val good = ((NDVI_MEDIUM_MAX_BIN + 1)..19).sumOf { c(it) }
            NdviZones(weak / total * 100.0, medium / total * 100.0, good / total * 100.0)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }

private suspend fun buildNdviSeries(
    points: List<LatLng>,
    context: Context,
    maxPoints: Int = 12,
    maxFarmCloud: Double = 20.0
): List<Triple<String, Double, Double?>> = withContext(Dispatchers.IO) {
    val scenes = searchSentinelScenes(points, days = 365, context = context).sortedByDescending { it.acquiredAt }
    val result = mutableListOf<Triple<String, Double, Double?>>()
    var lastDayNumber = Long.MAX_VALUE
    val dayFormat = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
    for (scene in scenes) {
        if (result.size >= maxPoints) break
        val dayNumber = (dayFormat.parse(scene.acquiredAt)?.time ?: continue) / 86_400_000L
        if (lastDayNumber - dayNumber < 10) continue
        val cloud = calculateFarmCloudPercent(points, scene.sceneId)
        if (cloud != null && cloud > maxFarmCloud) continue
        val ndvi = try {
            calculateSentinelIndexStats(
                points, scene.sceneId, "B04", "B08",
                "%28B08-B04%29%2F%28B08%2BB04%29", context
            ).mean
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            continue
        }
        result += Triple(scene.acquiredAt, ndvi, cloud)
        lastDayNumber = dayNumber
    }
    result.reversed()
}

private suspend fun calculateSentinelIndexStats(
    points: List<LatLng>,
    itemId: String,
    firstAsset: String,
    secondAsset: String,
    encodedExpression: String,
    context: Context
): SentinelIndexStats = withContext(Dispatchers.IO) {
    val encodedItem = java.net.URLEncoder.encode(itemId, "UTF-8")
    val endpoint = "https://planetarycomputer.microsoft.com/api/data/v1/item/statistics" +
        "?collection=sentinel-2-l2a&item=" + encodedItem +
        "&assets=" + firstAsset + "&assets=" + secondAsset +
        "&expression=" + encodedExpression + "&asset_as_band=true&max_size=1024"
    val connection = URL(endpoint).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 20000
        connection.readTimeout = 60000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Accept", "application/json")
        val feature = JSONObject()
            .put("type", "Feature")
            .put("properties", JSONObject())
            .put("geometry", buildFarmPolygon(points))
        connection.outputStream.use { it.write(feature.toString().toByteArray(Charsets.UTF_8)) }
        val responseCode = connection.responseCode
        val responseStream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
        val response = responseStream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (responseCode !in 200..299) {
            val detail = response.replace(Regex("\\s+"), " ").take(240)
            throw IllegalStateException(context.getString(R.string.sentinel_stats_http_error, responseCode, detail))
        }
        val statistics = JSONObject(response).optJSONObject("properties")?.optJSONObject("statistics")
            ?: throw IllegalStateException(context.getString(R.string.sentinel_stats_missing))
        val expressionKey = java.net.URLDecoder.decode(encodedExpression, "UTF-8")
        val expressionStats = statistics.optJSONObject(expressionKey)
        val candidates = mutableListOf<JSONObject>()
        val keys = statistics.keys()
        while (keys.hasNext()) {
            val candidate = statistics.optJSONObject(keys.next())
            if (candidate != null && candidate.has("mean")) candidates.add(candidate)
        }
        val result = expressionStats ?: candidates.singleOrNull()
            ?: throw IllegalStateException(context.getString(R.string.sentinel_stats_ambiguous))
        val mean = result.optDouble("mean", Double.NaN)
        val min = result.optDouble("min", Double.NaN).takeIf { it.isFinite() }
        val max = result.optDouble("max", Double.NaN).takeIf { it.isFinite() }
        if (!mean.isFinite()) throw IllegalStateException(context.getString(R.string.sentinel_stats_mean_invalid))
        val std = result.optDouble("std", Double.NaN).takeIf { it.isFinite() }
        val validPercent = result.optDouble("valid_percent", Double.NaN).takeIf { it.isFinite() }
        SentinelIndexStats(
            mean = mean.coerceIn(-1.0, 1.0),
            min = min?.coerceIn(-1.0, 1.0),
            max = max?.coerceIn(-1.0, 1.0),
            standardDeviation = std,
            validPercent = validPercent?.coerceIn(0.0, 100.0)
        )
    } finally {
        connection.disconnect()
    }
}

private fun parseFarmBoundaryFile(content: String, fileName: String): List<LatLng> {
    fun validateBoundary(points: List<LatLng>): List<LatLng> {
        val cleaned = points.distinct().let { values ->
            if (values.size > 1 && values.first() == values.last()) values.dropLast(1) else values
        }
        require(cleaned.size >= 3) { "يجب أن يحتوي الملف على ثلاث نقاط حدود مختلفة على الأقل." }
        require(cleaned.all { it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 }) {
            "توجد إحداثيات خارج النطاق الجغرافي الصحيح (خط العرض أو الطول)."
        }
        require(!hasSelfIntersectingBoundary(cleaned)) {
            "حدود الأرض تتقاطع مع نفسها. أعد ترتيب النقاط بحيث ترسم محيط الأرض دون تقاطع."
        }
        require(calculateFarmAreaHectares(cleaned) > 0.0001) {
            "حدود الأرض غير صالحة أو مساحتها صغيرة جداً."
        }
        return cleaned
    }

    val isKml = fileName.substringAfterLast('.', "").equals("kml", ignoreCase = true) ||
        content.contains("<kml", ignoreCase = true)
    if (isKml) {
        val blocks = Regex("<coordinates[^>]*>(.*?)</coordinates>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .findAll(content).map { it.groupValues[1] }.toList()
        if (blocks.isEmpty()) throw IllegalArgumentException("لم نعثر على إحداثيات حدود داخل ملف KML")
        require(blocks.size == 1) {
            "يحتوي ملف KML على أكثر من حلقة إحداثيات. استورد ملفاً يحتوي على مضلع أرض واحد دون ثقوب أو أجزاء متعددة."
        }
        val points = blocks.single().trim().split(Regex("\\s+")).mapNotNull { tuple ->
            val values = tuple.split(',')
            if (values.size < 2) null else {
                val longitude = values[0].toDoubleOrNull()
                val latitude = values[1].toDoubleOrNull()
                if (longitude == null || latitude == null) null else LatLng(latitude, longitude)
            }
        }
        return validateBoundary(points)
    }

    val root = JSONObject(content)
    val geometry = when (root.optString("type")) {
        "FeatureCollection" -> {
            val features = root.optJSONArray("features") ?: JSONArray()
            val polygons = (0 until features.length()).mapNotNull {
                features.optJSONObject(it)?.optJSONObject("geometry")
            }.filter { it.optString("type") == "Polygon" || it.optString("type") == "MultiPolygon" }
            require(polygons.size == 1) {
                if (polygons.isEmpty()) "لم نعثر على مضلع أرض في ملف GeoJSON"
                else "يحتوي ملف GeoJSON على عدة مضلعات مستقلة. استورد كل أرض في ملف منفصل."
            }
            polygons.single()
        }
        "Feature" -> root.optJSONObject("geometry")
            ?: throw IllegalArgumentException("ملف GeoJSON لا يحتوي على هندسة")
        else -> root
    }
    val coordinates = geometry.optJSONArray("coordinates")
        ?: throw IllegalArgumentException("إحداثيات GeoJSON غير صالحة")
    val ring = when (geometry.optString("type")) {
        "Polygon" -> {
            require(coordinates.length() == 1) {
                "هذا المضلع يحتوي على حلقات داخلية/ثقوب غير مدعومة حالياً. استورد الحد الخارجي فقط."
            }
            coordinates.optJSONArray(0)
        }
        "MultiPolygon" -> {
            require(coordinates.length() == 1) {
                "يحتوي ملف GeoJSON على عدة أجزاء منفصلة للأرض. استورد كل جزء في ملف مستقل."
            }
            val polygon = coordinates.optJSONArray(0)
                ?: throw IllegalArgumentException("بيانات المضلع غير صالحة")
            require(polygon.length() == 1) {
                "هذا المضلع يحتوي على حلقات داخلية/ثقوب غير مدعومة حالياً. استورد الحد الخارجي فقط."
            }
            polygon.optJSONArray(0)
        }
        else -> null
    } ?: throw IllegalArgumentException("يجب أن يحتوي الملف على Polygon أو MultiPolygon")

    val points = (0 until ring.length()).mapNotNull { index ->
        val pair = ring.optJSONArray(index) ?: return@mapNotNull null
        if (pair.length() < 2) return@mapNotNull null
        val longitude = pair.optDouble(0, Double.NaN)
        val latitude = pair.optDouble(1, Double.NaN)
        if (!longitude.isFinite() || !latitude.isFinite()) null else LatLng(latitude, longitude)
    }
    return validateBoundary(points)
}

private fun updateFarmBoundary(map: MapLibreMap?, points: List<LatLng>) {
    val source = map?.style?.getSourceAs<GeoJsonSource>(FARM_BOUNDARY_SOURCE) ?: return
    val coordinates = points.map { Point.fromLngLat(it.longitude, it.latitude) }
    val feature = when (coordinates.size) {
        0 -> null
        1 -> Feature.fromGeometry(coordinates.first())
        2 -> Feature.fromGeometry(LineString.fromLngLats(coordinates))
        else -> Feature.fromGeometry(Polygon.fromLngLats(listOf(coordinates + coordinates.first())))
    }
    source.setGeoJson(
        FeatureCollection.fromFeatures(if (feature == null) emptyList() else listOf(feature))
    )
}


private fun decodeFarmBoundary(json: String): List<LatLng> {
    val array = JSONArray(json)
    return (0 until array.length()).mapNotNull { index ->
        val pair = array.optJSONArray(index) ?: return@mapNotNull null
        if (pair.length() < 2) return@mapNotNull null
        val latitude = pair.optDouble(0, Double.NaN)
        val longitude = pair.optDouble(1, Double.NaN)
        if (!latitude.isFinite() || !longitude.isFinite()) null else LatLng(latitude, longitude)
    }
}

private suspend fun searchPreviousSentinelScene(
    points: List<LatLng>,
    currentSceneId: String,
    currentDate: String,
    context: Context
): SentinelSceneMetadata = withContext(Dispatchers.IO) {
    val candidates = searchSentinelScenes(points, days = 365, context = context)
        .filter { it.sceneId != currentSceneId && it.acquiredAt < currentDate }
        .sortedByDescending { it.acquiredAt }
    if (candidates.isEmpty()) {
        throw IllegalStateException(context.getString(R.string.sentinel_previous_not_found))
    }
    var best: SentinelSceneMetadata? = null
    var bestCloud = Double.MAX_VALUE
    for (candidate in candidates.take(8)) {
        val farmCloud = calculateFarmCloudPercent(points, candidate.sceneId) ?: continue
        val withCloud = candidate.copy(farmCloudPercent = farmCloud)
        if (farmCloud <= 15.0) {
            best = withCloud
            break
        }
        if (farmCloud < bestCloud) {
            best = withCloud
            bestCloud = farmCloud
        }
    }
    best ?: candidates.first()
}


private fun ndviStatusFor(value: Double): Pair<Int, Color> = when {
    value < 0.2 -> R.string.ndvi_status_weak to Color(0xFFE53935)
    value < 0.5 -> R.string.ndvi_status_medium to Color(0xFFFFB300)
    else -> R.string.ndvi_status_good to Color(0xFF43A047)
}

@Composable
private fun NdviTrendChart(points: List<FarmNdviPointEntity>, modifier: Modifier = Modifier) {
    if (points.size < 2) {
        Text(stringResource(R.string.ndvi_history_not_enough), style = MaterialTheme.typography.bodySmall)
        return
    }
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(Modifier.fillMaxWidth().height(160.dp)) {
            fun x(i: Int) = size.width * i / (points.size - 1)
            fun y(value: Double): Float =
                size.height * (1f - ((value.toFloat() + 1f) / 2f).coerceIn(0f, 1f))
            listOf(-1.0, 0.0, 1.0).forEach { level ->
                drawLine(grid, Offset(0f, y(level)), Offset(size.width, y(level)), strokeWidth = 1f)
            }
            val path = Path()
            points.forEachIndexed { index, point ->
                if (index == 0) path.moveTo(x(index), y(point.ndviMean))
                else path.lineTo(x(index), y(point.ndviMean))
            }
            drawPath(path, line, style = Stroke(width = 4f))
            points.forEachIndexed { index, point ->
                drawCircle(line, 6f, Offset(x(index), y(point.ndviMean)))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(points.first().sceneDate, style = MaterialTheme.typography.labelSmall)
            Text(points.last().sceneDate, style = MaterialTheme.typography.labelSmall)
        }
    }
}
