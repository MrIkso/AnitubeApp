package com.mrikso.anitube.app.ui.similar;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.paging.LoadState;
import androidx.paging.PagingData;

import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.adapters.AnimePagingAdapter;
import com.mrikso.anitube.app.adapters.MoviesLoadStateAdapter;
import com.mrikso.anitube.app.comparator.AnimeReleaseComparator;
import com.mrikso.anitube.app.databinding.FragmentSimilarAnimeBinding;
import com.mrikso.anitube.app.model.AnimeReleaseModel;
import com.mrikso.anitube.app.utils.AdaptiveLayoutUtils;
import com.mrikso.anitube.app.utils.GlideLoadUtils;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class SimilarAnimeFragment extends Fragment {

    private SimilarAnimeViewModel viewModel;
    private FragmentSimilarAnimeBinding binding;
    private AnimePagingAdapter animePagingAdapter;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(SimilarAnimeViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSimilarAnimeBinding.inflate(inflater, container, false);
        return binding.getRoot();

    }

    @Override
    public void onViewCreated(@Nullable View view, @Nullable Bundle bundle) {
        super.onViewCreated(view, bundle);
        initViews();
        initializeListeners();
        loadData();
        initObservers();
    }

    private void initializeListeners() {
        binding.toolbar.setNavigationOnClickListener(
                v -> Navigation.findNavController(requireView()).popBackStack());
    }

    private void initViews() {
        animePagingAdapter = new AnimePagingAdapter(new AnimeReleaseComparator(), GlideLoadUtils.getGlide(requireContext()));
        animePagingAdapter.setOnItemClickListener(this::openDetailsFragment);
        animePagingAdapter.addLoadStateListener(combinedLoadStates -> {
            LoadState refreshLoadState = combinedLoadStates.getRefresh();
            LoadState appendLoadState = combinedLoadStates.getAppend();
            if (refreshLoadState instanceof LoadState.Loading) {
                if (binding != null) {
                    binding.content.setVisibility(View.GONE);
                    binding.loadStateLayout.progressBar.setVisibility(View.VISIBLE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.GONE);
                }
            }
            if (refreshLoadState instanceof LoadState.NotLoading) {
                if (refreshLoadState.getEndOfPaginationReached() && animePagingAdapter != null && animePagingAdapter.getItemCount() < 1) {
                    showNoDataState();
                } else {
                    if (binding != null) {
                        binding.content.setVisibility(View.VISIBLE);
                    }
                }
                if (binding != null) {
                    binding.loadStateLayout.progressBar.setVisibility(View.GONE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.GONE);
                }
            } else if (refreshLoadState instanceof LoadState.Error) {
                if (binding != null) {
                    binding.loadStateLayout.progressBar.setVisibility(View.GONE);
                    binding.content.setVisibility(View.GONE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.VISIBLE);
                    binding.loadStateLayout.repeat.setOnClickListener(v -> animePagingAdapter.retry());
                    LoadState.Error loadStateError = (LoadState.Error) refreshLoadState;
                    binding.loadStateLayout.errorMessage.setText(
                            loadStateError.getError().getLocalizedMessage());
                }
            }
            if (!(refreshLoadState instanceof LoadState.Loading) && appendLoadState instanceof LoadState.NotLoading) {
                if (appendLoadState.getEndOfPaginationReached() && animePagingAdapter != null && animePagingAdapter.getItemCount() < 1) {
                    showNoDataState();
                }
            }
            return null;
        });

        binding.recyclerView.setLayoutManager(AdaptiveLayoutUtils.createPagingLayoutManager(
                requireContext(), R.integer.grid_columns_anime_list, animePagingAdapter));

        binding.recyclerView.setAdapter(animePagingAdapter.withLoadStateFooter(new MoviesLoadStateAdapter(v -> {
            animePagingAdapter.retry();
        })));
    }

    private void openDetailsFragment(final String link) {
        SimilarAnimeFragmentDirections.ActionNavSimilarToNavDetailsAnimeInfo action =
                SimilarAnimeFragmentDirections.actionNavSimilarToNavDetailsAnimeInfo(link);
        Navigation.findNavController(requireView()).navigate(action);
    }

    private void showNoDataState() {
        if (binding != null) {
            binding.loadStateLayout.ivIcon.setImageResource(R.drawable.image_no_data);
            binding.loadStateLayout.errorMessageTitle.setText(R.string.state_no_data);
            binding.loadStateLayout.errorMessage.setText(R.string.state_no_data_search_desc);

            binding.content.setVisibility(View.GONE);
            binding.loadStateLayout.progressBar.setVisibility(View.GONE);
            binding.loadStateLayout.buttonLl.setVisibility(View.GONE);
            binding.loadStateLayout.errorLayout.setVisibility(View.VISIBLE);
        }
    }

    private void showNoNetworkState() {
        if (binding != null) {
            binding.content.setVisibility(View.GONE);
            binding.loadStateLayout.progressBar.setVisibility(View.GONE);
            binding.loadStateLayout.errorLayout.setVisibility(View.VISIBLE);
            binding.loadStateLayout.errorMessage.setText(R.string.error_load);
            binding.loadStateLayout.repeat.setOnClickListener(v -> {
                if (getArguments() != null) {
                    SimilarAnimeFragmentArgs arg = SimilarAnimeFragmentArgs.fromBundle(getArguments());
                    viewModel.loadPage(arg.getUrlPage());
                }
            });
        }
    }

    private void initObservers() {
        viewModel.getLoadState().observe(getViewLifecycleOwner(), state -> {
            if (state == com.mrikso.anitube.app.model.LoadState.NO_NETWORK) {
                showNoNetworkState();
            } else if (state == com.mrikso.anitube.app.model.LoadState.LOADING) {
                if (binding != null) {
                    binding.content.setVisibility(View.GONE);
                    binding.loadStateLayout.progressBar.setVisibility(View.VISIBLE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.GONE);
                }
            } else if (state == com.mrikso.anitube.app.model.LoadState.DONE) {
                if (binding != null) {
                    binding.loadStateLayout.progressBar.setVisibility(View.GONE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.GONE);
                    binding.content.setVisibility(View.VISIBLE);
                }
            } else if (state == com.mrikso.anitube.app.model.LoadState.ERROR) {
                if (binding != null) {
                    binding.loadStateLayout.progressBar.setVisibility(View.GONE);
                    binding.content.setVisibility(View.GONE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.VISIBLE);
                    binding.loadStateLayout.repeat.setOnClickListener(v -> {
                        if (getArguments() != null) {
                            SimilarAnimeFragmentArgs arg = SimilarAnimeFragmentArgs.fromBundle(getArguments());
                            viewModel.loadPage(arg.getUrlPage());
                        }
                    });
                    binding.loadStateLayout.errorMessage.setText(R.string.error_load);
                }
            }
        });
        viewModel.getAnimePagingData().observe(getViewLifecycleOwner(), results -> {
            if (binding != null) {
                if (results != null) {
                    showAnimeList(results);
                } else {
                    showNoDataState();
                }
            }
        });
    }

    private void showAnimeList(final PagingData<AnimeReleaseModel> results) {
        animePagingAdapter.submitData(getLifecycle(), results);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        animePagingAdapter = null;
        binding = null;
    }

    private void loadData() {
        if (getArguments() != null) {
            SimilarAnimeFragmentArgs arg = SimilarAnimeFragmentArgs.fromBundle(getArguments());
            viewModel.loadPage(arg.getUrlPage());
        }
    }
}
