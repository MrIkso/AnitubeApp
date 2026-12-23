package com.mrikso.anitube.app.utils;

import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.databinding.LoadStateLayoutBinding;
import com.mrikso.anitube.app.model.LoadState;

public class LoadStateHelper {

    private final LoadStateLayoutBinding binding;
    private final View contentView;
    private Runnable onRetryListener;

    public LoadStateHelper(@NonNull LoadStateLayoutBinding binding, @NonNull View contentView) {
        this.binding = binding;
        this.contentView = contentView;
    }

    public void setOnRetryListener(Runnable onRetryListener) {
        this.onRetryListener = onRetryListener;
        if (binding.repeat != null) {
            binding.repeat.setOnClickListener(v -> {
                if (this.onRetryListener != null) {
                    this.onRetryListener.run();
                }
            });
        }
    }

    public void showLoading() {
        if (contentView != null)
            contentView.setVisibility(View.GONE);
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.errorLayout.setVisibility(View.GONE);
    }

    public void showContent() {
        if (contentView != null)
            contentView.setVisibility(View.VISIBLE);
        binding.progressBar.setVisibility(View.GONE);
        binding.errorLayout.setVisibility(View.GONE);
    }

    public void showError(String errorMessage) {
        if (contentView != null)
            contentView.setVisibility(View.GONE);
        binding.progressBar.setVisibility(View.GONE);
        binding.errorLayout.setVisibility(View.VISIBLE);

        binding.ivIcon.setImageResource(R.drawable.image_error);
        binding.errorMessageTitle.setText(R.string.oh_something_went_wrong);
        if (errorMessage != null && !errorMessage.isEmpty()) {
            binding.errorMessage.setText(errorMessage);
        } else {
            binding.errorMessage.setText(R.string.error_load);
        }
        binding.buttonLl.setVisibility(onRetryListener != null ? View.VISIBLE : View.GONE);
    }

    public void showError(@StringRes int messageRes) {
        showError(binding.getRoot().getContext().getString(messageRes));
    }

    public void showEmpty(@StringRes int titleRes, @StringRes int messageRes, @DrawableRes int iconRes) {
        if (contentView != null)
            contentView.setVisibility(View.GONE);
        binding.progressBar.setVisibility(View.GONE);
        binding.errorLayout.setVisibility(View.VISIBLE);

        binding.ivIcon.setImageResource(iconRes != 0 ? iconRes : R.drawable.image_no_data);
        binding.errorMessageTitle.setText(titleRes != 0 ? titleRes : R.string.state_no_data);
        binding.errorMessage.setText(messageRes);
        binding.buttonLl.setVisibility(View.GONE);
    }

    public void showEmpty(@StringRes int messageRes) {
        showEmpty(R.string.state_no_data, messageRes, R.drawable.image_no_data);
    }

    public void updateState(LoadState state, boolean isEmpty, @StringRes int emptyMessageRes) {
        if (state == null)
            return;
        switch (state) {
            case LOADING:
                showLoading();
                break;
            case DONE:
                if (isEmpty) {
                    showEmpty(emptyMessageRes);
                } else {
                    showContent();
                }
                break;
            case ERROR:
            case NO_NETWORK:
                showError(R.string.error_load);
                break;
        }
    }
}
