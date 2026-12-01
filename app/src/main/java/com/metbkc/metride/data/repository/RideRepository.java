package com.metbkc.metride.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.metbkc.metride.network.MetRideApi;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.util.Result;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class RideRepository {

    private final MetRideApi api;

    @Inject
    public RideRepository(MetRideApi api) {
        this.api = api;
    }

    public LiveData<Result<RideDto.RideData>> postRide(RideDto.PostRideRequest request) {
        MutableLiveData<Result<RideDto.RideData>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.postRide(request).enqueue(new Callback<RideDto.RideResponse>() {
            @Override
            public void onResponse(@NonNull Call<RideDto.RideResponse> call,
                                   @NonNull Response<RideDto.RideResponse> response) {
                if (response.isSuccessful() && response.body() != null
                        && (response.body().success || response.isSuccessful())) {
                    result.postValue(Result.success(response.body().ride));
                } else {
                    result.postValue(Result.error(parseError(response, "Failed to post ride")));
                }
            }
            @Override
            public void onFailure(@NonNull Call<RideDto.RideResponse> call, @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }

    public LiveData<Result<List<RideDto.RideData>>> getNearbyRides(
            double lat, double lng, double radiusKm, String destination) {
        MutableLiveData<Result<List<RideDto.RideData>>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.getNearbyRides(lat, lng, radiusKm, destination)
                .enqueue(new Callback<RideDto.RidesListResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<RideDto.RidesListResponse> call,
                                           @NonNull Response<RideDto.RidesListResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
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

    public LiveData<Result<RideDto.RideData>> getRideById(String rideId) {
        MutableLiveData<Result<RideDto.RideData>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.getRideById(rideId).enqueue(new Callback<RideDto.RideResponse>() {
            @Override
            public void onResponse(@NonNull Call<RideDto.RideResponse> call,
                                   @NonNull Response<RideDto.RideResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().ride));
                } else {
                    result.postValue(Result.error("Failed to load ride"));
                }
            }
            @Override
            public void onFailure(@NonNull Call<RideDto.RideResponse> call, @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }

    public LiveData<Result<String>> requestSeat(String rideId, int seats) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.requestSeat(rideId, new RideDto.RequestSeatRequest(seats))
                .enqueue(new Callback<RideDto.SimpleResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<RideDto.SimpleResponse> call,
                                           @NonNull Response<RideDto.SimpleResponse> response) {
                        if (response.isSuccessful() && response.body() != null
                                && (response.body().success || response.isSuccessful())) {
                            String msg = response.body().message != null ? response.body().message : "Seat confirmed!";
                            result.postValue(Result.success(msg));
                        } else {
                            result.postValue(Result.error(parseError(response, "Failed to request seat")));
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<RideDto.SimpleResponse> call,
                                          @NonNull Throwable t) {
                        result.postValue(Result.error("Network error: " + t.getMessage()));
                    }
                });
        return result;
    }

    public LiveData<Result<String>> verifyRideOtp(String rideId, String otp) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.verifyRideOtp(rideId, new RideDto.VerifyOtpRequest(otp))
                .enqueue(new Callback<RideDto.SimpleResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<RideDto.SimpleResponse> call,
                                           @NonNull Response<RideDto.SimpleResponse> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().success) {
                            result.postValue(Result.success(response.body().message != null ? response.body().message : "OTP verified"));
                        } else {
                            result.postValue(Result.error(parseError(response, "Invalid OTP")));
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<RideDto.SimpleResponse> call,
                                          @NonNull Throwable t) {
                        result.postValue(Result.error("Network error: " + t.getMessage()));
                    }
                });
        return result;
    }

    public LiveData<Result<String>> cancelRide(String rideId, String reason) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.cancelRide(rideId, new RideDto.CancelRideRequest(reason != null ? reason : "Cancelled by user"))
                .enqueue(new Callback<RideDto.SimpleResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<RideDto.SimpleResponse> call,
                                           @NonNull Response<RideDto.SimpleResponse> response) {
                        if (response.isSuccessful() && response.body() != null
                                && (response.body().success || response.isSuccessful())) {
                            result.postValue(Result.success(response.body().message != null ? response.body().message : "Ride cancelled"));
                        } else {
                            result.postValue(Result.error(parseError(response, "Failed to cancel ride")));
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<RideDto.SimpleResponse> call,
                                          @NonNull Throwable t) {
                        result.postValue(Result.error("Network error: " + t.getMessage()));
                    }
                });
        return result;
    }

    public LiveData<Result<String>> completeRide(String rideId) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.completeRide(rideId).enqueue(new Callback<RideDto.SimpleResponse>() {
            @Override
            public void onResponse(@NonNull Call<RideDto.SimpleResponse> call,
                                   @NonNull Response<RideDto.SimpleResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    result.postValue(Result.success(response.body().message));
                } else {
                    result.postValue(Result.error("Failed to complete ride"));
                }
            }
            @Override
            public void onFailure(@NonNull Call<RideDto.SimpleResponse> call, @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }

    public LiveData<Result<String>> rateRide(String rideId, int rating, String review) {
        MutableLiveData<Result<String>> result = new MutableLiveData<>();
        result.setValue(Result.loading());
        api.rateRide(rideId, new RideDto.RatingRequest(rating, review))
                .enqueue(new Callback<RideDto.SimpleResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<RideDto.SimpleResponse> call,
                                           @NonNull Response<RideDto.SimpleResponse> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().success) {
                            result.postValue(Result.success(response.body().message));
                        } else {
                            result.postValue(Result.error("Failed to submit rating"));
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<RideDto.SimpleResponse> call,
                                          @NonNull Throwable t) {
                        result.postValue(Result.error("Network error: " + t.getMessage()));
                    }
                });
        return result;
    }

    public void acceptPassenger(String rideId, String passengerId,
                                 Callback<RideDto.SimpleResponse> callback) {
        api.acceptPassenger(rideId, passengerId).enqueue(callback);
    }

    public void rejectPassenger(String rideId, String passengerId,
                                 Callback<RideDto.SimpleResponse> callback) {
        api.rejectPassenger(rideId, passengerId).enqueue(callback);
    }

    private String parseError(Response<?> response, String fallback) {
        if (response != null && response.errorBody() != null) {
            try {
                String errorJson = response.errorBody().string();
                try {
                    org.json.JSONObject obj = new org.json.JSONObject(errorJson);
                    if (obj.has("message")) return obj.getString("message");
                    if (obj.has("error")) return obj.getString("error");
                } catch (Exception ignored) {}
                if (errorJson.trim().startsWith("<")) {
                    return fallback + " (" + response.code() + ")";
                }
                return errorJson;
            } catch (Exception ignored) {}
        }
        return fallback;
    }
}
