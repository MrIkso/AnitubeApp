package com.mrikso.anitube.app.utils;

import android.app.Activity;
import android.app.UiModeManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOverlay;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.Checkable;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ScrollView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.shape.ShapeAppearanceModel;
import com.google.android.material.shape.Shapeable;
import com.mrikso.anitube.app.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Focus navigation layer for Android TV and remote/gamepad/keyboard input.
 *
 * <p>Focus rings are only shown while the window is outside touch mode (or on Android TV), so
 * touch interaction on phones/tablets stays unchanged. The ring is drawn through
 * {@link ViewOverlay} with a light inner and dark outer stroke, which stays visible on both light
 * and dark content without tinting the focused view.</p>
 */
public final class TvFocusUtils {
    private static final Set<View> INSTALLED_DECOR_VIEWS =
            Collections.newSetFromMap(new WeakHashMap<>());

    private TvFocusUtils() {
    }

    public static boolean isTv(@Nullable Context context) {
        if (context == null) {
            return false;
        }
        Context appContext = context.getApplicationContext() != null
                ? context.getApplicationContext()
                : context;

        UiModeManager uiModeManager =
                (UiModeManager) appContext.getSystemService(Context.UI_MODE_SERVICE);
        if (uiModeManager != null
                && uiModeManager.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION) {
            return true;
        }

        PackageManager packageManager = appContext.getPackageManager();
        return packageManager != null
                && (packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
                || packageManager.hasSystemFeature(PackageManager.FEATURE_TELEVISION));
    }

    /**
     * True when focus navigation should be active: Android TV, or any device that has just left
     * touch mode (remote, gamepad or hardware keyboard). Must be called on an attached view.
     */
    public static boolean isFocusNavigationActive(@Nullable View view) {
        if (view == null) {
            return false;
        }
        if (isTv(view.getContext())) {
            return true;
        }
        // isInTouchMode() reports false before a view is attached, so wait for attach on phones.
        return view.isAttachedToWindow() && !view.isInTouchMode();
    }

    /**
     * Installs the focus layer on an activity window. Must be called on the UI thread.
     */
    public static void install(Activity activity) {
        install(activity, false);
    }

    /**
     * @param playerStyle use circular/pill outline for the video player controls
     */
    public static void install(Activity activity, boolean playerStyle) {
        if (activity == null) {
            return;
        }

        View decorView = activity.getWindow().getDecorView();
        if (!INSTALLED_DECOR_VIEWS.add(decorView)) {
            return;
        }

        FocusState state = new FocusState(activity, decorView, playerStyle);
        decorView.setTag(R.id.tv_focus_state, state);

        decorView.getViewTreeObserver()
                .addOnGlobalFocusChangeListener(state::onGlobalFocusChange);
        decorView.getViewTreeObserver()
                .addOnTouchModeChangeListener(state::onTouchModeChanged);
        decorView.getViewTreeObserver()
                .addOnWindowFocusChangeListener(hasFocus ->
                        decorView.post(state::updateFocusUi));
        decorView.getViewTreeObserver().addOnGlobalLayoutListener(
                new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        if (!decorView.isAttachedToWindow()) {
                            decorView.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                            return;
                        }
                        state.updateFocusUi();
                    }
                });
    }

    /**
     * Enables or disables the overlay focus ring for the whole window. Windows that draw
     * their own focus states (the TV player's white fills) can turn it off.
     */
    public static void setHighlightsEnabled(@Nullable Activity activity, boolean enabled) {
        if (activity == null) {
            return;
        }
        View decorView = activity.getWindow().getDecorView();
        Object state = decorView.getTag(R.id.tv_focus_state);
        if (state instanceof FocusState) {
            FocusState focusState = (FocusState) state;
            focusState.highlightsEnabled = enabled;
            decorView.post(focusState::updateFocusUi);
        }
    }

    /**
     * Notifies the focus layer that a hardware D-pad/gamepad/keyboard key was dispatched.
     * The focus outline is hidden on Android TV at cold start and only appears after the user
     * actually starts navigating with keys, so the launcher/splash is not shown with a focus ring.
     * Call this from {@code Activity.dispatchKeyEvent} after the event has been handled.
     */
    public static void onHardwareKeyEvent(@Nullable Activity activity, @Nullable KeyEvent event) {
        if (activity == null || event == null || event.getAction() != KeyEvent.ACTION_DOWN) {
            return;
        }
        if (!isFocusRingInput(event)) {
            return;
        }
        View decorView = activity.getWindow().getDecorView();
        Object state = decorView.getTag(R.id.tv_focus_state);
        if (state instanceof FocusState) {
            ((FocusState) state).onHardwareKeyInput();
        }
    }

    private static boolean isFocusRingInput(KeyEvent event) {
        if ((event.getSource() & InputDevice.SOURCE_TOUCHSCREEN) != 0) {
            return false;
        }
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_VOLUME_UP:
            case KeyEvent.KEYCODE_VOLUME_DOWN:
            case KeyEvent.KEYCODE_VOLUME_MUTE:
            case KeyEvent.KEYCODE_POWER:
            case KeyEvent.KEYCODE_SLEEP:
            case KeyEvent.KEYCODE_WAKEUP:
            case KeyEvent.KEYCODE_HOME:
                return false;
            default:
                return true;
        }
    }

    private static void disableDefaultFocusHighlight(@Nullable View view) {
        if (view != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            view.setDefaultFocusHighlightEnabled(false);
        }
    }

    private static final class FocusState {
        private final Activity activity;
        private final View decorView;
        private final boolean playerStyle;
        private final Map<View, Drawable> activeHighlights = new WeakHashMap<>();
        private View lastFocused;
        private boolean inputSeen;
        /**
         * When false the overlay ring is not drawn; the window draws its own focus states.
         */
        private boolean highlightsEnabled = true;

        FocusState(Activity activity, View decorView, boolean playerStyle) {
            this.activity = activity;
            this.decorView = decorView;
            this.playerStyle = playerStyle;
        }

        void onGlobalFocusChange(@Nullable View oldFocus, @Nullable View newFocus) {
            if (!decorView.isAttachedToWindow()) {
                return;
            }
            View oldRing = oldFocus != null ? ringContainer(oldFocus) : null;
            View newRing = newFocus != null ? ringContainer(newFocus) : null;
            if (oldRing != null) {
                clearHighlight(oldRing, activeHighlights);
            }
            if (lastFocused != null && lastFocused != oldRing && lastFocused != newRing) {
                clearHighlight(lastFocused, activeHighlights);
            }
            disableDefaultFocusHighlight(newFocus);
            // Navigation rail items use their own filled pill for focus/selected state.
            if (newFocus != null
                    && !isNavigationItemView(newFocus)
                    && highlightsEnabled
                    && shouldShowRing()
                    && isFocusTarget(newFocus)) {
                applyHighlight(newRing, playerStyle, activeHighlights);
                lastFocused = newRing;
            } else {
                lastFocused = null;
            }
        }

        void onTouchModeChanged(boolean inTouchMode) {
            if (inTouchMode) {
                inputSeen = false;
            } else {
                // Prepare focus targets synchronously so the very first D-pad key works.
                ensureFocusable(decorView);
            }
            decorView.post(this::updateFocusUi);
        }

        void onHardwareKeyInput() {
            if (!inputSeen) {
                inputSeen = true;
            }
            updateFocusUi();
        }

        private boolean shouldShowRing() {
            return inputSeen && decorView.hasWindowFocus() && isFocusNavigationActive(decorView);
        }

        void updateFocusUi() {
            if (!decorView.isAttachedToWindow()) {
                return;
            }
            if (!decorView.hasWindowFocus() || !isFocusNavigationActive(decorView)) {
                // Do not paint or move focus while the splash/dialog/transition owns the window.
                clearAllHighlights();
                return;
            }

            ensureFocusable(decorView);
            updateHighlightBounds(activeHighlights);

            View currentFocus = decorView.findFocus();
            if (currentFocus != null && !isFocusTarget(currentFocus)) {
                // Scroll containers such as NestedScrollView can receive initial focus and would
                // outline the whole window; move focus to a real interactive child instead.
                View replacement = findFirstFocusable(currentFocus);
                if (replacement != null) {
                    focusInternal(replacement);
                    currentFocus = replacement;
                } else {
                    currentFocus.clearFocus();
                    currentFocus = null;
                }
            }
            disableDefaultFocusHighlight(currentFocus);
            View currentRing = currentFocus != null ? ringContainer(currentFocus) : null;
            if (lastFocused != null && lastFocused != currentRing) {
                clearHighlight(lastFocused, activeHighlights);
                lastFocused = null;
            }

            if (currentFocus != null) {
                if (isNavigationItemView(currentFocus)) {
                    clearAllHighlights();
                    return;
                }
                if (inputSeen && shouldShowRing() && highlightsEnabled) {
                    if (currentRing != lastFocused) {
                        applyHighlight(currentRing, playerStyle, activeHighlights);
                        lastFocused = currentRing;
                    }
                } else {
                    // Prepare focus for the first key press, but keep the ring hidden until then.
                    clearAllHighlights();
                }
                return;
            }

            if (playerStyle || !activity.hasWindowFocus()) {
                // The player manages its own controller focus when it appears.
                return;
            }

            View contentRoot = activity.findViewById(R.id.nav_host_fragment);
            View target = contentRoot != null && contentRoot.isShown()
                    ? findFirstFocusable(contentRoot)
                    : null;
            if (target == null) {
                target = findFirstFocusable(decorView);
            }
            if (target != null) {
                focusInternal(target);
            }
        }

        void clearAllHighlights() {
            lastFocused = null;
            if (activeHighlights.isEmpty()) {
                return;
            }
            for (View view : new ArrayList<>(activeHighlights.keySet())) {
                clearHighlight(view, activeHighlights);
            }
        }
    }

    private static void applyHighlight(
            @Nullable View view,
            boolean playerStyle,
            Map<View, Drawable> activeHighlights) {
        if (view == null || activeHighlights.containsKey(view)) {
            return;
        }
        if (!view.isAttachedToWindow()) {
            return;
        }
        ViewOverlay overlay = view.getOverlay();
        if (overlay == null) {
            return;
        }
        float cornerRadius = resolveCornerRadius(view);
        FocusRingDrawable ring = new FocusRingDrawable(
                view.getContext(), playerStyle, cornerRadius, hasExplicitCorner(view));
        ring.setBounds(0, 0, view.getWidth(), view.getHeight());
        overlay.add(ring);
        activeHighlights.put(view, ring);
        disableDefaultFocusHighlight(view);
    }

    /**
     * True when the view declares its own corner radius (via tag or ShapeAppearance); such
     * views keep their shape even in player style, where plain views get a full pill ring.
     */
    private static boolean hasExplicitCorner(@NonNull View view) {
        Object tag = view.getTag(R.id.tv_focus_ring_radius);
        if (tag instanceof Float && (Float) tag > 0f) {
            return true;
        }
        return view instanceof Shapeable;
    }

    private static void clearHighlight(
            @Nullable View view, Map<View, Drawable> activeHighlights) {
        if (view == null) {
            return;
        }
        Drawable ring = activeHighlights.remove(view);
        if (ring != null) {
            try {
                view.getOverlay().remove(ring);
            } catch (RuntimeException ignored) {
                // View is already detached or its overlay is unavailable.
            }
        }
    }

    private static void updateHighlightBounds(Map<View, Drawable> activeHighlights) {
        if (activeHighlights.isEmpty()) {
            return;
        }
        for (Map.Entry<View, Drawable> entry : activeHighlights.entrySet()) {
            View view = entry.getKey();
            Drawable ring = entry.getValue();
            int width = view.getWidth();
            int height = view.getHeight();
            if (width > 0 && height > 0
                    && (ring.getBounds().width() != width
                    || ring.getBounds().height() != height)) {
                ring.setBounds(0, 0, width, height);
            }
        }
    }

    private static void ensureFocusable(View view) {
        if (view == null || view.getVisibility() != View.VISIBLE) {
            return;
        }
        if (view.getTag(R.id.tv_focus_skip) != null) {
            return;
        }
        if (view.isClickable() && view.hasOnClickListeners() && !view.isFocusable()) {
            view.setFocusable(true);
        }
        if (isNavigationItemView(view) && !view.isFocusable()) {
            view.setFocusable(true);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                ensureFocusable(group.getChildAt(i));
            }
        }
    }

    private static boolean isNavigationItemView(View view) {
        String className = view.getClass().getName();
        return className.contains("NavigationBarItemView")
                || className.contains("NavigationRailItemView");
    }

    @Nullable
    private static View findSelectedNavigationItem(View view) {
        if (isNavigationItemView(view)
                && (view.isSelected()
                || (view instanceof Checkable && ((Checkable) view).isChecked()))) {
            return view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View result = findSelectedNavigationItem(group.getChildAt(i));
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    @Nullable
    private static View findFirstNavigationItem(View view) {
        if (isNavigationItemView(view)) {
            return view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View result = findFirstNavigationItem(group.getChildAt(i));
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    private static boolean isFocusTarget(View view) {
        if (!view.isFocusable() || !view.isEnabled()) {
            return false;
        }
        if (isNavigationItemView(view) || view.hasOnClickListeners()
                || view instanceof EditText) {
            return true;
        }
        // Allow leaf widgets such as SeekBar/Spinner, but never focus-only containers or scroll
        // views that would outline the whole screen.
        return !(view instanceof ViewGroup) && !isScrollContainer(view);
    }

    /**
     * Returns the designated container that should receive the focus ring when {@code view} (or
     * one of its children) is focused, e.g. the rounded card around a search input.
     */
    @NonNull
    private static View ringContainer(@NonNull View view) {
        View current = view;
        while (current != null) {
            Object tag = current.getTag(R.id.tv_focus_ring_container);
            if (tag instanceof Boolean && (Boolean) tag) {
                return current;
            }
            ViewParent parent = current.getParent();
            if (!(parent instanceof View)) {
                break;
            }
            current = (View) parent;
        }
        return view;
    }

    private static boolean isScrollContainer(View view) {
        return view instanceof RecyclerView
                || view instanceof ViewPager2
                || view instanceof NestedScrollView
                || view instanceof ScrollView
                || view instanceof HorizontalScrollView;
    }

    @Nullable
    private static View findFirstFocusable(View view) {
        if (view == null || !view.isShown() || view.getVisibility() != View.VISIBLE) {
            return null;
        }
        if (isScrollContainer(view)) {
            // Scroll containers themselves are not useful focus targets; their children are.
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View result = findFirstFocusable(group.getChildAt(i));
                if (result != null) {
                    return result;
                }
            }
            return null;
        }
        if (isFocusTarget(view)) {
            return view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View result = findFirstFocusable(group.getChildAt(i));
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    private static void focusInternal(View view) {
        if (view == null) {
            return;
        }
        if (!view.isFocusable()) {
            view.setFocusable(true);
        }
        if (view.isInTouchMode()) {
            view.setFocusableInTouchMode(true);
        }
        view.requestFocus();
    }

    /**
     * Requests focus on the given view during remote/gamepad navigation. Ignored in touch mode on
     * non-TV devices.
     */
    public static void requestFocus(@Nullable View view) {
        if (view == null) {
            return;
        }
        view.post(() -> {
            if (view.isAttachedToWindow()
                    && view.isShown()
                    && view.isEnabled()
                    && isFocusNavigationActive(view)) {
                focusInternal(view);
            }
        });
    }

    /**
     * Focuses the first meaningful focusable view inside {@code root}, unless something inside the
     * same root already has focus. Ignored in touch mode on non-TV devices.
     */
    public static void focusFirst(@Nullable View root) {
        if (root == null) {
            return;
        }
        root.post(() -> {
            if (!root.isAttachedToWindow()
                    || !root.isShown()
                    || !isFocusNavigationActive(root)) {
                return;
            }
            View insideFocus = root.findFocus();
            if (insideFocus != null && insideFocus.isShown()) {
                return;
            }
            View rootView = root.getRootView();
            View windowFocus = rootView != null ? rootView.findFocus() : null;
            if (windowFocus != null
                    && windowFocus.isShown()
                    && !isNavigationItemView(windowFocus)) {
                // Do not pull focus away from content the user already navigated to.
                return;
            }
            ensureFocusable(root);
            View target = findFirstFocusable(root);
            if (target != null) {
                focusInternal(target);
            }
        });
    }

    /**
     * Focuses the currently selected navigation item (rail or bottom bar) instead of the whole
     * navigation container.
     */
    public static void focusSelectedNavigationItem(@Nullable View navigationView) {
        if (navigationView == null) {
            return;
        }
        // The container must never take focus; only its item views should.
        navigationView.setFocusable(false);
        navigationView.setFocusableInTouchMode(false);

        navigationView.post(() -> {
            if (!navigationView.isAttachedToWindow()
                    || !navigationView.isShown()
                    || !isFocusNavigationActive(navigationView)) {
                return;
            }
            ensureFocusable(navigationView);
            View selected = findSelectedNavigationItem(navigationView);
            if (selected == null) {
                selected = findFirstNavigationItem(navigationView);
            }
            if (selected != null) {
                focusInternal(selected);
            }
        });
    }

    /**
     * Matches the focus outline corners to the focused Material widget's own corner radius.
     */
    private static float resolveCornerRadius(@NonNull View view) {
        // Views can declare their own corner radius via the tv_focus_ring_radius tag
        // (used by custom widgets that don't implement Shapeable).
        Object radiusTag = view.getTag(R.id.tv_focus_ring_radius);
        if (radiusTag instanceof Float && (Float) radiusTag > 0f) {
            return (Float) radiusTag;
        }
        if (view instanceof Shapeable) {
            ShapeAppearanceModel shape = ((Shapeable) view).getShapeAppearanceModel();
            if (shape != null) {
                float radius = shape.getTopLeftCornerSize()
                        .getCornerSize(new RectF(0, 0, view.getWidth(), view.getHeight()));
                if (radius > 0f) {
                    return radius;
                }
            }
        }
        return 12f * view.getResources().getDisplayMetrics().density;
    }

    /**
     * Draws a double light/dark outline over the focused view without changing its background or
     * foreground.
     */
    private static final class FocusRingDrawable extends Drawable {
        private final Paint outerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint innerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float outerStroke;
        private final float innerStroke;
        private final int pad;
        private final float normalCornerRadius;
        private final boolean pillShape;
        private final boolean explicitCorner;
        private final RectF rect = new RectF();

        FocusRingDrawable(Context context, boolean playerStyle, float cornerRadius,
                          boolean explicitCorner) {
            float density = context.getResources().getDisplayMetrics().density;
            // The player shows controls over moving video: use a thicker ring plus a soft
            // light halo so the focused control is clearly visible on any footage.
            outerStroke = (playerStyle ? 5f : 4f) * density;
            innerStroke = (playerStyle ? 3f : 2f) * density;
            pad = playerStyle ? Math.round(4f * density) : 0;
            normalCornerRadius = cornerRadius > 0f ? cornerRadius : 12f * density;
            pillShape = playerStyle;
            this.explicitCorner = explicitCorner;

            haloPaint.setStyle(Paint.Style.STROKE);
            haloPaint.setColor(0x4DFFFFFF);
            haloPaint.setStrokeWidth(outerStroke * 2.2f);

            outerPaint.setStyle(Paint.Style.STROKE);
            outerPaint.setColor(0xCC000000);
            outerPaint.setStrokeWidth(outerStroke);

            innerPaint.setStyle(Paint.Style.STROKE);
            innerPaint.setColor(0xFFFFFFFF);
            innerPaint.setStrokeWidth(innerStroke);
        }

        @Override
        protected void onBoundsChange(@NonNull Rect bounds) {
            super.onBoundsChange(bounds);
            // Grow the drawable slightly beyond the view bounds so the ring wraps the
            // control instead of clipping into it.
            if (pad > 0) {
                bounds.set(bounds.left - pad, bounds.top - pad,
                        bounds.right + pad, bounds.bottom + pad);
            }
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect bounds = getBounds();
            int width = bounds.width();
            int height = bounds.height();
            if (width <= 0 || height <= 0) {
                return;
            }

            float minSize = Math.min(width, height);
            // Full pill only for round controls; views with their own radius (cards, rows)
            // keep their shape, matching how lists look in the rest of the app.
            float radius = (explicitCorner || !pillShape)
                    ? Math.min(normalCornerRadius, minSize / 2f)
                    : minSize / 2f;

            if (pillShape) {
                float haloInset = haloPaint.getStrokeWidth() / 2f;
                rect.set(
                        bounds.left + haloInset,
                        bounds.top + haloInset,
                        bounds.right - haloInset,
                        bounds.bottom - haloInset);
                canvas.drawRoundRect(rect, radius, radius, haloPaint);
            }

            float outerInset = outerStroke / 2f;
            rect.set(
                    bounds.left + outerInset,
                    bounds.top + outerInset,
                    bounds.right - outerInset,
                    bounds.bottom - outerInset);
            canvas.drawRoundRect(rect, radius, radius, outerPaint);

            float innerInset = outerStroke / 2f + innerStroke / 2f;
            rect.set(
                    bounds.left + innerInset,
                    bounds.top + innerInset,
                    bounds.right - innerInset,
                    bounds.bottom - innerInset);
            canvas.drawRoundRect(rect, Math.max(0f, radius - innerStroke / 2f),
                    Math.max(0f, radius - innerStroke / 2f), innerPaint);
        }

        @Override
        public void setAlpha(int alpha) {
            int outerAlpha = Math.round(0xCC * (alpha / 255f));
            outerPaint.setColor(Color.argb(outerAlpha, 0, 0, 0));
            innerPaint.setColor(Color.argb(alpha, 255, 255, 255));
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            outerPaint.setColorFilter(colorFilter);
            innerPaint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
