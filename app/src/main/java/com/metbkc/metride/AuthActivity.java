package com.metbkc.metride;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.google.android.material.tabs.TabLayoutMediator;
import com.metbkc.metride.databinding.ActivityAuthBinding;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AuthActivity extends AppCompatActivity {

    private ActivityAuthBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.authViewPager.setAdapter(new AuthPagerAdapter(this));

        new TabLayoutMediator(binding.authTabLayout, binding.authViewPager, (tab, position) -> {
            tab.setText(position == 0 ? "Sign In" : "Register");
        }).attach();

        boolean isLogin = getIntent().getBooleanExtra("IS_LOGIN", true);
        binding.authViewPager.setCurrentItem(isLogin ? 0 : 1, false);

        binding.tvAuthCopyright.setText(com.metbkc.metride.util.ViewUtils.getCopyrightText());
        com.metbkc.metride.util.ViewUtils.setupClickableLogo(binding.ivAuthLogo, this, tokenPrefs);

        if (getIntent().getBooleanExtra("EXTRA_LOGOUT_SUCCESS", false)) {
            binding.getRoot().post(() -> {
                com.metbkc.metride.util.ViewUtils.showSuccessSnackbar(binding.getRoot(), "Signed out successfully");
            });
        }
    }

    @javax.inject.Inject
    com.metbkc.metride.data.local.TokenPrefs tokenPrefs;

    public void switchToLogin() {
        if (binding != null && binding.authViewPager != null) {
            binding.authViewPager.setCurrentItem(0, true);
        }
    }

    public void switchToRegister() {
        if (binding != null && binding.authViewPager != null) {
            binding.authViewPager.setCurrentItem(1, true);
        }
    }

    public void setTabsVisibility(int visibility) {
        if (binding != null && binding.tabCard != null) {
            binding.tabCard.setVisibility(visibility);
        }
    }

    public void onAuthSuccess() {
        Intent intent;
        if (tokenPrefs != null && tokenPrefs.isAdmin()) {
            intent = new Intent(this, com.metbkc.metride.ui.admin.AdminActivity.class);
        } else {
            intent = new Intent(this, MainActivity.class);
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private static class AuthPagerAdapter extends FragmentStateAdapter {
        public AuthPagerAdapter(@NonNull AppCompatActivity activity) {
            super(activity);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return position == 0 ? new LoginFragment() : new RegisterFragment();
        }

        @Override
        public int getItemCount() {
            return 2;
        }
    }
}