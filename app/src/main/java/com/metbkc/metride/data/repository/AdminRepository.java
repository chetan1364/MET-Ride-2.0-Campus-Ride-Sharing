package com.metbkc.metride.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import android.util.Log;
import okhttp3.ResponseBody;
import org.json.JSONException;
import org.json.JSONObject;

import com.metbkc.metride.network.MetRideApi;
import com.metbkc.metride.network.dto.AdminDto;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.util.Result;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class AdminRepository {

    private final MetRideApi api;

    @Inject
    public AdminRepository(MetRideApi api) {
        this.api = api;
    }

    private String parseErrorBody(int code, ResponseBody errorBody) {
        String msg = "Request failed (" + code + ")";
        if (errorBody != null) {
            try {
                String raw = errorBody.string();
                Log.e("AdminRepository", "API Error [" + code + "]: " + raw);
                if (raw != null && !raw.trim().isEmpty()) {
                    try {
                        JSONObject obj = new JSONObject(raw);
                        if (obj.has("message")) {
                            msg = obj.getString("message");
                        } else if (obj.has("error")) {
                            msg = obj.getString("error");
                        } else {
                            msg = raw;
                        }
                    } catch (JSONException e) {
                        msg = raw;
                    }
                }
            } catch (Exception e) {
                Log.e("AdminRepository", "Failed reading error body: " + e.getMessage());
            }
        } else {
            Log.e("AdminRepository", "API Error [" + code + "]: empty errorBody");
        }
        return msg;
    }

    public LiveData<Result<AdminDto.AdminStats>> getAdminStats() {
        MutableLiveData<Result<AdminDto.AdminStats>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.getAdminStats().enqueue(new Callback<AdminDto.AdminStatsResponse>() {
            @Override
            public void onResponse(@NonNull Call<AdminDto.AdminStatsResponse> call,
                                   @NonNull Response<AdminDto.AdminStatsResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().stats));
                } else {
                    result.postValue(Result.error("Failed to load admin stats"));
                }
            }
            @Override
            public void onFailure(@NonNull Call<AdminDto.AdminStatsResponse> call,
                                  @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }

    public LiveData<Result<List<AdminDto.AdminUser>>> getUsers(String query) {
        return getUsers(null, query);
    }

    public LiveData<Result<List<AdminDto.AdminUser>>> getUsers(String status, String query) {
        MutableLiveData<Result<List<AdminDto.AdminUser>>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.getAdminUsers(status, query).enqueue(new Callback<AdminDto.UsersResponse>() {
            @Override
            public void onResponse(@NonNull Call<AdminDto.UsersResponse> call,
                                   @NonNull Response<AdminDto.UsersResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().users));
                } else {
                    result.postValue(Result.error("Failed to load users"));
                }
            }
            @Override
            public void onFailure(@NonNull Call<AdminDto.UsersResponse> call,
                                  @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }

    public LiveData<Result<List<AdminDto.AdminUser>>> getUsers(String query, int page) {
        return getUsers(null, query);
    }

    public LiveData<Result<List<AdminDto.AdminUser>>> getUsers(String status, String query, int page) {
        return getUsers(status, query);
    }

    public LiveData<Result<AdminDto.AdminUser>> getUserDetail(String userId) {
        MutableLiveData<Result<AdminDto.AdminUser>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.getAdminUserDetail(userId).enqueue(new Callback<AdminDto.UserDetailResponse>() {
            @Override
            public void onResponse(@NonNull Call<AdminDto.UserDetailResponse> call,
                                   @NonNull Response<AdminDto.UserDetailResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().user));
                } else {
                    String err = parseErrorBody(response.code(), response.errorBody());
                    result.postValue(Result.error(err));
                }
            }
            @Override
            public void onFailure(@NonNull Call<AdminDto.UserDetailResponse> call,
                                  @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }

    public LiveData<Result<String>> verifyUser(String userId) {
        return verifyUser(userId, "approve", null);
    }

    public LiveData<Result<String>> verifyUser(String userId, String action, String reason) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.verifyUser(userId, new AdminDto.VerifyUserRequest(action, reason))
                .enqueue(new Callback<AdminDto.SimpleResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<AdminDto.SimpleResponse> call,
                                           @NonNull Response<AdminDto.SimpleResponse> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().success) {
                            result.postValue(Result.success(response.body().message));
                        } else {
                            String err = parseErrorBody(response.code(), response.errorBody());
                            result.postValue(Result.error(err));
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<AdminDto.SimpleResponse> call,
                                          @NonNull Throwable t) {
                        result.postValue(Result.error("Network error: " + t.getMessage()));
                    }
                });
        return result;
    }

    public LiveData<Result<List<AdminDto.SosAlert>>> getSosAlerts() {
        return getSosAlerts(null);
    }

    public LiveData<Result<List<AdminDto.SosAlert>>> getSosAlerts(String status) {
        MutableLiveData<Result<List<AdminDto.SosAlert>>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.getSosAlerts(status).enqueue(new Callback<AdminDto.SosAlertsResponse>() {
            @Override
            public void onResponse(@NonNull Call<AdminDto.SosAlertsResponse> call,
                                   @NonNull Response<AdminDto.SosAlertsResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().alerts));
                } else {
                    result.postValue(Result.error("Failed to load SOS alerts"));
                }
            }
            @Override
            public void onFailure(@NonNull Call<AdminDto.SosAlertsResponse> call,
                                  @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }

    public LiveData<Result<String>> resolveSosAlert(String alertId) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.resolveSosAlert(alertId).enqueue(new Callback<AdminDto.SimpleResponse>() {
            @Override
            public void onResponse(@NonNull Call<AdminDto.SimpleResponse> call,
                                   @NonNull Response<AdminDto.SimpleResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().message));
                } else {
                    result.postValue(Result.error("Failed to resolve alert"));
                }
            }
            @Override
            public void onFailure(@NonNull Call<AdminDto.SimpleResponse> call,
                                  @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }

    public LiveData<Result<List<RideDto.RideData>>> getAllRides(String status, int page) {
        MutableLiveData<Result<List<RideDto.RideData>>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.getAllRides(status, page).enqueue(new Callback<RideDto.RidesListResponse>() {
            @Override
            public void onResponse(@NonNull Call<RideDto.RidesListResponse> call,
                                   @NonNull Response<RideDto.RidesListResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().rides));
                } else {
                    result.postValue(Result.error("Failed to load rides"));
                }
            }
            @Override
            public void onFailure(@NonNull Call<RideDto.RidesListResponse> call,
                                  @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }

    public LiveData<Result<String>> updateUserRole(String userId, String role) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.updateUserRole(userId, new AdminDto.UpdateRoleRequest(role))
                .enqueue(new Callback<AdminDto.SimpleResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<AdminDto.SimpleResponse> call,
                                           @NonNull Response<AdminDto.SimpleResponse> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().success) {
                            result.postValue(Result.success(response.body().message));
                        } else {
                            result.postValue(Result.error("Failed to update role"));
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<AdminDto.SimpleResponse> call,
                                          @NonNull Throwable t) {
                        result.postValue(Result.error("Network error: " + t.getMessage()));
                    }
                });
        return result;
    }

    public LiveData<Result<String>> blockUser(String userId) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.blockUser(userId).enqueue(new Callback<AdminDto.SimpleResponse>() {
            @Override
            public void onResponse(@NonNull Call<AdminDto.SimpleResponse> call,
                                   @NonNull Response<AdminDto.SimpleResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().message));
                } else {
                    String err = parseErrorBody(response.code(), response.errorBody());
                    result.postValue(Result.error(err));
                }
            }
            @Override
            public void onFailure(@NonNull Call<AdminDto.SimpleResponse> call,
                                  @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }

    public LiveData<Result<String>> unblockUser(String userId) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.unblockUser(userId).enqueue(new Callback<AdminDto.SimpleResponse>() {
            @Override
            public void onResponse(@NonNull Call<AdminDto.SimpleResponse> call,
                                   @NonNull Response<AdminDto.SimpleResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().message));
                } else {
                    String err = parseErrorBody(response.code(), response.errorBody());
                    result.postValue(Result.error(err));
                }
            }
            @Override
            public void onFailure(@NonNull Call<AdminDto.SimpleResponse> call,
                                  @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }
}

