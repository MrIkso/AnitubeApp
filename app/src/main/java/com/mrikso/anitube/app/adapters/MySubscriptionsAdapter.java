package com.mrikso.anitube.app.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.databinding.ItemSubscriptionRowBinding;
import com.mrikso.anitube.app.model.subscription.SubscriptionBadge;
import com.mrikso.anitube.app.model.subscription.SubscriptionModel;
import com.mrikso.anitube.app.utils.ParserUtils;
import com.mrikso.anitube.app.utils.ViewUtils;

public class MySubscriptionsAdapter extends ListAdapter<SubscriptionModel, MySubscriptionsAdapter.ViewHolder> {

    public interface OnSubscriptionClickListener {
        void onItemClick(SubscriptionModel model);

        void onBadgeUnsubscribe(SubscriptionModel model, SubscriptionBadge badge);
    }

    private final OnSubscriptionClickListener listener;

    public MySubscriptionsAdapter(OnSubscriptionClickListener listener) {
        super(new DiffUtil.ItemCallback<>() {
            @Override
            public boolean areItemsTheSame(@NonNull SubscriptionModel oldItem, @NonNull SubscriptionModel newItem) {
                return oldItem.getNewsId() == newItem.getNewsId();
            }

            @Override
            public boolean areContentsTheSame(@NonNull SubscriptionModel oldItem, @NonNull SubscriptionModel newItem) {
                return oldItem.equals(newItem);
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSubscriptionRowBinding binding = ItemSubscriptionRowBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemSubscriptionRowBinding binding;

        public ViewHolder(@NonNull ItemSubscriptionRowBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(SubscriptionModel model, OnSubscriptionClickListener listener) {
            binding.tvTitle.setText(model.getTitle());

            if (!Strings.isNullOrEmpty(model.getPosterUrl())) {
                ViewUtils.loadImage(binding.ivPoster, ParserUtils.normalizeUrl(model.getPosterUrl()));
            } else {
                binding.ivPoster.setImageResource(R.drawable.image_hello);
            }

            binding.chipGroupBadges.removeAllViews();
            if (model.getBadges() != null) {
                for (SubscriptionBadge badge : model.getBadges()) {
                    Chip chip = (Chip) LayoutInflater.from(binding.getRoot().getContext())
                            .inflate(R.layout.item_filter_chip, binding.chipGroupBadges, false);
                    chip.setText(badge.getLabel());
                    chip.setCloseIconVisible(true);
                    chip.setCheckable(false);
                    chip.setEnsureMinTouchTargetSize(false);
                    chip.setOnCloseIconClickListener(v -> {
                        if (listener != null) {
                            listener.onBadgeUnsubscribe(model, badge);
                        }
                    });
                    binding.chipGroupBadges.addView(chip);
                }
            }

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(model);
                }
            });
        }
    }
}
