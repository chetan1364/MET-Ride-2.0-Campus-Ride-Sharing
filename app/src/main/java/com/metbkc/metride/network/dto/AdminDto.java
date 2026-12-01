package com.metbkc.metride.network.dto;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.List;

/** DTOs for admin dashboard endpoints. */
public class AdminDto {

    public static class AdminStatsResponse {
        public boolean success;
        public AdminStats stats;
    }

    public static class AdminStats {
        @SerializedName("total_users")
        public int totalUsers;

        @SerializedName("total_rides")
        public int totalRides;

        @SerializedName("active_rides")
        public int activeRides;

        @SerializedName("pending_verifications")
        public int pendingVerifications;

        @SerializedName("pending_review")
        public Integer pendingReview;

        @SerializedName("needs_action")
        public Integer needsAction;

        @SerializedName("active_sos_alerts")
        public int activeSosAlerts;

        @SerializedName("rides_today")
        public int ridesToday;

        public int getPendingReviewCount() {
            if (pendingReview != null) return pendingReview;
            if (needsAction != null) return needsAction;
            return pendingVerifications;
        }
    }

    public static class UsersResponse {
        public boolean success;
        public int count;
        public List<AdminUser> users;
    }

    public static class UserDetailResponse {
        public boolean success;
        public AdminUser user;
        public String message;
    }

    public static class AdminUser implements Serializable {
        private static final long serialVersionUID = 1L;

        public String id;
        public String name;
        public String email;
        public String role;
        public String department;
        public String institute;

        @SerializedName("is_admin")
        public boolean isAdmin;

        @SerializedName("is_verified")
        public boolean isVerified;

        /** "unverified" | "pending" | "verified" | "rejected" | "blocked" */
        @SerializedName("verification_status")
        public String verificationStatus;

        @SerializedName("id_card_url")
        public String idCardUrl;

        @SerializedName("fee_receipt_url")
        public String feeReceiptUrl;

        @SerializedName("receipt_url")
        public String receiptUrl;

        public String getFeeReceiptUrl() {
            return feeReceiptUrl != null ? feeReceiptUrl : receiptUrl;
        }

        @SerializedName("rejection_reason")
        public String rejectionReason;

        @SerializedName("verification_deadline")
        public String verificationDeadline;

        @SerializedName("block_deadline")
        public String blockDeadline;

        @SerializedName("is_blocked")
        public boolean isBlocked;

        @SerializedName("avg_rating")
        public double avgRating;

        @SerializedName("rides_given")
        public int ridesGiven;

        @SerializedName("rides_taken")
        public int ridesTaken;

        @SerializedName("created_at")
        public String createdAt;

        @SerializedName("submitted_at")
        public String submittedAt;
    }

    public static class SosAlertsResponse {
        public boolean success;
        public int count;
        public List<SosAlert> alerts;
    }

    public static class SosAlert {
        public String id;

        @SerializedName("user_id")
        public String userId;

        @SerializedName("user_name")
        public String userName;

        public double latitude;
        public double longitude;
        public String message;
        public String status; // active | resolved

        @SerializedName("created_at")
        public String createdAt;

        @SerializedName("resolved_at")
        public String resolvedAt;
    }

    public static class VerifyUserRequest {
        public String action; // "approve" | "reject"
        public String reason; // optional, for rejections

        public VerifyUserRequest(String action, String reason) {
            this.action = action;
            this.reason = reason;
        }
    }

    public static class UpdateRoleRequest {
        public String role; // "user" | "admin" | "super_admin"
        public UpdateRoleRequest(String role) { this.role = role; }
    }

    public static class SimpleResponse {
        public boolean success;
        public String message;
    }
}
