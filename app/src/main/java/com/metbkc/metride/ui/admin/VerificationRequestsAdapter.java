package com.metbkc.metride.ui.admin;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.metbkc.metride.R;
import com.metbkc.metride.databinding.ItemVerificationRequestCompactBinding;
import com.metbkc.metride.network.dto.AdminDto;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class VerificationRequestsAdapter extends RecyclerView.Adapter<VerificationRequestsAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(AdminDto.AdminUser user);
    }

    private final List<AdminDto.AdminUser> items = new ArrayList<>();
    private final OnItemClickListener listener;

    public VerificationRequestsAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<AdminDto.AdminUser> newUsers) {
        items.clear();
        if (newUsers != null) {
            for (AdminDto.AdminUser u : newUsers) {
                if (u == null) continue;
                // Never list admin or super_admin accounts in the queue: filter them out client-side by role
                String role = u.role != null ? u.role.trim().toLowerCase() : "";
                if ("admin".equals(role) || "super_admin".equals(role)) {
                    continue;
                }
                items.add(u);
            }
        }
        notifyDataSetChanged();
    }

    public int getItemTotal() {
        return items.size();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemVerificationRequestCompactBinding binding = ItemVerificationRequestCompactBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemVerificationRequestCompactBinding binding;

        ViewHolder(ItemVerificationRequestCompactBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(AdminDto.AdminUser user) {
            Context context = itemView.getContext();

            // Name & Email
            String name = user.name != null && !user.name.trim().isEmpty() ? user.name.trim() : "Student";
            binding.tvRequestUserName.setText(name);
            binding.tvRequestUserEmail.setText(user.email != null ? user.email : "");

            // Initials avatar
            binding.tvAvatarInitials.setText(extractInitials(name));

            // Documents indicators: ID ✓/✗ Receipt ✓/✗
            boolean hasId = user.idCardUrl != null && !user.idCardUrl.trim().isEmpty();
            boolean hasReceipt = (user.feeReceiptUrl != null && !user.feeReceiptUrl.trim().isEmpty())
                    || (user.receiptUrl != null && !user.receiptUrl.trim().isEmpty());
            boolean noDocuments = !hasId && !hasReceipt;

            // Status chip styling
            boolean isBlocked = user.isBlocked || "blocked".equalsIgnoreCase(user.verificationStatus);
            String status = user.verificationStatus != null ? user.verificationStatus.trim().toLowerCase() : "unverified";

            if (isBlocked) {
                binding.tvRequestStatusChip.setText("Blocked");
                binding.tvRequestStatusChip.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.cherry_primary)));
                binding.tvRequestStatusChip.setTextColor(ContextCompat.getColor(context, R.color.white));
            } else if ("verified".equals(status)) {
                binding.tvRequestStatusChip.setText("Verified");
                binding.tvRequestStatusChip.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.success_color)));
                binding.tvRequestStatusChip.setTextColor(ContextCompat.getColor(context, R.color.white));
            } else if ("rejected".equals(status)) {
                binding.tvRequestStatusChip.setText("Rejected");
                binding.tvRequestStatusChip.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.cherry_primary)));
                binding.tvRequestStatusChip.setTextColor(ContextCompat.getColor(context, R.color.white));
            } else if (noDocuments) {
                binding.tvRequestStatusChip.setText("Unverified (no documents)");
                binding.tvRequestStatusChip.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.cherry_container)));
                binding.tvRequestStatusChip.setTextColor(ContextCompat.getColor(context, R.color.cherry_primary));
            } else if ("pending".equals(status) || "under_review".equals(status) || "needs_action".equals(status)) {
                binding.tvRequestStatusChip.setText("Pending");
                binding.tvRequestStatusChip.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.warning_color)));
                binding.tvRequestStatusChip.setTextColor(ContextCompat.getColor(context, R.color.white));
            } else {
                binding.tvRequestStatusChip.setText("Unverified");
                binding.tvRequestStatusChip.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.alabaster_outline)));
                binding.tvRequestStatusChip.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
            }

            if (hasId) {
                binding.tvDocIdStatus.setText("ID ✓");
                binding.tvDocIdStatus.setTextColor(ContextCompat.getColor(context, R.color.success_color));
            } else {
                binding.tvDocIdStatus.setText("ID ✗");
                binding.tvDocIdStatus.setTextColor(ContextCompat.getColor(context, R.color.cherry_primary));
            }

            if (hasReceipt) {
                binding.tvDocReceiptStatus.setText("Receipt ✓");
                binding.tvDocReceiptStatus.setTextColor(ContextCompat.getColor(context, R.color.success_color));
            } else {
                binding.tvDocReceiptStatus.setText("Receipt ✗");
                binding.tvDocReceiptStatus.setTextColor(ContextCompat.getColor(context, R.color.cherry_primary));
            }

            // Submitted date
            String dateStr = user.submittedAt != null ? user.submittedAt : user.createdAt;
            if (dateStr != null && !dateStr.trim().isEmpty()) {
                binding.tvRequestSubmittedDate.setText(formatDate(dateStr));
            } else {
                binding.tvRequestSubmittedDate.setText("Recently");
            }

            // Click listener
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(user);
                }
            });
        }

        private String extractInitials(String name) {
            if (name == null || name.trim().isEmpty()) return "ST";
            String[] parts = name.trim().split("\\s+");
            if (parts.length == 1) {
                return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
            }
            return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
        }

        private String formatDate(String rawDate) {
            try {
                // ISO 8601 parsing e.g. 2024-05-12T14:30:00Z
                SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
                Date date = isoFormat.parse(rawDate.length() >= 19 ? rawDate.substring(0, 19) : rawDate);
                if (date != null) {
                    SimpleDateFormat displayFormat = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
                    return displayFormat.format(date);
                }
            } catch (Exception ignored) {
            }
            if (rawDate.length() >= 10) {
                return rawDate.substring(0, 10);
            }
            return rawDate;
        }
    }
}
