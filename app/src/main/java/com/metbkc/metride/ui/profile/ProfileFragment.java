package com.metbkc.metride.ui.profile;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.metbkc.metride.AuthActivity;
import com.metbkc.metride.R;
import com.metbkc.metride.data.repository.ProfileRepository;
import com.metbkc.metride.databinding.FragmentProfileBinding;
import com.metbkc.metride.network.dto.AuthDto;
import com.metbkc.metride.network.dto.ProfileDto;
import com.metbkc.metride.ui.adapter.RideHistoryAdapter;
import com.metbkc.metride.util.ViewUtils;

import android.Manifest;
import android.content.pm.PackageManager;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.activity.result.PickVisualMediaRequest;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.File;
import java.io.IOException;

import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;
import okhttp3.MultipartBody;

/**
 * Profile fragment — handles:
 *  - Verification status banner (server-driven timestamps, not device clock)
 *  - ID card upload card (Camera / Gallery chooser)
 *  - Fee receipt upload card (Camera / Gallery chooser)
 *  - Ride history list
 *  - Sign out
 */
@AndroidEntryPoint
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private ProfileViewModel viewModel;
    private RideHistoryAdapter historyAdapter;

    @javax.inject.Inject
    com.metbkc.metride.data.local.TokenPrefs tokenPrefs;

    public static boolean REQUEST_SCROLL_TO_DOCUMENTS = false;

    // Track which upload slot is being filled
    private enum UploadTarget { ID_CARD, RECEIPT }
    private UploadTarget pendingUpload;
    private Uri cameraPhotoUri;

    // Photo pick via Photo Picker (PickVisualMedia)
    private final ActivityResultLauncher<PickVisualMediaRequest> pickVisualMediaLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) processPickedImage(uri);
            });

    // Camera capture via TakePicture
    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (Boolean.TRUE.equals(success) && cameraPhotoUri != null) {
                    processPickedImage(cameraPhotoUri);
                }
            });

    // Camera permission request
    private final ActivityResultLauncher<String> requestCameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (Boolean.TRUE.equals(isGranted)) {
                    launchCamera();
                } else {
                    ViewUtils.showErrorSnackbar(binding.getRoot(), "Camera permission is required to capture documents.");
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        setupViews();
        setupRecyclerView();
        observeViewModel();

        viewModel.loadProfile();
        viewModel.loadRideHistory();
        checkAndScrollToDocuments();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadProfile();
            viewModel.loadRideHistory();
        }
        checkAndScrollToDocuments();
    }

    private void checkAndScrollToDocuments() {
        if (REQUEST_SCROLL_TO_DOCUMENTS) {
            REQUEST_SCROLL_TO_DOCUMENTS = false;
            scrollToDocuments();
        }
    }

    public void scrollToDocuments() {
        if (binding == null) return;
        binding.layoutProfileScroll.post(() -> {
            if (binding != null && binding.cardUploadId != null) {
                binding.layoutProfileScroll.smoothScrollTo(0, binding.cardUploadId.getTop() - ViewUtils.dpToPx(requireContext(), 20));
            }
        });
    }

    // ── Setup ────────────────────────────────────────────────────────────────

    private void setupViews() {
        String name  = viewModel.getUserName();
        String email = viewModel.getUserEmail();
        if (name  != null) binding.tvProfileName.setText(name);
        if (email != null) binding.tvProfileEmail.setText(email);

        binding.btnLogout.setOnClickListener(v -> showLogoutDialog());
        binding.btnAbout.setOnClickListener(v -> startActivity(new Intent(requireContext(), com.metbkc.metride.AboutActivity.class)));
        binding.tvProfileCopyright.setText(ViewUtils.getCopyrightText());

        // Whole upload cards open chooser (Camera / Gallery)
        binding.cardUploadId.setOnClickListener(v -> showImageChooser(UploadTarget.ID_CARD));
        binding.cardUploadReceipt.setOnClickListener(v -> showImageChooser(UploadTarget.RECEIPT));
    }

    private void showImageChooser(UploadTarget target) {
        pendingUpload = target;
        String title = (target == UploadTarget.ID_CARD) ? "Upload Student ID Card" : "Upload College Fee Receipt";
        CharSequence[] options = {"Take Photo with Camera", "Choose from Gallery"};

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(title)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        checkCameraPermissionAndLaunch();
                    } else {
                        launchGallery();
                    }
                })
                .show();
    }

    private void checkCameraPermissionAndLaunch() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        try {
            File photoFile = File.createTempFile("doc_" + System.currentTimeMillis(), ".jpg", requireContext().getCacheDir());
            cameraPhotoUri = FileProvider.getUriForFile(requireContext(),
                    requireContext().getPackageName() + ".fileprovider", photoFile);
            takePictureLauncher.launch(cameraPhotoUri);
        } catch (IOException e) {
            ViewUtils.showErrorSnackbar(binding.getRoot(), "Failed to create photo file: " + e.getMessage());
        }
    }

    private void launchGallery() {
        pickVisualMediaLauncher.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
    }

    private void setupRecyclerView() {
        historyAdapter = new RideHistoryAdapter();
        binding.rvRideHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvRideHistory.setAdapter(historyAdapter);
    }

    // ── Observe ──────────────────────────────────────────────────────────────

    private void observeViewModel() {
        viewModel.getProfileData().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result.isSuccess() && result.getData() != null) {
                AuthDto.UserData user = result.getData();
                bindProfileHeader(user);
                updateVerificationBanner(user);
                updateUploadCards(user);
            }
        });

        viewModel.getRideHistoryData().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result.isSuccess() && result.getData() != null) {
                ProfileDto.RideHistoryResponse resp = result.getData();
                boolean hasHistory = resp.rideHistory != null && !resp.rideHistory.isEmpty();
                binding.tvEmptyHistory.setVisibility(hasHistory ? View.GONE : View.VISIBLE);
                binding.rvRideHistory.setVisibility(hasHistory ? View.VISIBLE : View.GONE);
                if (hasHistory) historyAdapter.setItems(resp.rideHistory);
            }
        });

        viewModel.getUploadIdResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            resetUploadUI(true);
            if (result.isSuccess()) {
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "ID card uploaded successfully");
                binding.tvIdStatus.setText("Uploaded");
                viewModel.loadProfile(); // refresh to get updated status and banner
            } else if (result.isError()) {
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
                checkAccountBlocked(result.getMessage());
            }
        });

        viewModel.getUploadReceiptResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            resetUploadUI(false);
            if (result.isSuccess()) {
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "Receipt uploaded successfully");
                binding.tvReceiptStatus.setText("Uploaded");
                viewModel.loadProfile(); // refresh to get updated status and banner
            } else if (result.isError()) {
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
                checkAccountBlocked(result.getMessage());
            }
        });
    }

    private void checkAccountBlocked(String message) {
        if ((message != null && (message.contains("account_blocked") || message.toLowerCase().contains("blocked"))) || (tokenPrefs != null && tokenPrefs.isBlocked())) {
            if (tokenPrefs != null) {
                tokenPrefs.saveBlocked(true);
            }
            if (isAdded() && getActivity() != null) {
                Intent lockedIntent = new Intent(requireContext(), com.metbkc.metride.AccountLockedActivity.class);
                lockedIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(lockedIntent);
                requireActivity().finish();
            }
        }
    }

    // ── Profile header binding ────────────────────────────────────────────────

    private void bindProfileHeader(AuthDto.UserData user) {
        if (user.name  != null) binding.tvProfileName.setText(user.name);
        if (user.email != null) binding.tvProfileEmail.setText(user.email);

        binding.tvRidesGiven.setText(String.valueOf(user.ridesGiven));
        binding.tvRidesTaken.setText(String.valueOf(user.ridesTaken));
        binding.tvUserRating.setText(
                String.format(Locale.getDefault(), "%.1f ★", user.avgRating > 0 ? user.avgRating : 5.0));
    }

    // ── Verification banner (server-timestamps, not device clock) ────────────

    /**
     * Renders the top banner based on server-provided {@code verificationStatus}
     * and {@code verificationDeadline}/{@code blockDeadline}. Never trusts the device clock.
     * If {@code isBlocked} is true, shows full-screen blocked state overlay.
     */
    private void updateVerificationBanner(AuthDto.UserData user) {
        boolean isBlocked = user.isBlocked || "blocked".equalsIgnoreCase(user.verificationStatus);
        if (isBlocked && isAdded() && getActivity() != null) {
            tokenPrefs.saveBlocked(true);
            Intent lockedIntent = new Intent(requireContext(), com.metbkc.metride.AccountLockedActivity.class);
            lockedIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(lockedIntent);
            requireActivity().finish();
            return;
        }
        if (isBlocked) {
            binding.layoutBlockedState.setVisibility(View.VISIBLE);
            binding.layoutProfileScroll.setVisibility(View.GONE);

            binding.btnBlockedUploadId.setOnClickListener(v -> {
                showImageChooser(UploadTarget.ID_CARD);
            });

            binding.btnBlockedUploadReceipt.setOnClickListener(v -> {
                showImageChooser(UploadTarget.RECEIPT);
            });

            binding.btnBlockedSupport.setOnClickListener(v -> {
                Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
                emailIntent.setData(Uri.parse("mailto:support@bkc.met.edu"));
                emailIntent.putExtra(Intent.EXTRA_SUBJECT, "MET RIDE Account Support: " + (user.email != null ? user.email : ""));
                try {
                    startActivity(Intent.createChooser(emailIntent, "Contact Support"));
                } catch (Exception e) {
                    ViewUtils.showErrorSnackbar(binding.getRoot(), "Email app not found");
                }
            });

            binding.btnBlockedLogout.setOnClickListener(v -> showLogoutDialog());
            return;
        }

        binding.layoutBlockedState.setVisibility(View.GONE);
        binding.layoutProfileScroll.setVisibility(View.VISIBLE);

        // Only show "Verified MET BKC Member" when verificationStatus == "verified" from fresh GET /api/profile
        String status = user.verificationStatus != null
                ? user.verificationStatus.trim().toLowerCase() : "unverified";

        if ("verified".equals(status)) {
            binding.layoutVerifiedBadge.setVisibility(View.VISIBLE);
            binding.chipProfileStatus.setVisibility(View.GONE);
            binding.tvVerificationBadge.setText("Verified MET BKC Member");
            binding.tvVerificationBadge.setTextColor(requireContext().getColor(R.color.success_green));
            binding.ivVerificationIcon.setImageResource(R.drawable.ic_check_circle);
            binding.ivVerificationIcon.setColorFilter(requireContext().getColor(R.color.success_green));
            binding.bannerVerification.setVisibility(View.GONE);
        } else {
            binding.layoutVerifiedBadge.setVisibility(View.GONE);
            binding.chipProfileStatus.setVisibility(View.VISIBLE);

            if ("pending".equals(status) || "under_review".equals(status)) {
                binding.chipProfileStatus.setText("Under review");
                binding.chipProfileStatus.setChipBackgroundColorResource(R.color.chip_warning_bg);
                binding.chipProfileStatus.setTextColor(requireContext().getColor(R.color.warning_color));
                binding.chipProfileStatus.setChipIconResource(R.drawable.ic_shield);
                binding.chipProfileStatus.setChipIconTintResource(R.color.warning_color);

                showBanner(requireContext().getColor(R.color.sky_blue),
                        "Verification in review — we'll notify you shortly.", false);
            } else if ("rejected".equals(status)) {
                String reason = user.rejectionReason != null && !user.rejectionReason.trim().isEmpty()
                        ? user.rejectionReason.trim() : "Please re-upload clearer documents";
                binding.chipProfileStatus.setText("Rejected: " + reason);
                binding.chipProfileStatus.setChipBackgroundColorResource(R.color.cherry_container);
                binding.chipProfileStatus.setTextColor(requireContext().getColor(R.color.cherry_primary));
                binding.chipProfileStatus.setChipIconResource(R.drawable.ic_alert_triangle);
                binding.chipProfileStatus.setChipIconTintResource(R.color.cherry_primary);

                showBanner(requireContext().getColor(R.color.danger_red),
                        "Verification rejected: " + reason, true);
            } else {
                binding.chipProfileStatus.setText("Not verified — upload documents");
                binding.chipProfileStatus.setChipBackgroundColorResource(R.color.cherry_container);
                binding.chipProfileStatus.setTextColor(requireContext().getColor(R.color.cherry_primary));
                binding.chipProfileStatus.setChipIconResource(R.drawable.ic_camera);
                binding.chipProfileStatus.setChipIconTintResource(R.color.cherry_primary);

                String deadline = user.verificationDeadline != null ? user.verificationDeadline : user.blockDeadline;
                String hoursMsg = hoursRemainingMessage(deadline);
                boolean urgent = isUrgent(deadline);
                int bannerColor = urgent
                        ? requireContext().getColor(R.color.danger_red)
                        : requireContext().getColor(R.color.warning_amber);
                showBanner(bannerColor,
                        "Verification pending — upload your ID and receipt to keep using METRIDE."
                                + (hoursMsg.isEmpty() ? "" : " " + hoursMsg),
                        true);
            }

            binding.chipProfileStatus.setOnClickListener(v -> scrollToDocuments());
        }
    }

    private void showBanner(int bgColor, String message, boolean showUploadBtn) {
        binding.bannerVerification.setBackgroundColor(bgColor);
        binding.bannerVerification.setVisibility(View.VISIBLE);
        binding.tvBannerMessage.setText(message);
        binding.btnBannerAction.setVisibility(showUploadBtn ? View.VISIBLE : View.GONE);
        if (showUploadBtn) {
            binding.btnBannerAction.setOnClickListener(v ->
                    binding.cardUploadId.performClick());
        }
    }

    /** Parses ISO-8601 deadline and returns a human "X hours remaining" string using server-synchronized time. */
    private String hoursRemainingMessage(String deadline) {
        if (deadline == null) return "";
        try {
            java.time.Instant dl = java.time.Instant.parse(deadline);
            long serverNowMs = System.currentTimeMillis() + (tokenPrefs != null ? tokenPrefs.getServerTimeOffset() : 0);
            java.time.Instant serverNow = java.time.Instant.ofEpochMilli(serverNowMs);
            long hours = java.time.temporal.ChronoUnit.HOURS.between(serverNow, dl);
            if (hours <= 0) return "Deadline passed.";
            return hours + " hour" + (hours == 1 ? "" : "s") + " remaining.";
        } catch (Exception e) { return ""; }
    }

    private boolean isUrgent(String deadline) {
        if (deadline == null) return false;
        try {
            java.time.Instant dl = java.time.Instant.parse(deadline);
            long serverNowMs = System.currentTimeMillis() + (tokenPrefs != null ? tokenPrefs.getServerTimeOffset() : 0);
            java.time.Instant serverNow = java.time.Instant.ofEpochMilli(serverNowMs);
            long hours = java.time.temporal.ChronoUnit.HOURS.between(serverNow, dl);
            return hours < 24;
        } catch (Exception e) { return false; }
    }

    // ── Upload card state ────────────────────────────────────────────────────

    private void updateUploadCards(AuthDto.UserData user) {
        // ID card
        if (user.idCardUrl != null && !user.idCardUrl.isEmpty()) {
            binding.tvIdStatus.setText("Uploaded");
            binding.tvIdReplaceAction.setVisibility(View.VISIBLE);
            Glide.with(this)
                    .load(user.idCardUrl)
                    .override(160, 160)
                    .centerCrop()
                    .placeholder(R.drawable.ic_camera)
                    .error(R.drawable.ic_camera)
                    .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                    .into(binding.ivIdCardThumb);
            binding.ivIdCardThumb.clearColorFilter();
            showStatusChip(binding.chipIdStatus, user.verificationStatus);
        } else {
            binding.tvIdStatus.setText("Tap to upload college ID");
            binding.tvIdReplaceAction.setVisibility(View.GONE);
            binding.chipIdStatus.setVisibility(View.GONE);
        }
        // Receipt
        String receiptUrl = user.getFeeReceiptUrl();
        if (receiptUrl != null && !receiptUrl.isEmpty()) {
            binding.tvReceiptStatus.setText("Uploaded");
            binding.tvReceiptReplaceAction.setVisibility(View.VISIBLE);
            Glide.with(this)
                    .load(receiptUrl)
                    .override(160, 160)
                    .centerCrop()
                    .placeholder(R.drawable.ic_fuel)
                    .error(R.drawable.ic_fuel)
                    .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                    .into(binding.ivReceiptThumb);
            binding.ivReceiptThumb.clearColorFilter();
            showStatusChip(binding.chipReceiptStatus, user.verificationStatus);
        } else {
            binding.tvReceiptStatus.setText("Tap to upload payment receipt");
            binding.tvReceiptReplaceAction.setVisibility(View.GONE);
            binding.chipReceiptStatus.setVisibility(View.GONE);
        }
    }

    private void showStatusChip(com.google.android.material.chip.Chip chip, String status) {
        chip.setVisibility(View.VISIBLE);
        if ("verified".equals(status)) {
            chip.setText("Verified");
            chip.setChipBackgroundColorResource(R.color.success_green_light);
        } else if ("rejected".equals(status)) {
            chip.setText("Rejected");
            chip.setChipBackgroundColorResource(R.color.danger_red_light);
        } else {
            chip.setText("Pending");
            chip.setChipBackgroundColorResource(R.color.warning_amber_light);
        }
    }

    // ── Image pick + compress + upload ────────────────────────────────────────

    private void processPickedImage(Uri uri) {
        if (pendingUpload == null) return;

        boolean isId = (pendingUpload == UploadTarget.ID_CARD);

        // Show progress
        if (isId) {
            binding.progressIdUpload.setVisibility(View.VISIBLE);
            Glide.with(this)
                    .load(uri)
                    .override(160, 160)
                    .centerCrop()
                    .placeholder(R.drawable.ic_camera)
                    .error(R.drawable.ic_camera)
                    .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                    .into(binding.ivIdCardThumb);
            binding.ivIdCardThumb.clearColorFilter();
            binding.ivIdUploadArrow.setVisibility(View.GONE);
        } else {
            binding.progressReceiptUpload.setVisibility(View.VISIBLE);
            Glide.with(this)
                    .load(uri)
                    .override(160, 160)
                    .centerCrop()
                    .placeholder(R.drawable.ic_fuel)
                    .error(R.drawable.ic_fuel)
                    .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                    .into(binding.ivReceiptThumb);
            binding.ivReceiptThumb.clearColorFilter();
            binding.ivReceiptUploadArrow.setVisibility(View.GONE);
        }

        // Compress + upload on a background thread
        new Thread(() -> {
            String fileName = isId ? "id_card.jpg" : "receipt.jpg";
            MultipartBody.Part part = ProfileRepository.compressImage(
                    requireContext(), uri, "image", fileName);

            if (part == null) {
                requireActivity().runOnUiThread(() -> {
                    resetUploadUI(isId);
                    ViewUtils.showErrorSnackbar(binding.getRoot(), "Failed to process image");
                });
                return;
            }

            requireActivity().runOnUiThread(() -> {
                if (isId) viewModel.uploadIdCard(part);
                else      viewModel.uploadReceipt(part);
            });
        }).start();
    }

    private void resetUploadUI(boolean isId) {
        if (isId) {
            binding.progressIdUpload.setVisibility(View.GONE);
            binding.ivIdUploadArrow.setVisibility(View.VISIBLE);
        } else {
            binding.progressReceiptUpload.setVisibility(View.GONE);
            binding.ivReceiptUploadArrow.setVisibility(View.VISIBLE);
        }
    }

    // ── Logout ───────────────────────────────────────────────────────────────

    private void showLogoutDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Sign Out")
                .setMessage("Are you sure you want to sign out of MET Ride?")
                .setPositiveButton("Sign Out", (dialog, which) -> {
                    viewModel.logout();
                    Intent intent = new Intent(requireActivity(), AuthActivity.class);
                    intent.putExtra("EXTRA_LOGOUT_SUCCESS", true);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                            | Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    requireActivity().finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
