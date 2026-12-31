package com.mrikso.anitube.app.ui.collections;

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

import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.adapters.CollectionsPagingAdapter;
import com.mrikso.anitube.app.adapters.MoviesLoadStateAdapter;
import com.mrikso.anitube.app.databinding.FragmentCollectionsBinding;
import com.mrikso.anitube.app.model.CollectionModel;
import com.mrikso.anitube.app.model.UserModel;
import com.mrikso.anitube.app.utils.AdaptiveLayoutUtils;
import com.mrikso.anitube.app.utils.ParserUtils;
import com.mrikso.anitube.app.utils.PreferencesHelper;
import com.mrikso.anitube.app.utils.ViewUtils;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class CollectionsFragment extends Fragment {

    private FragmentCollectionsBinding binding;
    private CollectionsFragmentViewModel viewModel;
    private CollectionsPagingAdapter collectionPagingAdapter;
    private String profileLink;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(CollectionsFragmentViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCollectionsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@Nullable View view, @Nullable Bundle bundle) {
        super.onViewCreated(view, bundle);
        initViews();
        initObservers();
    }

    private void initViews() {
        collectionPagingAdapter = new CollectionsPagingAdapter();
        collectionPagingAdapter.setOnItemClickListener(this::openCollectionDetailsFragment);
        collectionPagingAdapter.addLoadStateListener(combinedLoadStates -> {
            if (binding == null) {
                return null;
            }
            LoadState refreshLoadState = combinedLoadStates.getRefresh();
            LoadState appendLoadState = combinedLoadStates.getAppend();
            if (refreshLoadState instanceof LoadState.Loading) {
                binding.container.setVisibility(View.GONE);
                binding.loadStateLayout.getRoot().setVisibility(View.VISIBLE);
                binding.loadStateLayout.progressBar.setVisibility(View.VISIBLE);
                binding.loadStateLayout.errorLayout.setVisibility(View.GONE);
            }
            if (refreshLoadState instanceof LoadState.NotLoading) {
                if (refreshLoadState.getEndOfPaginationReached() && collectionPagingAdapter.getItemCount() < 1) {
                    showNoDataState();
                } else {
                    binding.container.setVisibility(View.VISIBLE);
                    binding.loadStateLayout.getRoot().setVisibility(View.GONE);
                    binding.loadStateLayout.progressBar.setVisibility(View.GONE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.GONE);
                }
            } else if (refreshLoadState instanceof LoadState.Error) {
                binding.loadStateLayout.getRoot().setVisibility(View.VISIBLE);
                binding.loadStateLayout.progressBar.setVisibility(View.GONE);
                binding.container.setVisibility(View.GONE);
                binding.loadStateLayout.errorLayout.setVisibility(View.VISIBLE);
                binding.loadStateLayout.repeat.setOnClickListener(v -> collectionPagingAdapter.retry());
                LoadState.Error loadStateError = (LoadState.Error) refreshLoadState;
                binding.loadStateLayout.errorMessage.setText(
                        loadStateError.getError().getLocalizedMessage());
            }
            if (!(refreshLoadState instanceof LoadState.Loading) && appendLoadState instanceof LoadState.NotLoading) {
                if (appendLoadState.getEndOfPaginationReached() && collectionPagingAdapter.getItemCount() < 1) {
                    showNoDataState();
                }
            }
            return null;
        });
        binding.collectionsRv.setLayoutManager(AdaptiveLayoutUtils.createPagingLayoutManager(
                requireContext(), R.integer.grid_columns_collections, collectionPagingAdapter));

        binding.collectionsRv.setAdapter(collectionPagingAdapter.withLoadStateFooter(new MoviesLoadStateAdapter(v -> {
            collectionPagingAdapter.retry();
        })));

        binding.swipeRefreshLayout.setOnRefreshListener(() -> {
            collectionPagingAdapter.refresh();
            binding.swipeRefreshLayout.setRefreshing(false);
        });

        binding.layoutToolbar.searchBtn.setOnClickListener(v -> openSearchFragment());
        binding.layoutToolbar.searchCardView.setOnClickListener(v -> openSearchFragment());
        binding.layoutToolbar.profileAvatar.setOnClickListener(v -> openProfileFragment());
    }

    private void openCollectionDetailsFragment(final CollectionModel collection) {
        CollectionsFragmentDirections.ActionNavCollectionsToNavCollectionDetail action =
                CollectionsFragmentDirections.actionNavCollectionsToNavCollectionDetail(collection);
        Navigation.findNavController(requireView()).navigate(action);
    }

    private void showNoDataState() {
        binding.loadStateLayout.ivIcon.setImageResource(R.drawable.image_no_data);
        binding.loadStateLayout.errorMessageTitle.setText(R.string.state_no_data);
        binding.loadStateLayout.errorMessage.setText(R.string.state_no_data_collection_desc);

        binding.content.setVisibility(View.GONE);
        binding.loadStateLayout.progressBar.setVisibility(View.GONE);
        binding.loadStateLayout.buttonLl.setVisibility(View.GONE);
        binding.loadStateLayout.errorLayout.setVisibility(View.VISIBLE);
    }

    private void showNoNetworkState() {
        if (binding != null) {
            binding.container.setVisibility(View.GONE);
            binding.loadStateLayout.getRoot().setVisibility(View.VISIBLE);
            binding.loadStateLayout.progressBar.setVisibility(View.GONE);
            binding.loadStateLayout.errorLayout.setVisibility(View.VISIBLE);
            binding.loadStateLayout.errorMessage.setText(R.string.error_load);
            binding.loadStateLayout.repeat.setOnClickListener(v -> {
                viewModel.loadData();
            });
        }
    }

    private void initObservers() {
        viewModel.getLoadState().observe(getViewLifecycleOwner(), state -> {
            if (state == com.mrikso.anitube.app.model.LoadState.NO_NETWORK) {
                showNoNetworkState();
            }
        });
        viewModel.getCollectionPagingData().observe(getViewLifecycleOwner(), results -> {
            if (binding != null) {
                if (results != null) {
                    showCollectionsList(results);
                } else {
                    binding.loadStateLayout.errorLayout.setVisibility(View.VISIBLE);
                }
            }
        });

        viewModel.getUserData().observe(getViewLifecycleOwner(), this::setUserData);
    }

    private void showCollectionsList(final PagingData<CollectionModel> results) {
        collectionPagingAdapter.submitData(getLifecycle(), results);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        collectionPagingAdapter = null;
    }

    private void openSearchFragment() {
        Navigation.findNavController(requireView()).navigate(R.id.nav_search);
    }

    private void openProfileFragment() {
        if (PreferencesHelper.getInstance().isLogin()) {
            CollectionsFragmentDirections.ActionNavCollectionsToNavProfile action =
                    CollectionsFragmentDirections.actionNavCollectionsToNavProfile(profileLink);
            Navigation.findNavController(requireView()).navigate(action);
        } else {
            Navigation.findNavController(requireView()).navigate(R.id.nav_login);
        }
    }

    private void setUserData(UserModel data) {
        if (data != null && !Strings.isNullOrEmpty(data.getUserName())) {
            profileLink = data.getUserUrl();
            ViewUtils.loadImage(binding.layoutToolbar.profileAvatar, ParserUtils.normalizeUrl(ParserUtils.loadSmartphoneNoAvatar(data.getUserAvatar())));
        } else {
            profileLink = null;
            binding.layoutToolbar.profileAvatar.setImageResource(R.drawable.ic_person);
        }
    }
}
