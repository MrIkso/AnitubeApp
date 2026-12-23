package com.mrikso.anitube.app.ui.dialogs.base;

import android.content.res.ColorStateList;
import android.view.View;

import androidx.annotation.NonNull;

import com.blankj.utilcode.util.ConvertUtils;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.shape.CornerFamily;
import com.google.android.material.shape.MaterialShapeDrawable;
import com.google.android.material.shape.ShapeAppearanceModel;

public class RoundedBottomSheetDialogFragment extends BottomSheetDialogFragment {

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            View bottomSheet = getDialog().findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_COLLAPSED);

                float maxRadius = ConvertUtils.dp2px(24f);
                MaterialShapeDrawable shapeDrawable = new MaterialShapeDrawable(
                        ShapeAppearanceModel.builder()
                                .setTopLeftCorner(CornerFamily.ROUNDED, maxRadius)
                                .setTopRightCorner(CornerFamily.ROUNDED, maxRadius)
                                .build());
                shapeDrawable.setFillColor(ColorStateList.valueOf(MaterialColors.getColor(bottomSheet, com.google.android.material.R.attr.colorSurface)));
                bottomSheet.setBackground(shapeDrawable);

                behavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
                    @Override
                    public void onStateChanged(@NonNull View bottomSheet, int newState) {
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
                    public void onSlide(@NonNull View bottomSheet, float slideOffset) {
                        float radius = maxRadius * Math.max(0f, 1f - slideOffset);
                        shapeDrawable.setShapeAppearanceModel(
                                ShapeAppearanceModel.builder()
                                        .setTopLeftCorner(CornerFamily.ROUNDED, radius)
                                        .setTopRightCorner(CornerFamily.ROUNDED, radius)
                                        .build());
                    }
                });
            }
        }
    }
}
