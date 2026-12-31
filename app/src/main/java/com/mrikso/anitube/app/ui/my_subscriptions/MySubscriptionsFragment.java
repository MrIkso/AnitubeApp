package com.mrikso.anitube.app.ui.my_subscriptions;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.adapters.MySubscriptionsAdapter;
import com.mrikso.anitube.app.databinding.FragmentMySubscriptionsBinding;
import com.mrikso.anitube.app.model.subscription.SubscriptionBadge;
import com.mrikso.anitube.app.model.subscription.SubscriptionModel;
import com.mrikso.anitube.app.utils.AdaptiveLayoutUtils;
import com.mrikso.anitube.app.utils.LoadStateHelper;
import com.mrikso.anitube.app.utils.PreferencesHelper;

import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MySubscriptionsFragment extends Fragment implements MySubscriptionsAdapter.OnSubscriptionClickListener {

    private MySubscriptionsViewModel viewModel;
    private MySubscriptionsAdapter adapter;
    private FragmentMySubscriptionsBinding binding;
    private LoadStateHelper loadStateHelper;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(MySubscriptionsViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMySubscriptionsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews();
        initObservers();

        viewModel.loadSubscriptions();
    }

    private void initViews() {
        loadStateHelper = new LoadStateHelper(binding.loadStateLayout, binding.swipeRefreshLayout);
        loadStateHelper.setOnRetryListener(() -> viewModel.loadSubscriptions());

        binding.toolbar.setNavigationOnClickListener(v -> Navigation.findNavController(requireView()).popBackStack());

        adapter = new MySubscriptionsAdapter(this);
        binding.recyclerViewSubscriptions.setLayoutManager(
                AdaptiveLayoutUtils.createVerticalLayoutManager(requireContext(), R.integer.grid_columns_wide_rows));
        binding.recyclerViewSubscriptions.setAdapter(adapter);

        binding.swipeRefreshLayout.setOnRefreshListener(() -> {
            viewModel.loadSubscriptions();
            binding.swipeRefreshLayout.setRefreshing(false);
        });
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

        viewModel.getSubscriptions().observe(getViewLifecycleOwner(), list -> {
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
        List<SubscriptionModel> list = viewModel.getSubscriptions().getValue();
        if (list == null || list.isEmpty()) {
            loadStateHelper.showEmpty(R.string.no_notifications);
        } else {
            loadStateHelper.showContent();
        }
    }

    @Override
    public void onItemClick(SubscriptionModel model) {
        if (model == null || Strings.isNullOrEmpty(model.getAnimeUrl())) {
            return;
        }
        MySubscriptionsFragmentDirections.ActionNavNotificationsToNavDetailsAnimeInfo detailsAnimeInfo
                = MySubscriptionsFragmentDirections.actionNavNotificationsToNavDetailsAnimeInfo(model.getAnimeUrl());
        Navigation.findNavController(requireView()).navigate(detailsAnimeInfo);
    }

    @Override
    public void onBadgeUnsubscribe(SubscriptionModel model, SubscriptionBadge badge) {
        if (model != null && badge != null) {
            viewModel.unsubscribe(model, badge);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
