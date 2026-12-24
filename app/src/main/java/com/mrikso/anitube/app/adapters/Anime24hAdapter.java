package com.mrikso.anitube.app.adapters;

import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.google.common.base.Objects;
import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.databinding.ItemSubheaderBinding;
import com.mrikso.anitube.app.databinding.ItemTodayAnimeBinding;
import com.mrikso.anitube.app.model.Anime24hItem;
import com.mrikso.anitube.app.model.TodayAnimeModel;
import com.mrikso.anitube.app.network.ApiClient;

public class Anime24hAdapter extends ListAdapter<Anime24hItem, RecyclerView.ViewHolder> {
    private OnItemClickListener listener;

    public Anime24hAdapter() {
        super(new DiffUtil.ItemCallback<Anime24hItem>() {
            @Override
            public boolean areItemsTheSame(@NonNull Anime24hItem oldItem, @NonNull Anime24hItem newItem) {
                if (oldItem.getType() != newItem.getType()) return false;
                if (oldItem.getType() == Anime24hItem.TYPE_HEADER) {
                    return Objects.equal(oldItem.getHeaderTitle(), newItem.getHeaderTitle());
                } else {
                    return oldItem.getAnimeModel().getAnimeId() == newItem.getAnimeModel().getAnimeId();
                }
            }

            @Override
            public boolean areContentsTheSame(@NonNull Anime24hItem oldItem, @NonNull Anime24hItem newItem) {
                return oldItem.equals(newItem);
            }
        });
    }

    @Override
    public int getItemViewType(int position) {
        return getItem(position).getType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == Anime24hItem.TYPE_HEADER) {
            ItemSubheaderBinding binding = ItemSubheaderBinding.inflate(inflater, parent, false);
            return new HeaderViewHolder(binding);
        } else {
            ItemTodayAnimeBinding binding = ItemTodayAnimeBinding.inflate(inflater, parent, false);
            return new TodayAnimeViewHolder(binding);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Anime24hItem item = getItem(position);
        if (holder instanceof HeaderViewHolder) {
            ((HeaderViewHolder) holder).bind(item.getHeaderTitle());
        } else if (holder instanceof TodayAnimeViewHolder) {
            ((TodayAnimeViewHolder) holder).bind(item.getAnimeModel());
        }
    }

    protected class HeaderViewHolder extends RecyclerView.ViewHolder {
        private final ItemSubheaderBinding binding;

        public HeaderViewHolder(@NonNull ItemSubheaderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(String title) {
            binding.subheaderTitle.setText(title);
        }
    }

    protected class TodayAnimeViewHolder extends RecyclerView.ViewHolder {
        private final ItemTodayAnimeBinding binding;

        public TodayAnimeViewHolder(@NonNull ItemTodayAnimeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(TodayAnimeModel model) {
            binding.title.setText(model.getTitle());
            binding.timeBadge.setText(String.format("Додано %s", model.getTime()));
            binding.dseria.setText(model.getDescriptionSeria());
            binding.episode.setText(model.getEpisode());

            if (!Strings.isNullOrEmpty(model.getType())) {
                binding.type.setVisibility(View.VISIBLE);
                binding.type.setText(model.getType());
            } else {
                binding.type.setVisibility(View.GONE);
            }

            Glide.with(binding.getRoot().getContext())
                    .load(ApiClient.BASE_URL + model.getPosterUrl())
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(
                                @Nullable GlideException e,
                                Object obj,
                                Target<Drawable> target,
                                boolean isFirstResource) {
                            binding.progressIndicator.setVisibility(View.GONE);
                            binding.poster.setImageDrawable(AppCompatResources.getDrawable(binding.getRoot().getContext(), R.drawable.ic_broken_image));
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(
                                Drawable resource,
                                Object obj,
                                Target<Drawable> target,
                                DataSource dataSource,
                                boolean isFirstResource) {
                            binding.progressIndicator.setVisibility(View.GONE);
                            return false;
                        }
                    })
                    .into(binding.poster);

            if (listener != null) {
                binding.getRoot().setOnClickListener(v -> listener.onReleaseItemSelected(model.getAnimeUrl()));
            }
        }
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public interface OnItemClickListener {
        void onReleaseItemSelected(String link);
    }
}
