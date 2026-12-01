package com.metbkc.metride.ui.requests;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.metbkc.metride.databinding.ItemNotificationBinding;
import com.metbkc.metride.network.dto.NotificationDto;
import com.metbkc.metride.util.TimeUtils;

import java.util.ArrayList;
import java.util.List;

public class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.NotificationViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClick(NotificationDto.NotificationItem item);
    }

    private final List<NotificationDto.NotificationItem> items = new ArrayList<>();
    private final OnNotificationClickListener listener;

    public NotificationsAdapter(OnNotificationClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<NotificationDto.NotificationItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemNotificationBinding binding = ItemNotificationBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new NotificationViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class NotificationViewHolder extends RecyclerView.ViewHolder {
        private final ItemNotificationBinding binding;

        NotificationViewHolder(ItemNotificationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(NotificationDto.NotificationItem item) {
            if (item == null) return;

            // Unread dot indicator
            binding.viewUnreadDot.setVisibility(item.read ? View.GONE : View.VISIBLE);

            // Title & body from server as given
            binding.tvNotificationTitle.setText(item.title != null ? item.title : "Ride Alert");
            binding.tvNotificationBody.setText(item.body != null ? item.body : "");

            // Relative time (e.g. "5 min ago")
            String friendlyTime = TimeUtils.getRelativeTime(item.createdAt);
            binding.tvNotificationTime.setText(friendlyTime);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onNotificationClick(item);
                }
            });
        }
    }
}
