package com.mrikso.anitube.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.paging.PagingDataAdapter;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.databinding.ItemNotificationBinding;
import com.mrikso.anitube.app.model.NotificationModel;
import com.mrikso.anitube.app.utils.ParserUtils;
import com.mrikso.anitube.app.utils.ViewUtils;

public class NotificationsPagingAdapter extends PagingDataAdapter<NotificationModel, NotificationsPagingAdapter.ViewHolder> {

    public interface OnNotificationClickListener {
        void onItemClick(NotificationModel model);

        void onToggleReadClick(NotificationModel model);

        void onDeleteClick(NotificationModel model);
    }

    private final OnNotificationClickListener listener;

    public NotificationsPagingAdapter(OnNotificationClickListener listener) {
        super(new DiffUtil.ItemCallback<>() {
            @Override
            public boolean areItemsTheSame(@NonNull NotificationModel oldItem, @NonNull NotificationModel newItem) {
                return oldItem.getId() != null && oldItem.getId().equals(newItem.getId());
            }

            @Override
            public boolean areContentsTheSame(@NonNull NotificationModel oldItem, @NonNull NotificationModel newItem) {
                return oldItem.equals(newItem);
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemNotificationBinding binding = ItemNotificationBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemNotificationBinding binding;

        public ViewHolder(@NonNull ItemNotificationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(NotificationModel model, OnNotificationClickListener listener) {
            if (model == null)
                return;
            binding.tvTitle.setText(model.getTitle());
            binding.tvMessage.setText(model.getMessage());

            if (!Strings.isNullOrEmpty(model.getDate())) {
                binding.tvDate.setVisibility(View.VISIBLE);
                binding.tvDate.setText(model.getDate());
            } else {
                binding.tvDate.setVisibility(View.GONE);
            }

            updateReadStateUi(model.isRead());

            if (!Strings.isNullOrEmpty(model.getAvatarUrl())) {
                ViewUtils.loadImage(binding.ivAvatar, ParserUtils.normalizeUrl(model.getAvatarUrl()));
            } else {
                binding.ivAvatar.setImageResource(R.drawable.ic_bell);
            }

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(model);
                }
            });

            binding.btnToggleRead.setOnClickListener(v -> {
                model.setRead(!model.isRead());
                updateReadStateUi(model.isRead());
                if (listener != null) {
                    listener.onToggleReadClick(model);
                }
            });

            binding.btnDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteClick(model);
                }
            });
        }

        private void updateReadStateUi(boolean isRead) {
            binding.unreadDot.setVisibility(isRead ? View.GONE : View.VISIBLE);
            binding.btnToggleRead.setImageResource(isRead ? R.drawable.ic_undo : R.drawable.ic_done);
        }
    }
}
