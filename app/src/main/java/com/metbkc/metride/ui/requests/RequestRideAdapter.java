package com.metbkc.metride.ui.requests;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.metbkc.metride.R;
import com.metbkc.metride.databinding.ItemRequestPassengerBinding;
import com.metbkc.metride.databinding.ItemRequestRideBinding;
import com.metbkc.metride.network.dto.RideDto;
import com.metbkc.metride.util.TimeUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class RequestRideAdapter extends RecyclerView.Adapter<RequestRideAdapter.RideViewHolder> {

    public interface OnRideActionListener {
        void onRespondPassenger(String rideId, String passengerId, boolean accept);
        void onOpenRide(String rideId);
    }

    private final List<RideDto.RideData> rides = new ArrayList<>();
    private final String currentUserId;
    private final OnRideActionListener listener;

    // Track passenger IDs currently being responded to (to disable buttons)
    private final Set<String> pendingActionPassengerIds = new HashSet<>();

    public RequestRideAdapter(String currentUserId, OnRideActionListener listener) {
        this.currentUserId = currentUserId;
        this.listener = listener;
    }

    public void setRides(List<RideDto.RideData> newRides) {
        rides.clear();
        if (newRides != null) {
            rides.addAll(newRides);
        }
        notifyDataSetChanged();
    }

    public void setPassengerActionRunning(String passengerId, boolean running) {
        if (running) {
            pendingActionPassengerIds.add(passengerId);
        } else {
            pendingActionPassengerIds.remove(passengerId);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RideViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRequestRideBinding binding = ItemRequestRideBinding.inflate(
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
        private final ItemRequestRideBinding binding;

        RideViewHolder(ItemRequestRideBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(RideDto.RideData ride) {
            if (ride == null) return;
            Context ctx = itemView.getContext();

            boolean isDriver = currentUserId != null && currentUserId.equals(ride.driverId);

            // Origin & Destination
            binding.tvOrigin.setText(ride.origin != null ? ride.origin : "Campus");
            binding.tvDestination.setText(ride.destination != null ? ride.destination : "Campus");

            // Departs friendly time
            String friendlyDeparture = TimeUtils.formatIsoTime(ride.departureTime);
            binding.tvDepartsTime.setText(String.format("Departs %s", friendlyDeparture));

            // Status badge (e.g. Scheduled / In Progress)
            String rideStatus = ride.status != null ? ride.status : "scheduled";
            binding.tvRideStatusBadge.setText(capitalize(rideStatus));

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onOpenRide(ride.id);
                }
            });

            if (isDriver) {
                bindDriverCard(ride, ctx);
            } else {
                bindPassengerCard(ride, ctx, friendlyDeparture);
            }
        }

        private void bindDriverCard(RideDto.RideData ride, Context ctx) {
            binding.tvRoleBadge.setText("YOU ARE DRIVING");
            binding.tvRoleBadge.setBackgroundTintList(ContextCompat.getColorStateList(ctx, R.color.cherry_container));
            binding.tvRoleBadge.setTextColor(ContextCompat.getColor(ctx, R.color.cherry_primary));

            // Seats left & fare
            binding.tvSeatsAndFare.setText(String.format(Locale.getDefault(), "₹%.0f • %d seats left",
                    ride.fare, Math.max(0, ride.seatsAvailable)));

            binding.layoutDriverSection.setVisibility(View.VISIBLE);
            binding.layoutPassengerSection.setVisibility(View.GONE);

            // Populate passenger list
            binding.layoutPassengersContainer.removeAllViews();
            boolean hasAcceptedPassenger = false;

            if (ride.passengers != null && !ride.passengers.isEmpty()) {
                binding.tvNoPassengersYet.setVisibility(View.GONE);
                LayoutInflater inflater = LayoutInflater.from(ctx);

                for (int i = 0; i < ride.passengers.size(); i++) {
                    RideDto.PassengerData p = ride.passengers.get(i);
                    if (p == null) continue;

                    ItemRequestPassengerBinding pBinding = ItemRequestPassengerBinding.inflate(
                            inflater, binding.layoutPassengersContainer, false);

                    pBinding.tvPassengerName.setText(p.name != null ? p.name : "Passenger");
                    pBinding.tvSeatsRequested.setText(String.format(Locale.getDefault(),
                            "%d seat%s requested", p.seats, p.seats > 1 ? "s" : ""));

                    // Hide divider for last passenger
                    if (i == ride.passengers.size() - 1) {
                        pBinding.dividerPassenger.setVisibility(View.GONE);
                    } else {
                        pBinding.dividerPassenger.setVisibility(View.VISIBLE);
                    }

                    String reqStatus = p.requestStatus != null ? p.requestStatus.toLowerCase() : "pending";
                    boolean isActionRunning = pendingActionPassengerIds.contains(p.id);

                    if (isActionRunning) {
                        pBinding.progressBar.setVisibility(View.VISIBLE);
                        pBinding.layoutActionButtons.setVisibility(View.GONE);
                        pBinding.tvPassengerStatus.setVisibility(View.GONE);
                    } else if ("pending".equals(reqStatus)) {
                        pBinding.progressBar.setVisibility(View.GONE);
                        pBinding.layoutActionButtons.setVisibility(View.VISIBLE);
                        pBinding.tvPassengerStatus.setVisibility(View.GONE);

                        pBinding.btnAccept.setEnabled(true);
                        pBinding.btnDecline.setEnabled(true);

                        pBinding.btnAccept.setOnClickListener(v -> {
                            if (listener != null) {
                                listener.onRespondPassenger(ride.id, p.id, true);
                            }
                        });

                        pBinding.btnDecline.setOnClickListener(v -> {
                            if (listener != null) {
                                listener.onRespondPassenger(ride.id, p.id, false);
                            }
                        });
                    } else {
                        pBinding.progressBar.setVisibility(View.GONE);
                        pBinding.layoutActionButtons.setVisibility(View.GONE);
                        pBinding.tvPassengerStatus.setVisibility(View.VISIBLE);

                        if ("accepted".equals(reqStatus)) {
                            hasAcceptedPassenger = true;
                            pBinding.tvPassengerStatus.setText("Accepted ✓");
                            pBinding.tvPassengerStatus.setBackgroundTintList(ContextCompat.getColorStateList(ctx, R.color.chip_success_bg));
                            pBinding.tvPassengerStatus.setTextColor(ContextCompat.getColor(ctx, R.color.success_color));
                        } else if ("rejected".equals(reqStatus)) {
                            pBinding.tvPassengerStatus.setText("Declined");
                            pBinding.tvPassengerStatus.setBackgroundTintList(ContextCompat.getColorStateList(ctx, R.color.cherry_container));
                            pBinding.tvPassengerStatus.setTextColor(ContextCompat.getColor(ctx, R.color.cherry_primary));
                        } else {
                            pBinding.tvPassengerStatus.setText(capitalize(reqStatus));
                            pBinding.tvPassengerStatus.setBackgroundTintList(ContextCompat.getColorStateList(ctx, R.color.alabaster_background));
                            pBinding.tvPassengerStatus.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
                        }
                    }

                    binding.layoutPassengersContainer.addView(pBinding.getRoot());
                }
            } else {
                binding.tvNoPassengersYet.setVisibility(View.VISIBLE);
            }

            // Driver action button: visible if at least one passenger is accepted or ride is in_progress
            boolean isInProgress = "in_progress".equalsIgnoreCase(ride.status);
            if (isInProgress || hasAcceptedPassenger) {
                binding.btnDriverAction.setVisibility(View.VISIBLE);
                if (isInProgress) {
                    binding.btnDriverAction.setText("Open live ride");
                } else {
                    binding.btnDriverAction.setText("Open ride & enter OTP");
                }
                binding.btnDriverAction.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onOpenRide(ride.id);
                    }
                });
            } else {
                binding.btnDriverAction.setVisibility(View.GONE);
            }
        }

        private void bindPassengerCard(RideDto.RideData ride, Context ctx, String friendlyDeparture) {
            binding.tvRoleBadge.setText("YOUR REQUEST");
            binding.tvRoleBadge.setBackgroundTintList(ContextCompat.getColorStateList(ctx, R.color.alabaster_outline));
            binding.tvRoleBadge.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));

            String driverName = ride.driverName != null && !ride.driverName.isEmpty() ? ride.driverName : "Driver";
            binding.tvSeatsAndFare.setText(String.format(Locale.getDefault(), "Driver: %s • ₹%.0f", driverName, ride.fare));

            binding.layoutDriverSection.setVisibility(View.GONE);
            binding.layoutPassengerSection.setVisibility(View.VISIBLE);

            String reqStatus = ride.requestStatus != null ? ride.requestStatus.toLowerCase() : "pending";
            boolean isInProgress = "in_progress".equalsIgnoreCase(ride.status);

            if ("accepted".equals(reqStatus)) {
                String origin = ride.origin != null ? ride.origin : "pickup location";
                binding.tvPassengerStatusMsg.setText(String.format("Accepted! %s will pick you up at %s around %s.",
                        driverName, origin, friendlyDeparture));
                binding.tvPassengerStatusMsg.setTextColor(ContextCompat.getColor(ctx, R.color.success_color));

                // Show OTP highlighted card if otp is provided
                if (!TextUtils.isEmpty(ride.otp)) {
                    binding.cardOtpHighlight.setVisibility(View.VISIBLE);
                    binding.tvOtpValue.setText(formatOtp(ride.otp));
                } else {
                    binding.cardOtpHighlight.setVisibility(View.GONE);
                }

                // Show button to track live ride
                binding.btnPassengerAction.setVisibility(View.VISIBLE);
                binding.btnPassengerAction.setText(isInProgress ? "Track live ride" : "Open ride");
                binding.btnPassengerAction.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onOpenRide(ride.id);
                    }
                });

            } else if ("rejected".equals(reqStatus)) {
                binding.tvPassengerStatusMsg.setText(String.format("%s could not take you on this ride. Try another one.", driverName));
                binding.tvPassengerStatusMsg.setTextColor(ContextCompat.getColor(ctx, R.color.error_color));
                binding.cardOtpHighlight.setVisibility(View.GONE);
                binding.btnPassengerAction.setVisibility(View.GONE);

            } else { // pending
                binding.tvPassengerStatusMsg.setText(String.format("Request sent. Waiting for %s to accept.", driverName));
                binding.tvPassengerStatusMsg.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
                binding.cardOtpHighlight.setVisibility(View.GONE);
                binding.btnPassengerAction.setVisibility(View.GONE);
            }
        }

        private String formatOtp(String otp) {
            if (otp == null) return "";
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < otp.length(); i++) {
                if (i > 0) sb.append(" ");
                sb.append(otp.charAt(i));
            }
            return sb.toString();
        }

        private String capitalize(String str) {
            if (str == null || str.isEmpty()) return "";
            String replaced = str.replace('_', ' ');
            return replaced.substring(0, 1).toUpperCase(Locale.getDefault()) + replaced.substring(1);
        }
    }
}
