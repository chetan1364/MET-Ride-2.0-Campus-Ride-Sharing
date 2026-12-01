package com.metbkc.metride.util;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.Log;

import androidx.core.content.ContextCompat;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Defensive utility helper for OSMDroid maps.
 * Guards against:
 * 1. Missing or illegal cache path / user-agent on Android 14+ (targetSdk 36).
 * 2. NaN, 0,0, or out-of-range coordinates.
 * 3. Identical or near-identical points passed to BoundingBox (centers at zoom 16 instead).
 * 4. MapView usage before measure / layout passes.
 * 5. Accidental crashes caused by Marker or Polyline info windows.
 */
public final class OsmMapHelper {

    private static final String TAG = "OsmMapHelper";
    public static final double DEFAULT_MET_LAT = 20.0076;
    public static final double DEFAULT_MET_LNG = 73.7645;
    public static final double SAME_LOCATION_THRESHOLD = 0.0005; // ~50 meters

    private static volatile boolean sInitialized = false;

    private OsmMapHelper() {}

    /**
     * Initializes osmdroid configuration safely: sets a unique user-agent and sets
     * osmdroid base and tile cache paths inside the app's internal cache directory.
     * Prevents HTTP 403 tile blocking and SecurityExceptions on Android 14+/targetSdk 36.
     */
    public static void initializeConfiguration(Context context) {
        if (context == null) return;
        try {
            Context appContext = context.getApplicationContext();
            Configuration.getInstance().setUserAgentValue(appContext.getPackageName() + "/1.0");

            File osmdroidBasePath = new File(appContext.getCacheDir(), "osmdroid");
            File osmdroidTileCache = new File(osmdroidBasePath, "tiles");
            if (!osmdroidTileCache.exists()) {
                //noinspection ResultOfMethodCallIgnored
                osmdroidTileCache.mkdirs();
            }
            Configuration.getInstance().setOsmdroidBasePath(osmdroidBasePath);
            Configuration.getInstance().setOsmdroidTileCache(osmdroidTileCache);
            sInitialized = true;
            Log.d(TAG, "OSMDroid configuration initialized successfully");
        } catch (Throwable t) {
            Log.e(TAG, "Failed initializing osmdroid configuration", t);
        }
    }

    /**
     * Validates whether a latitude / longitude pair is finite, non-NaN,
     * within geographic limits (-90..90, -180..180), and not "Null Island" (0,0).
     */
    public static boolean isValidCoordinate(double lat, double lng) {
        if (Double.isNaN(lat) || Double.isNaN(lng) || Double.isInfinite(lat) || Double.isInfinite(lng)) {
            return false;
        }
        if (lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) {
            return false;
        }
        return Math.abs(lat) > 0.0001 || Math.abs(lng) > 0.0001;
    }

    /**
     * Checks if two coordinate locations are identical or close enough to trigger degenerate bounds.
     */
    public static boolean isSameLocation(double lat1, double lng1, double lat2, double lng2) {
        return Math.abs(lat1 - lat2) < SAME_LOCATION_THRESHOLD && Math.abs(lng1 - lng2) < SAME_LOCATION_THRESHOLD;
    }

    /**
     * Configures a MapView with standard crash-safe settings.
     */
    public static void setupMapView(MapView mapView) {
        if (mapView == null) return;
        try {
            if (!sInitialized && mapView.getContext() != null) {
                initializeConfiguration(mapView.getContext());
            }
            mapView.setTileSource(TileSourceFactory.MAPNIK);
            mapView.setMultiTouchControls(true);
            mapView.setBuiltInZoomControls(false);
            mapView.setHorizontalMapRepetitionEnabled(false);
            mapView.setVerticalMapRepetitionEnabled(false);
        } catch (Throwable t) {
            Log.e(TAG, "Failed setting up MapView", t);
        }
    }

    /**
     * Adds or updates a marker on the map safely without info window popup crashes.
     */
    public static Marker addMarker(MapView mapView, double lat, double lng, String title, int iconResId) {
        if (mapView == null || !isValidCoordinate(lat, lng)) return null;
        try {
            Marker marker = new Marker(mapView);
            marker.setPosition(new GeoPoint(lat, lng));
            if (title != null) marker.setTitle(title);
            if (iconResId != 0 && mapView.getContext() != null) {
                Drawable d = ContextCompat.getDrawable(mapView.getContext(), iconResId);
                if (d != null) {
                    marker.setIcon(d);
                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                }
            }
            disableInfoWindow(marker);
            mapView.getOverlays().add(marker);
            return marker;
        } catch (Throwable t) {
            Log.e(TAG, "Failed adding marker", t);
            return null;
        }
    }

    /**
     * Draws a defensive polyline between two coordinate points on the map.
     */
    public static Polyline drawRouteLine(MapView mapView, double lat1, double lng1, double lat2, double lng2, int colorInt, float strokeWidthPx) {
        if (mapView == null || !isValidCoordinate(lat1, lng1) || !isValidCoordinate(lat2, lng2)) return null;
        try {
            Polyline polyline = new Polyline(mapView);
            List<GeoPoint> points = new ArrayList<>();
            points.add(new GeoPoint(lat1, lng1));
            points.add(new GeoPoint(lat2, lng2));
            polyline.setPoints(points);
            polyline.setColor(colorInt);
            polyline.setWidth(strokeWidthPx > 0 ? strokeWidthPx : 6f);
            disableInfoWindow(polyline);
            mapView.getOverlays().add(polyline);
            return polyline;
        } catch (Throwable t) {
            Log.e(TAG, "Failed drawing route line", t);
            return null;
        }
    }

    /**
     * Centers or zooms MapView to enclose two points.
     * If origin ≈ destination (or points are identical), it safely centers at zoom 16
     * instead of passing degenerate bounds to zoomToBoundingBox.
     * If MapView has not completed layout yet, it defers execution via post().
     */
    public static void zoomToFitPoints(MapView mapView, double lat1, double lng1, double lat2, double lng2, int paddingPx) {
        if (mapView == null) return;

        try {
            boolean valid1 = isValidCoordinate(lat1, lng1);
            boolean valid2 = isValidCoordinate(lat2, lng2);

            if (!valid1 && !valid2) {
                // Fallback to MET BKC campus default
                mapView.getController().setZoom(16.0);
                mapView.getController().setCenter(new GeoPoint(DEFAULT_MET_LAT, DEFAULT_MET_LNG));
                return;
            }

            if (!valid1) {
                mapView.getController().setZoom(16.0);
                mapView.getController().setCenter(new GeoPoint(lat2, lng2));
                return;
            }

            if (!valid2 || isSameLocation(lat1, lng1, lat2, lng2)) {
                // Origin ≈ destination: center at zoom 16 instead of zoomToBoundingBox
                mapView.getController().setZoom(16.0);
                mapView.getController().setCenter(new GeoPoint(lat1, lng1));
                return;
            }

            // Guard against unmeasured MapView layout
            if (mapView.getWidth() == 0 || mapView.getHeight() == 0) {
                mapView.post(() -> zoomToFitPoints(mapView, lat1, lng1, lat2, lng2, paddingPx));
                return;
            }

            double north = Math.max(lat1, lat2);
            double south = Math.min(lat1, lat2);
            double east = Math.max(lng1, lng2);
            double west = Math.min(lng1, lng2);

            BoundingBox box = new BoundingBox(north, east, south, west);
            mapView.zoomToBoundingBox(box, true, paddingPx);
        } catch (Throwable t) {
            Log.e(TAG, "Failed zoomToFitPoints", t);
            try {
                if (isValidCoordinate(lat1, lng1)) {
                    mapView.getController().setCenter(new GeoPoint(lat1, lng1));
                    mapView.getController().setZoom(15.0);
                }
            } catch (Throwable ignored) {}
        }
    }

    /**
     * Disables marker info window to prevent crashes on tap.
     */
    public static void disableInfoWindow(Marker marker) {
        if (marker == null) return;
        try {
            marker.setInfoWindow(null);
            marker.setOnMarkerClickListener((m, v) -> true); // consumes click without launching info window
        } catch (Throwable t) {
            Log.e(TAG, "Failed disabling marker info window", t);
        }
    }

    /**
     * Disables polyline info window to prevent crashes on tap.
     */
    public static void disableInfoWindow(Polyline polyline) {
        if (polyline == null) return;
        try {
            polyline.setInfoWindow(null);
            polyline.setOnClickListener((p, v, event) -> true);
        } catch (Throwable t) {
            Log.e(TAG, "Failed disabling polyline info window", t);
        }
    }
}
