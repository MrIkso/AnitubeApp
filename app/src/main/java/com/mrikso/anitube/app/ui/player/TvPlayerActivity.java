package com.mrikso.anitube.app.ui.player;

import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.util.Pair;
import androidx.lifecycle.ViewModelProvider;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.ui.AspectRatioFrameLayout;
import androidx.media3.ui.DefaultTimeBar;
import androidx.media3.ui.PlayerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.adapters.AtvPlayerEpisodeAdapter;
import com.mrikso.anitube.app.adapters.TvPlayerOptionAdapter;
import com.mrikso.anitube.app.databinding.ActivityTvPlayerBinding;
import com.mrikso.anitube.app.model.AtvOptionItem;
import com.mrikso.anitube.app.model.BaseAnimeModel;
import com.mrikso.anitube.app.model.LoadState;
import com.mrikso.anitube.app.model.VideoLinksModel;
import com.mrikso.anitube.app.parser.video.model.EpisodeModel;
import com.mrikso.anitube.app.repository.ListRepository;
import com.mrikso.anitube.app.ui.dialogs.UnsupportedVideoSourceDialog;
import com.mrikso.anitube.app.utils.PreferencesHelper;
import com.mrikso.anitube.app.utils.ReadableTime;
import com.mrikso.anitube.app.utils.TvFocusUtils;
import com.mrikso.anitube.app.utils.ViewUtils;
import com.mrikso.anitube.app.viewmodel.SharedViewModel;
import com.mrikso.player.ExoMediaSourceHelper;
import com.mrikso.player.utils.Utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import dagger.hilt.android.AndroidEntryPoint;
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.observers.DisposableSingleObserver;
import io.reactivex.rxjava3.schedulers.Schedulers;

@AndroidEntryPoint
@OptIn(markerClass = UnstableApi.class)
public class TvPlayerActivity extends AppCompatActivity {

    private static final int CONTROLLER_TIMEOUT_MS = 6000;
    private static final long SEEK_STEP_MS = 10_000L;
    private static final long SEEK_REPEAT_INTERVAL_MS = 300L;
    private static final long SEEK_DEBOUNCE_MS = 400L;
    private static final long SEEK_FEEDBACK_TIMEOUT_MS = 900L;
    private static final long BUFFERING_INDICATOR_DELAY_MS = 500L;
    private static final long SEEK_FEEDBACK_ACCUMULATE_MS = 1000L;
    // Side panel sections.
    private static final int PANEL_QUALITY = 0;
    private static final int PANEL_SPEED = 1;
    private static final int PANEL_ASPECT = 2;

    private String[] speedEntries;
    private String[] speedValues;
    private String[] aspectEntries;
    private String[] aspectValues;

    private ActivityTvPlayerBinding binding;
    private ExoPlayer exoPlayer;
    private ExoMediaSourceHelper mediaSourceHelper;
    private SharedViewModel sharedViewModel;
    private ListRepository listRepo;
    private final CompositeDisposable disposables = new CompositeDisposable();
    private VideoLinksModel episodeLinks;
    private BaseAnimeModel animeModel;
    private String animeTitle;
    private String episodePath;
    public int episodeNumber = 1; // 1-based
    private String currentQuality;
    private float playbackSpeed = 1.0f;
    private int currentResizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT;

    private final List<EpisodeModel> episodes = new ArrayList<>();
    private final AtvPlayerEpisodeAdapter episodeAdapter = new AtvPlayerEpisodeAdapter(this::selectEpisode);

    // Controller views (inflated inside the PlayerView's custom controller layout).
    private LinearLayout optionsSection;
    private RecyclerView episodesRv;
    private TextView speedToggleBtn;
    private TextView qualityToggleBtn;
    private ImageButton prevEpisodeBtn;
    private ImageButton nextEpisodeBtn;
    private ImageButton playPauseBtn;

    // Right-side settings panel (in the activity layout, above the video): a single list
    // whose items are supplied per mode (quality / speed / aspect ratio).
    private LinearLayout sidePanel;
    private TextView sidePanelTitle;
    private RecyclerView optionsRv;
    private final TvPlayerOptionAdapter optionAdapter =
            new TvPlayerOptionAdapter(this::onOptionClicked);
    private int currentPanel = PANEL_QUALITY;
    private ImageButton aspectToggleBtn;

    private CircularProgressIndicator loadingIndicator;
    private View seekFeedback;
    private TextView seekFeedbackDelta;
    private TextView seekFeedbackPosition;
    private long seekFeedbackTotalDelta;
    private long seekFeedbackLastTime;
    private final Runnable hideSeekFeedbackRunnable = () -> {
        if (seekFeedback != null) {
            seekFeedback.setVisibility(View.INVISIBLE);
        }
    };
    /**
     * The single real seekTo, debounced so holding an arrow scrubs without freezes.
     */
    private final Runnable performPendingSeekRunnable = this::performPendingSeek;

    private boolean isLoadingEpisode;
    private long lastSavedPosition = -1;
    private int lastSavedEpisode = -1;
    private long lastRepeatSeekTime;
    /**
     * Video position when the current hold-to-seek gesture started; C.TIME_UNSET when idle.
     */
    private long pendingSeekBaseMs = C.TIME_UNSET;

    private boolean autoPlayNextEpisode;
    private boolean autoContinue;
    private int fastSeek;

    /**
     * Auto-hides the controls and the side settings panel after inactivity while playing.
     */
    private final Runnable hideControllerRunnable = () -> {
        if (isSidePanelOpen()) {
            if (exoPlayer != null && exoPlayer.isPlaying()) {
                hideSidePanelQuiet();
            }
        } else {
            hideControllerUi();
        }
    };

    /**
     * Shown only if buffering really lasts; small seeks must not flash it.
     */
    private final Runnable showBufferingRunnable = () -> {
        if (exoPlayer != null
                && exoPlayer.getPlaybackState() == Player.STATE_BUFFERING) {
            loadingIndicator.setVisibility(View.VISIBLE);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!parseExtra()) {
            finish();
            return;
        }
        loadSettings();
        binding = ActivityTvPlayerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        TvFocusUtils.install(this, true);
        // Every player control draws its own white focus state; disable the overlay ring
        // so focused elements are not outlined twice.
        TvFocusUtils.setHighlightsEnabled(this, false);
        initViewModel();
        loadPlayerOptions();
        setupPlayer();
        setupController();
        setupFocusHandling();
        getOnBackPressedDispatcher().addCallback(this, backCallback);

        episodes.clear();
        List<EpisodeModel> repoList = listRepo.getList();
        if (repoList != null) {
            episodes.addAll(repoList);
        }
        episodeAdapter.submitList(new ArrayList<>(episodes));
        // Resume where the user left this episode (restart if it was watched to the end).
        long resumeAt = 0;
        if (autoContinue && episodeNumber >= 1 && episodeNumber <= episodes.size()) {
            EpisodeModel saved = episodes.get(episodeNumber - 1);
            if (saved.getTotalWatchTime() > 0) {
                boolean finished = saved.getTotalEpisodeTime() > 0
                        && saved.getTotalWatchTime() >= saved.getTotalEpisodeTime() * 0.95;
                resumeAt = finished ? 0 : saved.getTotalWatchTime();
            }
        }
        startPlayback(episodeNumber, episodeLinks, resumeAt);
    }

    private void loadSettings() {
        PreferencesHelper prefs = PreferencesHelper.getInstance();
        autoPlayNextEpisode = prefs.isPlayerEnabledPlayNextEpisode();
        autoContinue = prefs.isPlayerAutoContinuePlay();
        fastSeek = prefs.getPlayerFastSeek();
    }

    private boolean parseExtra() {
        Bundle extras = getIntent().getExtras();
        if (extras == null) {
            return false;
        }
        PlayerActivityArgs args = PlayerActivityArgs.fromBundle(extras);
        animeTitle = args.getTitle();
        episodeLinks = args.getEpisodeUrl();
        episodeNumber = args.getEpisodeNumber();
        episodePath = args.getEpisodeSource();
        animeModel = args.getAnimeModel();
        return episodeLinks != null;
    }

    private void initViewModel() {
        sharedViewModel = new ViewModelProvider(this).get(SharedViewModel.class);
        listRepo = ListRepository.getInstance();
        mediaSourceHelper = ExoMediaSourceHelper.getInstance(this);
    }

    /**
     * Loads speed/aspect option labels and values from resource arrays.
     */
    private void loadPlayerOptions() {
        speedEntries = getResources().getStringArray(R.array.tv_player_speed_entries);
        speedValues = getResources().getStringArray(R.array.tv_player_speed_values);
        aspectEntries = getResources().getStringArray(R.array.tv_player_aspect_entries);
        aspectValues = getResources().getStringArray(R.array.tv_player_aspect_values);
    }

    private void setupPlayer() {
        var renderersFactory = new NextRenderersFactory(this)
                .setEnableDecoderFallback(true)
                // Hardware decoders first: the FFmpeg extension crashes natively on episode switch.
                .setExtensionRendererMode(NextRenderersFactory.EXTENSION_RENDERER_MODE_ON);
        exoPlayer = new ExoPlayer.Builder(this, renderersFactory).build();
        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build();
        exoPlayer.setAudioAttributes(audioAttributes, true);
        exoPlayer.setHandleAudioBecomingNoisy(true);

        exoPlayer.addListener(new Player.Listener() {
            @Override
            public void onPlayWhenReadyChanged(boolean playWhenReady, int reason) {
                updatePlayPauseIcon();
            }

            @Override
            public void onPlaybackStateChanged(int playbackState) {
                updatePlayPauseIcon();
                loadingIndicator.removeCallbacks(showBufferingRunnable);
                if (isLoadingEpisode) {
                    loadingIndicator.setVisibility(View.VISIBLE);
                } else if (playbackState == Player.STATE_BUFFERING) {
                    // Small seeks buffer for a moment only; don't flash the spinner before
                    // the buffer is really stuck — this is what made seeking feel laggy.
                    loadingIndicator.postDelayed(showBufferingRunnable, BUFFERING_INDICATOR_DELAY_MS);
                } else {
                    loadingIndicator.setVisibility(View.GONE);
                }

                if (playbackState == Player.STATE_ENDED) {
                    if (autoPlayNextEpisode && episodeNumber < episodes.size()) {
                        selectEpisode(episodeNumber);
                    } else if (episodeNumber >= episodes.size()) {
                        finish();
                    } else {
                        cancelControllerHide();
                        binding.tvPlayerView.showController();
                    }
                }
            }

            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                if (binding == null) return;
                if (isPlaying) {
                    // Resume the auto-hide countdown once playback continues.
                    if (isControllerVisible()) {
                        scheduleControllerHide();
                    }
                } else {
                    // Streaming-app behavior: keep the controls on screen while paused.
                    // Buffering (also happens right after a seek) must NOT reveal them.
                    int state = exoPlayer != null ? exoPlayer.getPlaybackState() : -1;
                    if (state == Player.STATE_READY || state == Player.STATE_ENDED) {
                        cancelControllerHide();
                        binding.tvPlayerView.showController();
                    }
                }
            }

            @Override
            public void onPlayerError(@NonNull PlaybackException error) {
                isLoadingEpisode = false;
                if (loadingIndicator != null) {
                    loadingIndicator.setVisibility(View.GONE);
                }
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    exoPlayer.seekToDefaultPosition();
                    exoPlayer.prepare();
                } else {
                    new MaterialAlertDialogBuilder(TvPlayerActivity.this)
                            .setTitle(R.string.error_dialog_title)
                            .setMessage(getString(R.string.oh_something_went_wrong) + ": " + error.getMessage())
                            .setPositiveButton(R.string.repeat, (dialog, which) -> {
                                exoPlayer.prepare();
                                exoPlayer.play();
                            })
                            .setNegativeButton(R.string.close, (dialog, which) -> finish())
                            .setCancelable(false)
                            .show();
                }
            }
        });

        binding.tvPlayerView.setPlayer(exoPlayer);
        binding.tvPlayerView.setFocusable(false);
        binding.tvPlayerView.setFocusableInTouchMode(false);
        // The PlayerView's internal timeout is disabled; hiding is managed by our idle timer
        // so that D-pad activity restarts the countdown (fixes controls never hiding).
        binding.tvPlayerView.setControllerShowTimeoutMs(0);
        binding.tvPlayerView.setControllerVisibilityListener(
                (PlayerView.ControllerVisibilityListener) visibility -> {
                    if (binding == null) return;
                    binding.tvPlayerTopBar.setVisibility(visibility);
                    if (visibility != View.VISIBLE) {
                        cancelControllerHide();
                        collapseOptions(false);
                        View focused = binding.tvPlayerView.findFocus();
                        if (focused != null && isInsideController(focused)) {
                            focused.clearFocus();
                        }
                    } else if (optionsSection == null
                            || optionsSection.getVisibility() != View.VISIBLE) {
                        if (TvFocusUtils.isFocusNavigationActive(getWindow().getDecorView())) {
                            TvFocusUtils.requestFocus(playPauseBtn);
                        }
                    }
                });

        // Focusable time bar, like in the default player: D-pad up/down reaches it and
        // left/right seeks by SEEK_STEP_MS; it thickens while focused.
        DefaultTimeBar timeBar = binding.tvPlayerView.findViewById(
                androidx.media3.ui.R.id.exo_progress);
        if (timeBar != null) {
            timeBar.setKeyTimeIncrement(SEEK_STEP_MS);
            timeBar.setOnFocusChangeListener((v, hasFocus) -> v.animate()
                    .scaleY(hasFocus ? 1.35f : 1.0f)
                    .setDuration(150)
                    .start());
        }

        seekFeedback = binding.tvPlayerSeekFeedback;
        seekFeedbackDelta = binding.tvPlayerSeekDelta;
        seekFeedbackPosition = binding.tvPlayerSeekPosition;
        loadingIndicator = binding.tvPlayerLoading;
    }

    private void setupController() {
        optionsSection = binding.tvPlayerView.findViewById(R.id.tv_options_section);
        episodesRv = binding.tvPlayerView.findViewById(R.id.tv_episodes_rv);
        TextView episodesToggleBtn = binding.tvPlayerView.findViewById(R.id.tv_episodes_toggle);
        speedToggleBtn = binding.tvPlayerView.findViewById(R.id.tv_speed_toggle);
        qualityToggleBtn = binding.tvPlayerView.findViewById(R.id.tv_quality_toggle);
        aspectToggleBtn = binding.tvPlayerView.findViewById(R.id.tv_aspect_toggle);
        prevEpisodeBtn = binding.tvPlayerView.findViewById(R.id.tv_prev_episode);
        nextEpisodeBtn = binding.tvPlayerView.findViewById(R.id.tv_next_episode);
        playPauseBtn = binding.tvPlayerView.findViewById(R.id.tv_play_pause);
        ImageButton rew = binding.tvPlayerView.findViewById(R.id.tv_rew);
        ImageButton ffwd = binding.tvPlayerView.findViewById(R.id.tv_ffwd);

        sidePanel = binding.tvSidePanel;
        sidePanelTitle = binding.tvSidePanelTitle;
        optionsRv = binding.tvOptionsRv;
        optionsRv.setLayoutManager(new LinearLayoutManager(this));
        optionsRv.setAdapter(optionAdapter);
        optionsRv.setHasFixedSize(true);
        optionsRv.setItemViewCacheSize(8);

        binding.tvPlayerTitle.setText(animeTitle);
        binding.tvPlayerBack.setOnClickListener(v -> finish());
        playPauseBtn.setOnClickListener(v -> togglePlayPause());
        long seekStep = fastSeek > 0 ? fastSeek * 1000L : SEEK_STEP_MS;
        rew.setOnClickListener(v -> seekBy(-seekStep, true));
        ffwd.setOnClickListener(v -> seekBy(seekStep, true));
        prevEpisodeBtn.setOnClickListener(v -> selectEpisode(episodeNumber - 2));
        nextEpisodeBtn.setOnClickListener(v -> selectEpisode(episodeNumber));

        episodesToggleBtn.setOnClickListener(v -> expandOptions(focusSelectedEpisode()));
        qualityToggleBtn.setOnClickListener(v -> openSidePanel(PANEL_QUALITY));
        speedToggleBtn.setOnClickListener(v -> openSidePanel(PANEL_SPEED));
        aspectToggleBtn.setOnClickListener(v -> openSidePanel(PANEL_ASPECT));

        episodesRv.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        episodesRv.setAdapter(episodeAdapter);
        episodesRv.setHasFixedSize(true);
        episodesRv.setItemViewCacheSize(12);
        episodesRv.setPadding(0, 0, 48, 0);
        episodesRv.setClipToPadding(false);

        updateToggleLabels();
    }

    private void setupFocusHandling() {
        getWindow().getDecorView().getViewTreeObserver()
                .addOnGlobalFocusChangeListener((oldFocus, newFocus) -> {
                    if (binding == null) return;
                    if (newFocus != null && isInsideController(newFocus)) {
                        // Any D-pad navigation inside the controls keeps them visible
                        // and restarts the inactivity countdown.
                        if (!isControllerVisible()) {
                            binding.tvPlayerView.showController();
                        }
                        scheduleControllerHide();
                        // Leaving the options panel collapses it automatically.
                        if (oldFocus != null && isInsideOptions(oldFocus)
                                && !isInsideOptions(newFocus)) {
                            collapseOptions(false);
                        }
                    } else if (isSidePanelOpen()) {
                        if (newFocus != null && isDescendantOf(sidePanel, newFocus)) {
                            // The settings panel also hides after inactivity, like the controls.
                            scheduleControllerHide();
                        } else {
                            // If focus slipped outside sidePanel while it's open — bring it back!
                            focusSidePanelSelected();
                        }
                    }
                });
    }

    private boolean isControllerVisible() {
        return binding != null && binding.tvPlayerTopBar.getVisibility() == View.VISIBLE;
    }

    private void showControllerUi() {
        if (binding == null)
            return;
        binding.tvPlayerView.showController();
        scheduleControllerHide();
    }

    private void scheduleControllerHide() {
        if (binding == null)
            return;
        binding.tvPlayerTopBar.removeCallbacks(hideControllerRunnable);
        binding.tvPlayerTopBar.postDelayed(hideControllerRunnable, CONTROLLER_TIMEOUT_MS);
    }

    private void cancelControllerHide() {
        if (binding == null)
            return;
        binding.tvPlayerTopBar.removeCallbacks(hideControllerRunnable);
    }

    private void clearControllerFocus() {
        if (binding == null)
            return;
        View focused = getWindow().getDecorView().findFocus();
        if (focused != null && isInsideController(focused)) {
            focused.clearFocus();
        }
    }

    /**
     * Hides the controls; keeps them while paused (streaming-app behavior).
     */
    private void hideControllerUi() {
        if (binding == null || exoPlayer == null) return;
        if (!exoPlayer.isPlaying()) {
            return;
        }
        clearControllerFocus();
        binding.tvPlayerView.hideController();
    }

    private void expandOptions(@Nullable View focusTarget) {
        if (binding == null || optionsSection == null) return;
        if (optionsSection.getVisibility() != View.VISIBLE) {
            optionsSection.setVisibility(View.VISIBLE);
        }
        binding.tvPlayerView.showController();
        scheduleControllerHide();
        if (focusTarget != null) {
            TvFocusUtils.requestFocus(focusTarget);
        } else {
            TvFocusUtils.requestFocus(focusSelectedEpisode());
        }
    }

    private void collapseOptions(boolean focusPlayback) {
        if (binding == null || optionsSection == null
                || optionsSection.getVisibility() != View.VISIBLE) {
            if (focusPlayback) {
                TvFocusUtils.requestFocus(playPauseBtn);
            }
            return;
        }
        View focusInside = findFocusedInside(optionsSection);
        optionsSection.setVisibility(View.GONE);
        if (focusInside != null) {
            focusInside.clearFocus();
        }
        if (focusPlayback) {
            TvFocusUtils.requestFocus(playPauseBtn);
        }
    }

    private boolean isInsideOptions(@NonNull View view) {
        return optionsSection != null
                && optionsSection.getVisibility() == View.VISIBLE
                && isDescendantOf(optionsSection, view);
    }


    private void openSidePanel(int panel) {
        if (binding == null || sidePanel == null)
            return;

        currentPanel = panel;
        sidePanelTitle.setText(panel == PANEL_QUALITY ? getString(R.string.tv_player_quality)
                : panel == PANEL_SPEED ? getString(R.string.tv_player_speed)
                : getString(R.string.tv_player_aspect));
        refreshSidePanel();
        if (sidePanel.getVisibility() != View.VISIBLE) {
            sidePanel.setVisibility(View.VISIBLE);
        }

        cancelControllerHide();
        binding.tvPlayerView.hideController();
        focusSidePanelSelected();
        // Controller-hide focus clearing can race with the request above; retry once
        // if nothing inside the panel ended up focused.
        sidePanel.postDelayed(() -> {
            if (binding != null && isSidePanelOpen()
                    && findFocusedInside(sidePanel) == null) {
                focusSidePanelSelected();
            }
        }, 200);
    }

    /**
     * Fills the side-panel list with the options of the currently chosen mode.
     */
    private void refreshSidePanel() {
        if (binding == null || optionAdapter == null) return;
        List<AtvOptionItem> items = new ArrayList<>();
        if (currentPanel == PANEL_QUALITY) {
            Iterable<String> keys = episodeLinks != null && episodeLinks.getLinksQuality() != null
                    ? episodeLinks.getLinksQuality().keySet() : new ArrayList<>();
            for (String quality : sortedQualities(keys)) {
                items.add(new AtvOptionItem(
                        quality, quality, quality.equals(currentQuality)));
            }
        } else if (currentPanel == PANEL_SPEED) {
            for (int i = 0; i < speedEntries.length && i < speedValues.length; i++) {
                float speed = Float.parseFloat(speedValues[i]);
                items.add(new AtvOptionItem(
                        speedEntries[i], speedValues[i],
                        Float.compare(speed, playbackSpeed) == 0));
            }
        } else {
            for (int i = 0; i < aspectEntries.length && i < aspectValues.length; i++) {
                int mode = resizeModeFromKey(aspectValues[i]);
                items.add(new AtvOptionItem(
                        aspectEntries[i], aspectValues[i], mode == currentResizeMode));
            }
        }
        optionAdapter.submitList(items);
    }

    /**
     * Moves D-pad focus onto the currently selected row of the side panel.
     */
    private void focusSidePanelSelected() {
        if (binding == null || optionsRv == null) return;
        int index = Math.max(0, optionAdapter.getSelectedIndex());
        optionsRv.post(() -> {
            if (binding == null || !isSidePanelOpen()) return;
            LinearLayoutManager lm = optionsRv.getLayoutManager() instanceof LinearLayoutManager
                    ? (LinearLayoutManager) optionsRv.getLayoutManager() : null;
            if (lm != null) {
                lm.scrollToPositionWithOffset(index, 0);
            }
            optionsRv.post(() -> {
                if (binding == null || !isSidePanelOpen()) return;
                View target = lm != null ? lm.findViewByPosition(index) : null;
                if (target != null) {
                    TvFocusUtils.requestFocus(target);
                }
            });
        });
    }

    private void onOptionClicked(@NonNull AtvOptionItem item, int position) {
        if (binding == null) return;
        if (currentPanel == PANEL_QUALITY) {
            selectQuality(item.value);
        } else if (currentPanel == PANEL_SPEED) {
            float speed = Float.parseFloat(item.value);
            if (Float.compare(speed, playbackSpeed) != 0) {
                playbackSpeed = speed;
                if (exoPlayer != null) {
                    exoPlayer.setPlaybackParameters(new PlaybackParameters(speed));
                }
                updateToggleLabels();
                refreshSidePanel();
            }
        } else {
            applyAspectRatio(resizeModeFromKey(item.value));
        }
        focusSidePanelSelected();
    }

    private void hideSidePanelQuiet() {
        if (binding == null || sidePanel == null) return;
        View focusInside = findFocusedInside(sidePanel);
        sidePanel.setVisibility(View.GONE);
        if (focusInside != null) {
            focusInside.clearFocus();
        }
    }

    private void closeSidePanel() {
        if (binding == null || sidePanel == null
                || sidePanel.getVisibility() != View.VISIBLE) {
            return;
        }
        int section = currentPanel;
        View focusInside = findFocusedInside(sidePanel);
        sidePanel.setVisibility(View.GONE);
        if (focusInside != null) {
            focusInside.clearFocus();
        }
        showControllerUi();
        TvFocusUtils.requestFocus(section == PANEL_QUALITY ? qualityToggleBtn
                : section == PANEL_SPEED ? speedToggleBtn : aspectToggleBtn);
    }

    private boolean isSidePanelOpen() {
        return sidePanel != null && sidePanel.getVisibility() == View.VISIBLE;
    }

    @Nullable
    private View findFocusedInside(@NonNull ViewGroup parent) {
        View focused = getWindow().getDecorView().findFocus();
        return focused != null && isDescendantOf(parent, focused) ? focused : null;
    }

    @Nullable
    private View focusSelectedEpisode() {
        int selectedIndex = episodeNumber - 1;
        if (episodesRv != null && selectedIndex >= 0 && selectedIndex < episodes.size()) {
            View target = episodesRv.getLayoutManager()
                    .findViewByPosition(selectedIndex);
            if (target != null) {
                return target;
            }
            episodesRv.post(() -> {
                View late = episodesRv.getLayoutManager()
                        .findViewByPosition(selectedIndex);
                if (late != null) {
                    TvFocusUtils.requestFocus(late);
                }
            });
            return episodesRv;
        }
        return episodesRv;
    }

    private boolean isInsideController(@NonNull View view) {
        View controllerRoot = binding.tvPlayerView.findViewById(R.id.tv_player_controller_root);
        return (controllerRoot instanceof ViewGroup && isDescendantOf((ViewGroup) controllerRoot, view))
                || isDescendantOf(binding.tvPlayerTopBar, view);
    }

    private static boolean isDescendantOf(@NonNull ViewGroup parent, @NonNull View view) {
        View current = view;
        while (current != null) {
            if (current == parent) return true;
            current = current.getParent() instanceof View ? (View) current.getParent() : null;
        }
        return false;
    }

    private void updatePlayPauseIcon() {
        if (playPauseBtn == null || exoPlayer == null) return;
        boolean playing = exoPlayer.isPlaying();
        playPauseBtn.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play_arrow);
    }

    private void togglePlayPause() {
        if (exoPlayer == null) return;
        if (exoPlayer.isPlaying()) {
            exoPlayer.pause();
        } else {
            exoPlayer.play();
        }
    }

    private void startPlayback(int number, VideoLinksModel model, long position) {
        saveProgress();
        episodeNumber = number;
        episodeAdapter.setCurrentEpisodeNumber(episodeNumber);
        episodeLinks = model;
        isLoadingEpisode = false;
        loadingIndicator.setVisibility(View.GONE);
        binding.tvPlayerTitle.setText(animeTitle);

        if (model == null) {
            ViewUtils.showSnackbar(this, R.string.message_error_video_has_empty_stream_lisnks);
            finish();
            return;
        }
        if (model.isIgnoreSSL()) {
            Utils.bypassSSL();
        }

        MediaSource mediaSource = buildMediaSource(model);
        if (mediaSource == null) {
            ViewUtils.showSnackbar(this, R.string.message_error_video_has_empty_stream_lisnks);
            finish();
            return;
        }

        exoPlayer.setMediaSource(mediaSource);
        exoPlayer.setPlaybackParameters(new PlaybackParameters(playbackSpeed));
        exoPlayer.prepare();
        exoPlayer.seekTo(position);
        exoPlayer.play();

        updateEpisodeUi();
        updateToggleLabels();
        showControllerUi();
    }

    private MediaSource buildMediaSource(@NonNull VideoLinksModel model) {
        Map<String, String> qualities = model.getLinksQuality();
        if (qualities != null && !qualities.isEmpty()) {
            if (Strings.isNullOrEmpty(currentQuality) || !qualities.containsKey(currentQuality)) {
                currentQuality = pickBestQuality(qualities.keySet());
            }
            String videoUrl = qualities.get(currentQuality);
            if (Strings.isNullOrEmpty(videoUrl)) {
                currentQuality = pickBestQuality(qualities.keySet());
                videoUrl = qualities.get(currentQuality);
            }
            String audioUrl = model.getAudioTracks() != null && !model.getAudioTracks().isEmpty()
                    ? model.getAudioTracks().values().iterator().next()
                    : null;
            if (!Strings.isNullOrEmpty(videoUrl)) {
                return mediaSourceHelper.getMergedAudioVideoMediaSource(
                        videoUrl, audioUrl, model.getHeaders(), true);
            }
        } else if (!Strings.isNullOrEmpty(model.getSingleDirectUrl())) {
            return mediaSourceHelper.getMediaSource(
                    model.getSingleDirectUrl(), model.getHeaders(), true);
        }
        return null;
    }

    /**
     * Sorts quality labels by their numeric resolution (1080p before 720p, etc.).
     */
    private static List<String> sortedQualities(@NonNull Iterable<String> keys) {
        List<String> result = new ArrayList<>();
        for (String key : keys) {
            if (!Strings.isNullOrEmpty(key)) result.add(key);
        }
        result.sort((a, b) -> Integer.compare(resolutionOf(b), resolutionOf(a)));
        return result;
    }

    private static int resolutionOf(String quality) {
        String digits = quality.replaceAll("[^0-9]", "");
        try {
            return digits.isEmpty() ? 0 : Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String pickBestQuality(@NonNull Iterable<String> keys) {
        List<String> sorted = sortedQualities(keys);
        return sorted.isEmpty() ? "" : sorted.get(0);
    }

    private void applyAspectRatio(int mode) {
        if (binding == null || mode == currentResizeMode) return;
        currentResizeMode = mode;
        binding.tvPlayerView.setResizeMode(mode);
        if (exoPlayer != null) {
            exoPlayer.setVideoScalingMode(mode == AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    ? C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
                    : C.VIDEO_SCALING_MODE_SCALE_TO_FIT);
        }
        updateToggleLabels();
        refreshSidePanel();
    }

    private static int resizeModeFromKey(String key) {
        if ("fill".equals(key)) {
            return AspectRatioFrameLayout.RESIZE_MODE_FILL;
        }
        if ("zoom".equals(key)) {
            return AspectRatioFrameLayout.RESIZE_MODE_ZOOM;
        }
        return AspectRatioFrameLayout.RESIZE_MODE_FIT;
    }

    private String labelForResizeMode(int mode) {
        for (int i = 0; i < aspectValues.length && i < aspectEntries.length; i++) {
            if (resizeModeFromKey(aspectValues[i]) == mode) {
                return aspectEntries[i];
            }
        }
        return getString(R.string.aspect_ratio_fit);
    }

    private void updateToggleLabels() {
        if (binding == null)
            return;
        speedToggleBtn.setText(formatSpeed(playbackSpeed));
        boolean hasQualities = episodeLinks != null && episodeLinks.getLinksQuality() != null
                && !episodeLinks.getLinksQuality().isEmpty();
        qualityToggleBtn.setVisibility(hasQualities ? View.VISIBLE : View.GONE);
        qualityToggleBtn.setText(Strings.isNullOrEmpty(currentQuality)
                ? getString(R.string.tv_player_quality) : currentQuality);
        if (aspectToggleBtn != null) {
            aspectToggleBtn.setImageResource(iconForResizeMode(currentResizeMode));
            aspectToggleBtn.setContentDescription(labelForResizeMode(currentResizeMode));
        }
    }

    private int iconForResizeMode(int mode) {
        if (mode == AspectRatioFrameLayout.RESIZE_MODE_FILL) {
            return R.drawable.ic_aspect_fill;
        }
        if (mode == AspectRatioFrameLayout.RESIZE_MODE_ZOOM) {
            return R.drawable.ic_aspect_zoom;
        }
        return R.drawable.ic_aspect_fit;
    }

    private static String formatSpeed(float speed) {
        if (speed == (int) speed) {
            return (int) speed + "x";
        }
        return speed + "x";
    }

    private void selectQuality(String quality) {
        if (episodeLinks == null || quality.equals(currentQuality))
            return;
        long position = exoPlayer != null ? Math.max(0, exoPlayer.getCurrentPosition()) : 0;
        currentQuality = quality;
        MediaSource mediaSource = buildMediaSource(episodeLinks);
        if (mediaSource == null)
            return;
        exoPlayer.setMediaSource(mediaSource);
        exoPlayer.prepare();
        exoPlayer.seekTo(position);
        exoPlayer.play();
        updateToggleLabels();
        refreshSidePanel();
    }

    /**
     * 0-based index in {@link #episodes}; loads the episode's video links in place.
     */
    public void selectEpisode(int index) {
        if (index < 0 || index >= episodes.size() || isLoadingEpisode) return;
        EpisodeModel episode = episodes.get(index);
        saveProgress();
        isLoadingEpisode = true;
        loadingIndicator.setVisibility(View.VISIBLE);
        collapseOptions(false);
        if (exoPlayer != null) {
            exoPlayer.pause();
        }

        disposables.add(sharedViewModel.loadData(episode.getEpisodeUrl())
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribeWith(new DisposableSingleObserver<Pair<LoadState, VideoLinksModel>>() {
                    @Override
                    public void onSuccess(Pair<LoadState, VideoLinksModel> result) {
                        if (result.first == LoadState.DONE && result.second != null) {
                            long resumeAt = autoContinue && episode.getTotalWatchTime() > 0
                                    ? episode.getTotalWatchTime() : 0L;
                            startPlayback(index + 1, result.second, resumeAt);
                        } else {
                            isLoadingEpisode = false;
                            loadingIndicator.setVisibility(View.GONE);
                            UnsupportedVideoSourceDialog.show(
                                    TvPlayerActivity.this, episode.getEpisodeUrl());
                        }
                    }

                    @Override
                    public void onError(@NonNull Throwable throwable) {
                        isLoadingEpisode = false;
                        loadingIndicator.setVisibility(View.GONE);
                        UnsupportedVideoSourceDialog.show(
                                TvPlayerActivity.this, episode.getEpisodeUrl());
                    }
                }));
    }

    private void updateEpisodeUi() {
        episodeAdapter.submitList(new ArrayList<>(episodes));
        episodeAdapter.setCurrentEpisodeNumber(episodeNumber);
        binding.tvPlayerSubtitle.setText(
                episodeNumber > 0 && episodeNumber <= episodes.size()
                        ? episodes.get(episodeNumber - 1).getName()
                        : getString(R.string.episode_number, episodeNumber));
        boolean hasPrev = episodeNumber > 1;
        boolean hasNext = episodeNumber < episodes.size();
        prevEpisodeBtn.setEnabled(hasPrev);
        prevEpisodeBtn.setAlpha(hasPrev ? 1f : 0.35f);
        nextEpisodeBtn.setEnabled(hasNext);
        nextEpisodeBtn.setAlpha(hasNext ? 1f : 0.35f);
        int selectedIndex = episodeNumber - 1;
        if (episodesRv != null && selectedIndex >= 0 && selectedIndex < episodes.size()) {
            ((LinearLayoutManager) episodesRv.getLayoutManager())
                    .scrollToPositionWithOffset(selectedIndex, 0);
        }
    }

    /**
     * Seeks without touching the controller. Steps only update the +/- feedback overlay;
     * the real seekTo runs once, shortly after the last step — like YouTube: holding an
     * arrow scrubs smoothly without the decoder re-buffering (and micro-freezing) on
     * every single step. {@code immediate} seeks right away (on-screen buttons, single
     * media-key presses) so a click responds instantly.
     */
    private void seekQuiet(long deltaMs, boolean immediate) {
        if (exoPlayer == null)
            return;
        long duration = Math.max(0, exoPlayer.getContentDuration());
        long now = SystemClock.elapsedRealtime();
        if (pendingSeekBaseMs == C.TIME_UNSET
                || now - seekFeedbackLastTime >= SEEK_FEEDBACK_ACCUMULATE_MS) {
            pendingSeekBaseMs = exoPlayer.getCurrentPosition();
            seekFeedbackTotalDelta = 0;
        }
        seekFeedbackLastTime = now;
        seekFeedbackTotalDelta += deltaMs;
        long target = Math.max(0, Math.min(duration, pendingSeekBaseMs + seekFeedbackTotalDelta));
        showSeekFeedback(target, duration);
        seekFeedback.removeCallbacks(performPendingSeekRunnable);
        if (immediate) {
            performPendingSeek();
        } else {
            seekFeedback.postDelayed(performPendingSeekRunnable, SEEK_DEBOUNCE_MS);
        }
    }

    private void performPendingSeek() {
        if (exoPlayer == null || pendingSeekBaseMs == C.TIME_UNSET)
            return;
        long duration = Math.max(0, exoPlayer.getContentDuration());
        long target = Math.max(0, Math.min(duration, pendingSeekBaseMs + seekFeedbackTotalDelta));
        exoPlayer.seekTo(target);
        pendingSeekBaseMs = C.TIME_UNSET;
    }

    private void seekBy(long deltaMs, boolean immediate) {
        seekQuiet(deltaMs, immediate);
        showControllerUi();
    }

    /**
     * Hold-to-seek: the first press seeks immediately; the remote's auto-repeat
     * (~25 events/s) is throttled to one step per {@link #SEEK_REPEAT_INTERVAL_MS}.
     */
    private boolean shouldThrottleRepeat(@NonNull KeyEvent event) {
        long now = SystemClock.elapsedRealtime();
        if (event.getRepeatCount() == 0) {
            lastRepeatSeekTime = now;
            return true;
        }
        if (now - lastRepeatSeekTime < SEEK_REPEAT_INTERVAL_MS) {
            return false;
        }
        lastRepeatSeekTime = now;
        return true;
    }

    private void showSeekFeedback(long target, long duration) {
        long absDelta = Math.abs(seekFeedbackTotalDelta);
        String time = ReadableTime.generateTime(absDelta);
        seekFeedbackDelta.setText(seekFeedbackTotalDelta >= 0 ? "+" + time : "−" + time);
        seekFeedbackPosition.setText(String.format("%s / %s",
                ReadableTime.generateTime(target), ReadableTime.generateTime(duration)));
        seekFeedback.setVisibility(View.VISIBLE);
        seekFeedback.removeCallbacks(hideSeekFeedbackRunnable);
        seekFeedback.postDelayed(hideSeekFeedbackRunnable, SEEK_FEEDBACK_TIMEOUT_MS);
    }

    private void saveProgress() {
        if (exoPlayer == null || animeModel == null || episodeNumber < 1
                || episodeNumber > episodes.size()) {
            return;
        }
        long position = Math.max(0, exoPlayer.getCurrentPosition());
        long duration = exoPlayer.getContentDuration();
        if (lastSavedEpisode == episodeNumber && Math.abs(position - lastSavedPosition) < 1000) {
            return;
        }
        lastSavedPosition = position;
        lastSavedEpisode = episodeNumber;

        sharedViewModel.addOrUpdateWatchedAnime(
                animeModel, episodePath, episodeNumber, duration, position);
        sharedViewModel.addOrUpdateWatchedEpisode(
                episodeNumber - 1, duration > 0 && position >= duration * 0.9,
                duration, position, animeModel);

        EpisodeModel currentEp = episodes.get(episodeNumber - 1);
        currentEp.setTotalWatchTime(position);
        currentEp.setTotalEpisodeTime(duration);
        currentEp.setIsWatched(duration > 0 && position >= duration * 0.9);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int keyCode = event.getKeyCode();
        TvFocusUtils.onHardwareKeyEvent(this, event);

        // Immediate seek execution on key release for scrub seeking
        if (event.getAction() == KeyEvent.ACTION_UP) {
            if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                    || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                    || keyCode == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD
                    || keyCode == KeyEvent.KEYCODE_MEDIA_REWIND) {
                if (pendingSeekBaseMs != C.TIME_UNSET) {
                    if (seekFeedback != null) {
                        seekFeedback.removeCallbacks(performPendingSeekRunnable);
                    }
                    performPendingSeek();
                }
            }
        }

        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (binding == null) {
                return super.dispatchKeyEvent(event);
            }

            // Media keys always control playback, no matter where the focus is.
            if (keyCode == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD) {
                if (shouldThrottleRepeat(event)) {
                    long step = fastSeek > 0 ? fastSeek * 1000L : SEEK_STEP_MS;
                    seekBy(step, event.getRepeatCount() == 0);
                }
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_MEDIA_REWIND) {
                if (shouldThrottleRepeat(event)) {
                    long step = fastSeek > 0 ? fastSeek * 1000L : SEEK_STEP_MS;
                    seekBy(-step, event.getRepeatCount() == 0);
                }
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                    || keyCode == KeyEvent.KEYCODE_MEDIA_PLAY
                    || keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE) {
                if (!isSidePanelOpen()) {
                    showControllerUi();
                }
                togglePlayPause();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_MEDIA_STOP) {
                if (exoPlayer != null) {
                    exoPlayer.pause();
                }
                showControllerUi();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_MEDIA_NEXT) {
                selectEpisode(episodeNumber);
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS) {
                selectEpisode(episodeNumber - 2);
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_INFO) {
                showControllerUi();
                if (isControllerVisible()) {
                    TvFocusUtils.requestFocus(playPauseBtn);
                }
                return true;
            }

            // Inactivity countdown keeps running while the settings panel is open.
            if (isControllerVisible() || isSidePanelOpen()) {
                scheduleControllerHide();
            }

            // While the side panel is open the D-pad navigates its rows naturally;
            // DPAD_LEFT closes the panel and returns to the toggle button.
            if (isSidePanelOpen()) {
                if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                    closeSidePanel();
                    return true;
                }
                return super.dispatchKeyEvent(event);
            }

            View focused = getCurrentFocus();
            boolean focusInController = focused != null && isInsideController(focused);

            // The focused time bar must seek with the same throttled steps as the arrows;
            // DefaultTimeBar would otherwise seek 10s on every auto-repeat (~250s/s).
            if (focusInController && focused instanceof DefaultTimeBar
                    && (keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                    || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT)) {
                if (shouldThrottleRepeat(event)) {
                    seekQuiet(keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                            ? SEEK_STEP_MS : -SEEK_STEP_MS, false);
                }
                return true;
            }

            if (!focusInController) {
                if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                        || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    // Quiet seek: feedback overlay only, the controls stay hidden.
                    // Holding the arrow glides at one step per SEEK_REPEAT_INTERVAL_MS.
                    if (shouldThrottleRepeat(event)) {
                        seekQuiet(keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                                ? SEEK_STEP_MS : -SEEK_STEP_MS, false);
                    }
                    return true;
                }
                // Any other key reveals the controls; afterward the D-pad moves focus
                // between the buttons and OK activates them.
                if (keyCode == KeyEvent.KEYCODE_DPAD_UP
                        || keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                        || keyCode == KeyEvent.KEYCODE_DPAD_CENTER
                        || keyCode == KeyEvent.KEYCODE_ENTER
                        || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                        || keyCode == KeyEvent.KEYCODE_BUTTON_A) {
                    showControllerUi();
                    if (isControllerVisible()
                            && (optionsSection == null
                            || optionsSection.getVisibility() != View.VISIBLE)) {
                        TvFocusUtils.requestFocus(playPauseBtn);
                    }
                    return true;
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private final OnBackPressedCallback backCallback = new OnBackPressedCallback(true) {
        @Override
        public void handleOnBackPressed() {
            if (binding == null) return;
            if (isSidePanelOpen()) {
                closeSidePanel();
            } else if (optionsSection != null
                    && optionsSection.getVisibility() == View.VISIBLE) {
                collapseOptions(true);
            } else if (isControllerVisible()) {
                cancelControllerHide();
                clearControllerFocus();
                binding.tvPlayerView.hideController();
            } else {
                finish();
            }
        }
    };

    @Override
    protected void onPause() {
        super.onPause();
        saveProgress();
        cancelControllerHide();
        if (exoPlayer != null) {
            exoPlayer.pause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        disposables.dispose();
        saveProgress();
        if (seekFeedback != null) {
            seekFeedback.removeCallbacks(hideSeekFeedbackRunnable);
            seekFeedback.removeCallbacks(performPendingSeekRunnable);
        }
        if (binding != null) {
            cancelControllerHide();
        }
        if (exoPlayer != null) {
            exoPlayer.release();
            exoPlayer = null;
            if (binding != null) {
                binding.tvPlayerView.setPlayer(null);
            }
        }
        binding = null;
    }
}
