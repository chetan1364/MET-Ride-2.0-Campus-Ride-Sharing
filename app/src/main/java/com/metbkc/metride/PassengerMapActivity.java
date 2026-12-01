package com.metbkc.metride;

import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.metbkc.metride.databinding.ActivityPassengerMapBinding;
import com.metbkc.metride.util.OsmMapHelper;

import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.Locale;

/**
 * Passenger map screen.
 * Shows pickup marker, drop-off marker, and route polyline between them.
 * Resilient OpenStreetMap rendering via OSMDroid with fallback retry state.
 */
public class PassengerMapActivity extends AppCompatActivity {

    private static final String TAG = "PassengerMap";

    private ActivityPassengerMapBinding binding;

    private Marker pickupMarker;
    private Marker dropMarker;
    private Polyline routePolyline;

    // Intent extras
    private double pickupLat, pickupLng;
    private double dropLat,   dropLng;
    private String pickupName, dropName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            OsmMapHelper.initializeConfiguration(this);
            binding = ActivityPassengerMapBinding.inflate(getLayoutInflater());
            setContentView(binding.getRoot());
        } catch (Throwable t) {
            Log.e(TAG, "Layout inflation error in PassengerMapActivity", t);
            return;
        }

        // Read intent extras (defaults: MET BKC Nashik)
        pickupLat  = getIntent().getDoubleExtra("PICKUP_LAT",  20.0059);
        pickupLng  = getIntent().getDoubleExtra("PICKUP_LNG",  73.7898);
        dropLat    = getIntent().getDoubleExtra("DROP_LAT",    20.0110);
        dropLng    = getIntent().getDoubleExtra("DROP_LNG",    73.7950);
        pickupName = getIntent().getStringExtra("PICKUP_NAME");
        dropName   = getIntent().getStringExtra("DROP_NAME");
        if (pickupName == null) pickupName = "Pickup";
        if (dropName   == null) dropName   = "Drop-off";

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnConfirmLocation.setOnClickListener(v -> {
            Intent result = new Intent();
            result.putExtra("PICKUP_LAT", pickupLat);
            result.putExtra("PICKUP_LNG", pickupLng);
            result.putExtra("DROP_LAT", dropLat);
            result.putExtra("DROP_LNG", dropLng);
            setResult(RESULT_OK, result);
            finish();
        });

        if (binding.layoutMapFallback != null && binding.layoutMapFallback.btnRetryMap != null) {
            binding.layoutMapFallback.btnRetryMap.setOnClickListener(v -> initAndRenderMap());
        }

        initAndRenderMap();
    }

    private void initAndRenderMap() {
        if (binding == null || binding.osmMapView == null) return;
        try {
            OsmMapHelper.setupMapView(binding.osmMapView);
            renderRouteAndMarkers();
            hideMapFallback();
        } catch (Throwable t) {
            Log.e(TAG, "Failed initializing passenger map", t);
            showMapFallback();
        }
    }

    private void showMapFallback() {
        if (binding == null) return;
        if (binding.osmMapView != null) binding.osmMapView.setVisibility(View.INVISIBLE);
        if (binding.layoutMapFallback != null && binding.layoutMapFallback.getRoot() != null) {
            binding.layoutMapFallback.getRoot().setVisibility(View.VISIBLE);
        }
    }

    private void hideMapFallback() {
        if (binding == null) return;
        if (binding.osmMapView != null) binding.osmMapView.setVisibility(View.VISIBLE);
        if (binding.layoutMapFallback != null && binding.layoutMapFallback.getRoot() != null) {
            binding.layoutMapFallback.getRoot().setVisibility(View.GONE);
        }
    }

    private void renderRouteAndMarkers() {
        if (binding == null || binding.osmMapView == null) return;

        try {
            binding.osmMapView.getOverlays().clear();

            boolean validPickup = OsmMapHelper.isValidCoordinate(pickupLat, pickupLng);
            boolean validDrop   = OsmMapHelper.isValidCoordinate(dropLat, dropLng);

            if (validPickup) {
                pickupMarker = OsmMapHelper.addMarker(
                        binding.osmMapView,
                        pickupLat, pickupLng,
                        "📍 " + pickupName,
                        R.drawable.ic_marker_pickup
                );
            }

            if (validDrop) {
                dropMarker = OsmMapHelper.addMarker(
                        binding.osmMapView,
                        dropLat, dropLng,
                        "🏁 " + dropName,
                        R.drawable.ic_marker_destination
                );
            }

            if (validPickup && validDrop) {
                int color = ContextCompat.getColor(this, R.color.cherry_primary);
                routePolyline = OsmMapHelper.drawRouteLine(
                        binding.osmMapView,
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
                binding.tvDistance.setText(String.format(Locale.getDefault(), "%.1f km", distKm));
                binding.tvEta.setText(etaMin + " min");
            }

            OsmMapHelper.zoomToFitPoints(binding.osmMapView, pickupLat, pickupLng, dropLat, dropLng, 120);
            binding.osmMapView.invalidate();
            binding.tvRouteLabel.setText(pickupName + " → " + dropName);
        } catch (Throwable t) {
            Log.e(TAG, "Error rendering passenger route and markers", t);
            showMapFallback();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (binding != null && binding.osmMapView != null) {
            try {
                binding.osmMapView.onResume();
            } catch (Throwable t) {
                Log.e(TAG, "osmMapView.onResume error", t);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (binding != null && binding.osmMapView != null) {
            try {
                binding.osmMapView.onPause();
            } catch (Throwable t) {
                Log.e(TAG, "osmMapView.onPause error", t);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (binding != null && binding.osmMapView != null) {
            try {
                binding.osmMapView.onDetach();
            } catch (Throwable t) {
                Log.e(TAG, "osmMapView.onDetach error", t);
            }
        }
    }
}
