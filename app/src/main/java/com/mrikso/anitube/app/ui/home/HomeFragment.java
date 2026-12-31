package com.mrikso.anitube.app.ui.home;

import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.android.material.color.MaterialColors;
import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.adapters.ActionListAdapter;
import com.mrikso.anitube.app.adapters.AnimeCarouselAdapter;
import com.mrikso.anitube.app.adapters.BaseAnimeAdapter;
import com.mrikso.anitube.app.adapters.CollectionsAdapter;
import com.mrikso.anitube.app.adapters.ReleaseAnimeAdapter;
import com.mrikso.anitube.app.databinding.FragmentHomeBinding;
import com.mrikso.anitube.app.model.UserModel;
import com.mrikso.anitube.app.network.ApiClient;
import com.mrikso.anitube.app.utils.AdaptiveLayoutUtils;
import com.mrikso.anitube.app.utils.AutoScrollHelper;
import com.mrikso.anitube.app.utils.DotsIndicatorDecoration;
import com.mrikso.anitube.app.utils.ParserUtils;
import com.mrikso.anitube.app.utils.PreferencesHelper;
import com.mrikso.anitube.app.utils.TvFocusUtils;
import com.mrikso.anitube.app.utils.ViewUtils;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class HomeFragment extends Fragment
        implements AnimeCarouselAdapter.OnItemClickListener,
        BaseAnimeAdapter.OnItemClickListener,
        ReleaseAnimeAdapter.OnItemClickListener {
    private final String TAG = "HomeFragment";
    private HomeFragmentViewModel viewModel;
    private FragmentHomeBinding binding;
    private AnimeCarouselAdapter carouselAdapter;
    private BaseAnimeAdapter bestAnimeAdapter;
    private ReleaseAnimeAdapter releaseAnimeAdapter;
    private CollectionsAdapter collectionsAdapter;
    private ActionListAdapter actionListAdapter;
    private String profileLink;

    private AutoScrollHelper autoScrollHelper;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        //    Log.i(TAG, "onCreate");
        viewModel = new ViewModelProvider(requireActivity()).get(HomeFragmentViewModel.class);
        viewModel.loadHome();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.fetchBadgeCount();
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@Nullable View view, @Nullable Bundle bundle) {
        super.onViewCreated(view, bundle);
        initViews();
        initAnimeList();
        initListeners();
        initObservers();
        //  Log.i(TAG, "onViewCreated");
    }

    private void initViews() {
        carouselAdapter = new AnimeCarouselAdapter();
        carouselAdapter.setOnItemClickListener(this);
        bestAnimeAdapter = new BaseAnimeAdapter();
        bestAnimeAdapter.setOnItemClickListener(this);
        releaseAnimeAdapter = new ReleaseAnimeAdapter();
        releaseAnimeAdapter.setOnItemClickListener(this);
        collectionsAdapter = new CollectionsAdapter();
        collectionsAdapter.setOnItemClickListener(collection -> {
            HomeFragmentDirections.ActionNavHomeToNavCollectionDetail action =
                    HomeFragmentDirections.actionNavHomeToNavCollectionDetail(collection);
            Navigation.findNavController(requireView()).navigate(action);
        });

        initCarouselBackgrounds();

        LinearLayoutManager carouselLayoutManager = new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false);
        RecyclerView mNowShowingRecyclerView = binding.interestingLayout.carouselRecyclerView;
        mNowShowingRecyclerView.setLayoutManager(carouselLayoutManager);
        mNowShowingRecyclerView.setAdapter(carouselAdapter);

        mNowShowingRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                updateParallax();
            }
        });

        final int radius = getResources().getDimensionPixelSize(R.dimen.dots_radius);
        final int dotsHeight = getResources().getDimensionPixelSize(R.dimen.dots_height);
        final int color = MaterialColors.getColor(requireContext(), androidx.appcompat.R.attr.colorPrimary, null);
        final int colorInactive = MaterialColors.getColor(requireContext(), androidx.appcompat.R.attr.colorAccent, null);
        mNowShowingRecyclerView.addItemDecoration(new DotsIndicatorDecoration(radius, radius * 2, dotsHeight, colorInactive, color));


        /*SnapHelper snapHelper = new PagerSnapHelper();
        snapHelper.attachToRecyclerView(mNowShowingRecyclerView);
        mNowShowingRecyclerView.smoothScrollBy(5, 0);
*/

        binding.bestAnimeLayout.bestAnimeRecyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.bestAnimeLayout.bestAnimeRecyclerView.setAdapter(bestAnimeAdapter);

        binding.newCollectionLayout.collectionsRecyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.newCollectionLayout.collectionsRecyclerView.setAdapter(collectionsAdapter);

        binding.newAnimeLayout.newAnimeRecyclerView.setLayoutManager(
                AdaptiveLayoutUtils.createVerticalLayoutManager(requireContext(), R.integer.grid_columns_home_new_anime));
        binding.newAnimeLayout.newAnimeRecyclerView.setAdapter(releaseAnimeAdapter);

        // Initialize AutoScrollHelper with a 10-second interval (like on the website)
        autoScrollHelper = new AutoScrollHelper(mNowShowingRecyclerView, 10000);
        autoScrollHelper.startAutoScroll();

        binding.swipeRefreshLayout.setOnRefreshListener(() -> {
            viewModel.reloadHome();
            binding.swipeRefreshLayout.setRefreshing(false);
        });
        binding.layoutToolbar.notificationsBtn.setOnClickListener((v) -> openNotificationsFragment());
    }

    private void updateParallax() {
        if (binding == null || binding.interestingLayout.carouselRecyclerView == null) return;
        RecyclerView rv = binding.interestingLayout.carouselRecyclerView;
        for (int i = 0; i < rv.getChildCount(); i++) {
            View child = rv.getChildAt(i);
            RecyclerView.ViewHolder rawHolder = rv.getChildViewHolder(child);
            if (rawHolder instanceof AnimeCarouselAdapter.ViewHolder) {
                AnimeCarouselAdapter.ViewHolder holder = (AnimeCarouselAdapter.ViewHolder) rawHolder;

                // Safe check for adapter position to avoid inconsistency crashes during scroll
                if (holder.getBindingAdapterPosition() == RecyclerView.NO_POSITION) continue;

                // Offset is relative to the screen center
                float offset = child.getLeft();
                holder.setOffset(-offset);

                // Opacity
                int centerX = rv.getWidth() / 2;
                if (centerX <= 0) continue;
                
                int childCenterX = (child.getLeft() + child.getRight()) / 2;
                int centerOffset = Math.abs(centerX - childCenterX);
                float alpha = 1.0f - (float) centerOffset / centerX;
                child.setAlpha(Math.max(0.6f, alpha));
            }
        }
    }

    private void initCarouselBackgrounds() {
        Glide.with(this)
                .asBitmap()
                .load(ApiClient.ANIME_CAROUSEL_BG_URL)
                .into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                        if (carouselAdapter != null) {
                            carouselAdapter.setTiledBitmap(resource);
                        }
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {
                    }
                });
    }

    private void initListeners() {
        binding.loadStateLayout.repeat.setOnClickListener(v -> viewModel.reloadHome());
        binding.layoutToolbar.searchCardView.setOnClickListener(v -> openSearchFragment());
        binding.layoutToolbar.profileAvatar.setOnClickListener(v -> openProfileFragment());
        binding.newCollectionLayout.viewAllCollection.setOnClickListener(
                v -> Navigation.findNavController(requireView()).navigate(R.id.nav_collections));
    }

    private void initAnimeList() {
        actionListAdapter = new ActionListAdapter();
        actionListAdapter.setOnItemClickListener(this::onActionItemClicked);
        binding.layoutHomeAnimeList.animeListRv.setLayoutManager(
                AdaptiveLayoutUtils.createVerticalLayoutManager(requireContext(), R.integer.grid_columns_home_actions));
        binding.layoutHomeAnimeList.animeListRv.setAdapter(actionListAdapter);

        //  binding.layoutHomeAnimeList.animeListRv.setLayoutManager(
        //      new AutoFitGridLayoutManager(requireContext(), 2));

    }

    private void onActionItemClicked(int mode) {
        switch (mode) {
            case ActionMode.ACTION_MODE_YEARS:
                openSimpleFragment(true);
                break;
            case ActionMode.ACTION_MODE_GENRES:
                openSimpleFragment(false);
                break;
            case ActionMode.ACTION_MODE_RANDOM_ANIME:
                openDetailsFragment(ApiClient.RANDOM_ANIME_URl);
                break;
            case ActionMode.ACTION_MODE_LAST_24H_ANIME:
                openLast24hFragment();
                break;
        }
    }

    private void initObservers() {
        viewModel.getLoadState().observe(getViewLifecycleOwner(), result -> {
            switch (result) {
                case ERROR:
                    binding.homeContent.setVisibility(View.GONE);
                    binding.loadStateLayout.progressBar.setVisibility(View.GONE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.VISIBLE);
                    TvFocusUtils.focusFirst(binding.loadStateLayout.errorLayout);
                    break;
                case LOADING:
                    binding.homeContent.setVisibility(View.GONE);
                    binding.loadStateLayout.progressBar.setVisibility(View.VISIBLE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.GONE);
                    break;
                case DONE:
                    binding.loadStateLayout.progressBar.setVisibility(View.GONE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.GONE);
                    binding.homeContent.setVisibility(View.VISIBLE);
                    TvFocusUtils.focusFirst(binding.homeContent);
                    break;
                case NO_NETWORK:
                    binding.homeContent.setVisibility(View.GONE);
                    binding.loadStateLayout.progressBar.setVisibility(View.GONE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.VISIBLE);
                    binding.loadStateLayout.errorMessage.setText(R.string.error_load);
                    TvFocusUtils.focusFirst(binding.loadStateLayout.errorLayout);
                    break;
            }
        });

        viewModel.getInteresingAnime().observe(getViewLifecycleOwner(), results -> {
            if (results != null && !results.isEmpty()) {
                carouselAdapter.submitList(results, () -> {
                    if (results.size() > 1) {
                        int middle = (Integer.MAX_VALUE / 2);
                        int startPosition = middle - (middle % results.size());
                        binding.interestingLayout.carouselRecyclerView.scrollToPosition(startPosition);
                        // Trigger initial parallax
                        binding.interestingLayout.carouselRecyclerView.post(this::updateParallax);
                    }
                });
            }
        });

        viewModel.getBestAnime().observe(getViewLifecycleOwner(), results -> {
            if (results != null && !results.isEmpty()) {
                bestAnimeAdapter.submitList(results);
            }
        });
        viewModel.getNewAnime().observe(getViewLifecycleOwner(), results -> {
            if (results != null && !results.isEmpty()) {
                releaseAnimeAdapter.submitList(results);
            }
        });
        viewModel.getNewACollections().observe(getViewLifecycleOwner(), results -> {
            if (results != null && !results.isEmpty()) {
                collectionsAdapter.submitList(results);
            }
        });

        viewModel.getActionList().observe(getViewLifecycleOwner(), results -> {
            if (results != null && !results.isEmpty()) {
                actionListAdapter.submitList(results);
            }
        });
        viewModel.getUserData().observe(getViewLifecycleOwner(), this::setUserData);
        viewModel.getBadgeCount().observe(getViewLifecycleOwner(), v -> {
            if (v > 0) {
                binding.layoutToolbar.tvNotificationBadge.setText(String.valueOf(v));
                binding.layoutToolbar.tvNotificationBadge.setVisibility(View.VISIBLE);
            } else {
                binding.layoutToolbar.tvNotificationBadge.setVisibility(View.INVISIBLE);
            }
        });
    }

    @Override
    public void onBaseItemSelected(String link) {
        openDetailsFragment(link);
    }

    @Override
    public void onCarouselItemSelected(String link) {
        openDetailsFragment(link);
    }

    @Override
    public void onReleaseItemSelected(String link) {
        openDetailsFragment(link);
    }

    private void openDetailsFragment(String url) {
        HomeFragmentDirections.ActionNavHomeToNavDetailsAnimeInfo action =
                HomeFragmentDirections.actionNavHomeToNavDetailsAnimeInfo(url);
        Navigation.findNavController(requireView()).navigate(action);
    }

    private void openSearchFragment() {
        Navigation.findNavController(requireView()).navigate(R.id.nav_search);
    }

    private void openProfileFragment() {
        if (PreferencesHelper.getInstance().isLogin()) {
            HomeFragmentDirections.ActionNavHomeToNavProfile action =
                    HomeFragmentDirections.actionNavHomeToNavProfile(profileLink);
            Navigation.findNavController(requireView()).navigate(action);
        } else {
            Navigation.findNavController(requireView()).navigate(R.id.nav_login);
        }
    }

    private void openSimpleFragment(boolean isCallendar) {
        HomeFragmentDirections.ActionNavHomeToNavSimpleList action =
                HomeFragmentDirections.actionNavHomeToNavSimpleList(isCallendar);
        Navigation.findNavController(requireView()).navigate(action);
    }

    private void openLast24hFragment() {
        Navigation.findNavController(requireView())
                .navigate(HomeFragmentDirections.actionNavHomeToNavLast24hAnime());
    }

    private void openNotificationsFragment() {
        Navigation.findNavController(requireView())
                .navigate(HomeFragmentDirections.actionNavHomeToNavNotifications());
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        //stopAutoScrollCarousel();
        if (autoScrollHelper != null) {
            autoScrollHelper.stopAutoScroll();
        }
        binding.interestingLayout.carouselRecyclerView.setAdapter(null);
        binding = null;
        releaseAnimeAdapter = null;
        carouselAdapter = null;
        bestAnimeAdapter = null;
        actionListAdapter = null;
    }
}
