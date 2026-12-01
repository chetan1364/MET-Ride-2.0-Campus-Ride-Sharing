package com.metbkc.metride.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.metbkc.metride.R;
import com.metbkc.metride.databinding.ActivityVerificationRequestsBinding;
import com.metbkc.metride.network.dto.AdminDto;
import com.metbkc.metride.util.ViewUtils;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class VerificationRequestsActivity extends AppCompatActivity {

    public static final String EXTRA_FILTER_STATUS = "extra_filter_status";

    private ActivityVerificationRequestsBinding binding;
    private AdminViewModel viewModel;
    private VerificationRequestsAdapter adapter;

    private String currentStatus = "needs_action";
    private String currentQuery = null;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Security: Prevent screenshots of verification requests and student IDs
        getWindow().setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE, android.view.WindowManager.LayoutParams.FLAG_SECURE);
        binding = ActivityVerificationRequestsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(AdminViewModel.class);

        String initialStatus = getIntent().getStringExtra(EXTRA_FILTER_STATUS);
        if (initialStatus != null && !initialStatus.trim().isEmpty()) {
            currentStatus = initialStatus.trim().toLowerCase();
        }

        setupToolbar();
        setupRecyclerView();
        setupFilterChips();
        setupSearchBox();
        setupSwipeRefresh();
        observeViewModel();

        loadData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (viewModel != null) {
            loadData();
        }
    }

    private void setupToolbar() {
        binding.toolbarVerificationRequests.setNavigationOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        adapter = new VerificationRequestsAdapter(this::openDetailScreen);
        binding.rvVerificationRequests.setLayoutManager(new LinearLayoutManager(this));
        binding.rvVerificationRequests.setAdapter(adapter);
    }

    private void openDetailScreen(AdminDto.AdminUser user) {
        Intent intent = new Intent(this, VerificationDetailActivity.class);
        intent.putExtra(VerificationDetailActivity.EXTRA_USER, user);
        intent.putExtra(VerificationDetailActivity.EXTRA_USER_ID, user.id);
        startActivity(intent);
    }

    private void setupFilterChips() {
        // Sync with currentStatus
        if ("pending".equals(currentStatus)) {
            binding.chipStatusPending.setChecked(true);
        } else if ("unverified".equals(currentStatus)) {
            binding.chipStatusUnverified.setChecked(true);
        } else if ("verified".equals(currentStatus)) {
            binding.chipStatusVerified.setChecked(true);
        } else if ("rejected".equals(currentStatus)) {
            binding.chipStatusRejected.setChecked(true);
        } else if ("blocked".equals(currentStatus)) {
            binding.chipStatusBlocked.setChecked(true);
        } else {
            binding.chipStatusNeedsAction.setChecked(true);
            currentStatus = "needs_action";
        }

        binding.chipGroupVerificationStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int selectedId = checkedIds.get(0);
            if (selectedId == R.id.chipStatusNeedsAction) {
                currentStatus = "needs_action";
            } else if (selectedId == R.id.chipStatusPending) {
                currentStatus = "pending";
            } else if (selectedId == R.id.chipStatusUnverified) {
                currentStatus = "unverified";
            } else if (selectedId == R.id.chipStatusVerified) {
                currentStatus = "verified";
            } else if (selectedId == R.id.chipStatusRejected) {
                currentStatus = "rejected";
            } else if (selectedId == R.id.chipStatusBlocked) {
                currentStatus = "blocked";
            }
            loadData();
        });
    }

    private void setupSearchBox() {
        binding.etSearchRequests.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String q = s != null ? s.toString().trim() : "";
                binding.btnClearSearchRequests.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);

                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }

                searchRunnable = () -> {
                    currentQuery = q.isEmpty() ? null : q;
                    loadData();
                };
                searchHandler.postDelayed(searchRunnable, 350);
            }
        });

        binding.btnClearSearchRequests.setOnClickListener(v -> binding.etSearchRequests.setText(""));
    }

    private void setupSwipeRefresh() {
        binding.swipeRefreshRequests.setColorSchemeResources(
                R.color.cherry_primary,
                R.color.cherry_light,
                R.color.success_color
        );
        binding.swipeRefreshRequests.setOnRefreshListener(this::loadData);
    }

    private void loadData() {
        binding.progressRequests.setVisibility(View.VISIBLE);
        viewModel.loadUsers(currentStatus, currentQuery);
    }

    private void observeViewModel() {
        viewModel.getUsersList().observe(this, result -> {
            binding.progressRequests.setVisibility(View.GONE);
            binding.swipeRefreshRequests.setRefreshing(false);

            if (result == null) return;
            if (result.isSuccess() && result.getData() != null) {
                adapter.setItems(result.getData());
                if (adapter.getItemTotal() == 0) {
                    binding.layoutEmptyRequests.setVisibility(View.VISIBLE);
                    binding.tvEmptyRequestsMessage.setText("No requests here");
                    binding.rvVerificationRequests.setVisibility(View.GONE);
                } else {
                    binding.layoutEmptyRequests.setVisibility(View.GONE);
                    binding.rvVerificationRequests.setVisibility(View.VISIBLE);
                }
            } else if (result.isError()) {
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (searchRunnable != null) {
            searchHandler.removeCallbacks(searchRunnable);
        }
    }
}
