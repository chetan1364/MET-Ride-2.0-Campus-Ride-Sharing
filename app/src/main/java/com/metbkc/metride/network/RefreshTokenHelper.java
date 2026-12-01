package com.metbkc.metride.network;

import com.google.gson.Gson;
import com.metbkc.metride.network.dto.AuthDto;

import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Utility for making a synchronous token refresh call using a plain OkHttpClient
 * (avoids the deadlock of calling Retrofit from within an interceptor on the same
 * OkHttpClient instance).
 */
public class RefreshTokenHelper {

    private static final OkHttpClient PLAIN_CLIENT = new OkHttpClient();
    private static final Gson GSON = new Gson();
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    /**
     * Synchronously calls POST /api/auth/refresh and returns the parsed response,
     * or null on any network/parse error.
     */
    public static AuthDto.AuthResponse refresh(String baseUrl, String refreshToken) {
        AuthDto.RefreshTokenRequest body = new AuthDto.RefreshTokenRequest(refreshToken);
        String json = GSON.toJson(body);

        Request request = new Request.Builder()
                .url(baseUrl + "api/auth/refresh")
                .post(RequestBody.create(json, JSON))
                .build();

        try (Response response = PLAIN_CLIENT.newCall(request).execute()) {
            if (response.isSuccessful() && response.body() != null) {
                return GSON.fromJson(response.body().charStream(), AuthDto.AuthResponse.class);
            }
        } catch (IOException e) {
            // swallow — null return triggers logout
        }
        return null;
    }
}
