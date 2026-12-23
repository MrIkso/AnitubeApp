package com.mrikso.anitube.app.ui.dialogs;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.ui.detail.DetailsAnimeFragmentViewModel;
import com.mrikso.anitube.app.utils.ViewUtils;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

public class SubscribeBottomSheetDialog extends BottomSheetDialogFragment {
    public static final String TAG = "SubscribeBottomSheetDialog";
    private static final String ARG_ANIME_ID = "anime_id";

    private int animeId;
    private DetailsAnimeFragmentViewModel viewModel;
    private final CompositeDisposable disposables = new CompositeDisposable();

    private MaterialButton btnSubNone;
    private MaterialButton btnSubAll;
    private MaterialButton btnToggleAdvanced;
    private LinearLayout layoutAdvancedContainer;
    private MaterialButton btnSubSub;
    private MaterialButton btnSubOzv;
    private ProgressBar progressTeams;
    private LinearLayout layoutTeamsList;
    private boolean isAdvancedLoaded = false;

    public interface OnSubscribeChangedListener {
        void onSubscribeChanged(boolean isSubscribed);
    }

    private OnSubscribeChangedListener listener;

    public static SubscribeBottomSheetDialog newInstance(int animeId) {
        SubscribeBottomSheetDialog dialog = new SubscribeBottomSheetDialog();
        Bundle args = new Bundle();
        args.putInt(ARG_ANIME_ID, animeId);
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
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_subscribe_advanced, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(DetailsAnimeFragmentViewModel.class);

        btnSubNone = view.findViewById(R.id.btn_sub_none);
        btnSubAll = view.findViewById(R.id.btn_sub_all);
        btnToggleAdvanced = view.findViewById(R.id.btn_toggle_advanced);
        layoutAdvancedContainer = view.findViewById(R.id.layout_advanced_container);
        btnSubSub = view.findViewById(R.id.btn_sub_sub);
        btnSubOzv = view.findViewById(R.id.btn_sub_ozv);
        progressTeams = view.findViewById(R.id.progress_teams);
        layoutTeamsList = view.findViewById(R.id.layout_teams_list);

        btnSubNone.setOnClickListener(v -> setGlobalSubscription("none"));
        btnSubAll.setOnClickListener(v -> setGlobalSubscription("all"));
        btnSubSub.setOnClickListener(v -> setGlobalSubscription("sub"));
        btnSubOzv.setOnClickListener(v -> setGlobalSubscription("ozv"));

        btnToggleAdvanced.setOnClickListener(v -> {
            boolean isVisible = layoutAdvancedContainer.getVisibility() == View.VISIBLE;
            layoutAdvancedContainer.setVisibility(isVisible ? View.GONE : View.VISIBLE);
            btnToggleAdvanced.setText(isVisible ? "Точніше (субтитри / озвучення / команди) ▼" : "Точніше (субтитри / озвучення / команди) ▲");

            if (!isVisible && !isAdvancedLoaded) {
                loadSubscribeOptions();
            }
        });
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
        progressTeams.setVisibility(View.VISIBLE);
        disposables.add(viewModel.getSubscribeOptions(animeId)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    progressTeams.setVisibility(View.GONE);
                    if (response != null && response.isStatus() && !Strings.isNullOrEmpty(response.getHtml())) {
                        isAdvancedLoaded = true;
                        parseAndShowTeamsHtml(response.getHtml());
                    } else {
                        layoutTeamsList.removeAllViews();
                        TextView tv = new TextView(requireContext());
                        tv.setText("Не вдалося завантажити команди");
                        layoutTeamsList.addView(tv);
                    }
                }, throwable -> {
                    progressTeams.setVisibility(View.GONE);
                    layoutTeamsList.removeAllViews();
                    TextView tv = new TextView(requireContext());
                    tv.setText("Не вдалося завантажити команди");
                    layoutTeamsList.addView(tv);
                }));
    }

    private void parseAndShowTeamsHtml(String html) {
        layoutTeamsList.removeAllViews();
        Document doc = Jsoup.parse(html);
        Elements rows = doc.select(".subscribe-team-row");

        if (rows.isEmpty()) {
            TextView tv = new TextView(requireContext());
            tv.setText(doc.text());
            tv.setPadding(0, 16, 0, 16);
            layoutTeamsList.addView(tv);
            return;
        }

        for (Element row : rows) {
            Element nameElem = row.selectFirst(".subscribe-team-name");
            if (nameElem == null)
                continue;
            String teamName = nameElem.text();
            Elements buttons = row.select(".segmented-control button.segment");

            View rowView = LayoutInflater.from(requireContext()).inflate(R.layout.item_subscribe_team_row, layoutTeamsList, false);
            TextView tvTeamName = rowView.findViewById(R.id.tv_team_name);
            LinearLayout layoutSegments = rowView.findViewById(R.id.layout_segments);

            tvTeamName.setText(teamName);

            for (Element btn : buttons) {
                String val = btn.attr("data-value");
                String label = btn.text();
                boolean isActive = btn.hasClass("active");

                Chip segmentBtn = (Chip) LayoutInflater.from(requireContext()).inflate(R.layout.item_filter_chip, layoutSegments, false);
                segmentBtn.setText(label);
                if (isActive) {
                    ;
                    segmentBtn.setChecked(true);
                }

                segmentBtn.setOnClickListener(v -> {
                    setTeamSubscription(teamName, val);
                });

                layoutSegments.addView(segmentBtn);
            }

            layoutTeamsList.addView(rowView);
        }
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
                        loadSubscribeOptions();
                    } else {
                        ViewUtils.showSnackbar(requireActivity(), R.string.oh_something_went_wrong);
                    }
                }, throwable -> {
                    ViewUtils.showSnackbar(requireActivity(), R.string.oh_something_went_wrong);
                }));
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        disposables.clear();
    }
}
