package com.metbkc.metride;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.metbkc.metride.databinding.FragmentLoginBinding;
import com.metbkc.metride.ui.admin.AdminActivity;
import com.metbkc.metride.ui.auth.AuthViewModel;
import com.metbkc.metride.util.OtpInputHelper;
import com.metbkc.metride.util.ViewUtils;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;
    private AuthViewModel viewModel;
    private boolean isOtpMode = false;
    private boolean isOtpSent = false;
    private OnBackPressedCallback onBackPressedCallback;
    private OtpInputHelper otpHelper;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);

        setupOtpHelper();
        setupBackPressHandler();
        observeViewModel();
        setupListeners();
    }

    private void setupOtpHelper() {
        TextView[] cells = new TextView[]{
                binding.layoutLoginOtp.otpCell1,
                binding.layoutLoginOtp.otpCell2,
                binding.layoutLoginOtp.otpCell3,
                binding.layoutLoginOtp.otpCell4,
                binding.layoutLoginOtp.otpCell5,
                binding.layoutLoginOtp.otpCell6
        };

        otpHelper = new OtpInputHelper(
                cells,
                binding.layoutLoginOtp.etOtpHidden,
                binding.layoutLoginOtp.tvCodeSentConfirmation,
                binding.layoutLoginOtp.tvResendCountdown,
                binding.layoutLoginOtp.btnResendOtp,
                binding.layoutLoginOtp.tvOtpCellError,
                () -> {
                    String email = getEmailInput();
                    if (validateEmail(email)) {
                        viewModel.requestOtp(email);
                    }
                }
        );
    }

    private void setupBackPressHandler() {
        onBackPressedCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                showStudentLogin();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), onBackPressedCallback);
    }

    private void setupListeners() {
        // Toggle OTP vs Password for student flow
        binding.tvToggleLoginMode.setOnClickListener(v -> {
            isOtpMode = !isOtpMode;
            if (isOtpMode) {
                binding.tilPassword.setVisibility(View.GONE);
                binding.tvPasswordStrength.setVisibility(View.GONE);
                binding.layoutLoginOtp.getRoot().setVisibility(isOtpSent ? View.VISIBLE : View.GONE);
                binding.btnLoginAction.setText(isOtpSent ? "Verify OTP & Sign In" : "Send OTP");
                binding.tvToggleLoginMode.setText("Sign in with Password instead");
            } else {
                binding.tilPassword.setVisibility(View.VISIBLE);
                binding.layoutLoginOtp.getRoot().setVisibility(View.GONE);
                binding.btnLoginAction.setText("Sign In");
                binding.tvToggleLoginMode.setText("Sign in with OTP instead");
            }
        });

        // Live password strength hint
        binding.etPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String pwd = s != null ? s.toString() : "";
                if (pwd.isEmpty() || isOtpMode) {
                    binding.tvPasswordStrength.setVisibility(View.GONE);
                } else {
                    binding.tvPasswordStrength.setVisibility(View.VISIBLE);
                    String hint = ViewUtils.getPasswordStrengthHint(pwd);
                    binding.tvPasswordStrength.setText(hint);
                    if (ViewUtils.isValidPassword(pwd)) {
                        binding.tvPasswordStrength.setTextColor(
                                ContextCompat.getColor(requireContext(), R.color.success_color));
                    } else {
                        binding.tvPasswordStrength.setTextColor(
                                ContextCompat.getColor(requireContext(), R.color.cherry_primary));
                    }
                }
                binding.tilPassword.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Student login submission
        binding.btnLoginAction.setOnClickListener(v -> handleStudentLoginAction());

        // Reveal separate admin login form
        binding.tvAdminLogin.setOnClickListener(v -> showAdminLogin());

        // Return back to student login form
        binding.tvBackToStudentLogin.setOnClickListener(v -> showStudentLogin());

        // Admin login submission
        binding.btnAdminLogin.setOnClickListener(v -> handleAdminLoginAction());

        // Clear admin error state as the user types
        TextWatcher adminInputWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.layoutAdminError.setVisibility(View.GONE);
                binding.tilAdminEmail.setError(null);
                binding.tilAdminPassword.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };
        binding.etAdminEmail.addTextChangedListener(adminInputWatcher);
        binding.etAdminPassword.addTextChangedListener(adminInputWatcher);
    }

    private void showAdminLogin() {
        ViewUtils.hideKeyboard(requireActivity());
        binding.layoutStudentLogin.setVisibility(View.GONE);
        binding.layoutAdminLogin.setVisibility(View.VISIBLE);
        binding.layoutAdminError.setVisibility(View.GONE);
        binding.tilAdminEmail.setError(null);
        binding.tilAdminPassword.setError(null);

        if (onBackPressedCallback != null) {
            onBackPressedCallback.setEnabled(true);
        }
        if (getActivity() instanceof AuthActivity) {
            ((AuthActivity) getActivity()).setTabsVisibility(View.GONE);
        }
    }

    private void showStudentLogin() {
        ViewUtils.hideKeyboard(requireActivity());
        binding.layoutAdminLogin.setVisibility(View.GONE);
        binding.layoutStudentLogin.setVisibility(View.VISIBLE);
        binding.layoutAdminError.setVisibility(View.GONE);
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);

        if (onBackPressedCallback != null) {
            onBackPressedCallback.setEnabled(false);
        }
        if (getActivity() instanceof AuthActivity) {
            ((AuthActivity) getActivity()).setTabsVisibility(View.VISIBLE);
        }
    }

    // ── Student Authentication Flow ──────────────────────────────────────────

    private void handleStudentLoginAction() {
        ViewUtils.hideKeyboard(requireActivity());
        String email = getEmailInput();

        if (!validateEmail(email)) return;

        if (isOtpMode) {
            if (!isOtpSent) {
                viewModel.requestOtp(email);
            } else {
                String otp = otpHelper != null ? otpHelper.getOtp() : "";
                if (otp.length() != 6) {
                    if (otpHelper != null) otpHelper.showError("Enter 6-digit OTP code");
                    return;
                }
                if (otpHelper != null) otpHelper.clearError();
                viewModel.verifyOtp(email, otp);
            }
        } else {
            String password = getPasswordInput();
            if (password.isEmpty()) {
                binding.tilPassword.setError("Password required");
                return;
            }
            if (!ViewUtils.isValidPassword(password)) {
                binding.tilPassword.setError("Password must be 8+ characters with at least one letter and number");
                return;
            }
            binding.tilPassword.setError(null);
            viewModel.login(email, password);
        }
    }

    /**
     * Enforces MET institutional email rule (@bkc.met.edu) strictly for student flow.
     */
    private boolean validateEmail(String email) {
        if (email.isEmpty()) {
            binding.tilEmail.setError("Email is required");
            return false;
        }
        if (!ViewUtils.isValidInstitutionalEmail(email)) {
            binding.tilEmail.setError("Must use @bkc.met.edu institutional email");
            return false;
        }
        binding.tilEmail.setError(null);
        return true;
    }

    // ── Admin Authentication Flow ────────────────────────────────────────────

    private void handleAdminLoginAction() {
        ViewUtils.hideKeyboard(requireActivity());
        binding.layoutAdminError.setVisibility(View.GONE);

        String email = getAdminEmailInput();
        String password = getAdminPasswordInput();

        if (!validateAdminCredentials(email, password)) return;

        viewModel.adminLogin(email, password);
    }

    /**
     * Validates admin email format without enforcing @bkc.met.edu institutional domain.
     * Any valid domain (e.g., gmail.com) is accepted.
     */
    private boolean validateAdminEmail(String email) {
        if (email.isEmpty()) {
            binding.tilAdminEmail.setError("Email is required");
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilAdminEmail.setError("Enter a valid email address");
            return false;
        }
        binding.tilAdminEmail.setError(null);
        return true;
    }

    private boolean validateAdminCredentials(String email, String password) {
        boolean valid = true;
        if (!validateAdminEmail(email)) {
            valid = false;
        }
        if (password.isEmpty()) {
            binding.tilAdminPassword.setError("Password required");
            valid = false;
        } else {
            binding.tilAdminPassword.setError(null);
        }
        return valid;
    }

    private void navigateToAdmin() {
        Intent intent = new Intent(requireContext(), AdminActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    // ── ViewModel Observers ──────────────────────────────────────────────────

    private void observeViewModel() {
        // Observer for regular student login
        viewModel.getAuthState().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result.isLoading()) {
                setLoading(true);
            } else if (result.isSuccess()) {
                setLoading(false);
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "Signed in successfully!");
                if (getActivity() instanceof AuthActivity) {
                    ((AuthActivity) getActivity()).onAuthSuccess();
                }
            } else if (result.isError()) {
                setLoading(false);
                if (otpHelper != null && isOtpMode && isOtpSent) {
                    otpHelper.showError(result.getMessage());
                }
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });

        // Observer for student OTP requests
        viewModel.getOtpState().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result.isLoading()) {
                setLoading(true);
            } else if (result.isSuccess()) {
                setLoading(false);
                isOtpSent = true;
                binding.layoutLoginOtp.getRoot().setVisibility(View.VISIBLE);
                binding.btnLoginAction.setText("Verify OTP & Sign In");
                String email = getEmailInput();
                if (otpHelper != null) {
                    otpHelper.onCodeSent(email);
                }
                ViewUtils.showSuccessSnackbar(binding.getRoot(), "OTP sent to " + email);
            } else if (result.isError()) {
                setLoading(false);
                if (otpHelper != null) {
                    otpHelper.showError(result.getMessage());
                }
                ViewUtils.showErrorSnackbar(binding.getRoot(), result.getMessage());
            }
        });

        // Dedicated observer for admin login
        viewModel.getAdminAuthState().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result.isLoading()) {
                setAdminLoading(true);
                binding.layoutAdminError.setVisibility(View.GONE);
            } else if (result.isSuccess()) {
                setAdminLoading(false);
                navigateToAdmin();
            } else if (result.isError()) {
                setAdminLoading(false);
                String message = result.getMessage();
                if (message == null || message.trim().isEmpty()) {
                    message = "Invalid email or password";
                }
                binding.tvAdminError.setText(message);
                binding.layoutAdminError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnLoginAction.setEnabled(!loading);
    }

    private void setAdminLoading(boolean loading) {
        binding.progressBarAdmin.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnAdminLogin.setEnabled(!loading);
    }

    private String getEmailInput() {
        return binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
    }

    private String getPasswordInput() {
        return binding.etPassword.getText() != null ? binding.etPassword.getText().toString().trim() : "";
    }

    private String getAdminEmailInput() {
        return binding.etAdminEmail.getText() != null ? binding.etAdminEmail.getText().toString().trim() : "";
    }

    private String getAdminPasswordInput() {
        return binding.etAdminPassword.getText() != null ? binding.etAdminPassword.getText().toString().trim() : "";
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
