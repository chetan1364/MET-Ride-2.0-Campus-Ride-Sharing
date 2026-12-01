package com.metbkc.metride;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.metbkc.metride.databinding.FragmentRegisterBinding;
import com.metbkc.metride.ui.auth.AuthViewModel;
import com.metbkc.metride.util.OtpInputHelper;
import com.metbkc.metride.util.ViewUtils;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;
    private AuthViewModel viewModel;
    private boolean isOtpSent = false;
    private OtpInputHelper otpHelper;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);

        setupOtpHelper();
        setupListeners();
        observeViewModel();
    }

    private void setupOtpHelper() {
        TextView[] cells = new TextView[]{
                binding.layoutRegOtp.otpCell1,
                binding.layoutRegOtp.otpCell2,
                binding.layoutRegOtp.otpCell3,
                binding.layoutRegOtp.otpCell4,
                binding.layoutRegOtp.otpCell5,
                binding.layoutRegOtp.otpCell6
        };

        otpHelper = new OtpInputHelper(
                cells,
                binding.layoutRegOtp.etOtpHidden,
                binding.layoutRegOtp.tvCodeSentConfirmation,
                binding.layoutRegOtp.tvResendCountdown,
                binding.layoutRegOtp.btnResendOtp,
                binding.layoutRegOtp.tvOtpCellError,
                () -> {
                    String email = binding.etRegEmail.getText() != null ? binding.etRegEmail.getText().toString().trim() : "";
                    if (ViewUtils.isValidInstitutionalEmail(email)) {
                        viewModel.requestOtp(email);
                    }
                }
        );
    }

    private void setupListeners() {
        binding.btnRegAction.setOnClickListener(v -> handleRegistrationAction());

        // Live password strength indicator
        binding.etRegPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String pwd = s != null ? s.toString() : "";
                if (pwd.isEmpty()) {
                    binding.tvRegPasswordStrength.setVisibility(View.GONE);
                } else {
                    binding.tvRegPasswordStrength.setVisibility(View.VISIBLE);
                    String hint = ViewUtils.getPasswordStrengthHint(pwd);
                    binding.tvRegPasswordStrength.setText(hint);
                    if (ViewUtils.isValidPassword(pwd)) {
                        binding.tvRegPasswordStrength.setTextColor(
                                ContextCompat.getColor(requireContext(), R.color.success_color));
                    } else {
                        binding.tvRegPasswordStrength.setTextColor(
                                ContextCompat.getColor(requireContext(), R.color.cherry_primary));
                    }
                }
                binding.tilRegPassword.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void handleRegistrationAction() {
        ViewUtils.hideKeyboard(requireActivity());

        String name = binding.etRegName.getText() != null ? binding.etRegName.getText().toString().trim() : "";
        String email = binding.etRegEmail.getText() != null ? binding.etRegEmail.getText().toString().trim() : "";
        String password = binding.etRegPassword.getText() != null ? binding.etRegPassword.getText().toString().trim() : "";

        if (name.isEmpty()) {
            binding.tilRegName.setError("Name is required");
            return;
        }
        binding.tilRegName.setError(null);

        if (email.isEmpty()) {
            binding.tilRegEmail.setError("Email is required");
            return;
        }
        if (!ViewUtils.isValidInstitutionalEmail(email)) {
            binding.tilRegEmail.setError("Must use @bkc.met.edu institutional email");
            return;
        }
        binding.tilRegEmail.setError(null);

        if (!ViewUtils.isValidPassword(password)) {
            binding.tilRegPassword.setError("Password must be 8+ characters with at least one letter and number");
            return;
        }
        binding.tilRegPassword.setError(null);

        if (!isOtpSent) {
            // Step 1: Request OTP for institutional verification
            viewModel.requestOtp(email);
        } else {
            // Step 2: Verify OTP and complete registration
            String otp = otpHelper != null ? otpHelper.getOtp() : "";
            if (otp.length() != 6) {
                if (otpHelper != null) otpHelper.showError("Enter 6-digit OTP code");
                return;
            }
            if (otpHelper != null) otpHelper.clearError();

            viewModel.register(name, email, password, otp);
        }
    }

    private void observeViewModel() {
        viewModel.getOtpState().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result.isLoading()) {
                setLoading(true);
            } else if (result.isSuccess()) {
                setLoading(false);
                isOtpSent = true;
                binding.layoutRegOtp.getRoot().setVisibility(View.VISIBLE);
                binding.btnRegAction.setText("Verify Code & Register");
                String email = binding.etRegEmail.getText() != null ? binding.etRegEmail.getText().toString().trim() : "";
                if (otpHelper != null) {
                    otpHelper.onCodeSent(email);
                }
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "Verification code sent to " + email);
            } else if (result.isError()) {
                setLoading(false);
                if (otpHelper != null) {
                    otpHelper.showError(result.getMessage());
                }
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });

        viewModel.getAuthState().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result.isLoading()) {
                setLoading(true);
            } else if (result.isSuccess()) {
                setLoading(false);
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "Registration successful!");
                if (getActivity() instanceof AuthActivity) {
                    ((AuthActivity) getActivity()).onAuthSuccess();
                }
            } else if (result.isError()) {
                setLoading(false);
                if (otpHelper != null) {
                    otpHelper.showError(result.getMessage());
                }
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.regProgressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnRegAction.setEnabled(!loading);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (otpHelper != null) {
            otpHelper.destroy();
            otpHelper = null;
        }
        binding = null;
    }
}
