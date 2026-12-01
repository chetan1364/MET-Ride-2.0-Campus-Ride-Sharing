package com.metbkc.metride.network.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/** All request/response POJOs for ride-related endpoints. */
public class RideDto {

    // ── Request bodies ─────────────────────────────────────────────────────

    public static class PostRideRequest {
        public String origin;
        public String destination;

        @SerializedName("origin_lat")
        public double originLat;

        @SerializedName("origin_lng")
        public double originLng;

        @SerializedName("destination_lat")
        public double destinationLat;

        @SerializedName("destination_lng")
        public double destinationLng;

        @SerializedName("departure_time")
        public String departureTime; // ISO 8601

        @SerializedName("seats_available")
        public int seatsAvailable;

        public double fare;

        @SerializedName("upi_id")
        public String upiId;
    }

    public static class NearbyRidesRequest {
        public double latitude;
        public double longitude;
        public double radius; // km
        public String destination;
    }

    public static class RequestSeatRequest {
        @SerializedName("seats_requested")
        public int seatsRequested;
        public RequestSeatRequest(int seats) { this.seatsRequested = seats; }
    }

    public static class VerifyOtpRequest {
        public String otp;
        public VerifyOtpRequest(String otp) { this.otp = otp; }
    }

    public static class RatingRequest {
        public int rating;
        public String review;
        public RatingRequest(int rating, String review) {
            this.rating = rating;
            this.review = review;
        }
    }

    public static class LocationUpdateRequest {
        public double latitude;
        public double longitude;
        public LocationUpdateRequest(double lat, double lng) {
            this.latitude = lat;
            this.longitude = lng;
        }
    }

    public static class CancelRideRequest {
        public String reason;
        public CancelRideRequest(String reason) { this.reason = reason; }
    }

    // ── Response bodies ────────────────────────────────────────────────────

    public static class RideResponse {
        public boolean success;
        public String message;
        public RideData ride;
    }

    public static class RidesListResponse {
        public boolean success;
        public int count;
        public List<RideData> rides;
    }

    public static class RideData {
        public String id;

        @SerializedName("driver_id")
        public String driverId;

        @SerializedName("driver_name")
        public String driverName;

        @SerializedName("driver_avatar")
        public String driverAvatar;

        @SerializedName("driver_rating")
        public double driverRating;

        public String origin;
        public String destination;

        @SerializedName("origin_lat")
        public double originLat;

        @SerializedName("origin_lng")
        public double originLng;

        @SerializedName("destination_lat")
        public double destinationLat;

        @SerializedName("destination_lng")
        public double destinationLng;

        @SerializedName("departure_time")
        public String departureTime;

        @SerializedName("seats_available")
        public int seatsAvailable;

        @SerializedName("seats_taken")
        public int seatsTaken;

        public double fare;

        @SerializedName("upi_id")
        public String upiId;

        public String status; // scheduled | active | completed | cancelled

        @SerializedName("request_status")
        public String requestStatus; // pending | accepted | rejected (for the current user)

        @SerializedName("otp")
        public String otp; // only visible to passenger after request accepted

        @SerializedName("current_lat")
        public double currentLat;

        @SerializedName("current_lng")
        public double currentLng;

        @SerializedName("created_at")
        public String createdAt;

        // Passenger list (for drivers)
        public List<PassengerData> passengers;
    }

    public static class PassengerData {
        public String id;
        public String name;
        public String avatar;
        public int seats;

        @SerializedName("request_status")
        public String requestStatus;
    }

    public static class OtpResponse {
        public boolean success;
        public String message;
        public String otp; // echoed back for passenger display
    }

    public static class SimpleResponse {
        public boolean success;
        public String message;
    }
}
