package com.metbkc.metride;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.metbkc.metride.data.local.TokenPrefs;
import com.metbkc.metride.databinding.ActivityAboutBinding;
import com.metbkc.metride.util.ViewUtils;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AboutActivity extends AppCompatActivity {

    @Inject
    TokenPrefs tokenPrefs;

    private ActivityAboutBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAboutBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarAbout.setNavigationOnClickListener(v -> finish());

        binding.tvAboutVersion.setText("Version " + BuildConfig.VERSION_NAME);

        binding.tvAboutCopyright.setText(ViewUtils.getCopyrightText());

        ViewUtils.setupClickableLogo(binding.ivAboutLogo, this, tokenPrefs);

        binding.tvAboutSupportEmail.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SENDTO);
            intent.setData(Uri.parse("mailto:support@bkc.met.edu"));
            intent.putExtra(Intent.EXTRA_SUBJECT, "MET RIDE Support Inquiry");
            try {
                startActivity(intent);
            } catch (Exception ignored) {}
        });
    }
}
