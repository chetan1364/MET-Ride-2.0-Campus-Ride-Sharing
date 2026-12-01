package com.metbkc.metride.network;

import com.metbkc.metride.network.dto.AdminDto;
import com.metbkc.metride.network.dto.AuthDto;
import com.metbkc.metride.network.dto.DashboardDto;
import com.metbkc.metride.network.dto.NotificationDto;
import com.metbkc.metride.network.dto.ProfileDto;
import com.metbkc.metride.network.dto.RideDto;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.*;

/**
 * Complete Retrofit interface for the MET Ride Flask backend.
 * All JWT-protected endpoints automatically receive the Bearer token
 * from {@link AuthInterceptor}.
 */
public interface MetRideApi {

    // ════════════════════════════════════════════════════════════════════════
    // AUTH
    // ════════════════════════════════════════════════════════════════════════

    @POST("api/auth/request-otp")
    Call<AuthDto.AuthResponse> requestOtp(@Body AuthDto.RequestOtpRequest request);

    @POST("api/auth/verify-otp")
    Call<AuthDto.AuthResponse> verifyOtp(@Body AuthDto.VerifyOtpRequest request);

    @POST("api/register")
    Call<AuthDto.AuthResponse> register(@Body AuthDto.RegisterRequest request);

    @POST("api/login")
    Call<AuthDto.AuthResponse> login(@Body AuthDto.LoginRequest request);

    @POST("api/auth/refresh")
    Call<AuthDto.AuthResponse> refreshToken(@Body AuthDto.RefreshTokenRequest request);

    @POST("api/logout")
    Call<AuthDto.SimpleResponse> logout();

    // ════════════════════════════════════════════════════════════════════════
    // DASHBOARD
    // ════════════════════════════════════════════════════════════════════════

    @GET("api/dashboard")
    Call<DashboardDto.DashboardResponse> getDashboard();

    // ════════════════════════════════════════════════════════════════════════
    // RIDES — posting & discovery
    // ════════════════════════════════════════════════════════════════════════

    @POST("api/rides")
    Call<RideDto.RideResponse> postRide(@Body RideDto.PostRideRequest request);

    @GET("api/rides/nearby")
    Call<RideDto.RidesListResponse> getNearbyRides(
            @Query("latitude") double latitude,
            @Query("longitude") double longitude,
            @Query("radius") double radiusKm,
            @Query("destination") String destination
    );

    @GET("api/rides/{id}")
    Call<RideDto.RideResponse> getRideById(@Path("id") String rideId);

    @GET("api/rides/my")
    Call<RideDto.RidesListResponse> getMyRides();

    // ════════════════════════════════════════════════════════════════════════
    // RIDES — passenger request flow
    // ════════════════════════════════════════════════════════════════════════

    @POST("api/rides/{id}/request")
    Call<RideDto.SimpleResponse> requestSeat(
            @Path("id") String rideId,
            @Body RideDto.RequestSeatRequest request
    );

    @POST("api/rides/{id}/accept/{passengerId}")
    Call<RideDto.SimpleResponse> acceptPassenger(
            @Path("id") String rideId,
            @Path("passengerId") String passengerId
    );

    @POST("api/rides/{id}/reject/{passengerId}")
    Call<RideDto.SimpleResponse> rejectPassenger(
            @Path("id") String rideId,
            @Path("passengerId") String passengerId
    );

    // ════════════════════════════════════════════════════════════════════════
    // RIDES — active ride lifecycle
    // ════════════════════════════════════════════════════════════════════════

    @POST("api/rides/{id}/verify-otp")
    Call<RideDto.SimpleResponse> verifyRideOtp(
            @Path("id") String rideId,
            @Body RideDto.VerifyOtpRequest request
    );

    @POST("api/rides/{id}/complete")
    Call<RideDto.SimpleResponse> completeRide(@Path("id") String rideId);

    @POST("api/rides/{id}/cancel")
    Call<RideDto.SimpleResponse> cancelRide(
            @Path("id") String rideId,
            @Body RideDto.CancelRideRequest request
    );

    @POST("api/rides/{id}/rate")
    Call<RideDto.SimpleResponse> rateRide(
            @Path("id") String rideId,
            @Body RideDto.RatingRequest request
    );

    @POST("api/rides/{id}/location")
    Call<RideDto.SimpleResponse> updateLocation(
            @Path("id") String rideId,
            @Body RideDto.LocationUpdateRequest request
    );

    // ════════════════════════════════════════════════════════════════════════
    // PROFILE
    // ════════════════════════════════════════════════════════════════════════

    @GET("api/profile")
    Call<ProfileDto.ProfileResponse> getProfile();

    @PUT("api/profile")
    Call<ProfileDto.ProfileResponse> updateProfile(@Body ProfileDto.UpdateProfileRequest request);

    @Multipart
    @POST("api/profile/upload-id")
    Call<ProfileDto.SimpleResponse> uploadIdCard(@Part MultipartBody.Part image);

    @Multipart
    @POST("api/profile/upload-receipt")
    Call<ProfileDto.SimpleResponse> uploadReceipt(@Part MultipartBody.Part image);

    @GET("api/profile/ride-history")
    Call<ProfileDto.RideHistoryResponse> getRideHistory(
            @Query("page") int page,
            @Query("limit") int limit
    );

    // ════════════════════════════════════════════════════════════════════════
    // SOS
    // ════════════════════════════════════════════════════════════════════════

    @POST("api/sos")
    Call<ProfileDto.SimpleResponse> sendSosAlert(@Body ProfileDto.SosRequest request);

    // ════════════════════════════════════════════════════════════════════════
    // NOTIFICATIONS
    // ════════════════════════════════════════════════════════════════════════

    @GET("api/notifications")
    Call<NotificationDto.NotificationsResponse> getNotifications();

    @POST("api/notifications/mark-all-read")
    Call<NotificationDto.SimpleResponse> markAllNotificationsRead();

    @POST("api/notifications/{id}/read")
    Call<NotificationDto.SimpleResponse> markNotificationRead(@Path("id") String notificationId);

    // ════════════════════════════════════════════════════════════════════════
    // ADMIN
    // ════════════════════════════════════════════════════════════════════════

    @POST("api/admin/login")
    Call<AuthDto.AuthResponse> adminLogin(@Body AuthDto.LoginRequest request);

    @GET("api/admin/stats")
    Call<AdminDto.AdminStatsResponse> getAdminStats();

    @GET("api/admin/users")
    Call<AdminDto.UsersResponse> getAdminUsers(
            @Query("status") String status,
            @Query("q") String searchQuery
    );

    @GET("api/admin/users/{id}")
    Call<AdminDto.UserDetailResponse> getAdminUserDetail(@Path("id") String userId);

    @POST("api/admin/users/{id}/verify")
    Call<AdminDto.SimpleResponse> verifyUser(
            @Path("id") String userId,
            @Body AdminDto.VerifyUserRequest request
    );

    @POST("api/admin/users/{id}/role")
    Call<AdminDto.SimpleResponse> updateUserRole(
            @Path("id") String userId,
            @Body AdminDto.UpdateRoleRequest request
    );

    @GET("api/admin/sos-alerts")
    Call<AdminDto.SosAlertsResponse> getSosAlerts(@Query("status") String status);

    @POST("api/admin/sos-alerts/{id}/resolve")
    Call<AdminDto.SimpleResponse> resolveSosAlert(@Path("id") String alertId);

    @POST("api/admin/users/{id}/block")
    Call<AdminDto.SimpleResponse> blockUser(@Path("id") String userId);

    @POST("api/admin/users/{id}/unblock")
    Call<AdminDto.SimpleResponse> unblockUser(@Path("id") String userId);

    @GET("api/admin/rides")
    Call<RideDto.RidesListResponse> getAllRides(
            @Query("status") String status,
            @Query("page") int page
    );
}