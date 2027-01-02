package com.mrikso.anitube.app.comparator;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;

import com.mrikso.anitube.app.model.ProfileListStatus;

import java.util.Objects;

public class ProfileListStatusDiffCallback extends DiffUtil.ItemCallback<ProfileListStatus> {
    @Override
    public boolean areItemsTheSame(@NonNull ProfileListStatus oldItem, @NonNull ProfileListStatus newItem) {
        return Objects.equals(oldItem.getKey(), newItem.getKey());
    }

    @Override
    public boolean areContentsTheSame(@NonNull ProfileListStatus oldItem, @NonNull ProfileListStatus newItem) {
        return oldItem.equals(newItem);
    }
}
