package com.roadshield.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.roadshield.app.data.MySpotEntity
import com.roadshield.app.engine.CameraRecord
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView

/**
 * Interactive MapLibre vector map displaying verified SF Bay Area cameras and My Spots.
 * Uses OpenFreeMap dark vector basemap strictly as a decoupled Collective Database visual layer
 * (ADR-003), preserving ODbL compliance with visible OSM attribution.
 */
@Composable
fun BayAreaCameraMapView(
    cameras: List<CameraRecord>,
    spots: List<MySpotEntity>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply { onCreate(null) }
    }

    DisposableEffect(lifecycleOwner, mapView) {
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
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            view.getMapAsync { map ->
                map.setStyle("https://tiles.openfreemap.org/styles/dark") {
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(37.6800, -122.2600))
                        .zoom(9.7)
                        .build()

                    @Suppress("DEPRECATION")
                    map.clear()
                    cameras.forEach { cam ->
                        val limitLabel = cam.postedSpeedLimitMph?.let { " · $it MPH" } ?: ""
                        val statusSnippet = if (cam.operationalStatus == "decommissioned") {
                            "Decommissioned · Verified Inactive (no audio alert)"
                        } else {
                            "Verified ${cam.category.replace('_', ' ')}$limitLabel (${cam.sourceId})"
                        }
                        @Suppress("DEPRECATION")
                        map.addMarker(
                            MarkerOptions()
                                .position(LatLng(cam.latitude, cam.longitude))
                                .title(cam.roadName ?: cam.municipality)
                                .snippet(statusSnippet),
                        )
                    }
                    spots.forEach { spot ->
                        @Suppress("DEPRECATION")
                        map.addMarker(
                            MarkerOptions()
                                .position(LatLng(spot.latitude, spot.longitude))
                                .title("My Spot: ${spot.name}")
                                .snippet(spot.comment ?: "Personal awareness location"),
                        )
                    }
                }
            }
        },
    )
}

/**
 * Interactive MapLibre pin picker: tap anywhere on the map (or pan/zoom) to choose
 * exact coordinates for a new My Spot without typing latitude/longitude manually.
 */
@Composable
fun SpotPinPickerMapView(
    initialLat: Double,
    initialLon: Double,
    onLocationSelected: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply { onCreate(null) }
    }

    DisposableEffect(lifecycleOwner, mapView) {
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
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    AndroidView(
        factory = {
            mapView.apply {
                getMapAsync { map ->
                    map.setStyle("https://tiles.openfreemap.org/styles/dark") {
                        map.cameraPosition = CameraPosition.Builder()
                            .target(LatLng(initialLat, initialLon))
                            .zoom(13.5)
                            .build()

                        fun dropPin(latLng: LatLng) {
                            @Suppress("DEPRECATION")
                            map.clear()
                            @Suppress("DEPRECATION")
                            map.addMarker(
                                MarkerOptions()
                                    .position(latLng)
                                    .title("Selected Spot"),
                            )
                            onLocationSelected(latLng.latitude, latLng.longitude)
                        }

                        dropPin(LatLng(initialLat, initialLon))
                        map.addOnMapClickListener { point ->
                            dropPin(point)
                            true
                        }
                    }
                }
            }
        },
        modifier = modifier,
    )
}
