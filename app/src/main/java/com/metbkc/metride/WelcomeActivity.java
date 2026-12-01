package com.metbkc.metride;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.google.android.material.button.MaterialButton;
import com.metbkc.metride.data.local.TokenPrefs;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * Landing screen shown on first open (or after logout).
 * Performs auto-login if a valid access token already exists.
 * Animates in via fade + slight translateY using ViewPropertyAnimator
 * (no Lottie dependency to keep APK size down).
 */
@AndroidEntryPoint
public class WelcomeActivity extends AppCompatActivity {

    @Inject
    TokenPrefs tokenPrefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Auto-login: if user already has a valid token, skip straight to main
        if (tokenPrefs != null && tokenPrefs.hasAccessToken()) {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        setContentView(R.layout.activity_welcome);

        MaterialButton btnRegister = findViewById(R.id.btnRegister);
        MaterialButton btnLogin    = findViewById(R.id.btnLogin);
        android.widget.TextView tvCopyright = findViewById(R.id.tvWelcomeCopyright);
        if (tvCopyright != null) {
            tvCopyright.setText(com.metbkc.metride.util.ViewUtils.getCopyrightText());
        }

        com.metbkc.metride.util.ViewUtils.setupClickableLogo(findViewById(R.id.tvWordmark), this, tokenPrefs);
        com.metbkc.metride.util.ViewUtils.setupClickableLogo(findViewById(R.id.ivHeroIcon), this, tokenPrefs);

        if (btnRegister != null) {
            btnRegister.setOnClickListener(v -> navigateToAuth(false)); // register tab
        }
        if (btnLogin != null) {
            btnLogin.setOnClickListener(v -> navigateToAuth(true)); // login tab
        }

        playEntranceAnimation();
    }

    // ── Navigation ──────────────────────────────────────────────────────────

    private void navigateToAuth(boolean isLogin) {
        Intent intent = new Intent(this, AuthActivity.class);
        intent.putExtra("IS_LOGIN", isLogin);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    // ── Entrance animation ───────────────────────────────────────────────────
    /**
     * Fades in and slides up the hero section + CTA buttons independently
     * using ViewPropertyAnimator so there's no Lottie dependency.
     */
    private void playEntranceAnimation() {
        View heroSection   = findViewById(R.id.heroSection);
        View valuePropRow  = findViewById(R.id.valuePropRow);
        View btnRegister   = findViewById(R.id.btnRegister);
        View btnLogin      = findViewById(R.id.btnLogin);

        if (heroSection == null) return;

        // Start invisible + offset down slightly
        final float startTranslation = 60f;
        if (heroSection  != null) { heroSection.setAlpha(0f);  heroSection.setTranslationY(startTranslation); }
        if (valuePropRow != null) { valuePropRow.setAlpha(0f); valuePropRow.setTranslationY(startTranslation); }
        if (btnRegister  != null) { btnRegister.setAlpha(0f);  btnRegister.setTranslationY(startTranslation); }
        if (btnLogin     != null) { btnLogin.setAlpha(0f);     btnLogin.setTranslationY(startTranslation); }

        // Hero: animate immediately
        animate(heroSection,   0,   350);
        animate(valuePropRow,  120, 350);
        animate(btnRegister,   220, 350);
        animate(btnLogin,      300, 300);
    }

    private void animate(View v, long startDelayMs, long durationMs) {
        if (v == null) return;
        v.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(startDelayMs)
                .setDuration(durationMs)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f))
                .start();
    }
}