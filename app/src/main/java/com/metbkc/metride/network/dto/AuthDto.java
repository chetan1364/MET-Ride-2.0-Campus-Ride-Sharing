package com.metbkc.metride.network.dto;

import com.google.gson.annotations.SerializedName;

/** All request/response POJOs for auth-related endpoints. */
public class AuthDto {

    // ── Request bodies ─────────────────────────────────────────────────────

    public static class RequestOtpRequest {
        public String email;
        public RequestOtpRequest(String email) { this.email = email; }
    }

    public static class VerifyOtpRequest {
        public String email;
        public String otp;
        public VerifyOtpRequest(String email, String otp) {
            this.email = email;
            this.otp = otp;
        }
    }

    public static class RegisterRequest {
        public String name;
        public String email;
        public String password;
        public String otp;

        public RegisterRequest(String name, String email, String password) {
            this(name, email, password, null);
        }

        public RegisterRequest(String name, String email, String password, String otp) {
            this.name = name;
            this.email = email;
            this.password = password;
            this.otp = otp;
        }
    }

    public static class LoginRequest {
        public String email;
        public String password;
        public LoginRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }

    public static class RefreshTokenRequest {
        @SerializedName("refresh_token")
        public String refreshToken;
        public RefreshTokenRequest(String refreshToken) {
            this.refreshToken = refreshToken;
        }
    }

    // ── Response bodies ────────────────────────────────────────────────────

    public static class AuthResponse {
        public boolean success;
        public String message;

        @SerializedName("access_token")
        public String accessToken;

        @SerializedName("token")
        public String token;

        @SerializedName("refresh_token")
        public String refreshToken;

        public UserData user;

        public String getEffectiveToken() {
            return accessToken != null ? accessToken : token;
        }
    }

    public static class UserData {
        public String id;
        public String name;
        public String email;
        public String role;
        public String department;
        public String institute;

        @SerializedName("is_verified")
        public boolean isVerified;

        /**
         * Verification status from server: "unverified" | "pending" | "verified" | "rejected" | "blocked"
         * Always use this server-provided value; do NOT rely on device clock alone.
         */
        @SerializedName("verification_status")
        public String verificationStatus;

        @SerializedName("rejection_reason")
        public String rejectionReason;

        /**
         * ISO-8601 deadline string from server (registered_at + 48 h).
         * Use this, not the device clock, to compute hours remaining.
         */
        @SerializedName("verification_deadline")
        public String verificationDeadline;

        /** URL of the uploaded fee receipt image (null if not yet uploaded). */
        @SerializedName("fee_receipt_url")
        public String feeReceiptUrl;

        @SerializedName("receipt_url")
        public String receiptUrl;

        public String getFeeReceiptUrl() {
            return feeReceiptUrl != null ? feeReceiptUrl : receiptUrl;
        }

        /**
         * ISO-8601 block deadline string from server.
         */
        @SerializedName("block_deadline")
        public String blockDeadline;

        @SerializedName("is_blocked")
        public boolean isBlocked;

        /** URL of the uploaded ID card image (null if not yet uploaded). */
        @SerializedName("id_card_url")
        public String idCardUrl;

        @SerializedName("is_driver_enabled")
        public boolean isDriverEnabled;

        @SerializedName("profile_image")
        public String profileImage;

        @SerializedName("upi_id")
        public String upiId;

        @SerializedName("avg_rating")
        public double avgRating;

        @SerializedName("rides_given")
        public int ridesGiven;

        @SerializedName("rides_taken")
        public int ridesTaken;

        @SerializedName("created_at")
        public String createdAt;
    }

    public static class SimpleResponse {
        public boolean success;
        public String message;
    }
}
