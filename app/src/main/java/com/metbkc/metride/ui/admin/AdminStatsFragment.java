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

import com.metbkc.metride.R;
import com.metbkc.metride.databinding.FragmentAdminStatsBinding;
import com.metbkc.metride.network.dto.AdminDto;
import com.metbkc.metride.ui.adapter.SosAlertAdapter;
import com.metbkc.metride.util.ViewUtils;

import java.util.ArrayList;
import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Tab 2 — Active SOS alerts.
 * Each alert has a "Resolve" button that calls the admin endpoint.
 */
@AndroidEntryPoint
public class AdminStatsFragment extends Fragment {

    private FragmentAdminStatsBinding binding;
    private AdminViewModel viewModel;
    private SosAlertAdapter sosAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminStatsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AdminViewModel.class);

        sosAdapter = new SosAlertAdapter(new ArrayList<>(), alertId -> {
            viewModel.resolveSos(alertId).observe(getViewLifecycleOwner(), result -> {
                if (result != null && result.isSuccess()) {
                    ViewUtils.showSuccessSnackbar(binding.getRoot(), "SOS resolved");
                    viewModel.loadSosAlerts();
                }
            });
        });

        binding.rvSosAlerts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSosAlerts.setAdapter(sosAdapter);

        viewModel.getSosAlerts().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result.isSuccess()) {
                List<AdminDto.SosAlert> alerts = result.getData();
                boolean empty = (alerts == null || alerts.isEmpty());
                binding.tvNoSos.setVisibility(empty ? View.VISIBLE : View.GONE);
                binding.rvSosAlerts.setVisibility(empty ? View.GONE : View.VISIBLE);
                if (!empty) sosAdapter.setItems(alerts);
            }
        });

        viewModel.loadSosAlerts();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
