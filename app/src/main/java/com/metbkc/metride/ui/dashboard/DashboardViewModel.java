package com.metbkc.metride.ui.dashboard;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.metbkc.metride.data.local.TokenPrefs;
import com.metbkc.metride.data.repository.DashboardRepository;
import com.metbkc.metride.data.repository.ProfileRepository;
import com.metbkc.metride.network.dto.DashboardDto;
import com.metbkc.metride.util.Result;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class DashboardViewModel extends ViewModel {

    private final DashboardRepository dashboardRepository;
    private final ProfileRepository profileRepository;
    private final TokenPrefs tokenPrefs;

    private final MediatorLiveData<Result<DashboardDto.DashboardData>> dashboardData = new MediatorLiveData<>();
    private final MediatorLiveData<Result<String>> sosResult = new MediatorLiveData<>();

    @Inject
    public DashboardViewModel(DashboardRepository dashboardRepository,
                              ProfileRepository profileRepository,
                              TokenPrefs tokenPrefs) {
        this.dashboardRepository = dashboardRepository;
        this.profileRepository = profileRepository;
        this.tokenPrefs = tokenPrefs;
    }

    public LiveData<Result<DashboardDto.DashboardData>> getDashboardData() {
        return dashboardData;
    }

    public LiveData<Result<String>> getSosResult() {
        return sosResult;
    }

    /** Cached server-provided verification status. Default "unverified" until first load. */
    private volatile String verificationStatus = "unverified";

    public String getUserName() {
        return tokenPrefs.getUserName();
    }

    public boolean isAdmin() {
        return tokenPrefs != null && tokenPrefs.isAdmin();
    }

    /**
     * Returns the last server-confirmed verification status.
     * Possible values: "unverified" | "pending" | "verified" | "rejected" | "blocked"
     */
    public String getVerificationStatus() {
        if (tokenPrefs != null) {
            String tokenStatus = tokenPrefs.getVerificationStatus();
            if (tokenStatus != null && !tokenStatus.isEmpty()) {
                return tokenStatus;
            }
        }
        return verificationStatus;
    }

    public void loadDashboard() {
        LiveData<Result<DashboardDto.DashboardData>> source = dashboardRepository.getDashboard();
        dashboardData.addSource(source, result -> {
            dashboardData.setValue(result);
            // Cache verification status so the gate can read it without a separate request
            if (result.isSuccess() && result.getData() != null
                    && result.getData().verificationStatus != null) {
                verificationStatus = result.getData().verificationStatus;
                if (tokenPrefs != null) {
                    tokenPrefs.saveVerificationStatus(verificationStatus);
                }
            }
            if (result.isSuccess() || result.isError()) {
                dashboardData.removeSource(source);
            }
        });
    }

    public void triggerSos(double lat, double lng, String message) {
        LiveData<Result<String>> source = profileRepository.sendSosAlert(lat, lng, message);
        sosResult.addSource(source, result -> {
            sosResult.setValue(result);
            if (result.isSuccess() || result.isError()) {
                sosResult.removeSource(source);
            }
        });
    }
}

