package com.metbkc.metride.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.metbkc.metride.R;
import com.metbkc.metride.network.dto.AdminDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SosAlertAdapter extends RecyclerView.Adapter<SosAlertAdapter.VH> {

    public interface OnResolveListener {
        void onResolve(String alertId);
    }

    private final List<AdminDto.SosAlert> items = new ArrayList<>();
    private final OnResolveListener onResolveListener;

    public SosAlertAdapter(List<AdminDto.SosAlert> initialItems, OnResolveListener listener) {
        if (initialItems != null) {
            this.items.addAll(initialItems);
        }
        this.onResolveListener = listener;
    }

    public void setItems(List<AdminDto.SosAlert> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_sos_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        AdminDto.SosAlert alert = items.get(pos);

        h.tvUserName.setText(alert.userName != null ? alert.userName : "User (" + (alert.userId != null ? alert.userId : "Unknown") + ")");
        h.tvMessage.setText(alert.message != null && !alert.message.isEmpty() ? alert.message : "Emergency alert raised");
        h.tvCoordinates.setText(String.format(Locale.getDefault(), "%.4f° N, %.4f° E", alert.latitude, alert.longitude));
        h.tvTime.setText(alert.createdAt != null ? alert.createdAt : "Active");

        h.btnResolve.setOnClickListener(v -> {
            if (onResolveListener != null && alert.id != null) {
                onResolveListener.onResolve(alert.id);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvUserName, tvMessage, tvCoordinates, tvTime;
        MaterialButton btnResolve;

        VH(@NonNull View itemView) {
            super(itemView);
            tvUserName    = itemView.findViewById(R.id.tvSosUserName);
            tvMessage     = itemView.findViewById(R.id.tvSosMessage);
            tvCoordinates = itemView.findViewById(R.id.tvSosCoordinates);
            tvTime        = itemView.findViewById(R.id.tvSosTime);
            btnResolve    = itemView.findViewById(R.id.btnResolveSos);
        }
    }
}
