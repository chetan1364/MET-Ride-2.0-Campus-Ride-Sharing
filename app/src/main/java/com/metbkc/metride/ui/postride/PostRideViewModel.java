package com.metbkc.metride.ui.postride;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import com.metbkc.metride.data.repository.RideRepository;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.util.Result;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class PostRideViewModel extends ViewModel {

    private final RideRepository rideRepository;
    private final MediatorLiveData<Result<RideDto.RideData>> postRideResult = new MediatorLiveData<>();

    @Inject
    public PostRideViewModel(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    public LiveData<Result<RideDto.RideData>> getPostRideResult() {
        return postRideResult;
    }

    public void postRide(String origin, double originLat, double originLng,
                         String destination, double destLat, double destLng,
                         String departureTime, int seatsAvailable, double fare, String upiId) {

        RideDto.PostRideRequest request = new RideDto.PostRideRequest();
        request.origin = origin;
        request.originLat = originLat;
        request.originLng = originLng;
        request.destination = destination;
        request.destinationLat = destLat;
        request.destinationLng = destLng;
        request.departureTime = departureTime;
        request.seatsAvailable = seatsAvailable;
        request.fare = fare;
        request.upiId = upiId;

        LiveData<Result<RideDto.RideData>> source = rideRepository.postRide(request);
        postRideResult.addSource(source, result -> {
            postRideResult.setValue(result);
            if (result.isSuccess() || result.isError()) {
                postRideResult.removeSource(source);
            }
        });
    }
}
