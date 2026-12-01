package com.metbkc.metride.ui.activeride;

import android.content.Context;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.metbkc.metride.R;
import com.metbkc.metride.databinding.BottomSheetOtpVerifyBinding;

/**
 * Driver-side OTP verification bottom sheet.
 *
 * Shows when the driver arrives at pickup. The passenger reads out their OTP;
 * the driver types it here to start the ride.
 *
 * Client-side throttle:
 *   - Max 5 wrong attempts before a 60-second lockout.
 *   - The server also rate-limits independently (see backend).
 */
public class OtpVerifyBottomSheet extends BottomSheetDialogFragment {

    public static final String TAG = "OtpVerifyBottomSheet";

    private static final int   MAX_ATTEMPTS  = 5;
    private static final long  LOCKOUT_MS    = 60_000L;

    private BottomSheetOtpVerifyBinding binding;
    private OtpVerifyListener listener;

    private int  failedAttempts = 0;
    private boolean locked      = false;
    private CountDownTimer lockoutTimer;

    /** Called back on successful or failed verify */
    public interface OtpVerifyListener {
        void onOtpSubmitted(String otp);
    }

    public static OtpVerifyBottomSheet newInstance() {
        return new OtpVerifyBottomSheet();
    }

    /** Attach listener from the host Activity/Fragment. */
    public void setOtpVerifyListener(OtpVerifyListener l) {
        this.listener = l;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetOtpVerifyBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Connect text watcher to 6 OTP cells
        binding.etOtpInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateOtpCells(s != null ? s.toString() : "");
                clearError();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        // Auto-show keyboard
        binding.etOtpInput.post(() -> {
            binding.etOtpInput.requestFocus();
            InputMethodManager imm = (InputMethodManager)
                    requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(binding.etOtpInput, InputMethodManager.SHOW_IMPLICIT);
        });

        binding.btnVerifyOtpSubmit.setOnClickListener(v -> onVerifyClicked());
    }

    private void updateOtpCells(String text) {
        android.widget.TextView[] cells = new android.widget.TextView[]{
                binding.otpCell1, binding.otpCell2, binding.otpCell3,
                binding.otpCell4, binding.otpCell5, binding.otpCell6
        };
        for (int i = 0; i < cells.length; i++) {
            if (i < text.length()) {
                cells[i].setText(String.valueOf(text.charAt(i)));
                cells[i].setSelected(true);
            } else {
                cells[i].setText("");
                cells[i].setSelected(i == text.length());
            }
        }
    }

    // ── Submit handling ──────────────────────────────────────────────────────

    private void onVerifyClicked() {
        if (locked) return;

        String otp = binding.etOtpInput.getText() != null
                ? binding.etOtpInput.getText().toString().trim()
                : "";

        if (otp.length() < 4 || otp.length() > 6) {
            showError("Please enter a valid OTP");
            return;
        }

        clearError();
        if (listener != null) listener.onOtpSubmitted(otp);
    }

    // ── Public API called by host after server response ──────────────────────

    /** Call this from the host when the server returns success. */
    public void onVerifySuccess() {
        dismiss();
    }

    /** Call this from the host when the server returns an error. */
    public void onVerifyFailure(String serverMessage) {
        failedAttempts++;
        if (failedAttempts >= MAX_ATTEMPTS) {
            startLockout();
        } else {
            int remaining = MAX_ATTEMPTS - failedAttempts;
            showError((serverMessage != null ? serverMessage : "Invalid OTP")
                    + " — " + remaining + " attempt" + (remaining == 1 ? "" : "s") + " left");
        }
        binding.etOtpInput.setText("");
    }

    // ── Lockout ──────────────────────────────────────────────────────────────

    private void startLockout() {
        locked = true;
        binding.btnVerifyOtpSubmit.setEnabled(false);
        binding.etOtpInput.setEnabled(false);
        binding.tvOtpError.setText("Too many wrong attempts. Wait for cooldown.");
        binding.tvOtpError.setVisibility(View.VISIBLE);
        binding.tvLockoutCountdown.setVisibility(View.VISIBLE);

        lockoutTimer = new CountDownTimer(LOCKOUT_MS, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long secs = millisUntilFinished / 1000;
                binding.tvLockoutCountdown.setText("Try again in " + secs + "s");
            }
            @Override
            public void onFinish() {
                locked = false;
                failedAttempts = 0;
                binding.btnVerifyOtpSubmit.setEnabled(true);
                binding.etOtpInput.setEnabled(true);
                binding.tvOtpError.setVisibility(View.GONE);
                binding.tvLockoutCountdown.setVisibility(View.GONE);
            }
        }.start();
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void showError(String msg) {
        binding.tvOtpError.setText(msg);
        binding.tvOtpError.setVisibility(View.VISIBLE);
    }

    private void clearError() {
        binding.tvOtpError.setVisibility(View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (lockoutTimer != null) lockoutTimer.cancel();
        binding = null;
    }
}
