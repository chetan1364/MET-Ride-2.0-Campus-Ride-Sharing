package com.metbkc.metride.network;

import android.util.Log;

import com.metbkc.metride.data.local.TokenPrefs;
import com.metbkc.metride.network.dto.AuthDto;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * OkHttp interceptor that:
 *  1. Attaches "Authorization: Bearer <accessToken>" to every request.
 *  2. On 401, attempts a token refresh (once) using the stored refresh token.
 *  3. On refresh failure, clears tokens and posts SESSION_EVENT_LOGOUT.
 *  4. On 403 with error="account_blocked"    -> posts SESSION_EVENT_BLOCKED.
 *  5. On 403 with error="verification_required" -> posts SESSION_EVENT_VERIFY_REQUIRED.
 */
public class AuthInterceptor implements Interceptor {

    private static final String TAG = "AuthInterceptor";

    private final TokenPrefs tokenPrefs;

    public AuthInterceptor(TokenPrefs tokenPrefs) {
        this.tokenPrefs = tokenPrefs;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        String accessToken = tokenPrefs.getAccessToken();

        Request originalRequest = chain.request();
        Request.Builder requestBuilder = originalRequest.newBuilder();

        if (accessToken != null && !accessToken.isEmpty()) {
            requestBuilder.header("Authorization", "Bearer " + accessToken);
        }

        Response response = chain.proceed(requestBuilder.build());

        // Sync server clock offset from HTTP Date header
        try {
            java.util.Date serverDate = response.headers().getDate("Date");
            if (serverDate != null) {
                tokenPrefs.setServerTimeOffset(serverDate.getTime() - System.currentTimeMillis());
            }
        } catch (Exception ignored) {}

        // Handle 401 — attempt token refresh once, then retry
        if (response.code() == 401) {
            String refreshToken = tokenPrefs.getRefreshToken();
            if (refreshToken == null || refreshToken.isEmpty()) {
                Log.w(TAG, "No refresh token — forcing logout");
                tokenPrefs.clearAll();
                tokenPrefs.postSessionEvent(TokenPrefs.SESSION_EVENT_LOGOUT);
                return response;
            }

            AuthDto.AuthResponse refreshResult = RefreshTokenHelper.refresh(
                    tokenPrefs.getBaseUrl(), refreshToken);

            if (refreshResult != null && refreshResult.success
                    && refreshResult.accessToken != null) {
                response.close();
                tokenPrefs.saveAccessToken(refreshResult.accessToken);
                if (refreshResult.refreshToken != null) {
                    tokenPrefs.saveRefreshToken(refreshResult.refreshToken);
                }
                // Notify SocketIOManager to reconnect with fresh token
                tokenPrefs.postSessionEvent(TokenPrefs.SESSION_EVENT_TOKEN_REFRESHED);

                Request retryRequest = originalRequest.newBuilder()
                        .header("Authorization", "Bearer " + refreshResult.accessToken)
                        .build();
                return chain.proceed(retryRequest);
            } else {
                Log.w(TAG, "Token refresh failed — clearing session");
                tokenPrefs.clearAll();
                tokenPrefs.postSessionEvent(TokenPrefs.SESSION_EVENT_LOGOUT);
                return response;
            }
        }

        // Handle 403 — parse body for special error codes
        if (response.code() == 403) {
            ResponseBody peeked = response.peekBody(4096);
            if (peeked != null) {
                try {
                    String bodyStr = peeked.string();
                    JSONObject json = new JSONObject(bodyStr);
                    String error = json.optString("error", "");
                    String message = json.optString("message", "");
                    if ("account_blocked".equalsIgnoreCase(error)
                            || "account_blocked".equalsIgnoreCase(message)
                            || bodyStr.toLowerCase().contains("account_blocked")
                            || bodyStr.toLowerCase().contains("blocked")) {
                        Log.w(TAG, "403 account_blocked detected");
                        tokenPrefs.saveBlocked(true);
                        tokenPrefs.postSessionEvent(TokenPrefs.SESSION_EVENT_BLOCKED);
                    } else if ("verification_required".equalsIgnoreCase(error)) {
                        Log.w(TAG, "403 verification_required");
                        tokenPrefs.postSessionEvent(TokenPrefs.SESSION_EVENT_VERIFY_REQUIRED);
                    }
                } catch (Exception e) {
                    Log.d(TAG, "Could not parse 403 body: " + e.getMessage());
                }
            }
        }

        return response;
    }
}
