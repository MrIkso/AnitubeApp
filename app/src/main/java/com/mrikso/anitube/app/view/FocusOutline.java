package com.mrikso.anitube.app.view;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.ScrollView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;

/**
 * Draws an outline over the view selected with a remote, a gamepad or a keyboard.
 * It has a light and a dark line, so it is visible on a button of any color.
 */
public final class FocusOutline extends Drawable implements View.OnLayoutChangeListener {
    private final View view;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Outline outline = new Outline();
    private final Rect rect = new Rect();
    private final float density;
    private final int outerColor;
    private final int innerColor;

    private FocusOutline(View view) {
        this.view = view;
        density = view.getResources().getDisplayMetrics().density;
        outerColor = MaterialColors.getColor(view, com.google.android.material.R.attr.colorOnSurface);
        innerColor = MaterialColors.getColor(view, com.google.android.material.R.attr.colorSurface);
        paint.setStyle(Paint.Style.STROKE);
    }

    public static void install(Activity activity) {
        FocusOutline[] current = new FocusOutline[1];
        activity.getWindow().getDecorView().getViewTreeObserver().addOnGlobalFocusChangeListener((oldFocus, newFocus) -> {
            if (current[0] != null) {
                current[0].detach();
                current[0] = null;
            }
            if (newFocus != null && !newFocus.isInTouchMode() && needsOutline(newFocus)) {
                current[0] = new FocusOutline(newFocus);
                current[0].attach();
            }
        });
    }

    private static boolean needsOutline(View view) {
        // Cards with a thick stroke already show the focus with it, the default 1dp one is barely visible.
        float density = view.getResources().getDisplayMetrics().density;
        if (view instanceof MaterialCardView && ((MaterialCardView) view).getStrokeWidth() > 1.5f * density) return false;
        return !(view instanceof EditText || view instanceof RecyclerView || view instanceof ScrollView
                || view instanceof NestedScrollView || view instanceof WebView);
    }

    private void attach() {
        setBounds(0, 0, view.getWidth(), view.getHeight());
        view.addOnLayoutChangeListener(this);
        view.getOverlay().add(this);
    }

    private void detach() {
        view.removeOnLayoutChangeListener(this);
        view.getOverlay().remove(this);
    }

    @Override
    public void onLayoutChange(View v, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
        setBounds(0, 0, right - left, bottom - top);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        // Follow the shape of the button: its background may be rounded and smaller than the view.
        outline.setEmpty();
        view.getOutlineProvider().getOutline(view, outline);
        float radius = 0;
        if (outline.getRect(rect) && !rect.isEmpty()) {
            radius = outline.getRadius();
        } else {
            rect.set(getBounds());
        }
        if (radius <= 0) radius = 8 * density;

        drawLine(canvas, outerColor, 0, 3 * density, radius);
        drawLine(canvas, innerColor, 3 * density, 2 * density, radius);
    }

    private void drawLine(Canvas canvas, int color, float offset, float width, float radius) {
        float inset = offset + width / 2;
        float corner = Math.max(0, radius - inset);
        paint.setColor(color);
        paint.setStrokeWidth(width);
        canvas.drawRoundRect(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset, corner, corner, paint);
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        paint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}