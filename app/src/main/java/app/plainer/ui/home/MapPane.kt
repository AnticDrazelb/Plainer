package app.plainer.ui.home

import android.location.Location
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.plainer.R
import app.plainer.ui.theme.PlainerShapes
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import kotlin.math.roundToInt

private const val MAP_BACKDROP = 0xFF15151A.toInt()
private const val MAP_GRID = 0xFF23232B.toInt()
private const val DEFAULT_ZOOM = 16.5
private const val OVERVIEW_ZOOM = 3.0

@Composable
fun MapPane(
    location: Location?,
    hasLocationPermission: Boolean,
    follow: Boolean,
    speedInMph: Boolean,
    expanded: Boolean,
    onSearch: () -> Unit,
    onToggleExpand: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = PlainerShapes.panel,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(Modifier.fillMaxSize()) {
            MapCanvas(location = location, follow = follow, modifier = Modifier.fillMaxSize())

            Column(
                modifier = Modifier.align(Alignment.TopEnd).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MapButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.search),
                    prominent = true,
                    onClick = onSearch,
                )
                MapButton(
                    icon = Icons.Rounded.OpenInFull,
                    contentDescription = if (expanded) "Shrink map" else "Expand map",
                    onClick = onToggleExpand,
                )
            }

            SpeedBadge(
                location = location,
                speedInMph = speedInMph,
                modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
            )

            Text(
                text = "© OpenStreetMap",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.75f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )

            if (!hasLocationPermission) {
                Surface(
                    modifier = Modifier.align(Alignment.Center).padding(20.dp),
                    shape = PlainerShapes.tile,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.location_permission_needed),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Button(onClick = onRequestPermission, modifier = Modifier.padding(top = 12.dp)) {
                            Text(stringResource(R.string.enable_location))
                        }
                    }
                }
            }
        }
    }
}

/**
 * osmdroid's [MapView] is a plain Android view, so it needs its lifecycle pumped
 * by hand and its overlays updated imperatively from the Compose state.
 */
@Composable
private fun MapCanvas(location: Location?, follow: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            isTilesScaledToDpi = true
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(OVERVIEW_ZOOM)
            // osmdroid draws un-fetched tiles light grey by default, which is a
            // headlight in a dark cabin. Keep the gaps dark instead.
            setBackgroundColor(MAP_BACKDROP)
            overlayManager.tilesOverlay.setLoadingBackgroundColor(MAP_BACKDROP)
            overlayManager.tilesOverlay.setLoadingLineColor(MAP_GRID)
        }
    }

    val marker = remember {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            icon = ContextCompat.getDrawable(context, R.drawable.ic_map_pin)
            setInfoWindow(null)
        }
    }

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
            mapView.onPause()
            mapView.onDetach()
        }
    }

    LaunchedEffect(location, follow) {
        val fix = location ?: return@LaunchedEffect
        val point = GeoPoint(fix.latitude, fix.longitude)
        if (!mapView.overlays.contains(marker)) mapView.overlays.add(marker)
        marker.position = point
        if (follow) {
            if (mapView.zoomLevelDouble < DEFAULT_ZOOM - 4) mapView.controller.setZoom(DEFAULT_ZOOM)
            mapView.controller.animateTo(point)
        }
        mapView.invalidate()
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

@Composable
private fun MapButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    prominent: Boolean = false,
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(
                if (prominent) Color.White
                else MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (prominent) Color.Black else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun SpeedBadge(location: Location?, speedInMph: Boolean, modifier: Modifier = Modifier) {
    val speed = location?.takeIf { it.hasSpeed() }?.speed ?: return
    val value = if (speedInMph) speed * 2.23694f else speed * 3.6f
    val unit = if (speedInMph) "mph" else "km/h"

    Surface(
        modifier = modifier,
        shape = PlainerShapes.pill,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MyLocation,
                contentDescription = null,
                modifier = Modifier.size(18.dp).padding(bottom = 3.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = value.coerceAtLeast(0f).roundToInt().toString(),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
    }
}
