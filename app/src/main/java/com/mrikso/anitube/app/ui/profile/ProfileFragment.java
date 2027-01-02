package com.mrikso.anitube.app.ui.profile;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.color.MaterialColors;
import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.adapters.BaseAnimeAdapter;
import com.mrikso.anitube.app.adapters.ProfileListsAdapter;
import com.mrikso.anitube.app.databinding.FragmentProfileBinding;
import com.mrikso.anitube.app.databinding.ItemProfileInfoRowBinding;
import com.mrikso.anitube.app.databinding.LayoutProfileHeaderBinding;
import com.mrikso.anitube.app.model.BaseAnimeModel;
import com.mrikso.anitube.app.model.LoadState;
import com.mrikso.anitube.app.model.ProfileListStatus;
import com.mrikso.anitube.app.model.UserProfileModel;
import com.mrikso.anitube.app.repository.UserProfileRepository;
import com.mrikso.anitube.app.ui.library.LibraryFragment;
import com.mrikso.anitube.app.ui.library.LibraryFragmentArgs;
import com.mrikso.anitube.app.utils.DialogUtils;
import com.mrikso.anitube.app.utils.ParserUtils;
import com.mrikso.anitube.app.utils.PreferencesHelper;
import com.mrikso.anitube.app.utils.ViewUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ProfileFragment extends Fragment {
    private ProfilePragmentViewModel viewModel;
    private FragmentProfileBinding binding;
    private boolean isMyProfile;
    private ProfileListsAdapter listsAdapter;
    private BaseAnimeAdapter watchingAdapter;
    private UserProfileModel currentModel;
    private Drawable decorBackground;
    private boolean decorBackgroundSaved;

    public ProfileFragment() {

    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ProfilePragmentViewModel.class);
        loadPage();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@Nullable View view, @Nullable Bundle bundle) {
        super.onViewCreated(view, bundle);
        initViews();
        initToolbar();
        observeEvents();
        applyWindowBackground();
    }

    private void observeEvents() {
        viewModel.getData().observe(getViewLifecycleOwner(), result -> {
            LoadState state = result.first;
            switch (state) {
                case ERROR:
                    binding.content.setVisibility(View.GONE);
                    binding.loadStateLayout.progressBar.setVisibility(View.GONE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.VISIBLE);
                    break;
                case LOADING:
                    binding.content.setVisibility(View.GONE);
                    binding.loadStateLayout.progressBar.setVisibility(View.VISIBLE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.GONE);
                    break;
                case DONE:
                    binding.loadStateLayout.progressBar.setVisibility(View.GONE);
                    binding.loadStateLayout.errorLayout.setVisibility(View.GONE);
                    binding.content.setVisibility(View.VISIBLE);
                    showUserData(result.second);
                    break;
            }
        });
    }

    private void initToolbar() {
        binding.toolbar.setNavigationOnClickListener(
                v -> Navigation.findNavController(requireView()).popBackStack());

        binding.toolbar.addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                if (isMyProfile) {
                    menuInflater.inflate(R.menu.profile_menu, menu);
                }
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
                int itemId = menuItem.getItemId();
                if (itemId == R.id.action_logout) {
                    DialogUtils.showConfirmation(
                            requireContext(),
                            R.string.dialog_confirm_title,
                            R.string.dialog_confirm_logout, () -> logout());
                } else if (itemId == R.id.action_settings) {
                    Navigation.findNavController(requireView()).navigate(R.id.nav_settings);
                }
                return true;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    private void initViews() {
        binding.swipeRefreshLayout.setOnRefreshListener(() -> {
            reloadPage();
            binding.swipeRefreshLayout.setRefreshing(false);
        });
        binding.loadStateLayout.repeat.setOnClickListener(v -> reloadPage());

        LayoutProfileHeaderBinding header = binding.layoutProfileHeader;
        header.pmBtn.setOnClickListener(v -> {
            if (currentModel != null) {
                openWebPage(currentModel.getPmUrl(), getString(R.string.profile_pm_title));
            }
        });
        header.editProfileBtn.setOnClickListener(v -> {
            if (currentModel != null) {
                openWebPage(currentModel.getEditProfileUrl(), getString(R.string.profile_edit));
            }
        });
        header.tileComments.setOnClickListener(v -> {
            if (currentModel != null) {
                openWebPage(currentModel.getCommentsUrl(), getString(R.string.profile_comments_latest));
            }
        });

        binding.listsAllLink.setOnClickListener(v -> openLibraryAllList());
        binding.watchAllBtn.setOnClickListener(v -> openLibraryAllList());

        listsAdapter = new ProfileListsAdapter(item -> openLibraryTab(tabForListKey(item.getKey())));
        binding.listsRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.listsRecycler.setAdapter(listsAdapter);
        binding.listsRecycler.setItemAnimator(null);

        watchingAdapter = new BaseAnimeAdapter();
        watchingAdapter.setOnItemClickListener(this::openAnime);
        binding.watchRecycler.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.watchRecycler.setAdapter(watchingAdapter);
        binding.watchRecycler.setItemAnimator(null);
    }

    private void reloadPage() {
        ProfileFragmentArgs args = ProfileFragmentArgs.fromBundle(getArguments());
        isMyProfile = isCurrentUserProfile(args.getUrl());

        viewModel.reloadData(args.getUrl());
    }

    private void logout() {
        PreferencesHelper.getInstance().saveCookies(new HashSet<>());
        PreferencesHelper.getInstance().setLogin(false);
        PreferencesHelper.getInstance().setUserLogin(null);
        UserProfileRepository.getInstance().clearUserModel();
        Navigation.findNavController(requireView()).navigate(ProfileFragmentDirections.actionNavProfileToNavLogin());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        restoreWindowBackground();
        binding = null;
        listsAdapter = null;
        watchingAdapter = null;
        currentModel = null;
    }

    private void loadPage() {
        ProfileFragmentArgs args = ProfileFragmentArgs.fromBundle(getArguments());
        isMyProfile = isCurrentUserProfile(args.getUrl());

        viewModel.loadData(args.getUrl());
    }

    private boolean isCurrentUserProfile(String url) {
        String login = PreferencesHelper.getInstance().getUserLogin();
        return login != null && !login.isEmpty() && url != null && url.contains(login);
    }

    private void showUserData(UserProfileModel model) {
        if (model == null || binding == null) {
            return;
        }
        currentModel = model;
        LayoutProfileHeaderBinding header = binding.layoutProfileHeader;

        bindHeader(header, model);
        bindListsCard(model);
        bindWatchCard(model);
        bindAboutCard(model);
    }

    private void bindHeader(LayoutProfileHeaderBinding header, UserProfileModel model) {
        String avatarUrl = model.getUserAvatarUrl();
        if (!Strings.isNullOrEmpty(avatarUrl)) {
            ViewUtils.loadImage(
                    header.avatar,
                    ParserUtils.normalizeUrl(ParserUtils.loadSmartphoneNoAvatar(avatarUrl)));
        } else {
            header.avatar.setImageResource(R.drawable.ic_person);
        }

        boolean isOnline = "онлайн".equalsIgnoreCase(model.getUserOnline());
        header.online.setImageResource(
                isOnline ? R.drawable.ic_circle_status_online : R.drawable.ic_circle_status_offline);

        if (isOnline) {
            header.userSeenTv.setText(R.string.profile_online_now);
            header.userSeenTv.setTextColor(color(R.color.profile_status_seen));
            header.userSeenTv.setVisibility(View.VISIBLE);
        } else if (!Strings.isNullOrEmpty(model.getUserLastActivityData())) {
            header.userSeenTv.setText(getString(R.string.profile_last_seen, model.getUserLastActivityData()));
            header.userSeenTv.setTextColor(MaterialColors.getColor(header.userSeenTv, com.google.android.material.R.attr.colorOnSurfaceVariant));
            header.userSeenTv.setVisibility(View.VISIBLE);
        } else {
            header.userSeenTv.setVisibility(View.GONE);
        }

        header.userNickname.setText(model.getUsername());

        if (!Strings.isNullOrEmpty(model.getUserGroup())) {
            header.userGroupTv.setText(model.getUserGroup());
            header.userGroupTv.setVisibility(View.VISIBLE);
        } else {
            header.userGroupTv.setVisibility(View.GONE);
        }

        header.comments.setText(String.valueOf(model.getUserCommentsCount()));
        header.achievementsCount.setText(String.valueOf(model.getAchievementsCount()));

        boolean hasCommentsLink = !Strings.isNullOrEmpty(model.getCommentsUrl()) && model.getUserCommentsCount() > 0;
        header.commentsLink.setVisibility(hasCommentsLink ? View.VISIBLE : View.GONE);
        header.tileComments.setClickable(hasCommentsLink);
        header.tileComments.setFocusable(hasCommentsLink);

        boolean canEdit = isMyProfile && !Strings.isNullOrEmpty(model.getEditProfileUrl());
        header.editProfileBtn.setVisibility(canEdit ? View.VISIBLE : View.GONE);
        header.editBtnSpace.setVisibility(canEdit ? View.VISIBLE : View.GONE);
        header.pmBtn.setVisibility(!Strings.isNullOrEmpty(model.getPmUrl()) ? View.VISIBLE : View.GONE);
    }

    private void bindListsCard(UserProfileModel model) {
        List<ProfileListStatus> lists = model.getAnimeLists();
        boolean hasLists = lists != null && !lists.isEmpty();
        binding.cardLists.setVisibility(hasLists ? View.VISIBLE : View.GONE);
        if (!hasLists) {
            return;
        }
        listsAdapter.submitList(new ArrayList<>(lists));
        bindListsBar(lists);
    }

    private void bindListsBar(List<ProfileListStatus> lists) {
        resetBarSegment(binding.barWatch, R.color.profile_status_watch);
        resetBarSegment(binding.barWill, R.color.profile_status_will);
        resetBarSegment(binding.barSeen, R.color.profile_status_seen);
        resetBarSegment(binding.barPoned, R.color.profile_status_poned);
        resetBarSegment(binding.barAband, R.color.profile_status_aband);

        int total = 0;
        for (ProfileListStatus status : lists) {
            total += Math.max(status.getCount(), 0);
        }
        if (total <= 0) {
            binding.listsBar.setVisibility(View.GONE);
            return;
        }
        binding.listsBar.setVisibility(View.VISIBLE);

        for (ProfileListStatus status : lists) {
            View segment = barSegmentFor(status.getKey());
            if (segment == null) {
                continue;
            }
            float weight = status.getPercent() > 0
                    ? status.getPercent()
                    : (status.getCount() * 100f / total);
            if (weight <= 0f) {
                continue;
            }
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) segment.getLayoutParams();
            lp.weight = weight;
            segment.setLayoutParams(lp);
        }
    }

    private void resetBarSegment(View segment, @ColorRes int colorRes) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) segment.getLayoutParams();
        lp.weight = 0f;
        segment.setLayoutParams(lp);
        segment.setBackgroundColor(color(colorRes));
    }

    @Nullable
    private View barSegmentFor(String key) {
        if (key == null) {
            return null;
        }
        switch (key) {
            case ProfileListStatus.TYPE_WATCH:
                return binding.barWatch;
            case ProfileListStatus.TYPE_WILL:
                return binding.barWill;
            case ProfileListStatus.TYPE_SEEN:
                return binding.barSeen;
            case ProfileListStatus.TYPE_PONED:
                return binding.barPoned;
            case ProfileListStatus.TYPE_ABAND:
                return binding.barAband;
            default:
                return null;
        }
    }

    private void bindWatchCard(UserProfileModel model) {
        List<BaseAnimeModel> watching = model.getWatchingAnime();
        boolean hasWatching = watching != null && !watching.isEmpty();
        binding.cardWatch.setVisibility(hasWatching ? View.VISIBLE : View.GONE);
        if (!hasWatching) {
            return;
        }
        watchingAdapter.submitList(new ArrayList<>(watching));
    }

    private void bindAboutCard(UserProfileModel model) {
        List<ItemProfileInfoRowBinding> rows = new ArrayList<>();
        rows.add(bindInfoRow(binding.rowName, R.string.profile_name, model.getName()));
        rows.add(bindInfoRow(binding.rowCity, R.string.profile_city, model.getUserCity()));
        rows.add(bindInfoRow(binding.rowRegister, R.string.profile_register_date_on_site, model.getUserRegisterData()));
        rows.add(bindInfoRow(binding.rowVisit, R.string.profile_last_visit, model.getUserLastActivityData()));
        rows.add(bindInfoRow(binding.rowRating, R.string.profile_comments_rating, model.getUserCommentsRating()));
        rows.add(bindInfoRow(binding.rowAbout, R.string.profile_info, model.getUserInfo()));
        rows.add(bindInfoRow(binding.rowSignature, R.string.profile_status, model.getUserStatus()));

        boolean hasVisibleRow = false;
        for (ItemProfileInfoRowBinding row : rows) {
            if (row.getRoot().getVisibility() == View.VISIBLE) {
                hasVisibleRow = true;
                break;
            }
        }
        binding.cardAbout.setVisibility(hasVisibleRow ? View.VISIBLE : View.GONE);
    }

    private ItemProfileInfoRowBinding bindInfoRow(
            ItemProfileInfoRowBinding row, @StringRes int labelRes, String value) {
        boolean visible = !Strings.isNullOrEmpty(value) && !value.trim().isEmpty();
        row.getRoot().setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) {
            row.label.setText(labelRes);
            row.value.setText(value.trim());
        }
        return row;
    }

    private void openWebPage(String url, String title) {
        if (Strings.isNullOrEmpty(url)) {
            return;
        }
        Bundle args = new Bundle();
        args.putString("urlPage", ParserUtils.normalizeUrl(url));
        args.putString("toolbarName", title);
        Navigation.findNavController(requireView()).navigate(R.id.nav_webview, args);
    }

    private void openLibraryAllList() {
        openLibraryTab(LibraryFragment.TAB_ALL_LIST);
    }

    private void openLibraryTab(int tab) {
        Bundle args = new LibraryFragmentArgs.Builder()
                .setTab(tab)
                .build()
                .toBundle();
        Navigation.findNavController(requireView())
                .navigate(R.id.action_nav_profile_to_nav_library, args);
    }

    private int tabForListKey(String key) {
        if (key == null) {
            return LibraryFragment.TAB_ALL_LIST;
        }
        switch (key) {
            case ProfileListStatus.TYPE_SEEN:
                return LibraryFragment.TAB_SEEN;
            case ProfileListStatus.TYPE_WILL:
                return LibraryFragment.TAB_WILL;
            case ProfileListStatus.TYPE_WATCH:
                return LibraryFragment.TAB_WATCH;
            case ProfileListStatus.TYPE_PONED:
                return LibraryFragment.TAB_PONED;
            case ProfileListStatus.TYPE_ABAND:
                return LibraryFragment.TAB_ADAND;
            default:
                return LibraryFragment.TAB_ALL_LIST;
        }
    }

    private void openAnime(String animeUrl) {
        if (Strings.isNullOrEmpty(animeUrl)) {
            return;
        }
        Navigation.findNavController(requireView())
                .navigate(ProfileFragmentDirections.actionNavProfileToNavDetails(animeUrl));
    }

    private int color(@ColorRes int colorRes) {
        return ContextCompat.getColor(requireContext(), colorRes);
    }

    /**
     * Blends the window area behind the status bar with the profile background.
     */
    private void applyWindowBackground() {
        if (getActivity() == null) {
            return;
        }
        View decor = getActivity().getWindow().getDecorView();
        decorBackground = decor.getBackground();
        decorBackgroundSaved = true;
        decor.setBackgroundColor(MaterialColors.getColor(requireView(), com.google.android.material.R.attr.colorSurface));
    }

    private void restoreWindowBackground() {
        if (!decorBackgroundSaved || getActivity() == null) {
            return;
        }
        View decor = getActivity().getWindow().getDecorView();
        decor.setBackground(decorBackground);
        decorBackgroundSaved = false;
    }
}
