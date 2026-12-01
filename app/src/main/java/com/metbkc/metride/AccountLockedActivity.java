package com.metbkc.metride;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.metbkc.metride.data.local.TokenPrefs;
import com.metbkc.metride.data.repository.ProfileRepository;
import com.metbkc.metride.databinding.ActivityAccountLockedBinding;
import com.metbkc.metride.util.ViewUtils;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import okhttp3.MultipartBody;

@AndroidEntryPoint
public class AccountLockedActivity extends AppCompatActivity {

    @Inject
    TokenPrefs tokenPrefs;

    @Inject
    ProfileRepository profileRepository;

    private ActivityAccountLockedBinding binding;

    private enum UploadTarget { ID_CARD, RECEIPT }
    private UploadTarget pendingUpload;

    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    processPickedImage(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Security: Prevent screenshots and recents snapshot of student ID and fee receipt documents
        getWindow().setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE, android.view.WindowManager.LayoutParams.FLAG_SECURE);
        binding = ActivityAccountLockedBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.tvLockedCopyright.setText(ViewUtils.getCopyrightText());
        ViewUtils.setupClickableLogo(binding.ivLockedLogo, this, tokenPrefs);

        setupListeners();
    }

    private void setupListeners() {
        binding.cardUploadId.setOnClickListener(v -> {
            pendingUpload = UploadTarget.ID_CARD;
            galleryLauncher.launch("image/*");
        });

        binding.cardUploadReceipt.setOnClickListener(v -> {
            pendingUpload = UploadTarget.RECEIPT;
            galleryLauncher.launch("image/*");
        });

        binding.btnSupport.setOnClickListener(v -> {
            Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
            emailIntent.setData(Uri.parse("mailto:support@bkc.met.edu"));
            String email = tokenPrefs.getUserEmail();
            emailIntent.putExtra(Intent.EXTRA_SUBJECT, "MET RIDE Account Support: " + (email != null ? email : ""));
            try {
                startActivity(Intent.createChooser(emailIntent, "Contact Support"));
            } catch (Exception e) {
                ViewUtils.showErrorSnackbar(binding.getRoot(), "Email app not found");
            }
        });

        binding.btnLogout.setOnClickListener(v -> {
            tokenPrefs.clearAll();
            Intent intent = new Intent(this, AuthActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void processPickedImage(Uri uri) {
        if (pendingUpload == null) return;

        boolean isId = (pendingUpload == UploadTarget.ID_CARD);
        if (isId) {
            binding.progressIdUpload.setVisibility(View.VISIBLE);
            binding.tvIdStatus.setText("Uploading...");
        } else {
            binding.progressReceiptUpload.setVisibility(View.VISIBLE);
            binding.tvReceiptStatus.setText("Uploading...");
        }

        new Thread(() -> {
            MultipartBody.Part part = ProfileRepository.compressImage(
                    this, uri, "image", isId ? "id_card.jpg" : "receipt.jpg");

            if (part == null) {
                runOnUiThread(() -> {
                    if (isId) {
                        binding.progressIdUpload.setVisibility(View.GONE);
                        binding.tvIdStatus.setText("Failed to process image");
                    } else {
                        binding.progressReceiptUpload.setVisibility(View.GONE);
                        binding.tvReceiptStatus.setText("Failed to process image");
                    }
                    ViewUtils.showErrorSnackbar(binding.getRoot(), "Could not compress image");
                });
                return;
            }

            runOnUiThread(() -> {
                if (isId) {
                    profileRepository.uploadIdCard(part).observe(this, result -> {
                        binding.progressIdUpload.setVisibility(View.GONE);
                        if (result != null && result.isSuccess()) {
                            binding.tvIdStatus.setText("Uploaded successfully");
                            binding.ivIdUploadCheck.setVisibility(View.VISIBLE);
                            ViewUtils.showSuccessSnackbar(binding.getRoot(), "College ID uploaded!");
                        } else {
                            binding.tvIdStatus.setText("Upload failed — tap to retry");
                            ViewUtils.showErrorSnackbar(binding.getRoot(),
                                    result != null ? result.getMessage() : "Upload failed");
                        }
                    });
                } else {
                    profileRepository.uploadReceipt(part).observe(this, result -> {
                        binding.progressReceiptUpload.setVisibility(View.GONE);
                        if (result != null && result.isSuccess()) {
                            binding.tvReceiptStatus.setText("Uploaded successfully");
                            binding.ivReceiptUploadCheck.setVisibility(View.VISIBLE);
                            ViewUtils.showSuccessSnackbar(binding.getRoot(), "Fee receipt uploaded!");
                        } else {
                            binding.tvReceiptStatus.setText("Upload failed — tap to retry");
                            ViewUtils.showErrorSnackbar(binding.getRoot(),
                                    result != null ? result.getMessage() : "Upload failed");
                        }
                    });
                }
            });
        }).start();
    }
}
