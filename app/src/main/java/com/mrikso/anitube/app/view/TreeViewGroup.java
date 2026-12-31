package com.mrikso.anitube.app.view;

import android.annotation.TargetApi;
import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.util.Log;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;

import androidx.core.util.Pair;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.color.MaterialColors;
import com.mrikso.anitube.app.databinding.ItemChipGroupBinding;
import com.mrikso.anitube.app.parser.video.model.PlayerModel;
import com.mrikso.anitube.app.utils.ListUtils;
import com.mrikso.treeview.TreeItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TreeViewGroup extends LinearLayout {
    protected TreeItem<PlayerModel> model;
    protected Map<String, Pair<Integer, Integer>> chipGroups = new HashMap<>();
    private LayoutInflater inflater;
    private OnTreeItemClickListener<PlayerModel> clickListener;
    private OnTreeRestoreListener restoreListener;

    public TreeViewGroup(Context context) {
        super(context);
        init();
    }

    public TreeViewGroup(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public TreeViewGroup(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    public TreeViewGroup(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    private void init() {
        inflater = LayoutInflater.from(getContext());
        setOrientation(VERTICAL);
        setSaveEnabled(true);
    }

    public void setRoot(TreeItem<PlayerModel> root) {
        if (root == null)
            return;

        if (this.model != null && this.model.getValue() != null && root.getValue() != null) {
            if (this.model.getValue().getId().equals(root.getValue().getId())) {
                Log.i("TreeViewGroup", "Root already set/restored, skipping render");
                return;
            }
        }

        this.model = root;
        this.chipGroups.clear();
        this.removeAllViews();

        renderRestoredTree(root);
    }

    private void showLevel(TreeItem<PlayerModel> parent, String key, int depth, int ignoredIndex) {
        if (parent == null || parent.getChildren().isEmpty())
            return;

        ChipGroup chipGroup = createChipGroup(parent);
        chipGroups.put(key, new Pair<>(depth, chipGroup.getId()));
        addView(chipGroup);
    }

    public String getPath(TreeItem<PlayerModel> root) {
        StringBuilder path = new StringBuilder();
        TreeItem<PlayerModel> parent = root.getParent();
        List<String> pathList = new ArrayList<>();
        while (parent != null) {
            if (parent.getValue() != null) {
                pathList.add(parent.getValue().getName());
            }
            parent = parent.getParent();
        }

        pathList = ListUtils.reverseList(pathList);

        for (String ss : pathList) {
            path.append(ss);
            path.append("->");
        }

        path.append(root.getValue().getName());

        return path.toString();
    }

    public void setTreeItemClickListener(OnTreeItemClickListener<PlayerModel> listener) {
        this.clickListener = listener;
    }

    public void setTreeRestoreListener(OnTreeRestoreListener listener) {
        this.restoreListener = listener;
    }

    private ChipGroup createChipGroup(TreeItem<PlayerModel> parentItem) {
        ItemChipGroupBinding binding = ItemChipGroupBinding.inflate(inflater, this, false);
        ChipGroup chipGroup = binding.getRoot();
        chipGroup.removeAllViews();
        chipGroup.setSingleSelection(true);
        chipGroup.setSelectionRequired(true);
        chipGroup.setId(View.generateViewId());

        int checkedChipId = View.NO_ID;
        for (TreeItem<PlayerModel> currentItem : parentItem.getChildren()) {
            Chip chip = createChip(currentItem.getValue().getName(), v -> {
                for (TreeItem<PlayerModel> sibling : parentItem.getChildren()) {
                    sibling.setSelected(false);
                }

                currentItem.setSelected(true);
                removeGroupsBelowDepth(currentItem.getDepth());
                if (currentItem.isExpandable()) {
                    currentItem.setExpanded(true);
                    autoSelectFirstChildRecursive(currentItem);
                }

                if (clickListener != null) {
                    clickListener.onClick(currentItem);
                }
            });

            if (currentItem.isSelected()) {
                checkedChipId = chip.getId();
            }
            chip.setChecked(currentItem.isSelected());
            chipGroup.addView(chip);
        }
        if (checkedChipId != View.NO_ID) {
            // Ensure the ChipGroup marks the selected chip as checked (and shows the done icon).
            chipGroup.check(checkedChipId);
        }

        return chipGroup;
    }

    private Chip createChip(String name, OnClickListener listener) {
        Chip chip = (Chip) inflater.inflate(
                com.mrikso.anitube.app.R.layout.item_filter_chip, null, false);
        chip.setText(name);
        chip.setClickable(true);
        chip.setCheckable(true);
        chip.setFocusable(true);
        chip.setOnClickListener(listener);

        Context context = getContext();
        int unselectedBg = MaterialColors.getColor(
                context, com.google.android.material.R.attr.colorSurfaceContainerHigh, 0);
        int unselectedText = MaterialColors.getColor(
                context, com.google.android.material.R.attr.colorOnSurfaceVariant, 0);
        int unselectedStroke = MaterialColors.getColor(
                context, com.google.android.material.R.attr.colorOutlineVariant, 0);
        int selectedBg = MaterialColors.getColor(
                context, com.google.android.material.R.attr.colorPrimaryContainer, 0);
        int selectedText = MaterialColors.getColor(
                context, com.google.android.material.R.attr.colorOnPrimaryContainer, 0);
        int selectedStroke = MaterialColors.getColor(
                context, androidx.appcompat.R.attr.colorPrimary, 0);

        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{}
        };
        chip.setTextColor(new ColorStateList(
                states, new int[]{selectedText, unselectedText}));
        chip.setChipBackgroundColor(new ColorStateList(
                states, new int[]{selectedBg, unselectedBg}));
        chip.setChipStrokeColor(new ColorStateList(
                states, new int[]{selectedStroke, unselectedStroke}));
        chip.setChipStrokeWidth(getResources().getDisplayMetrics().density);
        chip.setCheckedIconResource(com.mrikso.anitube.app.R.drawable.ic_done);
        chip.setCheckedIconVisible(true);
        chip.setCheckedIconTint(ColorStateList.valueOf(selectedText));
        chip.setId(View.generateViewId());
        chip.setTag(System.currentTimeMillis());
        return chip;
    }

    private void autoSelectFirstChildRecursive(TreeItem<PlayerModel> item) {
        if (item == null || item.getChildren().isEmpty())
            return;

        for (TreeItem<PlayerModel> sibling : item.getChildren()) {
            sibling.setSelected(false);
        }
        TreeItem<PlayerModel> firstChild = item.getChildren().get(0);
        firstChild.setSelected(true);

        showLevel(item, item.getValue().getId(), item.getDepth(), -1);

        if (firstChild.isExpandable()) {
            firstChild.setExpanded(true);
            autoSelectFirstChildRecursive(firstChild);
        } else {
            if (clickListener != null) {
                clickListener.onClick(firstChild);
            }
        }
    }


    private void removeGroupsBelowDepth(int depth) {
        List<View> toRemove = new ArrayList<>();
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            for (Map.Entry<String, Pair<Integer, Integer>> entry : chipGroups.entrySet()) {
                if (entry.getValue().second == child.getId() && entry.getValue().first >= depth) {
                    toRemove.add(child);
                }
            }
        }

        for (View v : toRemove) {
            removeView(v);
        }

        chipGroups.entrySet().removeIf(entry -> entry.getValue().first >= depth);
    }

    private void renderRestoredTree(TreeItem<PlayerModel> parent) {
        if (parent == null || parent.getChildren().isEmpty()) return;

        TreeItem<PlayerModel> selectedChild = null;
        for (TreeItem<PlayerModel> child : parent.getChildren()) {
            if (child.isSelected()) {
                selectedChild = child;
                break;
            }
        }
        if (selectedChild == null) {
            // Select the first available option automatically so the first chip is active and its
            // episodes are shown without requiring an extra click.
            selectedChild = parent.getChildren().get(0);
            selectedChild.setSelected(true);
        }
        if (selectedChild.isExpandable()) {
            selectedChild.setExpanded(true);
        }

        String key = (parent.getParent() == null) ? "root" : parent.getValue().getId();

        ChipGroup group = createChipGroup(parent);
        chipGroups.put(key, new Pair<>(parent.getDepth(), group.getId()));
        addView(group);

        if (selectedChild.isExpandable()) {
            renderRestoredTree(selectedChild);
        } else if (restoreListener != null) {
            restoreListener.onRestored(selectedChild);
        }
    }

    public interface OnTreeItemClickListener<T> {
        void onClick(TreeItem<PlayerModel> item);
    }

    public interface OnTreeRestoreListener {
        void onRestored(TreeItem<PlayerModel> item);
    }

    @Override
    protected Parcelable onSaveInstanceState() {
        Parcelable superState = super.onSaveInstanceState();
        SavedState ss = new SavedState(superState);
        ss.model = this.model;
        return ss;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable state) {
        if (!(state instanceof SavedState)) {
            super.onRestoreInstanceState(state);
            return;
        }
        SavedState ss = (SavedState) state;
        super.onRestoreInstanceState(ss.getSuperState());

        this.model = ss.model;

        if (this.model != null) {
            this.model.restoreParentLinks(null);

            this.removeAllViews();
            this.chipGroups.clear();

            renderRestoredTree(this.model);
        }
    }

    @Override
    protected void dispatchSaveInstanceState(SparseArray<Parcelable> container) {
        dispatchFreezeSelfOnly(container);
    }

    @Override
    protected void dispatchRestoreInstanceState(SparseArray<Parcelable> container) {
        dispatchThawSelfOnly(container);
    }
}
