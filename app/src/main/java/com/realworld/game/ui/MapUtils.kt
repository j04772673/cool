package com.realworld.game.ui

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon

@Composable
fun rememberMapView(): MapView {
    val context = LocalContext.current
    val mapView = remember { MapLibre.getInstance(context); MapView(context) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        var destroyed = false
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_CREATE -> mapView.onCreate(null)
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> if (!destroyed) { destroyed = true; mapView.onDestroy() }
                else -> {}
            }
        }
        lifecycle.addObserver(obs)
        onDispose {
            lifecycle.removeObserver(obs)
            if (!destroyed) {
                destroyed = true
                mapView.onPause(); mapView.onStop(); mapView.onDestroy()
            }
        }
    }
    return mapView
}

object MapOverlay {
    const val STREET_STYLE = "https://tiles.openfreemap.org/styles/liberty"
    /** Esri World Imagery via raster tiles (no key). Built as custom style JSON. */
    val SATELLITE_STYLE_JSON: String = """
    {
      "version": 8,
      "name": "satellite",
      "sources": {
        "esri": {
          "type": "raster",
          "tiles": ["https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"],
          "tileSize": 256,
          "attribution": "Esri, Maxar, Earthstar Geographics"
        }
      },
      "layers": [
        { "id": "esri", "type": "raster", "source": "esri", "minzoom": 0, "maxzoom": 22 }
      ]
    }
    """.trimIndent()

    const val ROUTE = "route"
    const val LEGS = "legs"
    const val STOPS = "stops"
    const val NEXT = "next"
    const val AREA = "area"
    const val HAZARDS = "hazards"
    const val DRAW = "draw"
    const val BEACON = "beacon"

    fun install(style: Style) {
        listOf(ROUTE, LEGS, STOPS, NEXT, AREA, HAZARDS, DRAW, BEACON).forEach {
            if (style.getSource(it) == null) style.addSource(GeoJsonSource(it, empty()))
        }
        if (style.getLayer("area-fill") == null) {
            style.addLayer(FillLayer("area-fill", AREA).withProperties(
                PropertyFactory.fillColor("#22D3EE"), PropertyFactory.fillOpacity(0.18f)))
            style.addLayer(LineLayer("area-line", AREA).withProperties(
                PropertyFactory.lineColor("#22D3EE"), PropertyFactory.lineWidth(2f),
                PropertyFactory.lineDasharray(arrayOf(2f, 2f))))
        }
        if (style.getLayer("hazards-fill") == null) {
            style.addLayer(FillLayer("hazards-fill", HAZARDS).withProperties(
                PropertyFactory.fillColor("#EF4444"), PropertyFactory.fillOpacity(0.28f)))
            style.addLayer(LineLayer("hazards-line", HAZARDS).withProperties(
                PropertyFactory.lineColor("#F87171"), PropertyFactory.lineWidth(2f)))
        }
        if (style.getLayer("draw-line") == null) {
            style.addLayer(LineLayer("draw-line", DRAW).withProperties(
                PropertyFactory.lineColor("#A78BFA"), PropertyFactory.lineWidth(3f),
                PropertyFactory.lineDasharray(arrayOf(1f, 1.5f))))
            style.addLayer(CircleLayer("draw-pts", DRAW).withProperties(
                PropertyFactory.circleRadius(6f), PropertyFactory.circleColor("#C4B5FD")))
        }
        if (style.getLayer("route-line") == null) {
            style.addLayer(LineLayer("route-line", ROUTE).withProperties(
                PropertyFactory.lineColor("#2DD4BF"), PropertyFactory.lineWidth(4.5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)))
        }
        if (style.getLayer("legs-line") == null) {
            style.addLayer(LineLayer("legs-line", LEGS).withProperties(
                PropertyFactory.lineColor("#FBBF24"), PropertyFactory.lineWidth(3f),
                PropertyFactory.lineDasharray(arrayOf(1.5f, 2f)),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)))
        }
        if (style.getLayer("stops-circle") == null) {
            style.addLayer(CircleLayer("stops-circle", STOPS).withProperties(
                PropertyFactory.circleRadius(9f), PropertyFactory.circleColor("#94A3B8"),
                PropertyFactory.circleStrokeColor("#0B1118"), PropertyFactory.circleStrokeWidth(2f)))
            style.addLayer(CircleLayer("next-circle", NEXT).withProperties(
                PropertyFactory.circleRadius(12f), PropertyFactory.circleColor("#FBBF24"),
                PropertyFactory.circleStrokeColor("#0B1118"), PropertyFactory.circleStrokeWidth(2f)))
            style.addLayer(CircleLayer("beacon-circle", BEACON).withProperties(
                PropertyFactory.circleRadius(14f), PropertyFactory.circleColor("#E879F9"),
                PropertyFactory.circleOpacity(0.85f),
                PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2f)))
        }
    }

    private fun empty() = FeatureCollection.fromFeatures(emptyList<Feature>())
    private fun pts(l: List<Pair<Double, Double>>) = l.map { Point.fromLngLat(it.second, it.first) }

    fun setLine(style: Style, src: String, p: List<Pair<Double, Double>>) {
        val s = style.getSourceAs<GeoJsonSource>(src) ?: return
        if (p.size >= 2) s.setGeoJson(Feature.fromGeometry(LineString.fromLngLats(pts(p))))
        else s.setGeoJson(empty())
    }

    fun setPoints(style: Style, src: String, p: List<Pair<Double, Double>>) {
        val s = style.getSourceAs<GeoJsonSource>(src) ?: return
        s.setGeoJson(FeatureCollection.fromFeatures(pts(p).map { Feature.fromGeometry(it) }))
    }

    fun setArea(style: Style, p: List<Pair<Double, Double>>?) {
        val s = style.getSourceAs<GeoJsonSource>(AREA) ?: return
        when {
            p == null || p.size < 2 -> s.setGeoJson(empty())
            p.size == 2 -> s.setGeoJson(Feature.fromGeometry(LineString.fromLngLats(pts(p))))
            else -> {
                val ring = pts(p) + Point.fromLngLat(p[0].second, p[0].first)
                s.setGeoJson(Feature.fromGeometry(Polygon.fromLngLats(listOf(ring))))
            }
        }
    }

    fun setHazards(style: Style, polygons: List<List<Pair<Double, Double>>>) {
        val s = style.getSourceAs<GeoJsonSource>(HAZARDS) ?: return
        val features = polygons.filter { it.size >= 3 }.map { poly ->
            val ring = pts(poly) + Point.fromLngLat(poly[0].second, poly[0].first)
            Feature.fromGeometry(Polygon.fromLngLats(listOf(ring)))
        }
        s.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    fun setDraw(style: Style, p: List<Pair<Double, Double>>) {
        val s = style.getSourceAs<GeoJsonSource>(DRAW) ?: return
        when {
            p.isEmpty() -> s.setGeoJson(empty())
            p.size == 1 -> s.setGeoJson(FeatureCollection.fromFeatures(
                listOf(Feature.fromGeometry(Point.fromLngLat(p[0].second, p[0].first)))
            ))
            else -> {
                val feats = mutableListOf<Feature>()
                feats += Feature.fromGeometry(LineString.fromLngLats(pts(p)))
                p.forEach { feats += Feature.fromGeometry(Point.fromLngLat(it.second, it.first)) }
                s.setGeoJson(FeatureCollection.fromFeatures(feats))
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun enableLocation(context: Context, map: MapLibreMap?, granted: Boolean) {
        val m = map ?: return
        val style = m.style ?: return
        if (!granted) return
        val lc = m.locationComponent
        lc.activateLocationComponent(
            LocationComponentActivationOptions.builder(context, style).useDefaultLocationEngine(true).build()
        )
        lc.isLocationComponentEnabled = true
        lc.cameraMode = CameraMode.TRACKING
        lc.renderMode = RenderMode.COMPASS
        lc.zoomWhileTracking(16.0)
    }
}
