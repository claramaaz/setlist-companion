package com.example.setlistcompanion.ui.setlists

import android.content.Context
import android.view.InputDevice
import android.view.MotionEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File
import java.util.Locale

// Where the map opens when the setlist has no pin yet: the middle of Lebanon,
// zoomed out just enough to show the whole country.
private val LEBANON_CENTER = GeoPoint(33.87, 35.86)
private const val LEBANON_ZOOM = 8.5
// Zoom used when we open on a pin that was already saved (street level).
private const val PIN_ZOOM = 15.0

// Full-screen OpenStreetMap: tap to drop the pin, then ✓ to save it.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VenueMapScreen(
    setlistId: Long,
    onDone: () -> Unit,
    viewModel: VenueMapViewModel = viewModel(factory = VenueMapViewModel.factory(setlistId))
) {
    val setlist by viewModel.setlist.collectAsStateWithLifecycle()

    // The pin the user tapped on this screen (not saved yet). Two Doubles, so rememberSaveable
    // keeps them when the phone rotates. null = no new tap yet.
    var pickedLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var pickedLng by rememberSaveable { mutableStateOf<Double?>(null) }
    // Name of the known venue that was tapped (null = a plain tap on the map).
    var pickedName by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(setlist?.venue?.ifBlank { null } ?: "Venue location") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Remove a pin that was saved before.
                    if (setlist?.venueLatitude != null) {
                        IconButton(onClick = { viewModel.clearVenue(onDone) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove venue pin")
                        }
                    }
                    val lat = pickedLat
                    val lng = pickedLng
                    IconButton(
                        onClick = { if (lat != null && lng != null) viewModel.saveVenue(lat, lng, pickedName, onDone) },
                        enabled = lat != null && lng != null
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = "Save venue location")
                    }
                }
            )
        }
    ) { padding ->
        val current = setlist
        if (current == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            // A new tap wins; otherwise show the pin saved in the database (if any).
            val savedPin = current.venueLatitude?.let { lat ->
                current.venueLongitude?.let { lng -> GeoPoint(lat, lng) }
            }
            val pin = if (pickedLat != null && pickedLng != null) GeoPoint(pickedLat!!, pickedLng!!) else savedPin

            Box(Modifier.fillMaxSize().padding(padding)) {
                OsmMap(
                    startPoint = savedPin,
                    pin = pin,
                    onTap = { point ->
                        pickedLat = point.latitude
                        pickedLng = point.longitude
                        pickedName = null
                    },
                    onVenueTap = { venue ->
                        pickedLat = venue.latitude
                        pickedLng = venue.longitude
                        pickedName = venue.name
                    },
                    modifier = Modifier.fillMaxSize()
                )
                // Small hint / coordinates at the bottom of the map.
                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                    shape = MaterialTheme.shapes.medium,
                    tonalElevation = 3.dp,
                    shadowElevation = 3.dp
                ) {
                    val text = when {
                        pin == null -> "Tap the map or a venue to place the pin"
                        pickedName != null -> "$pickedName · ${formatLatLng(pin)}"
                        else -> formatLatLng(pin)
                    }
                    Text(text, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }
        }
    }
}

// osmdroid is a classic Android View, so Compose shows it with AndroidView.
@Composable
private fun OsmMap(
    startPoint: GeoPoint?,
    pin: GeoPoint?,
    onTap: (GeoPoint) -> Unit,
    onVenueTap: (KnownVenue) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Always call the latest onTap, even though the overlay below is created only once.
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnVenueTap by rememberUpdatedState(onVenueTap)

    // remember: the MapView and its marker are created once, not on every recomposition.
    val mapView = remember {
        configureOsmdroid(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)   // the standard OpenStreetMap tiles
            setMultiTouchControls(true)               // pinch to zoom
            isTilesScaledToDpi = true                 // readable labels on high-density screens
            minZoomLevel = 5.0
            maxZoomLevel = 19.0
            // We draw our own +/- buttons in Compose, so hide osmdroid's built-in ones.
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            // Mouse wheel: scroll up = zoom in, scroll down = zoom out, around the mouse pointer.
            setOnGenericMotionListener { _, event ->
                val isPointer = event.isFromSource(InputDevice.SOURCE_CLASS_POINTER)
                if (isPointer && event.action == MotionEvent.ACTION_SCROLL) {
                    val scroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
                    val x = event.x.toInt()
                    val y = event.y.toInt()
                    if (scroll > 0) controller.zoomInFixing(x, y)
                    else if (scroll < 0) controller.zoomOutFixing(x, y)
                    true
                } else {
                    false
                }
            }
            controller.setZoom(if (startPoint != null) PIN_ZOOM else LEBANON_ZOOM)
            controller.setCenter(startPoint ?: LEBANON_CENTER)
        }
    }
    val marker = remember {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = "Venue"
        }
    }
    // One marker per known venue, in a different colour from the picked pin.
    val venueMarkers = remember {
        LEBANON_VENUES.map { venue ->
            Marker(mapView).apply {
                position = GeoPoint(venue.latitude, venue.longitude)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = venue.name
                // Our own copy of osmdroid's pin, tinted purple (the picked pin keeps the default look).
                ContextCompat.getDrawable(context, org.osmdroid.library.R.drawable.marker_default)
                    ?.mutate()
                    ?.let { icon ->
                        icon.setTint(android.graphics.Color.rgb(123, 31, 162))
                        this.icon = icon
                    }
                // Tapping a venue picks it. true = handled, so the map tap below does not run too.
                setOnMarkerClickListener { _, _ ->
                    currentOnVenueTap(venue)
                    true
                }
            }
        }
    }
    // Overlay that listens for a single tap anywhere on the map.
    val tapOverlay = remember {
        MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                currentOnTap(p)
                return true
            }
            override fun longPressHelper(p: GeoPoint): Boolean = false
        })
    }

    // The map must be told when the screen pauses/resumes (it stops downloading tiles when paused).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()   // frees the map when we leave the screen
        }
    }

    Box(modifier) {
        AndroidView(
            factory = {
                mapView.overlays.add(tapOverlay)
                mapView.overlays.addAll(venueMarkers)   // added after the tap overlay, so they get taps first
                mapView
            },
            modifier = Modifier.fillMaxSize(),
            // update runs again whenever "pin" changes: move the marker to the new point.
            update = { view ->
                view.overlays.remove(marker)
                if (pin != null) {
                    marker.position = pin
                    view.overlays.add(marker)
                }
                view.invalidate()
            }
        )
        // Zoom buttons on the right edge of the map (easy with a mouse or a finger).
        Column(
            modifier = Modifier.align(Alignment.CenterEnd).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(onClick = { mapView.controller.zoomIn() }) {
                Icon(Icons.Filled.Add, contentDescription = "Zoom in")
            }
            FilledTonalIconButton(onClick = { mapView.controller.zoomOut() }) {
                Icon(Icons.Filled.Remove, contentDescription = "Zoom out")
            }
        }
    }
}

// osmdroid setup, once per app start:
// - user agent: OpenStreetMap blocks apps that send no name or a placeholder name
//   like com.example.*, so we send our own app name.
// - cache folder inside the app's own storage, so no storage permission is needed.
private fun configureOsmdroid(context: Context) {
    val config = Configuration.getInstance()
    config.load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
    config.userAgentValue = "SetlistCompanion/1.0 (student project)"
    // On its own, userAgentValue is not sent on this setup (tiles still came back blocked),
    // so we also set the header directly on every tile request.
    config.additionalHttpRequestProperties["User-Agent"] = config.userAgentValue
    val base = File(context.cacheDir, "osmdroid")
    config.osmdroidBasePath = base
    config.osmdroidTileCache = File(base, "tiles")
}

internal fun formatLatLng(point: GeoPoint): String =
    String.format(Locale.US, "%.5f, %.5f", point.latitude, point.longitude)
