package com.metbkc.metride.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.metbkc.metride.data.repository.AuthRepository;
import com.metbkc.metride.network.dto.AuthDto;
import com.metbkc.metride.util.Result;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class AuthViewModel extends ViewModel {

    private final AuthRepository authRepository;

    private final MediatorLiveData<Result<AuthDto.AuthResponse>> authState = new MediatorLiveData<>();
    private final MediatorLiveData<Result<AuthDto.AuthResponse>> adminAuthState = new MediatorLiveData<>();
    private final MediatorLiveData<Result<AuthDto.AuthResponse>> otpState = new MediatorLiveData<>();

    private final MutableLiveData<String> pendingEmail = new MutableLiveData<>();
    private final MutableLiveData<String> pendingName = new MutableLiveData<>();
    private final MutableLiveData<String> pendingPassword = new MutableLiveData<>();

    @Inject
    public AuthViewModel(AuthRepository authRepository) {
        this.authRepository = authRepository;
    }

    public LiveData<Result<AuthDto.AuthResponse>> getAuthState() {
        return authState;
    }

    public LiveData<Result<AuthDto.AuthResponse>> getAdminAuthState() {
        return adminAuthState;
    }

    public LiveData<Result<AuthDto.AuthResponse>> getOtpState() {
        return otpState;
    }

    public LiveData<String> getPendingEmail() {
        return pendingEmail;
    }

    public void setPendingEmail(String email) {
        pendingEmail.setValue(email);
    }

    public void login(String email, String password) {
        LiveData<Result<AuthDto.AuthResponse>> source = authRepository.login(email, password);
        authState.addSource(source, result -> {
            authState.setValue(result);
            if (result.isSuccess() || result.isError()) {
                authState.removeSource(source);
            }
        });
    }

    public void adminLogin(String email, String password) {
        LiveData<Result<AuthDto.AuthResponse>> source = authRepository.adminLogin(email, password);
        adminAuthState.addSource(source, result -> {
            adminAuthState.setValue(result);
            if (result.isSuccess() || result.isError()) {
                adminAuthState.removeSource(source);
            }
        });
    }

    public void requestOtp(String email) {
        pendingEmail.setValue(email);
        LiveData<Result<AuthDto.AuthResponse>> source = authRepository.requestOtp(email);
        otpState.addSource(source, result -> {
            otpState.setValue(result);
            if (result.isSuccess() || result.isError()) {
                otpState.removeSource(source);
            }
        });
    }

    public void verifyOtp(String email, String otp) {
        LiveData<Result<AuthDto.AuthResponse>> source = authRepository.verifyOtp(email, otp);
        authState.addSource(source, result -> {
            authState.setValue(result);
            if (result.isSuccess() || result.isError()) {
                authState.removeSource(source);
            }
        });
    }

    public void register(String name, String email, String password) {
        register(name, email, password, null);
    }

    public void register(String name, String email, String password, String otp) {
        LiveData<Result<AuthDto.AuthResponse>> source = authRepository.register(name, email, password, otp);
        authState.addSource(source, result -> {
            authState.setValue(result);
            if (result.isSuccess() || result.isError()) {
                authState.removeSource(source);
            }
        });
    }

    public boolean isLoggedIn() {
        return authRepository.isLoggedIn();
    }

    public boolean isAdmin() {
        return authRepository.isAdmin();
    }

    public void logout() {
        authRepository.logout();
    }
}
