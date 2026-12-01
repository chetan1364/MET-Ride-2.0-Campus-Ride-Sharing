package com.metbkc.metride.network.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/** DTOs for the notifications endpoint. */
public class NotificationDto {

    public static class NotificationsResponse {
        public boolean success;
        public int count;

        @SerializedName("unread_count")
        public int unreadCount;

        public List<NotificationItem> notifications;
    }

    public static class NotificationItem {
        public String id;
        public String type;   // ride_request | ride_accepted | ride_rejected | sos | system
        public String title;
        public String body;
        public boolean read;

        @SerializedName("related_ride_id")
        public String relatedRideId;

        @SerializedName("created_at")
        public String createdAt;
    }

    public static class SimpleResponse {
        public boolean success;
        public String message;
    }
}
