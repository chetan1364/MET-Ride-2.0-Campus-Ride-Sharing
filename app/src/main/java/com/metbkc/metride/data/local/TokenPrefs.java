package com.metbkc.metride.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import com.metbkc.metride.BuildConfig;

import dagger.hilt.android.qualifiers.ApplicationContext;

import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Secure storage for auth tokens and user session data.
 * Uses EncryptedSharedPreferences backed by Android Keystore.
 */
@Singleton
public class TokenPrefs {

    private static final String PREFS_FILE = "met_ride_secure_prefs";

    // Session event constants
    public static final String SESSION_EVENT_LOGOUT          = "logout";
    public static final String SESSION_EVENT_TOKEN_REFRESHED = "token_refreshed";
    public static final String SESSION_EVENT_BLOCKED         = "blocked";
    public static final String SESSION_EVENT_VERIFY_REQUIRED = "verification_required";

    // Global session events bus
    private static final MutableLiveData<String> sessionEvents = new MutableLiveData<>();

    public static LiveData<String> getSessionEvents() {
        return sessionEvents;
    }

    public LiveData<String> getSessionEvent() {
        return sessionEvents;
    }

    public static void postEvent(String event) {
        sessionEvents.postValue(event);
    }

    public void postSessionEvent(String event) {
        sessionEvents.postValue(event);
    }

    // Keys
    private static final String KEY_ACCESS_TOKEN         = "access_token";
    private static final String KEY_REFRESH_TOKEN        = "refresh_token";
    private static final String KEY_USER_ID              = "user_id";
    private static final String KEY_USER_NAME            = "user_name";
    private static final String KEY_USER_EMAIL           = "user_email";
    private static final String KEY_USER_ROLE            = "user_role";
    private static final String KEY_IS_DARK_THEME        = "is_dark_theme";
    private static final String KEY_ACTIVE_RIDE_ID       = "active_ride_id";
    private static final String KEY_VERIFICATION_STATUS  = "verification_status";
    private static final String KEY_IS_BLOCKED           = "is_blocked";
    private static final String KEY_SERVER_TIME_OFFSET   = "server_time_offset";

    private final SharedPreferences prefs;

    @Inject
    public TokenPrefs(@ApplicationContext Context context) {
        SharedPreferences encrypted = null;
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            encrypted = EncryptedSharedPreferences.create(
                    context,
                    PREFS_FILE,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            // Fallback to plain prefs if encryption or Android Keystore throws any exception
            encrypted = context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE);
        }
        this.prefs = encrypted;
    }

    // Access Token
    public void saveAccessToken(String token) {
        prefs.edit().putString(KEY_ACCESS_TOKEN, token).commit();
    }

    public String getAccessToken() {
        return prefs.getString(KEY_ACCESS_TOKEN, null);
    }

    public boolean hasAccessToken() {
        String token = getAccessToken();
        return token != null && !token.isEmpty();
    }

    // Refresh Token
    public void saveRefreshToken(String token) {
        prefs.edit().putString(KEY_REFRESH_TOKEN, token).commit();
    }

    public String getRefreshToken() {
        return prefs.getString(KEY_REFRESH_TOKEN, null);
    }

    // User Session
    public void saveUserSession(String userId, String name, String email, String role) {
        saveUserSession(userId, name, email, role, "unverified", false);
    }

    public void saveUserSession(String userId, String name, String email, String role,
                                String verificationStatus, boolean isBlocked) {
        prefs.edit()
                .putString(KEY_USER_ID, userId)
                .putString(KEY_USER_NAME, name)
                .putString(KEY_USER_EMAIL, email)
                .putString(KEY_USER_ROLE, role)
                .putString(KEY_VERIFICATION_STATUS, verificationStatus)
                .putBoolean(KEY_IS_BLOCKED, isBlocked)
                .commit();
    }

    public String getUserId()    { return prefs.getString(KEY_USER_ID, null); }
    public String getUserName()  { return prefs.getString(KEY_USER_NAME, null); }
    public String getUserEmail() { return prefs.getString(KEY_USER_EMAIL, null); }
    public String getUserRole()  { return prefs.getString(KEY_USER_ROLE, "user"); }

    public void saveUserRole(String role) {
        prefs.edit().putString(KEY_USER_ROLE, role).commit();
    }

    public void saveVerificationStatus(String status) {
        prefs.edit().putString(KEY_VERIFICATION_STATUS, status).commit();
    }

    public String getVerificationStatus() {
        return prefs.getString(KEY_VERIFICATION_STATUS, "unverified");
    }

    public boolean isVerified() {
        return "verified".equalsIgnoreCase(getVerificationStatus());
    }

    public void saveBlocked(boolean isBlocked) {
        prefs.edit().putBoolean(KEY_IS_BLOCKED, isBlocked).apply();
    }

    public boolean isBlocked() {
        return prefs.getBoolean(KEY_IS_BLOCKED, false)
                || "blocked".equalsIgnoreCase(getVerificationStatus());
    }

    public boolean isAdmin() {
        String role = getUserRole();
        return "admin".equals(role) || "super_admin".equals(role);
    }

    public boolean isSuperAdmin() {
        return "super_admin".equals(getUserRole());
    }

    // Theme Preference
    public void setDarkTheme(boolean isDark) {
        prefs.edit().putBoolean(KEY_IS_DARK_THEME, isDark).apply();
    }

    public boolean isDarkTheme() {
        return prefs.getBoolean(KEY_IS_DARK_THEME, false);
    }

    // Active Ride
    public void saveActiveRideId(String rideId) {
        prefs.edit().putString(KEY_ACTIVE_RIDE_ID, rideId).apply();
    }

    public String getActiveRideId() {
        return prefs.getString(KEY_ACTIVE_RIDE_ID, null);
    }

    public void clearActiveRideId() {
        prefs.edit().remove(KEY_ACTIVE_RIDE_ID).apply();
    }

    // Server Time Offset
    public void setServerTimeOffset(long offsetMs) {
        prefs.edit().putLong(KEY_SERVER_TIME_OFFSET, offsetMs).apply();
    }

    public long getServerTimeOffset() {
        return prefs.getLong(KEY_SERVER_TIME_OFFSET, 0L);
    }

    // Base URL
    public String getBaseUrl() {
        return BuildConfig.BASE_URL;
    }

    // Full Clear (logout)
    public void clearAll() {
        prefs.edit()
                .remove(KEY_ACCESS_TOKEN)
                .remove(KEY_REFRESH_TOKEN)
                .remove(KEY_USER_ID)
                .remove(KEY_USER_NAME)
                .remove(KEY_USER_EMAIL)
                .remove(KEY_USER_ROLE)
                .remove(KEY_ACTIVE_RIDE_ID)
                .remove(KEY_VERIFICATION_STATUS)
                .remove(KEY_IS_BLOCKED)
                .apply();
    }
}
