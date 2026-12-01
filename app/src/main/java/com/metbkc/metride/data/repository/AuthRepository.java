package com.metbkc.metride.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.metbkc.metride.data.local.TokenPrefs;
import com.metbkc.metride.network.MetRideApi;
import com.metbkc.metride.network.dto.AuthDto;
import com.metbkc.metride.util.Result;

import javax.inject.Inject;
import javax.inject.Singleton;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class AuthRepository {

    private final MetRideApi api;
    private final TokenPrefs tokenPrefs;

    @Inject
    public AuthRepository(MetRideApi api, TokenPrefs tokenPrefs) {
        this.api = api;
        this.tokenPrefs = tokenPrefs;
    }

    /** POST /api/auth/request-otp */
    public LiveData<Result<AuthDto.AuthResponse>> requestOtp(String email) {
        MutableLiveData<Result<AuthDto.AuthResponse>> result = new MutableLiveData<>();
        result.setValue(Result.loading());

        api.requestOtp(new AuthDto.RequestOtpRequest(email))
                .enqueue(new Callback<AuthDto.AuthResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<AuthDto.AuthResponse> call,
                                           @NonNull Response<AuthDto.AuthResponse> response) {
                        if (response.isSuccessful() && response.body() != null
                                && (response.body().success || response.isSuccessful())) {
                            result.postValue(Result.success(response.body()));
                        } else {
                            result.postValue(Result.error(parseError(response)));
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<AuthDto.AuthResponse> call,
                                          @NonNull Throwable t) {
                        result.postValue(Result.error("Network error: " + t.getMessage()));
                    }
                });
        return result;
    }

    /** POST /api/auth/verify-otp */
    public LiveData<Result<AuthDto.AuthResponse>> verifyOtp(String email, String otp) {
        MutableLiveData<Result<AuthDto.AuthResponse>> result = new MutableLiveData<>();
        result.setValue(Result.loading());

        api.verifyOtp(new AuthDto.VerifyOtpRequest(email, otp))
                .enqueue(new Callback<AuthDto.AuthResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<AuthDto.AuthResponse> call,
                                           @NonNull Response<AuthDto.AuthResponse> response) {
                        if (response.isSuccessful() && response.body() != null
                                && (response.body().success || response.isSuccessful())) {
                            saveSession(response.body());
                            result.postValue(Result.success(response.body()));
                        } else {
                            result.postValue(Result.error(parseError(response)));
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<AuthDto.AuthResponse> call,
                                          @NonNull Throwable t) {
                        result.postValue(Result.error("Network error: " + t.getMessage()));
                    }
                });
        return result;
    }

    /** POST /api/register */
    public LiveData<Result<AuthDto.AuthResponse>> register(
            String name, String email, String password) {
        return register(name, email, password, null);
    }

    /** POST /api/register with OTP */
    public LiveData<Result<AuthDto.AuthResponse>> register(
            String name, String email, String password, String otp) {
        MutableLiveData<Result<AuthDto.AuthResponse>> result = new MutableLiveData<>();
        result.setValue(Result.loading());

        api.register(new AuthDto.RegisterRequest(name, email, password, otp))
                .enqueue(new Callback<AuthDto.AuthResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<AuthDto.AuthResponse> call,
                                           @NonNull Response<AuthDto.AuthResponse> response) {
                        if (response.isSuccessful() && response.body() != null
                                && (response.body().success || response.isSuccessful())) {
                            saveSession(response.body());
                            result.postValue(Result.success(response.body()));
                        } else {
                            result.postValue(Result.error(parseError(response)));
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<AuthDto.AuthResponse> call,
                                           @NonNull Throwable t) {
                        result.postValue(Result.error("Network error: " + t.getMessage()));
                    }
                });
        return result;
    }

    /** POST /api/login */
    public LiveData<Result<AuthDto.AuthResponse>> login(String email, String password) {
        MutableLiveData<Result<AuthDto.AuthResponse>> result = new MutableLiveData<>();
        result.setValue(Result.loading());

        api.login(new AuthDto.LoginRequest(email, password))
                .enqueue(new Callback<AuthDto.AuthResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<AuthDto.AuthResponse> call,
                                           @NonNull Response<AuthDto.AuthResponse> response) {
                        if (response.isSuccessful() && response.body() != null
                                && (response.body().success || response.isSuccessful())) {
                            saveSession(response.body());
                            result.postValue(Result.success(response.body()));
                        } else {
                            result.postValue(Result.error(parseError(response)));
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<AuthDto.AuthResponse> call,
                                          @NonNull Throwable t) {
                        result.postValue(Result.error("Network error: " + t.getMessage()));
                    }
                });
        return result;
    }

    /** POST /api/admin/login */
    public LiveData<Result<AuthDto.AuthResponse>> adminLogin(String email, String password) {
        MutableLiveData<Result<AuthDto.AuthResponse>> result = new MutableLiveData<>();
        result.setValue(Result.loading());

        api.adminLogin(new AuthDto.LoginRequest(email, password))
                .enqueue(new Callback<AuthDto.AuthResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<AuthDto.AuthResponse> call,
                                           @NonNull Response<AuthDto.AuthResponse> response) {
                        if (response.isSuccessful() && response.body() != null
                                && (response.body().success || response.isSuccessful())) {
                            saveSession(response.body());
                            if (!tokenPrefs.isAdmin()) {
                                tokenPrefs.saveUserSession(
                                        tokenPrefs.getUserId() != null ? tokenPrefs.getUserId() : "admin",
                                        tokenPrefs.getUserName() != null ? tokenPrefs.getUserName() : "Admin",
                                        tokenPrefs.getUserEmail() != null ? tokenPrefs.getUserEmail() : email,
                                        "admin"
                                );
                            }
                            result.postValue(Result.success(response.body()));
                        } else {
                            result.postValue(Result.error(parseError(response)));
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<AuthDto.AuthResponse> call,
                                          @NonNull Throwable t) {
                        result.postValue(Result.error("Network error: " + t.getMessage()));
                    }
                });
        return result;
    }

    public void logout() {
        api.logout().enqueue(new Callback<AuthDto.SimpleResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthDto.SimpleResponse> call,
                                   @NonNull Response<AuthDto.SimpleResponse> response) { }
            @Override
            public void onFailure(@NonNull Call<AuthDto.SimpleResponse> call,
                                   @NonNull Throwable t) { }
        });
        tokenPrefs.clearAll();
    }

    public boolean isLoggedIn() {
        return tokenPrefs.hasAccessToken();
    }

    public boolean isAdmin() {
        return tokenPrefs.isAdmin();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void saveSession(AuthDto.AuthResponse response) {
        String token = response.getEffectiveToken();
        if (token != null) {
            tokenPrefs.saveAccessToken(token);
        }
        if (response.refreshToken != null) {
            tokenPrefs.saveRefreshToken(response.refreshToken);
        }
        if (response.user != null) {
            String vStatus = response.user.verificationStatus != null
                    ? response.user.verificationStatus
                    : (response.user.isVerified ? "verified" : "unverified");
            tokenPrefs.saveUserSession(
                    response.user.id,
                    response.user.name,
                    response.user.email,
                    response.user.role,
                    vStatus,
                    response.user.isBlocked
            );
        }
    }

    private String parseError(Response<?> response) {
        if (response == null) return "Unknown error occurred";
        int code = response.code();

        if (code == 502) {
            return "Could not send email, try again";
        }

        String serverMessage = null;
        if (response.errorBody() != null) {
            try {
                String errorBodyStr = response.errorBody().string();
                if (errorBodyStr != null && !errorBodyStr.trim().isEmpty()) {
                    try {
                        org.json.JSONObject obj = new org.json.JSONObject(errorBodyStr);
                        if (obj.has("message") && !obj.isNull("message")) {
                            serverMessage = obj.getString("message");
                        } else if (obj.has("error") && !obj.isNull("error")) {
                            serverMessage = obj.getString("error");
                        } else if (obj.has("wait_message") && !obj.isNull("wait_message")) {
                            serverMessage = obj.getString("wait_message");
                        } else if (obj.has("hint") && !obj.isNull("hint")) {
                            serverMessage = obj.getString("hint");
                        } else if (obj.has("detail") && !obj.isNull("detail")) {
                            serverMessage = obj.getString("detail");
                        }
                    } catch (Exception ignored) {}

                    if (serverMessage == null && !errorBodyStr.trim().startsWith("<")) {
                        serverMessage = errorBodyStr.trim();
                    }
                }
            } catch (Exception ignored) {}
        }

        if (serverMessage != null && !serverMessage.trim().isEmpty()) {
            return serverMessage;
        }

        if (code == 429) {
            return "Too many requests. Please wait a moment before trying again.";
        }

        return "Request failed (" + code + ")";
    }
}
