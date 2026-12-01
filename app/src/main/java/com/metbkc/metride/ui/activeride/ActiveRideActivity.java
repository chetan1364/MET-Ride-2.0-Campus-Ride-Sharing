package com.metbkc.metride.ui.activeride;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.RatingBar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.metbkc.metride.R;
import com.metbkc.metride.databinding.ActivityActiveRideBinding;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.util.OsmMapHelper;
import com.metbkc.metride.util.ViewUtils;

import org.json.JSONObject;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ActiveRideActivity extends AppCompatActivity {

    private static final String TAG = "ActiveRideActivity";

    private ActivityActiveRideBinding binding;
    private ActiveRideViewModel viewModel;
    private String rideId;

    private Marker driverMarker;
    private Marker pickupMarker;
    private Marker dropoffMarker;
    private Polyline routePolyline;

    private double originLat = OsmMapHelper.DEFAULT_MET_LAT;
    private double originLng = OsmMapHelper.DEFAULT_MET_LNG;
    private double destLat   = OsmMapHelper.DEFAULT_MET_LAT;
    private double destLng   = OsmMapHelper.DEFAULT_MET_LNG;
    private String originName = "Pickup Point";
    private String destName   = "Destination";

    /** Reference to the currently-shown OTP sheet */
    private OtpVerifyBottomSheet otpSheet;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            OsmMapHelper.initializeConfiguration(this);
            binding = ActivityActiveRideBinding.inflate(getLayoutInflater());
            setContentView(binding.getRoot());
        } catch (Throwable t) {
            Log.e(TAG, "Layout inflation error in ActiveRideActivity", t);
            // Even if binding fails to inflate normally, do not crash abruptly
            return;
        }

        viewModel = new ViewModelProvider(this).get(ActiveRideViewModel.class);
        rideId = getIntent().getStringExtra("RIDE_ID");

        initMap();
        setupListeners();
        observeViewModel();

        if (rideId != null && !rideId.trim().isEmpty()) {
            viewModel.initRide(rideId);
        } else {
            Log.w(TAG, "No RIDE_ID provided in Intent extras");
            updateMapMarkers();
        }
    }

    private void initMap() {
        if (binding == null || binding.osmMapView == null) return;
        try {
            OsmMapHelper.setupMapView(binding.osmMapView);
            hideMapFallback();
        } catch (Throwable t) {
            Log.e(TAG, "Error initializing OSM MapView", t);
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

    private void retryMap() {
        initMap();
        updateMapMarkers();
    }

    private void setupListeners() {
        if (binding == null) return;

        binding.btnActiveBack.setOnClickListener(v -> finish());
        binding.btnActiveSos.setOnClickListener(v -> showSosDialog());

        // "Verify OTP" button opens bottom sheet
        binding.btnVerifyOtp.setOnClickListener(v -> showOtpBottomSheet());

        binding.btnCompleteRide.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("End Ride")
                    .setMessage("Are you sure you want to mark this ride as completed?")
                    .setPositiveButton("Complete", (d, w) -> {
                        if (rideId != null) {
                            binding.btnCompleteRide.setEnabled(false);
                            viewModel.completeRide(rideId);
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        if (binding.layoutMapFallback != null && binding.layoutMapFallback.btnRetryMap != null) {
            binding.layoutMapFallback.btnRetryMap.setOnClickListener(v -> retryMap());
        }
    }

    private void showOtpBottomSheet() {
        if (isFinishing() || isDestroyed()) return;
        if (otpSheet != null && otpSheet.isAdded()) return;
        otpSheet = OtpVerifyBottomSheet.newInstance();
        otpSheet.setOtpVerifyListener(otp -> {
            if (rideId != null) {
                viewModel.verifyOtp(rideId, otp);
            }
        });
        otpSheet.show(getSupportFragmentManager(), OtpVerifyBottomSheet.TAG);
    }

    private void observeViewModel() {
        viewModel.getRideDetails().observe(this, result -> {
            if (binding == null || isFinishing() || isDestroyed()) return;
            if (result == null || !result.isSuccess()) return;
            RideDto.RideData ride = result.getData();
            if (ride == null) return;

            // Safe UI population: even if map fails, ride info & OTP card are visible
            originName = ride.origin != null && !ride.origin.trim().isEmpty() ? ride.origin : "Pickup Point";
            destName   = ride.destination != null && !ride.destination.trim().isEmpty() ? ride.destination : "MET BKC";
            binding.tvActiveRoute.setText(originName + " → " + destName);
            binding.tvActiveDriverDetails.setText("Driver: " + (ride.driverName != null ? ride.driverName : "Campus Member"));
            binding.tvActiveFare.setText(ride.fare > 0 ? String.format(Locale.getDefault(), "₹%.0f", ride.fare) : "Free");

            String currentUserId = viewModel.getCurrentUserId();
            boolean isDriver = (ride.driverId != null && ride.driverId.equals(currentUserId))
                    || "active".equalsIgnoreCase(ride.status) && (ride.passengers != null && !ride.passengers.isEmpty());

            if (isDriver) {
                binding.layoutDriverOtpInput.setVisibility(View.VISIBLE);
                binding.cardPassengerOtp.setVisibility(View.GONE);
                binding.btnCompleteRide.setVisibility(View.VISIBLE);
            } else {
                binding.layoutDriverOtpInput.setVisibility(View.GONE);
                binding.btnCompleteRide.setVisibility(View.GONE);

                if (ride.otp != null && !ride.otp.isEmpty()) {
                    binding.cardPassengerOtp.setVisibility(View.VISIBLE);
                    binding.tvPassengerOtp.setText(spaceDigits(ride.otp));
                } else {
                    binding.cardPassengerOtp.setVisibility(View.GONE);
                }
            }

            if (OsmMapHelper.isValidCoordinate(ride.originLat, ride.originLng)) {
                originLat = ride.originLat;
                originLng = ride.originLng;
            }
            if (OsmMapHelper.isValidCoordinate(ride.destinationLat, ride.destinationLng)) {
                destLat = ride.destinationLat;
                destLng = ride.destinationLng;
            }

            try {
                updateMapMarkers();
            } catch (Throwable t) {
                Log.e(TAG, "Map marker update failure", t);
                showMapFallback();
            }
        });

        viewModel.getDriverLocationLive().observe(this, json -> {
            if (binding == null || isFinishing() || isDestroyed() || json == null) return;
            try {
                double lat = json.optDouble("latitude", 0);
                double lng = json.optDouble("longitude", 0);
                if (OsmMapHelper.isValidCoordinate(lat, lng)) {
                    updateDriverLocation(lat, lng);
                    binding.tvLiveStatus.setText("Driver Live In-Transit");
                }
            } catch (Throwable t) {
                Log.e(TAG, "Error observing driver live location", t);
            }
        });

        viewModel.getVerifyOtpResult().observe(this, result -> {
            if (binding == null || isFinishing() || isDestroyed() || result == null) return;
            if (result.isSuccess()) {
                if (otpSheet != null) otpSheet.onVerifySuccess();
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "OTP verified! Ride started.");
                binding.layoutDriverOtpInput.setVisibility(View.GONE);
                binding.tvLiveStatus.setText("Ride in progress");
            } else if (result.isError()) {
                if (otpSheet != null && otpSheet.isAdded()) {
                    otpSheet.onVerifyFailure(result.getMessage());
                } else {
                    ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
                }
            }
        });

        viewModel.getCompleteRideResult().observe(this, result -> {
            if (binding == null || isFinishing() || isDestroyed() || result == null) return;
            binding.btnCompleteRide.setEnabled(true);
            if (result.isSuccess()) {
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "Ride marked as completed!");
                showRatingDialog();
            } else if (result.isError()) {
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });

        viewModel.getRatingResult().observe(this, result -> {
            if (binding == null || isFinishing() || isDestroyed() || result == null) return;
            if (result.isSuccess()) {
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "Thank you for rating!");
                finish();
            } else if (result.isError()) {
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });

        viewModel.getSosResult().observe(this, result -> {
            if (binding == null || isFinishing() || isDestroyed() || result == null) return;
            if (result.isSuccess()) {
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "SOS emergency alert broadcasted!");
            } else if (result.isError()) {
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });
    }

    private void updateMapMarkers() {
        if (binding == null || binding.osmMapView == null) return;

        try {
            binding.osmMapView.getOverlays().clear();

            boolean validOrigin = OsmMapHelper.isValidCoordinate(originLat, originLng);
            boolean validDest   = OsmMapHelper.isValidCoordinate(destLat, destLng);

            // Pickup Marker
            if (validOrigin) {
                pickupMarker = OsmMapHelper.addMarker(
                        binding.osmMapView,
                        originLat, originLng,
                        "📍 " + originName,
                        R.drawable.ic_marker_pickup
                );
            }

            // Dropoff Marker
            if (validDest) {
                dropoffMarker = OsmMapHelper.addMarker(
                        binding.osmMapView,
                        destLat, destLng,
                        "🏁 " + destName,
                        R.drawable.ic_marker_destination
                );
            }

            // Route Polyline
            if (validOrigin && validDest) {
                int cherryColor = ContextCompat.getColor(this, R.color.cherry_primary);
                routePolyline = OsmMapHelper.drawRouteLine(
                        binding.osmMapView,
                        originLat, originLng,
                        destLat, destLng,
                        cherryColor,
                        8f
                );
            }

            // Driver Marker (defaults to pickup initially)
            if (validOrigin) {
                driverMarker = OsmMapHelper.addMarker(
                        binding.osmMapView,
                        originLat, originLng,
                        "🚗 Driver",
                        R.drawable.ic_marker_driver
                );
            }

            OsmMapHelper.zoomToFitPoints(binding.osmMapView, originLat, originLng, destLat, destLng, 140);
            binding.osmMapView.invalidate();
            hideMapFallback();
        } catch (Throwable t) {
            Log.e(TAG, "Error in updateMapMarkers", t);
            showMapFallback();
        }
    }

    private void updateDriverLocation(double lat, double lng) {
        if (binding == null || binding.osmMapView == null) return;
        try {
            if (driverMarker != null) {
                driverMarker.setPosition(new GeoPoint(lat, lng));
            } else {
                driverMarker = OsmMapHelper.addMarker(
                        binding.osmMapView,
                        lat, lng,
                        "🚗 Driver",
                        R.drawable.ic_marker_driver
                );
            }
            binding.osmMapView.invalidate();
        } catch (Throwable t) {
            Log.e(TAG, "Error updating driver location marker", t);
        }
    }

    private String spaceDigits(String otp) {
        if (otp == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < otp.length(); i++) {
            if (i > 0) sb.append(' ');
            sb.append(otp.charAt(i));
        }
        return sb.toString();
    }

    private void showSosDialog() {
        if (isFinishing() || isDestroyed()) return;
        new AlertDialog.Builder(this)
                .setTitle("🚨 Emergency SOS")
                .setMessage("Broadcast immediate alert to campus security & MET authorities?")
                .setPositiveButton("CONFIRM", (d, w) -> viewModel.triggerSos(originLat, originLng))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showRatingDialog() {
        if (isFinishing() || isDestroyed()) return;
        View view = getLayoutInflater().inflate(R.layout.dialog_rate_ride, null);
        RatingBar ratingBar = view.findViewById(R.id.dialogRatingBar);
        EditText etReview = view.findViewById(R.id.etReview);

        new AlertDialog.Builder(this)
                .setTitle("Rate Your Ride")
                .setView(view)
                .setCancelable(false)
                .setPositiveButton("Submit", (d, w) -> {
                    int rating = (int) ratingBar.getRating();
                    String review = etReview.getText().toString().trim();
                    if (rideId != null) {
                        viewModel.rateRide(rideId, rating > 0 ? rating : 5, review);
                    }
                })
                .show();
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
