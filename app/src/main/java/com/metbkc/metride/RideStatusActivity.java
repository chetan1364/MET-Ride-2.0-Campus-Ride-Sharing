package com.metbkc.metride;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.metbkc.metride.data.repository.RideRepository;
import com.metbkc.metride.databinding.ActivityRideStatusBinding;
import com.metbkc.metride.network.dto.RideDto;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Passenger-facing ride status screen.
 * Prominently displays the ride OTP so the passenger can share it
 * verbally with the driver when they arrive at pickup.
 */
@AndroidEntryPoint
public class RideStatusActivity extends AppCompatActivity {

    private ActivityRideStatusBinding binding;

    @javax.inject.Inject
    RideRepository rideRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRideStatusBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Toolbar back navigation
        binding.toolbarRideStatus.setNavigationOnClickListener(v -> finish());

        // Intent extras
        String role     = getIntent().getStringExtra("USER_ROLE");
        String rideId   = getIntent().getStringExtra("RIDE_ID");
        String otp      = getIntent().getStringExtra("RIDE_OTP");
        String origin   = getIntent().getStringExtra("ORIGIN");
        String dest     = getIntent().getStringExtra("DESTINATION");
        String vehicle  = getIntent().getStringExtra("VEHICLE_INFO");

        if (role == null) role = "Passenger";

        if ("Driver".equalsIgnoreCase(role)) {
            binding.statusHeader.setText("Trip in Progress");
            String details = "Picking up passenger"
                    + (origin != null ? " from " + origin : "")
                    + (dest   != null ? "\nDestination: " + dest : "");
            binding.tripDetailsText.setText(details);
            binding.btnCancelRide.setText("End Trip");
            binding.cardRideOtp.setVisibility(View.GONE);
        } else {
            binding.statusHeader.setText("Driver on the way!");
            String details = "Your MET Ride is arriving shortly."
                    + (vehicle != null ? "\nVehicle: " + vehicle : "")
                    + (origin  != null ? "\nPickup: " + origin   : "");
            binding.tripDetailsText.setText(details);
            binding.btnCancelRide.setText("Cancel Ride");

            // Show OTP prominently if provided
            if (otp != null && !otp.isEmpty()) {
                showOtp(otp);
            }
        }

        // If rideId is available, load live ride data to get fresh status & OTP
        if (rideId != null && !rideId.isEmpty()) {
            rideRepository.getRideById(rideId).observe(this, result -> {
                if (result != null && result.data != null) {
                    RideDto.RideData rideData = result.data;
                    if (rideData.otp != null && !rideData.otp.isEmpty() && !"Driver".equalsIgnoreCase(getIntent().getStringExtra("USER_ROLE"))) {
                        showOtp(rideData.otp);
                    }
                    if (rideData.status != null) {
                        if ("active".equalsIgnoreCase(rideData.status) || "in_progress".equalsIgnoreCase(rideData.status)) {
                            binding.statusHeader.setText("Ride in Progress");
                        } else if ("completed".equalsIgnoreCase(rideData.status)) {
                            binding.statusHeader.setText("Ride Completed");
                            binding.btnCancelRide.setVisibility(View.GONE);
                        } else if ("cancelled".equalsIgnoreCase(rideData.status)) {
                            binding.statusHeader.setText("Ride Cancelled");
                            binding.btnCancelRide.setVisibility(View.GONE);
                        }
                    }
                }
            });
        }

        final String finalRideId = rideId;
        final String userRole = role;
        binding.btnCancelRide.setOnClickListener(v -> {
            if (finalRideId != null && !finalRideId.isEmpty()) {
                binding.btnCancelRide.setEnabled(false);
                String reason = "Driver".equalsIgnoreCase(userRole) ? "Driver ended trip" : "Passenger cancelled";
                rideRepository.cancelRide(finalRideId, reason).observe(this, res -> {
                    binding.btnCancelRide.setEnabled(true);
                    if (res != null && res.isSuccess()) {
                        Snackbar.make(binding.getRoot(), res.data != null ? res.data : "Ride cancelled", Snackbar.LENGTH_SHORT).show();
                        finish();
                    } else if (res != null && res.isError()) {
                        Snackbar.make(binding.getRoot(), res.message != null ? res.message : "Failed to cancel", Snackbar.LENGTH_LONG).show();
                    }
                });
            } else {
                finish();
            }
        });
    }

    private void showOtp(String otp) {
        binding.cardRideOtp.setVisibility(View.VISIBLE);
        binding.tvRideOtp.setText(spaceDigits(otp));
        binding.tvRideOtp.setOnLongClickListener(v -> {
            copyOtpToClipboard(otp);
            return true;
        });
        binding.btnCopyOtp.setOnClickListener(v -> copyOtpToClipboard(otp));
    }

    private void copyOtpToClipboard(String otp) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Ride OTP", otp));
        }
        Snackbar.make(binding.getRoot(), "OTP copied to clipboard", Snackbar.LENGTH_SHORT).show();
    }

    /** Inserts a space between every digit: "582914" → "5 8 2 9 1 4" */
    private String spaceDigits(String otp) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < otp.length(); i++) {
            if (i > 0) sb.append(' ');
            sb.append(otp.charAt(i));
        }
        return sb.toString();
    }
}