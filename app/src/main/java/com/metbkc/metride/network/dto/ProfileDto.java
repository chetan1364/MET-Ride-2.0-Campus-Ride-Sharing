package com.metbkc.metride.network.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/** DTOs for profile and ride history endpoints. */
public class ProfileDto {

    public static class ProfileResponse {
        public boolean success;
        public AuthDto.UserData user;
    }

    public static class UpdateProfileRequest {
        public String name;
        public String department;
        public String institute;

        @SerializedName("upi_id")
        public String upiId;
    }

    public static class RideHistoryResponse {
        public boolean success;
        public int count;

        @SerializedName("ride_history")
        public List<RideHistoryItem> rideHistory;
    }

    public static class RideHistoryItem {
        public String id;
        public String role; // "driver" | "passenger"
        public String origin;
        public String destination;
        public String status;
        public double fare;

        @SerializedName("other_party_name")
        public String otherPartyName;

        @SerializedName("other_party_rating")
        public double otherPartyRating;

        @SerializedName("your_rating")
        public double yourRating;

        @SerializedName("completed_at")
        public String completedAt;
    }

    public static class SosRequest {
        public double latitude;
        public double longitude;
        public String message;

        public SosRequest(double lat, double lng, String message) {
            this.latitude = lat;
            this.longitude = lng;
            this.message = message;
        }
    }

    public static class SimpleResponse {
        public boolean success;
        public String message;
    }
}
