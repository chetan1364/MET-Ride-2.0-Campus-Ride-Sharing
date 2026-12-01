package com.metbkc.metride.ui.admin;

import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.metbkc.metride.R;
import com.metbkc.metride.network.dto.AdminDto;

import java.util.List;

/**
 * Adapter for the admin verification queue.
 * Displays user cards with:
 * - Name, email, verification status chip
 * - ID card thumbnail & Fee receipt thumbnail (Glide, signed URLs loaded directly without base URL prefix)
 * - Tapping thumbnail triggers full-screen zoomable viewer
 * - If image fails to load (expired link), triggers refetch
 * - Approve & Reject buttons; shows Unblock when is_blocked
 */
public class AdminVerificationAdapter
        extends RecyclerView.Adapter<AdminVerificationAdapter.VH> {

    public interface OnApprove              { void onClick(AdminDto.AdminUser user); }
    public interface OnReject               { void onClick(AdminDto.AdminUser user); }
    public interface OnBlock                { void onClick(AdminDto.AdminUser user); }
    public interface OnUnblock              { void onClick(AdminDto.AdminUser user); }
    public interface OnPreviewDoc           { void onPreview(String url, String title); }
    public interface OnImageExpiredListener { void onImageExpired(); }

    private final List<AdminDto.AdminUser> items;
    private final OnApprove onApprove;
    private final OnReject  onReject;
    private final OnBlock   onBlock;
    private final OnUnblock onUnblock;
    private final OnPreviewDoc onPreviewDoc;
    private OnImageExpiredListener onImageExpiredListener;

    public AdminVerificationAdapter(List<AdminDto.AdminUser> items,
                                    OnApprove onApprove,
                                    OnReject  onReject,
                                    OnBlock   onBlock,
                                    OnUnblock onUnblock,
                                    OnPreviewDoc onPreviewDoc) {
        this.items        = items;
        this.onApprove    = onApprove;
        this.onReject     = onReject;
        this.onBlock      = onBlock;
        this.onUnblock    = onUnblock;
        this.onPreviewDoc = onPreviewDoc;
    }

    public void setOnImageExpiredListener(OnImageExpiredListener listener) {
        this.onImageExpiredListener = listener;
    }

    public void setItems(List<AdminDto.AdminUser> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_verification_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        AdminDto.AdminUser user = items.get(pos);
        h.tvName.setText(user.name != null ? user.name : "Unknown");
        h.tvEmail.setText(user.email != null ? user.email : "");

        // Status chip
        String status = user.verificationStatus != null
                ? user.verificationStatus : (user.isVerified ? "verified" : "unverified");
        h.tvStatus.setText(status);

        if ("verified".equalsIgnoreCase(status)) {
            h.tvStatus.setChipBackgroundColorResource(R.color.success_green_light);
            h.tvStatus.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.success_green));
        } else if ("rejected".equalsIgnoreCase(status)) {
            h.tvStatus.setChipBackgroundColorResource(R.color.danger_red_light);
            h.tvStatus.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.danger_red));
        } else if ("blocked".equalsIgnoreCase(status) || user.isBlocked) {
            h.tvStatus.setChipBackgroundColorResource(R.color.danger_red_light);
            h.tvStatus.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.danger_red));
        } else if ("pending".equalsIgnoreCase(status)) {
            h.tvStatus.setChipBackgroundColorResource(R.color.warning_amber_light);
            h.tvStatus.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.warning_amber));
        } else {
            h.tvStatus.setChipBackgroundColorResource(R.color.light_elevated);
            h.tvStatus.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.light_text_secondary));
        }

        // ID Card thumbnail
        String idUrl = user.idCardUrl;
        if (idUrl != null && !idUrl.trim().isEmpty()) {
            h.tvIdPlaceholder.setVisibility(View.GONE);
            h.ivIdThumb.setVisibility(View.VISIBLE);
            Glide.with(h.itemView.getContext())
                    .load(idUrl)
                    .centerCrop()
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                            h.tvIdPlaceholder.setVisibility(View.VISIBLE);
                            if (onImageExpiredListener != null) {
                                onImageExpiredListener.onImageExpired();
                            }
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                            h.tvIdPlaceholder.setVisibility(View.GONE);
                            return false;
                        }
                    })
                    .into(h.ivIdThumb);

            View.OnClickListener openId = v -> {
                if (onPreviewDoc != null) {
                    onPreviewDoc.onPreview(idUrl, "College ID — " + (user.name != null ? user.name : "Student"));
                }
            };
            h.ivIdThumb.setOnClickListener(openId);
            h.cardIdThumb.setOnClickListener(openId);
        } else {
            h.ivIdThumb.setImageDrawable(null);
            h.tvIdPlaceholder.setVisibility(View.VISIBLE);
            h.ivIdThumb.setOnClickListener(null);
            h.cardIdThumb.setOnClickListener(null);
        }

        // Fee Receipt thumbnail
        String receiptUrl = user.getFeeReceiptUrl();
        if (receiptUrl != null && !receiptUrl.trim().isEmpty()) {
            h.tvReceiptPlaceholder.setVisibility(View.GONE);
            h.ivReceiptThumb.setVisibility(View.VISIBLE);
            Glide.with(h.itemView.getContext())
                    .load(receiptUrl)
                    .centerCrop()
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                            h.tvReceiptPlaceholder.setVisibility(View.VISIBLE);
                            if (onImageExpiredListener != null) {
                                onImageExpiredListener.onImageExpired();
                            }
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                            h.tvReceiptPlaceholder.setVisibility(View.GONE);
                            return false;
                        }
                    })
                    .into(h.ivReceiptThumb);

            View.OnClickListener openReceipt = v -> {
                if (onPreviewDoc != null) {
                    onPreviewDoc.onPreview(receiptUrl, "Fee Receipt — " + (user.name != null ? user.name : "Student"));
                }
            };
            h.ivReceiptThumb.setOnClickListener(openReceipt);
            h.cardReceiptThumb.setOnClickListener(openReceipt);
        } else {
            h.ivReceiptThumb.setImageDrawable(null);
            h.tvReceiptPlaceholder.setVisibility(View.VISIBLE);
            h.ivReceiptThumb.setOnClickListener(null);
            h.cardReceiptThumb.setOnClickListener(null);
        }

        // Action buttons
        boolean isBlocked = user.isBlocked || "blocked".equalsIgnoreCase(user.verificationStatus);
        if (isBlocked) {
            h.btnBlock.setVisibility(View.VISIBLE);
            h.btnBlock.setText("Unblock");
            h.btnBlock.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.success_green));
            h.btnBlock.setOnClickListener(v -> {
                if (onUnblock != null) onUnblock.onClick(user);
            });
            h.btnApprove.setVisibility(View.GONE);
            h.btnReject.setVisibility(View.GONE);
        } else {
            h.btnBlock.setVisibility(View.GONE);
            h.btnApprove.setVisibility(View.VISIBLE);
            h.btnReject.setVisibility(View.VISIBLE);
            h.btnApprove.setOnClickListener(v -> onApprove.onClick(user));
            h.btnReject.setOnClickListener(v -> onReject.onClick(user));
        }
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName, tvEmail, tvIdPlaceholder, tvReceiptPlaceholder;
        Chip tvStatus;
        ImageView ivIdThumb, ivReceiptThumb;
        MaterialCardView cardIdThumb, cardReceiptThumb;
        MaterialButton btnApprove, btnReject, btnBlock;

        VH(@NonNull View itemView) {
            super(itemView);
            tvName               = itemView.findViewById(R.id.tvAdminUserName);
            tvEmail              = itemView.findViewById(R.id.tvAdminUserEmail);
            tvStatus             = itemView.findViewById(R.id.tvAdminUserStatus);
            ivIdThumb            = itemView.findViewById(R.id.ivAdminIdThumb);
            ivReceiptThumb       = itemView.findViewById(R.id.ivAdminReceiptThumb);
            cardIdThumb          = itemView.findViewById(R.id.cardAdminIdThumb);
            cardReceiptThumb     = itemView.findViewById(R.id.cardAdminReceiptThumb);
            tvIdPlaceholder      = itemView.findViewById(R.id.tvAdminIdPlaceholder);
            tvReceiptPlaceholder = itemView.findViewById(R.id.tvAdminReceiptPlaceholder);
            btnApprove           = itemView.findViewById(R.id.btnAdminApprove);
            btnReject            = itemView.findViewById(R.id.btnAdminReject);
            btnBlock             = itemView.findViewById(R.id.btnAdminBlock);
        }
    }
}
