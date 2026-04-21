package com.nfcai.shopping.util;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.nfcai.shopping.R;

/**
 * Manages spotlight tutorial overlays per screen.
 * Only shows on first launch, then never again.
 */
public class TutorialManager {

    /**
     * Show the Home screen tutorial if this is the user's first launch.
     * Call from HomeFragment.onViewCreated() after all views are ready.
     */
    public static void showHomeTutorial(Activity activity, View fragmentRoot, PreferencesManager prefs) {
        if (prefs.isHomeTutorialShown()) return;

        // Delay slightly to ensure views are laid out and measured
        fragmentRoot.post(() -> {
            View nfcIcon = fragmentRoot.findViewById(R.id.nfc_icon);
            View searchBar = fragmentRoot.findViewById(R.id.search_edit_text);
            View recentScans = fragmentRoot.findViewById(R.id.recent_scans_recycler);

            if (nfcIcon == null || searchBar == null) return;

            SpotlightOverlayView overlay = new SpotlightOverlayView(activity);

            overlay.addCircleStep(nfcIcon,
                    activity.getString(R.string.tutorial_home_scan_title),
                    activity.getString(R.string.tutorial_home_scan_desc));

            overlay.addStep(searchBar,
                    activity.getString(R.string.tutorial_home_search_title),
                    activity.getString(R.string.tutorial_home_search_desc));

            if (recentScans != null) {
                overlay.addStep(recentScans,
                        activity.getString(R.string.tutorial_home_recent_title),
                        activity.getString(R.string.tutorial_home_recent_desc));
            }

            // Bottom navigation tabs
            View bottomNav = activity.findViewById(R.id.bottom_navigation);
            if (bottomNav != null) {
                View historyTab = bottomNav.findViewById(R.id.historyFragment);
                View settingsTab = bottomNav.findViewById(R.id.settingsFragment);
                View aboutTab = bottomNav.findViewById(R.id.aboutFragment);

                if (historyTab != null) {
                    overlay.addCircleStep(historyTab,
                            activity.getString(R.string.tutorial_nav_history_title),
                            activity.getString(R.string.tutorial_nav_history_desc));
                }
                if (settingsTab != null) {
                    overlay.addCircleStep(settingsTab,
                            activity.getString(R.string.tutorial_nav_settings_title),
                            activity.getString(R.string.tutorial_nav_settings_desc));
                }
                if (aboutTab != null) {
                    overlay.addCircleStep(aboutTab,
                            activity.getString(R.string.tutorial_nav_about_title),
                            activity.getString(R.string.tutorial_nav_about_desc));
                }
            }

            overlay.setOnTutorialCompleteListener(() -> prefs.setHomeTutorialShown());

            // Add to the activity's decor view (covers entire screen including nav bar)
            ViewGroup decorView = (ViewGroup) activity.getWindow().getDecorView();
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            decorView.addView(overlay, params);

            overlay.start();
        });
    }

    /**
     * Show the History screen tutorial on first visit.
     */
    public static void showHistoryTutorial(Activity activity, View fragmentRoot, PreferencesManager prefs) {
        if (prefs.isHistoryTutorialShown()) return;

        fragmentRoot.post(() -> {
            View chipAll = fragmentRoot.findViewById(R.id.chip_all);
            View clearBtn = fragmentRoot.findViewById(R.id.clear_history_button);
            View historyList = fragmentRoot.findViewById(R.id.history_recycler);

            if (chipAll == null) return;

            SpotlightOverlayView overlay = new SpotlightOverlayView(activity);

            // Get the parent ChipGroup to highlight all filter chips
            View chipGroup = (View) chipAll.getParent();
            if (chipGroup != null) {
                overlay.addStep(chipGroup,
                        activity.getString(R.string.tutorial_history_filters_title),
                        activity.getString(R.string.tutorial_history_filters_desc));
            }

            if (clearBtn != null) {
                overlay.addStep(clearBtn,
                        activity.getString(R.string.tutorial_history_clear_title),
                        activity.getString(R.string.tutorial_history_clear_desc));
            }

            if (historyList != null) {
                overlay.addStep(historyList,
                        activity.getString(R.string.tutorial_history_list_title),
                        activity.getString(R.string.tutorial_history_list_desc));
            }

            overlay.setOnTutorialCompleteListener(() -> prefs.setHistoryTutorialShown());

            ViewGroup decorView = (ViewGroup) activity.getWindow().getDecorView();
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            decorView.addView(overlay, params);

            overlay.start();
        });
    }

    /**
     * Show the Settings screen tutorial on first visit.
     */
    public static void showSettingsTutorial(Activity activity, View fragmentRoot, PreferencesManager prefs) {
        if (prefs.isSettingsTutorialShown()) return;

        fragmentRoot.post(() -> {
            View cardProfile = fragmentRoot.findViewById(R.id.card_profile);
            View cardDietary = fragmentRoot.findViewById(R.id.card_dietary);
            View cardAccessibility = fragmentRoot.findViewById(R.id.card_accessibility);
            View cardAi = fragmentRoot.findViewById(R.id.card_ai);
            View btnReset = fragmentRoot.findViewById(R.id.btn_reset_tutorial);

            if (cardProfile == null) return;

            SpotlightOverlayView overlay = new SpotlightOverlayView(activity);

            overlay.addStep(cardProfile,
                    activity.getString(R.string.tutorial_settings_profile_title),
                    activity.getString(R.string.tutorial_settings_profile_desc));

            if (cardDietary != null) {
                overlay.addStep(cardDietary,
                        activity.getString(R.string.tutorial_settings_dietary_title),
                        activity.getString(R.string.tutorial_settings_dietary_desc));
            }

            if (cardAccessibility != null) {
                overlay.addStep(cardAccessibility,
                        activity.getString(R.string.tutorial_settings_accessibility_title),
                        activity.getString(R.string.tutorial_settings_accessibility_desc));
            }

            if (cardAi != null) {
                overlay.addStep(cardAi,
                        activity.getString(R.string.tutorial_settings_ai_title),
                        activity.getString(R.string.tutorial_settings_ai_desc));
            }

            if (btnReset != null) {
                overlay.addStep(btnReset,
                        activity.getString(R.string.tutorial_settings_reset_title),
                        activity.getString(R.string.tutorial_settings_reset_desc));
            }

            overlay.setOnTutorialCompleteListener(() -> prefs.setSettingsTutorialShown());

            ViewGroup decorView = (ViewGroup) activity.getWindow().getDecorView();
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            decorView.addView(overlay, params);

            overlay.start();
        });
    }
}
