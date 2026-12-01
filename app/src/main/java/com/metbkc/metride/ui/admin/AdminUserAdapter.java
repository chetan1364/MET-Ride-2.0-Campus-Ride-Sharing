package com.metbkc.metride.ui.admin;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.metbkc.metride.databinding.ItemAdminUserBinding;
import com.metbkc.metride.network.dto.AdminDto;

import java.util.ArrayList;
import java.util.List;

public class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.UserViewHolder> {

    public interface UserActionListener {
        void onApprove(AdminDto.AdminUser user);
        void onReject(AdminDto.AdminUser user);
    }

    private final List<AdminDto.AdminUser> users = new ArrayList<>();
    private final UserActionListener listener;

    public AdminUserAdapter(UserActionListener listener) {
        this.listener = listener;
    }

    public void setUsers(List<AdminDto.AdminUser> newUsers) {
        users.clear();
        if (newUsers != null) {
            users.addAll(newUsers);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAdminUserBinding binding = ItemAdminUserBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new UserViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        holder.bind(users.get(position));
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    class UserViewHolder extends RecyclerView.ViewHolder {
        private final ItemAdminUserBinding binding;

        UserViewHolder(ItemAdminUserBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(AdminDto.AdminUser user) {
            binding.tvAdminUserName.setText(user.name != null ? user.name : "Student Member");
            binding.tvAdminUserEmail.setText(user.email != null ? user.email : "MET Email");
            binding.tvAdminUserDept.setText("Dept: " + (user.department != null ? user.department : "MET BKC"));

            itemView.setOnClickListener(v -> {
                android.content.Intent intent = new android.content.Intent(v.getContext(), VerificationDetailActivity.class);
                intent.putExtra(VerificationDetailActivity.EXTRA_USER, user);
                v.getContext().startActivity(intent);
            });

            binding.btnApproveUser.setOnClickListener(v -> {
                if (listener != null) listener.onApprove(user);
            });

            binding.btnRejectUser.setOnClickListener(v -> {
                if (listener != null) listener.onReject(user);
            });
        }
    }
}
