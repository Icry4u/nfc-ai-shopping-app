package com.nfcai.shopping.ui.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;
import com.nfcai.shopping.util.TutorialManager;
import com.nfcai.shopping.R;
import com.nfcai.shopping.data.repository.ShoppingRepository;
import com.nfcai.shopping.util.PreferencesManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Settings screen fragment.
 * Manages user profile, dietary restrictions, accessibility, and AI settings.
 */
public class SettingsFragment extends Fragment {

    private boolean isRecreating = false;

    private PreferencesManager preferencesManager;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        preferencesManager = new PreferencesManager(requireContext());
        ShoppingRepository repository = new ShoppingRepository(requireActivity().getApplication());

        // User Name
        EditText nameEdit = view.findViewById(R.id.settings_name_edit);
        nameEdit.setText(preferencesManager.getUserName());
        nameEdit.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String name = nameEdit.getText().toString().trim();
                if (!name.isEmpty()) {
                    preferencesManager.setUserName(name);
                }
            }
        });

        // Stats
        TextView totalScansText = view.findViewById(R.id.stats_total_scans);
        TextView alternativesText = view.findViewById(R.id.stats_alternatives);
        TextView allergenAlertsText = view.findViewById(R.id.stats_allergen_alerts);

        repository.getTotalScanCount().observe(getViewLifecycleOwner(), count -> {
            totalScansText.setText(String.valueOf(count != null ? count : 0));
        });
        alternativesText.setText(String.valueOf(preferencesManager.getAlternativesUsed()));
        repository.getAllergenAlertCount().observe(getViewLifecycleOwner(), count -> {
            allergenAlertsText.setText(String.valueOf(count != null ? count : 0));
        });

        // Dietary Profile Chips
        Chip chipDairyFree = view.findViewById(R.id.chip_dairy_free);
        Chip chipGlutenFree = view.findViewById(R.id.chip_gluten_free);
        Chip chipLowSodium = view.findViewById(R.id.chip_low_sodium);
        Chip chipVegan = view.findViewById(R.id.chip_vegan);
        Chip chipNutAllergy = view.findViewById(R.id.chip_nut_allergy);

        // Load saved dietary profile
        Set<String> savedProfile = preferencesManager.getDietaryRestrictions();
        chipDairyFree.setChecked(savedProfile.contains("dairy-free"));
        chipGlutenFree.setChecked(savedProfile.contains("gluten-free"));
        chipLowSodium.setChecked(savedProfile.contains("low-sodium"));
        chipVegan.setChecked(savedProfile.contains("vegan"));
        chipNutAllergy.setChecked(savedProfile.contains("nut-allergy"));

        // Save dietary profile on chip change
        View.OnClickListener chipListener = v -> {
            List<String> selected = new ArrayList<>();
            if (chipDairyFree.isChecked()) selected.add("dairy-free");
            if (chipGlutenFree.isChecked()) selected.add("gluten-free");
            if (chipLowSodium.isChecked()) selected.add("low-sodium");
            if (chipVegan.isChecked()) selected.add("vegan");
            if (chipNutAllergy.isChecked()) selected.add("nut-allergy");
            preferencesManager.setDietaryProfile(String.join(",", selected));
        };
        chipDairyFree.setOnClickListener(chipListener);
        chipGlutenFree.setOnClickListener(chipListener);
        chipLowSodium.setOnClickListener(chipListener);
        chipVegan.setOnClickListener(chipListener);
        chipNutAllergy.setOnClickListener(chipListener);

        // Theme Selector (System / Light / Dark)
        Chip chipThemeSystem = view.findViewById(R.id.chip_theme_system);
        Chip chipThemeLight = view.findViewById(R.id.chip_theme_light);
        Chip chipThemeDark = view.findViewById(R.id.chip_theme_dark);

        String currentTheme = preferencesManager.getThemeMode();
        chipThemeSystem.setChecked("system".equals(currentTheme));
        chipThemeLight.setChecked("light".equals(currentTheme));
        chipThemeDark.setChecked("dark".equals(currentTheme));

        View.OnClickListener themeListener = v -> {
            String mode = "system";
            if (v.getId() == R.id.chip_theme_light) mode = "light";
            else if (v.getId() == R.id.chip_theme_dark) mode = "dark";
            if (!mode.equals(preferencesManager.getThemeMode())) {
                preferencesManager.setThemeMode(mode);
                AppCompatDelegate.setDefaultNightMode(preferencesManager.getNightMode());
            }
        };
        chipThemeSystem.setOnClickListener(themeListener);
        chipThemeLight.setOnClickListener(themeListener);
        chipThemeDark.setOnClickListener(themeListener);

        // TTS Toggle
        MaterialSwitch ttsSwitch = view.findViewById(R.id.switch_tts);
        ttsSwitch.setChecked(preferencesManager.isTtsEnabled());
        ttsSwitch.setOnCheckedChangeListener((btn, checked) -> preferencesManager.setTtsEnabled(checked));

        // TTS Speed Selector
        Chip chipSpeed05 = view.findViewById(R.id.chip_speed_05x);
        Chip chipSpeed1 = view.findViewById(R.id.chip_speed_1x);
        Chip chipSpeed15 = view.findViewById(R.id.chip_speed_15x);

        int currentSpeed = preferencesManager.getTtsSpeed();
        chipSpeed05.setChecked(currentSpeed == 1);
        chipSpeed1.setChecked(currentSpeed == 2);
        chipSpeed15.setChecked(currentSpeed == 3);

        chipSpeed05.setOnClickListener(v -> preferencesManager.setTtsSpeed(1));
        chipSpeed1.setOnClickListener(v -> preferencesManager.setTtsSpeed(2));
        chipSpeed15.setOnClickListener(v -> preferencesManager.setTtsSpeed(3));

        // Font Size Selector
        Chip chipFontSmall = view.findViewById(R.id.chip_font_small);
        Chip chipFontMedium = view.findViewById(R.id.chip_font_medium);
        Chip chipFontLarge = view.findViewById(R.id.chip_font_large);

        String currentSize = preferencesManager.getFontSize();
        chipFontSmall.setChecked("small".equals(currentSize));
        chipFontMedium.setChecked("medium".equals(currentSize));
        chipFontLarge.setChecked("large".equals(currentSize));

        View.OnClickListener fontClickListener = v -> {
            String size = "medium";
            if (v.getId() == R.id.chip_font_small) size = "small";
            else if (v.getId() == R.id.chip_font_large) size = "large";
            if (!size.equals(preferencesManager.getFontSize())) {
                preferencesManager.setFontSize(size);
                preferencesManager.setLargeText("large".equals(size)); // backward compat
                safeRecreate();
            }
        };
        chipFontSmall.setOnClickListener(fontClickListener);
        chipFontMedium.setOnClickListener(fontClickListener);
        chipFontLarge.setOnClickListener(fontClickListener);

        // Language Selector
        Chip chipEnglish = view.findViewById(R.id.chip_english);
        Chip chipArabic = view.findViewById(R.id.chip_arabic);
        String currentLang = preferencesManager.getLanguage();
        chipEnglish.setChecked("en".equals(currentLang));
        chipArabic.setChecked("ar".equals(currentLang));
        chipEnglish.setOnClickListener(v -> {
            if (!"en".equals(preferencesManager.getLanguage())) {
                preferencesManager.setLanguage("en");
                safeRecreate();
            }
        });
        chipArabic.setOnClickListener(v -> {
            if (!"ar".equals(preferencesManager.getLanguage())) {
                preferencesManager.setLanguage("ar");
                safeRecreate();
            }
        });

        // AI Toggle
        MaterialSwitch aiSwitch = view.findViewById(R.id.switch_ai);
        aiSwitch.setChecked(preferencesManager.isAiEnabled());
        aiSwitch.setOnCheckedChangeListener((btn, checked) -> preferencesManager.setAiEnabled(checked));

        // Reset Tutorial button
        view.findViewById(R.id.btn_reset_tutorial).setOnClickListener(v -> {
            preferencesManager.resetTutorials();
            Snackbar.make(view, R.string.tutorial_reset_done, Snackbar.LENGTH_SHORT).show();
        });

        // Reset Defaults button with confirmation dialog
        view.findViewById(R.id.btn_reset_defaults).setOnClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle(R.string.reset_defaults_title)
                    .setMessage(R.string.reset_defaults_message)
                    .setPositiveButton(R.string.confirm, (dialog, which) -> {
                        preferencesManager.resetAll();
                        Snackbar.make(view, R.string.reset_defaults_done, Snackbar.LENGTH_SHORT).show();
                        requireActivity().recreate();
                    })
                    .setNegativeButton(R.string.btn_cancel, null)
                    .show();
        });

        // Show spotlight tutorial on first visit
        TutorialManager.showSettingsTutorial(requireActivity(), view, preferencesManager);
    }

    private void safeRecreate() {
        if (isRecreating || !isAdded()) return;
        isRecreating = true;
        requireActivity().recreate();
    }
}
