package com.metbkc.metride.ui.findride;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.metbkc.metride.databinding.FragmentFindRideBinding;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.ui.adapter.RidesAdapter;
import com.metbkc.metride.util.ViewUtils;

import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class FindRideFragment extends Fragment {

    private FragmentFindRideBinding binding;
    private FindRideViewModel viewModel;
    private RidesAdapter ridesAdapter;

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
                .setMessage("Please upload your college ID and fee receipt on your Profile to browse and request rides.")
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
        binding = FragmentFindRideBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(FindRideViewModel.class);

        setupRecyclerView();
        setupSearch();
        observeViewModel();

        // Perform initial search near MET BKC Campus (Nashik)
        String initialQuery = "";
        if (getArguments() != null && getArguments().containsKey("QUERY")) {
            initialQuery = getArguments().getString("QUERY", "");
            binding.etSearchDestination.setText(initialQuery);
        }
        doSearch(initialQuery);
    }

    private void setupRecyclerView() {
        ridesAdapter = new RidesAdapter(this::showRideDetailSheet);
        binding.rvFindRides.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvFindRides.setAdapter(ridesAdapter);
    }

    private void setupSearch() {
        binding.btnSearch.setOnClickListener(v -> {
            String query = getSearchQuery();
            ViewUtils.hideKeyboard(requireActivity());
            doSearch(query);
        });

        binding.etSearchDestination.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                ViewUtils.hideKeyboard(requireActivity());
                doSearch(getSearchQuery());
                return true;
            }
            return false;
        });
    }

    private String getSearchQuery() {
        return binding.etSearchDestination.getText() != null
                ? binding.etSearchDestination.getText().toString().trim()
                : "";
    }

    private void doSearch(String destination) {
        // Center on MET BKC Nashik
        double lat = 20.0076;
        double lng = 73.7645;
        double radiusKm = 25.0;

        viewModel.searchRides(lat, lng, radiusKm, destination);
    }

    private void observeViewModel() {
        viewModel.getRidesResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result.isLoading()) {
                binding.shimmerFindRides.setVisibility(View.VISIBLE);
                binding.shimmerFindRides.startShimmer();
                binding.rvFindRides.setVisibility(View.GONE);
                binding.layoutFindEmpty.setVisibility(View.GONE);
            } else if (result.isSuccess()) {
                binding.shimmerFindRides.stopShimmer();
                binding.shimmerFindRides.setVisibility(View.GONE);

                List<RideDto.RideData> rides = result.getData();
                if (rides != null && !rides.isEmpty()) {
                    binding.rvFindRides.setVisibility(View.VISIBLE);
                    binding.layoutFindEmpty.setVisibility(View.GONE);
                    ridesAdapter.setRides(rides);
                } else {
                    binding.rvFindRides.setVisibility(View.GONE);
                    binding.layoutFindEmpty.setVisibility(View.VISIBLE);
                }
            } else if (result.isError()) {
                binding.shimmerFindRides.stopShimmer();
                binding.shimmerFindRides.setVisibility(View.GONE);
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });
    }

    private void showRideDetailSheet(RideDto.RideData ride) {
        RideDetailBottomSheet sheet = RideDetailBottomSheet.newInstance(ride);
        sheet.show(getChildFragmentManager(), "RideDetailBottomSheet");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
