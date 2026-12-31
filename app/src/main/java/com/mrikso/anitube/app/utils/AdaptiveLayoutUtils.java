package com.mrikso.anitube.app.utils;

import android.content.Context;

import androidx.annotation.IntegerRes;
import androidx.paging.PagingDataAdapter;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/**
 * Helper for building list layout managers that adapt to the current window size.
 *
 * <p>Column counts live in {@code integers.xml} resources with {@code sw600dp}/{@code w840dp}/
 * {@code w1200dp} qualifiers, so the same screen automatically switches between a single-column
 * phone list and a multi-column tablet grid when the window is resized (including foldables and
 * desktop/windowed mode).</p>
 */
public final class AdaptiveLayoutUtils {

    private AdaptiveLayoutUtils() {
        // Utility class.
    }

    public static RecyclerView.LayoutManager createVerticalLayoutManager(
            Context context, @IntegerRes int columnsRes) {
        int columns = context.getResources().getInteger(columnsRes);
        if (columns > 1) {
            return new GridLayoutManager(context, columns, GridLayoutManager.VERTICAL, false);
        }
        return new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false);
    }

    /**
     * Same as {@link #createVerticalLayoutManager(Context, int)}, but makes the paging load-state
     * footer added via {@code withLoadStateFooter()} span the full grid width instead of one cell.
     */
    public static RecyclerView.LayoutManager createPagingLayoutManager(
            Context context, @IntegerRes int columnsRes, PagingDataAdapter<?, ?> pagingAdapter) {
        RecyclerView.LayoutManager layoutManager = createVerticalLayoutManager(context, columnsRes);
        if (layoutManager instanceof GridLayoutManager) {
            GridLayoutManager gridLayoutManager = (GridLayoutManager) layoutManager;
            gridLayoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
                @Override
                public int getSpanSize(int position) {
                    return position >= pagingAdapter.getItemCount() ? gridLayoutManager.getSpanCount() : 1;
                }
            });
        }
        return layoutManager;
    }
}
