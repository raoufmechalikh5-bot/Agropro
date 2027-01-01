package com.example.ui.farm

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView

/**
 * Creates exactly one [MapView] for the current composition and ties it to the
 * current LifecycleOwner.
 */
@Composable
internal fun rememberManagedMapView(
    textureMode: Boolean = false,
    beforeCreate: () -> Unit = {},
): MapView {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Include the owner in the key: a navigation owner change must create a fresh
    // MapView rather than reusing a view that the previous effect has destroyed.
    val mapView = remember(context, lifecycleOwner, textureMode) {
        beforeCreate()
        val options = MapLibreMapOptions.createFromAttributes(context).textureMode(textureMode)
        MapView(context, options).also { it.onCreate(null) }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val lifecycle = lifecycleOwner.lifecycle
        var released = false
        val observer = LifecycleEventObserver { _, event ->
            if (released) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            released = true
            val state = lifecycle.currentState
            if (state.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (state.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }
    return mapView
}
