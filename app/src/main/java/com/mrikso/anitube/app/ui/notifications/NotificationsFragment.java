package com.mrikso.anitube.app.ui.notifications;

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

import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.adapters.NotificationsAdapter;
import com.mrikso.anitube.app.databinding.FragmentNotificationsBinding;
import com.mrikso.anitube.app.model.NotificationModel;
import com.mrikso.anitube.app.utils.DialogUtils;
import com.mrikso.anitube.app.utils.PreferencesHelper;
import com.mrikso.anitube.app.utils.ViewUtils;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class NotificationsFragment extends Fragment implements NotificationsAdapter.OnNotificationClickListener {

    private NotificationsViewModel viewModel;
    private FragmentNotificationsBinding binding;
    private NotificationsAdapter adapter;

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
        binding.loadStateLayout.repeat.setOnClickListener(v -> viewModel.loadNotifications());
        binding.toolbar.setNavigationOnClickListener(v -> Navigation.findNavController(requireView()).popBackStack());

        if (PreferencesHelper.getInstance().isLogin()) {
            binding.toolbar.inflateMenu(R.menu.notifications_menu);
            binding.toolbar.setOnMenuItemClickListener(item -> {
                int id = item.getItemId();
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
                }
                return false;
            });
        }

        adapter = new NotificationsAdapter(this);
        binding.recyclerViewNotifications.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewNotifications.setAdapter(adapter);

        binding.swipeRefreshLayout.setOnRefreshListener(() -> {
            viewModel.loadNotifications();
            binding.swipeRefreshLayout.setRefreshing(false);
        });
    }

    private void initObservers() {
        viewModel.getLoadState().observe(getViewLifecycleOwner(), loadState -> {
            if (loadState == null)
                return;

            switch (loadState) {
                case LOADING:
                    binding.loadStateLayout.progressBar.setVisibility(View.VISIBLE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.GONE);
                    break;
                case DONE:
                    binding.loadStateLayout.progressBar.setVisibility(View.GONE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.GONE);
                    break;
                case ERROR:
                case NO_NETWORK:
                    binding.loadStateLayout.progressBar.setVisibility(View.GONE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.VISIBLE);
                    break;
            }
        });

        viewModel.getNotifications().observe(getViewLifecycleOwner(), list -> {
            if (!PreferencesHelper.getInstance().isLogin()) {
                binding.recyclerViewNotifications.setVisibility(View.GONE);
                binding.layoutEmpty.setVisibility(View.VISIBLE);
                binding.tvEmptyMessage.setText(R.string.need_login);
                return;
            }

            if (list == null || list.isEmpty()) {
                binding.recyclerViewNotifications.setVisibility(View.GONE);
                binding.layoutEmpty.setVisibility(View.VISIBLE);
                binding.tvEmptyMessage.setText(R.string.no_notifications);
            } else {
                binding.layoutEmpty.setVisibility(View.GONE);
                binding.recyclerViewNotifications.setVisibility(View.VISIBLE);
                adapter.submitList(list);
            }
        });
    }

    @Override
    public void onItemClick(NotificationModel model) {
        if (model == null)
            return;
        viewModel.markRead(model);

        if (!Strings.isNullOrEmpty(model.getTargetUrl())) {
            NotificationsFragmentDirections.ActionNavNotificationsToNavDetailsAnimeInfo animeInfo
                    = NotificationsFragmentDirections.actionNavNotificationsToNavDetailsAnimeInfo(model.getTargetUrl());
            Navigation.findNavController(requireView()).navigate(animeInfo);
        }
    }

    @Override
    public void onDeleteClick(NotificationModel model) {
        if (model != null) {
            viewModel.deleteNotification(model);
        }
    }
}
