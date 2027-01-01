package com.mrikso.anitube.app.ui.main;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.navigation.NavigationBarView;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.databinding.ActivityMainBinding;
import com.mrikso.anitube.app.ui.update.AppUpdater;
import com.mrikso.anitube.app.utils.ParserUtils;
import com.mrikso.anitube.app.utils.TvFocusUtils;
import com.mrikso.anitube.app.utils.ViewUtils;
import com.mrikso.anitube.app.viewmodel.SharedViewModel;
import com.mrikso.anitube.app.worker.NotificationsWorker;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private NavController navController;
    private SharedViewModel viewModel = null;

    private long lastBottomNavClickTime = 0;
    private int lastBottomNavItemId = -1;
    private static final long DOUBLE_TAP_TIMEOUT = 500;
    private ActivityResultLauncher<String> notificationPermissionLauncher;

    @Inject
    AppUpdater appUpdater;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Inflate and get instance of binding
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        // set content view to binding's root
        setContentView(binding.getRoot());
        TvFocusUtils.install(this);
        TvFocusUtils.focusSelectedNavigationItem(binding.bttomNav);

        initViewModel();
        initObservers();
        NavHostFragment navHostFragment =
                (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        navController = navHostFragment.getNavController();
        // navController = Navigation.findNavController(this, R.id.nav_host_fragment);
        NavigationUI.setupWithNavController((NavigationBarView) binding.bttomNav, navController);

        // Settings is now a navigation item, so the bar must stay visible there.
        // On TV the rail is always shown so the remote can always navigate back.
        boolean isTv = TvFocusUtils.isTv(this);
        navController.addOnDestinationChangedListener((nav, destination, bundle) -> {
            if (!isTv && (destination.getId() == R.id.nav_screenshots
                    || destination.getId() == R.id.nav_comments)) {
                hideBottomNavigation();
            } else {
                showBottomNavigation();
            }
        });

        ((NavigationBarView) binding.bttomNav).setOnItemSelectedListener(item -> {
            int selectedItemId = item.getItemId();
            long currentTime = System.currentTimeMillis();

            if (selectedItemId == lastBottomNavItemId && (currentTime - lastBottomNavClickTime) < DOUBLE_TAP_TIMEOUT) {
                navigateToRoot(selectedItemId);
            } else {
                handleBottomNavItemSelections((NavigationBarView) binding.bttomNav, selectedItemId);
                NavigationUI.onNavDestinationSelected(item, navController);
            }

            lastBottomNavClickTime = currentTime;
            lastBottomNavItemId = selectedItemId;
            return true;
        });

        ((NavigationBarView) binding.bttomNav).setOnItemReselectedListener(item -> {
            int selectedItemId = item.getItemId();
            long currentTime = System.currentTimeMillis();

            navigateToRoot(selectedItemId);

            lastBottomNavClickTime = currentTime;
            lastBottomNavItemId = selectedItemId;
        });

        handleIntent(getIntent());

        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        NotificationsWorker.scheduleWork(this);
                    } else {
                        ViewUtils.showSnackbar(this, "Enable notifications in settings to get updates");
                    }
                });

        requestNotificationPermissionIfNeeded();

        appUpdater.checkAutomatically();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        boolean handled = super.dispatchKeyEvent(event);
        TvFocusUtils.onHardwareKeyEvent(this, event);
        return handled;
    }

    private void navigateToRoot(int itemId) {
        if (navController != null && navController.getCurrentDestination() != null) {
            int currentId = navController.getCurrentDestination().getId();
            if (currentId == itemId) {
                return;
            }
            boolean popped = navController.popBackStack(itemId, false);
            if (!popped) {
                navController.navigate(itemId);
            }
        }
    }

    private void handleBottomNavItemSelections(NavigationBarView bn, int itemId) {
        bn.getMenu().findItem(itemId).setChecked(true);
    }

    private void showBottomNavigation() {
        binding.bttomNav.setVisibility(View.VISIBLE);
    }

    private void hideBottomNavigation() {
        binding.bttomNav.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        appUpdater.dispose();
        navController = null;
        binding = null;
        viewModel = null;
    }

    private void initViewModel() {
        viewModel = new ViewModelProvider(this).get(SharedViewModel.class);
    }

    private void initObservers() {
        viewModel.hikkaLogin().observe(this, result -> {
            if (result) {
                ViewUtils.showSnackbar(this, R.string.hikka_login_succes);
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        return navController.navigateUp() || super.onSupportNavigateUp();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    void handleIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        if (intent.getBooleanExtra("open_webview", false)) {

            Bundle bundle = new Bundle();
            bundle.putString("urlPage", com.mrikso.anitube.app.network.ApiClient.BASE_URL);
            bundle.putString("toolbarName", "Перевірка");
            bundle.putBoolean("isSplash", true);

            if (navController != null) {
                navController.navigate(R.id.nav_webview, bundle);
            }
            return;
        }
        if (intent.getBooleanExtra("open_notifications", false)) {
            if (navController != null && navController.getCurrentDestination() != null
                    && navController.getCurrentDestination().getId() != R.id.nav_notifications) {
                navController.navigate(R.id.nav_notifications);
            }
            return;
        }
        if (intent.getData() != null) {
            String uriLink = intent.getData().toString();
            // hikka login case
            if (uriLink.contains("anitube://auth?reference=")) {
                String reference = intent.getData().getQueryParameter("reference");
                viewModel.hikkaLogin(reference);
            }
            // anitube anime link
            else if (ParserUtils.isAnimeLink(uriLink)) {
                Bundle bundle = new Bundle();
                bundle.putString("url", uriLink);
                navController.navigate(R.id.nav_details_anime_info, bundle);
            } else {
                ViewUtils.showSnackbar(this, "This url not supported");
            }
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED) {
                NotificationsWorker.scheduleWork(this);
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        } else {
            NotificationsWorker.scheduleWork(this);
        }
    }
}
