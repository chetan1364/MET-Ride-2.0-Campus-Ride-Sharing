package com.metbkc.metride.network;

import com.metbkc.metride.BuildConfig;
import com.metbkc.metride.data.local.TokenPrefs;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.util.concurrent.TimeUnit;

/**
 * Provides a configured {@link Retrofit} instance and the {@link MetRideApi}.
 * In production code, the Hilt module ({@link com.metbkc.metride.di.NetworkModule})
 * manages the singleton lifecycle. This class is kept as a static fallback for
 * contexts without DI (e.g. the auth interceptor's refresh helper).
 */
public class RetrofitClient {

    private static Retrofit retrofit = null;

    /**
     * Returns the singleton Retrofit instance configured with:
     * - JWT auth interceptor
     * - OkHttp logging (debug builds only)
     * - 15s connect/read timeouts
     */
    public static Retrofit getRetrofit(TokenPrefs tokenPrefs) {
        if (retrofit == null) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(BuildConfig.DEBUG
                    ? HttpLoggingInterceptor.Level.BODY
                    : HttpLoggingInterceptor.Level.NONE);

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(new AuthInterceptor(tokenPrefs))
                    .addInterceptor(logging)
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .writeTimeout(15, TimeUnit.SECONDS)
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(BuildConfig.BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    public static MetRideApi getApi(TokenPrefs tokenPrefs) {
        return getRetrofit(tokenPrefs).create(MetRideApi.class);
    }
}