package com.mrikso.anitube.app.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.databinding.ItemSubscribeTeamRowBinding;
import com.mrikso.anitube.app.model.subscription.SubscribeTeamModel;
import com.mrikso.anitube.app.model.subscription.TeamSegment;

public class SubscribeTeamsAdapter extends ListAdapter<SubscribeTeamModel, SubscribeTeamsAdapter.ViewHolder> {

    public interface OnTeamSegmentSelectedListener {
        void onSegmentSelected(String teamName, String value);
    }

    private final OnTeamSegmentSelectedListener listener;

    public SubscribeTeamsAdapter(OnTeamSegmentSelectedListener listener) {
        super(new DiffUtil.ItemCallback<>() {
            @Override
            public boolean areItemsTheSame(@NonNull SubscribeTeamModel oldItem, @NonNull SubscribeTeamModel newItem) {
                return oldItem.getTeamName() != null && oldItem.getTeamName().equals(newItem.getTeamName());
            }

            @Override
            public boolean areContentsTheSame(@NonNull SubscribeTeamModel oldItem, @NonNull SubscribeTeamModel newItem) {
                return oldItem.equals(newItem);
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSubscribeTeamRowBinding binding = ItemSubscribeTeamRowBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemSubscribeTeamRowBinding binding;

        public ViewHolder(@NonNull ItemSubscribeTeamRowBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(SubscribeTeamModel model, OnTeamSegmentSelectedListener listener) {
            binding.tvTeamName.setText(model.getTeamName());
            binding.chipGroupSegments.removeAllViews();

            for (TeamSegment segment : model.getSegments()) {
                Chip chip = (Chip) LayoutInflater.from(binding.getRoot().getContext())
                        .inflate(R.layout.item_filter_chip, binding.chipGroupSegments, false);
                chip.setText(segment.getLabel());
                chip.setChecked(segment.isActive());
                chip.setCheckable(true);
                chip.setEnsureMinTouchTargetSize(false);

                chip.setOnClickListener(v -> {
                    for (int i = 0; i < binding.chipGroupSegments.getChildCount(); i++) {
                        Chip c = (Chip) binding.chipGroupSegments.getChildAt(i);
                        c.setChecked(false);
                    }
                    chip.setChecked(true);

                    for (TeamSegment s : model.getSegments()) {
                        s.setActive(s.getValue() != null && s.getValue().equals(segment.getValue()));
                    }

                    if (listener != null) {
                        listener.onSegmentSelected(model.getTeamName(), segment.getValue());
                    }
                });

                binding.chipGroupSegments.addView(chip);
            }
        }
    }
}
