package com.mrikso.anitube.app.ui.dialogs.base;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.view.View;

import androidx.annotation.NonNull;

import com.blankj.utilcode.util.ConvertUtils;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.shape.CornerFamily;
import com.google.android.material.shape.MaterialShapeDrawable;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.mrikso.anitube.app.utils.TvFocusUtils;

public class RoundedBottomSheetDialogFragment extends BottomSheetDialogFragment {

    private static final float SHEET_CORNER_RADIUS_DP = 24f;

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() == null || getDialog().getWindow() == null) {
            return;
        }
        View bottomSheet = getDialog().findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (bottomSheet == null) {
            return;
        }
        BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);
        if (shouldUseExpandedDialog(bottomSheet.getContext())) {
            behavior.setDraggable(false);
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            bottomSheet.setBackground(createSheetBackground(bottomSheet, 0f));
            return;
        }

        behavior.setState(BottomSheetBehavior.STATE_COLLAPSED);

        float maxRadius = ConvertUtils.dp2px(SHEET_CORNER_RADIUS_DP);
        MaterialShapeDrawable shapeDrawable = createSheetBackground(bottomSheet, SHEET_CORNER_RADIUS_DP);
        bottomSheet.setBackground(shapeDrawable);

        behavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View sheet, int newState) {
                if (newState == BottomSheetBehavior.STATE_EXPANDED) {
                    shapeDrawable.setShapeAppearanceModel(
                            ShapeAppearanceModel.builder()
                                    .setTopLeftCorner(CornerFamily.ROUNDED, 0f)
                                    .setTopRightCorner(CornerFamily.ROUNDED, 0f)
                                    .build());
                } else {
                    shapeDrawable.setShapeAppearanceModel(
                            ShapeAppearanceModel.builder()
                                    .setTopLeftCorner(CornerFamily.ROUNDED, maxRadius)
                                    .setTopRightCorner(CornerFamily.ROUNDED, maxRadius)
                                    .build());
                }
            }

            @Override
            public void onSlide(@NonNull View sheet, float slideOffset) {
                float radius = maxRadius * Math.max(0f, 1f - slideOffset);
                shapeDrawable.setShapeAppearanceModel(
                        ShapeAppearanceModel.builder()
                                .setTopLeftCorner(CornerFamily.ROUNDED, radius)
                                .setTopRightCorner(CornerFamily.ROUNDED, radius)
                                .build());
            }
        });
    }

    private static boolean shouldUseExpandedDialog(@NonNull Context context) {
        return TvFocusUtils.isTv(context)
                || context.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
    }

    @NonNull
    private static MaterialShapeDrawable createSheetBackground(@NonNull View sheet, float radiusDp) {
        float radius = radiusDp > 0f ? ConvertUtils.dp2px(radiusDp) : 0f;
        MaterialShapeDrawable shapeDrawable = new MaterialShapeDrawable(
                ShapeAppearanceModel.builder()
                        .setTopLeftCorner(CornerFamily.ROUNDED, radius)
                        .setTopRightCorner(CornerFamily.ROUNDED, radius)
                        .build());
        shapeDrawable.setFillColor(ColorStateList.valueOf(
                MaterialColors.getColor(sheet, com.google.android.material.R.attr.colorSurface)));
        return shapeDrawable;
    }
}
