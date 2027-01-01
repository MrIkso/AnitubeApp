package com.mrikso.anitube.app.adapters;

import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.model.AtvOptionItem;

import java.util.List;
import java.util.Objects;

public class TvPlayerOptionAdapter
        extends ListAdapter<AtvOptionItem, TvPlayerOptionAdapter.OptionViewHolder> {

    public interface OnOptionClickListener {
        void onOptionClick(@NonNull AtvOptionItem item, int position);
    }

    private static final DiffUtil.ItemCallback<AtvOptionItem> DIFF =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(@NonNull AtvOptionItem oldItem,
                                               @NonNull AtvOptionItem newItem) {
                    return Objects.equals(oldItem.value, newItem.value);
                }

                @Override
                public boolean areContentsTheSame(@NonNull AtvOptionItem oldItem,
                                                  @NonNull AtvOptionItem newItem) {
                    return Objects.equals(oldItem.label, newItem.label)
                            && oldItem.selected == newItem.selected;
                }
            };

    private final OnOptionClickListener listener;

    public TvPlayerOptionAdapter(OnOptionClickListener listener) {
        super(DIFF);
        this.listener = listener;
    }

    /**
     * Index of the currently selected option, or -1.
     */
    public int getSelectedIndex() {
        List<AtvOptionItem> list = getCurrentList();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).selected) {
                return i;
            }
        }
        return -1;
    }

    @NonNull
    @Override
    public OptionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        TextView view = (TextView) inflater.inflate(R.layout.item_tv_option_row, parent, false);
        return new OptionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OptionViewHolder holder, int position) {
        holder.bind(getItem(position), position, listener);
    }

    static final class OptionViewHolder extends RecyclerView.ViewHolder {
        private final TextView label;

        OptionViewHolder(@NonNull TextView view) {
            super(view);
            this.label = view;
        }

        void bind(@NonNull AtvOptionItem item, int position, OnOptionClickListener listener) {
            float density = label.getResources().getDisplayMetrics().density;
            label.setText(item.label);
            label.setSelected(item.selected);
            Typeface typeface = ResourcesCompat.getFont(label.getContext(),
                    item.selected ? R.font.roboto_bold : R.font.roboto_medium);
            label.setTypeface(typeface != null ? typeface : Typeface.DEFAULT);
            label.setOnClickListener(v -> listener.onOptionClick(item, position));

            if (item.selected) {
                Drawable check = AppCompatResources.getDrawable(label.getContext(), R.drawable.ic_done);
                if (check != null) {
                    check = check.mutate();
                    int size = Math.round(18 * density);
                    check.setBounds(0, 0, size, size);
                    check.setTint(label.isFocused() ? 0xDE000000 : 0xFFFFFFFF);
                    label.setCompoundDrawablePadding(Math.round(14 * density));
                    label.setCompoundDrawables(check, null, null, null);
                    // Darken the check while the row is focused (white background behind it).
                    final Drawable checkDrawable = check;
                    label.setOnFocusChangeListener((v, hasFocus) ->
                            checkDrawable.setTint(hasFocus ? 0xDE000000 : 0xFFFFFFFF));
                }
            } else {
                label.setCompoundDrawables(null, null, null, null);
                label.setOnFocusChangeListener(null);
            }
        }
    }
}
