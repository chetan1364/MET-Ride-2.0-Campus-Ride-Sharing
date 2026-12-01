package com.metbkc.metride;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.view.View;
import android.content.Intent;
import com.google.android.material.card.MaterialCardView;

public class DashboardActivity extends AppCompatActivity {

    private MaterialCardView cardFindRide;
    private MaterialCardView cardOfferRide;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        // Initialize UI components
        cardFindRide = findViewById(R.id.cardFindRide);
        cardOfferRide = findViewById(R.id.cardOfferRide);

        // Navigate to Passenger Mode
        cardFindRide.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DashboardActivity.this, PassengerMapActivity.class);
                startActivity(intent);
            }
        });

        // Navigate to Driver Mode
        cardOfferRide.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DashboardActivity.this, DriverMapActivity.class);
                startActivity(intent);
            }
        });
    }
}