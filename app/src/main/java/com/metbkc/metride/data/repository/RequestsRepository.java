package com.metbkc.metride.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.metbkc.metride.network.MetRideApi;
import com.metbkc.metride.network.dto.NotificationDto;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.util.Result;

import org.json.JSONObject;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class RequestsRepository {

    private final MetRideApi api;

    @Inject
    public RequestsRepository(MetRideApi api) {
        this.api = api;
    }

    public LiveData<Result<List<RideDto.RideData>>> getMyRides() {
        MutableLiveData<Result<List<RideDto.RideData>>> result = new MutableLiveData<>();
        result.setValue(Result.loading());

        api.getMyRides().enqueue(new Callback<RideDto.RidesListResponse>() {
            @Override
            public void onResponse(@NonNull Call<RideDto.RidesListResponse> call,
                                   @NonNull Response<RideDto.RidesListResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    result.postValue(Result.success(response.body().rides));
                } else {
                    result.postValue(Result.error(parseError(response, "Failed to load rides")));
                }
            }

            @Override
            public void onFailure(@NonNull Call<RideDto.RidesListResponse> call, @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });

        return result;
    }

    public LiveData<Result<NotificationDto.NotificationsResponse>> getNotifications() {
        MutableLiveData<Result<NotificationDto.NotificationsResponse>> result = new MutableLiveData<>();
        result.setValue(Result.loading());

        api.getNotifications().enqueue(new Callback<NotificationDto.NotificationsResponse>() {
            @Override
            public void onResponse(@NonNull Call<NotificationDto.NotificationsResponse> call,
                                   @NonNull Response<NotificationDto.NotificationsResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    result.postValue(Result.success(response.body()));
                } else {
                    result.postValue(Result.error(parseError(response, "Failed to load notifications")));
                }
            }

            @Override
            public void onFailure(@NonNull Call<NotificationDto.NotificationsResponse> call, @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });

        return result;
    }

    public LiveData<Result<String>> respond(String rideId, String passengerId, boolean accept) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());

        Call<RideDto.SimpleResponse> call = accept
                ? api.acceptPassenger(rideId, passengerId)
                : api.rejectPassenger(rideId, passengerId);

        call.enqueue(new Callback<RideDto.SimpleResponse>() {
            @Override
            public void onResponse(@NonNull Call<RideDto.SimpleResponse> call,
                                   @NonNull Response<RideDto.SimpleResponse> response) {
                if (response.isSuccessful() && response.body() != null
                        && (response.body().success || response.isSuccessful())) {
                    String msg = response.body().message != null && !response.body().message.isEmpty()
                            ? response.body().message
                            : (accept ? "Passenger accepted!" : "Passenger declined.");
                    result.postValue(Result.success(msg));
                } else {
                    String fallback = accept ? "Could not accept passenger" : "Could not decline passenger";
                    result.postValue(Result.error(parseError(response, fallback)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<RideDto.SimpleResponse> call, @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });

        return result;
    }

    public LiveData<Result<String>> markRead(String notificationId) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();

        api.markNotificationRead(notificationId).enqueue(new Callback<NotificationDto.SimpleResponse>() {
            @Override
            public void onResponse(@NonNull Call<NotificationDto.SimpleResponse> call,
                                   @NonNull Response<NotificationDto.SimpleResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    result.postValue(Result.success(response.body().message));
                } else {
                    result.postValue(Result.error(parseError(response, "Failed to mark as read")));
                }
            }

            @Override
            public void onFailure(@NonNull Call<NotificationDto.SimpleResponse> call, @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });

        return result;
    }

    public LiveData<Result<String>> markAllRead() {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());

        api.markAllNotificationsRead().enqueue(new Callback<NotificationDto.SimpleResponse>() {
            @Override
            public void onResponse(@NonNull Call<NotificationDto.SimpleResponse> call,
                                   @NonNull Response<NotificationDto.SimpleResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    result.postValue(Result.success(response.body().message));
                } else {
                    result.postValue(Result.error(parseError(response, "Failed to mark all as read")));
                }
            }

            @Override
            public void onFailure(@NonNull Call<NotificationDto.SimpleResponse> call, @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });

        return result;
    }

    private String parseError(Response<?> response, String fallback) {
        if (response != null && response.errorBody() != null) {
            try {
                String errorJson = response.errorBody().string();
                try {
                    JSONObject obj = new JSONObject(errorJson);
                    if (obj.has("message")) return obj.getString("message");
                    if (obj.has("error")) return obj.getString("error");
                } catch (Exception ignored) {}
                if (errorJson.trim().startsWith("<")) {
                    return fallback + " (" + response.code() + ")";
                }
                if (!errorJson.isEmpty()) {
                    return errorJson;
                }
            } catch (Exception ignored) {}
        }
        return fallback;
    }
}
