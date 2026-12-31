package com.mrikso.anitube.app.ui.all_notifications;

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

import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.adapters.NotificationsPagingAdapter;
import com.mrikso.anitube.app.databinding.FragmentAllNotificationsBinding;
import com.mrikso.anitube.app.model.NotificationModel;
import com.mrikso.anitube.app.utils.AdaptiveLayoutUtils;
import com.mrikso.anitube.app.utils.LoadStateHelper;
import com.mrikso.anitube.app.utils.PreferencesHelper;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AllNotificationsFragment extends Fragment implements NotificationsPagingAdapter.OnNotificationClickListener {

    private AllNotificationsViewModel viewModel;
    private NotificationsPagingAdapter adapter;
    private FragmentAllNotificationsBinding binding;
    private LoadStateHelper loadStateHelper;
    private String currentCategory = "";

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AllNotificationsViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAllNotificationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews();
        initObservers();

        viewModel.loadNotifications(currentCategory);
    }

    private void initViews() {
        loadStateHelper = new LoadStateHelper(binding.loadStateLayout, binding.swipeRefreshLayout);
        loadStateHelper.setOnRetryListener(() -> viewModel.loadNotifications(currentCategory));

        binding.toolbar.setNavigationOnClickListener(v -> Navigation.findNavController(requireView()).popBackStack());

        adapter = new NotificationsPagingAdapter(this);
        binding.recyclerViewAllNotifications.setLayoutManager(
                AdaptiveLayoutUtils.createVerticalLayoutManager(requireContext(), R.integer.grid_columns_notifications));
        binding.recyclerViewAllNotifications.setAdapter(adapter);

        adapter.addLoadStateListener(combinedLoadStates -> {
            LoadState refreshLoadState = combinedLoadStates.getRefresh();
            if (refreshLoadState instanceof LoadState.Loading) {
                loadStateHelper.showLoading();
            } else if (refreshLoadState instanceof LoadState.NotLoading) {
                if (adapter.getItemCount() < 1) {
                    if (!PreferencesHelper.getInstance().isLogin()) {
                        loadStateHelper.showEmpty(R.string.need_login);
                    } else {
                        loadStateHelper.showEmpty(R.string.no_notifications);
                    }
                } else {
                    loadStateHelper.showContent();
                }
            } else if (refreshLoadState instanceof LoadState.Error) {
                loadStateHelper.showError(((LoadState.Error) refreshLoadState).getError().getLocalizedMessage());
            }
            return null;
        });

        binding.swipeRefreshLayout.setOnRefreshListener(() -> {
            adapter.refresh();
            binding.swipeRefreshLayout.setRefreshing(false);
        });

        binding.chipCatAll.setOnClickListener(v -> {
            currentCategory = "";
            viewModel.loadNotifications(currentCategory);
        });
        binding.chipCatUnread.setOnClickListener(v -> {
            currentCategory = "unread";
            viewModel.loadNotifications(currentCategory);
        });
        binding.chipCatReleases.setOnClickListener(v -> {
            currentCategory = "releases";
            viewModel.loadNotifications(currentCategory);
        });
        binding.chipCatSystem.setOnClickListener(v -> {
            currentCategory = "system";
            viewModel.loadNotifications(currentCategory);
        });
    }

    private void initObservers() {
        viewModel.getNotificationsPagingData().observe(getViewLifecycleOwner(), pagingData -> {
            if (!PreferencesHelper.getInstance().isLogin()) {
                loadStateHelper.showEmpty(R.string.need_login);
                return;
            }

            adapter.submitData(getLifecycle(), pagingData);
        });
    }

    @Override
    public void onItemClick(NotificationModel model) {
        if (model == null) return;
        viewModel.markRead(model);

        if (!Strings.isNullOrEmpty(model.getAnimeUrl())) {
            AllNotificationsFragmentDirections.ActionNavAllNotificationsToNavDetailsAnimeInfo detailsAnimeInfo
                    = AllNotificationsFragmentDirections.actionNavAllNotificationsToNavDetailsAnimeInfo(model.getAnimeUrl());
            Navigation.findNavController(requireView()).navigate(detailsAnimeInfo);
        }
    }

    @Override
    public void onToggleReadClick(NotificationModel model) {
        if (model != null) {
            viewModel.toggleRead(model);
            //adapter.refresh();
        }
    }

    @Override
    public void onDeleteClick(NotificationModel model) {
        if (model != null) {
            viewModel.deleteNotification(model);
            //adapter.refresh();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
