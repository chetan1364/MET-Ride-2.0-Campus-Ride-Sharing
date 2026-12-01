package com.metbkc.metride.ui.profile;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.metbkc.metride.data.local.TokenPrefs;
import com.metbkc.metride.data.repository.ProfileRepository;
import com.metbkc.metride.network.dto.AuthDto;
import com.metbkc.metride.network.dto.ProfileDto;
import com.metbkc.metride.util.Result;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import okhttp3.MultipartBody;

@HiltViewModel
public class ProfileViewModel extends ViewModel {

    private final ProfileRepository profileRepository;
    private final TokenPrefs tokenPrefs;

    private final MediatorLiveData<Result<AuthDto.UserData>>           profileData     = new MediatorLiveData<>();
    private final MediatorLiveData<Result<ProfileDto.RideHistoryResponse>> rideHistoryData = new MediatorLiveData<>();
    private final MediatorLiveData<Result<String>> uploadIdResult      = new MediatorLiveData<>();
    private final MediatorLiveData<Result<String>> uploadReceiptResult = new MediatorLiveData<>();

    @Inject
    public ProfileViewModel(ProfileRepository profileRepository, TokenPrefs tokenPrefs) {
        this.profileRepository = profileRepository;
        this.tokenPrefs        = tokenPrefs;
    }

    // ── Observables ─────────────────────────────────────────────────────────

    public LiveData<Result<AuthDto.UserData>>              getProfileData()        { return profileData; }
    public LiveData<Result<ProfileDto.RideHistoryResponse>> getRideHistoryData()   { return rideHistoryData; }
    public LiveData<Result<String>>                        getUploadIdResult()      { return uploadIdResult; }
    public LiveData<Result<String>>                        getUploadReceiptResult() { return uploadReceiptResult; }

    // ── Load actions ─────────────────────────────────────────────────────────

    public void loadProfile() {
        LiveData<Result<AuthDto.UserData>> source = profileRepository.getProfile();
        profileData.addSource(source, result -> {
            profileData.setValue(result);
            if (result.isSuccess() && result.getData() != null) {
                AuthDto.UserData user = result.getData();
                if (tokenPrefs != null) {
                    if (user.verificationStatus != null) {
                        tokenPrefs.saveVerificationStatus(user.verificationStatus);
                    }
                    if (user.role != null) {
                        tokenPrefs.saveUserRole(user.role);
                    }
                    tokenPrefs.saveBlocked(user.isBlocked || "blocked".equalsIgnoreCase(user.verificationStatus));
                }
            }
            if (result.isSuccess() || result.isError()) profileData.removeSource(source);
        });
    }

    public void loadRideHistory() {
        LiveData<Result<ProfileDto.RideHistoryResponse>> source = profileRepository.getRideHistory(1);
        rideHistoryData.addSource(source, result -> {
            rideHistoryData.setValue(result);
            if (result.isSuccess() || result.isError()) rideHistoryData.removeSource(source);
        });
    }

    // ── Upload actions ───────────────────────────────────────────────────────

    public void uploadIdCard(MultipartBody.Part part) {
        LiveData<Result<String>> src = profileRepository.uploadIdCard(part);
        uploadIdResult.addSource(src, result -> {
            uploadIdResult.setValue(result);
            if (result.isSuccess() || result.isError()) uploadIdResult.removeSource(src);
        });
    }

    public void uploadReceipt(MultipartBody.Part part) {
        LiveData<Result<String>> src = profileRepository.uploadReceipt(part);
        uploadReceiptResult.addSource(src, result -> {
            uploadReceiptResult.setValue(result);
            if (result.isSuccess() || result.isError()) uploadReceiptResult.removeSource(src);
        });
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    public String getUserName()  { return tokenPrefs.getUserName(); }
    public String getUserEmail() { return tokenPrefs.getUserEmail(); }
    public void   logout()       { tokenPrefs.clearAll(); }
}
