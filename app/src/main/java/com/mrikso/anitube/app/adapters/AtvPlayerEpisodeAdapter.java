package com.mrikso.anitube.app.adapters;

import android.content.Context;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.databinding.ItemTvEpisodeBinding;
import com.mrikso.anitube.app.parser.video.model.EpisodeModel;
import com.mrikso.anitube.app.utils.ReadableTime;

public class AtvPlayerEpisodeAdapter extends ListAdapter<EpisodeModel, AtvPlayerEpisodeAdapter.EpisodeViewHolder> {

    public interface OnEpisodeClickListener {
        void onEpisodeClick(int position);
    }

    private final OnEpisodeClickListener listener;
    private int currentEpisodeNumber = 1; // 1-based

    private static final DiffUtil.ItemCallback<EpisodeModel> DIFF =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(@NonNull EpisodeModel oldItem,
                                               @NonNull EpisodeModel newItem) {
                    return oldItem.getEpisodeId() != null
                            ? oldItem.getEpisodeId().equals(newItem.getEpisodeId())
                            : oldItem.getEpisodeUrl().equals(newItem.getEpisodeUrl());
                }

                @Override
                public boolean areContentsTheSame(@NonNull EpisodeModel oldItem,
                                                  @NonNull EpisodeModel newItem) {
                    return oldItem.isWatched() == newItem.isWatched()
                            && oldItem.getTotalWatchTime() == newItem.getTotalWatchTime()
                            && oldItem.getTotalEpisodeTime() == newItem.getTotalEpisodeTime()
                            && oldItem.getName().equals(newItem.getName());
                }
            };

    public AtvPlayerEpisodeAdapter(OnEpisodeClickListener listener) {
        super(DIFF);
        this.listener = listener;
    }

    public void setCurrentEpisodeNumber(int episodeNumber) {
        if (this.currentEpisodeNumber == episodeNumber)
            return;
        int oldIndex = this.currentEpisodeNumber - 1;
        this.currentEpisodeNumber = episodeNumber;
        int newIndex = this.currentEpisodeNumber - 1;

        if (oldIndex >= 0 && oldIndex < getItemCount()) {
            notifyItemChanged(oldIndex);
        }
        if (newIndex >= 0 && newIndex < getItemCount() && newIndex != oldIndex) {
            notifyItemChanged(newIndex);
        }
    }

    @NonNull
    @Override
    public EpisodeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new EpisodeViewHolder(ItemTvEpisodeBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull EpisodeViewHolder holder, int position) {
        EpisodeModel episode = getItem(position);
        boolean selected = (position + 1) == currentEpisodeNumber;
        Context context = holder.itemView.getContext();

        holder.binding.tvEpisodeNumber.setText(context.getString(
                R.string.episode_number, position + 1));

        boolean isWatched = episode.isWatched();
        long watchTime = episode.getTotalWatchTime();
        long episodeTime = episode.getTotalEpisodeTime();

        if (isWatched) {
            holder.binding.tvEpisodeWatchedIcon.setVisibility(View.VISIBLE);
            holder.binding.tvEpisodeProgressBar.setVisibility(View.GONE);
            holder.binding.tvEpisodeProgressText.setVisibility(View.GONE);
        } else if (watchTime > 0) {
            holder.binding.tvEpisodeWatchedIcon.setVisibility(View.GONE);
            holder.binding.tvEpisodeProgressBar.setVisibility(View.VISIBLE);
            int progress = episodeTime > 0 ? (int) ((watchTime * 100) / episodeTime) : 0;
            holder.binding.tvEpisodeProgressBar.setProgress(Math.min(100, Math.max(0, progress)));
            holder.binding.tvEpisodeProgressText.setVisibility(View.VISIBLE);
            holder.binding.tvEpisodeProgressText.setText(ReadableTime.generateTime(watchTime));
        } else {
            holder.binding.tvEpisodeWatchedIcon.setVisibility(View.GONE);
            holder.binding.tvEpisodeProgressBar.setVisibility(View.GONE);
            holder.binding.tvEpisodeProgressText.setVisibility(View.GONE);
        }

        int bgColor = MaterialColors.getColor(
                holder.itemView,
                selected
                        ? com.google.android.material.R.attr.colorSecondaryContainer
                        : com.google.android.material.R.attr.colorSurfaceContainer);
        holder.binding.tvEpisodeCard.setCardBackgroundColor(bgColor);

        holder.binding.getRoot().setOnClickListener(v -> {
            (listener).onEpisodeClick(position);
        });

        // Dedicated focus indicator: a white stroke around the focused episode card.
        holder.binding.getRoot().setOnFocusChangeListener((v, hasFocus) ->
                updateEpisodeFocusStroke(holder, hasFocus, context));
        updateEpisodeFocusStroke(holder, holder.binding.getRoot().isFocused(), context);

        // Prevent horizontal focus escape beyond the first and last episode cards
        holder.binding.getRoot().setOnKeyListener((v, keyCode, event) -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return false;
            if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT && pos == 0) {
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && pos == getItemCount() - 1) {
                return true;
            }
            return false;
        });
    }

    private void updateEpisodeFocusStroke(@NonNull EpisodeViewHolder holder, boolean focused, @NonNull Context context) {
        int strokeWidth = focused ? Math.round(4 * context.getResources().getDisplayMetrics().density) : 0;
        holder.binding.tvEpisodeCard.setStrokeWidth(strokeWidth);
        if (focused) {
            int strokeColor = MaterialColors.getColor(
                    holder.itemView,
                    androidx.appcompat.R.attr.colorPrimary);
            holder.binding.tvEpisodeCard.setStrokeColor(strokeColor);
        }
    }

    public static final class EpisodeViewHolder extends RecyclerView.ViewHolder {
        final ItemTvEpisodeBinding binding;

        private EpisodeViewHolder(@NonNull ItemTvEpisodeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
