package com.metbkc.metride.ui.findride;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.metbkc.metride.R;
import com.metbkc.metride.databinding.BottomSheetRideDetailBinding;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.util.ViewUtils;

import java.util.Locale;

public class RideDetailBottomSheet extends BottomSheetDialogFragment {

    private BottomSheetRideDetailBinding binding;
    private FindRideViewModel viewModel;
    private RideDto.RideData ride;

    public static RideDetailBottomSheet newInstance(RideDto.RideData ride) {
        RideDetailBottomSheet sheet = new RideDetailBottomSheet();
        sheet.ride = ride;
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = BottomSheetRideDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireParentFragment()).get(FindRideViewModel.class);

        if (ride != null) {
            bindRideData(ride);
        }

        observeViewModel();
    }

    private void bindRideData(RideDto.RideData ride) {
        binding.tvSheetDriverName.setText(ride.driverName != null ? ride.driverName : "Campus Member");
        binding.tvSheetDriverRole.setText(String.format(Locale.getDefault(), "MET BKC Verified Member • %.1f ★", ride.driverRating > 0 ? ride.driverRating : 5.0));
        binding.tvSheetFare.setText(ride.fare > 0 ? String.format(Locale.getDefault(), "₹%.0f", ride.fare) : "Free");
        binding.tvSheetOrigin.setText("Pickup: " + (ride.origin != null ? ride.origin : "Campus Point"));
        binding.tvSheetDestination.setText("Drop: " + (ride.destination != null ? ride.destination : "MET BKC"));
        binding.tvSheetTime.setText("Departure: " + (ride.departureTime != null ? ride.departureTime : "Flexible"));

        int available = ride.seatsAvailable - ride.seatsTaken;
        binding.tvSheetSeatsAvailable.setText(available > 0 ? available + " seats left" : "Full");

        binding.btnRequestJoin.setEnabled(available > 0);
        binding.btnRequestJoin.setText(available > 0 ? "Request to Join Ride" : "Ride Full");

        binding.btnRequestJoin.setOnClickListener(v -> {
            if (ride.id != null) {
                viewModel.requestSeat(ride.id, 1);
            }
        });
    }

    private void observeViewModel() {
        viewModel.getRequestSeatResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result.isLoading()) {
                binding.sheetProgressBar.setVisibility(View.VISIBLE);
                binding.btnRequestJoin.setEnabled(false);
            } else if (result.isSuccess()) {
                binding.sheetProgressBar.setVisibility(View.GONE);
                ViewUtils.showSuccessSnackbar(requireParentFragment().requireView(), "Ride request sent to driver!");
                dismiss();
            } else if (result.isError()) {
                binding.sheetProgressBar.setVisibility(View.GONE);
                binding.btnRequestJoin.setEnabled(true);
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });
    }



    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
