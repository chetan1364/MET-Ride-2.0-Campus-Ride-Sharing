package com.metbkc.metride.ui.activeride;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import com.metbkc.metride.data.local.TokenPrefs;
import com.metbkc.metride.data.repository.ProfileRepository;
import com.metbkc.metride.data.repository.RideRepository;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.service.SocketIOManager;
import com.metbkc.metride.util.Result;

import org.json.JSONObject;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class ActiveRideViewModel extends ViewModel {

    private final RideRepository rideRepository;
    private final ProfileRepository profileRepository;
    private final SocketIOManager socketIOManager;
    private final TokenPrefs tokenPrefs;

    private final MediatorLiveData<Result<RideDto.RideData>> rideDetails = new MediatorLiveData<>();
    private final MediatorLiveData<Result<String>> verifyOtpResult = new MediatorLiveData<>();
    private final MediatorLiveData<Result<String>> completeRideResult = new MediatorLiveData<>();
    private final MediatorLiveData<Result<String>> ratingResult = new MediatorLiveData<>();
    private final MediatorLiveData<Result<String>> sosResult = new MediatorLiveData<>();

    @Inject
    public ActiveRideViewModel(RideRepository rideRepository,
                               ProfileRepository profileRepository,
                               SocketIOManager socketIOManager,
                               TokenPrefs tokenPrefs) {
        this.rideRepository = rideRepository;
        this.profileRepository = profileRepository;
        this.socketIOManager = socketIOManager;
        this.tokenPrefs = tokenPrefs;
    }

    public LiveData<Result<RideDto.RideData>> getRideDetails() {
        return rideDetails;
    }

    public LiveData<Result<String>> getVerifyOtpResult() {
        return verifyOtpResult;
    }

    public LiveData<Result<String>> getCompleteRideResult() {
        return completeRideResult;
    }

    public LiveData<Result<String>> getRatingResult() {
        return ratingResult;
    }

    public LiveData<Result<String>> getSosResult() {
        return sosResult;
    }

    public LiveData<JSONObject> getDriverLocationLive() {
        return socketIOManager.getDriverLocationEvent();
    }

    public LiveData<JSONObject> getRideStatusLive() {
        return socketIOManager.getRideStatusEvent();
    }

    public String getCurrentUserId() {
        return tokenPrefs.getUserId();
    }

    public void initRide(String rideId) {
        socketIOManager.connect();
        socketIOManager.joinRide(rideId);
        loadRideDetails(rideId);
    }

    public void loadRideDetails(String rideId) {
        LiveData<Result<RideDto.RideData>> source = rideRepository.getRideById(rideId);
        rideDetails.addSource(source, result -> {
            rideDetails.setValue(result);
            if (result.isSuccess() || result.isError()) {
                rideDetails.removeSource(source);
            }
        });
    }

    public void verifyOtp(String rideId, String otp) {
        LiveData<Result<String>> source = rideRepository.verifyRideOtp(rideId, otp);
        verifyOtpResult.addSource(source, result -> {
            verifyOtpResult.setValue(result);
            if (result.isSuccess() || result.isError()) {
                verifyOtpResult.removeSource(source);
            }
        });
    }

    public void completeRide(String rideId) {
        LiveData<Result<String>> source = rideRepository.completeRide(rideId);
        completeRideResult.addSource(source, result -> {
            completeRideResult.setValue(result);
            if (result.isSuccess() || result.isError()) {
                completeRideResult.removeSource(source);
            }
        });
    }

    public void rateRide(String rideId, int rating, String review) {
        LiveData<Result<String>> source = rideRepository.rateRide(rideId, rating, review);
        ratingResult.addSource(source, result -> {
            ratingResult.setValue(result);
            if (result.isSuccess() || result.isError()) {
                ratingResult.removeSource(source);
            }
        });
    }

    public void triggerSos(double lat, double lng) {
        LiveData<Result<String>> source = profileRepository.sendSosAlert(lat, lng, "Active ride emergency alert");
        sosResult.addSource(source, result -> {
            sosResult.setValue(result);
            if (result.isSuccess() || result.isError()) {
                sosResult.removeSource(source);
            }
        });
    }

    public void sendLocationUpdate(String rideId, double lat, double lng, float speed, float heading) {
        socketIOManager.sendLocationUpdate(rideId, lat, lng, speed, heading);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        socketIOManager.disconnect();
    }
}
