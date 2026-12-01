package com.metbkc.metride.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.metbkc.metride.R;
import com.metbkc.metride.databinding.FragmentAdminVerificationsBinding;
import com.metbkc.metride.network.dto.AdminDto;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Tab 0: Admin Dashboard Verifications tab.
 * Displays only a summary card: "N pending requests" with a "Review requests" button
 * that navigates to the dedicated VerificationRequestsActivity.
 */
@AndroidEntryPoint
public class AdminVerificationsFragment extends Fragment {

    private FragmentAdminVerificationsBinding binding;
    private AdminViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminVerificationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AdminViewModel.class);

        setupListeners();
        setupSwipeRefresh();
        observeStats();

        viewModel.loadStats();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadStats();
        }
    }

    private void setupListeners() {
        View.OnClickListener openQueueListener = v -> {
            Intent intent = new Intent(requireContext(), VerificationRequestsActivity.class);
            startActivity(intent);
        };

        binding.btnReviewRequests.setOnClickListener(openQueueListener);
        binding.cardVerificationSummary.setOnClickListener(openQueueListener);
    }

    private void setupSwipeRefresh() {
        binding.swipeRefreshSummary.setColorSchemeResources(
                R.color.cherry_primary,
                R.color.cherry_light,
                R.color.success_color
        );
        binding.swipeRefreshSummary.setOnRefreshListener(() -> viewModel.loadStats());
    }

    private void observeStats() {
        viewModel.getAdminStats().observe(getViewLifecycleOwner(), result -> {
            binding.swipeRefreshSummary.setRefreshing(false);
            if (result != null && result.isSuccess() && result.getData() != null) {
                AdminDto.AdminStats stats = result.getData();
                int pending = stats.getPendingReviewCount();
                String text = pending == 1 ? "1 pending request" : pending + " pending requests";
                binding.tvPendingCountHeader.setText(text);
                if (pending == 0) {
                    binding.tvSummarySubtitle.setText("All caught up! No verification requests are currently awaiting review.");
                } else {
                    binding.tvSummarySubtitle.setText("Review submitted student ID cards and fee receipts to approve or reject campus ride privileges.");
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
