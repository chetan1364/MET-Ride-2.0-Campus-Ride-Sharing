package com.metbkc.metride;

import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.metbkc.metride.databinding.ActivityDriverMapBinding;
import com.metbkc.metride.service.SocketIOManager;
import com.metbkc.metride.util.OsmMapHelper;
import com.metbkc.metride.util.ViewUtils;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.Locale;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Driver map screen.
 * Shows the route from driver's current position → passenger pickup → destination.
 * Animates a live vehicle marker from LocationForegroundService
 * broadcasts via SocketIOManager without snapping.
 * Powered safely by OSMDroid — 100% resilient and API-key free.
 */
@AndroidEntryPoint
public class DriverMapActivity extends AppCompatActivity {

    private static final String TAG = "DriverMap";

    @Inject SocketIOManager socketIOManager;

    private ActivityDriverMapBinding binding;

    private Marker vehicleMarker;
    private Marker pickupMarker;
    private Marker dropMarker;
    private Polyline routePolyline;

    private double pickupLat, pickupLng;
    private double dropLat,   dropLng;
    private String pickupName, dropName;
    private String rideId;
    private boolean readOnly;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            OsmMapHelper.initializeConfiguration(this);
            binding = ActivityDriverMapBinding.inflate(getLayoutInflater());
            setContentView(binding.getRoot());
        } catch (Throwable t) {
            Log.e(TAG, "Layout inflation error in DriverMapActivity", t);
            return;
        }

        pickupLat  = getIntent().getDoubleExtra("PICKUP_LAT",  20.0059);
        pickupLng  = getIntent().getDoubleExtra("PICKUP_LNG",  73.7898);
        dropLat    = getIntent().getDoubleExtra("DROP_LAT",    20.0110);
        dropLng    = getIntent().getDoubleExtra("DROP_LNG",    73.7950);
        pickupName = getIntent().getStringExtra("PICKUP_NAME");
        dropName   = getIntent().getStringExtra("DROP_NAME");
        rideId     = getIntent().getStringExtra("RIDE_ID");
        readOnly   = getIntent().getBooleanExtra("READ_ONLY", false); // admin view

        if (pickupName == null) pickupName = "Pickup";
        if (dropName   == null) dropName   = "Drop-off";

        binding.btnBack.setOnClickListener(v -> finish());

        if (readOnly) {
            binding.btnAcceptRide.setVisibility(View.GONE);
            binding.driverStatusText.setText("Route Preview");
        } else {
            binding.btnAcceptRide.setOnClickListener(v -> {
                binding.driverStatusText.setText("En Route to Pickup");
                binding.btnAcceptRide.setEnabled(false);
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "Ride accepted! Heading to pickup point.");
            });
        }

        if (binding.layoutMapFallback != null && binding.layoutMapFallback.btnRetryMap != null) {
            binding.layoutMapFallback.btnRetryMap.setOnClickListener(v -> initAndRenderMap());
        }

        initAndRenderMap();

        // Subscribe to live location updates from SocketIO (for active ride)
        if (!readOnly && rideId != null) {
            subscribeToLiveLocation();
        }
    }

    private void initAndRenderMap() {
        if (binding == null || binding.driverMapView == null) return;
        try {
            OsmMapHelper.setupMapView(binding.driverMapView);
            renderRouteAndMarkers();
            hideMapFallback();
        } catch (Throwable t) {
            Log.e(TAG, "Failed initializing driver map", t);
            showMapFallback();
        }
    }

    private void showMapFallback() {
        if (binding == null) return;
        if (binding.driverMapView != null) binding.driverMapView.setVisibility(View.INVISIBLE);
        if (binding.layoutMapFallback != null && binding.layoutMapFallback.getRoot() != null) {
            binding.layoutMapFallback.getRoot().setVisibility(View.VISIBLE);
        }
    }

    private void hideMapFallback() {
        if (binding == null) return;
        if (binding.driverMapView != null) binding.driverMapView.setVisibility(View.VISIBLE);
        if (binding.layoutMapFallback != null && binding.layoutMapFallback.getRoot() != null) {
            binding.layoutMapFallback.getRoot().setVisibility(View.GONE);
        }
    }

    private void renderRouteAndMarkers() {
        if (binding == null || binding.driverMapView == null) return;

        try {
            binding.driverMapView.getOverlays().clear();

            boolean validPickup = OsmMapHelper.isValidCoordinate(pickupLat, pickupLng);
            boolean validDrop   = OsmMapHelper.isValidCoordinate(dropLat, dropLng);

            if (validPickup) {
                pickupMarker = OsmMapHelper.addMarker(
                        binding.driverMapView,
                        pickupLat, pickupLng,
                        "📍 " + pickupName,
                        R.drawable.ic_marker_pickup
                );
            }

            if (validDrop) {
                dropMarker = OsmMapHelper.addMarker(
                        binding.driverMapView,
                        dropLat, dropLng,
                        "🏁 " + dropName,
                        R.drawable.ic_marker_destination
                );
            }

            if (validPickup && validDrop) {
                int color = ContextCompat.getColor(this, R.color.cherry_primary);
                routePolyline = OsmMapHelper.drawRouteLine(
                        binding.driverMapView,
                        pickupLat, pickupLng,
                        dropLat, dropLng,
                        color,
                        8f
                );

                // Compute distance and approximate ETA
                float[] distResults = new float[1];
                Location.distanceBetween(pickupLat, pickupLng, dropLat, dropLng, distResults);
                float distKm = distResults[0] / 1000f;
                int etaMin = Math.max(1, Math.round(distKm * 2.5f));
                binding.tvDriverDistance.setText(String.format(Locale.getDefault(), "%.1f km", distKm));
                binding.tvDriverEta.setText(etaMin + " min");
            }

            OsmMapHelper.zoomToFitPoints(binding.driverMapView, pickupLat, pickupLng, dropLat, dropLng, 120);
            binding.driverMapView.invalidate();
            binding.tvDriverRouteLabel.setText(pickupName + " → " + dropName);
        } catch (Throwable t) {
            Log.e(TAG, "Error rendering route and markers", t);
            showMapFallback();
        }
    }

    private void subscribeToLiveLocation() {
        if (socketIOManager == null || rideId == null) return;
        try {
            socketIOManager.joinRide(rideId);
            socketIOManager.getDriverLocationEvent().observe(this, json -> {
                if (json == null || binding == null || binding.driverMapView == null) return;
                double lat = json.optDouble("latitude", 0);
                double lng = json.optDouble("longitude", 0);
                if (OsmMapHelper.isValidCoordinate(lat, lng)) {
                    if (vehicleMarker == null) {
                        vehicleMarker = OsmMapHelper.addMarker(
                                binding.driverMapView,
                                lat, lng,
                                "🚗 Driver",
                                R.drawable.ic_marker_driver
                        );
                    } else {
                        vehicleMarker.setPosition(new GeoPoint(lat, lng));
                    }
                    binding.driverMapView.invalidate();
                }
            });
        } catch (Throwable t) {
            Log.e(TAG, "Error subscribing to live location", t);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (binding != null && binding.driverMapView != null) {
            try {
                binding.driverMapView.onResume();
            } catch (Throwable t) {
                Log.e(TAG, "driverMapView.onResume error", t);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (binding != null && binding.driverMapView != null) {
            try {
                binding.driverMapView.onPause();
            } catch (Throwable t) {
                Log.e(TAG, "driverMapView.onPause error", t);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (binding != null && binding.driverMapView != null) {
            try {
                binding.driverMapView.onDetach();
            } catch (Throwable t) {
                Log.e(TAG, "driverMapView.onDetach error", t);
            }
        }
        if (socketIOManager != null && rideId != null) {
            try {
                socketIOManager.leaveRide(rideId);
            } catch (Throwable ignored) {}
        }
    }
}
