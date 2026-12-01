package com.metbkc.metride.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.tabs.TabLayout;
import com.metbkc.metride.R;
import com.metbkc.metride.databinding.FragmentAdminRidesBinding;

import java.util.ArrayList;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Tab 1 — All rides with Active / Waiting / Completed sub-tabs.
 */
@AndroidEntryPoint
public class AdminRidesFragment extends Fragment {

    private FragmentAdminRidesBinding binding;
    private AdminViewModel viewModel;
    private AdminRidesAdapter adapter;

    private static final String[] RIDE_STATUS_TABS = {"active", "waiting", "completed"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminRidesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AdminViewModel.class);

        // Setup adapter
        adapter = new AdminRidesAdapter(new ArrayList<>());
        binding.rvAdminRides.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvAdminRides.setAdapter(adapter);

        // Sub-tabs
        for (String label : new String[]{"Active", "Waiting", "Completed"}) {
            binding.ridesSubTabLayout.addTab(binding.ridesSubTabLayout.newTab().setText(label));
        }

        binding.ridesSubTabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                binding.progressAdminRides.setVisibility(View.VISIBLE);
                binding.tvAdminNoRides.setVisibility(View.GONE);
                viewModel.loadRides(RIDE_STATUS_TABS[tab.getPosition()]);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {
                binding.progressAdminRides.setVisibility(View.VISIBLE);
                binding.tvAdminNoRides.setVisibility(View.GONE);
                viewModel.loadRides(RIDE_STATUS_TABS[tab.getPosition()]);
            }
        });

        viewModel.getAdminRides().observe(getViewLifecycleOwner(), result -> {
            if (result == null || binding == null) return;
            if (result.isLoading()) {
                binding.progressAdminRides.setVisibility(View.VISIBLE);
                binding.tvAdminNoRides.setVisibility(View.GONE);
            } else if (result.isSuccess() && result.getData() != null) {
                binding.progressAdminRides.setVisibility(View.GONE);
                adapter.setItems(result.getData());
                boolean empty = result.getData().isEmpty();
                binding.tvAdminNoRides.setVisibility(empty ? View.VISIBLE : View.GONE);
                binding.rvAdminRides.setVisibility(empty ? View.GONE : View.VISIBLE);
            } else if (result.isError()) {
                binding.progressAdminRides.setVisibility(View.GONE);
                binding.tvAdminNoRides.setVisibility(View.VISIBLE);
                binding.tvAdminNoRides.setText("Failed to load rides. Tap sub-tab to retry.");
            }
        });

        // Load active rides by default
        binding.progressAdminRides.setVisibility(View.VISIBLE);
        viewModel.loadRides("active");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
