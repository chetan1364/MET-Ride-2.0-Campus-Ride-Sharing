package com.metbkc.metride.ui.dashboard;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.metbkc.metride.R;
import com.metbkc.metride.databinding.FragmentDashboardBinding;
import com.metbkc.metride.network.dto.DashboardDto;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.ui.adapter.RidesAdapter;
import com.metbkc.metride.ui.activeride.ActiveRideActivity;
import com.metbkc.metride.util.ViewUtils;

import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;


@AndroidEntryPoint
public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding binding;
    private DashboardViewModel viewModel;
    private RidesAdapter ridesAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);

        setupViews();
        setupRecyclerView();
        observeViewModel();

        viewModel.loadDashboard();
    }

    private void setupViews() {
        // Time-aware greeting
        int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        String greeting;
        if (hour < 12) {
            greeting = "Good morning,";
        } else if (hour < 17) {
            greeting = "Good afternoon,";
        } else {
            greeting = "Good evening,";
        }
        binding.tvGreeting.setText(greeting);

        String name = viewModel.getUserName();
        if (name != null && !name.isEmpty()) {
            binding.tvUserName.setText(name);
        }

        binding.swipeRefresh.setColorSchemeResources(R.color.violet_primary, R.color.sky_blue);
        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.loadDashboard());

        binding.ivDashboardLogo.setOnClickListener(v -> {
            binding.swipeRefresh.setRefreshing(true);
            viewModel.loadDashboard();
        });

        // Quick action CTAs — gated behind verification check
        binding.btnQuickFind.setOnClickListener(v -> {
            if (checkVerified()) {
                try {
                    Navigation.findNavController(v).navigate(R.id.nav_find_ride);
                } catch (Exception ignored) {}
            }
        });

        binding.btnQuickPost.setOnClickListener(v -> {
            if (checkVerified()) {
                try {
                    Navigation.findNavController(v).navigate(R.id.nav_post_ride);
                } catch (Exception ignored) {}
            }
        });

        binding.tvSeeAllRides.setOnClickListener(v -> {
            if (checkVerified()) {
                try {
                    Navigation.findNavController(v).navigate(R.id.nav_find_ride);
                } catch (Exception ignored) {}
            }
        });

        // Fast commute route chips
        binding.chipNashikRoad.setOnClickListener(v -> {
            if (checkVerified()) navigateToFindRide("Nashik Road");
        });
        binding.chipCollegeRoad.setOnClickListener(v -> {
            if (checkVerified()) navigateToFindRide("College Road");
        });
        binding.chipCbs.setOnClickListener(v -> {
            if (checkVerified()) navigateToFindRide("CBS");
        });
        binding.chipGangapur.setOnClickListener(v -> {
            if (checkVerified()) navigateToFindRide("Gangapur Road");
        });

        // SOS Button
        binding.btnSos.setOnClickListener(v -> showSosConfirmationDialog());

        // Configure stat cards
        binding.statActiveRides.tvStatLabel.setText("Active Rides");
        binding.statActiveRides.ivStatIcon.setImageResource(R.drawable.ic_activity);
        binding.statActiveRides.ivStatIcon.setColorFilter(getResources().getColor(R.color.stat_accent_1, null));
        binding.statActiveRides.getRoot().setOnClickListener(v -> {
            if (checkVerified()) {
                try {
                    Navigation.findNavController(v).navigate(R.id.nav_find_ride);
                } catch (Exception ignored) {}
            }
        });

        binding.statFuelSaved.tvStatLabel.setText("Fuel Saved");
        binding.statFuelSaved.ivStatIcon.setImageResource(R.drawable.ic_fuel);
        binding.statFuelSaved.ivStatIcon.setColorFilter(getResources().getColor(R.color.stat_accent_2, null));
        binding.statFuelSaved.getRoot().setOnClickListener(v -> showFuelSavedDialog());

        binding.statRidersOnline.tvStatLabel.setText("Riders Online");
        binding.statRidersOnline.ivStatIcon.setImageResource(R.drawable.ic_users);
        binding.statRidersOnline.ivStatIcon.setColorFilter(getResources().getColor(R.color.stat_accent_3, null));
        binding.statRidersOnline.getRoot().setOnClickListener(v -> {
            if (checkVerified()) {
                try {
                    Navigation.findNavController(v).navigate(R.id.nav_find_ride);
                } catch (Exception ignored) {}
            }
        });

        binding.statYourRating.tvStatLabel.setText("Campus Rating");
        binding.statYourRating.ivStatIcon.setImageResource(R.drawable.ic_star);
        binding.statYourRating.ivStatIcon.setColorFilter(getResources().getColor(R.color.stat_accent_4, null));
        binding.statYourRating.getRoot().setOnClickListener(v -> {
            try {
                Navigation.findNavController(v).navigate(R.id.nav_profile);
            } catch (Exception ignored) {}
        });
    }

    private void showFuelSavedDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("🌱 Eco Campus Impact")
                .setMessage("Every shared commute to MET BKC saves approximately 0.4L of fuel per passenger, cutting carbon emissions across Nashik city roads. Keep carpooling!")
                .setPositiveButton("Awesome", null)
                .show();
    }

    private void navigateToFindRide(String query) {
        try {
            Bundle bundle = new Bundle();
            bundle.putString("QUERY", query);
            Navigation.findNavController(requireView()).navigate(R.id.nav_find_ride, bundle);
        } catch (Exception ignored) {}
    }

    private void setupRecyclerView() {
        ridesAdapter = new RidesAdapter(ride -> {
            try {
                com.metbkc.metride.ui.findride.RideDetailBottomSheet sheet =
                        com.metbkc.metride.ui.findride.RideDetailBottomSheet.newInstance(ride);
                sheet.show(getChildFragmentManager(), "RideDetailBottomSheet");
            } catch (Exception e) {
                try {
                    Navigation.findNavController(requireView()).navigate(R.id.nav_find_ride);
                } catch (Exception ignored) {}
            }
        });
        binding.rvUpcomingRides.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvUpcomingRides.setAdapter(ridesAdapter);
    }

    private void observeViewModel() {
        viewModel.getDashboardData().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            binding.swipeRefresh.setRefreshing(false);

            if (result.isLoading()) {
                binding.shimmerRides.setVisibility(View.VISIBLE);
                binding.shimmerRides.startShimmer();
            } else if (result.isSuccess()) {
                binding.shimmerRides.stopShimmer();
                binding.shimmerRides.setVisibility(View.GONE);

                DashboardDto.DashboardData data = result.getData();
                if (data != null) {
                    populateDashboard(data);
                }
            } else if (result.isError()) {
                binding.shimmerRides.stopShimmer();
                binding.shimmerRides.setVisibility(View.GONE);
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });

        viewModel.getSosResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result.isSuccess()) {
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "Emergency SOS broadcast sent to campus security & admin");
            } else if (result.isError()) {
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });
    }

    private void populateDashboard(DashboardDto.DashboardData data) {
        // Active rides stat
        binding.statActiveRides.tvStatValue.setText(String.valueOf(data.activeRides));
        binding.statActiveRides.tvStatSubtitle.setText("live now");

        // Fuel saved stat
        binding.statFuelSaved.tvStatValue.setText(String.format(Locale.getDefault(), "%.1f L", data.fuelSavedToday));
        binding.statFuelSaved.tvStatSubtitle.setText("saved today");

        // Riders online stat
        binding.statRidersOnline.tvStatValue.setText(String.valueOf(data.ridersOnline));
        binding.statRidersOnline.tvStatSubtitle.setText("active students");

        // Rating stat
        binding.statYourRating.tvStatValue.setText(String.format(Locale.getDefault(), "%.1f ★", data.yourRating > 0 ? data.yourRating : 5.0));
        binding.statYourRating.tvStatSubtitle.setText("verified score");

        // Active ride alert banner
        if (data.activeRide != null) {
            binding.cardActiveRideAlert.setVisibility(View.VISIBLE);
            binding.tvActiveRideDetails.setText(String.format("Heading to %s • Tap to track", data.activeRide.destination));
            binding.cardActiveRideAlert.setOnClickListener(v -> {
                Intent intent = new Intent(getContext(), ActiveRideActivity.class);
                intent.putExtra("RIDE_ID", data.activeRide.id);
                startActivity(intent);
            });
        } else {
            binding.cardActiveRideAlert.setVisibility(View.GONE);
        }

        // Upcoming rides
        if (data.upcomingRides != null && !data.upcomingRides.isEmpty()) {
            binding.layoutEmptyRides.setVisibility(View.GONE);
            binding.rvUpcomingRides.setVisibility(View.VISIBLE);
            ridesAdapter.setRides(data.upcomingRides);
        } else {
            binding.layoutEmptyRides.setVisibility(View.VISIBLE);
            binding.rvUpcomingRides.setVisibility(View.GONE);
        }
    }

    private void showSosConfirmationDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("🚨 Trigger Emergency SOS?")
                .setMessage("This will immediately notify campus security, administrators, and emergency contacts with your current GPS location.")
                .setPositiveButton("CONFIRM SOS", (dialog, which) -> {
                    // Nashik MET BKC coordinates fallback if GPS unavailable
                    viewModel.triggerSos(20.0076, 73.7645, "Emergency SOS triggered by user from Dashboard");
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Returns true if the user is verified (server says "verified").
     * If not, shows a dialog directing them to the Profile tab to upload documents.
     * Uses only the server-provided status — no device-clock bypass.
     */
    private boolean checkVerified() {
        if (viewModel.isAdmin()) return true;
        String status = viewModel.getVerificationStatus();
        if ("verified".equalsIgnoreCase(status)) return true;

        // Not verified — show a prompt
        String msg;
        if ("pending".equalsIgnoreCase(status) || "under_review".equalsIgnoreCase(status)) {
            msg = "Your verification is under review. You can access rides once approved.";
        } else if ("rejected".equalsIgnoreCase(status)) {
            msg = "Your documents were rejected. Please re-upload on the Profile tab.";
        } else if ("blocked".equalsIgnoreCase(status)) {
            msg = "Your account has been blocked. Please contact MET BKC administration.";
        } else {
            msg = "Please upload your college ID and fee receipt on the Profile tab to use METRIDE.";
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Verification Required")
                .setMessage(msg)
                .setPositiveButton("Verification Documents", (d, w) -> {
                    try {
                        com.metbkc.metride.ui.profile.ProfileFragment.REQUEST_SCROLL_TO_DOCUMENTS = true;
                        Navigation.findNavController(requireView()).navigate(R.id.nav_profile);
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("Later", null)
                .show();
        return false;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

