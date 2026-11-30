package com.example.ui.farm

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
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

private const val FARM_MAP_STYLE = "https://tiles.openfreemap.org/styles/liberty"
private const val FARM_BOUNDARY_SOURCE = "farm-boundary-source"

@Composable
fun SmartFarmScreen() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapViewState = remember { mutableStateOf<MapView?>(null) }
    val mapState = remember { mutableStateOf<MapLibreMap?>(null) }
    val boundaryPoints = remember { mutableStateListOf<LatLng>() }
    val isDrawing = remember { mutableStateOf(true) }
    val isGpsTracking = remember { mutableStateOf(false) }
    val gpsStatus = remember { mutableStateOf("يمكنك تسجيل حدود الأرض بالمشي حولها") }
    val fusedLocationClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }
    val locationCallback = remember {
        object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                val point = LatLng(location.latitude, location.longitude)
                val previous = boundaryPoints.lastOrNull()
                if (previous == null || previous.distanceTo(point) >= 4.0) {
                    boundaryPoints.add(point)
                    updateFarmBoundary(mapState.value, boundaryPoints.toList())
                    gpsStatus.value = "تم تسجيل ${boundaryPoints.size} نقاط من مسارك"
                    if (boundaryPoints.size == 1) {
                        mapState.value?.animateCamera(
                            org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(point, 17.0)
                        )
                    }
                }
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            startFarmGpsTracking(context, fusedLocationClient, locationCallback,
                isGpsTracking, isDrawing, gpsStatus)
        } else {
            gpsStatus.value = "لم يتم منح إذن الموقع. يمكنك الرسم يدوياً على الخريطة."
        }
    }

    DisposableEffect(lifecycle, mapViewState.value) {
        val mapView = mapViewState.value
        if (mapView == null) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                    else -> Unit
                }
            }
            lifecycle.addObserver(observer)
            onDispose {
                lifecycle.removeObserver(observer)
                fusedLocationClient.removeLocationUpdates(locationCallback)
                isGpsTracking.value = false
                mapView.onDestroy()
                mapViewState.value = null
                mapState.value = null
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "مزرعتي الذكية",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "حدد أرضك على الخريطة لنبدأ إعداد ملف مزرعتك.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .height(350.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewContext ->
                        MapLibre.getInstance(viewContext)
                        MapView(viewContext).apply {
                            onCreate(Bundle())
                            mapViewState.value = this
                            getMapAsync { map ->
                                mapState.value = map
                                map.uiSettings.isLogoEnabled = false
                                map.setStyle(Style.Builder().fromUri(FARM_MAP_STYLE)) { style ->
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
                                    map.cameraPosition = CameraPosition.Builder()
                                        .target(LatLng(28.0, 2.6))
                                        .zoom(4.2)
                                        .build()
                                    map.addOnMapClickListener { coordinate ->
                                        if (isDrawing.value) {
                                            boundaryPoints.add(coordinate)
                                            updateFarmBoundary(map, boundaryPoints.toList())
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                }
                            }
                        }
                    },
                    update = { }
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "© OpenStreetMap · © OpenMapTiles",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

                Button(
                    onClick = {
                        if (isGpsTracking.value) {
                            fusedLocationClient.removeLocationUpdates(locationCallback)
                            isGpsTracking.value = false
                            isDrawing.value = false
                            gpsStatus.value = "توقف التسجيل — ${boundaryPoints.size} نقاط مسجلة مؤقتاً"
                        } else {
                            val fineGranted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val coarseGranted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (fineGranted || coarseGranted) {
                                startFarmGpsTracking(context, fusedLocationClient, locationCallback,
                                    isGpsTracking, isDrawing, gpsStatus)
                            } else {
                                permissionLauncher.launch(arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isGpsTracking.value) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = if (isGpsTracking.value) Icons.Default.Stop else Icons.Default.GpsFixed,
                        contentDescription = null
                    )
                    Text(
                        if (isGpsTracking.value) "إيقاف تسجيل المسار" else "تسجيل حدود الأرض بالمشي (GPS)",
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                Text(
                    text = gpsStatus.value,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { isDrawing.value = !isDrawing.value },
                        enabled = !isGpsTracking.value,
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
                            if (isGpsTracking.value) {
                                fusedLocationClient.removeLocationUpdates(locationCallback)
                                isGpsTracking.value = false
                            }
                            boundaryPoints.clear()
                            updateFarmBoundary(mapState.value, emptyList())
                            isDrawing.value = true
                            gpsStatus.value = "تم مسح النقاط. يمكنك البدء من جديد."
                        },
                        enabled = boundaryPoints.isNotEmpty()
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "مسح")
                    }
                }

                Text(
                    text = "للرسم اليدوي اضغط على زوايا الأرض. ولتسجيل المحيط، اضغط زر GPS وامشِ حول حدود المزرعة ثم أوقف التسجيل.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = "الصور الفضائية والتحليل الزراعي سيظهران بعد تحديد الأرض وربط مصدر البيانات. المؤشرات الفضائية للمراقبة وليست تشخيصاً مؤكداً للأمراض أو الآفات.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
    }
}

private fun startFarmGpsTracking(
    context: android.content.Context,
    client: com.google.android.gms.location.FusedLocationProviderClient,
    callback: LocationCallback,
    trackingState: androidx.compose.runtime.MutableState<Boolean>,
    drawingState: androidx.compose.runtime.MutableState<Boolean>,
    status: androidx.compose.runtime.MutableState<String>
) {
    val fineGranted = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    if (!fineGranted && !coarseGranted) {
        status.value = "إذن الموقع غير متاح. اسمح للتطبيق بالوصول إلى الموقع أولاً."
        return
    }
    val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
        .setMinUpdateIntervalMillis(2000L)
        .setMinUpdateDistanceMeters(3f)
        .build()
    try {
        client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        trackingState.value = true
        drawingState.value = false
        status.value = "التسجيل جارٍ — امشِ ببطء حول حدود أرضك"
    } catch (_: SecurityException) {
        status.value = "تعذر الوصول إلى الموقع. تحقق من أذونات GPS."
    }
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
