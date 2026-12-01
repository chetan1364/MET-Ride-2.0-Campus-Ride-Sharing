package com.metbkc.metride.ui.admin;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.metbkc.metride.R;
import com.metbkc.metride.databinding.ActivityVerificationDetailBinding;
import com.metbkc.metride.network.dto.AdminDto;
import com.metbkc.metride.ui.widget.ZoomableImageView;
import com.metbkc.metride.util.ViewUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class VerificationDetailActivity extends AppCompatActivity {

    public static final String EXTRA_USER = "extra_user";
    public static final String EXTRA_USER_ID = "extra_user_id";
    private static final String TAG = "VerificationDetail";

    private ActivityVerificationDetailBinding binding;
    private AdminViewModel viewModel;
    private AdminDto.AdminUser currentUser;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Security: Prevent screenshots and recents snapshot of student ID and fee receipt documents
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);

        binding = ActivityVerificationDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(AdminViewModel.class);

        binding.toolbarVerificationDetail.setNavigationOnClickListener(v -> finish());

        currentUser = (AdminDto.AdminUser) getIntent().getSerializableExtra(EXTRA_USER);
        userId = getIntent().getStringExtra(EXTRA_USER_ID);
        if (currentUser != null && userId == null) {
            userId = currentUser.id;
        }

        if (currentUser != null) {
            populateUI(currentUser);
        }

        fetchFreshUserDetail();
        setupActionButtons();
    }

    private void fetchFreshUserDetail() {
        if (userId == null || userId.trim().isEmpty()) return;

        viewModel.getUserDetail(userId).observe(this, result -> {
            if (result == null) return;
            if (result.isSuccess() && result.getData() != null) {
                currentUser = result.getData();
                populateUI(currentUser);
            } else if (result.isError()) {
                Log.e(TAG, "Failed to load user detail: " + result.getMessage());
            }
        });
    }

    private void populateUI(AdminDto.AdminUser user) {
        if (user == null) return;

        // Header info
        String name = user.name != null && !user.name.trim().isEmpty() ? user.name : "Student";
        binding.tvDetailStudentName.setText(name);
        binding.toolbarVerificationDetail.setTitle(name);
        binding.tvDetailStudentEmail.setText(user.email != null ? user.email : "");

        if (user.institute != null && !user.institute.trim().isEmpty()) {
            binding.tvDetailInstitute.setText(user.institute);
        }

        // Submitted date
        String dateStr = user.submittedAt != null ? user.submittedAt : user.createdAt;
        if (dateStr != null && !dateStr.trim().isEmpty()) {
            binding.tvDetailSubmittedDate.setText(formatDate(dateStr));
        }

        // Status badge
        boolean isBlocked = user.isBlocked;
        String status = user.verificationStatus != null ? user.verificationStatus.trim().toLowerCase() : "unverified";

        if (isBlocked) {
            binding.tvDetailStatusBadge.setText("BLOCKED");
            binding.tvDetailStatusBadge.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.cherry_primary)));
            binding.tvDetailStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.white));
            binding.btnUnblockUser.setVisibility(View.VISIBLE);
        } else {
            binding.btnUnblockUser.setVisibility(View.GONE);
            switch (status) {
                case "verified":
                    binding.tvDetailStatusBadge.setText("VERIFIED");
                    binding.tvDetailStatusBadge.setBackgroundTintList(ColorStateList.valueOf(
                            ContextCompat.getColor(this, R.color.success_color)));
                    binding.tvDetailStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.white));
                    break;
                case "pending":
                    binding.tvDetailStatusBadge.setText("PENDING REVIEW");
                    binding.tvDetailStatusBadge.setBackgroundTintList(ColorStateList.valueOf(
                            ContextCompat.getColor(this, R.color.warning_color)));
                    binding.tvDetailStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.white));
                    break;
                case "rejected":
                    binding.tvDetailStatusBadge.setText("REJECTED");
                    binding.tvDetailStatusBadge.setBackgroundTintList(ColorStateList.valueOf(
                            ContextCompat.getColor(this, R.color.cherry_primary)));
                    binding.tvDetailStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.white));
                    break;
                default:
                    binding.tvDetailStatusBadge.setText("UNVERIFIED");
                    binding.tvDetailStatusBadge.setBackgroundTintList(ColorStateList.valueOf(
                            ContextCompat.getColor(this, R.color.alabaster_outline)));
                    binding.tvDetailStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                    break;
            }
        }

        // Rejection reason
        if ("rejected".equals(status) && user.rejectionReason != null && !user.rejectionReason.trim().isEmpty()) {
            binding.layoutRejectionNotice.setVisibility(View.VISIBLE);
            binding.tvDetailRejectionReason.setText(user.rejectionReason);
        } else {
            binding.layoutRejectionNotice.setVisibility(View.GONE);
        }

        // Documents: ID Card and Fee Receipt
        boolean hasId = user.idCardUrl != null && !user.idCardUrl.trim().isEmpty();
        boolean hasReceipt = user.feeReceiptUrl != null && !user.feeReceiptUrl.trim().isEmpty();

        // 1. ID Card Image
        if (hasId) {
            binding.ivDetailIdCard.setVisibility(View.VISIBLE);
            binding.layoutIdMissing.setVisibility(View.GONE);
            binding.badgeZoomId.setVisibility(View.VISIBLE);
            binding.progressIdCard.setVisibility(View.VISIBLE);

            // API URL is already absolute and signed; do NOT prefix base URL
            Glide.with(this)
                    .load(user.idCardUrl)
                    .override(800, 600)
                    .centerCrop()
                    .placeholder(R.drawable.ic_camera)
                    .error(R.drawable.ic_alert_triangle)
                    .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                            binding.progressIdCard.setVisibility(View.GONE);
                            Log.e(TAG, "Glide ID image load failed: " + (e != null ? e.getMessage() : "unknown"));
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                            binding.progressIdCard.setVisibility(View.GONE);
                            return false;
                        }
                    })
                    .into(binding.ivDetailIdCard);

            binding.cardDetailIdImage.setOnClickListener(v ->
                    openFullScreenViewer(user.idCardUrl, (user.name != null ? user.name : "Student") + " - Student ID"));
        } else {
            binding.ivDetailIdCard.setVisibility(View.GONE);
            binding.layoutIdMissing.setVisibility(View.VISIBLE);
            binding.badgeZoomId.setVisibility(View.GONE);
            binding.progressIdCard.setVisibility(View.GONE);
            binding.cardDetailIdImage.setOnClickListener(null);
        }

        // 2. Fee Receipt Image
        if (hasReceipt) {
            binding.ivDetailFeeReceipt.setVisibility(View.VISIBLE);
            binding.layoutReceiptMissing.setVisibility(View.GONE);
            binding.badgeZoomReceipt.setVisibility(View.VISIBLE);
            binding.progressReceipt.setVisibility(View.VISIBLE);

            // API URL is already absolute and signed; do NOT prefix base URL
            Glide.with(this)
                    .load(user.feeReceiptUrl)
                    .override(800, 600)
                    .centerCrop()
                    .placeholder(R.drawable.ic_fuel)
                    .error(R.drawable.ic_alert_triangle)
                    .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                            binding.progressReceipt.setVisibility(View.GONE);
                            Log.e(TAG, "Glide receipt image load failed: " + (e != null ? e.getMessage() : "unknown"));
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                            binding.progressReceipt.setVisibility(View.GONE);
                            return false;
                        }
                    })
                    .into(binding.ivDetailFeeReceipt);

            binding.cardDetailReceiptImage.setOnClickListener(v ->
                    openFullScreenViewer(user.feeReceiptUrl, (user.name != null ? user.name : "Student") + " - Fee Receipt"));
        } else {
            binding.ivDetailFeeReceipt.setVisibility(View.GONE);
            binding.layoutReceiptMissing.setVisibility(View.VISIBLE);
            binding.badgeZoomReceipt.setVisibility(View.GONE);
            binding.progressReceipt.setVisibility(View.GONE);
            binding.cardDetailReceiptImage.setOnClickListener(null);
        }

        // Verification Approval Eligibility
        boolean canApprove = hasId && hasReceipt && !"verified".equals(status);
        binding.btnApproveVerification.setEnabled(canApprove);
        if (!hasId || !hasReceipt) {
            binding.tvMissingDocumentsHint.setVisibility(View.VISIBLE);
            if (!hasId && !hasReceipt) {
                binding.tvMissingDocumentsHint.setText("⚠️ Cannot approve: both ID card and fee receipt documents are missing.");
            } else if (!hasId) {
                binding.tvMissingDocumentsHint.setText("⚠️ Cannot approve: student ID card document is missing.");
            } else {
                binding.tvMissingDocumentsHint.setText("⚠️ Cannot approve: college fee receipt document is missing.");
            }
            binding.btnApproveVerification.setAlpha(0.5f);
        } else {
            binding.tvMissingDocumentsHint.setVisibility(View.GONE);
            binding.btnApproveVerification.setAlpha(1.0f);
        }
    }

    private void setupActionButtons() {
        binding.btnApproveVerification.setOnClickListener(v -> onApproveClicked());
        binding.btnRejectVerification.setOnClickListener(v -> onRejectClicked());
        binding.btnUnblockUser.setOnClickListener(v -> onUnblockClicked());
    }

    private void onApproveClicked() {
        if (currentUser == null) return;

        new MaterialAlertDialogBuilder(this)
                .setTitle("Approve Verification")
                .setMessage("Approve ID and fee receipt documents for " +
                        (currentUser.name != null ? currentUser.name : "this student") +
                        "? They will receive verified status with full campus carpooling access.")
                .setPositiveButton("Approve", (d, w) -> {
                    showLoading(true);
                    viewModel.verifyUser(currentUser.id, "approve", null).observe(this, result -> {
                        showLoading(false);
                        if (result != null && result.isSuccess()) {
                            ViewUtils.showSuccessSnackbar(binding.getRoot(), "Student approved successfully!");
                            fetchFreshUserDetail();
                        } else if (result != null && result.isError()) {
                            Log.e(TAG, "Approve failed: " + result.getMessage());
                            ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void onRejectClicked() {
        if (currentUser == null) return;

        FrameLayout container = new FrameLayout(this);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        int margin = (int) (16 * getResources().getDisplayMetrics().density);
        params.leftMargin = margin;
        params.rightMargin = margin;
        params.topMargin = margin / 2;

        EditText etReason = new EditText(this);
        etReason.setHint("Reason (e.g. blurry image, expired ID, invalid receipt)");
        etReason.setLayoutParams(params);
        container.addView(etReason);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Reject Verification")
                .setMessage("Please specify why the verification request is being rejected:")
                .setView(container)
                .setPositiveButton("Reject", (d, w) -> {
                    String reason = etReason.getText().toString().trim();
                    showLoading(true);
                    viewModel.verifyUser(currentUser.id, "reject", reason.isEmpty() ? null : reason)
                            .observe(this, result -> {
                                showLoading(false);
                                if (result != null && result.isSuccess()) {
                                    ViewUtils.showSuccessSnackbar(binding.getRoot(), "Verification rejected.");
                                    fetchFreshUserDetail();
                                } else if (result != null && result.isError()) {
                                    Log.e(TAG, "Reject failed: " + result.getMessage());
                                    ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
                                }
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void onUnblockClicked() {
        if (currentUser == null) return;

        new MaterialAlertDialogBuilder(this)
                .setTitle("Unblock Account")
                .setMessage("Restore campus carpool access for " +
                        (currentUser.name != null ? currentUser.name : "this student") + "?")
                .setPositiveButton("Unblock", (d, w) -> {
                    showLoading(true);
                    viewModel.unblockUser(currentUser.id).observe(this, result -> {
                        showLoading(false);
                        if (result != null && result.isSuccess()) {
                            ViewUtils.showSuccessSnackbar(binding.getRoot(), "Student unblocked successfully.");
                            fetchFreshUserDetail();
                        } else if (result != null && result.isError()) {
                            Log.e(TAG, "Unblock failed: " + result.getMessage());
                            ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showLoading(boolean show) {
        binding.layoutDetailProgress.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void openFullScreenViewer(String url, String title) {
        if (url == null || url.trim().isEmpty() || isFinishing()) return;

        Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.setContentView(R.layout.dialog_fullscreen_image_viewer);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            window.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
        }

        ZoomableImageView ivZoom = dialog.findViewById(R.id.ivFullZoomable);
        TextView tvTitle = dialog.findViewById(R.id.tvViewerTitle);
        View btnClose = dialog.findViewById(R.id.btnViewerClose);
        ProgressBar progressBar = dialog.findViewById(R.id.progressViewer);
        TextView tvError = dialog.findViewById(R.id.tvViewerError);

        if (tvTitle != null) tvTitle.setText(title);
        if (btnClose != null) btnClose.setOnClickListener(v -> dialog.dismiss());

        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        if (tvError != null) tvError.setVisibility(View.GONE);

        // Load image directly via Glide (signed URL, no base URL prefix)
        Glide.with(this)
                .load(url)
                .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                .listener(new RequestListener<Drawable>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                        if (progressBar != null) progressBar.setVisibility(View.GONE);
                        if (tvError != null) tvError.setVisibility(View.VISIBLE);
                        Log.e(TAG, "Full-screen viewer image failed to load: " + (e != null ? e.getMessage() : "unknown"));
                        return false;
                    }

                    @Override
                    public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                        if (progressBar != null) progressBar.setVisibility(View.GONE);
                        if (ivZoom != null) ivZoom.resetZoom();
                        return false;
                    }
                })
                .into(ivZoom);

        dialog.show();
    }

    private String formatDate(String rawDate) {
        try {
            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            Date date = isoFormat.parse(rawDate.length() >= 19 ? rawDate.substring(0, 19) : rawDate);
            if (date != null) {
                SimpleDateFormat displayFormat = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
                return displayFormat.format(date);
            }
        } catch (Exception ignored) {
        }
        if (rawDate.length() >= 10) {
            return rawDate.substring(0, 10);
        }
        return rawDate;
    }
}
