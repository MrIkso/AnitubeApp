package com.mrikso.anitube.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;
import com.google.common.base.Strings;
import com.mrikso.anitube.app.comparator.FranchiseDiffCallback;
import com.mrikso.anitube.app.databinding.ItemFranchiseBinding;
import com.mrikso.anitube.app.model.FranchiseModel;
import com.mrikso.anitube.app.utils.ParserUtils;
import com.mrikso.anitube.app.utils.ViewUtils;

public class FranchisesAdapter extends ListAdapter<FranchiseModel, FranchisesAdapter.ViewHolder> {
    private final OnItemClickListener listener;

    public FranchisesAdapter(OnItemClickListener listener) {
        super(new FranchiseDiffCallback());
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        ItemFranchiseBinding binding = ItemFranchiseBinding.inflate(inflater, parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        FranchiseModel release = getItem(position);
        holder.bind(release);
    }

    protected class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemFranchiseBinding binding;

        public ViewHolder(@NonNull ItemFranchiseBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(FranchiseModel release) {
            binding.tvTitle.setText(release.getTitle());

            if (!Strings.isNullOrEmpty(release.getType())) {
                binding.typeLayout.setVisibility(View.VISIBLE);
                binding.tvType.setText(release.getType());
            } else {
                binding.typeLayout.setVisibility(View.GONE);
            }

            if (!Strings.isNullOrEmpty(release.getReleaseYear())) {
                binding.yearLayout.setVisibility(View.VISIBLE);
                binding.tvYear.setText(release.getReleaseYear());
            } else {
                binding.yearLayout.setVisibility(View.GONE);
            }

            String episodes = release.getEpisodes();
            String duration = release.getDuration();
            String episodesText = episodes != null ? episodes : "";
            if (!Strings.isNullOrEmpty(duration)) {
                if (!episodesText.isEmpty()) {
                    episodesText += " (" + duration + ")";
                } else {
                    episodesText = duration;
                }
            }

            if (!Strings.isNullOrEmpty(episodesText)) {
                binding.episodesLayout.setVisibility(View.VISIBLE);
                binding.tvEpisodes.setText(episodesText);
            } else {
                binding.episodesLayout.setVisibility(View.GONE);
            }

            ViewUtils.loadImage(binding.poster, ParserUtils.normalizeUrl(release.getPosterUrl()));

            if (release.isCurrent()) {
                binding.getRoot().setEnabled(false);
                binding.indicatorCurrent.setVisibility(View.VISIBLE);
                int primaryColor = MaterialColors.getColor(binding.getRoot(), androidx.appcompat.R.attr.colorPrimary, 0);
                binding.tvTitle.setTextColor(primaryColor);

            } else {
                binding.getRoot().setEnabled(true);
                binding.indicatorCurrent.setVisibility(View.GONE);
                int onSurfaceColor = MaterialColors.getColor(binding.getRoot(), com.google.android.material.R.attr.colorOnSurface, 0);
                binding.tvTitle.setTextColor(onSurfaceColor);
                if (listener != null) {
                    binding.getRoot().setOnClickListener(v -> listener.onReleaseItemSelected(release.getAnimeUrl()));
                }
            }
        }
    }

    public interface OnItemClickListener {
        void onReleaseItemSelected(String url);
    }
}
