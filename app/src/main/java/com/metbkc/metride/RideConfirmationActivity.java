package com.metbkc.metride;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;

public class RideConfirmationActivity extends AppCompatActivity {

    private TextView textDriverName;
    private TextView textVehicleNumber;
    private MaterialButton buttonCancelRide;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ride_confirmation);

        // Initialize Views
        textDriverName = findViewById(R.id.textDriverName);
        textVehicleNumber = findViewById(R.id.textVehicleNumber);
        buttonCancelRide = findViewById(R.id.buttonCancelRide);

        // Example: Set driver data (this would normally come from an Intent or API)
        textDriverName.setText("John Doe");
        textVehicleNumber.setText("MH-12-AB-1234 (White Swift)");

        // Set Cancel Button Listener
        buttonCancelRide.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(RideConfirmationActivity.this, "Ride Cancelled", Toast.LENGTH_SHORT).show();
                // TODO: Logic to notify server about cancellation
                finish(); // Close activity
            }
        });
    }
}