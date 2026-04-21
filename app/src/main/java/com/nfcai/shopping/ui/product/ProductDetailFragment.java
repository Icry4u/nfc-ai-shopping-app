package com.nfcai.shopping.ui.product;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.nfcai.shopping.R;
import com.nfcai.shopping.data.entity.Product;
import com.nfcai.shopping.model.ProductViewModel;
import com.nfcai.shopping.network.AiRecommendationManager;
import com.nfcai.shopping.ui.adapter.RecommendationAdapter;
import com.nfcai.shopping.util.PreferencesManager;
import com.nfcai.shopping.util.TtsHelper;

import java.util.List;

/**
 * Product detail screen.
 * Shows nutrition info, allergens, ingredients, and AI recommendations.
 * Auto-reads product info aloud on scan for visually impaired users.
 * Uses non-blocking Snackbar + TTS for allergen warnings (no popup dialogs).
 */
public class ProductDetailFragment extends Fragment {

    private ProductViewModel viewModel;
    private TtsHelper ttsHelper;
    private PreferencesManager preferencesManager;
    private RecommendationAdapter recAdapter;
    private Product currentProduct;
    private String lang;
    private boolean hasAutoRead = false;
    private boolean recsSpoken = false;
    private boolean productSpoken = false;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_product_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(ProductViewModel.class);
        preferencesManager = new PreferencesManager(requireContext());
        lang = preferencesManager.getLanguage();
        ttsHelper = new TtsHelper(requireContext(), lang);

        Bundle args = getArguments();
        int productId = args != null ? args.getInt("productId", -1) : -1;
        if (productId == -1) {
            Navigation.findNavController(view).popBackStack();
            return;
        }

        // Bind views
        TextView emojiText = view.findViewById(R.id.product_emoji);
        TextView nameText = view.findViewById(R.id.product_name);
        view.findViewById(R.id.product_weight).setVisibility(View.GONE);
        TextView caloriesValue = view.findViewById(R.id.calories_value);
        TextView proteinValue = view.findViewById(R.id.protein_value);
        TextView carbsValue = view.findViewById(R.id.carbs_value);
        TextView fatValue = view.findViewById(R.id.fat_value);
        ChipGroup allergenChipGroup = view.findViewById(R.id.allergen_chip_group);
        TextView ingredientsText = view.findViewById(R.id.ingredients_text);
        RecyclerView recRecycler = view.findViewById(R.id.recommendations_recycler);
        View aiErrorContainer = view.findViewById(R.id.ai_error_container);
        TextView aiStatusText = view.findViewById(R.id.ai_status_text);
        ProgressBar aiProgress = view.findViewById(R.id.ai_progress);
        View aiRetryButton = view.findViewById(R.id.ai_retry_button);
        FloatingActionButton readAloudFab = view.findViewById(R.id.read_aloud_fab);
        View backButton = view.findViewById(R.id.back_button);

        backButton.setOnClickListener(v -> Navigation.findNavController(view).popBackStack());

        recAdapter = new RecommendationAdapter();
        recAdapter.setOnRecommendationClickListener(rec -> {
            preferencesManager.incrementAlternativesUsed();
            showRecommendationBottomSheet(rec);
        });
        recRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recRecycler.setAdapter(recAdapter);

        // Observe product data
        viewModel.getProductById(productId).observe(getViewLifecycleOwner(), product -> {
            if (product == null) return;
            currentProduct = product;

            // Hero section
            emojiText.setText(product.imageEmoji);
            nameText.setText(product.getLocalizedName(lang));
            // Weight hidden

            // Nutrition grid
            caloriesValue.setText(String.valueOf((int) product.calories));
            proteinValue.setText(String.format("%.1fg", product.protein));
            carbsValue.setText(String.format("%.1fg", product.carbs));
            fatValue.setText(String.format("%.1fg", product.fat));

            // Allergen chips
            allergenChipGroup.removeAllViews();
            String displayAllergens = product.getLocalizedAllergens(lang);
            if (displayAllergens != null && !displayAllergens.isEmpty()) {
                String[] allergenArr = displayAllergens.split(",");
                for (String allergen : allergenArr) {
                    Chip chip = new Chip(requireContext());
                    chip.setText("⚠ " + allergen.trim());
                    chip.setChipBackgroundColorResource(R.color.allergen_red_light);
                    chip.setTextColor(getResources().getColor(R.color.allergen_red, null));
                    chip.setClickable(false);
                    allergenChipGroup.addView(chip);
                }
            } else {
                Chip safeChip = new Chip(requireContext());
                safeChip.setText(getString(R.string.no_common_allergens));
                safeChip.setChipBackgroundColorResource(R.color.safe_green_light);
                safeChip.setTextColor(getResources().getColor(R.color.safe_green, null));
                safeChip.setClickable(false);
                allergenChipGroup.addView(safeChip);
            }

            // Ingredients
            ingredientsText.setText(product.getLocalizedIngredients(lang));

            // Allergen conflict — non-blocking Snackbar
            boolean hasConflict = viewModel.hasAllergenConflict(product.allergens);
            if (hasConflict) {
                String conflicting = product.getLocalizedAllergens(lang);
                Snackbar.make(view, getString(R.string.allergen_warning_message, conflicting),
                        Snackbar.LENGTH_LONG).show();
            }

            // Fetch AI recommendations — pass Activity context for correct locale
            viewModel.fetchRecommendations(product, requireContext());

            // Auto-read aloud on first load (when product is scanned)
            // If allergen conflict: speak warning first, then product info after it finishes
            if (!hasAutoRead && preferencesManager.isTtsEnabled()) {
                hasAutoRead = true;
                if (hasConflict) {
                    String conflicting2 = product.getLocalizedAllergensTts(lang).replace(",", " ... ");
                    String warningText = getString(R.string.tts_allergen_warning, conflicting2);
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        if (!isAdded()) return;
                        ttsHelper.speakThenRun(warningText, () -> {
                            new Handler(Looper.getMainLooper()).post(this::autoReadProduct);
                        });
                    }, 500);
                } else {
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        if (!isAdded()) return;
                        autoReadProduct();
                    }, 1200);
                }
            }
        });

        // Observe AI recommendations
        viewModel.getRecommendations().observe(getViewLifecycleOwner(), recs -> {
            if (recs != null && !recs.isEmpty()) {
                recAdapter.submitList(recs);
                aiErrorContainer.setVisibility(View.GONE);
                recRecycler.setVisibility(View.VISIBLE);

                // If product was already spoken but recs weren't — speak them now
                if (productSpoken && !recsSpoken && preferencesManager.isTtsEnabled() && ttsHelper != null) {
                    // Wait for current speech to finish, then speak recs
                    if (ttsHelper.isSpeaking()) {
                        // Poll until done, then speak
                        View v = getView();
                        if (v != null) {
                            v.postDelayed(() -> {
                                if (isAdded() && !recsSpoken) {
                                    speakRecommendationsOnly(recs);
                                }
                            }, 2000);
                        }
                    } else {
                        speakRecommendationsOnly(recs);
                    }
                }
            }
        });

        viewModel.getAiError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                aiStatusText.setText(R.string.ai_needs_internet);
                aiErrorContainer.setVisibility(View.VISIBLE);
            }
        });

        viewModel.getIsLoadingAi().observe(getViewLifecycleOwner(), loading -> {
            aiProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
            if (loading) {
                aiErrorContainer.setVisibility(View.GONE);
            }
        });

        // Retry button — re-fetch AI recommendations
        aiRetryButton.setOnClickListener(v -> {
            if (currentProduct != null) {
                aiErrorContainer.setVisibility(View.GONE);
                recsSpoken = false;
                viewModel.fetchRecommendations(currentProduct, requireContext());
            }
        });

        // Read Aloud FAB — always works when tapped manually, regardless of Auto TTS setting
        readAloudFab.setOnClickListener(v -> {
            if (currentProduct != null) {
                boolean conflict = viewModel.hasAllergenConflict(currentProduct.allergens);
                if (conflict) {
                    String conflictText = currentProduct.getLocalizedAllergensTts(lang).replace(",", ". ");
                    String warning = getString(R.string.tts_allergen_warning, conflictText);
                    ttsHelper.speakThenRun(warning, () -> {
                        if (isAdded()) {
                            new Handler(Looper.getMainLooper()).post(() -> speakProductInfo(currentProduct));
                        }
                    });
                } else {
                    speakProductInfo(currentProduct);
                }
            }
        });
    }

    /**
     * Auto-read product info when first scanned.
     */
    private void autoReadProduct() {
        if (currentProduct != null && isAdded()) {
            speakProductInfo(currentProduct);
        }
    }

    /**
     * Build and speak product info using string resource templates.
     */
    private void speakProductInfo(Product product) {
        if (!isAdded()) return;

        // Step 1: Product name
        StringBuilder namePart = new StringBuilder();
        namePart.append(getString(R.string.tts_product, product.getLocalizedNameTts(lang)));

        // Step 2: Nutrition info
        StringBuilder nutritionPart = new StringBuilder();
        nutritionPart.append(getString(R.string.tts_calories, (int) product.calories));
        nutritionPart.append(" ");
        nutritionPart.append(getString(R.string.tts_nutrition_detail, Math.round(product.protein), Math.round(product.carbs), Math.round(product.fat)));
        String ingredientsTts = product.getLocalizedIngredientsTts(lang);
        if (ingredientsTts != null && !ingredientsTts.isEmpty()) {
            ingredientsTts = ingredientsTts.replace(",", " ... ");
            nutritionPart.append(" ");
            nutritionPart.append(getString(R.string.tts_ingredients, ingredientsTts));
        }

        // Step 3: Allergens
        StringBuilder allergenPart = new StringBuilder();
        boolean hasAllergens = product.allergens != null && !product.allergens.isEmpty();
        if (hasAllergens) {
            String allergenText = "ar".equals(lang) ? product.allergensAr : product.allergens;
            // Replace commas with periods for TTS pause between each allergen
            allergenText = allergenText.replace(",", " ... ");
            allergenPart.append(getString(R.string.tts_allergens, allergenText));
        } else {
            allergenPart.append(getString(R.string.tts_no_allergens));
        }

        // Chain: name → nutrition → allergens → then recs if available
        ttsHelper.speakThenRun(namePart.toString(), () -> {
            if (!isAdded()) return;
            ttsHelper.speakThenRun(nutritionPart.toString(), () -> {
                if (!isAdded()) return;
                productSpoken = true;
                ttsHelper.speakThenRun(allergenPart.toString(), () -> {
                    if (!isAdded()) return;
                    // Step 4: Recommendations if loaded
                    List<AiRecommendationManager.Recommendation> recs =
                            viewModel.getRecommendations().getValue();
                    if (recs != null && !recs.isEmpty()) {
                        speakRecommendationsOnly(recs);
                    }
                });
            });
        });
    }

    /**
     * Speak only the recommendations part (called when recs load after product info was already spoken).
     */
    private void speakRecommendationsOnly(List<AiRecommendationManager.Recommendation> recs) {
        if (!isAdded() || recs == null || recs.isEmpty() || recsSpoken) return;
        recsSpoken = true;
        StringBuilder speech = new StringBuilder();
        speech.append(getString(R.string.tts_alternatives));
        boolean isAr = "ar".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
        for (AiRecommendationManager.Recommendation rec : recs) {
            String spokenName = (isAr && rec.nameAr != null && !rec.nameAr.isEmpty())
                    ? rec.nameAr : rec.name;
            speech.append(spokenName).append(", ").append(rec.reason).append(". ");
        }
        ttsHelper.speak(speech.toString());
    }

    /**
     * Show a bottom sheet with full product details for a tapped recommendation.
     */
    private void showRecommendationBottomSheet(AiRecommendationManager.Recommendation rec) {
        if (!isAdded()) return;

        View sheetView = LayoutInflater.from(requireContext())
                .inflate(R.layout.bottom_sheet_recommendation, null);

        com.google.android.material.bottomsheet.BottomSheetDialog dialog =
                new com.google.android.material.bottomsheet.BottomSheetDialog(requireContext());
        dialog.setContentView(sheetView);

        boolean isAr = "ar".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());

        // Product name
        TextView nameText = sheetView.findViewById(R.id.bs_product_name);
        nameText.setText(rec.name);

        // Arabic name
        TextView nameArText = sheetView.findViewById(R.id.bs_product_name_ar);
        if (rec.nameAr != null && !rec.nameAr.isEmpty()) {
            nameArText.setText(rec.nameAr);
            nameArText.setVisibility(View.VISIBLE);
        }

        // Match + reason
        TextView matchText = sheetView.findViewById(R.id.bs_match);
        matchText.setText(getString(R.string.match_percent, rec.matchPercent));
        TextView reasonText = sheetView.findViewById(R.id.bs_reason);
        reasonText.setText(rec.reason);

        // Weight — hidden for recommendations (varies by package)
        sheetView.findViewById(R.id.bs_weight).setVisibility(View.GONE);

        // Nutrition
        TextView caloriesText = sheetView.findViewById(R.id.bs_calories);
        caloriesText.setText(String.format("%.0f", rec.calories));

        TextView proteinText = sheetView.findViewById(R.id.bs_protein);
        proteinText.setText(String.format("%.1fg", rec.protein));

        TextView carbsText = sheetView.findViewById(R.id.bs_carbs);
        carbsText.setText(String.format("%.1fg", rec.carbs));

        TextView fatText = sheetView.findViewById(R.id.bs_fat);
        fatText.setText(String.format("%.1fg", rec.fat));

        // Ingredients
        TextView ingredientsText = sheetView.findViewById(R.id.bs_ingredients);
        String ingredientDisplay = (isAr && rec.ingredientsAr != null && !rec.ingredientsAr.isEmpty())
                ? rec.ingredientsAr : rec.ingredients;
        if (ingredientDisplay != null && !ingredientDisplay.isEmpty()) {
            ingredientsText.setText(ingredientDisplay);
        } else {
            ingredientsText.setText("-");
        }

        // Build speech text for this recommendation
        String displayName = (isAr && rec.nameAr != null && !rec.nameAr.isEmpty())
                ? rec.nameAr : rec.name;
        StringBuilder speech = new StringBuilder();
        speech.append(displayName).append(". ");
        speech.append(rec.reason).append(". ");
        if (rec.calories > 0) {
            speech.append(getString(R.string.tts_calories, (int) rec.calories));
            speech.append(" ");
            speech.append(getString(R.string.tts_nutrition_detail, Math.round(rec.protein), Math.round(rec.carbs), Math.round(rec.fat)));
        }
        String speechText = speech.toString();

        // Speak button
        sheetView.findViewById(R.id.bs_speak_button).setOnClickListener(v -> {
            if (ttsHelper != null) ttsHelper.speak(speechText);
        });

        dialog.show();

        // Auto-speak immediately when bottom sheet opens
        if (ttsHelper != null && preferencesManager.isTtsEnabled()) {
            ttsHelper.speak(speechText);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (ttsHelper != null) {
            ttsHelper.shutdown();
        }
    }
}
