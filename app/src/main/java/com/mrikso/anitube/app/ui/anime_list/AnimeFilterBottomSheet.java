package com.mrikso.anitube.app.ui.anime_list;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;

import com.google.android.material.chip.Chip;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.databinding.DialogAnimeFilterBinding;
import com.mrikso.anitube.app.model.SimpleModel;
import com.mrikso.anitube.app.network.ApiClient;
import com.mrikso.anitube.app.ui.dialogs.base.RoundedBottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AnimeFilterBottomSheet extends RoundedBottomSheetDialogFragment {
    public static final String TAG = "AnimeFilterBottomSheet";
    private DialogAnimeFilterBinding binding;
    private AnimeFilterViewModel viewModel;
    private OnFilterAppliedListener listener;

    public interface OnFilterAppliedListener {
        void onFilterApplied(String filterUrl);
    }

    public void setListener(OnFilterAppliedListener listener) {
        this.listener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AnimeFilterViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogAnimeFilterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews();
        observeViewModel();
    }

    private void initViews() {
        binding.btnApply.setOnClickListener(v -> applyFilter());
        binding.btnReset.setOnClickListener(v -> resetFilter());

        // Setup sort spinner
        List<String> sortOptions = new ArrayList<>();
        sortOptions.add("За датою додавання");
        sortOptions.add("За рейтингом");
        sortOptions.add("За переглядами");
        sortOptions.add("За коментарями");
        sortOptions.add("За роком");
        sortOptions.add("За назвою");
        ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, sortOptions);
        sortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerSort.setAdapter(sortAdapter);

        // Setup direction spinner
        List<String> dirOptions = new ArrayList<>();
        dirOptions.add("Спадання");
        dirOptions.add("Зростання");
        ArrayAdapter<String> dirAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, dirOptions);
        dirAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerDir.setAdapter(dirAdapter);

        // Collapsible genres with smooth transition animation
        binding.layoutGenresHeader.setOnClickListener(v -> {
            boolean isVisible = binding.chipGroupGenres.getVisibility() == View.VISIBLE;
            TransitionManager.beginDelayedTransition((ViewGroup) binding.getRoot(), new AutoTransition());
            binding.chipGroupGenres.setVisibility(isVisible ? View.GONE : View.VISIBLE);
            binding.ivGenresArrow.animate()
                    .rotation(isVisible ? 0f : 180f)
                    .setDuration(200)
                    .start();
        });
    }

    private void observeViewModel() {
        viewModel.getYears().observe(getViewLifecycleOwner(), years -> {
            if (years != null && !years.isEmpty()) {
                List<String> yearList = new ArrayList<>();
                yearList.add("будь-який");
                yearList.addAll(years);
                ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, yearList);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                binding.spinnerYearFrom.setAdapter(adapter);
                binding.spinnerYearTo.setAdapter(adapter);
            }
        });

        viewModel.getGenres().observe(getViewLifecycleOwner(), genres -> {
            if (genres != null && !genres.isEmpty()) {
                binding.chipGroupGenres.removeAllViews();
                LayoutInflater inflater = LayoutInflater.from(requireContext());
                for (SimpleModel genre : genres) {
                    Chip chip = (Chip) inflater.inflate(R.layout.item_filter_chip, binding.chipGroupGenres, false);
                    chip.setText(genre.getText());
                    chip.setTag(genre.getUrl());
                    binding.chipGroupGenres.addView(chip);
                }
            }
        });
    }

    private void applyFilter() {
        int sortIndex = binding.spinnerSort.getSelectedItemPosition();
        String sortVal = "date";
        if (sortIndex == 1)
            sortVal = "rating";
        else if (sortIndex == 2)
            sortVal = "views";
        else if (sortIndex == 3)
            sortVal = "comments";
        else if (sortIndex == 4)
            sortVal = "year";
        else if (sortIndex == 5)
            sortVal = "title";

        viewModel.setSort(sortVal);

        int dirIndex = binding.spinnerDir.getSelectedItemPosition();
        String dirVal = (dirIndex == 1) ? "asc" : "desc";
        viewModel.setDir(dirVal);

        viewModel.getSelectedTr().clear();
        if (binding.chipDub.isChecked())
            viewModel.getSelectedTr().add("dub");
        if (binding.chipSub.isChecked())
            viewModel.getSelectedTr().add("sub");

        viewModel.getSelectedTypes().clear();
        if (binding.chipTypeTv.isChecked())
            viewModel.getSelectedTypes().add("ТБ");
        if (binding.chipTypeMovie.isChecked())
            viewModel.getSelectedTypes().add("Повнометражне");
        if (binding.chipTypeSpecial.isChecked())
            viewModel.getSelectedTypes().add("ТБ-спешл");
        if (binding.chipTypeOva.isChecked())
            viewModel.getSelectedTypes().add("OVA");
        if (binding.chipTypeOna.isChecked())
            viewModel.getSelectedTypes().add("ONA");

        String yearFrom = (String) binding.spinnerYearFrom.getSelectedItem();
        viewModel.setYearFrom(yearFrom != null ? yearFrom : "");
        String yearTo = (String) binding.spinnerYearTo.getSelectedItem();
        viewModel.setYearTo(yearTo != null ? yearTo : "");

        String seasonVal = "";
        if (binding.chipSeasonWinter.isChecked())
            seasonVal = "winter";
        else if (binding.chipSeasonSpring.isChecked())
            seasonVal = "spring";
        else if (binding.chipSeasonSummer.isChecked())
            seasonVal = "summer";
        else if (binding.chipSeasonAutumn.isChecked())
            seasonVal = "autumn";
        viewModel.setSeason(seasonVal);

        String ratingVal = "";
        if (binding.chipRating9.isChecked()) ratingVal = "9";
        else if (binding.chipRating8.isChecked())
            ratingVal = "8";
        else if (binding.chipRating7.isChecked())
            ratingVal = "7";
        else if (binding.chipRating6.isChecked())
            ratingVal = "6";
        else if (binding.chipRating5.isChecked())
            ratingVal = "5";
        viewModel.setRating(ratingVal);

        String statusVal = "";
        if (binding.chipStatusProceed.isChecked())
            statusVal = "proceed";
        else if (binding.chipStatusFinished.isChecked())
            statusVal = "finished";
        else if (binding.chipStatusAbandoned.isChecked())
            statusVal = "abandoned";
        else if (binding.chipStatusUnknown.isChecked())
            statusVal = "unknown";
        viewModel.setStatus(statusVal);

        String timeVal = "";
        if (binding.chipTimeShort.isChecked())
            timeVal = "short";
        else if (binding.chipTimeMedium.isChecked())
            timeVal = "medium";
        else if (binding.chipTimeLong.isChecked())
            timeVal = "long";
        viewModel.setTime(timeVal);

        viewModel.getSelectedLists().clear();
        for (int i = 0; i < binding.chipGroupLists.getChildCount(); i++) {
            View child = binding.chipGroupLists.getChildAt(i);
            if (child instanceof Chip) {
                Chip chip = (Chip) child;
                if (chip.isChecked() && chip.getTag() != null) {
                    viewModel.getSelectedLists().add(chip.getTag().toString());
                }
            }
        }

        viewModel.getSelectedGenres().clear();
        for (int i = 0; i < binding.chipGroupGenres.getChildCount(); i++) {
            View child = binding.chipGroupGenres.getChildAt(i);
            if (child instanceof Chip) {
                Chip chip = (Chip) child;
                if (chip.isChecked() && chip.getTag() != null) {
                    viewModel.getSelectedGenres().add(chip.getTag().toString());
                }
            }
        }

        String filterUrl = viewModel.buildFilterUrl();
        if (listener != null) {
            listener.onFilterApplied(filterUrl);
        }
        dismiss();
    }

    private void resetFilter() {
        if (listener != null) {
            listener.onFilterApplied(ApiClient.ANIME_PAGE_URL);
        }
        dismiss();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        viewModel = null;
    }
}
