package com.metbkc.metride.ui.requests;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.metbkc.metride.data.local.TokenPrefs;
import com.metbkc.metride.data.repository.RequestsRepository;
import com.metbkc.metride.network.dto.NotificationDto;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.util.Result;
import com.metbkc.metride.util.TimeUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class RequestsViewModel extends ViewModel {

    private final RequestsRepository requestsRepository;
    private final TokenPrefs tokenPrefs;

    private final MediatorLiveData<Result<List<RideDto.RideData>>> ridesData = new MediatorLiveData<>();
    private final MediatorLiveData<Result<NotificationDto.NotificationsResponse>> notificationsData = new MediatorLiveData<>();
    private final MediatorLiveData<Result<String>> respondResult = new MediatorLiveData<>();
    private final MediatorLiveData<Result<String>> markAllReadResult = new MediatorLiveData<>();

    @Inject
    public RequestsViewModel(RequestsRepository requestsRepository, TokenPrefs tokenPrefs) {
        this.requestsRepository = requestsRepository;
        this.tokenPrefs = tokenPrefs;
    }

    public LiveData<Result<List<RideDto.RideData>>> getRidesData() {
        return ridesData;
    }

    public LiveData<Result<NotificationDto.NotificationsResponse>> getNotificationsData() {
        return notificationsData;
    }

    public LiveData<Result<String>> getRespondResult() {
        return respondResult;
    }

    public LiveData<Result<String>> getMarkAllReadResult() {
        return markAllReadResult;
    }

    public String getCurrentUserId() {
        return tokenPrefs != null ? tokenPrefs.getUserId() : null;
    }

    public void loadRides() {
        LiveData<Result<List<RideDto.RideData>>> source = requestsRepository.getMyRides();
        ridesData.addSource(source, result -> {
            if (result.isSuccess() && result.getData() != null) {
                List<RideDto.RideData> filtered = filterAndSortRides(result.getData());
                ridesData.setValue(Result.success(filtered));
                ridesData.removeSource(source);
            } else if (result.isError()) {
                ridesData.setValue(Result.error(result.getMessage()));
                ridesData.removeSource(source);
            }
        });
    }

    public void loadNotifications() {
        LiveData<Result<NotificationDto.NotificationsResponse>> source = requestsRepository.getNotifications();
        notificationsData.addSource(source, result -> {
            if (result.isSuccess() && result.getData() != null) {
                NotificationDto.NotificationsResponse response = result.getData();
                if (response.notifications != null) {
                    sortNotificationsNewestFirst(response.notifications);
                }
                notificationsData.setValue(Result.success(response));
                notificationsData.removeSource(source);
            } else if (result.isError()) {
                notificationsData.setValue(Result.error(result.getMessage()));
                notificationsData.removeSource(source);
            }
        });
    }

    public void respondToRequest(String rideId, String passengerId, boolean accept) {
        LiveData<Result<String>> source = requestsRepository.respond(rideId, passengerId, accept);
        respondResult.addSource(source, result -> {
            respondResult.setValue(result);
            if (result.isSuccess() || result.isError()) {
                respondResult.removeSource(source);
            }
        });
    }

    public void markNotificationRead(String notificationId) {
        requestsRepository.markRead(notificationId);
    }

    public void markAllNotificationsRead() {
        LiveData<Result<String>> source = requestsRepository.markAllRead();
        markAllReadResult.addSource(source, result -> {
            markAllReadResult.setValue(result);
            if (result.isSuccess() || result.isError()) {
                markAllReadResult.removeSource(source);
            }
        });
    }

    private List<RideDto.RideData> filterAndSortRides(List<RideDto.RideData> raw) {
        String myUserId = getCurrentUserId();
        List<RideDto.RideData> active = new ArrayList<>();

        for (RideDto.RideData ride : raw) {
            if (ride == null) continue;
            String status = ride.status != null ? ride.status.trim().toLowerCase() : "";
            // Hide completed and cancelled rides
            if ("completed".equals(status) || "cancelled".equals(status) || "canceled".equals(status)) {
                continue;
            }
            active.add(ride);
        }

        // Sort so rides with pending requests come first
        Collections.sort(active, (r1, r2) -> {
            boolean r1Pending = hasPendingRequest(r1, myUserId);
            boolean r2Pending = hasPendingRequest(r2, myUserId);

            if (r1Pending && !r2Pending) return -1;
            if (!r1Pending && r2Pending) return 1;

            // Otherwise sort by departure time (earliest first or newest first)
            Date d1 = TimeUtils.parseIso(r1.departureTime);
            Date d2 = TimeUtils.parseIso(r2.departureTime);
            if (d1 != null && d2 != null) {
                return d1.compareTo(d2);
            }
            return 0;
        });

        return active;
    }

    private boolean hasPendingRequest(RideDto.RideData ride, String myUserId) {
        if (ride == null) return false;
        boolean isDriver = myUserId != null && myUserId.equals(ride.driverId);
        if (isDriver) {
            if (ride.passengers != null) {
                for (RideDto.PassengerData p : ride.passengers) {
                    if (p != null && "pending".equalsIgnoreCase(p.requestStatus)) {
                        return true;
                    }
                }
            }
        } else {
            if ("pending".equalsIgnoreCase(ride.requestStatus)) {
                return true;
            }
        }
        return false;
    }

    private void sortNotificationsNewestFirst(List<NotificationDto.NotificationItem> items) {
        Collections.sort(items, (n1, n2) -> {
            Date d1 = TimeUtils.parseIso(n1.createdAt);
            Date d2 = TimeUtils.parseIso(n2.createdAt);
            if (d1 != null && d2 != null) {
                return d2.compareTo(d1); // Newest first
            }
            return 0;
        });
    }
}
