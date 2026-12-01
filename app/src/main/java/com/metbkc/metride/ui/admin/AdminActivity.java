package com.metbkc.metride.ui.admin;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayoutMediator;
import com.metbkc.metride.MainActivity;
import com.metbkc.metride.R;
import com.metbkc.metride.WelcomeActivity;
import com.metbkc.metride.data.local.TokenPrefs;
import com.metbkc.metride.databinding.ActivityAdminBinding;
import com.metbkc.metride.network.dto.AdminDto;
import com.metbkc.metride.util.ViewUtils;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Admin control panel — Executive console with 3 tabs wired via ViewPager2:
 *   0 – Verifications  (pending student ID/receipt review)
 *   1 – Rides          (active / waiting / completed)
 *   2 – Stats & SOS    (live SOS alerts)
 */
@AndroidEntryPoint
public class AdminActivity extends AppCompatActivity {

    @Inject
    TokenPrefs tokenPrefs;

    private ActivityAdminBinding binding;
    private AdminViewModel viewModel;

    private static final String[] TAB_LABELS = {
            "Verifications", "Rides Monitor", "SOS & Health"
    };

    private static final int[] TAB_ICONS = {
            R.drawable.ic_shield,
            R.drawable.ic_car,
            R.drawable.ic_sos
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            binding = ActivityAdminBinding.inflate(getLayoutInflater());
            setContentView(binding.getRoot());

            viewModel = new ViewModelProvider(this).get(AdminViewModel.class);

            setupHeader();
            setupNavigationControls();
            setupStatCardClicks();
            setupViewPager();
            setupSwipeRefresh();
            observeStats();

            viewModel.loadStats();
        } catch (Exception e) {
            android.util.Log.e("AdminActivity", "Crash loop prevention caught exception in onCreate", e);
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra("EXTRA_STUDENT_MODE", true);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadStats();
        }
    }

    private void setupStatCardClicks() {
        // Total Users -> users list
        binding.statAdminUsers.getRoot().setOnClickListener(v -> {
            Intent intent = new Intent(this, VerificationRequestsActivity.class);
            intent.putExtra(VerificationRequestsActivity.EXTRA_FILTER_STATUS, "verified");
            startActivity(intent);
        });

        // Pending Review -> Verification Requests page (section 4)
        binding.statAdminVerifications.getRoot().setOnClickListener(v -> {
            Intent intent = new Intent(this, VerificationRequestsActivity.class);
            intent.putExtra(VerificationRequestsActivity.EXTRA_FILTER_STATUS, "pending");
            startActivity(intent);
        });

        // Active SOS -> SOS tab
        binding.statAdminSos.getRoot().setOnClickListener(v -> {
            binding.adminViewPager.setCurrentItem(2, true);
        });

        // Rides Today -> Rides tab
        binding.statAdminRides.getRoot().setOnClickListener(v -> {
            binding.adminViewPager.setCurrentItem(1, true);
        });
    }

    // ── Header & Identity ─────────────────────────────────────────────────────

    private void setupHeader() {
        String email = tokenPrefs != null ? tokenPrefs.getUserEmail() : "";
        String name = tokenPrefs != null ? tokenPrefs.getUserName() : "";
        String displayName = (name != null && !name.trim().isEmpty()) ? name : email;

        if (displayName != null && !displayName.trim().isEmpty()) {
            binding.tvAdminGreeting.setText("Logged in as " + displayName);
        } else {
            binding.tvAdminGreeting.setText("Campus Safety & Control Console");
        }

        boolean isSuper = tokenPrefs != null && tokenPrefs.isSuperAdmin();
        binding.tvAdminRoleTag.setText(isSuper ? "SUPER ADMIN" : "ADMIN");
    }

    // ── Navigation & Logout Handlers ──────────────────────────────────────────

    private void setupNavigationControls() {
        // Back button: gracefully returns to student view
        binding.btnAdminBack.setOnClickListener(v -> navigateToStudentMode());

        // Switch to Student App directly
        binding.btnCampusView.setOnClickListener(v -> navigateToStudentMode());

        // Logout with confirmation
        binding.btnAdminLogout.setOnClickListener(v -> showLogoutDialog());

        // Intercept back press so user is not abruptly exited
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                navigateToStudentMode();
            }
        });
    }

    private void navigateToStudentMode() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("EXTRA_STUDENT_MODE", true);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void showLogoutDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Log Out as Admin")
                .setMessage("Are you sure you want to end your administrator session? You will be returned to the sign-in screen.")
                .setPositiveButton("Log Out", (dialog, which) -> {
                    if (tokenPrefs != null) {
                        tokenPrefs.clearAll();
                    }
                    Intent intent = new Intent(this, com.metbkc.metride.AuthActivity.class);
                    intent.putExtra("EXTRA_LOGOUT_SUCCESS", true);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ── Pull to refresh ───────────────────────────────────────────────────────

    private void setupSwipeRefresh() {
        binding.swipeRefreshAdmin.setColorSchemeColors(
                ContextCompat.getColor(this, R.color.violet_primary),
                ContextCompat.getColor(this, R.color.sky_blue),
                ContextCompat.getColor(this, R.color.success_green)
        );
        binding.swipeRefreshAdmin.setOnRefreshListener(() -> {
            viewModel.loadStats();
            viewModel.refreshUsers();
        });
    }

    // ── ViewPager2 / Tab setup ────────────────────────────────────────────────

    private void setupViewPager() {
        AdminTabAdapter adapter = new AdminTabAdapter(this);
        binding.adminViewPager.setAdapter(adapter);
        binding.adminViewPager.setOffscreenPageLimit(2);

        new TabLayoutMediator(binding.adminTabLayout, binding.adminViewPager,
                (tab, position) -> {
                    tab.setText(TAB_LABELS[position]);
                    tab.setIcon(TAB_ICONS[position]);
                }
        ).attach();
    }

    // ── Stats grid ────────────────────────────────────────────────────────────

    private void observeStats() {
        // Initialize distinct icons and styles on the 4 cards first
        bindStatVisuals(
                binding.statAdminUsers.getRoot(),
                R.drawable.ic_users,
                Color.parseColor("#0EA5E9"),
                R.drawable.bg_stat_icon_cyan,
                "Total Users",
                "registered students"
        );
        bindStatVisuals(
                binding.statAdminVerifications.getRoot(),
                R.drawable.ic_shield,
                Color.parseColor("#F59E0B"),
                R.drawable.bg_stat_icon_amber,
                "Pending Review",
                "IDs & Fee receipts"
        );
        bindStatVisuals(
                binding.statAdminSos.getRoot(),
                R.drawable.ic_sos,
                Color.parseColor("#EF4444"),
                R.drawable.bg_stat_icon_red,
                "Active SOS",
                "emergency alerts"
        );
        bindStatVisuals(
                binding.statAdminRides.getRoot(),
                R.drawable.ic_car,
                Color.parseColor("#8B5CF6"),
                R.drawable.bg_stat_icon_violet,
                "Rides Today",
                "campus carpools"
        );

        viewModel.getAdminStats().observe(this, result -> {
            if (binding.swipeRefreshAdmin.isRefreshing()) {
                binding.swipeRefreshAdmin.setRefreshing(false);
            }
            if (result == null) return;
            if (result.isSuccess() && result.getData() != null) {
                AdminDto.AdminStats s = result.getData();
                int pendingCount = s.getPendingReviewCount();
                setStatValue(binding.statAdminUsers.getRoot(), String.valueOf(s.totalUsers), "registered members");
                setStatValue(binding.statAdminVerifications.getRoot(), String.valueOf(pendingCount),
                        pendingCount > 0 ? "action required" : "all verified");
                setStatValue(binding.statAdminSos.getRoot(), String.valueOf(s.activeSosAlerts),
                        s.activeSosAlerts > 0 ? "requires attention!" : "all clear");
                setStatValue(binding.statAdminRides.getRoot(), String.valueOf(s.activeRides), "active campus rides");

                // Update badge on Verifications tab (tab 0) to match server count (pending_review / needs_action)
                com.google.android.material.tabs.TabLayout.Tab tab = binding.adminTabLayout.getTabAt(0);
                if (tab != null) {
                    com.google.android.material.badge.BadgeDrawable badge = tab.getOrCreateBadge();
                    badge.setBackgroundColor(ContextCompat.getColor(this, R.color.warning_amber));
                    badge.setBadgeTextColor(ContextCompat.getColor(this, R.color.white));
                    if (pendingCount > 0) {
                        badge.setVisible(true);
                        badge.setNumber(pendingCount);
                    } else {
                        badge.setVisible(false);
                    }
                }

                binding.tvLiveStatusIndicator.setText("● Live sync (" + s.activeRides + " active)");
            } else if (result.isError()) {
                ViewUtils.showErrorSnackbar(binding.getRoot(), "Failed to load stats: " + result.getMessage());
            }
        });

        viewModel.getUsersList().observe(this, result -> {
            if (binding.swipeRefreshAdmin.isRefreshing()) {
                binding.swipeRefreshAdmin.setRefreshing(false);
            }
        });
    }

    private void bindStatVisuals(View statCard, int iconRes, int iconTint, int bgRes, String label, String subtitle) {
        if (statCard == null) return;
        ImageView ivIcon = statCard.findViewById(R.id.ivStatIcon);
        FrameLayout iconContainer = statCard.findViewById(R.id.iconContainer);
        TextView tvLabel = statCard.findViewById(R.id.tvStatLabel);
        TextView tvSubtitle = statCard.findViewById(R.id.tvStatSubtitle);

        if (ivIcon != null) {
            ivIcon.setImageResource(iconRes);
            ivIcon.setImageTintList(ColorStateList.valueOf(iconTint));
        }
        if (iconContainer != null) {
            iconContainer.setBackgroundResource(bgRes);
        }
        if (tvLabel != null) {
            tvLabel.setText(label);
        }
        if (tvSubtitle != null) {
            tvSubtitle.setText(subtitle);
        }
    }

    private void setStatValue(View statCard, String value, String subtitle) {
        if (statCard == null) return;
        TextView tvValue = statCard.findViewById(R.id.tvStatValue);
        TextView tvSubtitle = statCard.findViewById(R.id.tvStatSubtitle);
        if (tvValue != null) tvValue.setText(value);
        if (tvSubtitle != null) tvSubtitle.setText(subtitle);
    }

    // ── Tab Adapter ───────────────────────────────────────────────────────────

    private static class AdminTabAdapter extends FragmentStateAdapter {

        AdminTabAdapter(@NonNull FragmentActivity fa) { super(fa); }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 1: return new AdminRidesFragment();
                case 2: return new AdminStatsFragment();
                default: return new AdminVerificationsFragment();
            }
        }

        @Override
        public int getItemCount() { return 3; }
    }
}
