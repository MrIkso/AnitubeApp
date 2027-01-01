package com.mrikso.anitube.app.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavDirections;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.adapters.Anime24hAdapter;
import com.mrikso.anitube.app.databinding.FragmentLast24hAnimeBinding;
import com.mrikso.anitube.app.model.Anime24hItem;
import com.mrikso.anitube.app.model.LoadState;
import com.mrikso.anitube.app.utils.AdaptiveLayoutUtils;
import com.mrikso.anitube.app.utils.LoadStateHelper;

import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class Last24hAnimeFragment extends Fragment implements Anime24hAdapter.OnItemClickListener {
    private Last24hAnimeViewModel viewModel;
    private FragmentLast24hAnimeBinding binding;
    private Anime24hAdapter adapter;
    private LoadStateHelper loadStateHelper;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(Last24hAnimeViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentLast24hAnimeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle bundle) {
        super.onViewCreated(view, bundle);
        initViews();
        observeEvents();
    }

    private void initViews() {
        loadStateHelper = new LoadStateHelper(binding.loadStateLayout, binding.swipeRefreshLayout);
        loadStateHelper.setOnRetryListener(() -> viewModel.loadTodayAnimes());

        adapter = new Anime24hAdapter();
        adapter.setOnItemClickListener(this);

        RecyclerView.LayoutManager layoutManager = AdaptiveLayoutUtils.createVerticalLayoutManager(
                requireContext(), R.integer.grid_columns_anime_list);
        if (layoutManager instanceof GridLayoutManager) {
            GridLayoutManager gridLayoutManager = (GridLayoutManager) layoutManager;
            gridLayoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
                @Override
                public int getSpanSize(int position) {
                    // Date/time headers should span the whole width of the grid.
                    return adapter.getItemViewType(position) == Anime24hItem.TYPE_HEADER
                            ? gridLayoutManager.getSpanCount()
                            : 1;
                }
            });
        }
        binding.recyclerView.setLayoutManager(layoutManager);
        binding.recyclerView.setAdapter(adapter);

        binding.toolbar.setNavigationOnClickListener(
                v -> Navigation.findNavController(requireView()).popBackStack());

        binding.swipeRefreshLayout.setOnRefreshListener(() -> viewModel.loadTodayAnimes());
    }

    private void observeEvents() {
        viewModel.getLoadState().observe(getViewLifecycleOwner(), state -> {
            if (binding != null) {
                binding.swipeRefreshLayout.setRefreshing(false);
                if (state == null)
                    return;
                switch (state) {
                    case LOADING:
                        loadStateHelper.showLoading();
                        break;
                    case ERROR:
                    case NO_NETWORK:
                        loadStateHelper.showError(R.string.error_load);
                        break;
                    case DONE:
                        updateContentOrEmpty();
                        break;
                }
            }
        });

        viewModel.getLast24hList().observe(getViewLifecycleOwner(), results -> {
            if (binding != null) {
                adapter.submitList(results);
                if (viewModel.getLoadState().getValue() == LoadState.DONE) {
                    updateContentOrEmpty();
                }
            }
        });
    }

    private void updateContentOrEmpty() {
        List<Anime24hItem> list = viewModel.getLast24hList().getValue();
        if (list == null || list.isEmpty()) {
            loadStateHelper.showEmpty(R.string.state_no_data);
        } else {
            loadStateHelper.showContent();
        }
    }

    @Override
    public void onReleaseItemSelected(String link) {
        NavDirections action = Last24hAnimeFragmentDirections.actionNavLast24hAnimeToNavDetailsAnimeInfo(link);
        Navigation.findNavController(requireView()).navigate(action);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        adapter = null;
    }
}
