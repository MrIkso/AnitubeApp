package com.mrikso.anitube.app.ui.notifications;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.adapters.NotificationsAdapter;
import com.mrikso.anitube.app.databinding.FragmentNotificationsBinding;
import com.mrikso.anitube.app.model.NotificationModel;
import com.mrikso.anitube.app.utils.AdaptiveLayoutUtils;
import com.mrikso.anitube.app.utils.DialogUtils;
import com.mrikso.anitube.app.utils.LoadStateHelper;
import com.mrikso.anitube.app.utils.PreferencesHelper;
import com.mrikso.anitube.app.utils.ViewUtils;

import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class NotificationsFragment extends Fragment implements NotificationsAdapter.OnNotificationClickListener {

    private NotificationsViewModel viewModel;
    private FragmentNotificationsBinding binding;
    private NotificationsAdapter adapter;
    private LoadStateHelper loadStateHelper;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(NotificationsViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentNotificationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews();
        initObservers();

        viewModel.loadNotifications();
    }

    private void initViews() {
        loadStateHelper = new LoadStateHelper(binding.loadStateLayout, binding.swipeRefreshLayout);
        loadStateHelper.setOnRetryListener(() -> viewModel.loadNotifications());

        binding.toolbar.setNavigationOnClickListener(v -> Navigation.findNavController(requireView()).popBackStack());

        if (PreferencesHelper.getInstance().isLogin()) {
            binding.toolbar.inflateMenu(R.menu.notifications_menu);
            binding.toolbar.setOnMenuItemClickListener(item -> handleMenuItemClick(item.getItemId()));
        }

        adapter = new NotificationsAdapter(this);
        binding.recyclerViewNotifications.setLayoutManager(
                AdaptiveLayoutUtils.createVerticalLayoutManager(requireContext(), R.integer.grid_columns_notifications));
        binding.recyclerViewNotifications.setAdapter(adapter);

        binding.swipeRefreshLayout.setOnRefreshListener(() -> {
            viewModel.loadNotifications();
            binding.swipeRefreshLayout.setRefreshing(false);
        });
    }

    private boolean handleMenuItemClick(@IdRes int id) {
        if (id == R.id.action_mark_all_read) {
            viewModel.markAllRead();
            ViewUtils.showSnackbar(requireActivity(), R.string.notifications_marked_all_read);
            return true;
        } else if (id == R.id.action_delete_all) {
            DialogUtils.showConfirmation(
                    requireContext(),
                    R.string.dialog_confirm_title,
                    R.string.notifications_deleted_all,
                    () -> {
                        viewModel.deleteAll();
                        ViewUtils.showSnackbar(requireActivity(), R.string.notifications_deleted_all);
                    }
            );
            return true;
        } else if (id == R.id.action_my_subscription) {
            Navigation.findNavController(requireView()).navigate(NotificationsFragmentDirections.actionNavNotificationsToNavMySubscriptions());
            return true;
        } else if (id == R.id.action_all_notifications) {
            Navigation.findNavController(requireView()).navigate(NotificationsFragmentDirections.actionNavNotificationsToNavAllNotifications());
            return true;
        }
        return false;
    }

    private void initObservers() {
        viewModel.getLoadState().observe(getViewLifecycleOwner(), state -> {
            if (state == null) return;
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
        });

        viewModel.getNotifications().observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            if (viewModel.getLoadState().getValue() == com.mrikso.anitube.app.model.LoadState.DONE) {
                updateContentOrEmpty();
            }
        });
    }

    private void updateContentOrEmpty() {
        if (!PreferencesHelper.getInstance().isLogin()) {
            loadStateHelper.showEmpty(R.string.need_login);
            return;
        }
        List<NotificationModel> list = viewModel.getNotifications().getValue();
        if (list == null || list.isEmpty()) {
            loadStateHelper.showEmpty(R.string.no_notifications);
        } else {
            loadStateHelper.showContent();
        }
    }

    @Override
    public void onItemClick(NotificationModel model) {
        if (model == null)
            return;
        viewModel.markRead(model);

        if (!Strings.isNullOrEmpty(model.getAnimeUrl())) {
            NotificationsFragmentDirections.ActionNavNotificationsToNavDetailsAnimeInfo animeInfo
                    = NotificationsFragmentDirections.actionNavNotificationsToNavDetailsAnimeInfo(model.getAnimeUrl());
            Navigation.findNavController(requireView()).navigate(animeInfo);
        }
    }

    @Override
    public void onToggleReadClick(NotificationModel model) {
        if (model != null) {
            viewModel.toggleRead(model);
        }
    }

    @Override
    public void onDeleteClick(NotificationModel model) {
        if (model != null) {
            viewModel.deleteNotification(model);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
