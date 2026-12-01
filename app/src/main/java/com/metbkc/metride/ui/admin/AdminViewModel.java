package com.metbkc.metride.ui.admin;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.metbkc.metride.data.repository.AdminRepository;
import com.metbkc.metride.network.dto.AdminDto;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.util.Result;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class AdminViewModel extends ViewModel {

    private final AdminRepository adminRepository;

    private final MediatorLiveData<Result<AdminDto.AdminStats>>       adminStats  = new MediatorLiveData<>();
    private final MediatorLiveData<Result<List<AdminDto.AdminUser>>>  usersList   = new MediatorLiveData<>();
    private final MediatorLiveData<Result<List<AdminDto.SosAlert>>>   sosAlerts   = new MediatorLiveData<>();
    private final MediatorLiveData<Result<List<RideDto.RideData>>>    adminRides  = new MediatorLiveData<>();
    private final MutableLiveData<String>                             ridesStatus = new MutableLiveData<>("active");

    @Inject
    public AdminViewModel(AdminRepository adminRepository) {
        this.adminRepository = adminRepository;
    }

    // ── Observables ──────────────────────────────────────────────────────────

    public LiveData<Result<AdminDto.AdminStats>>      getAdminStats()  { return adminStats; }
    public LiveData<Result<List<AdminDto.AdminUser>>> getUsersList()   { return usersList; }
    public LiveData<Result<List<AdminDto.SosAlert>>>  getSosAlerts()   { return sosAlerts; }
    public LiveData<Result<List<RideDto.RideData>>>   getAdminRides()  { return adminRides; }
    public LiveData<String>                           getRidesStatus() { return ridesStatus; }

    // ── Load actions ─────────────────────────────────────────────────────────

    public void loadStats() {
        LiveData<Result<AdminDto.AdminStats>> src = adminRepository.getAdminStats();
        adminStats.addSource(src, r -> {
            adminStats.setValue(r);
            if (r.isSuccess() || r.isError()) adminStats.removeSource(src);
        });
    }

    private String currentStatus = "pending";
    private String currentQuery = null;

    public String getCurrentStatus() { return currentStatus; }
    public String getCurrentQuery() { return currentQuery; }

    public void loadUsers(String status, String query) {
        this.currentStatus = status != null ? status : "pending";
        this.currentQuery = query;
        LiveData<Result<List<AdminDto.AdminUser>>> src = adminRepository.getUsers(this.currentStatus, this.currentQuery);
        usersList.addSource(src, r -> {
            usersList.setValue(r);
            if (r.isSuccess() || r.isError()) usersList.removeSource(src);
        });
    }

    public void refreshUsers() {
        loadUsers(this.currentStatus, this.currentQuery);
    }

    public void loadUsers(String query) {
        loadUsers(this.currentStatus, query);
    }

    public void loadSosAlerts() {
        LiveData<Result<List<AdminDto.SosAlert>>> src = adminRepository.getSosAlerts(null);
        sosAlerts.addSource(src, r -> {
            sosAlerts.setValue(r);
            if (r.isSuccess() || r.isError()) sosAlerts.removeSource(src);
        });
    }

    public void loadRides(String status) {
        ridesStatus.setValue(status);
        LiveData<Result<List<RideDto.RideData>>> src = adminRepository.getAllRides(status, 1);
        adminRides.addSource(src, r -> {
            adminRides.setValue(r);
            if (r.isSuccess() || r.isError()) adminRides.removeSource(src);
        });
    }

    // ── Verify / reject / block ───────────────────────────────────────────────

    public LiveData<Result<String>> verifyUser(String userId) {
        return adminRepository.verifyUser(userId, "approve", null);
    }

    public LiveData<Result<String>> verifyUser(String userId, String action, String reason) {
        return adminRepository.verifyUser(userId, action, reason);
    }

    public LiveData<Result<String>> blockUser(String userId) {
        return adminRepository.blockUser(userId);
    }

    public LiveData<Result<String>> unblockUser(String userId) {
        return adminRepository.unblockUser(userId);
    }

    public LiveData<Result<AdminDto.AdminUser>> getUserDetail(String userId) {
        return adminRepository.getUserDetail(userId);
    }

    public LiveData<Result<String>> resolveSos(String alertId) {
        return adminRepository.resolveSosAlert(alertId);
    }
}
