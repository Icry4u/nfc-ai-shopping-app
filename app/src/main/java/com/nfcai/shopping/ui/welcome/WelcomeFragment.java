package com.nfcai.shopping.ui.welcome;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import android.text.Editable;
import android.text.TextWatcher;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.textfield.TextInputEditText;
import com.nfcai.shopping.R;
import com.nfcai.shopping.util.PreferencesManager;

import java.util.ArrayList;

/**
 * Welcome/onboarding screen shown on first launch.
 * Collects user name and introduces app features.
 */
public class WelcomeFragment extends Fragment {

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_welcome, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        PreferencesManager prefs = new PreferencesManager(requireContext());

        // If not first launch, skip directly to home
        if (!prefs.isFirstLaunch()) {
            Navigation.findNavController(view).navigate(R.id.action_welcome_to_home);
            return;
        }

        TextInputEditText nameInput = view.findViewById(R.id.welcome_name_input);
        MaterialButton getStartedBtn = view.findViewById(R.id.welcome_get_started_btn);

        // Disable button until name entered
        getStartedBtn.setEnabled(false);
        getStartedBtn.setAlpha(0.5f);
        nameInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                boolean hasName = s != null && s.toString().trim().length() > 0;
                getStartedBtn.setEnabled(hasName);
                getStartedBtn.setAlpha(hasName ? 1f : 0.5f);
            }
        });

        // Language chips — switch language immediately on tap
        Chip chipEnglish = view.findViewById(R.id.welcome_chip_english);
        Chip chipArabic = view.findViewById(R.id.welcome_chip_arabic);

        String currentLang = prefs.getLanguage();
        chipEnglish.setChecked("en".equals(currentLang));
        chipArabic.setChecked("ar".equals(currentLang));

        chipEnglish.setOnClickListener(c -> {
            if (!"en".equals(prefs.getLanguage())) {
                prefs.setLanguage("en");
                requireActivity().recreate();
            }
        });
        chipArabic.setOnClickListener(c -> {
            if (!"ar".equals(prefs.getLanguage())) {
                prefs.setLanguage("ar");
                requireActivity().recreate();
            }
        });

        Chip chipDairyFree = view.findViewById(R.id.welcome_chip_dairy_free);
        Chip chipGlutenFree = view.findViewById(R.id.welcome_chip_gluten_free);
        Chip chipLowSodium = view.findViewById(R.id.welcome_chip_low_sodium);
        Chip chipVegan = view.findViewById(R.id.welcome_chip_vegan);
        Chip chipNutAllergy = view.findViewById(R.id.welcome_chip_nut_allergy);

        getStartedBtn.setOnClickListener(v -> {
            String name = nameInput.getText() != null ? nameInput.getText().toString().trim() : "";
            if (name.isEmpty()) {
                nameInput.setError(getString(R.string.name_required));
                nameInput.requestFocus();
                return;
            }
            prefs.setUserName(name);

            // Build dietary profile string from checked chips
            ArrayList<String> restrictions = new ArrayList<>();
            if (chipDairyFree.isChecked()) restrictions.add("dairy-free");
            if (chipGlutenFree.isChecked()) restrictions.add("gluten-free");
            if (chipLowSodium.isChecked()) restrictions.add("low-sodium");
            if (chipVegan.isChecked()) restrictions.add("vegan");
            if (chipNutAllergy.isChecked()) restrictions.add("nut-allergy");

            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < restrictions.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(restrictions.get(i));
            }
            prefs.setDietaryProfile(sb.toString());

            prefs.setFirstLaunchComplete();
            Navigation.findNavController(view).navigate(R.id.action_welcome_to_home);
        });
    }
}
