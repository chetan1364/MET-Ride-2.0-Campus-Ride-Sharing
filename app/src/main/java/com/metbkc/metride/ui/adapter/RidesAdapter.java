package com.metbkc.metride.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.metbkc.metride.R;
import com.metbkc.metride.databinding.ItemRideCardBinding;
import com.metbkc.metride.network.dto.RideDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RidesAdapter extends RecyclerView.Adapter<RidesAdapter.RideViewHolder> {

    public interface OnRideClickListener {
        void onRideClick(RideDto.RideData ride);
    }

    private final List<RideDto.RideData> rides = new ArrayList<>();
    private final OnRideClickListener listener;

    public RidesAdapter(OnRideClickListener listener) {
        this.listener = listener;
    }

    public void setRides(List<RideDto.RideData> newRides) {
        rides.clear();
        if (newRides != null) {
            rides.addAll(newRides);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RideViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRideCardBinding binding = ItemRideCardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new RideViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull RideViewHolder holder, int position) {
        holder.bind(rides.get(position));
    }

    @Override
    public int getItemCount() {
        return rides.size();
    }

    class RideViewHolder extends RecyclerView.ViewHolder {
        private final ItemRideCardBinding binding;

        RideViewHolder(ItemRideCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(RideDto.RideData ride) {
            binding.tvDriverName.setText(ride.driverName != null ? ride.driverName : "Campus Driver");
            binding.tvDriverRating.setText(String.format(Locale.getDefault(), "%.1f", ride.driverRating > 0 ? ride.driverRating : 5.0));
            binding.tvFare.setText(ride.fare > 0 ? String.format(Locale.getDefault(), "₹%.0f", ride.fare) : "Free");
            binding.tvOrigin.setText(ride.origin != null ? ride.origin : "Campus Origin");
            binding.tvDestination.setText(ride.destination != null ? ride.destination : "Campus Destination");

            if (ride.departureTime != null && !ride.departureTime.isEmpty()) {
                binding.tvDepartureTime.setText(ride.departureTime);
            } else {
                binding.tvDepartureTime.setText("Flexible Departure");
            }

            int available = ride.seatsAvailable - ride.seatsTaken;
            binding.tvSeatsAvailable.setText(available > 0 ? available + " seats left" : "Full");

            String status = ride.status != null ? ride.status : "scheduled";
            binding.tvStatusBadge.setText(status.substring(0, 1).toUpperCase() + status.substring(1));

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onRideClick(ride);
                }
            });
        }
    }
}
