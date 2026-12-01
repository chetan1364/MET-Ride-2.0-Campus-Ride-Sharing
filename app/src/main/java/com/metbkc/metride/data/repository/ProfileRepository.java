package com.metbkc.metride.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.metbkc.metride.data.local.TokenPrefs;
import com.metbkc.metride.network.RefreshTokenHelper;
import com.metbkc.metride.network.MetRideApi;
import com.metbkc.metride.network.dto.AuthDto;
import com.metbkc.metride.network.dto.ProfileDto;
import com.metbkc.metride.util.Result;

import javax.inject.Inject;
import javax.inject.Singleton;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class ProfileRepository {

    private final MetRideApi api;
    private final TokenPrefs tokenPrefs;

    @Inject
    public ProfileRepository(MetRideApi api, TokenPrefs tokenPrefs) {
        this.api = api;
        this.tokenPrefs = tokenPrefs;
    }

    public LiveData<Result<AuthDto.UserData>> getProfile() {
        MutableLiveData<Result<AuthDto.UserData>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.getProfile().enqueue(new Callback<ProfileDto.ProfileResponse>() {
            @Override
            public void onResponse(@NonNull Call<ProfileDto.ProfileResponse> call,
                                   @NonNull Response<ProfileDto.ProfileResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().user));
                } else {
                    result.postValue(Result.error("Failed to load profile"));
                }
            }
            @Override
            public void onFailure(@NonNull Call<ProfileDto.ProfileResponse> call,
                                  @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }

    public LiveData<Result<AuthDto.UserData>> updateProfile(ProfileDto.UpdateProfileRequest request) {
        MutableLiveData<Result<AuthDto.UserData>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.updateProfile(request).enqueue(new Callback<ProfileDto.ProfileResponse>() {
            @Override
            public void onResponse(@NonNull Call<ProfileDto.ProfileResponse> call,
                                   @NonNull Response<ProfileDto.ProfileResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().user));
                } else {
                    result.postValue(Result.error("Failed to update profile"));
                }
            }
            @Override
            public void onFailure(@NonNull Call<ProfileDto.ProfileResponse> call,
                                  @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }

    public LiveData<Result<String>> uploadIdCard(MultipartBody.Part image) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        executeUploadIdCard(image, result, true);
        return result;
    }

    private void executeUploadIdCard(MultipartBody.Part image, MutableLiveData<Result<String>> result, boolean canRetry) {
        Call<ProfileDto.SimpleResponse> call = api.uploadIdCard(image);
        call.enqueue(new Callback<ProfileDto.SimpleResponse>() {
            @Override
            public void onResponse(@NonNull Call<ProfileDto.SimpleResponse> call,
                                   @NonNull Response<ProfileDto.SimpleResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().message));
                } else {
                    handleUploadError("uploadIdCard", call, response, result, canRetry ? () -> executeUploadIdCard(image, result, false) : null);
                }
            }
            @Override
            public void onFailure(@NonNull Call<ProfileDto.SimpleResponse> call,
                                  @NonNull Throwable t) {
                String url = call.request().url().toString();
                android.util.Log.e("ProfileRepository", "uploadIdCard failure at " + url + ": " + t.getMessage(), t);
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
    }

    public LiveData<Result<ProfileDto.RideHistoryResponse>> getRideHistory(int page) {
        MutableLiveData<Result<ProfileDto.RideHistoryResponse>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.getRideHistory(page, 20).enqueue(new Callback<ProfileDto.RideHistoryResponse>() {
            @Override
            public void onResponse(@NonNull Call<ProfileDto.RideHistoryResponse> call,
                                   @NonNull Response<ProfileDto.RideHistoryResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body()));
                } else {
                    result.postValue(Result.error("Failed to load ride history"));
                }
            }
            @Override
            public void onFailure(@NonNull Call<ProfileDto.RideHistoryResponse> call,
                                  @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }

    public LiveData<Result<String>> uploadReceipt(MultipartBody.Part image) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        executeUploadReceipt(image, result, true);
        return result;
    }

    private void executeUploadReceipt(MultipartBody.Part image, MutableLiveData<Result<String>> result, boolean canRetry) {
        Call<ProfileDto.SimpleResponse> call = api.uploadReceipt(image);
        call.enqueue(new Callback<ProfileDto.SimpleResponse>() {
            @Override
            public void onResponse(@NonNull Call<ProfileDto.SimpleResponse> call,
                                   @NonNull Response<ProfileDto.SimpleResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().message));
                } else {
                    handleUploadError("uploadReceipt", call, response, result, canRetry ? () -> executeUploadReceipt(image, result, false) : null);
                }
            }
            @Override
            public void onFailure(@NonNull Call<ProfileDto.SimpleResponse> call,
                                  @NonNull Throwable t) {
                String url = call.request().url().toString();
                android.util.Log.e("ProfileRepository", "uploadReceipt failure at " + url + ": " + t.getMessage(), t);
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
    }

    private void handleUploadError(String action,
                                   Call<?> call,
                                   Response<?> response,
                                   MutableLiveData<Result<String>> result,
                                   Runnable retryAction) {
        int statusCode = response.code();
        String fullUrl = call != null ? call.request().url().toString() : "";
        if (fullUrl.isEmpty() && response.raw() != null && response.raw().request() != null) {
            fullUrl = response.raw().request().url().toString();
        }

        String errorBodyString = "";
        try {
            if (response.errorBody() != null) {
                errorBodyString = response.errorBody().string();
            }
        } catch (Exception e) {
            android.util.Log.e("ProfileRepository", "Failed to read error body: " + e.getMessage());
        }

        // Log.e the full request URL, status and body
        android.util.Log.e("ProfileRepository", action + " failed — URL: " + fullUrl + ", Status: " + statusCode + ", Body: " + errorBodyString);

        // Handle 401 (refresh, retry once)
        if (statusCode == 401 && retryAction != null && tokenPrefs != null) {
            String refreshToken = tokenPrefs.getRefreshToken();
            if (refreshToken != null && !refreshToken.isEmpty()) {
                android.util.Log.w("ProfileRepository", "Handling 401 for " + action + ": refreshing token and retrying once");
                new Thread(() -> {
                    AuthDto.AuthResponse refreshResult = RefreshTokenHelper.refresh(
                            tokenPrefs.getBaseUrl(), refreshToken);
                    if (refreshResult != null && refreshResult.success && refreshResult.accessToken != null) {
                        tokenPrefs.saveAccessToken(refreshResult.accessToken);
                        if (refreshResult.refreshToken != null) {
                            tokenPrefs.saveRefreshToken(refreshResult.refreshToken);
                        }
                        tokenPrefs.postSessionEvent(TokenPrefs.SESSION_EVENT_TOKEN_REFRESHED);
                        retryAction.run();
                    } else {
                        tokenPrefs.clearAll();
                        tokenPrefs.postSessionEvent(TokenPrefs.SESSION_EVENT_LOGOUT);
                        result.postValue(Result.error("Session expired (HTTP 401). Please sign in again."));
                    }
                }).start();
                return;
            } else {
                tokenPrefs.clearAll();
                tokenPrefs.postSessionEvent(TokenPrefs.SESSION_EVENT_LOGOUT);
            }
        }

        String serverMessage = null;
        if (!errorBodyString.isEmpty()) {
            try {
                org.json.JSONObject json = new org.json.JSONObject(errorBodyString);
                if (json.has("message") && !json.isNull("message")) {
                    serverMessage = json.optString("message");
                } else if (json.has("error") && !json.isNull("error")) {
                    serverMessage = json.optString("error");
                }
            } catch (Exception ignored) {}
        }

        // On failure show the server's message parsed from errorBody() plus the HTTP code
        String displayMessage;
        if (serverMessage != null && !serverMessage.trim().isEmpty()) {
            displayMessage = serverMessage + " (HTTP " + statusCode + ")";
        } else {
            displayMessage = "Upload failed (HTTP " + statusCode + ")";
        }

        result.postValue(Result.error(displayMessage));
    }

    public LiveData<Result<String>> sendSosAlert(double lat, double lng, String message) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.sendSosAlert(new ProfileDto.SosRequest(lat, lng, message))
                .enqueue(new Callback<ProfileDto.SimpleResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<ProfileDto.SimpleResponse> call,
                                           @NonNull Response<ProfileDto.SimpleResponse> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().success) {
                            result.postValue(Result.success(response.body().message));
                        } else {
                            result.postValue(Result.error("Failed to send SOS alert"));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ProfileDto.SimpleResponse> call,
                                          @NonNull Throwable t) {
                        result.postValue(Result.error("Network error: " + t.getMessage()));
                    }
                });
        return result;
    }

    /**
     * Reads a picked image URI through ContentResolver.openInputStream (never raw file path),
     * rotates by EXIF orientation if needed, compresses to ≤1600px long edge at JPEG quality 80
     * into a temp file in the cache directory, and returns a {@link MultipartBody.Part}.
     */
    public static MultipartBody.Part compressImage(android.content.Context context,
                                                   android.net.Uri uri,
                                                   String field,
                                                   String fileName) {
        if (context == null || uri == null) return null;
        try {
            // Read orientation from EXIF via openInputStream
            int rotation = 0;
            try (java.io.InputStream exifStream = context.getContentResolver().openInputStream(uri)) {
                if (exifStream != null) {
                    androidx.exifinterface.media.ExifInterface exif =
                            new androidx.exifinterface.media.ExifInterface(exifStream);
                    int orientation = exif.getAttributeInt(
                            androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION,
                            androidx.exifinterface.media.ExifInterface.ORIENTATION_NORMAL);
                    if (orientation == androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_90) {
                        rotation = 90;
                    } else if (orientation == androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_180) {
                        rotation = 180;
                    } else if (orientation == androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_270) {
                        rotation = 270;
                    }
                }
            } catch (Throwable ignored) {}

            // Decode image using openInputStream (never use uri.getPath() or raw file path)
            android.graphics.Bitmap bmp;
            try (java.io.InputStream is = context.getContentResolver().openInputStream(uri)) {
                if (is == null) {
                    android.util.Log.e("ProfileRepository", "Cannot open input stream for URI: " + uri);
                    return null;
                }
                bmp = android.graphics.BitmapFactory.decodeStream(is);
            }
            if (bmp == null) {
                android.util.Log.e("ProfileRepository", "Failed to decode bitmap from URI: " + uri);
                return null;
            }

            // Rotate if needed
            if (rotation != 0) {
                android.graphics.Matrix matrix = new android.graphics.Matrix();
                matrix.postRotate(rotation);
                bmp = android.graphics.Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), matrix, true);
            }

            // Scale to long edge ~1600 px
            int w = bmp.getWidth();
            int h = bmp.getHeight();
            int maxEdge = 1600;
            int longEdge = Math.max(w, h);
            if (longEdge > maxEdge) {
                float scale = (float) maxEdge / longEdge;
                int targetW = Math.max(1, Math.round(w * scale));
                int targetH = Math.max(1, Math.round(h * scale));
                bmp = android.graphics.Bitmap.createScaledBitmap(bmp, targetW, targetH, true);
            }

            if (fileName == null || !fileName.toLowerCase().endsWith(".jpg")) {
                fileName = "id_card.jpg";
            }

            // Compress (JPEG q80) into a temp file in getCacheDir()
            java.io.File tmpFile = new java.io.File(context.getCacheDir(), fileName);
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(tmpFile)) {
                bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, fos);
                fos.flush();
            }

            // Build MultipartBody.Part: MultipartBody.Part.createFormData("image", fileName, RequestBody.create(MediaType.parse("image/jpeg"), file))
            okhttp3.RequestBody reqBody = okhttp3.RequestBody.create(
                    okhttp3.MediaType.parse("image/jpeg"), tmpFile);
            return MultipartBody.Part.createFormData(field, fileName, reqBody);
        } catch (Exception e) {
            android.util.Log.e("ProfileRepository", "Error in compressImage: " + e.getMessage(), e);
            return null;
        }
    }

    public static MultipartBody.Part compressImage(android.content.Context context,
                                                   android.net.Uri uri,
                                                   String field) {
        return compressImage(context, uri, field, "id_card.jpg");
    }
}

