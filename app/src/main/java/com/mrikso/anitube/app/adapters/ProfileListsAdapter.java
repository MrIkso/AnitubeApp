package com.mrikso.anitube.app.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.comparator.ProfileListStatusDiffCallback;
import com.mrikso.anitube.app.databinding.ItemProfileListRowBinding;
import com.mrikso.anitube.app.model.ProfileListStatus;

public class ProfileListsAdapter extends ListAdapter<ProfileListStatus, ProfileListsAdapter.ViewHolder> {
    private final OnItemClickListener listener;

    public ProfileListsAdapter(OnItemClickListener listener) {
        super(new ProfileListStatusDiffCallback());
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemProfileListRowBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ProfileListStatus item = getItem(position);
        if (item != null) {
            holder.bind(item);
        }
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemProfileListRowBinding binding;

        ViewHolder(@NonNull ItemProfileListRowBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ProfileListStatus model) {
            Context context = binding.getRoot().getContext();
            Drawable dotBackground = binding.dot.getBackground();
            if (dotBackground != null) {
                dotBackground.mutate();
            }
            binding.dot.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(context, colorFor(model.getKey()))));

            String title = model.getTitle();
            if (Strings.isNullOrEmpty(title)) {
                title = context.getString(titleFor(model.getKey()));
            }
            binding.title.setText(title);
            binding.count.setText(String.valueOf(model.getCount()));
            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(model);
                }
            });
        }
    }

    @ColorRes
    public static int colorFor(String key) {
        if (key == null) {
            return R.color.profile_status_watch;
        }
        switch (key) {
            case ProfileListStatus.TYPE_WILL:
                return R.color.profile_status_will;
            case ProfileListStatus.TYPE_SEEN:
                return R.color.profile_status_seen;
            case ProfileListStatus.TYPE_PONED:
                return R.color.profile_status_poned;
            case ProfileListStatus.TYPE_ABAND:
                return R.color.profile_status_aband;
            case ProfileListStatus.TYPE_WATCH:
            default:
                return R.color.profile_status_watch;
        }
    }

    @StringRes
    private static int titleFor(String key) {
        if (key == null) {
            return R.string.anime_status_watch;
        }
        switch (key) {
            case ProfileListStatus.TYPE_WILL:
                return R.string.anime_status_will;
            case ProfileListStatus.TYPE_SEEN:
                return R.string.anime_status_seen;
            case ProfileListStatus.TYPE_PONED:
                return R.string.anime_status_poned;
            case ProfileListStatus.TYPE_ABAND:
                return R.string.anime_status_adand;
            case ProfileListStatus.TYPE_WATCH:
            default:
                return R.string.anime_status_watch;
        }
    }

    public interface OnItemClickListener {
        void onItemClick(ProfileListStatus item);
    }
}
