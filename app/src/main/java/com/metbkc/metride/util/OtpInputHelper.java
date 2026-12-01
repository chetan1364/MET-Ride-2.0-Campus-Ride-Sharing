package com.metbkc.metride.util;

import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

/**
 * Manages 6-digit OTP verification box interactions:
 * - Syncs invisible input with 6 visual cells
 * - Full paste support & auto-advance
 * - 45-second "Resend code" countdown timer
 * - "Code sent to <email>" confirmation text
 */
public class OtpInputHelper {

    private final TextView[] cells;
    private final EditText hiddenInput;
    private final TextView tvCodeSent;
    private final TextView tvCountdown;
    private final TextView btnResend;
    private final TextView tvError;
    private final Runnable onResendRequested;
    private CountDownTimer countDownTimer;

    public OtpInputHelper(TextView[] cells,
                          EditText hiddenInput,
                          TextView tvCodeSent,
                          TextView tvCountdown,
                          TextView btnResend,
                          TextView tvError,
                          Runnable onResendRequested) {
        this.cells = cells;
        this.hiddenInput = hiddenInput;
        this.tvCodeSent = tvCodeSent;
        this.tvCountdown = tvCountdown;
        this.btnResend = btnResend;
        this.tvError = tvError;
        this.onResendRequested = onResendRequested;

        setupWatcher();
        setupResendButton();
    }

    private void setupWatcher() {
        hiddenInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateCells(s != null ? s.toString() : "");
                clearError();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        View.OnClickListener focusListener = v -> {
            hiddenInput.requestFocus();
            if (hiddenInput.getText() != null) {
                hiddenInput.setSelection(hiddenInput.getText().length());
            }
        };
        for (TextView cell : cells) {
            cell.setOnClickListener(focusListener);
        }
    }

    public void updateCells(String text) {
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

    private void setupResendButton() {
        if (btnResend != null) {
            btnResend.setOnClickListener(v -> {
                if (onResendRequested != null) {
                    onResendRequested.run();
                }
            });
        }
    }

    public void onCodeSent(String email) {
        if (tvCodeSent != null) {
            tvCodeSent.setText("Code sent to " + email);
        }
        clear();
        startCountdown(45);
    }

    public void startCountdown(int seconds) {
        if (countDownTimer != null) countDownTimer.cancel();
        if (tvCountdown != null) tvCountdown.setVisibility(View.VISIBLE);
        if (btnResend != null) btnResend.setVisibility(View.GONE);

        countDownTimer = new CountDownTimer(seconds * 1000L, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                long sec = millisUntilFinished / 1000;
                if (tvCountdown != null) {
                    tvCountdown.setText("Resend code in " + sec + "s");
                }
            }

            @Override
            public void onFinish() {
                if (tvCountdown != null) tvCountdown.setVisibility(View.GONE);
                if (btnResend != null) btnResend.setVisibility(View.VISIBLE);
            }
        }.start();
    }

    public String getOtp() {
        return hiddenInput.getText() != null ? hiddenInput.getText().toString().trim() : "";
    }

    public void showError(String msg) {
        if (tvError != null) {
            tvError.setText(msg);
            tvError.setVisibility(View.VISIBLE);
        }
    }

    public void clearError() {
        if (tvError != null) {
            tvError.setVisibility(View.GONE);
        }
    }

    public void clear() {
        hiddenInput.setText("");
        clearError();
    }

    public void destroy() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
    }
}
