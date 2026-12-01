package com.metbkc.metride.ui.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.metbkc.metride.databinding.ItemRideHistoryBinding;
import com.metbkc.metride.network.dto.ProfileDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RideHistoryAdapter extends RecyclerView.Adapter<RideHistoryAdapter.HistoryViewHolder> {

    private final List<ProfileDto.RideHistoryItem> items = new ArrayList<>();

    public void setItems(List<ProfileDto.RideHistoryItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRideHistoryBinding binding = ItemRideHistoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new HistoryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        private final ItemRideHistoryBinding binding;

        HistoryViewHolder(ItemRideHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ProfileDto.RideHistoryItem item) {
            String role = item.role != null ? item.role : "Passenger";
            binding.tvHistoryRole.setText(role.substring(0, 1).toUpperCase() + role.substring(1));

            String origin = item.origin != null ? item.origin : "Origin";
            String dest = item.destination != null ? item.destination : "Destination";
            binding.tvHistoryRoute.setText(origin + " → " + dest);

            if (item.otherPartyName != null && !item.otherPartyName.isEmpty()) {
                binding.tvHistoryOtherParty.setText("with " + item.otherPartyName);
            } else {
                binding.tvHistoryOtherParty.setText("Campus Ride");
            }

            binding.tvHistoryFare.setText(item.fare > 0 ? String.format(Locale.getDefault(), "₹%.0f", item.fare) : "Free");

            if (item.completedAt != null && !item.completedAt.isEmpty()) {
                binding.tvHistoryDate.setText(item.completedAt.split("T")[0]);
            } else {
                binding.tvHistoryDate.setText("Completed");
            }
        }
    }
}
