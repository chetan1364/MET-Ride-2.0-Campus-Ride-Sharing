package com.metbkc.metride.ui.postride;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.metbkc.metride.R;
import com.metbkc.metride.databinding.FragmentPostRideBinding;
import com.metbkc.metride.util.ViewUtils;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class PostRideFragment extends Fragment {

    private FragmentPostRideBinding binding;
    private PostRideViewModel viewModel;

    @javax.inject.Inject
    com.metbkc.metride.data.local.TokenPrefs tokenPrefs;

    @Override
    public void onResume() {
        super.onResume();
        if (tokenPrefs != null && !tokenPrefs.isVerified()) {
            showVerificationDialog();
        }
    }

    private void showVerificationDialog() {
        if (!isAdded()) return;
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Verification Required")
                .setMessage("Please upload your college ID and fee receipt on your Profile before offering rides.")
                .setPositiveButton("Go to Profile", (d, w) -> {
                    androidx.navigation.NavController navController =
                            androidx.navigation.fragment.NavHostFragment.findNavController(this);
                    navController.navigate(com.metbkc.metride.R.id.nav_profile);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPostRideBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(PostRideViewModel.class);

        setupChips();
        setupListeners();
        observeViewModel();
    }

    private void setupChips() {
        binding.chipStation.setOnClickListener(v -> {
            binding.etOrigin.setText("Nashik Road Railway Station");
            binding.etDestination.setText("MET BKC Adgaon Campus, Nashik");
        });

        binding.chipCollegeRoad.setOnClickListener(v -> {
            binding.etOrigin.setText("College Road, Nashik");
            binding.etDestination.setText("MET BKC Adgaon Campus, Nashik");
        });

        binding.chipCBS.setOnClickListener(v -> {
            binding.etOrigin.setText("CBS Central Bus Stand, Nashik");
            binding.etDestination.setText("MET BKC Adgaon Campus, Nashik");
        });
    }

    private void setupListeners() {
        binding.etTime.setFocusable(false);
        binding.etTime.setClickable(true);
        binding.etTime.setOnClickListener(v -> showTimePicker());
        binding.tilTime.setEndIconOnClickListener(v -> showTimePicker());

        binding.btnPostRide.setOnClickListener(v -> handlePostRide());
    }

    private void showTimePicker() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        int hour = c.get(java.util.Calendar.HOUR_OF_DAY);
        int minute = c.get(java.util.Calendar.MINUTE);

        new android.app.TimePickerDialog(requireContext(), (view, selectedHour, selectedMinute) -> {
            String amPm = selectedHour >= 12 ? "PM" : "AM";
            int hour12 = selectedHour % 12;
            if (hour12 == 0) hour12 = 12;
            String timeStr = String.format(java.util.Locale.getDefault(), "Today, %02d:%02d %s", hour12, selectedMinute, amPm);
            binding.etTime.setText(timeStr);
        }, hour, minute, false).show();
    }

    private void handlePostRide() {
        if (tokenPrefs != null && !tokenPrefs.isVerified()) {
            showVerificationDialog();
            return;
        }
        ViewUtils.hideKeyboard(requireActivity());

        String origin = binding.etOrigin.getText() != null ? binding.etOrigin.getText().toString().trim() : "";
        String destination = binding.etDestination.getText() != null ? binding.etDestination.getText().toString().trim() : "";
        String time = binding.etTime.getText() != null ? binding.etTime.getText().toString().trim() : "";
        String seatsStr = binding.etSeats.getText() != null ? binding.etSeats.getText().toString().trim() : "1";
        String fareStr = binding.etFare.getText() != null ? binding.etFare.getText().toString().trim() : "0";
        String upi = binding.etUpi.getText() != null ? binding.etUpi.getText().toString().trim() : "";

        if (origin.isEmpty()) {
            binding.tilOrigin.setError("Pickup location is required");
            return;
        }
        binding.tilOrigin.setError(null);

        if (destination.isEmpty()) {
            binding.tilDestination.setError("Destination is required");
            return;
        }
        binding.tilDestination.setError(null);

        int seats = 1;
        try {
            seats = Integer.parseInt(seatsStr);
            if (seats < 1 || seats > 6) {
                binding.tilSeats.setError("Seats must be between 1 and 6");
                return;
            }
        } catch (NumberFormatException e) {
            binding.tilSeats.setError("Invalid number of seats");
            return;
        }
        binding.tilSeats.setError(null);

        double fare = 0;
        try {
            fare = Double.parseDouble(fareStr);
        } catch (NumberFormatException ignored) {}

        // Default coordinates for Nashik area
        double originLat = 19.9975;
        double originLng = 73.7898;
        double destLat = 20.0076; // MET BKC Campus
        double destLng = 73.7645;

        viewModel.postRide(origin, originLat, originLng, destination, destLat, destLng,
                time, seats, fare, upi);
    }

    private void observeViewModel() {
        viewModel.getPostRideResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result.isLoading()) {
                setLoading(true);
            } else if (result.isSuccess()) {
                setLoading(false);
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "Ride published successfully!");
                try {
                    Navigation.findNavController(requireView()).navigate(R.id.nav_dashboard);
                } catch (Exception ignored) {}
            } else if (result.isError()) {
                setLoading(false);
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.postProgressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnPostRide.setEnabled(!loading);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
