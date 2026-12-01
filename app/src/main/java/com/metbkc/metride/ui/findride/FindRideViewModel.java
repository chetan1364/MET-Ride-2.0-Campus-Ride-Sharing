package com.metbkc.metride.ui.findride;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import com.metbkc.metride.data.repository.RideRepository;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.util.Result;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class FindRideViewModel extends ViewModel {

    private final RideRepository rideRepository;

    private final MediatorLiveData<Result<List<RideDto.RideData>>> ridesResult = new MediatorLiveData<>();
    private final MediatorLiveData<Result<String>> requestSeatResult = new MediatorLiveData<>();

    @Inject
    public FindRideViewModel(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    public LiveData<Result<List<RideDto.RideData>>> getRidesResult() {
        return ridesResult;
    }

    public LiveData<Result<String>> getRequestSeatResult() {
        return requestSeatResult;
    }

    public void searchRides(double lat, double lng, double radiusKm, String destination) {
        LiveData<Result<List<RideDto.RideData>>> source = rideRepository.getNearbyRides(lat, lng, radiusKm, destination);
        ridesResult.addSource(source, result -> {
            ridesResult.setValue(result);
            if (result.isSuccess() || result.isError()) {
                ridesResult.removeSource(source);
            }
        });
    }

    public void requestSeat(String rideId, int seats) {
        LiveData<Result<String>> source = rideRepository.requestSeat(rideId, seats);
        requestSeatResult.addSource(source, result -> {
            requestSeatResult.setValue(result);
            if (result.isSuccess() || result.isError()) {
                requestSeatResult.removeSource(source);
            }
        });
    }
}
