package com.metbkc.metride.network.dto;

import com.google.gson.annotations.SerializedName;

/** Response DTO for the /api/dashboard endpoint. */
public class DashboardDto {

    public static class DashboardResponse {
        public boolean success;
        public DashboardData data;
    }

    public static class DashboardData {
        @SerializedName("active_rides")
        public int activeRides;

        @SerializedName("fuel_saved_today")
        public double fuelSavedToday;

        @SerializedName("riders_online")
        public int ridersOnline;

        @SerializedName("your_rating")
        public double yourRating;

        @SerializedName("upcoming_rides")
        public java.util.List<RideDto.RideData> upcomingRides;

        @SerializedName("active_ride")
        public RideDto.RideData activeRide; // null if no active ride

        @SerializedName("unread_notifications")
        public int unreadNotifications;

        /**
         * Server-provided verification status for the current user.
         * Possible values: "unverified" | "pending" | "verified" | "rejected" | "blocked"
         * Used by the dashboard gate to block unverified users from posting/finding rides.
         */
        @SerializedName("verification_status")
        public String verificationStatus;
    }
}
