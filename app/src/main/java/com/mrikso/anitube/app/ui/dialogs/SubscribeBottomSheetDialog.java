package com.mrikso.anitube.app.ui.dialogs;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.adapters.SubscribeTeamsAdapter;
import com.mrikso.anitube.app.databinding.DialogSubscribeAdvancedBinding;
import com.mrikso.anitube.app.model.subscription.SubscribeTeamModel;
import com.mrikso.anitube.app.model.subscription.TeamSegment;
import com.mrikso.anitube.app.ui.detail.DetailsAnimeFragmentViewModel;
import com.mrikso.anitube.app.ui.dialogs.base.RoundedBottomSheetDialogFragment;
import com.mrikso.anitube.app.utils.ViewUtils;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

public class SubscribeBottomSheetDialog extends RoundedBottomSheetDialogFragment {
    public static final String TAG = "SubscribeBottomSheetDialog";
    private static final String ARG_ANIME_ID = "anime_id";
    private static final String ARG_ACTIVE_SUB = "active_sub";

    private int animeId;
    private String activeSubscriptionValue = "none";
    private DetailsAnimeFragmentViewModel viewModel;
    private final CompositeDisposable disposables = new CompositeDisposable();

    private DialogSubscribeAdvancedBinding binding;
    private SubscribeTeamsAdapter teamsAdapter;
    private boolean isAdvancedLoaded = false;

    public interface OnSubscribeChangedListener {
        void onSubscribeChanged(boolean isSubscribed);
    }

    private OnSubscribeChangedListener listener;

    public static SubscribeBottomSheetDialog newInstance(int animeId, String activeSubscriptionValue) {
        SubscribeBottomSheetDialog dialog = new SubscribeBottomSheetDialog();
        Bundle args = new Bundle();
        args.putInt(ARG_ANIME_ID, animeId);
        args.putString(ARG_ACTIVE_SUB, activeSubscriptionValue);
        dialog.setArguments(args);
        return dialog;
    }

    public void setListener(OnSubscribeChangedListener listener) {
        this.listener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            animeId = getArguments().getInt(ARG_ANIME_ID);
            activeSubscriptionValue = getArguments().getString(ARG_ACTIVE_SUB, "none");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogSubscribeAdvancedBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(DetailsAnimeFragmentViewModel.class);

        binding.btnClose.setOnClickListener(v -> dismiss());

        teamsAdapter = new SubscribeTeamsAdapter(this::setTeamSubscription);
        binding.recyclerTeams.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerTeams.setAdapter(teamsAdapter);

        binding.chipSubNone.setOnClickListener(v -> setGlobalSubscription("none"));
        binding.chipSubAll.setOnClickListener(v -> setGlobalSubscription("all"));
        binding.chipSubSub.setOnClickListener(v -> setGlobalSubscription("sub"));
        binding.chipSubOzv.setOnClickListener(v -> setGlobalSubscription("ozv"));

        binding.btnToggleAdvanced.setOnClickListener(v -> {
            boolean isVisible = binding.layoutAdvancedContainer.getVisibility() == View.VISIBLE;
            binding.layoutAdvancedContainer.setVisibility(isVisible ? View.GONE : View.VISIBLE);
            binding.btnToggleAdvanced.setIconResource(isVisible ? R.drawable.ic_down : R.drawable.ic_up);

            if (!isVisible && !isAdvancedLoaded) {
                loadSubscribeOptions();
            }
        });

        updateGlobalSelection(activeSubscriptionValue);
    }

    private void updateGlobalSelection(String val) {
        if ("none".equals(val)) {
            binding.chipSubNone.setChecked(true);
        } else if ("all".equals(val)) {
            binding.chipSubAll.setChecked(true);
        } else if ("sub".equals(val)) {
            binding.chipSubSub.setChecked(true);
            binding.layoutAdvancedContainer.setVisibility(View.VISIBLE);
            binding.btnToggleAdvanced.setIconResource(R.drawable.ic_up);
        } else if ("ozv".equals(val)) {
            binding.chipSubOzv.setChecked(true);
            binding.layoutAdvancedContainer.setVisibility(View.VISIBLE);
            binding.btnToggleAdvanced.setIconResource(R.drawable.ic_up);
        }
    }

    private void setGlobalSubscription(String value) {
        disposables.add(viewModel.setAnimeTeamSubscription(animeId, "*", value)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    if (response != null && !Strings.isNullOrEmpty(response.getStatus())) {
                        boolean isSub = !value.equals("none");
                        if (listener != null) {
                            listener.onSubscribeChanged(isSub);
                        }
                        dismiss();
                        ViewUtils.showSnackbar(requireActivity(), isSub ? R.string.subscribed_success : R.string.unsubscribed_success);
                    } else {
                        ViewUtils.showSnackbar(requireActivity(), R.string.oh_something_went_wrong);
                    }
                }, throwable -> {
                    ViewUtils.showSnackbar(requireActivity(), R.string.oh_something_went_wrong);
                }));
    }

    private void loadSubscribeOptions() {
        binding.progressTeams.setVisibility(View.VISIBLE);
        disposables.add(viewModel.getSubscribeOptions(animeId)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    binding.progressTeams.setVisibility(View.GONE);
                    if (response != null && response.isStatus() && !Strings.isNullOrEmpty(response.getHtml())) {
                        isAdvancedLoaded = true;
                        parseAndShowTeamsHtml(response.getHtml());
                    } else {
                        teamsAdapter.submitList(new ArrayList<>());
                    }
                }, throwable -> {
                    binding.progressTeams.setVisibility(View.GONE);
                    teamsAdapter.submitList(new ArrayList<>());
                }));
    }

    private void parseAndShowTeamsHtml(String html) {
        Document doc = Jsoup.parse(html);
        Elements rows = doc.select(".subscribe-team-row");

        List<SubscribeTeamModel> teamModels = new ArrayList<>();
        for (Element row : rows) {
            Element nameElem = row.selectFirst(".subscribe-team-name");
            if (nameElem == null)
                continue;
            String teamName = nameElem.text();
            Elements buttons = row.select(".segmented-control button.segment");

            List<TeamSegment> segments = new ArrayList<>();
            for (Element btn : buttons) {
                String val = btn.attr("data-value");
                String label = btn.text();
                boolean isActive = btn.hasClass("active");
                segments.add(new TeamSegment(val, label, isActive));
            }
            teamModels.add(new SubscribeTeamModel(teamName, segments));
        }

        teamsAdapter.submitList(teamModels);
    }

    private void setTeamSubscription(String team, String value) {
        disposables.add(viewModel.setAnimeTeamSubscription(animeId, team, value)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    if (response != null && !Strings.isNullOrEmpty(response.getStatus())) {
                        ViewUtils.showSnackbar(requireActivity(), "Збережено для " + team);
                        if (listener != null) {
                            listener.onSubscribeChanged(true);
                        }
                        if (isAdvancedLoaded) {
                            loadSubscribeOptions();
                        }
                    } else {
                        ViewUtils.showSnackbar(requireActivity(), R.string.oh_something_went_wrong);
                    }
                }, throwable -> {
                    ViewUtils.showSnackbar(requireActivity(), R.string.oh_something_went_wrong);
                }));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        disposables.clear();
        viewModel = null;
    }
}
