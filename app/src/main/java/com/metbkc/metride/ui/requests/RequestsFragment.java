package com.metbkc.metride.ui.requests;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.tabs.TabLayout;
import com.metbkc.metride.databinding.FragmentRequestsBinding;
import com.metbkc.metride.network.dto.NotificationDto;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.ui.activeride.ActiveRideActivity;
import com.metbkc.metride.util.ViewUtils;

import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class RequestsFragment extends Fragment {

    private static final int AUTO_REFRESH_INTERVAL_MS = 10000; // 10 seconds

    private FragmentRequestsBinding binding;
    private RequestsViewModel viewModel;
    private RequestRideAdapter rideAdapter;
    private NotificationsAdapter notificationsAdapter;

    private final Handler refreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable autoRefreshRunnable = new Runnable() {
        @Override
        public void run() {
            if (isResumed()) {
                refreshCurrentTab();
                refreshHandler.postDelayed(this, AUTO_REFRESH_INTERVAL_MS);
            }
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentRequestsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(RequestsViewModel.class);

        setupTabs();
        setupRecyclerViews();
        setupSwipeRefresh();
        setupListeners();
        observeViewModel();

        loadAllData();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshCurrentTab();
        refreshHandler.removeCallbacks(autoRefreshRunnable);
        refreshHandler.postDelayed(autoRefreshRunnable, AUTO_REFRESH_INTERVAL_MS);
    }

    @Override
    public void onPause() {
        super.onPause();
        refreshHandler.removeCallbacks(autoRefreshRunnable);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        refreshHandler.removeCallbacks(autoRefreshRunnable);
        binding = null;
    }

    private void setupTabs() {
        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                int position = tab.getPosition();
                if (position == 0) {
                    // Ride requests tab
                    binding.layoutRidesTab.setVisibility(View.VISIBLE);
                    binding.layoutAlertsTab.setVisibility(View.GONE);
                    binding.btnMarkAllRead.setVisibility(View.GONE);
                    viewModel.loadRides();
                } else {
                    // Alerts tab
                    binding.layoutRidesTab.setVisibility(View.GONE);
                    binding.layoutAlertsTab.setVisibility(View.VISIBLE);
                    binding.btnMarkAllRead.setVisibility(View.VISIBLE);
                    viewModel.loadNotifications();
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                refreshCurrentTab();
            }
        });
    }

    private void setupRecyclerViews() {
        // Ride Requests RecyclerView
        rideAdapter = new RequestRideAdapter(viewModel.getCurrentUserId(), new RequestRideAdapter.OnRideActionListener() {
            @Override
            public void onRespondPassenger(String rideId, String passengerId, boolean accept) {
                rideAdapter.setPassengerActionRunning(passengerId, true);
                viewModel.respondToRequest(rideId, passengerId, accept);
            }

            @Override
            public void onOpenRide(String rideId) {
                Intent intent = new Intent(requireContext(), ActiveRideActivity.class);
                intent.putExtra("RIDE_ID", rideId);
                startActivity(intent);
            }
        });
        binding.rvRides.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRides.setAdapter(rideAdapter);

        // Notifications RecyclerView
        notificationsAdapter = new NotificationsAdapter(item -> {
            if (item != null && item.id != null) {
                if (!item.read) {
                    item.read = true;
                    notificationsAdapter.notifyDataSetChanged();
                    viewModel.markNotificationRead(item.id);
                }
                if (item.relatedRideId != null && !item.relatedRideId.trim().isEmpty()) {
                    Intent intent = new Intent(requireContext(), ActiveRideActivity.class);
                    intent.putExtra("RIDE_ID", item.relatedRideId);
                    startActivity(intent);
                } else if (binding.tabLayout.getTabCount() > 0) {
                    TabLayout.Tab tab = binding.tabLayout.getTabAt(0);
                    if (tab != null) {
                        tab.select();
                    }
                }
            }
        });
        binding.rvNotifications.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvNotifications.setAdapter(notificationsAdapter);
    }

    private void setupSwipeRefresh() {
        binding.swipeRefreshLayout.setColorSchemeColors(requireContext().getColor(com.metbkc.metride.R.color.cherry_primary));
        binding.swipeRefreshLayout.setOnRefreshListener(() -> {
            loadAllData();
        });
    }

    private void setupListeners() {
        binding.btnMarkAllRead.setOnClickListener(v -> {
            viewModel.markAllNotificationsRead();
        });
    }

    private void loadAllData() {
        viewModel.loadRides();
        viewModel.loadNotifications();
    }

    private void refreshCurrentTab() {
        if (binding == null) return;
        int currentTab = binding.tabLayout.getSelectedTabPosition();
        if (currentTab == 0) {
            viewModel.loadRides();
        } else {
            viewModel.loadNotifications();
        }
    }

    private void observeViewModel() {
        // Observe Rides list
        viewModel.getRidesData().observe(getViewLifecycleOwner(), result -> {
            binding.swipeRefreshLayout.setRefreshing(false);
            if (result == null) return;

            if (result.isSuccess() && result.getData() != null) {
                List<RideDto.RideData> list = result.getData();
                rideAdapter.setRides(list);
                if (list.isEmpty()) {
                    binding.layoutEmptyRides.setVisibility(View.VISIBLE);
                    binding.rvRides.setVisibility(View.GONE);
                } else {
                    binding.layoutEmptyRides.setVisibility(View.GONE);
                    binding.rvRides.setVisibility(View.VISIBLE);
                }
            } else if (result.isError()) {
                if (rideAdapter.getItemCount() == 0) {
                    binding.layoutEmptyRides.setVisibility(View.VISIBLE);
                    binding.rvRides.setVisibility(View.GONE);
                }
            }
        });

        // Observe Notifications list
        viewModel.getNotificationsData().observe(getViewLifecycleOwner(), result -> {
            binding.swipeRefreshLayout.setRefreshing(false);
            if (result == null) return;

            if (result.isSuccess() && result.getData() != null) {
                NotificationDto.NotificationsResponse response = result.getData();
                List<NotificationDto.NotificationItem> items = response.notifications;
                notificationsAdapter.setItems(items);
                if (items == null || items.isEmpty()) {
                    binding.layoutEmptyNotifications.setVisibility(View.VISIBLE);
                    binding.rvNotifications.setVisibility(View.GONE);
                } else {
                    binding.layoutEmptyNotifications.setVisibility(View.GONE);
                    binding.rvNotifications.setVisibility(View.VISIBLE);
                }
            } else if (result.isError()) {
                if (notificationsAdapter.getItemCount() == 0) {
                    binding.layoutEmptyNotifications.setVisibility(View.VISIBLE);
                    binding.rvNotifications.setVisibility(View.GONE);
                }
            }
        });

        // Observe Passenger response action (accept / decline)
        viewModel.getRespondResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;

            if (result.isSuccess()) {
                String msg = result.getData() != null && !result.getData().trim().isEmpty()
                        ? result.getData() : "Request updated successfully";
                ViewUtils.showSuccessSnackbar(binding.getRoot(), msg);
                viewModel.loadRides();
            } else if (result.isError()) {
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
                // Reset buttons state on failure
                viewModel.loadRides();
            }
        });

        // Observe Mark All Read action
        viewModel.getMarkAllReadResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;

            if (result.isSuccess()) {
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "All notifications marked as read");
                viewModel.loadNotifications();
            } else if (result.isError()) {
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });
    }
}
