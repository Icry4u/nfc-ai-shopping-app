package com.nfcai.shopping.ui;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Bundle;

import androidx.core.splashscreen.SplashScreen;
import android.provider.Settings;
import android.view.View;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;
import com.nfcai.shopping.R;
import com.nfcai.shopping.model.HomeViewModel;
import com.nfcai.shopping.util.LocaleHelper;
import com.nfcai.shopping.util.NfcHelper;
import com.nfcai.shopping.util.PreferencesManager;

/**
 * Main Activity — single activity architecture with NFC foreground dispatch.
 * NFC tags are auto-detected when the phone is near a tag (no button press needed).
 * Uses singleTop launch mode so onNewIntent() receives NFC intents.
 */
public class MainActivity extends AppCompatActivity {

    private NfcAdapter nfcAdapter;
    private PendingIntent nfcPendingIntent;
    private IntentFilter[] nfcIntentFilters;
    private String[][] nfcTechLists;
    private NavController navController;
    private HomeViewModel homeViewModel;
    private PreferencesManager preferencesManager;

    /**
     * Apply saved locale before the activity inflates any views.
     * This is called before onCreate and ensures Arabic/English works correctly.
     */
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.applyLocale(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);

        preferencesManager = new PreferencesManager(this);

        // Apply theme (system/light/dark) before setting content view
        AppCompatDelegate.setDefaultNightMode(preferencesManager.getNightMode());

        // Apply font scale — both larger and reset back to normal
        applyFontScale();

        setContentView(R.layout.activity_main);

        // Set up Navigation Component
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment == null) return;
        navController = navHostFragment.getNavController();

        // Set up Bottom Navigation with fade transitions
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setOnItemSelectedListener(item -> {
            androidx.navigation.NavOptions navOptions = new androidx.navigation.NavOptions.Builder()
                    .setEnterAnim(R.anim.fade_in)
                    .setExitAnim(R.anim.fade_out)
                    .setPopEnterAnim(R.anim.fade_in)
                    .setPopExitAnim(R.anim.fade_out)
                    .setPopUpTo(navController.getGraph().getStartDestinationId(), false)
                    .setLaunchSingleTop(true)
                    .build();
            try {
                navController.navigate(item.getItemId(), null, navOptions);
                return true;
            } catch (Exception e) {
                return false;
            }
        });
        // Sync initial selection
        NavigationUI.setupWithNavController(bottomNav, navController);

        // Hide bottom nav on product detail screen
        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            int id = destination.getId();
            if (id == R.id.splashFragment || id == R.id.productDetailFragment || id == R.id.welcomeFragment) {
                bottomNav.setVisibility(View.GONE);
            } else {
                bottomNav.setVisibility(View.VISIBLE);
            }
            // Auto-dismiss keyboard on navigation
            View currentFocus = getCurrentFocus();
            if (currentFocus != null) {
                android.view.inputmethod.InputMethodManager imm =
                        (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) imm.hideSoftInputFromWindow(currentFocus.getWindowToken(), 0);
            }
        });

        // Initialize ViewModel (shared with HomeFragment)
        homeViewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        // Set up NFC
        setupNfc();

        // Handle NFC intent if app was launched by NFC tag
        handleIntent(getIntent());
    }

    /**
     * Initialize NFC adapter and pending intent for foreground dispatch.
     */
    private void setupNfc() {
        nfcAdapter = NfcAdapter.getDefaultAdapter(this);

        if (nfcAdapter == null) {
            // Device doesn't support NFC
            return;
        }

        // Create PendingIntent for NFC foreground dispatch
        Intent intent = new Intent(this, getClass()).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        nfcPendingIntent = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);

        // Set up intent filters for all NFC tag types
        IntentFilter ndefFilter = new IntentFilter(NfcAdapter.ACTION_NDEF_DISCOVERED);
        IntentFilter tagFilter = new IntentFilter(NfcAdapter.ACTION_TAG_DISCOVERED);
        IntentFilter techFilter = new IntentFilter(NfcAdapter.ACTION_TECH_DISCOVERED);
        nfcIntentFilters = new IntentFilter[]{ndefFilter, tagFilter, techFilter};

        // Tech lists for tech discovery
        nfcTechLists = new String[][]{
                new String[]{"android.nfc.tech.NfcA"},
                new String[]{"android.nfc.tech.NfcB"},
                new String[]{"android.nfc.tech.NfcF"},
                new String[]{"android.nfc.tech.NfcV"},
                new String[]{"android.nfc.tech.IsoDep"},
                new String[]{"android.nfc.tech.Ndef"},
                new String[]{"android.nfc.tech.MifareClassic"},
                new String[]{"android.nfc.tech.MifareUltralight"}
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Enable NFC foreground dispatch — app will intercept all NFC tags
        if (nfcAdapter != null) {
            if (!nfcAdapter.isEnabled()) {
                showNfcDisabledDialog();
            }
            nfcAdapter.enableForegroundDispatch(this, nfcPendingIntent,
                    nfcIntentFilters, nfcTechLists);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Disable NFC foreground dispatch when app is not in foreground
        if (nfcAdapter != null) {
            nfcAdapter.disableForegroundDispatch(this);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    /**
     * Handle NFC intent — extract tag ID and look up product.
     */
    private void handleIntent(Intent intent) {
        if (intent == null) return;

        String action = intent.getAction();
        if (NfcAdapter.ACTION_TAG_DISCOVERED.equals(action)
                || NfcAdapter.ACTION_NDEF_DISCOVERED.equals(action)
                || NfcAdapter.ACTION_TECH_DISCOVERED.equals(action)) {

            Tag tag = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG);
            if (tag != null) {
                String tagId = NfcHelper.getTagId(tag);
                if (tagId != null) {
                    // Look up product in database via ViewModel
                    // Sound + vibration handled in HomeFragment after result
                    homeViewModel.lookupProductByTagId(tagId);
                } else {
                    showSnackbar(getString(R.string.nfc_read_error));
                }
            }
        }
    }

    /**
     * Show dialog prompting user to enable NFC in device settings.
     */
    private void showNfcDisabledDialog() {
        new AlertDialog.Builder(this)
                .setTitle("NFC Disabled")
                .setMessage(getString(R.string.nfc_disabled_message))
                .setPositiveButton(getString(R.string.enable_nfc), (dialog, which) -> {
                    startActivity(new Intent(Settings.ACTION_NFC_SETTINGS));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Check if NFC is available and enabled on this device.
     */
    public boolean isNfcEnabled() {
        return nfcAdapter != null && nfcAdapter.isEnabled();
    }

    /**
     * Check if device has NFC hardware.
     */
    public boolean hasNfc() {
        return nfcAdapter != null;
    }

    /**
     * Apply font scale based on font size preference (small/medium/large).
     */
    private void applyFontScale() {
        float scale = preferencesManager.getFontScale();
        Configuration config = getResources().getConfiguration();
        config.fontScale = scale;
        getResources().updateConfiguration(config, getResources().getDisplayMetrics());
    }

    private void showSnackbar(String message) {
        View view = findViewById(R.id.nav_host_fragment);
        if (view != null) {
            Snackbar.make(view, message, Snackbar.LENGTH_LONG).show();
        }
    }
}
