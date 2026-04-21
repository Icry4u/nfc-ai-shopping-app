package com.nfcai.shopping.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Manages SharedPreferences for user settings.
 * Stores dietary profile, accessibility preferences, and app settings.
 */
public class PreferencesManager {

    private static final String PREFS_NAME = "nfcai_prefs";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_DIETARY_PROFILE = "dietary_profile";
    private static final String KEY_TTS_ENABLED = "tts_enabled";
    private static final String KEY_LARGE_TEXT = "large_text";
    private static final String KEY_FONT_SIZE = "font_size";
    private static final String KEY_TTS_SPEED = "tts_speed";
    private static final String KEY_LANGUAGE = "language";
    private static final String KEY_AI_ENABLED = "ai_enabled";
    private static final String KEY_ALTERNATIVES_USED = "alternatives_used";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_THEME_MODE = "theme_mode"; // "system", "light", "dark"
    private static final String KEY_FIRST_LAUNCH = "first_launch";
    private static final String KEY_HOME_TUTORIAL_SHOWN = "home_tutorial_shown";
    private static final String KEY_HISTORY_TUTORIAL_SHOWN = "history_tutorial_shown";
    private static final String KEY_SETTINGS_TUTORIAL_SHOWN = "settings_tutorial_shown";

    private final SharedPreferences prefs;

    public PreferencesManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    // User Name
    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "");
    }

    public void setUserName(String name) {
        prefs.edit().putString(KEY_USER_NAME, name).apply();
    }

    // Dietary Profile (comma-separated: "dairy-free,gluten-free,nut-allergy")
    public String getDietaryProfile() {
        return prefs.getString(KEY_DIETARY_PROFILE, "");
    }

    public void setDietaryProfile(String profile) {
        prefs.edit().putString(KEY_DIETARY_PROFILE, profile).apply();
    }

    /**
     * Get dietary restrictions as a Set for easy checking.
     */
    public Set<String> getDietaryRestrictions() {
        String profile = getDietaryProfile();
        if (profile.isEmpty()) return new HashSet<>();
        return new HashSet<>(Arrays.asList(profile.split(",")));
    }

    /**
     * Check if a product's allergens conflict with user's dietary restrictions.
     * Maps dietary preferences to allergen keywords.
     */
    public boolean hasAllergenConflict(String productAllergens) {
        if (productAllergens == null || productAllergens.isEmpty()) return false;
        Set<String> restrictions = getDietaryRestrictions();
        if (restrictions.isEmpty()) return false;

        String allergenLower = productAllergens.toLowerCase();

        for (String restriction : restrictions) {
            switch (restriction.toLowerCase()) {
                case "dairy-free":
                    if (allergenLower.contains("dairy") || allergenLower.contains("milk"))
                        return true;
                    break;
                case "gluten-free":
                    if (allergenLower.contains("gluten") || allergenLower.contains("wheat"))
                        return true;
                    break;
                case "nut-allergy":
                    if (allergenLower.contains("nut") || allergenLower.contains("peanut"))
                        return true;
                    break;
                case "vegan":
                    if (allergenLower.contains("dairy") || allergenLower.contains("milk")
                            || allergenLower.contains("egg"))
                        return true;
                    break;
                case "low-sodium":
                    // Not typically an allergen, no conflict check
                    break;
            }
        }
        return false;
    }

    // TTS Enabled
    public boolean isTtsEnabled() {
        return prefs.getBoolean(KEY_TTS_ENABLED, true);
    }

    public void setTtsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_TTS_ENABLED, enabled).apply();
    }

    // Large Text
    public boolean isLargeText() {
        return prefs.getBoolean(KEY_LARGE_TEXT, false);
    }

    public void setLargeText(boolean enabled) {
        prefs.edit().putBoolean(KEY_LARGE_TEXT, enabled).apply();
    }

    // TTS Speed: 1, 2, 3 — default 1
    public int getTtsSpeed() {
        return prefs.getInt(KEY_TTS_SPEED, 2);
    }

    public void setTtsSpeed(int speed) {
        prefs.edit().putInt(KEY_TTS_SPEED, speed).apply();
    }

    /** Returns Edge TTS rate string based on speed setting. */
    public String getEdgeTtsRate() {
        switch (getTtsSpeed()) {
            case 1: return "-30%";   // x0.5
            case 3: return "+25%";   // x1.5
            case 4: return "+50%";   // x2
            default: return "+0%";   // x1
        }
    }

    /** Returns Android TTS speech rate based on speed setting. */
    public float getAndroidTtsRate() {
        switch (getTtsSpeed()) {
            case 1: return 0.7f;     // x0.5
            case 3: return 1.3f;     // x1.5
            case 4: return 1.7f;     // x2
            default: return 1.0f;    // x1
        }
    }

    // Font Size: "small", "medium", "large" — default "medium"
    public String getFontSize() {
        return prefs.getString(KEY_FONT_SIZE, "medium");
    }

    public void setFontSize(String size) {
        prefs.edit().putString(KEY_FONT_SIZE, size).apply();
    }

    /** Returns the Android font scale factor for the selected font size. */
    public float getFontScale() {
        switch (getFontSize()) {
            case "small": return 0.85f;
            case "large": return 1.3f;
            default: return 1.0f;
        }
    }

    // Language
    public String getLanguage() {
        return prefs.getString(KEY_LANGUAGE, "en");
    }

    public void setLanguage(String language) {
        prefs.edit().putString(KEY_LANGUAGE, language).apply();
    }

    // AI Recommendations Toggle
    public boolean isAiEnabled() {
        return prefs.getBoolean(KEY_AI_ENABLED, true);
    }

    public void setAiEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AI_ENABLED, enabled).apply();
    }

    // Alternatives Used Counter
    public int getAlternativesUsed() {
        return prefs.getInt(KEY_ALTERNATIVES_USED, 0);
    }

    public void incrementAlternativesUsed() {
        prefs.edit().putInt(KEY_ALTERNATIVES_USED, getAlternativesUsed() + 1).apply();
    }

    // Dark Mode (legacy)
    public boolean isDarkMode() {
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkMode(boolean enabled) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply();
    }

    // Theme Mode: "system" (default), "light", "dark"
    public String getThemeMode() {
        return prefs.getString(KEY_THEME_MODE, "system");
    }

    public void setThemeMode(String mode) {
        prefs.edit().putString(KEY_THEME_MODE, mode).apply();
    }

    /** Returns the AppCompatDelegate night mode constant for the current theme setting. */
    public int getNightMode() {
        switch (getThemeMode()) {
            case "light": return androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO;
            case "dark": return androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES;
            default: return androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
    }

    // Reset all settings to defaults
    public void resetAll() {
        prefs.edit().clear().apply();
    }

    // First Launch
    public boolean isFirstLaunch() {
        return prefs.getBoolean(KEY_FIRST_LAUNCH, true);
    }

    public void setFirstLaunchComplete() {
        prefs.edit().putBoolean(KEY_FIRST_LAUNCH, false).apply();
    }

    // Home Tutorial
    public boolean isHomeTutorialShown() {
        return prefs.getBoolean(KEY_HOME_TUTORIAL_SHOWN, false);
    }

    public void setHomeTutorialShown() {
        prefs.edit().putBoolean(KEY_HOME_TUTORIAL_SHOWN, true).apply();
    }

    // History Tutorial
    public boolean isHistoryTutorialShown() {
        return prefs.getBoolean(KEY_HISTORY_TUTORIAL_SHOWN, false);
    }

    public void setHistoryTutorialShown() {
        prefs.edit().putBoolean(KEY_HISTORY_TUTORIAL_SHOWN, true).apply();
    }

    // Settings Tutorial
    public boolean isSettingsTutorialShown() {
        return prefs.getBoolean(KEY_SETTINGS_TUTORIAL_SHOWN, false);
    }

    public void setSettingsTutorialShown() {
        prefs.edit().putBoolean(KEY_SETTINGS_TUTORIAL_SHOWN, true).apply();
    }

    // Reset all tutorials
    public void resetTutorials() {
        prefs.edit()
                .putBoolean(KEY_HOME_TUTORIAL_SHOWN, false)
                .putBoolean(KEY_HISTORY_TUTORIAL_SHOWN, false)
                .putBoolean(KEY_SETTINGS_TUTORIAL_SHOWN, false)
                .apply();
    }
}
