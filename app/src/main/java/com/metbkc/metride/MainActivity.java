package com.metbkc.metride;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.lifecycle.LiveData;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.metbkc.metride.data.local.TokenPrefs;
import com.metbkc.metride.data.repository.RequestsRepository;
import com.metbkc.metride.databinding.ActivityMainBinding;
import com.metbkc.metride.network.dto.NotificationDto;
import com.metbkc.metride.service.SocketIOManager;
import com.metbkc.metride.util.Result;
import com.metbkc.metride.util.RideNotifier;
import com.metbkc.metride.util.ViewUtils;

import java.util.HashSet;
import java.util.Set;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private static final int NOTIFICATION_POLL_INTERVAL_MS = 15000; // 15 seconds

    @Inject
    TokenPrefs tokenPrefs;

    @Inject
    SocketIOManager socketIOManager;

    @Inject
    RequestsRepository requestsRepository;

    @Inject
    RideNotifier rideNotifier;

    private ActivityMainBinding binding;
    private NavController navController;

    private boolean isFirstNotificationLoad = true;
    private final Set<String> knownNotificationIds = new HashSet<>();

    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            fetchNotifications();
            pollHandler.postDelayed(this, NOTIFICATION_POLL_INTERVAL_MS);
        }
    };

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                // If permission is denied, badge and banner still function normally
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            // Surface any previous crash log dialog
            com.metbkc.metride.util.CrashReporter.showLastCrashIfAny(this);

            // Routing guard: Check if authenticated
            if (tokenPrefs == null || !tokenPrefs.hasAccessToken()) {
                Intent intent = new Intent(this, AuthActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
                return;
            } else if (tokenPrefs.isBlocked()) {
                Intent intent = new Intent(this, AccountLockedActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
                return;
            } else if (tokenPrefs.isAdmin() && !getIntent().getBooleanExtra("EXTRA_STUDENT_MODE", false)) {
                Intent intent = new Intent(this, com.metbkc.metride.ui.admin.AdminActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
                return;
            }

            binding = ActivityMainBinding.inflate(getLayoutInflater());
            setContentView(binding.getRoot());

            // Connect Socket.IO on launch
            if (socketIOManager != null) {
                socketIOManager.connect();
            }

            // Check POST_NOTIFICATIONS permission on Android 13+
            checkNotificationPermission();

            // Show Admin Panel shortcut if logged-in user has admin rights
            if (tokenPrefs.isAdmin()) {
                binding.btnBackToAdmin.setVisibility(View.VISIBLE);
                binding.btnBackToAdmin.setText("Admin Panel");
                binding.btnBackToAdmin.setTextColor(getColor(R.color.white));
                binding.btnBackToAdmin.setIconTint(android.content.res.ColorStateList.valueOf(getColor(R.color.white)));
                binding.btnBackToAdmin.setOnClickListener(v -> {
                    Intent intent = new Intent(this, com.metbkc.metride.ui.admin.AdminActivity.class);
                    startActivity(intent);
                });
            }
        } catch (Exception e) {
            android.util.Log.e("MainActivity", "Crash loop prevention caught exception in onCreate", e);
            if (tokenPrefs != null) {
                try { tokenPrefs.clearAll(); } catch (Exception ignored) {}
            }
            Intent intent = new Intent(this, AuthActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);

        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();
            binding.bottomNav.setOnItemSelectedListener(item -> {
                int itemId = item.getItemId();
                if (itemId == R.id.nav_find_ride || itemId == R.id.nav_post_ride) {
                    boolean isAdmin = tokenPrefs.isAdmin();
                    boolean isVerified = "verified".equalsIgnoreCase(tokenPrefs.getVerificationStatus());
                    if (!isAdmin && !isVerified) {
                        showVerificationRequiredDialog();
                        return false;
                    }
                }
                return NavigationUI.onNavDestinationSelected(item, navController);
            });

            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
                int id = destination.getId();
                if (id == R.id.nav_dashboard) {
                    binding.tvToolbarTitle.setText("MET RIDE");
                } else if (id == R.id.nav_find_ride) {
                    binding.tvToolbarTitle.setText("Find a ride");
                } else if (id == R.id.nav_post_ride) {
                    binding.tvToolbarTitle.setText("Post a ride");
                } else if (id == R.id.nav_requests) {
                    binding.tvToolbarTitle.setText("Requests & Alerts");
                } else if (id == R.id.nav_profile) {
                    binding.tvToolbarTitle.setText("Profile");
                }
            });
        }

        setupSideDrawer();
        setupBackPressedHandler();
        setupToolbarLogo();
        setupWindowInsets();
        setupNetworkMonitor();

        observeSessionEvents();
        observeSocketEvents();

        handleIntent(getIntent());
    }

    private void setupToolbarLogo() {
        binding.layoutToolbarLogo.setOnClickListener(v -> {
            if (navController != null) {
                binding.bottomNav.setSelectedItemId(R.id.nav_dashboard);
            }
        });
    }

    private void setupSideDrawer() {
        // Open drawer on top app bar menu button tap
        binding.topAppBar.setNavigationOnClickListener(v ->
                binding.drawerLayout.openDrawer(GravityCompat.START));

        // Setup Drawer Header
        View headerView = binding.navDrawerView.getHeaderView(0);
        if (headerView != null) {
            TextView tvName = headerView.findViewById(R.id.tvDrawerUserName);
            TextView tvEmail = headerView.findViewById(R.id.tvDrawerUserEmail);
            Chip chipVerification = headerView.findViewById(R.id.chipDrawerVerification);
            ImageView ivLogo = headerView.findViewById(R.id.ivDrawerLogo);

            if (tvName != null) {
                String name = tokenPrefs.getUserName();
                tvName.setText(name != null && !name.isEmpty() ? name : "Campus Member");
            }
            if (tvEmail != null) {
                String email = tokenPrefs.getUserEmail();
                tvEmail.setText(email != null && !email.isEmpty() ? email : "student@bkc.met.edu");
            }
            if (chipVerification != null) {
                boolean isVerified = tokenPrefs.isVerified();
                chipVerification.setText(isVerified ? "Verified Member" : "Verification Pending");
                if (isVerified) {
                    chipVerification.setChipBackgroundColorResource(R.color.success_color);
                } else {
                    chipVerification.setChipBackgroundColorResource(R.color.cherry_dark);
                }
            }
            if (ivLogo != null) {
                ivLogo.setOnClickListener(v -> {
                    binding.drawerLayout.closeDrawer(GravityCompat.START);
                    if (navController != null) {
                        binding.bottomNav.setSelectedItemId(R.id.nav_dashboard);
                    }
                });
            }
        }

        // Show Admin item if administrator
        if (tokenPrefs.isAdmin()) {
            binding.navDrawerView.getMenu().findItem(R.id.drawer_admin).setVisible(true);
        }

        // Drawer Item Clicks
        binding.navDrawerView.setNavigationItemSelectedListener(item -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            int id = item.getItemId();

            if (id == R.id.drawer_home) {
                binding.bottomNav.setSelectedItemId(R.id.nav_dashboard);
                return true;
            } else if (id == R.id.drawer_find_ride) {
                binding.bottomNav.setSelectedItemId(R.id.nav_find_ride);
                return true;
            } else if (id == R.id.drawer_post_ride) {
                binding.bottomNav.setSelectedItemId(R.id.nav_post_ride);
                return true;
            } else if (id == R.id.drawer_requests) {
                binding.bottomNav.setSelectedItemId(R.id.nav_requests);
                return true;
            } else if (id == R.id.drawer_profile) {
                binding.bottomNav.setSelectedItemId(R.id.nav_profile);
                return true;
            } else if (id == R.id.drawer_admin) {
                Intent adminIntent = new Intent(this, com.metbkc.metride.ui.admin.AdminActivity.class);
                startActivity(adminIntent);
                return true;
            } else if (id == R.id.drawer_help) {
                showHelpDialog();
                return true;
            } else if (id == R.id.drawer_about) {
                Intent aboutIntent = new Intent(this, AboutActivity.class);
                startActivity(aboutIntent);
                return true;
            } else if (id == R.id.drawer_sign_out) {
                showSignOutConfirmDialog();
                return true;
            }
            return false;
        });
    }

    private void setupBackPressedHandler() {
        // Back button closes the drawer first
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding != null && binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                    setEnabled(true);
                }
            }
        });
    }

    private void showHelpDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Help & Support")
                .setMessage("MET RIDE Support Desk\n\n"
                        + "• Emergency SOS: Use in-ride SOS for campus security\n"
                        + "• Verification: Upload student ID & fee receipt on Profile\n"
                        + "• Support Email: support@bkc.met.edu\n"
                        + "• Location: MET League of Colleges, Adgaon, Nashik")
                .setPositiveButton("Contact Email", (d, w) -> {
                    Intent intent = new Intent(Intent.ACTION_SENDTO);
                    intent.setData(Uri.parse("mailto:support@bkc.met.edu"));
                    intent.putExtra(Intent.EXTRA_SUBJECT, "MET RIDE Support Request");
                    try {
                        startActivity(intent);
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void showSignOutConfirmDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Sign Out")
                .setMessage("Are you sure you want to sign out of MET RIDE?")
                .setPositiveButton("Sign Out", (d, w) -> {
                    tokenPrefs.clearAll();
                    ViewUtils.showSuccessSnackbar(binding.getRoot(), "Signed out successfully");
                    Intent intent = new Intent(this, AuthActivity.class);
                    intent.putExtra("EXTRA_LOGOUT_SUCCESS", true);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reconnect socket (ActiveRide screen disconnects the shared singleton)
        if (socketIOManager != null) {
            socketIOManager.connect();
        }

        startNotificationPolling();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopNotificationPolling();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent != null && intent.getBooleanExtra(RideNotifier.EXTRA_OPEN_REQUESTS, false)) {
            if (binding != null && binding.bottomNav != null) {
                binding.bottomNav.setSelectedItemId(R.id.nav_requests);
            }
            intent.removeExtra(RideNotifier.EXTRA_OPEN_REQUESTS);
        }
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void startNotificationPolling() {
        pollHandler.removeCallbacks(pollRunnable);
        pollHandler.post(pollRunnable);
    }

    private void stopNotificationPolling() {
        pollHandler.removeCallbacks(pollRunnable);
    }

    private void fetchNotifications() {
        requestsRepository.getNotifications().observe(this, result -> {
            if (result != null && result.isSuccess() && result.getData() != null) {
                NotificationDto.NotificationsResponse data = result.getData();
                int unreadCount = data.unreadCount;
                updateRequestsBadge(unreadCount);

                if (data.notifications != null) {
                    if (isFirstNotificationLoad) {
                        for (NotificationDto.NotificationItem item : data.notifications) {
                            if (item.id != null) knownNotificationIds.add(item.id);
                        }
                        isFirstNotificationLoad = false;
                    } else {
                        for (NotificationDto.NotificationItem item : data.notifications) {
                            if (item.id != null && !knownNotificationIds.contains(item.id)) {
                                knownNotificationIds.add(item.id);
                                if (!item.read) {
                                    rideNotifier.showNotificationAlert(item);
                                }
                            }
                        }
                    }
                }
            }
        });
    }

    private void observeSocketEvents() {
        socketIOManager.getNewRideRequestEvent().observe(this, json -> {
            if (json == null) return;
            String origin = json.optString("origin", "Pickup");
            String dest = json.optString("destination", "Destination");
            showRideAlertBanner("New Ride Posted", origin + " → " + dest);
        });

        socketIOManager.getRideStatusEvent().observe(this, json -> {
            if (json == null) return;
            String status = json.optString("status", "");
            if ("cancelled".equalsIgnoreCase(status)) {
                showRideAlertBanner("Ride Update", "A ride status has been updated.");
            }
        });
    }

    private void showRideAlertBanner(String title, String message) {
        if (binding == null) return;
        Snackbar snackbar = Snackbar.make(binding.getRoot(), title + ": " + message, Snackbar.LENGTH_LONG);
        snackbar.setAction("VIEW", v -> {
            if (binding != null && binding.bottomNav != null) {
                binding.bottomNav.setSelectedItemId(R.id.nav_requests);
            }
        });
        snackbar.setActionTextColor(getColor(R.color.cherry_primary));
        snackbar.setBackgroundTint(getColor(R.color.dark_surface));
        snackbar.setTextColor(getColor(R.color.white));
        snackbar.show();
    }

    private void updateRequestsBadge(int unreadCount) {
        if (binding == null || binding.bottomNav == null) return;
        if (unreadCount > 0) {
            BadgeDrawable badge = binding.bottomNav.getOrCreateBadge(R.id.nav_requests);
            badge.setVisible(true);
            badge.setBackgroundColor(getColor(R.color.cherry_primary));
            badge.setBadgeTextColor(getColor(R.color.white));
            badge.setNumber(unreadCount);
        } else {
            binding.bottomNav.removeBadge(R.id.nav_requests);
        }
    }

    private void observeSessionEvents() {
        TokenPrefs.getSessionEvents().observe(this, event -> {
            if (event == null) return;
            switch (event) {
                case TokenPrefs.SESSION_EVENT_LOGOUT:
                    Intent logoutIntent = new Intent(this, AuthActivity.class);
                    logoutIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(logoutIntent);
                    finish();
                    break;
                case TokenPrefs.SESSION_EVENT_BLOCKED:
                    Intent blockedIntent = new Intent(this, AccountLockedActivity.class);
                    blockedIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(blockedIntent);
                    finish();
                    break;
                case TokenPrefs.SESSION_EVENT_VERIFY_REQUIRED:
                    showVerificationRequiredDialog();
                    break;
                case TokenPrefs.SESSION_EVENT_TOKEN_REFRESHED:
                    if (socketIOManager != null) {
                        socketIOManager.reconnectAfterRefresh();
                    }
                    break;
            }
        });
    }

    private void showVerificationRequiredDialog() {
        String status = tokenPrefs.getVerificationStatus();
        String msg;
        if ("pending".equalsIgnoreCase(status) || "under_review".equalsIgnoreCase(status)) {
            msg = "Your documents are under review. Ride actions will be unlocked once approved.";
        } else if ("rejected".equalsIgnoreCase(status)) {
            msg = "Your documents were rejected. Please re-upload valid documents on your Profile.";
        } else if (tokenPrefs.isBlocked() || "blocked".equalsIgnoreCase(status)) {
            msg = "Your account is temporarily blocked. Please submit verification documents.";
        } else {
            msg = "Please upload your college ID and fee receipt on the Profile tab to find or post rides.";
        }

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Verification Required")
                .setMessage(msg)
                .setPositiveButton("Verification Documents", (d, w) -> {
                    com.metbkc.metride.ui.profile.ProfileFragment.REQUEST_SCROLL_TO_DOCUMENTS = true;
                    if (navController != null) {
                        binding.bottomNav.setSelectedItemId(R.id.nav_profile);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private android.net.ConnectivityManager.NetworkCallback networkCallback;

    private void setupWindowInsets() {
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(binding.drawerLayout, (v, windowInsets) -> {
            androidx.core.graphics.Insets insets = windowInsets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars());
            binding.topAppBar.setPadding(0, insets.top, 0, 0);
            binding.bottomNav.setPadding(0, 0, 0, insets.bottom);
            return windowInsets;
        });
    }

    private void setupNetworkMonitor() {
        android.net.ConnectivityManager cm = (android.net.ConnectivityManager) getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
        if (cm == null) return;

        android.net.NetworkRequest request = new android.net.NetworkRequest.Builder()
                .addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();

        networkCallback = new android.net.ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(android.net.Network network) {
                runOnUiThread(() -> {
                    if (binding != null) {
                        binding.layoutOfflineBanner.setVisibility(View.GONE);
                    }
                });
            }

            @Override
            public void onLost(android.net.Network network) {
                runOnUiThread(() -> {
                    if (binding != null) {
                        binding.layoutOfflineBanner.setVisibility(View.VISIBLE);
                    }
                });
            }
        };

        android.net.Network activeNetwork = cm.getActiveNetwork();
        android.net.NetworkCapabilities caps = cm.getNetworkCapabilities(activeNetwork);
        boolean isConnected = caps != null && caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET);
        binding.layoutOfflineBanner.setVisibility(isConnected ? View.GONE : View.VISIBLE);

        try {
            cm.registerNetworkCallback(request, networkCallback);
        } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (networkCallback != null) {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager) getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                try {
                    cm.unregisterNetworkCallback(networkCallback);
                } catch (Exception ignored) {}
            }
        }
    }
}
