package com.metbkc.metride.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.metbkc.metride.network.MetRideApi;
import com.metbkc.metride.network.dto.DashboardDto;
import com.metbkc.metride.util.Result;

import javax.inject.Inject;
import javax.inject.Singleton;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@Singleton
public class DashboardRepository {

    private final MetRideApi api;

    @Inject
    public DashboardRepository(MetRideApi api) {
        this.api = api;
    }

    public LiveData<Result<DashboardDto.DashboardData>> getDashboard() {
        MutableLiveData<Result<DashboardDto.DashboardData>> result = new MutableLiveData<>();
        result.setValue(Result.loading());

        api.getDashboard().enqueue(new Callback<DashboardDto.DashboardResponse>() {
            @Override
            public void onResponse(@NonNull Call<DashboardDto.DashboardResponse> call,
                                   @NonNull Response<DashboardDto.DashboardResponse> response) {
                if (response.isSuccessful() && response.body() != null
                        && response.body().success) {
                    result.postValue(Result.success(response.body().data));
                } else {
                    result.postValue(Result.error("Failed to load dashboard"));
                }
            }
            @Override
            public void onFailure(@NonNull Call<DashboardDto.DashboardResponse> call,
                                  @NonNull Throwable t) {
                result.postValue(Result.error("Network error: " + t.getMessage()));
            }
        });
        return result;
    }
}
