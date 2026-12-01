package com.metbkc.metride.ui.admin;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.metbkc.metride.DriverMapActivity;
import com.metbkc.metride.R;
import com.metbkc.metride.network.dto.RideDto;

import java.util.List;
import java.util.Locale;

/**
 * Adapter for the admin rides list (all statuses).
 * Item layout: item_admin_ride_card.xml
 * Displays route preview, driver info, coordinates, and opens map.
 */
public class AdminRidesAdapter extends RecyclerView.Adapter<AdminRidesAdapter.VH> {

    private final List<RideDto.RideData> items;

    public AdminRidesAdapter(List<RideDto.RideData> items) {
        this.items = items;
    }

    public void setItems(List<RideDto.RideData> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_ride_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        RideDto.RideData ride = items.get(pos);
        h.tvRoute.setText((ride.origin != null ? ride.origin : "?")
                + " → " + (ride.destination != null ? ride.destination : "?"));
        h.tvStatus.setText(ride.status != null ? ride.status : "unknown");
        h.tvFare.setText(ride.fare > 0
                ? String.format(Locale.getDefault(), "₹%.0f", ride.fare) : "Free");
        int passengerCount = ride.passengers != null ? ride.passengers.size() : ride.seatsTaken;
        h.tvPassengers.setText(String.valueOf(passengerCount));

        h.tvDriver.setText("Driver: " + (ride.driverName != null ? ride.driverName : "MET Member"));
        h.tvTime.setText(ride.departureTime != null ? ride.departureTime : "Scheduled");

        h.tvPickupCoord.setText(String.format(Locale.getDefault(), "Pickup: %.4f, %.4f",
                ride.originLat != 0 ? ride.originLat : 20.0059,
                ride.originLng != 0 ? ride.originLng : 73.7898));
        h.tvDropCoord.setText(String.format(Locale.getDefault(), "Drop: %.4f, %.4f",
                ride.destinationLat != 0 ? ride.destinationLat : 20.0110,
                ride.destinationLng != 0 ? ride.destinationLng : 73.7950));

        h.btnViewMap.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), DriverMapActivity.class);
            intent.putExtra("READ_ONLY", true);
            intent.putExtra("PICKUP_LAT", ride.originLat != 0 ? ride.originLat : 20.0059);
            intent.putExtra("PICKUP_LNG", ride.originLng != 0 ? ride.originLng : 73.7898);
            intent.putExtra("DROP_LAT", ride.destinationLat != 0 ? ride.destinationLat : 20.0110);
            intent.putExtra("DROP_LNG", ride.destinationLng != 0 ? ride.destinationLng : 73.7950);
            intent.putExtra("PICKUP_NAME", ride.origin != null ? ride.origin : "Pickup");
            intent.putExtra("DROP_NAME", ride.destination != null ? ride.destination : "Drop-off");
            intent.putExtra("RIDE_ID", ride.id);
            v.getContext().startActivity(intent);
        });

        h.itemView.setOnClickListener(v -> {
            h.btnViewMap.performClick();
        });
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvRoute, tvStatus, tvFare, tvPassengers;
        TextView tvDriver, tvTime, tvPickupCoord, tvDropCoord;
        MaterialButton btnViewMap;

        VH(@NonNull View itemView) {
            super(itemView);
            tvRoute       = itemView.findViewById(R.id.tvAdminRideRoute);
            tvStatus      = itemView.findViewById(R.id.tvAdminRideStatus);
            tvFare        = itemView.findViewById(R.id.tvAdminRideFare);
            tvPassengers  = itemView.findViewById(R.id.tvAdminRidePassengers);
            tvDriver      = itemView.findViewById(R.id.tvAdminRideDriver);
            tvTime        = itemView.findViewById(R.id.tvAdminRideTime);
            tvPickupCoord = itemView.findViewById(R.id.tvAdminPickupCoord);
            tvDropCoord   = itemView.findViewById(R.id.tvAdminDropCoord);
            btnViewMap    = itemView.findViewById(R.id.btnAdminViewMap);
        }
    }
}
