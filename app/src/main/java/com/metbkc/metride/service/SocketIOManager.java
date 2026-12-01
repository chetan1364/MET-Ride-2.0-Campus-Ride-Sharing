package com.metbkc.metride.service;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.metbkc.metride.BuildConfig;
import com.metbkc.metride.data.local.TokenPrefs;

import org.json.JSONException;
import org.json.JSONObject;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

import io.socket.client.IO;
import io.socket.client.Socket;
import io.socket.emitter.Emitter;

/**
 * Singleton Socket.IO manager for real-time tracking, live driver location,
 * ride status updates, and SOS alerts.
 */
@Singleton
public class SocketIOManager {

    private static final String TAG = "SocketIOManager";

    private final TokenPrefs tokenPrefs;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private Socket socket;

    // Observable LiveData events
    private final MutableLiveData<Boolean> isConnected = new MutableLiveData<>(false);
    private final MutableLiveData<JSONObject> driverLocationEvent = new MutableLiveData<>();
    private final MutableLiveData<JSONObject> rideStatusEvent = new MutableLiveData<>();
    private final MutableLiveData<JSONObject> newRideRequestEvent = new MutableLiveData<>();
    private final MutableLiveData<JSONObject> rideRequestResponseEvent = new MutableLiveData<>();
    private final MutableLiveData<JSONObject> sosAlertEvent = new MutableLiveData<>();

    @Inject
    public SocketIOManager(TokenPrefs tokenPrefs) {
        this.tokenPrefs = tokenPrefs;
    }

    public LiveData<Boolean> getIsConnected() {
        return isConnected;
    }

    public LiveData<JSONObject> getDriverLocationEvent() {
        return driverLocationEvent;
    }

    public LiveData<JSONObject> getRideStatusEvent() {
        return rideStatusEvent;
    }

    public LiveData<JSONObject> getNewRideRequestEvent() {
        return newRideRequestEvent;
    }

    public LiveData<JSONObject> getRideRequestResponseEvent() {
        return rideRequestResponseEvent;
    }

    public LiveData<JSONObject> getSosAlertEvent() {
        return sosAlertEvent;
    }

    /**
     * Connects to the Socket.IO server using the stored JWT token.
     */
    public synchronized void connect() {
        if (socket != null && socket.connected()) {
            return;
        }

        try {
            String token = tokenPrefs.getAccessToken();
            IO.Options options = new IO.Options();
            options.reconnection = true;
            options.reconnectionAttempts = 10;
            options.reconnectionDelay = 2000;
            options.timeout = 10000;

            if (token != null && !token.isEmpty()) {
                Map<String, List<String>> authHeaders = Collections.singletonMap(
                        "Authorization",
                        Collections.singletonList("Bearer " + token)
                );
                options.extraHeaders = authHeaders;
                options.auth = Collections.singletonMap("token", token);
            }

            URI uri = URI.create(BuildConfig.BASE_URL);
            socket = IO.socket(uri, options);

            registerListeners();
            socket.connect();
            Log.d(TAG, "Connecting to Socket.IO at " + BuildConfig.BASE_URL);

        } catch (Exception e) {
            Log.e(TAG, "Socket connection error", e);
        }
    }

    private void registerListeners() {
        if (socket == null) return;

        socket.on(Socket.EVENT_CONNECT, args -> {
            Log.d(TAG, "Socket connected: " + socket.id());
            mainHandler.post(() -> isConnected.setValue(true));
        });

        socket.on(Socket.EVENT_DISCONNECT, args -> {
            Log.d(TAG, "Socket disconnected");
            mainHandler.post(() -> isConnected.setValue(false));
        });

        socket.on(Socket.EVENT_CONNECT_ERROR, args -> {
            Log.w(TAG, "Socket connection error: " + (args.length > 0 ? args[0] : "unknown"));
            mainHandler.post(() -> isConnected.setValue(false));
        });

        socket.on("location_update", args -> {
            if (args.length > 0 && args[0] instanceof JSONObject) {
                JSONObject json = (JSONObject) args[0];
                mainHandler.post(() -> driverLocationEvent.setValue(json));
            }
        });

        socket.on("ride_status_update", args -> {
            if (args.length > 0 && args[0] instanceof JSONObject) {
                JSONObject json = (JSONObject) args[0];
                mainHandler.post(() -> rideStatusEvent.setValue(json));
            }
        });

        socket.on("new_ride_request", args -> {
            if (args.length > 0 && args[0] instanceof JSONObject) {
                JSONObject json = (JSONObject) args[0];
                mainHandler.post(() -> newRideRequestEvent.setValue(json));
            }
        });

        socket.on("request_response", args -> {
            if (args.length > 0 && args[0] instanceof JSONObject) {
                JSONObject json = (JSONObject) args[0];
                mainHandler.post(() -> rideRequestResponseEvent.setValue(json));
            }
        });

        socket.on("sos_alert", args -> {
            if (args.length > 0 && args[0] instanceof JSONObject) {
                JSONObject json = (JSONObject) args[0];
                mainHandler.post(() -> sosAlertEvent.setValue(json));
            }
        });
    }

    /**
     * Join a ride room to receive targeted ride events.
     */
    public void joinRide(String rideId) {
        if (socket != null && socket.connected()) {
            try {
                JSONObject payload = new JSONObject();
                payload.put("ride_id", rideId);
                socket.emit("join_ride", payload);
                Log.d(TAG, "Joined ride room: " + rideId);
            } catch (JSONException e) {
                Log.e(TAG, "Failed to build join_ride payload", e);
            }
        }
    }

    /**
     * Leave a ride room.
     */
    public void leaveRide(String rideId) {
        if (socket != null && socket.connected()) {
            try {
                JSONObject payload = new JSONObject();
                payload.put("ride_id", rideId);
                socket.emit("leave_ride", payload);
                Log.d(TAG, "Left ride room: " + rideId);
            } catch (JSONException e) {
                Log.e(TAG, "Failed to build leave_ride payload", e);
            }
        }
    }

    /**
     * Emit driver live location update.
     */
    public void sendLocationUpdate(String rideId, double lat, double lng, float speed, float heading) {
        if (socket != null && socket.connected()) {
            try {
                JSONObject payload = new JSONObject();
                payload.put("ride_id", rideId);
                payload.put("latitude", lat);
                payload.put("longitude", lng);
                payload.put("speed", speed);
                payload.put("heading", heading);
                socket.emit("update_location", payload);
            } catch (JSONException e) {
                Log.e(TAG, "Failed to emit update_location", e);
            }
        }
    }



    /**
     * Reconnect with updated auth token after token refresh.
     */
    public synchronized void reconnectAfterRefresh() {
        disconnect();
        connect();
    }

    public synchronized void disconnect() {
        if (socket != null) {
            socket.off();
            socket.disconnect();
            socket = null;
            mainHandler.post(() -> isConnected.setValue(false));
            Log.d(TAG, "Socket disconnected and closed");
        }
    }
}

